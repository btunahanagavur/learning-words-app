package com.vocabolt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.study.LearningReport
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbSevenDayChart
import com.vocabolt.ui.components.VbStatus
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val stats by host.stats.collectAsState()
    val counts by host.statusCounts.collectAsState()
    val report by host.learningReport.collectAsState()
    val badges by host.badges.collectAsState()
    val topField by host.topField.collectAsState()
    val bestHour by host.bestHour.collectAsState()
    val settings by host.settings.collectAsState()
    var shareOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        VbSecondaryButton(
            text = s.shareAchievement,
            onClick = { shareOpen = true },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(title = "Toplam", value = counts.total.toString(), modifier = Modifier.weight(1f))
            MetricCard(title = s.statusLearned, value = counts.learned.toString(), accent = true, modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "Seri",
                value = if (stats.freezesLeft > 0) "${stats.streak}g · ❄${stats.freezesLeft}" else "${stats.streak} gün",
                modifier = Modifier.weight(1f)
            )
            MetricCard(title = "Doğruluk", value = "${stats.accuracyPct}%", modifier = Modifier.weight(1f))
        }

        VbSectionCard {
            Text(s.bestHourTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            val bh = bestHour.bestHour
            if (!bestHour.hasEnoughData || bh == null) {
                Text(
                    text = s.bestHourNotEnough
                        .replace("{min}", com.snapword.app.domain.study.BestStudyHour.MIN_TOTAL_REVIEWS.toString())
                        .replace("{hourMin}", com.snapword.app.domain.study.BestStudyHour.MIN_HOUR_REVIEWS.toString())
                        .replace("{count}", bestHour.totalReviewsAnalyzed.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            } else {
                val hourLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(bh)
                val endLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(bestHour.windowEndHour ?: ((bh + 2) % 24))
                val isSet = settings.reminderEnabled && settings.reminderHour == bh
                Text(
                    text = "$hourLabel–$endLabel · %${bestHour.bestHourAccuracyPct ?: 0} doğruluk (${bestHour.bestHourReviews} tekrar)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.accentText
                )
                val maxBucket = (bestHour.buckets.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    bestHour.buckets.forEach { b ->
                        val hDp = if (b.total == 0) 4 else (8 + (32f * b.total.toFloat() / maxBucket.toFloat()).toInt())
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .size(width = 4.dp, height = hDp.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (b.hour == bh) c.accent else if (b.total > 0) c.dim.copy(alpha = 0.45f) else c.line)
                        )
                    }
                }
                VbPrimaryButton(
                    text = if (isSet) s.bestHourReminderActive.replace("{hour}", hourLabel) else s.bestHourSetReminder.replace("{hour}", hourLabel),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        host.setReminderHour(bh)
                        host.setReminderEnabled(true)
                        host.showToast("Günlük hatırlatma $hourLabel olarak ayarlandı.")
                    }
                )
            }
        }

        VbSectionCard {
            Text("İlerleme ve karşılaştırma", style = MaterialTheme.typography.titleMedium, color = c.text)
            Text(
                text = "En iyi seri: ${stats.bestStreak} gün · Bu hafta: ${stats.weekCurrent} (önceki ${stats.weekPrevious}) · Bu ay: ${stats.monthCurrent} (önceki ${stats.monthPrevious})",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
            if (stats.last30Days.isNotEmpty()) {
                Text(s.statsMonthHeatmap, style = MaterialTheme.typography.labelMedium, color = c.dim)
                val maxVal = stats.last30Days.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stats.last30Days.forEach { d ->
                        val alpha = when {
                            d.count <= 0 -> 0.12f
                            else -> 0.25f + 0.75f * (d.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (d.count > 0) c.accent.copy(alpha = alpha) else c.line)
                        )
                    }
                }
            }
        }

        if (stats.last7Days.isNotEmpty()) {
            VbSectionCard {
                Text(s.todayLast7Days, style = MaterialTheme.typography.titleMedium, color = c.text)
                VbSevenDayChart(days = stats.last7Days)
                Text(
                    text = "Toplam ${stats.totalReviews} tekrar",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            }
        }

        VbSectionCard {
            Text(s.reportTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            if (!report.hasEnoughData) {
                Text(
                    text = s.reportNotEnough
                        .replace("{count}", report.answerCount.toString())
                        .replace("{min}", LearningReport.MIN_ANSWERS.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            } else {
                Text(
                    text = "${s.reportRecallRate}: %${report.recallRatePct ?: 0} (${report.knewCount}/${report.answerCount})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text
                )
                report.medianForgetDays?.let { days ->
                    Text(
                        text = "${s.reportForgetMedian}: ${days.toInt().coerceAtLeast(1)} gün",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
                if (report.stubbornWords.isNotEmpty()) {
                    HorizontalDivider(color = c.line)
                    Text(s.reportStubbornTitle, style = MaterialTheme.typography.labelLarge, color = c.dim)
                    report.stubbornWords.take(5).forEach { sw ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sw.entry.word, style = MaterialTheme.typography.bodyMedium, color = c.text)
                            Text("${sw.forgotCount}×", style = MaterialTheme.typography.labelMedium, color = c.bad)
                        }
                    }
                    VbPrimaryButton(
                        text = s.reportStudyStubborn,
                        onClick = { host.startSelectedSession(report.stubbornWords.map { it.entry.id }.toSet()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (badges.isNotEmpty()) {
            VbSectionCard {
                Text(s.badgesTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (!topField.isNullOrBlank()) {
                    Text(s.statsTopField.replace("{field}", topField.orEmpty()), style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    badges.forEach { b ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (b.level > 0) c.accent.copy(alpha = 0.16f) else c.raised)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${b.title} · Sv ${b.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (b.level > 0) c.accentText else c.dim
                            )
                        }
                    }
                }
            }
        }

        VbSectionCard {
            Text(s.tabLibrary, style = MaterialTheme.typography.titleMedium, color = c.text)
            StatusBreakdownRow(WordStatus.QUEUED, counts.queued)
            StatusBreakdownRow(WordStatus.LEARNING, counts.learning)
            StatusBreakdownRow(WordStatus.LEARNED, counts.learned)
            StatusBreakdownRow(WordStatus.PAUSED, counts.paused)
        }

        if (stats.mostLooked.isNotEmpty()) {
            VbSectionCard {
                Text("En çok arananlar", style = MaterialTheme.typography.titleMedium, color = c.text)
                stats.mostLooked.forEachIndexed { idx, w ->
                    if (idx > 0) HorizontalDivider(color = c.line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { host.openLookup(w.word) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.word, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(w.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${w.lookupCount}×", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                    }
                }
            }
        }

        if (stats.hardest.isNotEmpty()) {
            VbSectionCard {
                Text("En çok zorlanılanlar", style = MaterialTheme.typography.titleMedium, color = c.text)
                stats.hardest.forEachIndexed { idx, w ->
                    if (idx > 0) HorizontalDivider(color = c.line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { host.openLookup(w.word) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.word, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(w.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${w.wrongCount} yanlış", style = MaterialTheme.typography.labelMedium, color = c.bad)
                    }
                }
            }
        }
    }

    if (shareOpen) {
        var cardType by remember { mutableStateOf(ShareCardType.WEEKLY) }
        var includeWords by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { shareOpen = false },
            containerColor = c.panel,
            title = { Text(s.shareAchievement, color = c.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ShareCardType.BADGE to s.shareTypeBadge,
                            ShareCardType.WEEKLY to s.shareTypeWeekly,
                            ShareCardType.STREAK to s.shareTypeStreak,
                            ShareCardType.MONTHLY to s.shareTypeMonthly
                        ).forEach { (type, label) ->
                            VbChoicePill(
                                text = label,
                                selected = cardType == type,
                                onClick = { cardType = type }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.shareIncludeWords,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.dim,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(
                            checked = includeWords,
                            onCheckedChange = { includeWords = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = c.onAccent,
                                checkedTrackColor = c.accent
                            )
                        )
                    }
                }
            },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { shareOpen = false }) },
            confirmButton = {
                VbPrimaryButton(
                    text = s.shareAchievement,
                    onClick = {
                        shareOpen = false
                        host.shareAchievementCard(cardType, includeWords)
                    }
                )
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    VbSectionCard(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = c.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = if (accent) c.accentText else c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusBreakdownRow(status: WordStatus, count: Int) {
    val c = VocaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        VbStatus(status = status)
        Text(count.toString(), style = MaterialTheme.typography.labelLarge, color = c.text)
    }
}
