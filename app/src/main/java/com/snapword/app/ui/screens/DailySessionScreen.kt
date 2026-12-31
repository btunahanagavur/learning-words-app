package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun DailySessionScreen(
    viewModel: DailySessionViewModel,
    remainingQueued: Int = 0,
    autoSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val question = state.question
    val haptic = LocalHapticFeedback.current

    // Kelime cevabın kendisiyse sonuç görünene kadar seslendirilmez.
    val mayHearWord = question?.kind == QuestionKind.MEANING_CHOICE || state.verdict != null
    LaunchedEffect(state.questionSeq, mayHearWord) {
        if (autoSpeak && question != null && mayHearWord) onSpeak(question.entry.word)
    }
    LaunchedEffect(state.questionSeq, state.verdict) {
        if (state.verdict == Verdict.WRONG) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun leave() {
        viewModel.next() // Sonuç ekranındaysa cevabı kaydeder, değilse etkisizdir
        onBack()
    }
    BackHandler { leave() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { leave() }) {
                Icon(VbIcons.Close, contentDescription = "Oturumu kapat")
            }
            val progress = if (state.planned == 0) 0f else state.completed.toFloat() / state.planned
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.weight(1f).height(4.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelMedium)
        }

        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.finished -> SessionSummary(state, remainingQueued = remainingQueued, onAgain = viewModel::start, onBack = onBack)
            question != null -> QuestionBody(state, question, viewModel, onSpeak)
            else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                TactileButton(onClick = viewModel::start) { Text("Tekrar Dene") }
            }
        }
        state.error?.let {
            Text(it, color = SnapTheme.colors.dangerRed, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ColumnScope.QuestionBody(
    state: DailySessionUiState,
    question: Question,
    viewModel: DailySessionViewModel,
    onSpeak: (String) -> Unit
) {
    val entry = question.entry
    val answered = state.verdict != null
    var typed by rememberSaveable(state.questionSeq) { mutableStateOf("") }

    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = when (question.kind) {
                QuestionKind.MEANING_CHOICE -> if (state.isNew) SnapTheme.strings.sessionQNewMeaning else SnapTheme.strings.sessionQMeaning
                QuestionKind.WORD_CHOICE -> SnapTheme.strings.sessionQWord
                QuestionKind.CLOZE_CHOICE -> SnapTheme.strings.sessionQClozeChoice
                QuestionKind.TYPE_CLOZE -> SnapTheme.strings.sessionQTypeCloze
                QuestionKind.TYPE_WORD -> SnapTheme.strings.sessionQTypeWord
                QuestionKind.SELF -> SnapTheme.strings.sessionQSelf
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val cloze = question.cloze.takeIf {
            question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE
        }
        val meaning = QuestionFactory.shortMeaning(entry.turkish)
        val showsWord = question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF
        if (cloze != null) {
            if (cloze.fromUser) {
                Text(
                    text = SnapTheme.strings.sessionContextSentence,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(cloze.masked, style = MaterialTheme.typography.headlineSmall)
            Text(meaning, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (showsWord) entry.word else meaning,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                if (showsWord) {
                    IconButton(onClick = { onSpeak(entry.word) }) {
                        Icon(VbIcons.VolumeUp, contentDescription = "Seslendir")
                    }
                }
            }
        }
        if (state.hintShown && !answered) {
            Text(SnapTheme.strings.sessionLetterHint.replace("{prefix}", entry.word.take(1)).replace("{len}", entry.word.length.toString()), style = MaterialTheme.typography.bodyMedium)
        }

        when {
            question.kind.isChoice -> question.options.forEachIndexed { idx, option ->
                ChoiceRow(
                    letter = listOf("A", "B", "C", "D").getOrElse(idx) { "" },
                    text = option,
                    answered = answered,
                    isCorrect = option == question.correctOption,
                    isPicked = option == state.answer,
                    onClick = { viewModel.choose(option) }
                )
            }
            question.kind.isTyped && !answered -> {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = { Text(SnapTheme.strings.sessionYourAnswer) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { viewModel.submitTyped(typed) }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            question.kind == QuestionKind.SELF && state.revealed -> {
                Text(
                    entry.turkish,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (answered) Feedback(state, question, onSpeak)
    }

    QuestionActions(state, question, typed, viewModel)
}

@Composable
private fun ChoiceRow(
    letter: String,
    text: String,
    answered: Boolean,
    isCorrect: Boolean,
    isPicked: Boolean,
    onClick: () -> Unit
) {
    val colors = SnapTheme.colors
    val (bg, mark) = when {
        answered && isCorrect -> colors.successSoftBg to " ✓"
        answered && isPicked -> colors.dangerSoftBg to " ✗"
        else -> MaterialTheme.colorScheme.surfaceVariant to ""
    }
    val letterColor = when {
        answered && isCorrect -> colors.successGreen
        answered && isPicked -> colors.dangerRed
        else -> colors.accentText
    }
    Surface(
        onClick = onClick,
        enabled = !answered,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (letter.isNotEmpty()) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = letterColor,
                    modifier = Modifier.width(20.dp),
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = text + mark,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Feedback(state: DailySessionUiState, question: Question, onSpeak: (String) -> Unit) {
    val colors = SnapTheme.colors
    val entry = question.entry
    val (title, tint) = when (state.verdict) {
        Verdict.CORRECT -> SnapTheme.strings.sessionVerdictCorrect to colors.successGreen
        Verdict.TYPO -> SnapTheme.strings.sessionVerdictTypo to colors.streakOrange
        else -> SnapTheme.strings.sessionVerdictWrong to colors.dangerRed
    }
    Column(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = tint, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        if (question.kind.isTyped && state.verdict != Verdict.CORRECT && state.answer.isNotBlank()) {
            Text(SnapTheme.strings.sessionYouWrote.replace("{answer}", state.answer), style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${entry.word}: ${entry.turkish}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onSpeak(entry.word) }) {
                Icon(VbIcons.VolumeUp, contentDescription = "Seslendir")
            }
        }
        val cloze = question.cloze
        if (cloze != null && cloze.surface.lowercase() != entry.word.lowercase()) {
            Text(SnapTheme.strings.sessionSurfaceForm.replace("{surface}", cloze.surface), style = MaterialTheme.typography.bodyMedium)
        }
        if (cloze != null && cloze.translation.isNotBlank()) {
            Text(cloze.translation, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuestionActions(
    state: DailySessionUiState,
    question: Question,
    typed: String,
    viewModel: DailySessionViewModel
) {
    val wide = Modifier.fillMaxWidth()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            state.verdict != null -> {
                if (state.verdict == Verdict.WRONG && question.kind.isTyped && state.answer.isNotBlank()) {
                    TextButton(onClick = viewModel::acceptAnyway, modifier = wide) {
                        Text(SnapTheme.strings.sessionMyAnswerCorrect)
                    }
                }
                TactileButton(onClick = viewModel::next, modifier = wide) { Text(SnapTheme.strings.sessionContinue) }
            }
            question.kind == QuestionKind.SELF && !state.revealed ->
                TactileButton(onClick = viewModel::reveal, modifier = wide) { Text(SnapTheme.strings.sessionShowAnswer) }
            question.kind == QuestionKind.SELF -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(onClick = { viewModel.selfGrade(false) }, modifier = Modifier.weight(1f)) {
                    Text("Bilemedim")
                }
                TactileButton(onClick = { viewModel.selfGrade(true) }, modifier = Modifier.weight(1f)) {
                    Text("Bildim")
                }
            }
            else -> {
                if (question.kind.isTyped) {
                    TactileButton(
                        onClick = { viewModel.submitTyped(typed) },
                        enabled = typed.isNotBlank(),
                        modifier = wide
                    ) { Text("Kontrol Et") }
                }
                Row(modifier = wide, horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = viewModel::dontKnow) { Text(SnapTheme.strings.sessionDontKnow) }
                    if (question.kind.isTyped && !state.hintShown) {
                        TextButton(onClick = viewModel::showHint) { Text(SnapTheme.strings.sessionHint) }
                    }
                    if (state.isNew) {
                        TextButton(onClick = viewModel::alreadyKnowIt) { Text("Zaten biliyorum") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SessionSummary(
    state: DailySessionUiState,
    remainingQueued: Int,
    onAgain: () -> Unit,
    onBack: () -> Unit
) {
    val empty = state.completed == 0
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = if (empty) SnapTheme.strings.sessionEmptyTitle else SnapTheme.strings.sessionDoneTitle,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        if (empty) {
            Text(
                SnapTheme.strings.sessionEmptyHint,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = SnapTheme.strings.sessionDoneDetail.replace("{done}", state.completed.toString()).replace("{correct}", state.firstTryCorrect.toString()) +
                    if (state.newWords > 0) SnapTheme.strings.sessionDoneNew.replace("{newCount}", state.newWords.toString()) else "",
                textAlign = TextAlign.Center
            )
            if (state.newlyEarnedBadges.isNotEmpty()) {
                val colors = SnapTheme.colors
                val s = SnapTheme.strings
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.softAccentBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = s.badgesEarnedSession,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentText
                        )
                        state.newlyEarnedBadges.forEach { badge ->
                            Text(
                                text = "${badge.title} · Seviye ${badge.level}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text
                            )
                        }
                    }
                }
            }
            if (state.struggled.isNotEmpty()) {
                Text("Zorlayanlar", style = MaterialTheme.typography.titleMedium)
                state.struggled.forEach {
                    Text("${it.word}: ${QuestionFactory.shortMeaning(it.turkish)}", textAlign = TextAlign.Center)
                }
            }
        }
    }
    if (remainingQueued > 0) {
        TactileButton(onClick = onAgain, modifier = Modifier.fillMaxWidth()) {
            Text("Devam et ($remainingQueued kelime)")
        }
        TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(SnapTheme.strings.actionReturnToday) }
    } else {
        TactileButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(SnapTheme.strings.actionReturnToday) }
    }
}
