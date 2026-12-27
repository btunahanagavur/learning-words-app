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
import com.snapword.app.domain.WordEntry

/**
 * Popup kapandığında veya ağ hatasında yarım kalan tek bir kelimenin zenginleştirmesini tamamlar.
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

        return when (EnrichExecutor.enrichRow(row, repo, prefs.getApiKey(), prefs.getModel())) {
            EnrichStepOutcome.DONE,
            EnrichStepOutcome.CONFIG_ERROR,
            EnrichStepOutcome.WORD_ERROR -> Result.success()
            EnrichStepOutcome.PARTIAL_PENDING_RETRY,
            EnrichStepOutcome.RETRYABLE_ERROR,
            EnrichStepOutcome.RATE_LIMITED ->
                if (runAttemptCount < 2) Result.retry() else Result.success()
        }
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
    }
}
