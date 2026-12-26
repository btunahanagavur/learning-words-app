package com.snapword.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.snapword.app.SnapWordApp
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Popup kapandığında veya ağ hatasında yarım kalan zenginleştirmeyi internet gelince tamamlar.
 */
class EnrichWordWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val wordId = inputData.getLong(KEY_WORD_ID, -1L)
        if (wordId <= 0L) return Result.success()

        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val repo = container.repository
        if (!prefs.settings.value.onlineEnrichment) return Result.success()

        val row = repo.getById(wordId) ?: return Result.success()
        if (row.enrichState == WordEntry.ENRICH_DONE) return Result.success()

        val apiKey = prefs.getApiKey()
        val useAi = apiKey.isNotBlank()

        val result = withTimeoutOrNull(15_000L) {
            if (useAi) {
                val aiRes = suspendRunCatching {
                    GeminiTranslator.translate(
                        word = row.word,
                        apiKey = apiKey,
                        model = prefs.getModel(),
                        contextSentence = row.contextSentence
                    )
                }
                if (aiRes.isSuccess) return@withTimeoutOrNull aiRes.getOrThrow() to true
                val tx = aiRes.exceptionOrNull() as? LookupException
                if (tx?.isConfigError == true) {
                    repo.markEnrichState(wordId, WordEntry.ENRICH_FAILED)
                    return@withTimeoutOrNull null
                }
            }
            val freeRes = suspendRunCatching { FreeTranslator.translate(row.word) }
            if (freeRes.isSuccess) freeRes.getOrThrow() to false else null
        }

        if (result == null) {
            val freshRow = repo.getById(wordId) ?: return Result.success()
            if (freshRow.enrichState == WordEntry.ENRICH_FAILED) return Result.success()
            return if (runAttemptCount < 2) {
                Result.retry()
            } else {
                repo.markEnrichState(wordId, WordEntry.ENRICH_FAILED)
                Result.failure()
            }
        }

        val (enriched, usedAi) = result
        // N4: Untouched offline rows (createdAt == updatedAt) get full AI enrichment; edited rows are preserved.
        repo.applyEnrichment(
            baseId = row.id,
            expectedUpdatedAt = row.updatedAt,
            ai = enriched.copy(enrichState = WordEntry.ENRICH_DONE),
            isNewRow = row.createdAt == row.updatedAt,
            preferEnrichment = usedAi
        )
        return Result.success()
    }

    companion object {
        private const val KEY_WORD_ID = "word_id"

        fun enqueue(context: Context, wordId: Long) {
            if (wordId <= 0L) return
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichWordWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_WORD_ID to wordId))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork("enrich-$wordId", ExistingWorkPolicy.KEEP, req)
            }
        }

        suspend fun enqueuePending(
            context: Context,
            repository: WordRepository,
            limit: Int = 10
        ) {
            runCatching {
                repository.getUnenrichedWordIds(limit).forEach { id ->
                    enqueue(context, id)
                }
            }
        }
    }
}
