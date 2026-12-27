package com.snapword.app.data.remote

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.snapword.app.domain.TextTokenizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Optional on-device ML Kit EN <-> TR sentence translator (~30 MB model download).
 * Only translates when user explicitly enabled it AND models are already downloaded.
 */
class AndroidMlKitTranslator(
    private val enabledProvider: () -> Boolean
) {
    private val modelManager: RemoteModelManager get() = RemoteModelManager.getInstance()
    private val enModel: TranslateRemoteModel get() = TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build()
    private val trModel: TranslateRemoteModel get() = TranslateRemoteModel.Builder(TranslateLanguage.TURKISH).build()

    suspend fun areModelsDownloaded(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            modelManager.isModelDownloaded(enModel).awaitTask() &&
                modelManager.isModelDownloaded(trModel).awaitTask()
        }.getOrDefault(false)
    }

    suspend fun downloadModels() = withContext(Dispatchers.IO) {
        val conditions = DownloadConditions.Builder().build()
        modelManager.download(enModel, conditions).awaitTask()
        modelManager.download(trModel, conditions).awaitTask()
    }

    suspend fun deleteModels() = withContext(Dispatchers.IO) {
        runCatching { modelManager.deleteDownloadedModel(enModel).awaitTask() }
        runCatching { modelManager.deleteDownloadedModel(trModel).awaitTask() }
    }

    suspend fun translateSentenceIfReady(rawSentence: String): SentenceTranslation? = withContext(Dispatchers.IO) {
        if (!enabledProvider()) return@withContext null
        val clean = rawSentence.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return@withContext null
        if (!areModelsDownloaded()) return@withContext null

        val isTurkish = FreeTranslator.looksTurkish(clean)
        val source = if (isTurkish) TranslateLanguage.TURKISH else TranslateLanguage.ENGLISH
        val target = if (isTurkish) TranslateLanguage.ENGLISH else TranslateLanguage.TURKISH
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(target)
            .build()
        val translator = Translation.getClient(options)
        try {
            val translated = translator.translate(clean).awaitTask().trim()
            if (translated.isEmpty()) return@withContext null
            val englishSource = if (isTurkish) translated else clean
            val keywords = TextTokenizer.extractPickableWords(englishSource, maxCount = 12)
                .filter { it.length >= 4 }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(3)
                .map { KeyWordHint(word = it, turkish = "") }
            SentenceTranslation(
                original = clean,
                translation = translated,
                keyWords = keywords
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { translator.close() }
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
