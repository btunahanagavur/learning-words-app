package com.vocabolt.desktop.ui.screens

import com.vocabolt.desktop.ui.components.VbIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.StudyMode
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.screens.DailySessionUiState
import com.vocabolt.desktop.ui.BulkUndoAction
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.DesktopTab
import com.vocabolt.desktop.ui.components.VbBanner
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toLocalDateTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val s = VocaTheme.strings
    val c = VocaTheme.colors
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val statusCountsFlow = remember { appState.repository.observeStatusCounts() }
    val countsFlow = remember(settings.sessionSize, settings.dailyNewLimit) {
        appState.repository.observeSessionCounts(settings.sessionSize, settings.dailyNewLimit)
    }
    val pausedUnseenFlow = remember { appState.repository.observePausedUnseenCount() }

    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val statusCounts by statusCountsFlow.collectAsState(initial = WordStatusCounts())
    val counts by countsFlow.collectAsState(initial = SessionCounts())
    val pausedUnseen by pausedUnseenFlow.collectAsState(initial = 0)

    var showModePicker by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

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
                                    appState.startDailySession(mode)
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

    if (showGuideDialog || (settings.onlineConsentAsked && !settings.onboardingSeen && !appState.sessionActive && !appState.storyActive && !appState.audioActive && !appState.duelActive)) {
        val steps = remember(s) {
            listOf(
                Pair(s.guideStep1Title, s.guideStep1Desktop),
                Pair(s.guideStep2Title, s.guideStep2Body),
                Pair(s.guideStep3Title, s.guideStep3Body),
                Pair(s.guideStep4Title, s.guideStep4Body)
            )
        }
        var stepIdx by remember { mutableIntStateOf(0) }
        val (title, body) = steps[stepIdx]
        val isLast = stepIdx == steps.lastIndex
        val dismissGuide = {
            showGuideDialog = false
            if (!settings.onboardingSeen) appState.prefs.setOnboardingSeen(true)
        }
        Dialog(onDismissRequest = dismissGuide) {
            Surface(
                shape = RoundedCornerShape(DesignTokens.DIALOG_RADIUS_DP.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line),
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(s.guideTitle, style = MaterialTheme.typography.labelLarge, color = c.accentText)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (stepIdx == 0) {
                            Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(26.dp))
                        } else {
                            Text(
                                "${stepIdx + 1}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.accent
                            )
                        }
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = c.text, textAlign = TextAlign.Center)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = c.dim, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        steps.indices.forEach { dot ->
                            Box(
                                modifier = Modifier
                                    .size(if (dot == stepIdx) 10.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (dot == stepIdx) c.accent else c.line)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VbTextButton(s.guideSkip, onClick = dismissGuide)
                        VbButton(
                            text = if (isLast) s.guideDone else s.guideNext,
                            primary = true,
                            onClick = { if (isLast) dismissGuide() else stepIdx++ }
                        )
                    }
                }
            }
        }
    }

    if (appState.sessionActive) {
        DesktopSessionPane(appState, autoSpeak = settings.autoSpeak, counts = counts)
    } else if (appState.storyActive) {
        StoryDesktopScreen(appState, onBack = { appState.storyActive = false })
    } else if (appState.audioActive) {
        AudioStudyDesktopScreen(appState, onBack = { appState.audioActive = false })
    } else if (appState.duelActive) {
        WordDuelDesktopScreen(appState, onBack = { appState.duelActive = false })
    } else {
        DesktopHomePane(
            stats = stats,
            statusCounts = statusCounts,
            counts = counts,
            hotkey = settings.hotkeySpec,
            popupVisible = appState.popupVisible,
            showPausedPrompt = !settings.pausedPromptHandled && pausedUnseen > 0,
            pausedUnseenCount = pausedUnseen,
            onRequeuePaused = {
                appState.prefs.setPausedPromptHandled(true)
                appState.launchAction(s.homeRequeueError) {
                    val prev = appState.repository.requeuePausedUnseen()
                    if (prev.isNotEmpty()) {
                        val msg = s.homeRequeuedToast.replace("{count}", prev.size.toString())
                        appState.showPendingUndo(BulkUndoAction.ReviewStates(msg, prev))
                        appState.showToast(msg)
                    }
                }
            },
            onDismissPausedPrompt = { appState.prefs.setPausedPromptHandled(true) },
            onStartSession = { showModePicker = true },
            onPasteLookup = { appState.openQuickLookupFromClipboard() },
            onPickWords = { appState.openLibraryForSelection() },
            onOpenStory = { appState.storyActive = true },
            onOpenAudio = { appState.audioActive = true },
            onOpenDuel = { appState.duelActive = true },
            onOpenLibrary = { appState.selectedTab = DesktopTab.LIBRARY },
            onOpenGuide = { showGuideDialog = true },
            undoAction = appState.pendingUndo,
            onUndo = { appState.performUndo() }
        )
    }
}

