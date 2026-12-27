package com.snapword.app.worker

import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

enum class EnrichStepOutcome {
    DONE,
    PARTIAL_PENDING_RETRY,
    RETRYABLE_ERROR,
    RATE_LIMITED,
    CONFIG_ERROR,
    WORD_ERROR
}

enum class SweepOutcome {
    DONE,
    RETRY,
    RATE_LIMITED,
    STOP
}

object EnrichExecutor {
    private const val AI_TIMEOUT_MS = 8_000L
    private const val FREE_FALLBACK_TIMEOUT_MS = 4_000L
    private const val FREE_ONLY_TIMEOUT_MS = 10_000L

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
            if (tx?.isRateLimit == true || freeTx?.isRateLimit == true) {
                return EnrichStepOutcome.RATE_LIMITED
            }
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
            if (freeTx?.isRateLimit == true) {
                return EnrichStepOutcome.RATE_LIMITED
            }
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
                        delay(delayBetweenMs)
                    }
                }
                EnrichStepOutcome.WORD_ERROR -> Unit
                EnrichStepOutcome.CONFIG_ERROR -> return SweepOutcome.STOP
                EnrichStepOutcome.RATE_LIMITED -> return SweepOutcome.RATE_LIMITED
                EnrichStepOutcome.PARTIAL_PENDING_RETRY,
                EnrichStepOutcome.RETRYABLE_ERROR -> return SweepOutcome.RETRY
            }
        }
        return SweepOutcome.DONE
    }
}
