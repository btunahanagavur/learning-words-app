package com.vocabolt.desktop

import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.util.ShareCardRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.file.Files
import javax.imageio.ImageIO

class Stage7DesktopShareTest {

    @Test
    fun renderPngProducesValid1080x1350Image() {
        val bytes = ShareCardRenderer.renderPng(
            ShareCardContent(
                type = ShareCardType.STREAK,
                headline = "Günlük Seri",
                metric = "14 gün",
                subtitle = "En uzun seri: 14 gün · 2 dondurma"
            )
        )
        assertTrue(bytes.isNotEmpty())
        val img = ImageIO.read(ByteArrayInputStream(bytes))
        assertEquals(1080, img.width)
        assertEquals(1350, img.height)
    }

    @Test
    fun desktopPrefsPersistsMiniCardAndLast20StoryPlans() {
        val dir = Files.createTempDirectory("vb-stage7-prefs-").toFile()
        try {
            val settingsFile = dir.resolve("settings.json")
            val secretStore = DesktopSecretStore(dir.resolve("secret.bin"))
            val store = DesktopPrefsStore(settingsFile, secretStore)

            store.setMiniCardEnabled(true)
            store.setMiniCardAlwaysOnTop(false)
            store.setMiniCardPosition(120, 240)
            store.setLegacyBestStreak(15)
            store.setStreakRuleNoticeSeen(true)
            repeat(25) { i -> store.addRecentStoryPlanKey("g$i|s$i|t$i|n$i") }

            val reloaded = DesktopPrefsStore(settingsFile, secretStore).settings.value
            assertTrue(reloaded.miniCardEnabled)
            assertEquals(false, reloaded.miniCardAlwaysOnTop)
            assertEquals(120, reloaded.miniCardX)
            assertEquals(240, reloaded.miniCardY)
            assertEquals(15, reloaded.legacyBestStreak)
            assertTrue(reloaded.streakRuleNoticeSeen)
            assertEquals(20, reloaded.recentStoryPlanKeys.size)
            assertEquals("g24|s24|t24|n24", reloaded.recentStoryPlanKeys.last())
        } finally {
            dir.deleteRecursively()
        }
    }
}
