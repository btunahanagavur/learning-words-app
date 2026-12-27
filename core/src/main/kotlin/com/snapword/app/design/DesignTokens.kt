package com.snapword.app.design

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Platform-bağımsız VocaBolt tasarım sabitleri (Android ve Windows Desktop ortak kaynağı).
 * Nötr kömür (koyu) / sıcak açık (açık) yüzeyler + tek vurgu rengi olarak #FFC531 sarısı kullanılır.
 */
object DesignTokens {

    data class Palette(
        val bg: Long,
        val panel: Long,
        val raised: Long,
        val line: Long,
        val text: Long,
        val dim: Long,
        val accent: Long,
        val accentHover: Long,
        val accentText: Long,
        val onAccent: Long,
        val ok: Long,
        val okSoft: Long,
        val bad: Long,
        val badSoft: Long
    )

    val Dark = Palette(
        bg = 0xFF141414L,
        panel = 0xFF1D1D1DL,
        raised = 0xFF292929L,
        line = 0xFF333333L,
        text = 0xFFF5F5F3L,
        dim = 0xFFA3A3A0L,
        accent = 0xFFFFC531L,
        accentHover = 0xFFFFD054L,
        accentText = 0xFFFFC531L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF5CCB7FL,
        okSoft = 0x265CCB7FL,
        bad = 0xFFFF6B5EL,
        badSoft = 0x26FF6B5EL
    )

    val Amoled = Palette(
        bg = 0xFF000000L,
        panel = 0xFF121212L,
        raised = 0xFF1E1E1EL,
        line = 0xFF2A2A2AL,
        text = 0xFFF5F5F3L,
        dim = 0xFFA3A3A0L,
        accent = 0xFFFFC531L,
        accentHover = 0xFFFFD054L,
        accentText = 0xFFFFC531L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF5CCB7FL,
        okSoft = 0x265CCB7FL,
        bad = 0xFFFF6B5EL,
        badSoft = 0x26FF6B5EL
    )

    val Light = Palette(
        bg = 0xFFFAFAF8L,
        panel = 0xFFFFFFFFL,
        raised = 0xFFEFEFECL,
        line = 0xFFDEDEDAL,
        text = 0xFF171717L,
        dim = 0xFF5F5F5BL,
        accent = 0xFFFFC531L,
        accentHover = 0xFFF0B41FL,
        accentText = 0xFF7A5600L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF1E7A3EL,
        okSoft = 0x1A1E7A3EL,
        bad = 0xFFC0362CL,
        badSoft = 0x1AC0362CL
    )

    const val CONTROL_RADIUS_DP = 6
    const val PANEL_RADIUS_DP = 8
    const val DIALOG_RADIUS_DP = 10

    const val MOTION_FAST_MS = 120
    const val MOTION_NORMAL_MS = 160

    /** WCAG 2.1 göreli parlaklık ve kontrast oranı (opak ARGB renkler için). */
    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        val r = channelToLinear(((argb shr 16) and 0xFFL) / 255.0)
        val g = channelToLinear(((argb shr 8) and 0xFFL) / 255.0)
        val b = channelToLinear((argb and 0xFFL) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun channelToLinear(v: Double): Double =
        if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}
