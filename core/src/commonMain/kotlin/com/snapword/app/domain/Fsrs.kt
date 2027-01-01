package com.snapword.app.domain

import com.snapword.app.platform.nowMillis
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Saf KMP FSRS-4.5 aralıklı tekrar motoru (Room/SQLite v5 şeması değişmez).
 * - Stability (S): mevcut `srsInterval` (gün) üzerinden taşınır.
 * - Difficulty (D ∈ [1.0, 10.0]): mevcut `srsEase` ([MIN_EASE..MAX_EASE]) ile kayıpsız eşlenir.
 */
object Fsrs {
    const val MIN_EASE = 1.3
    const val DEFAULT_EASE = 2.5
    const val MAX_EASE = 3.2
    const val MIN_DIFFICULTY = 1.0
    const val MAX_DIFFICULTY = 10.0
    const val DESIRED_RETENTION = 0.92
    /** Sınava hazırlananlar için hiçbir kelime bir yıldan uzun süre kaybolmaz. */
    const val MAX_INTERVAL_DAYS = 365

    private const val FACTOR = 19.0 / 81.0
    private const val DECAY = -0.5
    private const val AGAIN_DELAY_MS = 10L * 60 * 1000

    // Canonical FSRS-4.5 weights
    private val W = doubleArrayOf(
        0.4, 0.6, 2.4, 5.8,
        4.93, 0.94, 0.86, 0.01,
        1.49, 0.14, 0.94,
        2.18, 0.05, 0.34, 1.26,
        0.29, 2.61
    )

    /** FSRS-4.5 unutma eğrisi: `R(t, S) = (1 + 19/81 * t/S)^(-0.5)`. */
    fun retrievability(elapsedDays: Double, stabilityDays: Double): Double {
        if (stabilityDays <= 0.0) return 0.0
        val t = max(0.0, elapsedDays)
        return (1.0 + FACTOR * t / stabilityDays).pow(DECAY)
    }

    /** İstenen hatırlama oranına (`DESIRED_RETENTION`) göre sonraki tekrar aralığı (gün). */
    fun nextInterval(stabilityDays: Double, desiredRetention: Double = DESIRED_RETENTION): Int {
        if (stabilityDays <= 0.0) return 1
        val r = desiredRetention.coerceIn(0.70, 0.97)
        val raw = stabilityDays / FACTOR * (r.pow(1.0 / DECAY) - 1.0)
        return max(1, raw.roundToInt())
    }

    /**
     * Sütunda kararlılık değil aralık saklanır. [nextInterval] işleminin tersi alınmazsa
     * her tekrarda kararlılık yaklaşık %23 eksik hesaplanır ve kelimeler gereğinden sık sorulur.
     */
    fun stabilityOf(intervalDays: Int, desiredRetention: Double = DESIRED_RETENTION): Double {
        val r = desiredRetention.coerceIn(0.70, 0.97)
        return max(0.5, intervalDays * FACTOR / (r.pow(1.0 / DECAY) - 1.0))
    }

    fun easeToDifficulty(ease: Double): Double {
        val e = ease.coerceIn(MIN_EASE, MAX_EASE)
        return (MIN_DIFFICULTY + (MAX_EASE - e) / (MAX_EASE - MIN_EASE) * (MAX_DIFFICULTY - MIN_DIFFICULTY))
            .coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
    }

    fun difficultyToEase(difficulty: Double): Double {
        val d = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
        return (MAX_EASE - (d - MIN_DIFFICULTY) / (MAX_DIFFICULTY - MIN_DIFFICULTY) * (MAX_EASE - MIN_EASE))
            .coerceIn(MIN_EASE, MAX_EASE)
    }

    private fun updatedEase(currentEase: Double, grade: Srs.Grade): Double {
        val d0 = easeToDifficulty(currentEase)
        val nextD = when (grade) {
            Srs.Grade.AGAIN -> d0 + 1.0
            Srs.Grade.HARD -> d0 + 0.5
            Srs.Grade.GOOD -> d0
            Srs.Grade.EASY -> d0 - 0.75
        }.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
        val rawEase = when (grade) {
            Srs.Grade.AGAIN -> currentEase - 0.2
            Srs.Grade.HARD -> currentEase - 0.15
            Srs.Grade.GOOD -> difficultyToEase(nextD)
            Srs.Grade.EASY -> currentEase + 0.15
        }
        return rawEase.coerceIn(MIN_EASE, MAX_EASE)
    }

