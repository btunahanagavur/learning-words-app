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
