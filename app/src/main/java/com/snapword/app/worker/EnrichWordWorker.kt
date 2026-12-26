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
    CONFIG_ERROR,
    WORD_ERROR
}

internal enum class SweepOutcome {
    DONE,
    RETRY,
    STOP
}

internal object EnrichExecutor {
    private const val AI_TIMEOUT_MS = 8_000L
    private const val FREE_FALLBACK_TIMEOUT_MS = 4_000L
    private const val FREE_ONLY_TIMEOUT_MS = 10_000L

    suspend fun enrichRow(
        row: WordEntry,
        repo: WordRepository,
        prefs: PrefsStore
    ): EnrichStepOutcome = enrichRow(
        row = row,
        repo = repo,
        apiKey = prefs.getApiKey(),
        model = prefs.getModel()
    )

    suspend fun enrichRow(
        row: WordEntry,
        repo: WordRepository,
        apiKey: String,
        model: String,
        aiTranslate: suspend (word: String, context: String, apiKey: String, model: String, lockWord: Boolean) -> WordEntry =
            { w, ctx, key, m, lock -> GeminiTranslator.translate(w, key, m, contextSentence = ctx, lockWord = lock) },
        freeTranslate: suspend (word: String) -> WordEntry =
            { w -> FreeTranslator.translate(w) },
        aiTimeoutMs: Long = AI_TIMEOUT_MS,
        freeFallbackTimeoutMs: Long = FREE_FALLBACK_TIMEOUT_MS,
        freeOnlyTimeoutMs: Long = FREE_ONLY_TIMEOUT_MS
    ): EnrichStepOutcome {
        val useAi = apiKey.isNotBlank()

        if (useAi) {
            var aiErr: Throwable? = null
            val aiEntry = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching {
                    aiTranslate(row.word, row.contextSentence, apiKey, model, true)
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

            // S5: Distinguish transient/rate-limit/timeout service errors from per-word failures (filter/bad parse).
            val serviceIssue = aiErr == null || tx?.isRateLimit == true || tx?.isTransient == true

            var freeErr: Throwable? = null
            val freeEntry = withTimeoutOrNull(freeFallbackTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(row.word) }
                if (freeRes.isSuccess) {
                    freeRes.getOrThrow()
                } else {
                    freeErr = freeRes.exceptionOrNull()
                    null
                }
            }
            if (freeEntry != null) {
                return if (!serviceIssue) {
                    // Word rejected/filtered by Gemini, enriched via FreeTranslator -> finalize as DONE.
                    repo.applyEnrichment(
                        baseId = row.id,
                        expectedUpdatedAt = row.updatedAt,
                        ai = freeEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                        isNewRow = row.createdAt == row.updatedAt,
                        preferEnrichment = false,
                        targetEnrichState = WordEntry.ENRICH_DONE
                    )
                    EnrichStepOutcome.DONE
                } else {
                    // Service issue (429/5xx/timeout): save FreeTranslator fallback but keep PENDING for later AI pass.
                    repo.applyEnrichment(
                        baseId = row.id,
                        expectedUpdatedAt = row.updatedAt,
                        ai = freeEntry.copy(enrichState = WordEntry.ENRICH_PENDING),
                        isNewRow = row.createdAt == row.updatedAt,
                        preferEnrichment = false,
                        targetEnrichState = WordEntry.ENRICH_PENDING
                    )
                    EnrichStepOutcome.PARTIAL_PENDING_RETRY
                }
            }

            val freeTx = freeErr as? LookupException
            val freeServiceIssue = freeErr == null ||
                freeTx?.isNetworkOffline == true ||
                freeTx?.isRateLimit == true ||
                freeTx?.isTransient == true

            return if (!serviceIssue && !freeServiceIssue) {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                EnrichStepOutcome.WORD_ERROR
            } else {
                EnrichStepOutcome.RETRYABLE_ERROR
            }
        } else {
            var freeErr: Throwable? = null
            val freeEntry = withTimeoutOrNull(freeOnlyTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(row.word) }
                if (freeRes.isSuccess) {
                    freeRes.getOrThrow()
                } else {
                    freeErr = freeRes.exceptionOrNull()
                    null
                }
            }
            if (freeEntry != null) {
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

            val freeTx = freeErr as? LookupException
            val serviceIssue = freeErr == null ||
                freeTx?.isNetworkOffline == true ||
                freeTx?.isRateLimit == true ||
                freeTx?.isTransient == true
            return if (serviceIssue) {
                EnrichStepOutcome.RETRYABLE_ERROR
            } else {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                EnrichStepOutcome.WORD_ERROR
            }
        }
    }

    /**
     * Runs sequential enrichment sweep over [ids].
     * Returns `true` if caller should retry due to a service/network/quota error, `false` otherwise.
     * S5: WORD_ERROR advances to the next word so one problematic entry never blocks the queue.
     */
    suspend fun runSweep(
        ids: List<Long>,
        repo: WordRepository,
        delayBetweenMs: Long = 350L,
        enrichOne: suspend (WordEntry) -> EnrichStepOutcome
    ): SweepOutcome {
        ids.forEachIndexed { index, id ->
            val row = repo.getById(id) ?: return@forEachIndexed
            if (row.enrichState != WordEntry.ENRICH_PENDING) return@forEachIndexed

            when (enrichOne(row)) {
                EnrichStepOutcome.DONE -> {
                    if (index < ids.lastIndex && delayBetweenMs > 0L) {
                        kotlinx.coroutines.delay(delayBetweenMs)
                    }
                }
                EnrichStepOutcome.WORD_ERROR -> {
                    // Continue past this word so remaining queue items are still processed.
                }
                EnrichStepOutcome.CONFIG_ERROR -> return SweepOutcome.STOP
                EnrichStepOutcome.PARTIAL_PENDING_RETRY,
                EnrichStepOutcome.RETRYABLE_ERROR -> return SweepOutcome.RETRY
            }
        }
        return SweepOutcome.DONE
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
            EnrichStepOutcome.CONFIG_ERROR,
            EnrichStepOutcome.WORD_ERROR -> Result.success()
            // S5: On transient outage keep row ENRICH_PENDING so future sweeps can pick it up.
            EnrichStepOutcome.PARTIAL_PENDING_RETRY,
            EnrichStepOutcome.RETRYABLE_ERROR ->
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
