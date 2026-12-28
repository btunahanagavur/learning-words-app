package com.snapword.app.domain

import com.snapword.app.platform.nowMillis
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Basitleştirilmiş SM-2 aralıklı tekrar algoritması.
 * Aralık (gün) [LEARNED_THRESHOLD_DAYS] değerine ulaşınca kelime "öğrenildi" sayılır.
 */
object Srs {
    const val DEFAULT_EASE = 2.5
    private const val MIN_EASE = 1.3
    const val LEARNED_THRESHOLD_DAYS = 21
    const val DAY_MS = 24L * 60 * 60 * 1000
    private const val AGAIN_DELAY_MS = 10L * 60 * 1000

    enum class Grade(val label: String) {
        AGAIN("Bilemedim"),
        HARD("Zor"),
        GOOD("İyi"),
        EASY("Kolay")
    }

    data class Result(
        val interval: Int,
        val ease: Double,
        val reps: Int,
        val dueAt: Long,
        val learned: Boolean
    )

    fun schedule(entry: WordEntry, grade: Grade, now: Long = nowMillis()): Result {
        var ease = entry.srsEase
        var reps = entry.srsReps
        val interval: Int

        when (grade) {
            Grade.AGAIN -> {
                ease = max(MIN_EASE, ease - 0.2)
                reps = 0
                interval = 0
            }
            Grade.HARD -> {
                ease = max(MIN_EASE, ease - 0.15)
                interval = max(1, (entry.srsInterval * 1.2).roundToInt())
                reps += 1
            }
            Grade.GOOD -> {
                interval = when (reps) {
                    0 -> 1
                    1 -> max(3, entry.srsInterval + 1)
                    else -> max(entry.srsInterval + 1, (entry.srsInterval * ease).roundToInt())
                }
                reps += 1
            }
            Grade.EASY -> {
                interval = when (reps) {
                    0 -> 4
                    else -> max(entry.srsInterval + 2, (entry.srsInterval * ease * 1.3).roundToInt())
                }
                ease += 0.15
                reps += 1
            }
        }

        val dueAt = if (interval == 0) now + AGAIN_DELAY_MS else now + interval * DAY_MS
        return Result(
            interval = interval,
            ease = ease,
            reps = reps,
            dueAt = dueAt,
            learned = interval >= LEARNED_THRESHOLD_DAYS
        )
    }

    fun preview(entry: WordEntry, grade: Grade, now: Long = nowMillis()): String {
        val r = schedule(entry, grade, now)
        return formatInterval(r.interval)
    }

    fun formatInterval(days: Int): String = when {
        days <= 0 -> "10 dk"
        days < 30 -> "$days gün"
        days < 365 -> "${(days / 30.0).roundToInt()} ay"
        else -> {
            val tenths = ((days / 365.0) * 10.0).roundToInt()
            "${tenths / 10}.${tenths % 10} yıl"
        }
    }

    fun dueLabel(entry: WordEntry, now: Long = nowMillis()): String {
        if (entry.suspended) return "Tekrarda yok"
        val diff = entry.dueAt - now
        if (diff <= 0) return "Sırada"
        if (entry.learned) return "Öğrenildi"
        val days = (diff / DAY_MS).toInt()
        return when {
            days == 0 -> "Bugün"
            days == 1 -> "Yarın"
            else -> "$days gün sonra"
        }
    }
}
