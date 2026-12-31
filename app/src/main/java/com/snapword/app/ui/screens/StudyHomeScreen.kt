package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.StudyMode
import com.snapword.app.ui.components.VbBanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun StudyHomeScreen(
    stats: DashboardStats,
    statusCounts: WordStatusCounts,
    sessionCounts: SessionCounts,
    settings: AppSettings,
    pausedUnseenCount: Int,
    hasClipboardReady: Boolean = false,
    onUseClipboard: () -> Unit = {},
    onDismissClipboard: () -> Unit = {},
    onStartSession: (StudyMode) -> Unit,
    onPickWords: () -> Unit,
    onRequeuePausedUnseen: () -> Unit,
    onDismissPausedPrompt: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAudio: () -> Unit = {},
    onOpenDuel: () -> Unit = {},
    onOpenAdd: (initialTab: Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onDismissBanner: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    var showModePicker by remember { mutableStateOf(false) }

    if (showModePicker) {
        AlertDialog(
            onDismissRequest = { showModePicker = false },
            containerColor = c.panel,
            title = {
                Text(
                    text = s.studyModeTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val modes = listOf(
                        Triple(StudyMode.MIXED, s.studyModeMixed, s.studyModeMixedSub),
                        Triple(StudyMode.QUIZ, s.studyModeQuiz, s.studyModeQuizSub),
                        Triple(StudyMode.CLOZE, s.studyModeCloze, s.studyModeClozeSub),
                        Triple(StudyMode.TYPING, s.studyModeTyping, s.studyModeTypingSub),
                        Triple(StudyMode.CARDS, s.studyModeCards, s.studyModeCardsSub)
                    )
                    modes.forEach { (mode, title, subtitle) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp))
                                .clickable {
                                    showModePicker = false
                                    onStartSession(mode)
                                },
                            shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                            color = c.raised,
                            border = BorderStroke(
                                width = if (mode == StudyMode.MIXED) 1.dp else 0.5.dp,
                                color = if (mode == StudyMode.MIXED) c.accent.copy(alpha = 0.65f) else c.line
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (mode == StudyMode.MIXED) c.accentText else c.text
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.dim
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                VbTextButton(text = s.actionCancel, onClick = { showModePicker = false })
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimal brand header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = VbIcons.Bolt,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Boltfolio",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            VbTextButton(s.homeGuideBtn, onClick = onOpenGuide)
            VbTextButton(s.actionAddShort, onClick = { onOpenAdd(0) }, accent = true)
        }

        VbBanner(
            text = if (hasClipboardReady) s.homeClipboardReady else s.homeClipboardAlways,
            modifier = Modifier.clickable(onClick = onUseClipboard),
            dotColor = if (hasClipboardReady) c.accent else c.dim.copy(alpha = 0.55f)
        ) {
            VbTextButton(s.homeClipboardAction, onClick = onUseClipboard, accent = true)
        }

        if (!settings.pausedPromptHandled && pausedUnseenCount > 0) {
            VbBanner(
                text = s.homePausedPrompt.replace("{count}", pausedUnseenCount.toString()),
                dotColor = c.accent
            ) {
                VbTextButton(s.actionNo, onClick = onDismissPausedPrompt)
                VbTextButton(s.actionQueueAll, onClick = onRequeuePausedUnseen, accent = true)
            }
        }

        Spacer(Modifier.height(2.dp))

        // Hero queued count + compact Mastery Ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${sessionCounts.totalQueued}",
                    style = MaterialTheme.typography.displayLarge,
                    color = c.text
                )
                Text(
                    text = s.homeQueuedWords,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = c.dim
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        sessionCounts.totalQueued == 0 && statusCounts.total == 0 ->
                            s.homeEmptyNotebook
                        sessionCounts.totalQueued == 0 ->
                            s.homeAllDone
                        sessionCounts.total < sessionCounts.totalQueued ->
                            s.homeFirstRoundEta.replace("{count}", sessionCounts.total.toString()).replace("{min}", sessionCounts.minutes.toString())
                        else ->
                            s.homeRoundEta.replace("{min}", sessionCounts.minutes.toString())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim
                )
            }
            if (statusCounts.total > 0) {
                val totalF = statusCounts.total.toFloat().coerceAtLeast(1f)
                val learnedSweep = (statusCounts.learned / totalF) * 360f
                val learningSweep = (statusCounts.learning / totalF) * 360f
                val queuedSweep = (statusCounts.queued / totalF) * 360f
                val pct = ((statusCounts.learned * 100) / statusCounts.total).coerceIn(0, 100)
                Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(84.dp)) {
                        val strokeW = 8.dp.toPx()
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                        val style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        drawArc(color = c.line.copy(alpha = 0.45f), startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                        var start = -90f
                        if (learnedSweep > 0f) {
                            drawArc(color = c.ok, startAngle = start, sweepAngle = learnedSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                            start += learnedSweep
                        }
                        if (learningSweep > 0f) {
                            drawArc(color = c.accent, startAngle = start, sweepAngle = learningSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                            start += learningSweep
                        }
                        if (queuedSweep > 0f) {
                            drawArc(color = c.dim.copy(alpha = 0.55f), startAngle = start, sweepAngle = queuedSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%$pct", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                        Text(s.homeMasteryLabel, style = MaterialTheme.typography.labelSmall, color = c.dim)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (sessionCounts.totalQueued > 0) {
                VbButton(s.actionStartStudy, onClick = { showModePicker = true }, modifier = Modifier.fillMaxWidth())
                VbTextButton(s.homePickWords, onClick = onPickWords, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (statusCounts.total > 0) {
                VbButton(s.homePickWords, onClick = onPickWords, modifier = Modifier.fillMaxWidth())
            } else {
                VbButton(s.homeAddFirstWord, onClick = { onOpenAdd(0) }, modifier = Modifier.fillMaxWidth())
            }
        }

        // 3-column hairline summary
        HorizontalDivider(color = c.line, thickness = 1.dp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeMetric("${statusCounts.total}", s.homeMetricWords, Modifier.weight(1f))
            HomeMetric("${statusCounts.learned}", s.homeMetricLearned, Modifier.weight(1f))
            HomeMetric("${stats.streak}", s.homeMetricStreak, Modifier.weight(1f))
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)

        // 2x2 feature tile grid replacing stacked text rows
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeFeatureTile(
                    icon = VbIcons.Book,
                    title = s.homeStoryTitle,
                    tag = s.homeTileStoryTag,
                    onClick = onOpenStory,
                    modifier = Modifier.weight(1f)
                )
                HomeFeatureTile(
                    icon = VbIcons.VolumeUp,
                    title = s.audioTitle,
                    tag = s.homeTileAudioTag,
                    onClick = onOpenAudio,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeFeatureTile(
                    icon = VbIcons.Bolt,
                    title = s.duelTitle,
                    tag = s.homeTileDuelTag,
                    onClick = onOpenDuel,
                    modifier = Modifier.weight(1f)
                )
                HomeFeatureTile(
                    icon = VbIcons.Add,
                    title = s.homeManualAdd,
                    tag = s.homeTileAddTag,
                    onClick = { onOpenAdd(1) },
                    modifier = Modifier.weight(1f)
                )
            }
            // Compact free-practice pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeFreePill(
                    label = s.homeFreeCards,
                    onClick = onOpenFlashcards,
                    modifier = Modifier.weight(1f)
                )
                HomeFreePill(
                    label = s.homeFreeQuiz,
                    onClick = onOpenQuiz,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!settings.hasApiKey && !settings.freeBannerDismissed) {
            VbBanner(s.homeOfflineBanner) {
                VbTextButton(s.tabSettings, onClick = onOpenSettings, accent = true)
                IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                    Icon(VbIcons.Close, contentDescription = s.actionHide, tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val c = SnapTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun HomeFeatureTile(
    icon: ImageVector,
    title: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeFreePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = c.raised,
        border = BorderStroke(1.dp, c.line.copy(alpha = 0.8f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
