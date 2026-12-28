package com.vocabolt.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.WordStatus
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbSevenDayChart
import com.vocabolt.ui.components.VbStatus
import com.vocabolt.ui.theme.VocaTheme

@Composable
fun StatsScreen(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val stats by host.stats.collectAsState()
    val counts by host.statusCounts.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
            MetricCard(title = "Seri", value = "${stats.streak} gün", modifier = Modifier.weight(1f))
            MetricCard(title = "Doğruluk", value = "${stats.accuracyPct}%", modifier = Modifier.weight(1f))
        }

        if (stats.last7Days.isNotEmpty()) {
            VbSectionCard {
                Text("Son 7 gün", style = MaterialTheme.typography.titleMedium, color = c.text)
                VbSevenDayChart(days = stats.last7Days)
                Text(
                    text = "Toplam ${stats.totalReviews} tekrar",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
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
