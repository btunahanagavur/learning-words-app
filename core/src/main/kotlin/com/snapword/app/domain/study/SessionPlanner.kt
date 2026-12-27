package com.snapword.app.domain.study

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

/** Günlük oturumu kurar: önce unutulmak üzere olanlar, araya az sayıda yeni kelime. */
object SessionPlanner {

    /** Ana sayfa, widget ve oturum aynı sayıyı göstersin diye tek hesap burada yapılır. */
    fun counts(dueReviews: Int, unseen: Int, newLeftToday: Int, size: Int): SessionCounts {
        val newBudget = minOf(unseen, newLeftToday).coerceAtLeast(0)
        val fresh = when {
            dueReviews >= size * 2 -> 0 // Birikme varken yeni kelime ekleme
            else -> minOf(newBudget, maxOf(size / 3, size - dueReviews))
        }
        return SessionCounts(reviews = minOf(dueReviews, size - fresh), fresh = fresh)
    }

    fun plan(words: List<WordEntry>, now: Long, newLeftToday: Int, size: Int): List<SessionItem> {
        val due = words.filter { !it.suspended && it.dueAt <= now }
        val (unseen, seen) = due.partition { it.isUnseen }
        val c = counts(seen.size, unseen.size, newLeftToday, size)
        val reviews = seen.sortedBy { it.dueAt }.take(c.reviews).map { SessionItem(it, isNew = false) }
        // Defterde yüzlerce kelime birikse de en çok aranan ve en taze olan öne geçer.
        val fresh = unseen
            .sortedWith(compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.createdAt })
            .take(c.fresh)
            .map { SessionItem(it, isNew = true) }
        return interleave(reviews, fresh)
    }

    private fun interleave(reviews: List<SessionItem>, fresh: List<SessionItem>): List<SessionItem> {
        if (fresh.isEmpty()) return reviews
        val gap = reviews.size / fresh.size
        val out = ArrayList<SessionItem>(reviews.size + fresh.size)
        var r = 0
        for (item in fresh) {
            repeat(gap) { if (r < reviews.size) out += reviews[r++] }
            out += item
        }
        while (r < reviews.size) out += reviews[r++]
        return out
    }

    fun gradeFor(verdict: Verdict, usedHint: Boolean, alreadyKnown: Boolean = false): Srs.Grade = when {
        verdict == Verdict.WRONG -> Srs.Grade.AGAIN
        alreadyKnown -> Srs.Grade.EASY
        usedHint || verdict == Verdict.TYPO -> Srs.Grade.HARD
        else -> Srs.Grade.GOOD
    }
}
