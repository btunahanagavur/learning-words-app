package com.snapword.app.worker

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.BackupManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Seçilen klasöre haftalık tam yedek alır. Eski yedekleri ancak yenisi okunup doğrulandıktan sonra siler. */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val folder = prefs.settings.value.backupFolder
        if (folder.isBlank()) return@withContext Result.success()
        try {
            val words = container.repository.getAllWordsOnce()
            val packs = container.packRepository.exportPacksForBackup()
            // Boş defter eski, dolu yedeklerin yerini almasın.
            if (words.isEmpty() && packs.isEmpty()) return@withContext Result.success()
            val json = BackupManager.exportJson(words, container.repository.getBackupReviewsOnce(), packs = packs)
            writeVerified(applicationContext.contentResolver, Uri.parse(folder), json, words.size)
            prefs.setBackupSuccess(System.currentTimeMillis())
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            prefs.setBackupError("Yedek klasörüne erişim kalkmış. Klasörü yeniden seç.")
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 2) {
                Result.retry()
            } else {
                prefs.setBackupError("Son yedek alınamadı. Klasörü ve boş alanı kontrol et.")
                Result.success()
            }
        }
    }

    private fun writeVerified(resolver: ContentResolver, tree: Uri, json: String, expectedWords: Int) {
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, treeId)
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US))
        val target = DocumentsContract.createDocument(resolver, parent, "application/json", "$PREFIX$stamp.json")
            ?: throw IOException("Yedek dosyası oluşturulamadı.")
        try {
            val out = resolver.openOutputStream(target, "wt") ?: throw IOException("Yedek dosyası açılamadı.")
            out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val input = resolver.openInputStream(target) ?: throw IOException("Yedek dosyası okunamadı.")
            val written = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (BackupManager.parseBackup(written).words.size != expectedWords) {
                throw IOException("Yedek doğrulanamadı.")
            }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw e
        }
        runCatching { deleteOld(resolver, tree, treeId) }
    }

    /** Yalnızca bu uygulamanın adlandırdığı dosyalara dokunur. */
    private fun deleteOld(resolver: ContentResolver, tree: Uri, treeId: String) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val found = mutableListOf<Pair<String, String>>()
        resolver.query(children, columns, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1).orEmpty()
                if (NAME.matches(name)) found += c.getString(0) to name
            }
        }
        found.sortedByDescending { it.second }.drop(KEEP).forEach { (id, _) ->
            DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id))
        }
    }

    companion object {
        private const val PREFIX = "vocabolt-otomatik-"
        private const val KEEP = 4
        private const val PERIODIC = "auto-backup"
        private const val ONCE = "auto-backup-now"
        private val NAME = Regex("(?:vocabolt|snapword)-otomatik-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.json")

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(7, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONCE,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
            )
        }

        fun cancel(context: Context) {
            val manager = WorkManager.getInstance(context.applicationContext)
            manager.cancelUniqueWork(PERIODIC)
            manager.cancelUniqueWork(ONCE)
        }
    }
}
