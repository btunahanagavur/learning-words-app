package com.vocabolt.desktop

import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SecretCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopPrefsAndSecretStoreTest {

    @get:Rule
    val temp = TemporaryFolder()

    private class FakeXorCipher : SecretCipher {
        override val persistent: Boolean = true
        override fun protect(plain: ByteArray): ByteArray = plain.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
        override fun unprotect(cipher: ByteArray): ByteArray = cipher.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    }

    @Test
    fun secretStoreNeverWritesPlaintextAndHandlesDecryptFailure() {
        val secretFile = File(temp.root, "secret.bin")
        val apiKey = "AIzaSy-TEST-SECRET-VALUE-12345"
        val store = DesktopSecretStore(secretFile, FakeXorCipher())

        assertTrue(store.setApiKey(apiKey))
        assertTrue(secretFile.exists())
        val rawOnDisk = secretFile.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse("Raw API key must never appear on disk", rawOnDisk.contains(apiKey))
        assertEquals(apiKey, DesktopSecretStore(secretFile, FakeXorCipher()).getApiKey())

        // Corrupt bytes -> sets decryptError cleanly without crashing
        secretFile.writeBytes(byteArrayOf(1, 2, 3))
        val badCipher = object : SecretCipher {
            override val persistent: Boolean = true
            override fun protect(plain: ByteArray): ByteArray = plain
            override fun unprotect(cipher: ByteArray): ByteArray = error("corrupt")
        }
        val corrupted = DesktopSecretStore(secretFile, badCipher)
        assertEquals("", corrupted.getApiKey())
        assertTrue(corrupted.hasDecryptError())

        // Non-persistent fallback never creates file
        val memFile = File(temp.root, "mem_secret.bin")
        val memStore = DesktopSecretStore(memFile, MemoryOnlyCipher)
        assertFalse(memStore.setApiKey(apiKey))
        assertFalse(memFile.exists())
        assertTrue(memStore.isMemoryOnly())
        assertEquals(apiKey, memStore.getApiKey())
    }

    @Test
    fun prefsStorePersistsAtomicallyAndMigratesDeprecatedModel() {
        val settingsFile = File(temp.root, "settings.json")
        settingsFile.writeText("""{"model":"gemini-2.0-flash","themeMode":"DARK","dailyGoal":25}""", Charsets.UTF_8)
        val secretStore = DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        val prefs = DesktopPrefsStore(settingsFile, secretStore)

        assertEquals(ModelCatalog.DEFAULT_MODEL, prefs.getModel())
        assertEquals(ThemeMode.DARK, prefs.settings.value.themeMode)
        assertEquals(25, prefs.settings.value.dailyGoal)

        prefs.setHotkeySpec("Ctrl+Shift+Q")
        prefs.setLaunchOnStartup(true)
        val reloaded = DesktopPrefsStore(settingsFile, secretStore)
        assertEquals("Ctrl+Shift+Q", reloaded.settings.value.hotkeySpec)
        assertTrue(reloaded.settings.value.launchOnStartup)
    }

    @Test
    fun prefsIgnoresLegacyNewPerDayAndDefaultsToUnlimited() {
        val settingsFile = File(temp.root, "legacy.json")
        settingsFile.writeText("""{"newPerDay":5,"themeMode":"LIGHT"}""", Charsets.UTF_8)
        val secretStore = DesktopSecretStore(File(temp.root, "legacy_secret.bin"), MemoryOnlyCipher)
        val prefs = DesktopPrefsStore(settingsFile, secretStore)

        assertEquals(0, prefs.settings.value.dailyNewLimit)
        assertFalse(prefs.settings.value.pausedPromptHandled)

        prefs.setDailyNewLimit(10)
        prefs.setPausedPromptHandled(true)
        val reloaded = DesktopPrefsStore(settingsFile, secretStore)
        assertEquals(10, reloaded.settings.value.dailyNewLimit)
        assertTrue(reloaded.settings.value.pausedPromptHandled)
    }
}
