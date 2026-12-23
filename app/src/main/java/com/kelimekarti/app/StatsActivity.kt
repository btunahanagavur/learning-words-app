package com.kelimekarti.app

import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

class StatsActivity : AppCompatActivity() {

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker

    private data class Snapshot(
        val stats: Stats,
        val streak: Int,
        val totalReviews: Int,
        val totalCorrect: Int,
        val weekAdded: Int,
        val todayReviews: Int,
        val activity: List<Pair<LocalDate, Int>>,
        val mostLooked: List<WordEntry>,
        val hardest: List<WordEntry>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        findViewById<MaterialToolbar>(R.id.toolbarStats).setNavigationOnClickListener { finish() }

        loadStats()
    }

    private fun loadStats() {
        lifecycleScope.launch {
            val snap = withContext(Dispatchers.IO) {
                val stats = db.getStats()
                val streak = db.currentStreak()
                val (totalReviews, totalCorrect) = db.totalReviews()
                val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                val weekAdded = db.wordsAddedSince(weekAgo)
                val todayReviews = db.getTodayReviewCount()
                val activity = db.activityPerDay(7)
                val all = db.getAllWords()
                val mostLooked = all.sortedWith(
                    compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
                ).take(5)
                val hardest = all.filter { it.wrongCount > 0 || it.correctCount > 0 }
                    .sortedWith(compareByDescending<WordEntry> { it.wrongCount }.thenBy { it.srsEase })
                    .take(5)
                Snapshot(stats, streak, totalReviews, totalCorrect, weekAdded, todayReviews, activity, mostLooked, hardest)
            }
            render(snap)
        }
    }

    private fun render(s: Snapshot) {
        findViewById<TextView>(R.id.tvStatStreak).text = "🔥 ${s.streak} gün"
        findViewById<TextView>(R.id.tvStatTotalLearned).text = "${s.stats.total} / ${s.stats.learned}"
        val accuracyText = if (s.totalReviews > 0) {
            "%${((s.totalCorrect * 100.0) / s.totalReviews).roundToInt()}"
        } else "—"
        findViewById<TextView>(R.id.tvStatAccuracy).text = accuracyText
        findViewById<TextView>(R.id.tvStatWeekAdded).text = "+${s.weekAdded}"
        findViewById<TextView>(R.id.tvTodayReviews).text = "Bugün: ${s.todayReviews} tekrar"

        renderChart(s.activity)
        renderWordList(
            findViewById(R.id.layoutMostLooked),
            s.mostLooked,
            emptyText = "Henüz kelime eklenmedi."
        ) { "${it.lookupCount}x" }
        renderWordList(
            findViewById(R.id.layoutHardest),
            s.hardest,
            emptyText = "Henüz tekrar veya quiz verisi yok."
        ) { "${it.wrongCount}Y / ${it.correctCount}D" }
    }

    private fun renderChart(activity: List<Pair<LocalDate, Int>>) {
        val container = findViewById<LinearLayout>(R.id.layoutChartBars)
        container.removeAllViews()
        val maxVal = (activity.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        val maxBarPx = dp(96)
        val minBarPx = dp(6)

        for ((date, count) in activity) {
            val col = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }

            val tvCount = TextView(this).apply {
                text = if (count > 0) count.toString() else ""
                setTextColor(getColor(R.color.text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                gravity = Gravity.CENTER
            }

            val barHeight = if (count == 0) minBarPx else (maxBarPx * count / maxVal).coerceAtLeast(dp(12))
            val bar = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(22), barHeight).apply {
                    topMargin = dp(4)
                    bottomMargin = dp(6)
                }
                setBackgroundColor(
                    getColor(if (count > 0) R.color.accent_primary else R.color.chart_bar_empty)
                )
            }

            val tvDay = TextView(this).apply {
                text = turkishShortDay(date.dayOfWeek)
                setTextColor(
                    getColor(if (date == LocalDate.now()) R.color.accent_primary else R.color.text_secondary)
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                if (date == LocalDate.now()) setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
            }

            col.addView(tvCount)
            col.addView(bar)
            col.addView(tvDay)
            container.addView(col)
        }
    }

    private fun renderWordList(
        container: LinearLayout,
        items: List<WordEntry>,
        emptyText: String,
        badge: (WordEntry) -> String
    ) {
        container.removeAllViews()
        if (items.isEmpty()) {
            container.addView(TextView(this).apply {
                text = emptyText
                setTextColor(getColor(R.color.text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            })
            return
        }

        items.forEachIndexed { idx, entry ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
                isClickable = true
                isFocusable = true
                val tv = TypedValue()
                if (theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) {
                    setBackgroundResource(tv.resourceId)
                }
                setOnClickListener { speaker.speak(entry.word) }
            }

            val left = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
            }
            left.addView(TextView(this).apply {
                text = "🔊 ${entry.word}"
                setTextColor(getColor(R.color.text_primary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
            })
            left.addView(TextView(this).apply {
                text = entry.turkish
                setTextColor(getColor(R.color.text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            })

            val tvBadge = TextView(this).apply {
                text = badge(entry)
                setBackgroundResource(R.drawable.bg_badge_accent)
                setTextColor(getColor(R.color.accent_soft_text))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(8), dp(3), dp(8), dp(3))
            }

            row.addView(left)
            row.addView(tvBadge)
            container.addView(row)

            if (idx != items.lastIndex) {
                container.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                    setBackgroundColor(getColor(R.color.divider_color))
                })
            }
        }
    }

    private fun turkishShortDay(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Pzt"
        DayOfWeek.TUESDAY -> "Sal"
        DayOfWeek.WEDNESDAY -> "Çar"
        DayOfWeek.THURSDAY -> "Per"
        DayOfWeek.FRIDAY -> "Cum"
        DayOfWeek.SATURDAY -> "Cmt"
        DayOfWeek.SUNDAY -> "Paz"
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).roundToInt()

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }
}
