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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.LearningReport
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import com.vocabolt.desktop.util.ShareCardRenderer
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toLocalDateTime
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalTime::class, ExperimentalLayoutApi::class)
@Composable
fun StatsDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal, settings.legacyBestStreak) {
        appState.repository.observeDashboardStats(settings.dailyGoal, settings.legacyBestStreak)
    }
    val statusFlow = remember { appState.repository.observeStatusCounts() }
    val reportFlow = remember { appState.repository.observeLearningReport() }
    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val statusCounts by statusFlow.collectAsState(initial = WordStatusCounts())
    val report by reportFlow.collectAsState(initial = LearningReport())

    var badges by remember { mutableStateOf<List<BadgeState>>(emptyList()) }
    var topField by remember { mutableStateOf<String?>(null) }
    var bestHour by remember { mutableStateOf(com.snapword.app.domain.study.BestHourReport()) }
    var showShareDialog by remember { mutableStateOf(false) }

    LaunchedEffect(stats.learned, stats.totalReviews, stats.bestStreak, settings.legacyBestStreak) {
        if (stats.bestStreak > settings.legacyBestStreak) {
            appState.prefs.setLegacyBestStreak(stats.bestStreak)
        }
        val (facts, eval) = appState.repository.computeProgressBadges(
            fieldLookup = { words -> appState.dictionary.fieldsForWords(words) },
            trapLookup = { words -> appState.dictionary.trapWords(words) },
            legacyBestStreak = maxOf(stats.bestStreak, settings.legacyBestStreak)
        )
        badges = eval
        topField = facts.topField
        bestHour = appState.repository.computeBestStudyHour()
    }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp), contentAlignment = Alignment.TopStart) {
        Column(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.statsTitle, style = MaterialTheme.typography.headlineLarge, color = c.text)
                VbButton(text = s.shareAchievement, primary = false, onClick = { showShareDialog = true })
            }

            if (!settings.streakRuleNoticeSeen && stats.totalReviews > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.raised).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.streakRuleNotice, style = MaterialTheme.typography.bodySmall, color = c.text, modifier = Modifier.weight(1f))
                    VbTextButton(s.actionClose, onClick = { appState.prefs.setStreakRuleNoticeSeen(true) })
                }
            }

            // Üst özet şeridi (çerçevesiz, alt hairline)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    StatColumn("${stats.streak}", s.homeMetricStreak, Modifier.weight(1f))
                    StatColumn("${stats.totalReviews}", s.statsTotalReviews, Modifier.weight(1f))
                    StatColumn("%${stats.accuracyPct}", s.statsAccuracy, Modifier.weight(1f))
                    StatColumn("${statusCounts.learned}/${statusCounts.total}", s.homeMetricLearned, Modifier.weight(1f))
                }
                if (stats.freezesLeft > 0) {
                    Text(s.streakFreezesLeft.replace("{count}", stats.freezesLeft.toString()), style = MaterialTheme.typography.labelMedium, color = c.accentText)
                } else if (stats.streak == 0 && stats.bestStreak > 0) {
                    Text(s.streakBrokenGentle.replace("{best}", stats.bestStreak.toString()), style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            // En İyi Saatin (Aşama 10)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.bestHourTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (!bestHour.hasEnoughData || bestHour.bestHour == null) {
                    Text(
                        s.bestHourNotEnough
                            .replace("{min}", com.snapword.app.domain.study.BestStudyHour.MIN_TOTAL_REVIEWS.toString())
                            .replace("{hourMin}", com.snapword.app.domain.study.BestStudyHour.MIN_HOUR_REVIEWS.toString())
                            .replace("{count}", bestHour.totalReviewsAnalyzed.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                } else {
                    val h = bestHour.bestHour!!
                    val hourLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(h)
                    val endLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(bestHour.windowEndHour ?: ((h + 2) % 24))
                    val reminderSet = settings.reminderEnabled && settings.reminderHour == h
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${hourLabel}–${endLabel} · %${bestHour.bestHourAccuracyPct ?: 0} ${s.statsAccuracy}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.accentText)
                            Text(s.statsBestHourBasis.replace("{count}", bestHour.bestHourReviews.toString()), style = MaterialTheme.typography.bodySmall, color = c.dim)
                        }
                        VbButton(
                            text = if (reminderSet) s.bestHourReminderActive.replace("{hour}", hourLabel) else s.bestHourSetReminder.replace("{hour}", hourLabel),
                            primary = !reminderSet,
                            onClick = {
                                appState.prefs.setReminderHour(h)
                                appState.prefs.setReminderEnabled(true)
                                appState.showToast(s.statsReminderSet.replace("{hour}", hourLabel))
                            }
                        )
                    }
                    val maxBucket = (bestHour.buckets.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        bestHour.buckets.forEach { b ->
                            val frac = if (b.total == 0) 0f else (b.total.toFloat() / maxBucket.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (b.total == 0) 4.dp else (8 + 42 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                    .background(if (b.hour == h) c.accent else if (b.total > 0) c.dim.copy(alpha = 0.45f) else c.raised)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("00:00", "06:00", "12:00", "18:00", "23:00").forEach { lbl ->
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = c.dim)
                        }
                    }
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
                            s.statsDaysValue.replace("{days}", rounded.toString())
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

            // Son 7 gün + haftalık kıyas
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.statsLast7Days, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(
                    s.statsWeekCompare
                        .replace("{cur}", stats.weekCurrent.toString())
                        .replace("{prev}", stats.weekPrevious.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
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

            // Aylık 30 günlük ısı haritası
            if (stats.last30Days.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.statsMonthHeatmap, style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        s.statsMonthCompare.replace("{cur}", stats.monthCurrent.toString()).replace("{prev}", stats.monthPrevious.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                    if (!topField.isNullOrBlank()) {
                        Text(s.statsTopField.replace("{field}", topField!!), style = MaterialTheme.typography.bodySmall, color = c.accentText)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        stats.last30Days.forEach { d ->
                            val alpha = when {
                                d.count >= 15 -> 1f
                                d.count >= 5 -> 0.65f
                                d.count > 0 -> 0.3f
                                else -> 0.08f
                            }
                            Box(modifier = Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(c.accent.copy(alpha = alpha)))
                        }
                    }
                    HorizontalDivider(color = c.line, thickness = 1.dp)
                }
            }

            // Rozetler (Compose Canvas)
            if (badges.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.badgesTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        badges.forEach { b ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.raised).padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                DesktopBadgeEmblem(unlocked = b.level > 0, accent = c.accent, dim = c.dim)
                                Column {
                                    Text(b.title, style = MaterialTheme.typography.labelMedium, color = c.text, fontWeight = FontWeight.Bold)
                                    val sub = if (b.level > 0) "Sv. ${b.level} · ${b.value}" else "${b.value}/${b.nextTarget ?: 0}"
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = c.dim)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = c.line, thickness = 1.dp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                RankColumn(
                    title = s.statsHardest,
                    entries = stats.hardest,
                    badge = { s.statsWrongBadge.replace("{count}", it.wrongCount.toString()) },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
                RankColumn(
                    title = s.statsMostLooked,
                    entries = stats.mostLooked,
                    badge = { "${it.lookupCount}×" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showShareDialog) {
        var selectedType by remember { mutableStateOf(ShareCardType.WEEKLY) }
        var includeWords by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            containerColor = c.panel,
            title = { Text(s.shareAchievement, color = c.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ShareCardType.BADGE to s.shareTypeBadge,
                            ShareCardType.WEEKLY to s.shareTypeWeekly,
                            ShareCardType.STREAK to s.shareTypeStreak,
                            ShareCardType.MONTHLY to s.shareTypeMonthly
                        ).forEach { (t, lbl) ->
                            VbChoicePill(lbl, selected = selectedType == t, onClick = { selectedType = t })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(s.shareIncludeWords, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
                        Switch(checked = includeWords, onCheckedChange = { includeWords = it })
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbButton(s.shareCopyImage, primary = false, onClick = {
                        val card = ShareCardContent.fromStats(
                            type = selectedType,
                            stats = stats,
                            badges = badges,
                            includeWords = includeWords,
                            sampleWords = stats.mostLooked.map { it.word },
                            topField = topField
                        )
                        val ok = ShareCardRenderer.copyImageToClipboard(card)
                        appState.showToast(if (ok) s.writeCopied else s.statsCopyImgFail)
                        showShareDialog = false
                    })
                    VbButton(s.shareSaveImage, primary = true, onClick = {
                        val card = ShareCardContent.fromStats(
                            type = selectedType,
                            stats = stats,
                            badges = badges,
                            includeWords = includeWords,
                            sampleWords = stats.mostLooked.map { it.word },
                            topField = topField
                        )
                        val chooser = JFileChooser().apply {
                            selectedFile = File("boltfolio-basari.png")
                            fileFilter = FileNameExtensionFilter("PNG Resmi (*.png)", "png")
                        }
                        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                            val target = chooser.selectedFile.let { f -> if (f.name.endsWith(".png", true)) f else File(f.parentFile, "${f.name}.png") }
                            runCatching { ShareCardRenderer.savePng(target, ShareCardRenderer.renderPng(card)) }
                                .onSuccess { appState.showToast("PNG kaydedildi.") }
                                .onFailure { appState.showToast("PNG kaydedilemedi.") }
                        }
                        showShareDialog = false
                    })
                }
            },
            dismissButton = {
                VbTextButton(s.actionCancel, onClick = { showShareDialog = false })
            }
        )
    }
}

@Composable
private fun DesktopBadgeEmblem(unlocked: Boolean, accent: Color, dim: Color) {
    val fill = if (unlocked) accent else dim.copy(alpha = 0.25f)
    val ring = if (unlocked) accent else dim.copy(alpha = 0.45f)
    Canvas(modifier = Modifier.size(26.dp)) {
        val r = size.minDimension / 2f
        drawCircle(color = ring, radius = r - 1.5f, style = Stroke(width = 2.5f))
        val path = Path().apply {
            moveTo(center.x, center.y - r * 0.5f)
            lineTo(center.x + r * 0.42f, center.y - r * 0.1f)
            lineTo(center.x + r * 0.28f, center.y + r * 0.45f)
            lineTo(center.x - r * 0.28f, center.y + r * 0.45f)
            lineTo(center.x - r * 0.42f, center.y - r * 0.1f)
            close()
        }
        drawPath(path = path, color = fill)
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
            Text(VocaTheme.strings.statsNoData, style = MaterialTheme.typography.bodySmall, color = c.dim)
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
