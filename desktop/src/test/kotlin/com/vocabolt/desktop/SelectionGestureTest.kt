package com.vocabolt.desktop

import com.vocabolt.desktop.platform.SelectionGesture
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionGestureTest {
    private fun SelectionGesture.click(x: Int, y: Int, at: Long, toX: Int = x, text: Boolean = true): Boolean {
        update(true, x, y, text, at)
        return update(false, toX, y, text, at + 40)
    }

    @Test fun dragOverTextShowsBolt() = assertTrue(SelectionGesture().click(100, 50, 0, toX = 180))
    @Test fun dragWithArrowCursorDoesNot() = assertFalse(SelectionGesture().click(100, 50, 0, toX = 180, text = false))
    @Test fun singleClickDoesNotDoubleClickDoes() {
        val g = SelectionGesture()
        assertFalse(g.click(100, 50, 0)); assertTrue(g.click(101, 50, 200))
        assertFalse(g.click(101, 50, 300)) // Üçüncü tık yeni bir çift tık sayılmaz
        assertFalse(g.click(100, 50, 5_000)); assertFalse(g.click(100, 50, 6_000)); assertFalse(g.click(400, 50, 6_100))
    }
}
