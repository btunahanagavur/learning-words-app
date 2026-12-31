package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.SessionCounts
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
    onStartSession: () -> Unit,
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
    onDismissBanner: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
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

        Spacer(Modifier.height(4.dp))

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
                VbButton(s.actionStartStudy, onClick = onStartSession, modifier = Modifier.fillMaxWidth())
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

        // Simple hairline-separated rows for secondary practice modes
        Column(modifier = Modifier.fillMaxWidth()) {
            HomeLinkRow(s.homeCardsTitle, if (statusCounts.queued > 0) s.homeCardsQueued.replace("{count}", statusCounts.queued.toString()) else s.homeCardsFree, onOpenFlashcards)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.homeQuizTitle, s.homeQuizSub, onOpenQuiz)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.homeStoryTitle, s.homeStorySub, onOpenStory)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.audioTitle, s.audioSubtitle, onOpenAudio)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.duelTitle, s.homeDuelSub, onOpenDuel)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.homeManualAdd, s.homeManualAddSub, { onOpenAdd(1) })
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow(s.tabLibrary, s.homeSavedWords.replace("{count}", statusCounts.total.toString()), onOpenLibrary)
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
private fun HomeLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = SnapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            color = c.text,
            modifier = Modifier.weight(1f)
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}
