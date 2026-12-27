package com.vocabolt.desktop.service

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.SweepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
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
    private val prefs: DesktopPrefsStore
) {
    private val wake = Channel<Boolean>(Channel.CONFLATED) // includeRecent
    private val singleWordQueue = Channel<Long>(Channel.UNLIMITED)
    private var workerJob: Job? = null

    fun start() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch(Dispatchers.IO) {
            var retryBackoffMs = 30_000L
            var includeRecent = false
            // İlk açılışta kısa bekleme; aktif aramalarla çakışmasın.
            delay(15_000L)
            while (isActive) {
                // Öncelik ertelenmiş tekil kelimelerde
                while (true) {
                    val wordId = singleWordQueue.tryReceive().getOrNull() ?: break
                    if (!prefs.settings.value.onlineEnrichment) continue
                    val row = repository.getById(wordId) ?: continue
                    if (row.enrichState == WordEntry.ENRICH_DONE) continue
                    EnrichExecutor.enrichRow(row, repository, prefs.getApiKey(), prefs.getModel())
                }

                if (prefs.settings.value.onlineEnrichment) {
                    val before = if (includeRecent) Long.MAX_VALUE else System.currentTimeMillis() - GRACE_PERIOD_MS
                    includeRecent = false
                    val ids = repository.getPendingWordIds(before = before, limit = BATCH_LIMIT)
                    if (ids.isNotEmpty()) {
                        when (
                            EnrichExecutor.runSweep(ids = ids, repo = repository) { row ->
                                EnrichExecutor.enrichRow(row, repository, prefs.getApiKey(), prefs.getModel())
                            }
                        ) {
                            SweepOutcome.STOP -> retryBackoffMs = 5 * 60_000L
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
            }
        }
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
        private const val GRACE_PERIOD_MS = 2 * 60_000L
        private const val BATCH_LIMIT = 10
        private const val SWEEP_INTERVAL_MS = 3 * 60_000L
    }
}
