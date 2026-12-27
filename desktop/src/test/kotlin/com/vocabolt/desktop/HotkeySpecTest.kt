package com.vocabolt.desktop

import com.vocabolt.desktop.platform.HotkeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HotkeySpecTest {

    @Test
    fun parsesAndFormatsDefaultAndPresets() {
        val def = HotkeySpec.parse(HotkeySpec.DEFAULT)
        assertNotNull(def)
        assertEquals("Ctrl+Shift+Space", def!!.format())
        assertFalse(def.isBlocked())
        assertNull(def.validationWarning())

        HotkeySpec.PRESETS.forEach { preset ->
            val spec = HotkeySpec.parse(preset)
            assertNotNull("Failed to parse preset $preset", spec)
            assertFalse(spec!!.isBlocked())
        }
    }

    @Test
    fun blocksTurkishAltGrConflictAndWarnsOnEdgeScreenshotShortcut() {
        val altGr = HotkeySpec.parse("Ctrl+Alt+A")!!
        assertTrue(altGr.isBlocked())
        assertTrue(altGr.validationWarning().orEmpty().contains("AltGr"))

        val edgeShot = HotkeySpec.parse("Ctrl+Shift+S")!!
        assertFalse(edgeShot.isBlocked())
        assertTrue(edgeShot.validationWarning().orEmpty().contains("Edge"))

        val noMod = HotkeySpec.parse("Space")!!
        assertTrue(noMod.isBlocked())
    }
}
