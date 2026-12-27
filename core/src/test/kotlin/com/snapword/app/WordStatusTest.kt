package com.snapword.app

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.markedLearned
import com.snapword.app.domain.requeued
import com.snapword.app.domain.status
import com.snapword.app.domain.statusCounts
import com.snapword.app.domain.study.SessionPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordStatusTest {
    private val now = 1_800_000_000_000L

    @Test fun statusFollowsSingleSourceOfTruthRule() {
        val paused = WordEntry(id = 1, word = "a", turkish = "a", suspended = true, learned = true, dueAt = now - 10)
        val learned = WordEntry(id = 2, word = "b", turkish = "b", learned = true, dueAt = now + Srs.DAY_MS)
        val learnedButDue = WordEntry(id = 3, word = "c", turkish = "c", learned = true, dueAt = now - 1)
        val queued = WordEntry(id = 4, word = "d", turkish = "d", dueAt = now)
        val learning = WordEntry(id = 5, word = "e", turkish = "e", learned = false, dueAt = now + Srs.DAY_MS)

        assertEquals(WordStatus.PAUSED, paused.status(now))
        assertEquals(WordStatus.LEARNED, learned.status(now))
        assertEquals(WordStatus.QUEUED, learnedButDue.status(now))
        assertEquals(WordStatus.QUEUED, queued.status(now))
        assertEquals(WordStatus.LEARNING, learning.status(now))

        val counts = listOf(paused, learned, learnedButDue, queued, learning).statusCounts(now)
        assertEquals(5, counts.total)
        assertEquals(2, counts.queued)
        assertEquals(1, counts.learning)
        assertEquals(1, counts.learned)
        assertEquals(1, counts.paused)
        assertEquals(counts.total, counts.queued + counts.learning + counts.learned + counts.paused)
    }

    @Test fun requeuedAndMarkedLearnedTransitionsWork() {
        val paused = WordEntry(id = 1, word = "resilient", turkish = "dayanıklı", suspended = true, learned = true, dueAt = now + 10_000L)
        val rq = paused.requeued(now)
        assertFalse(rq.suspended)
        assertFalse(rq.learned)
        assertEquals(now, rq.dueAt)
        assertEquals(WordStatus.QUEUED, rq.status(now))

        val ml = rq.markedLearned(now)
        assertFalse(ml.suspended)
        assertTrue(ml.learned)
        assertTrue(ml.srsInterval >= Srs.LEARNED_THRESHOLD_DAYS)
        assertEquals(WordStatus.LEARNED, ml.status(now))
    }

    @Test fun requeuedPreventsInstantReturnToLearnedAndIsIdempotent() {
        // 1. Hiç çalışılmamış, elle "Öğrendim" denmiş kelime -> 1 gün
        val manualLearned = WordEntry(
            id = 1,
            word = "vivid",
            turkish = "canlı",
            lastReviewedAt = 0L,
            dueAt = now
        ).markedLearned(now)
        val rqManual = manualLearned.requeued(now)
        val goodManual = Srs.schedule(rqManual, Srs.Grade.GOOD, now)
        assertEquals(1, goodManual.interval)
        assertFalse(goodManual.learned)

        // 2. Aralığı 40 gün olan çalışılmış kelime -> 7 gün -> bir GOOD sonrası 18 gün
        val interval40 = WordEntry(
            id = 2,
            word = "anchor",
            turkish = "çapa",
            learned = true,
            srsInterval = 40,
            srsReps = 4,
            srsEase = 2.5,
            lastReviewedAt = now - 40 * Srs.DAY_MS,
            dueAt = now + 5 * Srs.DAY_MS
        )
        val rq40 = interval40.requeued(now)
        assertEquals(7, rq40.srsInterval)
        assertEquals(3, rq40.srsReps)
        val good40 = Srs.schedule(rq40, Srs.Grade.GOOD, now)
        assertEquals(18, good40.interval)
        assertFalse(good40.learned)

        // 3. Aralığı 6 gün olan çalışılmış kelime -> 3 gün -> bir GOOD sonrası 4 gün
        val interval6 = WordEntry(
            id = 3,
            word = "subtle",
            turkish = "ince",
            learned = false,
            srsInterval = 6,
            srsReps = 2,
            srsEase = 2.5,
            lastReviewedAt = now - 6 * Srs.DAY_MS,
            dueAt = now + 2 * Srs.DAY_MS
        )
        val rq6 = interval6.requeued(now)
        assertEquals(3, rq6.srsInterval)
        assertEquals(1, rq6.srsReps)
        val good6 = Srs.schedule(rq6, Srs.Grade.GOOD, now)
        assertEquals(4, good6.interval)
        assertFalse(good6.learned)

        // İki kez "Sıraya al" ilerlemeyi ikinci kez azaltmaz
        assertEquals(rq40, rq40.requeued(now))
        assertEquals(rq6, rq6.requeued(now))
    }

    @Test fun dailyNewLimitZeroMeansUnlimitedAndTotalQueuedReported() {
        assertEquals(Int.MAX_VALUE, SessionPlanner.newLeftToday(dailyNewLimit = 0, introducedToday = 99))
        assertEquals(2, SessionPlanner.newLeftToday(dailyNewLimit = 5, introducedToday = 3))
        assertEquals(0, SessionPlanner.newLeftToday(dailyNewLimit = 5, introducedToday = 8))

        val unlimited = SessionPlanner.counts(dueReviews = 4, unseen = 10, newLeftToday = SessionPlanner.newLeftToday(0, 5), size = 12)
        assertEquals(14, unlimited.totalQueued)
        assertEquals(12, unlimited.total)
        assertEquals(2, unlimited.remainingAfterRound)
        assertTrue(unlimited.minutes >= 1)
    }

    @Test fun dueLabelMatchesStatusTerminology() {
        val paused = WordEntry(word = "a", turkish = "a", suspended = true, dueAt = now)
        val queued = WordEntry(word = "b", turkish = "b", dueAt = now - 5)
        val learned = WordEntry(word = "c", turkish = "c", learned = true, dueAt = now + Srs.DAY_MS * 10)
        assertEquals("Tekrarda yok", Srs.dueLabel(paused, now))
        assertEquals("Sırada", Srs.dueLabel(queued, now))
        assertEquals("Öğrenildi", Srs.dueLabel(learned, now))
    }
}