@Composable
private fun DesktopHomePane(
    stats: DashboardStats,
    statusCounts: WordStatusCounts,
    counts: SessionCounts,
    hotkey: String,
    popupVisible: Boolean,
    showPausedPrompt: Boolean,
    pausedUnseenCount: Int,
    onRequeuePaused: () -> Unit,
    onDismissPausedPrompt: () -> Unit,
    onStartSession: () -> Unit,
    onPasteLookup: () -> Unit,
    onPickWords: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenDuel: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenGuide: () -> Unit,
    undoAction: BulkUndoAction?,
    onUndo: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val focus = remember { FocusRequester() }
    LaunchedEffect(popupVisible) {
        if (!popupVisible) runCatching { focus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter) && counts.totalQueued > 0) {
                    onStartSession()
                    true
                } else false
            }
            .focusable()
            .padding(horizontal = 48.dp, vertical = 28.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            if (showPausedPrompt) {
                VbBanner(
                    text = s.homePausedPrompt.replace("{count}", pausedUnseenCount.toString()),
                    dotColor = c.accent
                ) {
                    VbTextButton(s.actionNo, onClick = onDismissPausedPrompt)
                    VbButton(s.actionQueueAll, onClick = onRequeuePaused, primary = false)
                }
            }

            undoAction?.let { undo ->
                VbBanner(text = undo.label, dotColor = c.ok) {
                    VbTextButton(s.actionUndo, onClick = onUndo, accent = true)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Ana odak satırı: sol dev sayı + sağ 7 günlük grafik
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(48.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${counts.totalQueued}",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.text
                    )
                    Text(
                        text = s.homeQueuedWords,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                        color = c.dim
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            counts.totalQueued == 0 && statusCounts.total == 0 ->
                                s.homeEmptyDesktop.replace("{hotkey}", hotkey)
                            counts.totalQueued == 0 ->
                                s.homeAllDone
                            counts.total < counts.totalQueued ->
                                s.homeFirstRoundEta.replace("{count}", counts.total.toString()).replace("{min}", counts.minutes.toString())
                            else ->
                                s.homeRoundEta.replace("{min}", counts.minutes.toString())
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (counts.totalQueued > 0) {
                            VbButton(s.actionStartStudy, onClick = onStartSession, primary = true)
                            VbTextButton(s.homePickWords, onClick = onPickWords)
                        } else if (statusCounts.total > 0) {
                            VbButton(s.homePickWords, onClick = onPickWords, primary = true)
                        } else {
                            VbButton(s.homeAddWordsToNotebook, onClick = onOpenLibrary, primary = true)
                        }
                        VbTextButton(s.homeClipboardAction, onClick = onPasteLookup, accent = true)
                        if (statusCounts.total >= 2) {
                            VbTextButton(s.storyTitle, onClick = onOpenStory)
                            VbTextButton(s.homeAudioShort, onClick = onOpenAudio)
                        }
                        if (statusCounts.total >= 4) {
                            VbTextButton(s.duelTitle, onClick = onOpenDuel)
                        }
                        VbTextButton(s.homeGuideBtn, onClick = onOpenGuide)
                    }
                }

                // Sağ: Ustalık halkası + Son 7 gün çubuk grafiği
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    if (statusCounts.total > 0) {
                        val totalF = statusCounts.total.toFloat().coerceAtLeast(1f)
                        val learnedSweep = (statusCounts.learned / totalF) * 360f
                        val learningSweep = (statusCounts.learning / totalF) * 360f
                        val queuedSweep = (statusCounts.queued / totalF) * 360f
                        val pct = ((statusCounts.learned * 100) / statusCounts.total).coerceIn(0, 100)
                        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(92.dp)) {
                                val strokeW = 9.dp.toPx()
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
                                Text("%$pct", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.text)
                                Text(s.homeMasteryLabel, style = MaterialTheme.typography.labelSmall, color = c.dim)
                            }
                        }
                    }
                    MiniWeekChart(
                        stats = stats,
                        modifier = Modifier.width(260.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Sade 3 sütunlu alt sayaç (çerçevesiz, sadece üst hairline)
            HorizontalDivider(color = c.line, thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                FooterMetric("${statusCounts.total}", s.homeMetricWords, Modifier.weight(1f))
                FooterMetric("${statusCounts.learned}", s.homeMetricLearned, Modifier.weight(1f))
                FooterMetric("${stats.streak}", s.homeMetricStreak, Modifier.weight(1f))
            }

            Text(
                text = s.homeDesktopHints.replace("{hotkey}", hotkey),
                style = MaterialTheme.typography.bodySmall,
                color = c.dim.copy(alpha = 0.72f)
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun MiniWeekChart(stats: DashboardStats, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            s.statsLast7Days,
            style = MaterialTheme.typography.labelMedium,
            color = c.dim
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    if (day.count > 0) {
                        Text(
                            "${day.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) c.accentText else c.dim
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(if (day.count == 0) 4.dp else (14 + 58 * frac).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isToday) c.accent else c.raised)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when (day.date.dayOfWeek.toJavaDayOfWeek()) { java.time.DayOfWeek.MONDAY -> s.dayMon; java.time.DayOfWeek.TUESDAY -> s.dayTue; java.time.DayOfWeek.WEDNESDAY -> s.dayWed; java.time.DayOfWeek.THURSDAY -> s.dayThu; java.time.DayOfWeek.FRIDAY -> s.dayFri; java.time.DayOfWeek.SATURDAY -> s.daySat; java.time.DayOfWeek.SUNDAY -> s.daySun },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) c.text else c.dim
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = c.text
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun DesktopSessionPane(
    appState: DesktopAppState,
    autoSpeak: Boolean,
    counts: SessionCounts
) {
    val c = VocaTheme.colors
    val controller = appState.sessionController
    val state by controller.state.collectAsState()
    val question = state.question
    var typed by remember(state.questionSeq) { mutableStateOf("") }
    val rootFocus = remember { FocusRequester() }
    val textFocus = remember { FocusRequester() }

    val mayHearWord = question?.kind == QuestionKind.MEANING_CHOICE || state.verdict != null
    LaunchedEffect(state.questionSeq, mayHearWord) {
        if (autoSpeak && question != null && mayHearWord) {
            appState.speaker.speak(question.entry.word)
        }
    }
    LaunchedEffect(state.questionSeq, state.verdict, appState.popupVisible) {
        if (appState.popupVisible) return@LaunchedEffect
        if (question?.kind?.isTyped == true && state.verdict == null) {
            runCatching { textFocus.requestFocus() }
        } else {
            runCatching { rootFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.Escape -> {
                        appState.exitDailySession()
                        true
                    }
                    Key.Enter, Key.NumPadEnter -> {
                        when {
                            state.finished -> {
                                if (!state.customSelection && counts.totalQueued > 0) {
                                    controller.start()
                                } else {
                                    appState.exitDailySession()
                                }
                                true
                            }
                            state.verdict != null -> {
                                controller.next()
                                true
                            }
                            question?.kind == QuestionKind.SELF && !state.revealed -> {
                                controller.reveal()
                                true
                            }
                            else -> false
                        }
                    }
                    Key.Spacebar -> {
                        if (question?.kind == QuestionKind.SELF && !state.revealed && state.verdict == null) {
                            controller.reveal()
                            true
                        } else false
                    }
                    Key.F1 -> {
                        if (question?.kind?.isTyped == true && state.verdict == null) {
                            controller.showHint()
                            true
                        } else false
                    }
                    Key.One, Key.Two, Key.Three, Key.Four,
                    Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4 -> {
                        if (state.verdict != null || question == null) return@onPreviewKeyEvent false
                        val idx = when (ev.key) {
                            Key.One, Key.NumPad1 -> 0
                            Key.Two, Key.NumPad2 -> 1
                            Key.Three, Key.NumPad3 -> 2
                            else -> 3
                        }
                        when {
                            question.kind.isChoice -> {
                                question.options.getOrNull(idx)?.let {
                                    controller.choose(it)
                                    true
                                } ?: false
                            }
                            question.kind == QuestionKind.SELF && state.revealed -> {
                                if (idx == 0) {
                                    controller.selfGrade(false)
                                    true
                                } else if (idx == 1) {
                                    controller.selfGrade(true)
                                    true
                                } else false
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 48.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { appState.exitDailySession() }) {
                    Icon(VbIcons.ArrowBack, contentDescription = VocaTheme.strings.actionExit, tint = c.dim)
                }
                val progress = if (state.planned == 0) 0f else state.completed.toFloat() / state.planned
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = c.accent,
                    trackColor = c.raised,
                    modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(12.dp))
                Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelMedium, color = c.dim)
            }

            when {
                state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent)
                }
                state.finished -> DesktopSessionSummary(
                    state = state,
                    remainingQueued = counts.totalQueued,
                    onContinue = { controller.start() },
                    onDone = { appState.exitDailySession() }
                )
                question != null -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        DesktopQuestionBody(
                            state = state,
                            question = question,
                            typed = typed,
                            onTypedChange = { typed = it },
                            textFocus = textFocus,
                            onChoose = { controller.choose(it) },
                            onSubmitTyped = { controller.submitTyped(typed) },
                            onShowHint = { controller.showHint() },
                            onReveal = { controller.reveal() },
                            onSelfGrade = { controller.selfGrade(it) },
                            onDontKnow = { controller.dontKnow() },
                            onAlreadyKnow = { controller.alreadyKnowIt() },
                            onAcceptAnyway = { controller.acceptAnyway() },
                            onNext = { controller.next() },
                            onSpeak = { appState.speaker.speak(it) }
                        )
                    }
                }
                else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    VbButton(VocaTheme.strings.actionRetry, onClick = { controller.start() })
                }
            }
            state.error?.let {
                Text(it, color = c.bad, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DesktopQuestionBody(
    state: DailySessionUiState,
    question: Question,
    typed: String,
    onTypedChange: (String) -> Unit,
    textFocus: FocusRequester,
    onChoose: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onShowHint: () -> Unit,
    onReveal: () -> Unit,
    onSelfGrade: (Boolean) -> Unit,
    onDontKnow: () -> Unit,
    onAlreadyKnow: () -> Unit,
    onAcceptAnyway: () -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val entry = question.entry
    val answered = state.verdict != null
    val cloze = question.cloze.takeIf { question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE }
    val meaning = QuestionFactory.shortMeaning(entry.turkish)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = when (question.kind) {
                QuestionKind.MEANING_CHOICE -> if (state.isNew) s.sessionQNewMeaning else s.sessionQMeaning
                QuestionKind.WORD_CHOICE -> s.sessionQWord
                QuestionKind.CLOZE_CHOICE -> s.sessionQClozeChoice
                QuestionKind.TYPE_CLOZE -> s.sessionQTypeCloze
                QuestionKind.TYPE_WORD -> s.sessionQTypeWord
                QuestionKind.SELF -> s.sessionQSelf
            },
            style = MaterialTheme.typography.labelLarge,
            color = c.accentText
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    cloze != null -> cloze.masked
                    question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF -> entry.word
                    else -> meaning
                },
                style = MaterialTheme.typography.displaySmall,
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            if (question.kind == QuestionKind.MEANING_CHOICE || answered) {
                IconButton(onClick = { onSpeak(entry.word) }) {
                    Icon(VbIcons.VolumeUp, contentDescription = s.actionSpeak, tint = c.dim)
                }
            }
        }
        if ((question.kind == QuestionKind.MEANING_CHOICE || answered) && entry.phonetic.isNotBlank()) {
            Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
        }
        if (cloze != null && meaning.isNotBlank()) {
            Text(s.sessionMeaningHint.replace("{meaning}", meaning), style = MaterialTheme.typography.bodyMedium, color = c.dim)
        }
        if (state.hintShown && question.kind.isTyped) {
            Text(
                s.sessionLetterHint.replace("{prefix}", entry.word.take(2)).replace("{len}", entry.word.length.toString()),
                style = MaterialTheme.typography.bodyMedium,
                color = c.accentText
            )
        }
    }

    HorizontalDivider(color = c.line, thickness = 1.dp)

    when {
        question.kind.isChoice -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                question.options.forEachIndexed { idx, opt ->
                    val isCorrect = opt == question.correctOption
                    val isPicked = opt == state.answer
                    val bg = when {
                        answered && isCorrect -> c.okSoft
                        answered && isPicked && !isCorrect -> c.badSoft
                        else -> c.panel
                    }
                    val border = when {
                        answered && isCorrect -> c.ok
                        answered && isPicked && !isCorrect -> c.bad
                        else -> c.line
                    }
                    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(enabled = !answered) { onChoose(opt) },
                        shape = shape,
                        color = bg,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                listOf("A", "B", "C", "D").getOrElse(idx) { "${idx + 1}" },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (answered && isCorrect) c.ok else if (answered && isPicked) c.bad else c.accentText,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(
                                opt,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = c.text,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.dim.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
        question.kind.isTyped -> {
            val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(shape)
                    .background(c.panel)
                    .border(1.dp, if (!answered) c.line else c.line.copy(alpha = 0.5f), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (typed.isEmpty()) {
                    Text(s.sessionTypePlaceholder, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                }
                BasicTextField(
                    value = typed,
                    onValueChange = onTypedChange,
                    enabled = !answered,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(textFocus)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                if (answered) onNext() else if (typed.isNotBlank()) onSubmitTyped()
                                true
                            } else false
                        }
                )
            }
            if (!answered) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    VbButton(s.sessionCheck, onClick = onSubmitTyped, enabled = typed.isNotBlank())
                    if (!state.hintShown) {
                        VbTextButton(s.sessionHintF1, onClick = onShowHint)
                    }
                }
            }
        }
        question.kind == QuestionKind.SELF -> {
            if (!state.revealed) {
                VbButton(s.sessionRevealSpace, onClick = onReveal, modifier = Modifier.fillMaxWidth())
            } else {
                Text(entry.turkish, style = MaterialTheme.typography.headlineSmall, color = c.accentText)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VbButton(s.sessionSelfNo, onClick = { onSelfGrade(false) }, primary = false, modifier = Modifier.weight(1f))
                    VbButton(s.sessionSelfYes, onClick = { onSelfGrade(true) }, primary = true, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (!answered && question.kind != QuestionKind.SELF) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VbTextButton(s.sessionDontKnow, onClick = onDontKnow)
            if (state.isNew) {
                VbTextButton(s.sessionAlreadyKnow, onClick = onAlreadyKnow)
            }
        }
    }

    if (answered) {
        val ok = state.verdict == Verdict.CORRECT
        val almost = state.verdict == Verdict.TYPO
        VbBanner(
            text = when {
                ok -> s.sessionCorrectBanner.replace("{word}", entry.word).replace("{meaning}", entry.turkish)
                almost -> s.sessionTypoBanner.replace("{word}", entry.word)
                else -> s.sessionWrongBanner.replace("{word}", entry.word).replace("{meaning}", entry.turkish)
            },
            dotColor = if (ok || almost) c.ok else c.bad
        ) {
            if (!ok && !almost && question.kind.isTyped && state.answer.isNotBlank()) {
                VbTextButton(s.sessionAcceptAnyway, onClick = onAcceptAnyway)
            }
            VbButton(s.sessionContinueEnter, onClick = onNext)
        }
    }
}

@Composable
private fun DesktopSessionSummary(
    state: DailySessionUiState,
    remainingQueued: Int,
    onContinue: () -> Unit,
    onDone: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            if (state.planned == 0) s.sessionEmptyTitle else s.sessionDoneTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = c.text
        )
        if (state.planned > 0) {
            Text(
                s.sessionDoneSummary.replace("{done}", state.completed.toString()).replace("{correct}", state.firstTryCorrect.toString()).replace("{newCount}", state.newWords.toString()),
                style = MaterialTheme.typography.bodyLarge,
                color = c.dim
            )
            if (state.newlyEarnedBadges.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.badgesEarnedSession, style = MaterialTheme.typography.titleSmall, color = c.accentText)
                    state.newlyEarnedBadges.forEach { badge ->
                        Text(s.sessionBadgeLevel.replace("{title}", badge.title).replace("{level}", badge.level.toString()), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }
            if (state.struggled.isNotEmpty()) {
                HorizontalDivider(color = c.line, thickness = 1.dp)
                Text(
                    s.sessionStruggledPrefix + state.struggled.joinToString(", ") { it.word },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (remainingQueued > 0) {
                VbButton(s.sessionContinueRemaining.replace("{count}", remainingQueued.toString()), onClick = onContinue, primary = true)
                VbTextButton(s.actionReturnToday, onClick = onDone)
            } else {
                VbButton(s.actionReturnToday, onClick = onDone, primary = true)
            }
        }
    }
}
