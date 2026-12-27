package com.vocabolt.desktop

import com.vocabolt.desktop.platform.PopupPositioner
import com.vocabolt.desktop.platform.WorkArea
import org.junit.Assert.assertEquals
import org.junit.Test

class PopupPositionerTest {

    @Test
    fun positionsBelowRightNormallyAndFlipsNearEdges() {
        val primary = WorkArea(0, 0, 1920, 1040)
        assertEquals(314 to 214, PopupPositioner.computePopupOrigin(300, 200, 440, 500, primary))

        // Near bottom-right corner -> flips left & above cursor
        val (brX, brY) = PopupPositioner.computePopupOrigin(1900, 1020, 440, 500, primary)
        assertEquals(1900 - 440 - 14, brX)
        assertEquals(1020 - 500 - 14, brY)

        // Near top-left corner -> clamps to work area start
        assertEquals(14 to 14, PopupPositioner.computePopupOrigin(0, 0, 440, 500, primary))
    }

    @Test
    fun handlesNegativeXSecondaryMonitorAndScaledWorkArea() {
        // Left monitor at 125% scaling mapped to negative logical coordinates
        val leftMon = WorkArea(-1536, 0, 0, 824)
        val (x, y) = PopupPositioner.computePopupOrigin(-100, 700, 440, 500, leftMon)
        assertEquals(-100 - 440 - 14, x)
        assertEquals(700 - 500 - 14, y)

        // Clamped strictly inside left monitor
        val (cx, cy) = PopupPositioner.computePopupOrigin(-1530, 820, 440, 500, leftMon)
        assertEquals(-1516, cx)
        assertEquals(820 - 500 - 14, cy)
    }
}
