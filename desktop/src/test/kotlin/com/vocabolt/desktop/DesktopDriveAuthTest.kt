package com.vocabolt.desktop

import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.service.DesktopDriveAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DesktopDriveAuthTest {

    @Test
    fun bundledOAuthIsEmptyWhenUnconfiguredAndIsConfiguredUsesProvider() {
        assertEquals("", DesktopDriveAuth.bundledOAuth("client_id"))
        assertEquals("", DesktopDriveAuth.bundledOAuth("client_secret"))

        val tempDir = Files.createTempDirectory("boltfolio-auth-test").toFile()
        try {
            val secrets = DesktopSecretStore(
                secretFile = tempDir.resolve("secret.bin"),
                driveRefreshFile = tempDir.resolve("drive.bin"),
                aiProxyRefreshFile = tempDir.resolve("proxy.bin")
            )
            val prefs = DesktopPrefsStore(tempDir.resolve("settings.json"), secrets)

            val unconfigured = DesktopDriveAuth(
                secretStore = secrets,
                prefs = prefs,
                clientIdProvider = { "" }
            )
            assertFalse(unconfigured.isConfigured())

            val configured = DesktopDriveAuth(
                secretStore = secrets,
                prefs = prefs,
                clientIdProvider = { "test-client-id.apps.googleusercontent.com" }
            )
            assertTrue(configured.isConfigured())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
