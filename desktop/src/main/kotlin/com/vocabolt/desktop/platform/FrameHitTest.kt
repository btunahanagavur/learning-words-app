package com.vocabolt.desktop.platform

import kotlin.math.roundToInt

/**
 * Windows özel çerçevesiz pencere (WM_NCHITTEST) geometri sınıflandırması ve COLORREF dönüşümü.
 * Saf Kotlin olduğu için Linux ortamında JUnit ile doğrudan test edilir.
 */
object FrameHitTest {
    const val HTTRANSPARENT = -1
    const val HTCLIENT = 1
    const val HTCAPTION = 2
    const val HTLEFT = 10
    const val HTRIGHT = 11
    const val HTTOP = 12
    const val HTTOPLEFT = 13
    const val HTTOPRIGHT = 14
    const val HTBOTTOM = 15
    const val HTBOTTOMLEFT = 16
    const val HTBOTTOMRIGHT = 17

    fun classify(
        x: Int,
        y: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        isMaximized: Boolean,
        dpiScale: Double,
        titleBarHeightDp: Int = 36,
        controlsWidthDp: Int = 138,
        borderDp: Int = 6
    ): Int {
        val safeScale = if (dpiScale.isFinite() && dpiScale > 0.0) dpiScale else 1.0
        val borderPx = (borderDp * safeScale).roundToInt().coerceAtLeast(5)
        val titleHeightPx = (titleBarHeightDp * safeScale).roundToInt().coerceAtLeast(24)
        val controlsWidthPx = (controlsWidthDp * safeScale).roundToInt().coerceAtLeast(0)

        if (!isMaximized) {
            val onLeft = x in left until (left + borderPx)
            val onRight = x in (right - borderPx) until right
            val onTop = y in top until (top + borderPx)
            val onBottom = y in (bottom - borderPx) until bottom

            when {
                onTop && onLeft -> return HTTOPLEFT
                onTop && onRight -> return HTTOPRIGHT
                onBottom && onLeft -> return HTBOTTOMLEFT
                onBottom && onRight -> return HTBOTTOMRIGHT
                onTop -> return HTTOP
                onBottom -> return HTBOTTOM
                onLeft -> return HTLEFT
                onRight -> return HTRIGHT
            }
        }

        val inTitleBand = y in top until (top + titleHeightPx)
        val inDragWidth = x in left until (right - controlsWidthPx)
        return if (inTitleBand && inDragWidth) HTCAPTION else HTCLIENT
    }

    fun decodeScreenCoords(lParam: Long): Pair<Int, Int> {
        val x = (lParam and 0xFFFFL).toShort().toInt()
        val y = ((lParam ushr 16) and 0xFFFFL).toShort().toInt()
        return x to y
    }

    /** ARGB (0xAARRGGBB) -> Win32 COLORREF (0x00BBGGRR). */
    fun toColorRef(argb: Long): Int {
        val r = ((argb ushr 16) and 0xFFL).toInt()
        val g = ((argb ushr 8) and 0xFFL).toInt()
        val b = (argb and 0xFFL).toInt()
        return (b shl 16) or (g shl 8) or r
    }
}
