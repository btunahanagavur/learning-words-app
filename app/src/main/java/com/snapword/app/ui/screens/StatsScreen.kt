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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.util.AndroidShareCardRenderer
import kotlinx.datetime.DayOfWeek
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    stats: DashboardStats,
    onSpeak: (String) -> Unit,
    learningReport: LearningReport = LearningReport(),
    onStudyWords: (Set<Long>) -> Unit = {},
    badges: List<BadgeState> = emptyList(),
    topField: String? = null,
    showStreakRuleNotice: Boolean = false,
    onDismissStreakRuleNotice: () -> Unit = {},
    bestHour: com.snapword.app.domain.study.BestHourReport = com.snapword.app.domain.study.BestHourReport(),
    reminderEnabled: Boolean = false,
    reminderHour: Int = 20,
    onApplyBestHourReminder: (Int) -> Unit = {}
) {
    val colors = SnapTheme.colors
    val s = SnapTheme.strings
    val context = LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }
    var pendingBestHour by remember { mutableStateOf<Int?>(null) }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        val h = pendingBestHour
        pendingBestHour = null
        if (granted && h != null) {
            onApplyBestHourReminder(h)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = s.statsTitle,
                style = MaterialTheme.typography.headlineMedium
            )
            VbButton(
                text = s.shareAchievement,
                primary = false,
                onClick = { showShareDialog = true }
            )
        }

        if (showStreakRuleNotice) {
            SnapCard(contentPadding = PaddingValues(14.dp), containerColor = colors.softAccentBg) {
                Text(s.streakRuleNotice, style = MaterialTheme.typography.bodySmall, color = colors.text)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onDismissStreakRuleNotice) {
                    Text(s.actionClose, color = colors.accentText)
                }
            }
        }

        // 2x2 KPI Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = s.statsDailyStreak,
                value = s.statsDaysValue.replace("{days}", stats.streak.toString()),
                icon = VbIcons.LocalFireDepartment,
                tint = colors.streakOrange,
                bg = colors.streakSoftBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = s.statsLearned,
                value = "${stats.learned} / ${stats.total}",
                icon = VbIcons.CheckCircle,
                tint = colors.successGreen,
                bg = colors.successSoftBg,
                modifier = Modifier.weight(1f)
            )
        }
        if (stats.freezesLeft > 0) {
            Text(
                text = s.streakFreezesLeft.replace("{count}", stats.freezesLeft.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = colors.accentText
            )
        } else if (stats.streak == 0 && stats.bestStreak > 0) {
            Text(
                text = s.streakBrokenGentle.replace("{best}", stats.bestStreak.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.dim
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = s.statsAccuracy,
                value = if (stats.totalReviews > 0) "%${stats.accuracyPct}" else "—",
                icon = VbIcons.Psychology,
                tint = colors.accentText,
                bg = colors.softAccentBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = s.statsTotalReviews,
                value = "${stats.totalReviews}",
                icon = VbIcons.Timeline,
                tint = colors.infoSky,
                bg = colors.infoSoftBg,
                modifier = Modifier.weight(1f)
            )
        }

        // En İyi Saatin (Aşama 10)
        SnapCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = s.bestHourTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(8.dp))
            if (!bestHour.hasEnoughData || bestHour.bestHour == null) {
                Text(
                    text = s.bestHourNotEnough
                        .replace("{min}", com.snapword.app.domain.study.BestStudyHour.MIN_TOTAL_REVIEWS.toString())
                        .replace("{hourMin}", com.snapword.app.domain.study.BestStudyHour.MIN_HOUR_REVIEWS.toString())
                        .replace("{count}", bestHour.totalReviewsAnalyzed.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dim
                )
            } else {
                val h = bestHour.bestHour!!
                val hourLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(h)
                val endLabel = com.snapword.app.domain.study.BestStudyHour.formatHour(bestHour.windowEndHour ?: ((h + 2) % 24))
                val isSet = reminderEnabled && reminderHour == h
                Text(
                    text = s.statsBestHourDetail.replace("{start}", hourLabel).replace("{end}", endLabel).replace("{pct}", (bestHour.bestHourAccuracyPct ?: 0).toString()).replace("{count}", bestHour.bestHourReviews.toString()),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.accentText
                )
                Spacer(Modifier.height(10.dp))
                val maxBucket = (bestHour.buckets.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    bestHour.buckets.forEach { b ->
                        val frac = if (b.total == 0) 0f else (b.total.toFloat() / maxBucket.toFloat()).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (b.total == 0) 4.dp else (8 + 36 * frac).dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                .background(if (b.hour == h) colors.accent else if (b.total > 0) colors.dim.copy(alpha = 0.45f) else colors.raised)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("00", "06", "12", "18", "23").forEach { lbl ->
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.dim)
                    }
                }
                Spacer(Modifier.height(10.dp))
                VbButton(
                    text = if (isSet) s.bestHourReminderActive.replace("{hour}", hourLabel) else s.bestHourSetReminder.replace("{hour}", hourLabel),
                    primary = !isSet,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            pendingBestHour = h
                            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onApplyBestHourReminder(h)
                        }
                    }
                )
            }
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
                            s.statsDaysValue.replace("{days}", rounded.toString())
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

        // 7-day bar chart + weekly comparison
        SnapCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = s.statsLast7Days,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = s.statsWeekCompare
                    .replace("{cur}", stats.weekCurrent.toString())
                    .replace("{prev}", stats.weekPrevious.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.dim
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
                            text = localizedDayShort(day.date.dayOfWeek, s),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 30-day heatmap + monthly comparison + top field
        if (stats.last30Days.isNotEmpty()) {
            SnapCard(contentPadding = PaddingValues(18.dp)) {
                Text(s.statsMonthHeatmap, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(4.dp))
                Text(
                    s.statsMonthCompare.replace("{cur}", stats.monthCurrent.toString()).replace("{prev}", stats.monthPrevious.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dim
                )
                if (!topField.isNullOrBlank()) {
                    Text(
                        s.statsTopField.replace("{field}", topField),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentText
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stats.last30Days.forEach { d ->
                        val alpha = when {
                            d.count >= 15 -> 1f
                            d.count >= 5 -> 0.65f
                            d.count > 0 -> 0.3f
                            else -> 0.08f
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.accent.copy(alpha = alpha))
                        )
                    }
                }
            }
        }

        // Badges grid (Compose Canvas emblems, zero raster images)
        if (badges.isNotEmpty()) {
            SnapCard(contentPadding = PaddingValues(18.dp)) {
                Text(s.badgesTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    badges.forEach { b ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.raised)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            BadgeEmblem(unlocked = b.level > 0, accent = colors.accent, dim = colors.dim)
                            Column {
                                Text(b.title, style = MaterialTheme.typography.labelMedium, color = colors.text, fontWeight = FontWeight.Bold)
                                val sub = if (b.level > 0) "Sv. ${b.level} · ${b.value}" else "${b.value}/${b.nextTarget ?: 0}"
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.dim)
                            }
                        }
                    }
                }
            }
        }

        if (showShareDialog) {
            var selectedType by remember { mutableStateOf(ShareCardType.WEEKLY) }
            var includeWords by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { showShareDialog = false },
                title = { Text(s.shareAchievement) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val items = listOf(
                                ShareCardType.BADGE to s.shareTypeBadge,
                                ShareCardType.WEEKLY to s.shareTypeWeekly,
                                ShareCardType.STREAK to s.shareTypeStreak,
                                ShareCardType.MONTHLY to s.shareTypeMonthly
                            )
                            items.forEach { (type, label) ->
                                VbChoicePill(text = label, selected = selectedType == type, onClick = { selectedType = type })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(s.shareIncludeWords, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = includeWords, onCheckedChange = { includeWords = it })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val words = stats.mostLooked.map { it.word }
                        val card = ShareCardContent.fromStats(
                            type = selectedType,
                            stats = stats,
                            badges = badges,
                            includeWords = includeWords,
                            sampleWords = words,
                            topField = topField
                        )
                        AndroidShareCardRenderer.sharePng(context, card)
                        showShareDialog = false
                    }) { Text(s.shareAchievement) }
                },
                dismissButton = {
                    TextButton(onClick = { showShareDialog = false }) { Text(s.actionCancel) }
                }
            )
        }

        // Most Looked Up
        RankWordCard(
            title = s.statsMostLooked,
            emptyText = s.statsMostLookedEmpty,
            entries = stats.mostLooked,
            metricLabel = { "${it.lookupCount}×" },
            metricColor = MaterialTheme.colorScheme.primary,
            onSpeak = onSpeak
        )

        // Hardest Words
        RankWordCard(
            title = s.statsHardest,
            emptyText = s.statsHardestEmpty,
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
                        contentDescription = SnapTheme.strings.actionSpeak,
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

private fun localizedDayShort(day: DayOfWeek, s: com.snapword.app.i18n.AppStrings): String = when (day) {
    DayOfWeek.MONDAY -> s.dayMon
    DayOfWeek.TUESDAY -> s.dayTue
    DayOfWeek.WEDNESDAY -> s.dayWed
    DayOfWeek.THURSDAY -> s.dayThu
    DayOfWeek.FRIDAY -> s.dayFri
    DayOfWeek.SATURDAY -> s.daySat
    DayOfWeek.SUNDAY -> s.daySun
}

@Composable
private fun BadgeEmblem(unlocked: Boolean, accent: Color, dim: Color) {
    val fill = if (unlocked) accent else dim.copy(alpha = 0.25f)
    val ring = if (unlocked) accent else dim.copy(alpha = 0.45f)
    Canvas(modifier = Modifier.size(28.dp)) {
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
