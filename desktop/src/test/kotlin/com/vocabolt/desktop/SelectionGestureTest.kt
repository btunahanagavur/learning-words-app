package com.vocabolt.desktop

import com.vocabolt.desktop.platform.ForegroundWindowInfo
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

    @Test fun suppressesBoltOnChromiumWebPagesOnly() {
        assertTrue(
            ForegroundWindowInfo.shouldSuppressSelectionBolt(
                processName = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
                windowTitle = "Wikipedia - Google Chrome"
            )
        )
        assertTrue(ForegroundWindowInfo.shouldSuppressSelectionBolt("msedge.exe", "GitHub - Microsoft Edge"))
        assertTrue(ForegroundWindowInfo.shouldSuppressSelectionBolt("brave.exe", "News - Brave"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt("chrome.exe", "lecture_notes.pdf - Google Chrome"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt("WINWORD.EXE", "notes.docx - Word"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt("Code.exe", "App.kt - Visual Studio Code"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt("firefox.exe", "Mozilla Firefox"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt("Acrobat.exe", "book.pdf - Adobe Acrobat"))
        assertFalse(ForegroundWindowInfo.shouldSuppressSelectionBolt(null, "Anything"))
    }
}
