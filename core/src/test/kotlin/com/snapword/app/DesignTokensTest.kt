package com.snapword.app

import com.snapword.app.design.DesignTokens
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTokensTest {

    private fun checkPalette(name: String, p: DesignTokens.Palette) {
        val pairs = listOf(
            "text/bg" to (p.text to p.bg),
            "text/panel" to (p.text to p.panel),
            "dim/bg" to (p.dim to p.bg),
            "dim/panel" to (p.dim to p.panel),
            "onAccent/accent" to (p.onAccent to p.accent),
            "accentText/bg" to (p.accentText to p.bg),
            "accentText/panel" to (p.accentText to p.panel),
            "ok/bg" to (p.ok to p.bg),
            "bad/bg" to (p.bad to p.bg)
        )
        for ((label, pair) in pairs) {
            val ratio = DesignTokens.contrastRatio(pair.first, pair.second)
            assertTrue("$name $label contrast ratio $ratio < 4.5", ratio >= 4.5)
        }
    }

    @Test fun darkPaletteMeetsWcagAa() = checkPalette("Dark", DesignTokens.Dark)
    @Test fun amoledPaletteMeetsWcagAa() = checkPalette("Amoled", DesignTokens.Amoled)
    @Test fun lightPaletteMeetsWcagAa() = checkPalette("Light", DesignTokens.Light)
}
