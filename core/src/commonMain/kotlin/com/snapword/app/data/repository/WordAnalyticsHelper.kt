package com.snapword.app.data.repository

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.DayTotal
import com.snapword.app.domain.Progress
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Saf KMP istatistik ve ilerleme hesaplayıcısı (`WordRepository`'den ayrıştırıldı). */
internal object WordAnalyticsHelper {
    fun buildDashboardStats(
        counts: WordStatusCounts,
        mostLooked: List<WordEntry>,
        hardest: List<WordEntry>,
        allTags: List<String>,
        dailyRows: List<DailyReviewStat>,
        dailyGoal: Int,
        today: LocalDate,
        legacyBestStreak: Int
    ): DashboardStats {
        val countsByDay = HashMap<LocalDate, Int>(dailyRows.size)
        val dayTotals = ArrayList<DayTotal>(dailyRows.size)
        var totalReviews = 0
        var correctReviews = 0

        for (row in dailyRows) {
            totalReviews += row.total
            correctReviews += row.correct
            val day = runCatching { LocalDate.parse(row.day) }.getOrNull() ?: continue
            countsByDay[day] = row.total
            dayTotals.add(DayTotal(day, row.total, row.correct))
        }

        // Seri yalnızca çalışma kaydından (günde en az 5 cevap) hesaplanır; kelime kaydetmek seriyi sürdürmez.
        val streakState = Progress.streak(dayTotals, today)
        val (weekCur, weekPrev) = Progress.compareWeek(dayTotals, today)
        val (monthCur, monthPrev) = Progress.compareMonth(dayTotals, today)

        val start7 = today.minus(6, DateTimeUnit.DAY)
        val last7 = (0 until 7).map { offset ->
            val d = start7.plus(offset, DateTimeUnit.DAY)
            DayActivity(d, countsByDay[d] ?: 0)
        }
        val start30 = today.minus(29, DateTimeUnit.DAY)
        val last30 = (0 until 30).map { offset ->
            val d = start30.plus(offset, DateTimeUnit.DAY)
            DayActivity(d, countsByDay[d] ?: 0)
        }

        return DashboardStats(
            total = counts.total,
            learned = counts.learned,
            due = counts.queued,
            streak = streakState.current,
            todayCount = countsByDay[today] ?: 0,
            dailyGoal = dailyGoal,
            totalReviews = totalReviews,
            correctReviews = correctReviews,
            last7Days = last7,
            mostLooked = mostLooked,
            hardest = hardest,
            allTags = allTags,
            bestStreak = maxOf(streakState.best, legacyBestStreak),
            freezesLeft = streakState.freezesLeft,
            todayStreakDone = streakState.todayDone,
            weekCurrent = weekCur,
            weekPrevious = weekPrev,
            monthCurrent = monthCur,
            monthPrevious = monthPrev,
            last30Days = last30
        )
    }

    fun parseDayTotals(dailyRows: List<DailyReviewStat>): List<DayTotal> =
        dailyRows.mapNotNull { row ->
            val day = runCatching { LocalDate.parse(row.day) }.getOrNull() ?: return@mapNotNull null
            DayTotal(day, row.total, row.correct)
        }
}
