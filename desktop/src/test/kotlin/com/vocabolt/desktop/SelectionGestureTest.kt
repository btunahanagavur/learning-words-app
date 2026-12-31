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

    @Test fun dragStartingOffTextEnteringIBeamShowsBolt() {
        val g = SelectionGesture()
        assertFalse(g.update(true, 100, 50, textCursor = false, now = 0))
        assertFalse(g.update(true, 112, 50, textCursor = true, now = 20))
        assertTrue(g.update(false, 160, 50, textCursor = true, now = 40))
    }

    @Test fun dragAcrossHyperlinkShowsBolt() {
        val g = SelectionGesture()
        assertFalse(g.update(true, 100, 50, textCursor = false, now = 0, linkCursor = true))
        assertTrue(g.update(false, 180, 50, textCursor = false, now = 40, linkCursor = true))
    }

    @Test fun doubleClickOnHyperlinkShowsBoltButSingleDoesNot() {
        val g = SelectionGesture()
        assertFalse(g.update(true, 100, 50, textCursor = false, now = 0, linkCursor = true))
        assertFalse(g.update(false, 100, 50, textCursor = false, now = 30, linkCursor = true))
        assertFalse(g.update(true, 102, 50, textCursor = false, now = 200, linkCursor = true))
        assertTrue(g.update(false, 102, 50, textCursor = false, now = 230, linkCursor = true))
    }

    @Test fun shortNinePxDragOverTextShowsBolt() =
        assertTrue(SelectionGesture().click(100, 50, 0, toX = 109))

    @Test fun doubleClickWithEightPxDpiJitterShowsBolt() {
        val g = SelectionGesture()
        assertFalse(g.click(100, 50, 0))
        assertTrue(g.click(108, 50, 220))
    }
}