    private fun stabilityOnRecall(difficulty: Double, stability: Double, retrievability: Double, grade: Srs.Grade): Double {
        val hardPenalty = if (grade == Srs.Grade.HARD) W[15] else 1.0
        val easyBonus = if (grade == Srs.Grade.EASY) W[16] else 1.0
        val growth = exp(W[8]) *
            (11.0 - difficulty) *
            stability.pow(-W[9]) *
            (exp((1.0 - retrievability) * W[10]) - 1.0) *
            hardPenalty *
            easyBonus
        return max(0.5, stability * (1.0 + growth))
    }

    private fun stabilityOnLapse(difficulty: Double, stability: Double, retrievability: Double): Double {
        val postLapse = W[11] *
            difficulty.pow(-W[12]) *
            ((stability + 1.0).pow(W[13]) - 1.0) *
            exp((1.0 - retrievability) * W[14])
        return postLapse.coerceIn(0.5, max(0.5, stability))
    }

    fun schedule(
        entry: WordEntry,
        grade: Srs.Grade,
        now: Long = nowMillis(),
        desiredRetention: Double = DESIRED_RETENTION
    ): Srs.Result {
        val currentEase = entry.srsEase.coerceIn(MIN_EASE, MAX_EASE)
        val difficulty = easeToDifficulty(currentEase)
        val nextEase = updatedEase(currentEase, grade)
        val isNew = entry.srsReps == 0 || entry.srsInterval <= 0

        if (grade == Srs.Grade.AGAIN) {
            return Srs.Result(
                interval = 0,
                ease = nextEase,
                reps = 0,
                dueAt = now + AGAIN_DELAY_MS,
                learned = false
            )
        }

        if (isNew) {
            val initInterval = when (grade) {
                Srs.Grade.HARD -> 1
                Srs.Grade.GOOD -> 1
                Srs.Grade.EASY -> 4
                Srs.Grade.AGAIN -> 0
            }
            return Srs.Result(
                interval = initInterval,
                ease = nextEase,
                reps = 1,
                dueAt = now + initInterval * Srs.DAY_MS,
                learned = initInterval >= Srs.LEARNED_THRESHOLD_DAYS
            )
        }

        val stability = stabilityOf(entry.srsInterval, desiredRetention)
        val elapsedDays = if (entry.lastReviewedAt > 0L) {
            max(0.0, (now - entry.lastReviewedAt) / Srs.DAY_MS.toDouble())
        } else {
            entry.srsInterval.toDouble()
        }
        val r = retrievability(elapsedDays, stability)
        val nextStability = stabilityOnRecall(difficulty, stability, r, grade)
        val computed = nextInterval(nextStability, desiredRetention)
        val interval = when (grade) {
            Srs.Grade.HARD -> max(1, maxOf((entry.srsInterval * 1.2).roundToInt(), minOf(computed, entry.srsInterval + 2)))
            Srs.Grade.GOOD -> max(entry.srsInterval + 1, computed)
            Srs.Grade.EASY -> max(entry.srsInterval + 2, computed)
            Srs.Grade.AGAIN -> 0
        }.coerceAtMost(MAX_INTERVAL_DAYS)

        return Srs.Result(
            interval = interval,
            ease = nextEase,
            reps = entry.srsReps + 1,
            dueAt = now + interval * Srs.DAY_MS,
            learned = interval >= Srs.LEARNED_THRESHOLD_DAYS
        )
    }

    /** Unutma sonrası kalan tahmini kararlılık (test ve raporlama için). */
    fun lapseStability(entry: WordEntry, now: Long): Double {
        val stability = stabilityOf(entry.srsInterval)
        val difficulty = easeToDifficulty(entry.srsEase)
        val elapsed = if (entry.lastReviewedAt > 0L) max(0.0, (now - entry.lastReviewedAt) / Srs.DAY_MS.toDouble()) else entry.srsInterval.toDouble()
        return stabilityOnLapse(difficulty, stability, retrievability(elapsed, stability))
    }
}
