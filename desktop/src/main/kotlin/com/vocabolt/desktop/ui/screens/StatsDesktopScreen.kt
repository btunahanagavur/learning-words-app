package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))

    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("İstatistik", style = MaterialTheme.typography.headlineLarge)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MetricCard("Seri", "${stats.streak} gün", Modifier.weight(1f))
                MetricCard("Toplam Tekrar", "${stats.totalReviews}", Modifier.weight(1f))
                MetricCard("Doğruluk", "%${stats.accuracyPct}", Modifier.weight(1f))
                MetricCard("Öğrenilen", "${stats.learned}/${stats.total}", Modifier.weight(1f))
            }

            // Son 7 gün çubuk grafiği
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Son 7 Gün", style = MaterialTheme.typography.titleLarge)
                    val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                    val trLocale = Locale.forLanguageTag("tr-TR")
                    Row(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        stats.last7Days.forEach { day ->
                            val frac = (day.count.toFloat() / maxCount).coerceIn(0f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text("${day.count}", style = MaterialTheme.typography.labelMedium, color = VocaTheme.colors.subtleText)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height((10 + 96 * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            if (day.count > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, trLocale),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VocaTheme.colors.subtleText
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WordRankList(
                    title = "Zorlanılan Kelimeler",
                    entries = stats.hardest,
                    badge = { "${it.wrongCount} yanlış" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
                WordRankList(
                    title = "En Çok Bakılanlar",
                    entries = stats.mostLooked,
                    badge = { "${it.lookupCount}×" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
        }
    }
}

@Composable
private fun WordRankList(
    title: String,
    entries: List<WordEntry>,
    badge: (WordEntry) -> String,
    onPick: (WordEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (entries.isEmpty()) {
                Text("Henüz veri yok.", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
            } else {
                entries.forEach { w ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(w) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(w.word, fontWeight = FontWeight.SemiBold)
                            Text(w.turkish, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText, maxLines = 1)
                        }
                        Text(badge(w), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
