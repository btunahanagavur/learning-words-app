package com.snapword.app.domain.study

import com.snapword.app.domain.Srs
import kotlin.math.roundToInt
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

/**
 * Sınav tarihine göre günlük yeni kelime sayısı. Günler LocalDate.toEpochDays() ile verilir.
 * Her gün yeniden hesaplanır; geride kalan kullanıcının planı kendiliğinden düzelir.
 */
data class ExamPlan(val daysLeft: Int, val newPerDay: Int, val reviewOnly: Boolean, val wordsThatFit: Int, val wordsLeftOut: Int)

data class ExamLoadEstimate(
    val newPerDay: Int,
    val estimatedAnswers: Int,
    val minMinutes: Int,
    val maxMinutes: Int,
    val wordsLeftOut: Int,
    val shouldSplit: Boolean,
    val personalizedSpeed: Boolean
)

/** Desteklenen sınav türleri. ALES İngilizce sorusu içermediği için listede yoktur. */
enum class ExamPreset(val key: String, val label: String) {
    YDS("yds", "YDS"),
    YOKDIL_SAGLIK("yokdil_saglik", "YÖKDİL Sağlık"),
    YOKDIL_FEN("yokdil_fen", "YÖKDİL Fen"),
    YOKDIL_SOSYAL("yokdil_sosyal", "YÖKDİL Sosyal"),
    YKS_DIL("yks_dil", "YKS-DİL"),
    CUSTOM("custom", "Başka bir tarih")
}

object ExamPlanner {
    const val MAX_NEW_PER_DAY = 40
    const val MAX_CHOSEN_PER_DAY = 100
    const val SPLIT_LOAD_THRESHOLD = 150
    const val SPLIT_SESSION_SIZE = 50
    const val MIN_SPEED_DAYS = 7L
    const val MIN_SPEED_SAMPLES = 20
    private const val MAX_REVIEW_DAYS = 14
    private const val LAST_QUIET_DAYS = 3
    private const val MAX_LATE_NEW = 10

    /** Son günler yalnızca tekrar içindir: en çok 14 gün, kısa sürede kalan zamanın dörtte biri. */
    fun reviewDays(daysLeft: Int): Int = minOf(MAX_REVIEW_DAYS, daysLeft / 4)

    fun plan(
        unseen: Int,
        today: Long,
        examDay: Long,
        startDay: Long = today,
        maxPerDay: Int = MAX_NEW_PER_DAY,
        chosenPerDay: Int = 0
    ): ExamPlan? {
        val daysLeft = (examDay - today).toInt()
        if (daysLeft <= 0) return null
        // Tekrar dönemi plan başladığında sabitlenir, yoksa sınav yaklaştıkça sürekli kayar
        val windowStart = windowStart(startDay, examDay)
        val learningDays = (windowStart - today).toInt()
        if (learningDays <= 0) {
            // Kaçan günlerden kalan az sayıda kelime tekrar döneminin başına sığdırılır
            val days = daysLeft - LAST_QUIET_DAYS
            val perDay = if (days <= 0) 0 else minOf(MAX_LATE_NEW, (unseen + days - 1) / days)
            val fit = minOf(unseen, perDay * days.coerceAtLeast(0))
            return ExamPlan(daysLeft, perDay, true, fit, unseen - fit)
        }
        // Kullanıcı günlük sayıyı kendisi seçtiyse ona uyulur, sığmayan kelime açıkça söylenir
        val perDay = if (chosenPerDay > 0) minOf(chosenPerDay, MAX_CHOSEN_PER_DAY, unseen) else minOf(maxPerDay, (unseen + learningDays - 1) / learningDays)
        val fit = minOf(unseen, perDay * learningDays)
        return ExamPlan(daysLeft, perDay, false, fit, unseen - fit)
    }

    fun windowStart(startDay: Long, examDay: Long): Long = examDay - reviewDays((examDay - startDay).toInt())

    /** Aralığı sınavı aşan kelime sınavdan önce bir kez daha görünsün. Kelimeler günlere eşit dağılır. */
    fun dueDay(plannedDay: Long, today: Long, startDay: Long, examDay: Long, position: Int): Long {
        val start = windowStart(startDay, examDay)
        if (plannedDay < examDay || today >= start) return plannedDay
        return start + position.mod((examDay - start).toInt().coerceAtLeast(1))
    }

