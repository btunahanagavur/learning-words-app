package com.vocabolt.desktop.service

import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.EnrichStepOutcome
import com.snapword.app.worker.SweepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DesktopEnrichScheduler(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val prefs: DesktopPrefsStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val initialDelayMs: Long = 15_000L,
    private val errorBackoffMs: Long = 60_000L,
    private val rateLimitCooldownMs: Long = RATE_LIMIT_COOLDOWN_MS,
    private val sharedCooldown: FreeServerCooldown = FreeServerCooldown.shared,
    private val enrichOne: suspend (WordEntry) -> EnrichStepOutcome = { row ->
        EnrichExecutor.enrichRow(row, repository, prefs.getApiKey(), prefs.getModel())
    }
) {
    private val wake = Channel<Boolean>(Channel.CONFLATED) // includeRecent
    private val singleWordQueue = Channel<Long>(Channel.UNLIMITED)
    private var workerJob: Job? = null

    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    private fun remainingCooldownMs(): Long =
        maxOf((rateLimitedUntilMs - clock()).coerceAtLeast(0L), sharedCooldown.remainingMs())

    fun start() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch(Dispatchers.IO) {
            var retryBackoffMs = 30_000L
            var includeRecent = false
            // İlk açılışta kısa bekleme; aktif aramalarla çakışmasın.
            if (initialDelayMs > 0L) delay(initialDelayMs)
            while (isActive) {
                try {
                    val cooldownRemaining = remainingCooldownMs()
                    if (cooldownRemaining > 0L) {
                        val woken = withTimeoutOrNull(cooldownRemaining) { wake.receive() }
                        if (woken != null) includeRecent = includeRecent || woken
                        continue
                    }

                    // Öncelik ertelenmiş tekil kelimelerde
                    while (true) {
                        val wordId = singleWordQueue.tryReceive().getOrNull() ?: break
                        if (!prefs.settings.value.effectiveOnlineEnrichment) continue
                        val row = repository.getById(wordId) ?: continue
                        if (row.enrichState == WordEntry.ENRICH_DONE) continue
                        val outcome = enrichOne(row)
                        if (outcome == EnrichStepOutcome.RATE_LIMITED) {
                            notifyRateLimited()
                            break
                        }
                    }

                    if (remainingCooldownMs() > 0L) {
                        continue
                    }

                    if (prefs.settings.value.effectiveOnlineEnrichment) {
                        val before = if (includeRecent) Long.MAX_VALUE else clock() - GRACE_PERIOD_MS
                        includeRecent = false
                        val ids = repository.getPendingWordIds(before = before, limit = BATCH_LIMIT)
                        if (ids.isNotEmpty()) {
                            when (
                                EnrichExecutor.runSweep(ids = ids, repo = repository) { row ->
                                    enrichOne(row)
                                }
                            ) {
                                SweepOutcome.STOP -> retryBackoffMs = 5 * 60_000L
                                SweepOutcome.RATE_LIMITED -> {
                                    notifyRateLimited()
                                    continue
                                }
                                SweepOutcome.RETRY -> {
                                    delay(retryBackoffMs)
                                    retryBackoffMs = (retryBackoffMs * 2).coerceAtMost(10 * 60_000L)
                                    continue
                                }
                                SweepOutcome.DONE -> {
                                    retryBackoffMs = 30_000L
                                    if (ids.size == BATCH_LIMIT) {
                                        delay(5_000L)
                                        continue
                                    }
                                }
                            }
                        }
                    }

                    val woken = withTimeoutOrNull(SWEEP_INTERVAL_MS) { wake.receive() }
                    if (woken != null) {
                        includeRecent = woken
                        delay(2_000L)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    delay(errorBackoffMs)
                }
            }
        }
    }

    fun notifyRateLimited() {
        rateLimitedUntilMs = maxOf(rateLimitedUntilMs, clock() + rateLimitCooldownMs)
        sharedCooldown.markRateLimited(rateLimitCooldownMs)
    }

    fun clearRateLimitCooldown() {
        rateLimitedUntilMs = 0L
        sharedCooldown.clear()
    }

    fun enqueueDeferred(wordId: Long) {
        if (wordId > 0L) singleWordQueue.trySend(wordId)
        wake.trySend(false)
    }

    fun triggerSweep(includeRecent: Boolean = false) {
        wake.trySend(includeRecent)
    }

    fun stop() {
        workerJob?.cancel()
        workerJob = null
    }

    companion object {
        const val RATE_LIMIT_COOLDOWN_MS = FreeServerCooldown.COOLDOWN_MS
        private const val GRACE_PERIOD_MS = 2 * 60_000L
        private const val BATCH_LIMIT = 10
        private const val SWEEP_INTERVAL_MS = 3 * 60_000L
    }
}
