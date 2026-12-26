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
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.withTimeoutOrNull

internal enum class EnrichStepOutcome {
    DONE,
    PARTIAL_PENDING_RETRY,
    RETRYABLE_ERROR,
    CONFIG_ERROR
}

internal object EnrichExecutor {
    private const val AI_TIMEOUT_MS = 8_000L
    private const val FREE_FALLBACK_TIMEOUT_MS = 4_000L
    private const val FREE_ONLY_TIMEOUT_MS = 10_000L

    suspend fun enrichRow(
        row: WordEntry,
        repo: WordRepository,
        prefs: PrefsStore
    ): EnrichStepOutcome {
        val apiKey = prefs.getApiKey()
        val useAi = apiKey.isNotBlank()

        if (useAi) {
            var aiErr: Throwable? = null
            val aiEntry = withTimeoutOrNull(AI_TIMEOUT_MS) {
                val aiRes = suspendRunCatching {
                    GeminiTranslator.translate(
                        word = row.word,
                        apiKey = apiKey,
                        model = prefs.getModel(),
                        contextSentence = row.contextSentence,
                        lockWord = true
                    )
                }
                if (aiRes.isSuccess) {
                    aiRes.getOrThrow()
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (aiEntry != null) {
                // N4: Untouched offline rows (createdAt == updatedAt) get full AI enrichment; edited rows are preserved.
                repo.applyEnrichment(
                    baseId = row.id,
                    expectedUpdatedAt = row.updatedAt,
                    ai = aiEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                    isNewRow = row.createdAt == row.updatedAt,
                    preferEnrichment = true,
                    targetEnrichState = WordEntry.ENRICH_DONE
                )
                return EnrichStepOutcome.DONE
            }

            val tx = aiErr as? LookupException
            if (tx?.isConfigError == true) {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                return EnrichStepOutcome.CONFIG_ERROR
            }
            if (tx?.isNetworkOffline == true) {
                return EnrichStepOutcome.RETRYABLE_ERROR
            }

            // 429/5xx/timeout: try FreeTranslator inside 4s budget, keep ENRICH_PENDING for later AI completion.
            val freeEntry = withTimeoutOrNull(FREE_FALLBACK_TIMEOUT_MS) {
                suspendRunCatching { FreeTranslator.translate(row.word) }.getOrNull()
            }
            return if (freeEntry != null) {
                repo.applyEnrichment(
                    baseId = row.id,
                    expectedUpdatedAt = row.updatedAt,
                    ai = freeEntry.copy(enrichState = WordEntry.ENRICH_PENDING),
                    isNewRow = row.createdAt == row.updatedAt,
                    preferEnrichment = false,
                    targetEnrichState = WordEntry.ENRICH_PENDING
                )
                EnrichStepOutcome.PARTIAL_PENDING_RETRY
            } else {
                EnrichStepOutcome.RETRYABLE_ERROR
            }
        } else {
            val freeEntry = withTimeoutOrNull(FREE_ONLY_TIMEOUT_MS) {
                suspendRunCatching { FreeTranslator.translate(row.word) }.getOrNull()
            } ?: return EnrichStepOutcome.RETRYABLE_ERROR

            repo.applyEnrichment(
                baseId = row.id,
                expectedUpdatedAt = row.updatedAt,
                ai = freeEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                isNewRow = row.createdAt == row.updatedAt,
                preferEnrichment = false,
                targetEnrichState = WordEntry.ENRICH_DONE
            )
            return EnrichStepOutcome.DONE
        }
    }
}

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

        return when (EnrichExecutor.enrichRow(row, repo, prefs)) {
            EnrichStepOutcome.DONE,
            EnrichStepOutcome.CONFIG_ERROR -> Result.success()
            EnrichStepOutcome.PARTIAL_PENDING_RETRY ->
                if (runAttemptCount < 2) Result.retry() else Result.success()
            EnrichStepOutcome.RETRYABLE_ERROR ->
                if (runAttemptCount < 2) {
                    Result.retry()
                } else {
                    repo.markEnrichState(wordId, WordEntry.ENRICH_FAILED)
                    Result.failure()
                }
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
