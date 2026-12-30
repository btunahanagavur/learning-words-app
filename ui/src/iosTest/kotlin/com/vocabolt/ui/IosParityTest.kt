package com.vocabolt.ui

import com.snapword.app.data.remote.IosDriveAppDataClient
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.vocabolt.ui.platform.IosPrefsStore
import com.vocabolt.ui.platform.IosSecretStore
import com.vocabolt.ui.platform.IosShareCardRenderer
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSUserDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosParityTest {

    @Test
    fun shareCardRendererProducesValidPngForAllTypes() {
        val stats = DashboardStats(
            learned = 42,
            streak = 7,
            bestStreak = 14,
            freezesLeft = 2,
            weekCurrent = 120,
            weekPrevious = 90,
            monthCurrent = 410,
            totalReviews = 100,
            correctReviews = 88
        )
        val badges = listOf(
            BadgeState(id = "streak", title = "Ateşli", level = 2, value = 7, nextTarget = 14)
        )
        for (type in ShareCardType.entries) {
            val content = ShareCardContent.fromStats(
                type = type,
                stats = stats,
                badges = badges,
                includeWords = false
            )
            assertTrue(content.optionalWords.isEmpty())
            val bytes = IosShareCardRenderer.renderPngBytes(content)
            assertTrue(bytes.size > 1000, "PNG should be non-trivial for $type (got ${bytes.size})")
            assertEquals(0x89.toByte(), bytes[0])
            assertEquals(0x50.toByte(), bytes[1])
            assertEquals(0x4E.toByte(), bytes[2])
            assertEquals(0x47.toByte(), bytes[3])
        }
    }

    @Test
    fun driveClientRejectsDisallowedHostsAndCleartextHttp() = runTest {
        val badHostClient = IosDriveAppDataClient(
            accessTokenProvider = { "unused" },
            baseUrl = "https://evil.example.com"
        )
        assertFailsWith<IllegalArgumentException> {
            badHostClient.listFiles()
        }
        val httpClient = IosDriveAppDataClient(
            accessTokenProvider = { "unused" },
            baseUrl = "http://www.googleapis.com"
        )
        assertFailsWith<IllegalArgumentException> {
            httpClient.listFiles()
        }
    }

    @Test
    fun prefsStorePersistsStoryPlansSyncChecksumsAndProxyUrl() {
        val suite = "com.vocabolt.ios.paritytest"
        val defaults = NSUserDefaults(suiteName = suite)
        defaults.removePersistentDomainForName(suite)
        val secrets = IosSecretStore(service = "com.vocabolt.ios.paritytest")
        val prefs = IosPrefsStore(secrets, defaults)

        try {
            prefs.addRecentStoryPlanKey("mystery|cafe|rain")
            prefs.addRecentStoryPlanKey("scifi|lab|storm")
            val deviceId = prefs.getOrCreateSyncDeviceId()
            assertTrue(deviceId.startsWith("ios-"))

            prefs.setSyncConnected("user@example.com")
            prefs.setLastSyncSuccess(123456L, mapOf("f1" to "md5a", "f2" to "md5b"))
            assertTrue(prefs.setAiProxyUrl("https://proxy.vocabolt.example/").isSuccess)
            assertTrue(prefs.setAiProxyUrl("http://insecure.example").isFailure)

            val reloaded = IosPrefsStore(secrets, defaults).settings.value
            assertEquals(listOf("mystery|cafe|rain", "scifi|lab|storm"), reloaded.recentStoryPlanKeys)
            assertEquals(deviceId, reloaded.syncDeviceId)
            assertTrue(reloaded.syncEnabled)
            assertEquals(123456L, reloaded.lastSyncAt)
            assertEquals(mapOf("f1" to "md5a", "f2" to "md5b"), reloaded.syncCachedChecksums)
            assertEquals("https://proxy.vocabolt.example", reloaded.aiProxyUrl)

            prefs.setSyncDisconnected()
            val afterDisconnect = IosPrefsStore(secrets, defaults).settings.value
            assertFalse(afterDisconnect.syncEnabled)
            assertTrue(afterDisconnect.syncCachedChecksums.isEmpty())
        } finally {
            defaults.removePersistentDomainForName(suite)
        }
    }
}
