package com.snapword.app.domain.study

import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlin.math.roundToInt

data class StubbornWord(
    val entry: WordEntry,
    val forgotCount: Int
)

data class LearningReport(
    val windowDays: Int = WINDOW_DAYS.toInt(),
    val answerCount: Int = 0,
    val knewCount: Int = 0,
    val forgotCount: Int = 0,
    val hasEnoughData: Boolean = false,
    val recallRatePct: Int? = null,
    val stubbornWords: List<StubbornWord> = emptyList(),
    val medianForgetDays: Double? = null
) {
    companion object {
        const val MIN_ANSWERS = 20
        const val WINDOW_DAYS = 30L
        const val RESULT_KNEW = "knew"
        const val RESULT_FORGOT = "forgot"
        const val RESULT_MISSING = "missing"

        /**
         * Son 30 günlük RecallGate cevaplarından kullanıcının kendi öğrenme karnesini hesaplar.
         * En az 20 cevap yoksa yanıltıcı yüzde üretmez (`hasEnoughData = false`).
         */
        fun compute(
            events: List<LookupEventRecord>,
            wordsByLower: Map<String, WordEntry>,
            now: Long
        ): LearningReport {
            val cutoff = now - WINDOW_DAYS * Srs.DAY_MS
            val sorted = events.sortedWith(compareBy<LookupEventRecord> { it.at }.thenBy { it.id })
            val lastSeenByWord = HashMap<String, Long>()
            var knew = 0
            var forgot = 0
            val forgotCounts = HashMap<String, Int>()
            val forgetGapDays = ArrayList<Double>()

            for (ev in sorted) {
                val key = SearchFold.normalizeKey(ev.wordLower)
                if (key.isEmpty()) continue
                val inWindow = ev.at >= cutoff && ev.at <= now
                val prevAt = lastSeenByWord[key]
                if (inWindow) {
                    when (ev.result) {
                        RESULT_KNEW -> knew++
                        RESULT_FORGOT -> {
                            forgot++
                            forgotCounts[key] = (forgotCounts[key] ?: 0) + 1
                            val baseline = prevAt ?: wordsByLower[key]?.let { entry ->
                                maxOf(entry.lastReviewedAt, entry.createdAt).takeIf { it > 0L }
                            }
                            if (baseline != null && ev.at > baseline) {
                                forgetGapDays.add((ev.at - baseline).toDouble() / Srs.DAY_MS.toDouble())
                            }
                        }
                    }
                }
                if (ev.at > 0L && (prevAt == null || ev.at > prevAt) && ev.result != RESULT_MISSING) {
                    lastSeenByWord[key] = ev.at
                }
            }

            val total = knew + forgot
            if (total < MIN_ANSWERS) {
                return LearningReport(
                    answerCount = total,
                    knewCount = knew,
                    forgotCount = forgot,
                    hasEnoughData = false
                )
            }

            val recallPct = ((knew * 100.0) / total).roundToInt().coerceIn(0, 100)
            val stubborn = forgotCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .mapNotNull { (key, count) ->
                    wordsByLower[key]?.let { StubbornWord(entry = it, forgotCount = count) }
                }
                .take(5)

            val median = if (forgetGapDays.isEmpty()) {
                null
            } else {
                forgetGapDays.sort()
                val mid = forgetGapDays.size / 2
                if (forgetGapDays.size % 2 == 1) {
                    forgetGapDays[mid]
                } else {
                    (forgetGapDays[mid - 1] + forgetGapDays[mid]) / 2.0
                }
            }

            return LearningReport(
                answerCount = total,
                knewCount = knew,
                forgotCount = forgot,
                hasEnoughData = true,
                recallRatePct = recallPct,
                stubbornWords = stubborn,
                medianForgetDays = median
            )
        }
    }
}
