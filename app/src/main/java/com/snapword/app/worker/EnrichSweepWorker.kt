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
import com.snapword.app.data.remote.FreeServerCooldown
import java.util.concurrent.TimeUnit

/**
 * R3 & S5: Bekleyen (PENDING) kelimeleri paralel 429 patlaması yaratmadan sırayla zenginleştirir.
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
        if (!prefs.settings.value.effectiveOnlineEnrichment) return Result.success()

        val apiKey = prefs.getApiKey()
        if (apiKey.isBlank() && FreeServerCooldown.shared.isActive()) return Result.success()

        val includeRecent = inputData.getBoolean(KEY_INCLUDE_RECENT, false)
        val before = if (includeRecent) Long.MAX_VALUE else System.currentTimeMillis() - GRACE_PERIOD_MS
        val ids = repo.getPendingWordIds(before = before, limit = BATCH_LIMIT)

        return when (
            EnrichExecutor.runSweep(ids = ids, repo = repo) { row ->
                EnrichExecutor.enrichRow(row, repo, apiKey, prefs.getModel())
            }
        ) {
            SweepOutcome.STOP -> Result.success()
            SweepOutcome.RATE_LIMITED -> {
                FreeServerCooldown.shared.markRateLimited()
                if (apiKey.isBlank()) Result.success()
                else if (runAttemptCount < 3) Result.retry() else Result.success()
            }
            SweepOutcome.RETRY -> if (runAttemptCount < 3) Result.retry() else Result.success()
            SweepOutcome.DONE -> {
                if (ids.size == BATCH_LIMIT) {
                    enqueueNextBatch(applicationContext, includeRecent)
                }
                Result.success()
            }
        }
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

        fun enqueueNextBatch(context: Context, includeRecent: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to includeRecent))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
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
