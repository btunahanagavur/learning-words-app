package com.snapword.app.domain

import com.snapword.app.platform.nowMillis
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * FSRS-4.5 tabanlı aralıklı tekrar arayüzü (mevcut `srsInterval`, `srsEase`, `srsReps` sütunlarını korur).
 * Aralık (gün) [LEARNED_THRESHOLD_DAYS] değerine ulaşınca kelime "öğrenildi" sayılır.
 */
object Srs {
    const val DEFAULT_EASE = Fsrs.DEFAULT_EASE
    const val LEARNED_THRESHOLD_DAYS = 21
    const val DAY_MS = 24L * 60 * 60 * 1000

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

    fun schedule(entry: WordEntry, grade: Grade, now: Long = nowMillis()): Result =
        Fsrs.schedule(entry, grade, now)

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

    fun dueLabel(entry: WordEntry, strings: com.snapword.app.i18n.AppStrings, now: Long = nowMillis()): String {
        if (entry.suspended) return strings.statusPaused
        val diff = entry.dueAt - now
        if (diff <= 0) return strings.statusQueued
        if (entry.learned) return strings.statusLearned
        val days = (diff / DAY_MS).toInt()
        return when {
            days == 0 -> strings.dueToday
            days == 1 -> strings.dueTomorrow
            else -> strings.dueInDays.replace("{days}", days.toString())
        }
    }
}
