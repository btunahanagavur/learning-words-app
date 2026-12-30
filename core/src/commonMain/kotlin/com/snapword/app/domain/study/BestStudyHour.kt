package com.snapword.app.domain.study

import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.domain.Srs
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class HourBucket(
    val hour: Int,
    val total: Int,
    val correct: Int,
    val smoothedScore: Double = 0.0
) {
    val accuracyPct: Int
        get() = if (total > 0) ((correct * 100.0) / total).roundToInt().coerceIn(0, 100) else 0
}

data class BestHourReport(
    val totalReviewsAnalyzed: Int = 0,
    val hasEnoughData: Boolean = false,
    val bestHour: Int? = null,
    val bestHourAccuracyPct: Int? = null,
    val bestHourReviews: Int = 0,
    val windowStartHour: Int? = null,
    val windowEndHour: Int? = null,
    val buckets: List<HourBucket> = emptyList()
)

@OptIn(ExperimentalTime::class)
object BestStudyHour {
    const val MIN_TOTAL_REVIEWS = 20
    const val MIN_HOUR_REVIEWS = 5
    const val WINDOW_DAYS = 90L
    const val PRIOR_WEIGHT = 5.0

    fun compute(
        reviews: List<ReviewRecord>,
        now: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        windowDays: Long = WINDOW_DAYS
    ): BestHourReport {
        val cutoff = now - windowDays * Srs.DAY_MS
        val totals = IntArray(24)
        val corrects = IntArray(24)
        var analyzed = 0
        var totalCorrect = 0

        for (r in reviews) {
            if (r.undone || r.reviewedAt < cutoff || r.reviewedAt > now) continue
            val hour = Instant.fromEpochMilliseconds(r.reviewedAt).toLocalDateTime(timeZone).hour.coerceIn(0, 23)
            totals[hour]++
            analyzed++
            if (r.correct) {
                corrects[hour]++
                totalCorrect++
            }
        }

        val globalAcc = if (analyzed > 0) totalCorrect.toDouble() / analyzed.toDouble() else 0.0
        val buckets = (0..23).map { h ->
            val t = totals[h]
            val c = corrects[h]
            val smoothed = if (t > 0) {
                (c.toDouble() + PRIOR_WEIGHT * globalAcc) / (t.toDouble() + PRIOR_WEIGHT)
            } else {
                0.0
            }
            HourBucket(hour = h, total = t, correct = c, smoothedScore = smoothed)
        }

        val eligible = buckets.filter { it.total >= MIN_HOUR_REVIEWS }
        if (analyzed < MIN_TOTAL_REVIEWS || eligible.isEmpty()) {
            return BestHourReport(
                totalReviewsAnalyzed = analyzed,
                hasEnoughData = false,
                buckets = buckets
            )
        }

        val winner = eligible.sortedWith(
            compareByDescending<HourBucket> { it.smoothedScore }
                .thenByDescending { it.total }
                .thenBy { abs(it.hour - 18) }
        ).first()

        return BestHourReport(
            totalReviewsAnalyzed = analyzed,
            hasEnoughData = true,
            bestHour = winner.hour,
            bestHourAccuracyPct = winner.accuracyPct,
            bestHourReviews = winner.total,
            windowStartHour = winner.hour,
            windowEndHour = (winner.hour + 2) % 24,
            buckets = buckets
        )
    }

    fun formatHour(hour: Int): String = "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:00"
}
