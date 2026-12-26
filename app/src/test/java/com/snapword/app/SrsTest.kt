package com.snapword.app

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsTest {
    private val dayMs = Srs.DAY_MS
    private val now = 1_700_000_000_000L

    private fun baseWord() = WordEntry(id = 1L, word = "resilient", turkish = "dayanıklı")

    @Test
    fun againResetsRepsAndLowersEase() {
        val w = baseWord().copy(srsInterval = 10, srsReps = 3, srsEase = 2.5)
        val r = Srs.schedule(w, Srs.Grade.AGAIN, now)
        assertEquals(0, r.interval)
        assertEquals(0, r.reps)
        assertEquals(2.3, r.ease, 0.001)
        assertFalse(r.learned)
        assertEquals(now + 10L * 60 * 1000, r.dueAt)
    }

    @Test
    fun easeNeverDropsBelowFloor() {
        val w = baseWord().copy(srsEase = 1.35)
        val r = Srs.schedule(w, Srs.Grade.AGAIN, now)
        assertEquals(1.3, r.ease, 0.001)
    }

    @Test
    fun goodProgressesAndMarksLearnedAt21Days() {
        var w = baseWord()
        var r = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(1, r.interval)
        assertEquals(1, r.reps)

        w = w.copy(srsInterval = r.interval, srsReps = r.reps, srsEase = r.ease)
        r = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(3, r.interval)
        assertEquals(2, r.reps)

        w = w.copy(srsInterval = 10, srsReps = 3, srsEase = 2.5)
        r = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(25, r.interval)
        assertTrue(r.learned)
    }

    @Test
    fun easyBoostsEaseAndInterval() {
        val r = Srs.schedule(baseWord(), Srs.Grade.EASY, now)
        assertEquals(4, r.interval)
        assertEquals(2.65, r.ease, 0.001)
    }

    @Test
    fun dueLabelAndPreviewFormatCorrectly() {
        val learned = baseWord().copy(learned = true)
        assertEquals("Öğrenildi", Srs.dueLabel(learned, now))

        val due = baseWord().copy(dueAt = now - 1000L)
        assertEquals("Tekrar zamanı", Srs.dueLabel(due, now))

        val tomorrow = baseWord().copy(dueAt = now + dayMs + 1000L)
        assertEquals("Yarın tekrar", Srs.dueLabel(tomorrow, now))

        assertEquals("10 dk", Srs.preview(baseWord(), Srs.Grade.AGAIN, now))
        assertEquals("1 gün", Srs.preview(baseWord(), Srs.Grade.GOOD, now))
        assertEquals("4 gün", Srs.preview(baseWord(), Srs.Grade.EASY, now))
    }
}
