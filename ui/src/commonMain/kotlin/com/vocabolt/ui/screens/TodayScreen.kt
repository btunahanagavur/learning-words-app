package com.vocabolt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.vocabolt.ui.components.VbIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.screens.DailySessionUiState
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbBanner
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSearchField
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbSevenDayChart
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme

@Composable
fun TodayScreen(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val sessionActive by host.sessionActive.collectAsState()
    val sessionState by host.sessionState.collectAsState()
    if (sessionActive) {
        ActiveSessionView(
            state = sessionState,
            host = host,
            modifier = modifier
        )
    } else {
        TodayDashboard(
            host = host,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayDashboard(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val stats by host.stats.collectAsState()
    val statusCounts by host.statusCounts.collectAsState()
    val sessionCounts by host.sessionCounts.collectAsState()
    var quickQuery by remember { mutableStateOf("") }
    var mixedDialogOpen by remember { mutableStateOf(false) }
    var storyOpen by remember { mutableStateOf(false) }
    var audioOpen by remember { mutableStateOf(false) }
    var duelOpen by remember { mutableStateOf(false) }

    if (storyOpen) {
        StorySheet(host = host, onBack = { storyOpen = false }, modifier = modifier)
        return
    }
    if (audioOpen) {
        AudioStudySheet(host = host, onBack = { audioOpen = false }, modifier = modifier)
        return
    }
    if (duelOpen) {
        WordDuelSheet(host = host, onBack = { duelOpen = false }, modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        VbSearchField(
            value = quickQuery,
            onValueChange = { quickQuery = it },
            placeholder = s.actionSearch,
            onSubmit = {
                val q = quickQuery.trim()
                if (q.isNotEmpty()) {
                    host.openLookup(q)
                    quickQuery = ""
                }
            }
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VbSecondaryButton(
                text = s.todayPasteTranslate,
                onClick = { host.pasteAndTranslate() }
            )
            VbSecondaryButton(
                text = s.writeTitle,
                onClick = {
                    host.clearMixedResult()
                    mixedDialogOpen = true
                }
            )
            if (statusCounts.total >= 2) {
                VbSecondaryButton(
                    text = "AI Mini Hikâye",
                    onClick = { storyOpen = true }
                )
                VbSecondaryButton(
                    text = "Kulaklıkla 5 dk",
                    onClick = { audioOpen = true }
                )
            }
            if (statusCounts.total >= 4) {
                VbSecondaryButton(
                    text = s.duelTitle,
                    onClick = { duelOpen = true }
                )
            }
        }

        VbSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.tabToday,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (sessionCounts.total > 0) {
                            "${sessionCounts.total} · ~${sessionCounts.minutes} dk"
                        } else {
                            s.todayReady
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.text
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (statusCounts.total > 0) {
                        val totalF = statusCounts.total.toFloat().coerceAtLeast(1f)
                        val learnedSweep = (statusCounts.learned / totalF) * 360f
                        val learningSweep = (statusCounts.learning / totalF) * 360f
                        val queuedSweep = (statusCounts.queued / totalF) * 360f
                        val pct = ((statusCounts.learned * 100) / statusCounts.total).coerceIn(0, 100)
                        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                val strokeW = 5.5.dp.toPx()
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
                            Text("%$pct", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                        }
                    }
                    if (stats.streak > 0 || stats.freezesLeft > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                VbIcons.LocalFireDepartment,
                                contentDescription = null,
                                tint = c.accentText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (stats.freezesLeft > 0) "${stats.streak} · ❄${stats.freezesLeft}" else "${stats.streak}",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.accentText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniStatPill(label = s.statusQueued, value = sessionCounts.reviews.toString(), accent = true, modifier = Modifier.weight(1f))
                MiniStatPill(label = s.todayNewLabel, value = sessionCounts.fresh.toString(), accent = false, modifier = Modifier.weight(1f))
                MiniStatPill(label = s.tabToday, value = "${stats.todayCount}/${stats.dailyGoal}", accent = false, modifier = Modifier.weight(1f))
            }

            val goalFraction = (stats.todayCount.toFloat() / stats.dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { goalFraction },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                color = c.accent,
                trackColor = c.line
            )

            VbPrimaryButton(
                text = s.actionStartStudy,
                onClick = { host.startDailySession() },
                enabled = statusCounts.total > 0,
                modifier = Modifier.fillMaxWidth()
            )
            if (statusCounts.total == 0) {
                Text(
                    text = s.todayEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            }
        }

        VbSectionCard {
            Text(
                text = s.tabLibrary,
                style = MaterialTheme.typography.titleMedium,
                color = c.text
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusTile(label = s.statusQueued, count = statusCounts.queued, dotColor = c.accent)
                StatusTile(label = s.statusLearning, count = statusCounts.learning, dotColor = c.dim)
                StatusTile(label = s.statusLearned, count = statusCounts.learned, dotColor = c.ok)
                StatusTile(label = s.statusPaused, count = statusCounts.paused, dotColor = c.dim.copy(alpha = 0.45f))
            }
        }

        if (stats.last7Days.isNotEmpty()) {
            VbSectionCard {
                Text(
                    text = s.todayLast7Days,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.text
                )
                VbSevenDayChart(days = stats.last7Days)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.panel)
                .border(1.dp, c.line, RoundedCornerShape(12.dp))
                .clickable { host.openManualLookup() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(VbIcons.ContentPaste, contentDescription = null, tint = c.accentText, modifier = Modifier.size(18.dp))
            Text(
                text = s.actionQuickLookup,
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(VbIcons.PlayArrow, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
        }
    }

    if (mixedDialogOpen) {
        MixedWriteDialog(host = host, onDismiss = { mixedDialogOpen = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixedWriteDialog(
    host: VocaIosHost,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val loading by host.mixedLoading.collectAsState()
    val result by host.mixedResult.collectAsState()
    var input by remember { mutableStateOf("") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text(s.writeTitle, color = c.text) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(400) },
                    label = { Text("Türkçe / karışık cümle (≤400)") },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbSecondaryButton(
                        text = s.todayPasteTranslate.substringBefore(" "),
                        onClick = {
                            val pasted = host.pasteIntoMixedWrite()
                            if (pasted.isNotBlank()) input = pasted
                        }
                    )
                    VbPrimaryButton(
                        text = if (loading) s.writeLoading else s.writeReplaceAction,
                        enabled = !loading && input.isNotBlank(),
                        onClick = { host.runMixedWrite(input) },
                        modifier = Modifier.weight(1f)
                    )
                }
                when (val r = result) {
                    is com.snapword.app.data.repository.MixedResult.Done -> {
                        HorizontalDivider(color = c.line)
                        Text(r.text, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        VbSecondaryButton(
                            text = s.actionCopy,
                            onClick = { host.copyToClipboard(r.text) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is com.snapword.app.data.repository.MixedResult.Suggestions -> {
                        HorizontalDivider(color = c.line)
                        Text(s.writeOfflineSuggestions, style = MaterialTheme.typography.labelLarge, color = c.accentText)
                        r.byWord.forEach { (tr, hits) ->
                            if (hits.isNotEmpty()) {
                                Text(
                                    text = "$tr → ${hits.take(3).joinToString(", ") { it.word }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.dim
                                )
                            }
                        }
                    }
                    is com.snapword.app.data.repository.MixedResult.NeedsConsent -> {
                        VbBanner(text = "${s.writeSensitiveTitle}: ${r.reason}", dotColor = c.accent)
                        VbSecondaryButton(
                            text = s.writeSendAnyway,
                            onClick = { host.runMixedWrite(r.text, userConfirmed = true) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is com.snapword.app.data.repository.MixedResult.Failed -> {
                        Text(r.message, style = MaterialTheme.typography.bodySmall, color = c.bad)
                    }
                    null -> Unit
                }
            }
        },
        confirmButton = {
            VbTextButton(text = s.actionClose, onClick = onDismiss)
        }
    )
}

@Composable
private fun MiniStatPill(label: String, value: String, accent: Boolean, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.raised)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (accent) c.accentText else c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusTile(label: String, count: Int, dotColor: Color) {
    val c = VocaTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.raised)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelMedium,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActiveSessionView(
    state: DailySessionUiState,
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = { host.exitSession() }) {
                Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                val progress = if (state.planned > 0) (state.completed.toFloat() / state.planned.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                    color = c.accent,
                    trackColor = c.line
                )
            }
            Text(
                text = "${state.completed}/${state.planned}",
                style = MaterialTheme.typography.labelMedium,
                color = c.dim,
                maxLines = 1
            )
        }

        val packName = state.packName
        if (!packName.isNullOrBlank()) {
            VbBanner(
                text = if (state.practiceMode) "$packName · ${s.actionPracticeAnyway}" else packName,
                dotColor = if (state.practiceMode) c.dim else c.accent
            )
        }

        val errorMsg = state.error
        val currentQuestion = state.question
        when {
            state.loading -> {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent)
                }
            }
            errorMsg != null -> {
                VbSectionCard {
                    Text(text = errorMsg, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                    VbPrimaryButton(text = s.actionClose, onClick = { host.exitSession() }, modifier = Modifier.fillMaxWidth())
                }
            }
            state.finished -> {
                SessionSummaryCard(state = state, onClose = { host.exitSession() })
            }
            currentQuestion != null -> {
                QuestionCard(
                    question = currentQuestion,
                    state = state,
                    host = host
                )
            }
        }
    }
}

@Composable
private fun SessionSummaryCard(
    state: DailySessionUiState,
    onClose: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    VbSectionCard {
        Text(
            text = "Oturum tamamlandı",
            style = MaterialTheme.typography.headlineMedium,
            color = c.text
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniStatPill(label = "Tamamlanan", value = state.completed.toString(), accent = true, modifier = Modifier.weight(1f))
            MiniStatPill(label = "İlk deneme", value = state.firstTryCorrect.toString(), accent = false, modifier = Modifier.weight(1f))
            MiniStatPill(label = "Yeni", value = state.newWords.toString(), accent = false, modifier = Modifier.weight(1f))
        }
        if (state.newlyEarnedBadges.isNotEmpty()) {
            HorizontalDivider(color = c.line)
            Text(text = s.badgesEarnedSession, style = MaterialTheme.typography.titleSmall, color = c.accentText)
            state.newlyEarnedBadges.forEach { b ->
                Text(
                    text = "★ ${b.title} (Sv ${b.level})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text
                )
            }
        }
        if (state.struggled.isNotEmpty()) {
            HorizontalDivider(color = c.line)
            Text(text = "Zorlanılanlar", style = MaterialTheme.typography.titleSmall, color = c.dim)
            state.struggled.forEach { w ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(w.word, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                    Text(w.turkish, style = MaterialTheme.typography.bodyMedium, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        VbPrimaryButton(text = s.actionClose, onClick = onClose, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun QuestionCard(
    question: Question,
    state: DailySessionUiState,
    host: VocaIosHost
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val entry = question.entry
    var typed by remember(state.questionSeq) { mutableStateOf("") }

    LaunchedEffect(state.questionSeq, state.verdict) {
        if (state.verdict != null && question.kind == QuestionKind.WORD_CHOICE) {
            // Keep UI clean; auto-speak is handled inside controller if desired.
        }
    }

    VbSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state.isNew) {
                    Text(
                        text = "Yeni",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.accentText
                    )
                }
                val prompt = when (question.kind) {
                    QuestionKind.MEANING_CHOICE, QuestionKind.SELF -> entry.word
                    QuestionKind.WORD_CHOICE, QuestionKind.TYPE_WORD -> entry.turkish
                    QuestionKind.CLOZE_CHOICE, QuestionKind.TYPE_CLOZE -> question.cloze?.masked ?: entry.word
                }
                Text(
                    text = prompt,
                    style = if (question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    color = c.text
                )
                if ((question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE) &&
                    !question.cloze?.translation.isNullOrBlank()
                ) {
                    Text(
                        text = question.cloze?.translation.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                } else if (question.kind == QuestionKind.MEANING_CHOICE && entry.phonetic.isNotBlank()) {
                    Text(text = entry.phonetic, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
            if (question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF) {
                IconButton(onClick = { host.speak(entry.word) }) {
                    Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.accentText)
                }
            }
        }

        if (question.kind.isChoice) {
            Spacer(Modifier.height(4.dp))
            question.options.forEach { option ->
                val chosen = state.answer == option
                val isCorrect = option == question.correctOption
                val revealed = state.verdict != null
                val bg = when {
                    revealed && isCorrect -> c.okSoft
                    revealed && chosen && !isCorrect -> c.badSoft
                    else -> c.raised
                }
                val border = when {
                    revealed && isCorrect -> c.ok
                    revealed && chosen && !isCorrect -> c.bad
                    else -> c.line
                }
                val fg = when {
                    revealed && isCorrect -> c.ok
                    revealed && chosen && !isCorrect -> c.bad
                    else -> c.text
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !revealed) { host.sessionChoose(option) },
                    shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        } else if (question.kind.isTyped) {
            if (state.hintShown) {
                val hintWord = question.accepted.firstOrNull() ?: entry.word
                val masked = if (hintWord.length <= 2) hintWord else "${hintWord.take(2)}${"_".repeat((hintWord.length - 2).coerceAtMost(8))}"
                Text(text = "İpucu: $masked", style = MaterialTheme.typography.bodySmall, color = c.accentText)
            }
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                enabled = state.verdict == null,
                singleLine = true,
                placeholder = { Text("Cevabı yaz…") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (typed.isNotBlank()) host.sessionSubmitTyped(typed)
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.line,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (state.verdict == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbSecondaryButton(text = "İpucu", onClick = { host.sessionShowHint() })
                    VbPrimaryButton(
                        text = "Kontrol et",
                        onClick = { host.sessionSubmitTyped(typed) },
                        enabled = typed.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else if (question.kind == QuestionKind.SELF) {
            if (!state.revealed) {
                VbPrimaryButton(
                    text = "Anlamı göster",
                    onClick = { host.sessionReveal() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                HorizontalDivider(color = c.line)
                Text(
                    text = entry.turkish,
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.accentText
                )
                if (entry.exampleEn.isNotBlank()) {
                    Text(text = entry.exampleEn, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
                if (entry.exampleTr.isNotBlank()) {
                    Text(text = entry.exampleTr, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VbSecondaryButton(
                        text = "Hatırlamadım",
                        onClick = { host.sessionSelfGrade(false) },
                        modifier = Modifier.weight(1f)
                    )
                    VbPrimaryButton(
                        text = "Hatırladım",
                        onClick = { host.sessionSelfGrade(true) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (state.verdict == null && question.kind != QuestionKind.SELF) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VbTextButton(text = "Bilmiyorum", onClick = { host.sessionDontKnow() })
                if (state.isNew) {
                    VbTextButton(text = "Zaten biliyorum", onClick = { host.sessionAlreadyKnowIt() }, accent = true)
                }
            }
        }

        val verdict = state.verdict
        if (verdict != null && question.kind != QuestionKind.SELF) {
            HorizontalDivider(color = c.line)
            val verdictColor = when (verdict) {
                Verdict.CORRECT -> c.ok
                Verdict.TYPO -> c.accentText
                Verdict.WRONG -> c.bad
            }
            val verdictLabel = when (verdict) {
                Verdict.CORRECT -> "Doğru"
                Verdict.TYPO -> "Küçük yazım hatası — Doğru sayıldı"
                Verdict.WRONG -> "Yanlış"
            }
            Text(text = verdictLabel, style = MaterialTheme.typography.titleMedium, color = verdictColor)
            Text(
                text = "${entry.word} — ${entry.turkish}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = c.text
            )
            if (entry.exampleEn.isNotBlank()) {
                Text(text = entry.exampleEn, style = MaterialTheme.typography.bodySmall, color = c.dim)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (verdict == Verdict.WRONG && question.kind.isTyped && state.answer.isNotBlank()) {
                    VbSecondaryButton(text = "Doğru say", onClick = { host.sessionAcceptAnyway() })
                }
                Spacer(Modifier.weight(1f))
                VbPrimaryButton(text = "Devam", onClick = { host.sessionNext() })
            }
        }
    }
}
