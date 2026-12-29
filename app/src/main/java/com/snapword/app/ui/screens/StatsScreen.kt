package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.datetime.DayOfWeek
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    stats: DashboardStats,
    onSpeak: (String) -> Unit,
    learningReport: LearningReport = LearningReport(),
    onStudyWords: (Set<Long>) -> Unit = {}
) {
    val colors = SnapTheme.colors
    val s = SnapTheme.strings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "İstatistikler",
            style = MaterialTheme.typography.headlineMedium
        )

        // 2x2 KPI Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = "Günlük Seri",
                value = "${stats.streak} gün",
                icon = VbIcons.LocalFireDepartment,
                tint = colors.streakOrange,
                bg = colors.streakSoftBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Öğrenilen",
                value = "${stats.learned} / ${stats.total}",
                icon = VbIcons.CheckCircle,
                tint = colors.successGreen,
                bg = colors.successSoftBg,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = "Doğruluk",
                value = if (stats.totalReviews > 0) "%${stats.accuracyPct}" else "—",
                icon = VbIcons.Psychology,
                tint = colors.accentText,
                bg = colors.softAccentBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Toplam Tekrar",
                value = "${stats.totalReviews}",
                icon = VbIcons.Timeline,
                tint = colors.infoSky,
                bg = colors.infoSoftBg,
                modifier = Modifier.weight(1f)
            )
        }

        // Öğrenme karnesi (RecallGate 30 günlük rapor)
        SnapCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = s.reportTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(10.dp))
            if (!learningReport.hasEnoughData) {
                Text(
                    text = s.reportNotEnough
                        .replace("{count}", learningReport.answerCount.toString())
                        .replace("{min}", LearningReport.MIN_ANSWERS.toString()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "%${learningReport.recallRatePct ?: 0}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.reportRecallRate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val medianText = learningReport.medianForgetDays?.let { days ->
                            val rounded = (days * 10.0).roundToInt() / 10.0
                            "$rounded gün"
                        } ?: "—"
                        Text(
                            text = medianText,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.text
                        )
                        Text(
                            text = s.reportForgetMedian,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (learningReport.stubbornWords.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.line.copy(alpha = 0.6f))
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.reportStubbornTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        VbButton(
                            text = s.reportStudyStubborn,
                            primary = false,
                            onClick = {
                                onStudyWords(learningReport.stubbornWords.map { it.entry.id }.toSet())
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    learningReport.stubbornWords.forEachIndexed { idx, sw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSpeak(sw.entry.word) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sw.entry.word, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(sw.entry.turkish, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Text("${sw.forgotCount}×", style = MaterialTheme.typography.labelMedium, color = colors.accentText)
                        }
                        if (idx < learningReport.stubbornWords.lastIndex) {
                            HorizontalDivider(color = colors.line.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }

        // 7-day bar chart
        SnapCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Son 7 Gün",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(14.dp))
            val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                stats.last7Days.forEach { day ->
                    val ratio by animateFloatAsState(
                        targetValue = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
                        animationSpec = tween(550),
                        label = "bar"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (day.count > 0) "${day.count}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height((ratio * 84f).coerceAtLeast(if (day.count > 0) 10f else 4f).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    if (day.count > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = turkishDayShort(day.date.dayOfWeek),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Most Looked Up
        RankWordCard(
            title = "En Çok Bakılan Kelimeler",
            emptyText = "Henüz kelime eklenmedi.",
            entries = stats.mostLooked,
            metricLabel = { "${it.lookupCount}×" },
            metricColor = MaterialTheme.colorScheme.primary,
            onSpeak = onSpeak
        )

        // Hardest Words
        RankWordCard(
            title = "En Çok Zorlanılan Kelimeler",
            emptyText = "Harika! Henüz yanlış cevaplanan kelime yok.",
            entries = stats.hardest,
            metricLabel = { "${it.wrongCount} hata" },
            metricColor = colors.dangerRed,
            onSpeak = onSpeak
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    SnapCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(bg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RankWordCard(
    title: String,
    emptyText: String,
    entries: List<WordEntry>,
    metricLabel: (WordEntry) -> String,
    metricColor: Color,
    onSpeak: (String) -> Unit
) {
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            entries.forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSpeak(w.word) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = w.word,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = w.turkish,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = metricLabel(w),
                        style = MaterialTheme.typography.labelMedium,
                        color = metricColor
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = VbIcons.VolumeUp,
                        contentDescription = "Seslendir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (idx < entries.lastIndex) {
                    HorizontalDivider(color = SnapTheme.colors.cardBorder.copy(alpha = 0.6f))
                }
            }
        }
    }
}

private fun turkishDayShort(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Pzt"
    DayOfWeek.TUESDAY -> "Sal"
    DayOfWeek.WEDNESDAY -> "Çar"
    DayOfWeek.THURSDAY -> "Per"
    DayOfWeek.FRIDAY -> "Cum"
    DayOfWeek.SATURDAY -> "Cmt"
    DayOfWeek.SUNDAY -> "Paz"
}
