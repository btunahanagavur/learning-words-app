package com.snapword.app.domain

import com.snapword.app.data.local.ReviewRecord
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class DayTotal(val date: LocalDate, val answers: Int, val correct: Int)
data class Streak(val current: Int, val best: Int, val freezesLeft: Int, val todayDone: Boolean)

/** Bütün sonuçlar çalışma kaydından hesaplanır, ayrıca saklanmaz. Eşitlenen cihazlar hep aynı seriyi görür. */
object Progress {
    const val ANSWERS_FOR_STREAK = 5
    private const val MAX_FREEZES = 2

    /** 7 aktif günde bir dondurma hakkı kazanılır, kaçan gün hakkı otomatik harcar. */
    fun streak(days: List<DayTotal>, today: LocalDate): Streak {
        val active = days.filter { it.answers >= ANSWERS_FOR_STREAK && it.date <= today }.map { it.date }.toSet()
        if (active.isEmpty()) return Streak(0, 0, 0, false)
        var run = 0; var best = 0; var freezes = 0
        var d = active.min()
        while (d <= today) {
            when {
                d in active -> { run++; best = maxOf(best, run); if (run % 7 == 0) freezes = minOf(MAX_FREEZES, freezes + 1) }
                d == today -> Unit // Gün henüz bitmedi
                freezes > 0 -> freezes--
                else -> { run = 0; freezes = 0 }
            }
            d = d.plus(1, DateTimeUnit.DAY)
        }
        return Streak(run, best, freezes, today in active)
    }

    /** Hafta pazartesi başlar. Önceki dönem aynı gün sayısıyla kıyaslanır, yarım hafta haksız görünmez. */
    fun compareWeek(days: List<DayTotal>, today: LocalDate): Pair<Int, Int> =
        compare(days, today, today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)) { it.minus(7, DateTimeUnit.DAY) }

    fun compareMonth(days: List<DayTotal>, today: LocalDate): Pair<Int, Int> =
        compare(days, today, LocalDate(today.year, today.month, 1)) { it.minus(1, DateTimeUnit.MONTH) }

    private fun compare(days: List<DayTotal>, today: LocalDate, start: LocalDate, back: (LocalDate) -> LocalDate): Pair<Int, Int> {
        fun sum(a: LocalDate, b: LocalDate) = days.filter { it.date in a..b }.sumOf { it.answers }
        return sum(start, today) to sum(back(start), back(today))
    }
}

data class LearnerFacts(
    val learned: Int, val bestStreak: Int, val rescued: Int, val writtenWords: Int,
    val trapsLearned: Int, val fieldsLearned: Map<String, Int>, val longestMemoryDays: Int
) {
    val topField: String?
        get() = fieldsLearned.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
}

data class BadgeState(val id: String, val title: String, val level: Int, val value: Int, val nextTarget: Int?)

/** Rozet tıklamayı değil öğrenmeyi ödüllendirir. Eşikler yalnızca buradan değişir. */
object Badges {
    private class Def(val id: String, val title: String, val steps: List<Int>, val value: (LearnerFacts) -> Int)

    private val DEFS = listOf(
        Def("vocab", "Kelime Avcısı", listOf(10, 50, 100, 250, 500, 1000)) { it.learned },
        Def("streak", "Kararlı", listOf(3, 7, 30, 100, 365)) { it.bestStreak },
        Def("rescue", "Pes Etmeyen", listOf(1, 10, 50)) { it.rescued },            // en az 3 kez bilinemeyip sonra öğrenilen
        Def("memory", "Fil Hafızası", listOf(30, 90, 180)) { it.longestMemoryDays }, // bu kadar gün sonra hatırlanan
        Def("trap", "Tuzak Bozan", listOf(5, 20, 48)) { it.trapsLearned },
        Def("writer", "Cümle Ustası", listOf(5, 25, 100)) { it.writtenWords },
        Def("explorer", "Kâşif", listOf(2, 4, 8)) { f -> f.fieldsLearned.count { it.value >= 10 } }
    )

    fun evaluate(f: LearnerFacts): List<BadgeState> = DEFS.map { d ->
        val v = d.value(f)
        BadgeState(d.id, d.title, d.steps.count { v >= it }, v, d.steps.firstOrNull { v < it })
    }

    fun newlyEarned(before: List<BadgeState>, after: List<BadgeState>): List<BadgeState> {
        val old = before.associate { it.id to it.level }
        return after.filter { it.level > (old[it.id] ?: 0) }
    }
}

object ProgressAnalytics {
    /**
     * Elle "Öğrendim" olarak işaretlenen kelimeler (`markedLearned`) inceleme kaydı/doğru cevap
     * üretmediği için rozet sayısına dahil edilmez.
     */
    fun computeFacts(
        words: List<WordEntry>,
        reviews: List<ReviewRecord>,
        days: List<DayTotal>,
        today: LocalDate,
        fieldByWord: Map<String, List<String>>,
        trapWords: Set<String>,
        legacyBestStreak: Int = 0
    ): LearnerFacts {
        val activeReviews = reviews.filter { !it.undone }
        val reviewedCorrectWordIds = HashSet<Long>()
        var longestMemoryDays = 0
        for (r in activeReviews) {
            if (r.correct) {
                reviewedCorrectWordIds.add(r.wordId)
                if (r.prevInterval > longestMemoryDays) longestMemoryDays = r.prevInterval
            }
        }

        val trapKeys = trapWords.map { SearchFold.normalizeKey(it) }.toSet()
        var learned = 0
        var rescued = 0
        var writtenWords = 0
        var trapsLearned = 0
        val fieldsLearned = LinkedHashMap<String, Int>()

        for (w in words) {
            val genuinelyLearned = w.learned && w.lastReviewedAt > 0L && w.correctCount > 0 && w.id in reviewedCorrectWordIds
            if (!genuinelyLearned) continue
            learned++
            if (w.wrongCount >= 3) rescued++
            if (w.tagList().any { it.equals("yazarken", ignoreCase = true) }) writtenWords++
            val key = SearchFold.normalizeKey(w.word)
            if (key in trapKeys) trapsLearned++
            for (field in fieldByWord[key].orEmpty().distinct()) {
                fieldsLearned[field] = (fieldsLearned[field] ?: 0) + 1
            }
        }

        val streak = Progress.streak(days, today)
        return LearnerFacts(
            learned = learned,
            bestStreak = maxOf(streak.best, legacyBestStreak),
            rescued = rescued,
            writtenWords = writtenWords,
            trapsLearned = trapsLearned,
            fieldsLearned = fieldsLearned,
            longestMemoryDays = longestMemoryDays
        )
    }
}
