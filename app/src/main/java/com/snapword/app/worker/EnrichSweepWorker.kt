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
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

/**
 * R3: Bekleyen (PENDING) kelimeleri paralel 429 patlaması yaratmadan sırayla zenginleştirir.
 * Açılış taraması 2 dakikalık bekleme penceresiyle aktif popup aramalarıyla çakışmaz ve
 * kalıcı FAILED satırlara dokunmaz (bunlar yalnızca API anahtarı/model değişince yeniden kuyruğa alınır).
 */
class EnrichSweepWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val repo = container.repository
        if (!prefs.settings.value.onlineEnrichment) return Result.success()

        val includeRecent = inputData.getBoolean(KEY_INCLUDE_RECENT, false)
        val before = if (includeRecent) Long.MAX_VALUE else System.currentTimeMillis() - GRACE_PERIOD_MS
        val ids = repo.getPendingWordIds(before = before, limit = BATCH_LIMIT)

        ids.forEachIndexed { index, id ->
            val row = repo.getById(id) ?: return@forEachIndexed
            if (row.enrichState != WordEntry.ENRICH_PENDING) return@forEachIndexed

            when (EnrichExecutor.enrichRow(row, repo, prefs)) {
                EnrichStepOutcome.DONE -> {
                    if (index < ids.lastIndex) delay(350L)
                }
                EnrichStepOutcome.CONFIG_ERROR -> return Result.success()
                EnrichStepOutcome.PARTIAL_PENDING_RETRY,
                EnrichStepOutcome.RETRYABLE_ERROR -> {
                    return if (runAttemptCount < 3) Result.retry() else Result.success()
                }
            }
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "enrich-sweep"
        const val GRACE_PERIOD_MS = 2 * 60_000L
        const val BATCH_LIMIT = 10
        private const val KEY_INCLUDE_RECENT = "include_recent"

        fun enqueue(context: Context, includeRecent: Boolean = false) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to includeRecent))
                .build()
            val policy = if (includeRecent) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, policy, req)
            }
        }

        fun enqueueDelayed(context: Context, delayMinutes: Long = 2L) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to false))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, req)
            }
        }
    }
}
