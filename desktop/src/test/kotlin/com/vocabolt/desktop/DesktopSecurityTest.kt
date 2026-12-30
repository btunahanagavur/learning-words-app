package com.vocabolt.desktop

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichStepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.DesktopSpeaker
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class DesktopSecurityTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun prefsDefaultsToConsentOffAndMasksApiKeyHint() {
        val prefs = DesktopPrefsStore(
            File(temp.root, "settings.json"),
            DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        )
        assertFalse(prefs.settings.value.onlineConsentAsked)
        assertFalse(prefs.settings.value.onlineEnrichment)
        assertFalse(prefs.settings.value.effectiveOnlineEnrichment)

        prefs.setOnlineConsent(true)
        assertTrue(prefs.settings.value.onlineConsentAsked)
        assertTrue(prefs.settings.value.effectiveOnlineEnrichment)

        prefs.setApiKey("AIzaSy-TEST-KEY-9876")
        assertEquals("••••9876", prefs.getMaskedApiKeyHint())
        assertFalse(prefs.getMaskedApiKeyHint().contains("TEST"))
    }

    @Test
    fun enrichSchedulerSkipsWhenConsentNotGiven() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        val repo = WordRepository(db, db)
        val prefs = DesktopPrefsStore(
            File(temp.root, "consent_off.json"),
            DesktopSecretStore(File(temp.root, "consent_off.bin"), MemoryOnlyCipher)
        )
        val scope = CoroutineScope(SupervisorJob())
        val calls = AtomicInteger(0)
        db.insertWord(WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING, updatedAt = 1L))
        val scheduler = DesktopEnrichScheduler(
            scope = scope,
            repository = repo,
            prefs = prefs,
            initialDelayMs = 0L,
            enrichOne = {
                calls.incrementAndGet()
                EnrichStepOutcome.DONE
            }
        )
        try {
            scheduler.start()
            scheduler.triggerSweep(includeRecent = true)
            delay(200L)
            assertEquals(0, calls.get())
        } finally {
            scheduler.stop()
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun desktopCrashLogRedactsSecretsOnWriteAndRead() {
        val file = File(temp.root, "crash.txt")
        val log = DesktopCrashLog(file)
        val fakeKey = "AIza" + "Xy9876543210abcdefghijklmnopqrst"
        log.record(RuntimeException("Failure with $fakeKey and şifre: super123"))

        val diskText = file.readText(Charsets.UTF_8)
        assertFalse(diskText.contains(fakeKey))
        assertFalse(diskText.contains("super123"))
        assertTrue(diskText.contains("[REDACTED]"))

        val readText = log.read().orEmpty()
        assertFalse(readText.contains(fakeKey))
        assertFalse(readText.contains("super123"))
    }

    @Test
    fun desktopSpeakerUsesAbsolutePowerShellPathAndTimesOutHungProcess() {
        val path = DesktopSpeaker.defaultPowerShellPath("C:\\Windows")
        assertTrue(path.contains("System32"))
        assertTrue(path.contains("WindowsPowerShell"))
        assertTrue(path.endsWith("powershell.exe"))
        assertFalse(path.equals("powershell.exe", ignoreCase = true))

        val speaker = DesktopSpeaker(
            speechRateProvider = { 1.0f },
            isWindows = { false },
            readyTimeoutMs = 200L
        )
        try {
            val isWin = System.getProperty("os.name").orEmpty().lowercase().contains("win")
            val cmd = if (isWin) {
                listOf(
                    DesktopSpeaker.defaultPowerShellPath(),
                    "-NoProfile",
                    "-Command",
                    "Start-Sleep -Seconds 10"
                )
            } else {
                listOf("/bin/sh", "-c", "sleep 10")
            }
            val start = System.currentTimeMillis()
            val writer = speaker.startProcessWithTimeout(cmd)
            val elapsed = System.currentTimeMillis() - start
            assertNull(writer)
            assertTrue("Expected timeout < 4000ms, took ${elapsed}ms", elapsed < 4_000L)
        } finally {
            speaker.shutdown()
        }
    }
}
