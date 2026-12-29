package com.vocabolt.desktop

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichStepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class DesktopEnrichSchedulerTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun schedulerSurvivesUncaughtExceptionAndHonorsRateLimitCooldown() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        val repo = WordRepository(db, db)
        val prefs = DesktopPrefsStore(
            File(temp.root, "settings.json"),
            DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        )
        prefs.setOnlineConsent(true)
        val scope = CoroutineScope(SupervisorJob())
        var nowMs = 1_000_000L
        val attempts = AtomicInteger(0)
        val id = db.insertWord(WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING, updatedAt = 1L))

        val scheduler = DesktopEnrichScheduler(
            scope = scope,
            repository = repo,
            prefs = prefs,
            clock = { nowMs },
            initialDelayMs = 0L,
            errorBackoffMs = 30L,
            rateLimitCooldownMs = 60_000L,
            enrichOne = {
                when (attempts.incrementAndGet()) {
                    1 -> throw RuntimeException("unexpected crash")
                    2 -> EnrichStepOutcome.RATE_LIMITED
                    else -> {
                        repo.markEnrichState(it.id, WordEntry.ENRICH_DONE)
                        EnrichStepOutcome.DONE
                    }
                }
            }
        )

        try {
            scheduler.start()
            waitFor { attempts.get() >= 2 }
            val countAfterRateLimit = attempts.get()
            // During cooldown, triggering sweep must NOT call enrichOne
            scheduler.triggerSweep(includeRecent = true)
            delay(150L)
            assertEquals("Cooldown must block retries", countAfterRateLimit, attempts.get())

            // Clearing cooldown + triggering sweep resumes and completes
            scheduler.clearRateLimitCooldown()
            scheduler.triggerSweep(includeRecent = true)
            waitFor { repo.getById(id)?.enrichState == WordEntry.ENRICH_DONE }
            assertTrue(attempts.get() >= 3)
        } finally {
            scheduler.stop()
            scope.cancel()
            db.close()
        }
    }

    private suspend fun waitFor(timeoutMs: Long = 2_000L, condition: suspend () -> Boolean) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < timeoutMs) {
            if (condition()) return
            delay(20L)
        }
        assertTrue("Timed out waiting for condition", condition())
    }
}
