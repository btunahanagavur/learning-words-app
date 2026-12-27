package com.vocabolt.desktop

import com.vocabolt.desktop.platform.PopupPositioner
import com.vocabolt.desktop.platform.WorkArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupPositionerTest {

    private fun assertInside(x: Int, y: Int, w: Int, h: Int, area: WorkArea) {
        assertTrue("x=$x < left=${area.left}", x >= area.left)
        assertTrue("y=$y < top=${area.top}", y >= area.top)
        assertTrue("x+w=${x + w} > right=${area.right}", x + w <= area.right)
        assertTrue("y+h=${y + h} > bottom=${area.bottom}", y + h <= area.bottom)
    }

    @Test
    fun positionsBelowRightNormallyAndStaysInsideAllFourCorners() {
        val w = 440
        val h = 500
        val primary = WorkArea(0, 0, 1920, 1040)
        assertEquals(314 to 214, PopupPositioner.computePopupOrigin(300, 200, w, h, primary))

        listOf(
            0 to 0,
            1919 to 0,
            0 to 1039,
            1919 to 1039
        ).forEach { (cx, cy) ->
            val (x, y) = PopupPositioner.computePopupOrigin(cx, cy, w, h, primary)
            assertInside(x, y, w, h, primary)
        }
    }

    @Test
    fun handlesRightAndLeftScaledSecondaryMonitorsAtAllFourCorners() {
        val w = 440
        val h = 500
        // Right secondary monitor at 125% / 150% logical bounds
        val rightMon125 = WorkArea(1920, 0, 1920 + 1536, 824)
        val rightMon150 = WorkArea(1920, 0, 1920 + 1280, 680)
        // Left secondary monitor at negative logical coordinates
        val leftMon = WorkArea(-1536, 0, 0, 824)

        listOf(rightMon125, rightMon150, leftMon).forEach { mon ->
            val corners = listOf(
                mon.left to mon.top,
                mon.right - 1 to mon.top,
                mon.left to mon.bottom - 1,
                mon.right - 1 to mon.bottom - 1
            )
            corners.forEach { (cx, cy) ->
                val (x, y) = PopupPositioner.computePopupOrigin(cx, cy, w, h, mon)
                assertInside(x, y, w, h, mon)
            }
        }
    }
}
