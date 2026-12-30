package com.vocabolt.desktop

import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.platform.DesktopSpeaker
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Stage10DesktopTest {

    @Test
    fun reminderPrefsPersistAndClamp() {
        val dir = Files.createTempDirectory("vb-stage10-prefs").toFile()
        try {
            val secret = DesktopSecretStore(
                secretFile = File(dir, "secret.bin"),
                cipher = MemoryOnlyCipher,
                driveRefreshFile = File(dir, "drive.bin"),
                aiProxyRefreshFile = File(dir, "proxy.bin")
            )
            val file = File(dir, "settings.json")
            val prefs = DesktopPrefsStore(file, secret)
            assertFalse(prefs.settings.value.reminderEnabled)
            assertEquals(20, prefs.settings.value.reminderHour)

            prefs.setReminderEnabled(true)
            prefs.setReminderHour(29) // clamped to 23
            prefs.setLastReminderDate("2026-12-30")

            val reloaded = DesktopPrefsStore(file, secret)
            assertTrue(reloaded.settings.value.reminderEnabled)
            assertEquals(23, reloaded.settings.value.reminderHour)
            assertEquals("2026-12-30", reloaded.settings.value.lastReminderDate)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun desktopSpeakerSupportsTurkishProtocolSafelyOnNonWindows() {
        assertTrue(DesktopSpeaker.CONSTANT_PS_SCRIPT.contains("TR|"))
        assertTrue(DesktopSpeaker.CONSTANT_PS_SCRIPT.contains("tr-*"))
        val speaker = DesktopSpeaker(speechRateProvider = { 1.0f }, isWindows = { false })
        try {
            speaker.speakTurkish("merhaba")
            runBlocking {
                speaker.speakAndWait("test", turkish = false)
            }
            assertFalse(speaker.isSpeaking.value)
        } finally {
            speaker.shutdown()
        }
    }
}
