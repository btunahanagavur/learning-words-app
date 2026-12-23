package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsTest {

    private val dayMs = 24L * 60 * 60 * 1000
    private val now = 1_700_000_000_000L

    private fun baseWord(
        interval: Int = 0,
        ease: Double = Srs.DEFAULT_EASE,
        reps: Int = 0,
        learned: Boolean = false,
        dueAt: Long = now
    ) = WordEntry(
        word = "ubiquitous",
        turkish = "her yerde bulunan",
        exampleEn = "Smartphones are ubiquitous.",
        exampleTr = "Akıllı telefonlar her yerde.",
        srsInterval = interval,
        srsEase = ease,
        srsReps = reps,
        learned = learned,
        dueAt = dueAt
    )

    @Test
    fun againResetsRepsIntervalAndLowersEaseWithFloor() {
        val w = baseWord(interval = 10, ease = 1.4, reps = 4)
        val r = Srs.schedule(w, Srs.Grade.AGAIN, now)
        assertEquals(0, r.interval)
        assertEquals(0, r.reps)
        assertFalse(r.learned)
        assertEquals(1.3, r.ease, 0.0001)
        assertTrue(r.dueAt > now && r.dueAt < now + dayMs)
    }

    @Test
    fun goodProgressesToLearnedThreshold() {
        var w = baseWord()
        val r1 = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(1, r1.interval)
        assertEquals(1, r1.reps)
        assertFalse(r1.learned)

        w = w.copy(srsInterval = r1.interval, srsEase = r1.ease, srsReps = r1.reps)
        val r2 = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(3, r2.interval)
        assertEquals(2, r2.reps)

        w = w.copy(srsInterval = r2.interval, srsEase = r2.ease, srsReps = r2.reps)
        val r3 = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertTrue(r3.interval > r2.interval)

        w = w.copy(srsInterval = r3.interval, srsEase = r3.ease, srsReps = r3.reps)
        val r4 = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertEquals(20, r4.interval)
        assertFalse(r4.learned)

        w = w.copy(srsInterval = r4.interval, srsEase = r4.ease, srsReps = r4.reps)
        val r5 = Srs.schedule(w, Srs.Grade.GOOD, now)
        assertTrue(r5.interval >= Srs.LEARNED_THRESHOLD_DAYS)
        assertTrue(r5.learned)
    }

    @Test
    fun easyJumpsFasterAndIncreasesEase() {
        val w = baseWord()
        val r = Srs.schedule(w, Srs.Grade.EASY, now)
        assertEquals(4, r.interval)
        assertTrue(r.ease > Srs.DEFAULT_EASE)
        assertEquals(1, r.reps)
    }

    @Test
    fun hardIncreasesIntervalSlowlyAndLowersEase() {
        val w = baseWord(interval = 5, ease = 2.5, reps = 2)
        val r = Srs.schedule(w, Srs.Grade.HARD, now)
        assertEquals(6, r.interval)
        assertEquals(2.35, r.ease, 0.0001)
        assertEquals(3, r.reps)
    }

    @Test
    fun formatIntervalAndDueLabelWork() {
        assertEquals("10 dk", Srs.formatInterval(0))
        assertEquals("5 gün", Srs.formatInterval(5))
        assertEquals("2 ay", Srs.formatInterval(60))
        assertTrue(Srs.formatInterval(400).contains("yıl"))

        assertEquals("Öğrenildi", Srs.dueLabel(baseWord(learned = true), now))
        assertEquals("Tekrar zamanı", Srs.dueLabel(baseWord(dueAt = now - 1000), now))
        assertEquals("Bugün tekrar", Srs.dueLabel(baseWord(dueAt = now + 3_600_000), now))
        assertEquals("Yarın tekrar", Srs.dueLabel(baseWord(dueAt = now + dayMs + 1000), now))
        assertEquals("5 gün sonra", Srs.dueLabel(baseWord(dueAt = now + 5 * dayMs + 1000), now))
    }
}
