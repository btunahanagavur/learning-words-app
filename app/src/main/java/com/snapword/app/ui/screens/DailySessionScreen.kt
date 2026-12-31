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
                QuestionKind.MEANING_CHOICE -> if (state.isNew) "Yeni kelime: anlamı hangisi?" else "Anlamı hangisi?"
                QuestionKind.WORD_CHOICE -> "Hangi kelime?"
                QuestionKind.CLOZE_CHOICE -> "Boşluğa hangisi gelir?"
                QuestionKind.TYPE_CLOZE -> "Boşluğu doldur"
                QuestionKind.TYPE_WORD -> "İngilizcesini yaz"
                QuestionKind.SELF -> "Hatırlıyor musun?"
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
                    text = "Senin karşılaştığın cümle",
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
            Text("İpucu: ${entry.word.take(1)}… (${entry.word.length} harf)", style = MaterialTheme.typography.bodyMedium)
        }

        when {
            question.kind.isChoice -> question.options.forEach { option ->
                ChoiceRow(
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
                    label = { Text("Cevabın") },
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
    Surface(
        onClick = onClick,
        enabled = !answered,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text + mark,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun Feedback(state: DailySessionUiState, question: Question, onSpeak: (String) -> Unit) {
    val colors = SnapTheme.colors
    val entry = question.entry
    val (title, tint) = when (state.verdict) {
        Verdict.CORRECT -> "Doğru" to colors.successGreen
        Verdict.TYPO -> "Çok yakın, yazımına dikkat et" to colors.streakOrange
        else -> "Doğrusu bu" to colors.dangerRed
    }
    Column(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = tint, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        if (question.kind.isTyped && state.verdict != Verdict.CORRECT && state.answer.isNotBlank()) {
            Text("Yazdığın: ${state.answer}", style = MaterialTheme.typography.bodyMedium)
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
            Text("Cümledeki biçimi: ${cloze.surface}", style = MaterialTheme.typography.bodyMedium)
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
                        Text("Cevabım da doğruydu")
                    }
                }
                TactileButton(onClick = viewModel::next, modifier = wide) { Text("Devam") }
            }
            question.kind == QuestionKind.SELF && !state.revealed ->
                TactileButton(onClick = viewModel::reveal, modifier = wide) { Text("Cevabı Göster") }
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
                    TextButton(onClick = viewModel::dontKnow) { Text("Bilmiyorum") }
                    if (question.kind.isTyped && !state.hintShown) {
                        TextButton(onClick = viewModel::showHint) { Text("İpucu") }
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
            text = if (empty) "Sırada çalışılacak kelime yok" else "Tur tamamlandı",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        if (empty) {
            Text(
                "Okurken karşılaştığın kelimeleri Boltfolio ile çevir, bir sonraki oturumunda karşına çıksınlar.",
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "${state.completed} kelime çalıştın, ${state.firstTryCorrect} tanesini ilk seferde bildin." +
                    if (state.newWords > 0) " ${state.newWords} yeni kelimeye başladın." else "",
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
        TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Bugün'e dön") }
    } else {
        TactileButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Bugün'e dön") }
    }
}