    @OptIn(ExperimentalTime::class)
    fun epochDayOf(nowMillis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date.toEpochDays().toLong()

    @OptIn(ExperimentalTime::class)
    fun startOfEpochDayMillis(epochDay: Long, zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        LocalDate.fromEpochDays(epochDay.toInt()).atStartOfDayIn(zone).toEpochMilliseconds()

    /** `YYYY-MM-DD` veya `DD.MM.YYYY` biçimindeki tarihi epoch day olarak döner. */
    fun parseIsoDateEpochDay(text: String): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val parsed = runCatching {
            when {
                trimmed.contains('.') -> {
                    val parts = trimmed.split('.')
                    if (parts.size != 3) return null
                    val d = parts[0].toInt()
                    val m = parts[1].toInt()
                    val y = parts[2].toInt()
                    if (y < 2000 || y > 2100) return null
                    LocalDate(y, m, d)
                }
                else -> LocalDate.parse(trimmed)
            }
        }.getOrNull() ?: return null
        return parsed.toEpochDays().toLong()
    }

    fun formatIsoDate(epochDay: Long): String = LocalDate.fromEpochDays(epochDay.toInt()).toString()

    fun formatDisplayDate(epochDay: Long): String {
        val d = LocalDate.fromEpochDays(epochDay.toInt())
        val day = d.day.toString().padStart(2, '0')
        val month = d.month.number.toString().padStart(2, '0')
        return "$day.$month.${d.year}"
    }

    /** En az 7 günlük geçmiş ve >=20 örnek varsa ortanca cevap hızını (sn) döner. */
    fun estimateSecondsPerAnswer(reviewTimestampsMs: List<Long>, nowMillis: Long): Double? {
        if (reviewTimestampsMs.isEmpty()) return null
        val sorted = reviewTimestampsMs.sorted()
        if (nowMillis - sorted.first() < MIN_SPEED_DAYS * Srs.DAY_MS) return null
        val deltas = ArrayList<Long>()
        for (i in 1 until sorted.size) {
            val d = sorted[i] - sorted[i - 1]
            if (d in 1_000L..90_000L) deltas.add(d)
        }
        if (deltas.size < MIN_SPEED_SAMPLES) return null
        deltas.sort()
        val mid = deltas.size / 2
        val medianMs = if (deltas.size % 2 == 1) {
            deltas[mid].toDouble()
        } else {
            (deltas[mid - 1] + deltas[mid]) / 2.0
        }
        return (medianMs / 1000.0).coerceIn(4.0, 45.0)
    }

    fun estimateLoad(
        unseen: Int,
        dueToday: Int,
        plan: ExamPlan,
        avgSecondsPerAnswer: Double? = null
    ): ExamLoadEstimate {
        val factor = 2.5 + (minOf(plan.daysLeft.coerceAtLeast(1), 90) / 90.0) * 4.5
        val estAnswers = when {
            unseen == 0 && dueToday == 0 -> 0
            plan.reviewOnly -> maxOf(dueToday + plan.newPerDay, plan.newPerDay * 4)
            else -> maxOf(dueToday + plan.newPerDay, (plan.newPerDay * factor).roundToInt())
        }
        val minMin: Int
        val maxMin: Int
        if (avgSecondsPerAnswer != null) {
            minMin = if (estAnswers == 0) 0 else maxOf(1, (estAnswers * avgSecondsPerAnswer * 0.85 / 60.0).roundToInt())
            maxMin = if (estAnswers == 0) 0 else maxOf(minMin + 1, (estAnswers * avgSecondsPerAnswer * 1.15 / 60.0).roundToInt())
        } else {
            minMin = if (estAnswers == 0) 0 else maxOf(1, (estAnswers * 11) / 60)
            maxMin = if (estAnswers == 0) 0 else maxOf(minMin + 1, (estAnswers * 14 + 59) / 60)
        }
        return ExamLoadEstimate(
            newPerDay = plan.newPerDay,
            estimatedAnswers = estAnswers,
            minMinutes = minMin,
            maxMinutes = maxMin,
            wordsLeftOut = plan.wordsLeftOut,
            shouldSplit = estAnswers > SPLIT_LOAD_THRESHOLD,
            personalizedSpeed = avgSecondsPerAnswer != null
        )
    }
}
