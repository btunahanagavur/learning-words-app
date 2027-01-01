package com.snapword.app

import com.snapword.app.domain.Fsrs
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FsrsTest {
    private val now = 1_800_000_000_000L

    @Test
    fun forgettingCurveDecaysMonotonically() {
        val r0 = Fsrs.retrievability(elapsedDays = 0.0, stabilityDays = 10.0)
        val r5 = Fsrs.retrievability(elapsedDays = 5.0, stabilityDays = 10.0)
        val r10 = Fsrs.retrievability(elapsedDays = 10.0, stabilityDays = 10.0)
        val r30 = Fsrs.retrievability(elapsedDays = 30.0, stabilityDays = 10.0)
        assertEquals(1.0, r0, 0.0001)
        assertTrue(r0 > r5 && r5 > r10 && r10 > r30)
        assertEquals(0.90, r10, 0.01)
    }

    @Test
    fun storedIntervalConvertsBackToStability() {
        for (days in listOf(3, 10, 45, 200)) {
            val s = Fsrs.stabilityOf(days)
            assertEquals(days, Fsrs.nextInterval(s))
            assertEquals(Fsrs.DESIRED_RETENTION, Fsrs.retrievability(days.toDouble(), s), 0.0001)
        }
    }

    @Test
    fun intervalNeverExceedsOneYear() {
        val old = WordEntry(word = "anchor", turkish = "çapa", srsInterval = 360, srsReps = 12, srsEase = 3.2, lastReviewedAt = now - 360 * Srs.DAY_MS)
        for (g in listOf(Srs.Grade.HARD, Srs.Grade.GOOD, Srs.Grade.EASY)) assertEquals(Fsrs.MAX_INTERVAL_DAYS, Fsrs.schedule(old, g, now).interval)
    }

    @Test
    fun easeAndDifficultyMapRoundTripLosslessly() {
        for (e in listOf(1.3, 1.8, 2.5, 2.9, 3.2)) {
            val d = Fsrs.easeToDifficulty(e)
            assertTrue(d in Fsrs.MIN_DIFFICULTY..Fsrs.MAX_DIFFICULTY)
            assertEquals(e, Fsrs.difficultyToEase(d), 0.0001)
        }
    }

    @Test
    fun overdueRecallGetsStrongerStabilityBoostThanOnTimeRecall() {
        val onTime = WordEntry(
            word = "resilient",
            turkish = "dayanıklı",
            srsInterval = 7,
            srsReps = 2,
            srsEase = 2.5,
            lastReviewedAt = now - 7 * Srs.DAY_MS
        )
        val overdue = onTime.copy(lastReviewedAt = now - 25 * Srs.DAY_MS)
        val rOnTime = Fsrs.schedule(onTime, Srs.Grade.GOOD, now)
        val rOverdue = Fsrs.schedule(overdue, Srs.Grade.GOOD, now)
        assertTrue(
            rOverdue.interval > rOnTime.interval,
            "Overdue recall (${rOverdue.interval}d) should beat on-time (${rOnTime.interval}d)"
        )
    }

    @Test
    fun difficultyAdjustsWithGradesAndRespectsBounds() {
        val base = WordEntry(word = "vivid", turkish = "canlı", srsInterval = 5, srsReps = 2, srsEase = 2.5)
        val again = Fsrs.schedule(base, Srs.Grade.AGAIN, now)
        val hard = Fsrs.schedule(base, Srs.Grade.HARD, now)
        val easy = Fsrs.schedule(base, Srs.Grade.EASY, now)
        assertTrue(again.ease < base.srsEase)
        assertTrue(hard.ease < base.srsEase)
        assertTrue(easy.ease > base.srsEase)
        assertEquals(0, again.interval)
        assertEquals(0, again.reps)
        assertFalse(again.learned)
    }

    @Test
    fun lapseStabilityDropsGracefullyWithoutZeroing() {
        val mature = WordEntry(
            word = "anchor",
            turkish = "çapa",
            srsInterval = 30,
            srsReps = 5,
            srsEase = 2.5,
            lastReviewedAt = now - 30 * Srs.DAY_MS
        )
        val postLapse = Fsrs.lapseStability(mature, now)
        assertTrue(postLapse >= 0.5 && postLapse < mature.srsInterval)
    }
}
