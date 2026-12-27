package com.vocabolt.desktop.platform

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameHitTestTest {

    @Test fun classifiesAllEightEdgesAndCorners() {
        val l = 100
        val t = 100
        val r = 1100
        val b = 800
        val s = 1.0

        assertEquals(FrameHitTest.HTTOPLEFT, FrameHitTest.classify(101, 101, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTTOPRIGHT, FrameHitTest.classify(1098, 101, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOMLEFT, FrameHitTest.classify(101, 798, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOMRIGHT, FrameHitTest.classify(1098, 798, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTTOP, FrameHitTest.classify(500, 102, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOM, FrameHitTest.classify(500, 797, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTLEFT, FrameHitTest.classify(102, 400, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTRIGHT, FrameHitTest.classify(1097, 400, l, t, r, b, false, s))
    }

    @Test fun captionStripAndWindowControlsBehaveCorrectly() {
        val l = 0
        val t = 0
        val r = 1000
        val b = 700
        // Left of controls (1000 - 138 = 862) inside 36dp strip
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(300, 18, l, t, r, b, false, 1.0))
        // Inside top-right window controls
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(920, 18, l, t, r, b, false, 1.0))
        // Below title bar
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(300, 80, l, t, r, b, false, 1.0))
    }

    @Test fun maximizedDisablesEdgeResizing() {
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(2, 2, 0, 0, 1920, 1040, true, 1.0))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(2, 500, 0, 0, 1920, 1040, true, 1.0))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(1900, 10, 0, 0, 1920, 1040, true, 1.0))
    }

    @Test fun supports150PercentDpiAndNegativeMultiMonitorCoords() {
        // 150% DPI: border=9px, title=54px, controls=207px
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(-1000, 40, -1920, 0, 0, 1080, false, 1.5))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(-100, 40, -1920, 0, 0, 1080, false, 1.5))
        assertEquals(FrameHitTest.HTLEFT, FrameHitTest.classify(-1915, 400, -1920, 0, 0, 1080, false, 1.5))

        // Signed 16-bit screen coords decode for (-120, -45)
        val x = (-120 and 0xFFFF).toLong()
        val y = (-45 and 0xFFFF).toLong()
        val lParam = x or (y shl 16)
        assertEquals(-120 to -45, FrameHitTest.decodeScreenCoords(lParam))
    }

    @Test fun convertsArgbToWin32ColorRef() {
        // #141414 -> 0x00141414
        assertEquals(0x00141414, FrameHitTest.toColorRef(0xFF141414L))
        // #FFC531 (R=FF, G=C5, B=31) -> COLORREF 0x0031C5FF
        assertEquals(0x0031C5FF, FrameHitTest.toColorRef(0xFFFFC531L))
    }
}
