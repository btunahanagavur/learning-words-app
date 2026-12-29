package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.LearningReport
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toLocalDateTime
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalTime::class)
@Composable
fun StatsDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val statusFlow = remember { appState.repository.observeStatusCounts() }
    val reportFlow = remember { appState.repository.observeLearningReport() }
    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val statusCounts by statusFlow.collectAsState(initial = WordStatusCounts())
    val report by reportFlow.collectAsState(initial = LearningReport())

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp), contentAlignment = Alignment.TopStart) {
        Column(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Text("İstatistik", style = MaterialTheme.typography.headlineLarge, color = c.text)

            // Üst özet şeridi (çerçevesiz, alt hairline)
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    StatColumn("${stats.streak}", "gün seri", Modifier.weight(1f))
                    StatColumn("${stats.totalReviews}", "toplam tekrar", Modifier.weight(1f))
                    StatColumn("%${stats.accuracyPct}", "doğruluk", Modifier.weight(1f))
                    StatColumn("${statusCounts.learned}/${statusCounts.total}", "öğrenildi", Modifier.weight(1f))
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            // Öğrenme karnesi (RecallGate 30 günlük rapor)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.reportTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (!report.hasEnoughData) {
                    Text(
                        s.reportNotEnough
                            .replace("{count}", report.answerCount.toString())
                            .replace("{min}", LearningReport.MIN_ANSWERS.toString()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        StatColumn("%${report.recallRatePct ?: 0}", s.reportRecallRate, Modifier.weight(1f))
                        val medianText = report.medianForgetDays?.let { days ->
                            val rounded = (days * 10.0).roundToInt() / 10.0
                            "$rounded gün"
                        } ?: "—"
                        StatColumn(medianText, s.reportForgetMedian, Modifier.weight(1f))
                    }
                    if (report.stubbornWords.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.reportStubbornTitle, style = MaterialTheme.typography.titleSmall, color = c.text)
                            VbButton(
                                text = s.reportStudyStubborn,
                                primary = false,
                                onClick = {
                                    appState.startSelectedSession(report.stubbornWords.map { it.entry.id }.toSet())
                                }
                            )
                        }
                        report.stubbornWords.forEachIndexed { idx, sw ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { appState.openWordInLibrary(sw.entry.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(sw.entry.word, fontWeight = FontWeight.SemiBold, color = c.text)
                                    Text(sw.entry.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${sw.forgotCount}×", style = MaterialTheme.typography.labelMedium, color = c.accentText)
                            }
                            if (idx < report.stubbornWords.lastIndex) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                            }
                        }
                    }
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            // Son 7 gün
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Son 7 gün", style = MaterialTheme.typography.titleMedium, color = c.text)
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                val trLocale = Locale.forLanguageTag("tr-TR")
                Row(
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    stats.last7Days.forEach { day ->
                        val isToday = day.date == today
                        val frac = if (day.count == 0) 0f else (day.count.toFloat() / maxCount).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                "${day.count}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isToday) c.accentText else c.dim
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(if (day.count == 0) 6.dp else (14 + 92 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isToday) c.accent else c.raised)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                day.date.dayOfWeek.toJavaDayOfWeek().getDisplayName(TextStyle.SHORT, trLocale),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isToday) c.text else c.dim
                            )
                        }
                    }
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                RankColumn(
                    title = "Zorlanılan kelimeler",
                    entries = stats.hardest,
                    badge = { "${it.wrongCount} yanlış" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
                RankColumn(
                    title = "En çok bakılanlar",
                    entries = stats.mostLooked,
                    badge = { "${it.lookupCount}×" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun RankColumn(
    title: String,
    entries: List<WordEntry>,
    badge: (WordEntry) -> String,
    onPick: (WordEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        if (entries.isEmpty()) {
            Text("Henüz veri yok.", style = MaterialTheme.typography.bodySmall, color = c.dim)
        } else {
            entries.forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(w) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(w.word, fontWeight = FontWeight.SemiBold, color = c.text)
                        Text(w.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(badge(w), style = MaterialTheme.typography.labelMedium, color = c.accentText)
                }
                if (idx < entries.lastIndex) {
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }
        }
    }
}
