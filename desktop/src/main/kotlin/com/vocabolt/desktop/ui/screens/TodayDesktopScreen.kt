package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.screens.DailySessionUiState
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme

@Composable
fun TodayDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val countsFlow = remember(settings.sessionSize, settings.newPerDay) {
        appState.repository.observeSessionCounts(settings.sessionSize, settings.newPerDay)
    }
    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val counts by countsFlow.collectAsState(initial = SessionCounts(0, 0))

    if (appState.sessionActive) {
        DesktopSessionPane(appState, autoSpeak = settings.autoSpeak)
    } else {
        DesktopHomePane(
            stats = stats,
            counts = counts,
            hotkey = settings.hotkeySpec,
            popupVisible = appState.popupVisible,
            onStartSession = { appState.startDailySession() },
            onQuickLookup = { appState.openQuickLookupManual() }
        )
    }
}

@Composable
private fun DesktopHomePane(
    stats: DashboardStats,
    counts: SessionCounts,
    hotkey: String,
    popupVisible: Boolean,
    onStartSession: () -> Unit,
    onQuickLookup: () -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(popupVisible) {
        if (!popupVisible) runCatching { focus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter) && counts.total > 0) {
                    onStartSession()
                    true
                } else false
            }
            .focusable()
            .padding(32.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bugün", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.weight(1f))
                Surface(color = VocaTheme.colors.streakSoftBg, shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = VocaTheme.colors.streakOrange, modifier = Modifier.size(18.dp))
                        Text("${stats.streak} gün seri", style = MaterialTheme.typography.labelLarge, color = VocaTheme.colors.streakOrange)
                    }
                }
            }

            // Ana kahraman kartı
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Bugünkü 5 dakikan", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            when {
                                counts.total == 0 -> "Bugünlük tamam. Edge veya PDF okurken yeni kelimeler ekledikçe burada birikir."
                                counts.fresh == 0 -> "${counts.reviews} tekrar hazır. Yalnızca klavyeyle tamamlayabilirsin."
                                counts.reviews == 0 -> "${counts.fresh} yeni kelime hazır. Hemen başla!"
                                else -> "${counts.reviews} tekrar ve ${counts.fresh} yeni kelime hazır."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = VocaTheme.colors.subtleText
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (counts.total > 0) {
                                Button(onClick = onStartSession, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Başla (Enter)")
                                }
                            }
                            OutlinedButton(onClick = onQuickLookup, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hızlı Çeviri")
                            }
                        }
                    }

                    // Mini hedef halkası yerine net sayı kartı
                    Surface(
                        color = VocaTheme.colors.softAccentBg,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("${stats.todayCount}/${stats.dailyGoal}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Bugünkü tekrar", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                        }
                    }
                }
            }

            // Özet metrik şeridi
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QuickStatTile("Toplam Kelime", "${stats.total}", Modifier.weight(1f))
                QuickStatTile("Öğrenilen", "${stats.learned}", Modifier.weight(1f))
                QuickStatTile("Bekleyen Tekrar", "${stats.due}", Modifier.weight(1f))
                QuickStatTile("Doğruluk", "%${stats.accuracyPct}", Modifier.weight(1f))
            }

            // Kısayol ipucu kartı
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Masaüstü Kısayolları", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "• Herhangi bir uygulamada metin seç → $hotkey ile anında çevir\n" +
                            "• Oturum sırasında: 1–4 şık seç, Enter onayla/ilerle, F1 ipucu, Esc çık\n" +
                            "• Defterde: Ctrl+F ile anında ara",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VocaTheme.colors.subtleText
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
        }
    }
}

@Composable
private fun DesktopSessionPane(appState: DesktopAppState, autoSpeak: Boolean) {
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
                                appState.exitDailySession()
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
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { appState.exitDailySession() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Çık")
                }
                val progress = if (state.planned == 0) 0f else state.completed.toFloat() / state.planned
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f).height(10.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelLarge)
            }

            when {
                state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.finished -> DesktopSessionSummary(
                    state = state,
                    onRestart = { controller.start() },
                    onDone = { appState.exitDailySession() }
                )
                question != null -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DesktopQuestionCard(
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
                    Button(onClick = { controller.start() }) { Text("Tekrar Dene") }
                }
            }
            state.error?.let {
                Text(it, color = VocaTheme.colors.dangerRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DesktopQuestionCard(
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
    val entry = question.entry
    val answered = state.verdict != null
    val cloze = question.cloze.takeIf { question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE }
    val meaning = QuestionFactory.shortMeaning(entry.turkish)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = when (question.kind) {
                    QuestionKind.MEANING_CHOICE -> if (state.isNew) "Yeni kelime: anlamı hangisi?" else "Anlamı hangisi?"
                    QuestionKind.WORD_CHOICE -> "Hangi kelime?"
                    QuestionKind.CLOZE_CHOICE -> "Boşluğa hangisi gelir?"
                    QuestionKind.TYPE_CLOZE -> "Boşluğu doldur"
                    QuestionKind.TYPE_WORD -> "İngilizcesini yaz"
                    QuestionKind.SELF -> "Hatırlıyor musun?"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        cloze != null -> cloze.masked
                        question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF -> entry.word
                        else -> meaning
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                if (question.kind == QuestionKind.MEANING_CHOICE || answered) {
                    IconButton(onClick = { onSpeak(entry.word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir")
                    }
                }
            }

            if (cloze != null && meaning.isNotBlank()) {
                Text("İpucu anlam: $meaning", style = MaterialTheme.typography.bodyMedium, color = VocaTheme.colors.subtleText)
            }
            if (state.hintShown && question.kind.isTyped) {
                val hint = entry.word.take(2) + "…" + " (${entry.word.length} harf)"
                Text("İpucu: $hint", style = MaterialTheme.typography.bodyMedium, color = VocaTheme.colors.streakOrange)
            }
        }
    }

    // Şıklar / yazma / kendini değerlendirme
    when {
        question.kind.isChoice -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { idx, opt ->
                    val isCorrect = opt == question.correctOption
                    val isPicked = opt == state.answer
                    val bg = when {
                        answered && isCorrect -> VocaTheme.colors.successSoftBg
                        answered && isPicked && !isCorrect -> VocaTheme.colors.dangerSoftBg
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val border = when {
                        answered && isCorrect -> VocaTheme.colors.successGreen
                        answered && isPicked && !isCorrect -> VocaTheme.colors.dangerRed
                        else -> VocaTheme.colors.cardBorder
                    }
                    Surface(
                        onClick = { if (!answered) onChoose(opt) },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(opt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
        question.kind.isTyped -> {
            OutlinedTextField(
                value = typed,
                onValueChange = onTypedChange,
                enabled = !answered,
                singleLine = true,
                placeholder = { Text("İngilizce karşılığını yaz ve Enter'a bas...") },
                shape = RoundedCornerShape(14.dp),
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
            if (!answered) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onSubmitTyped, enabled = typed.isNotBlank()) { Text("Kontrol Et (Enter)") }
                    if (!state.hintShown) {
                        OutlinedButton(onClick = onShowHint) { Text("İpucu (F1)") }
                    }
                }
            }
        }
        question.kind == QuestionKind.SELF -> {
            if (!state.revealed) {
                Button(onClick = onReveal, modifier = Modifier.fillMaxWidth()) { Text("Anlamı Göster (Space)") }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(entry.turkish, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onSelfGrade(false) }, modifier = Modifier.weight(1f)) { Text("1 · Hatırlamadım") }
                    Button(onClick = { onSelfGrade(true) }, modifier = Modifier.weight(1f)) { Text("2 · Hatırladım") }
                }
            }
        }
    }

    if (!answered && question.kind != QuestionKind.SELF) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onDontKnow) { Text("Bilmiyorum") }
            if (state.isNew) {
                TextButton(onClick = onAlreadyKnow) { Text("Zaten biliyorum (+4 gün)") }
            }
        }
    }

    // Sonuç bandı
    if (answered) {
        val ok = state.verdict == Verdict.CORRECT
        val almost = state.verdict == Verdict.TYPO
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (ok || almost) VocaTheme.colors.successSoftBg else VocaTheme.colors.dangerSoftBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when {
                        ok -> "Doğru!"
                        almost -> "Neredeyse doğru — yazım: ${entry.word}"
                        else -> "Doğrusu: ${entry.word} — ${entry.turkish}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (ok || almost) VocaTheme.colors.successGreen else VocaTheme.colors.dangerRed
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onNext) { Text("Devam (Enter)") }
                    if (!ok && !almost && question.kind.isTyped && state.answer.isNotBlank()) {
                        OutlinedButton(onClick = onAcceptAnyway) { Text("Doğru saymalıydı") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopSessionSummary(
    state: DailySessionUiState,
    onRestart: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VocaTheme.colors.successGreen, modifier = Modifier.size(32.dp))
                Text(
                    if (state.planned == 0) "Bugünlük çalışılacak kelime yok" else "Oturum tamamlandı!",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            if (state.planned > 0) {
                Text(
                    "Tamamlanan: ${state.completed} · İlk seferde doğru: ${state.firstTryCorrect} · Yeni kelime: ${state.newWords}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = VocaTheme.colors.subtleText
                )
                if (state.struggled.isNotEmpty()) {
                    Text(
                        "Tekrar gerekenler: " + state.struggled.joinToString(", ") { it.word },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    "Okurken karşılaştığın kelimeleri VocaBolt ile çevir, bir sonraki oturumunda karşına çıksınlar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VocaTheme.colors.subtleText
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onDone) { Text("Bugün'e Dön (Enter)") }
                OutlinedButton(onClick = onRestart) { Text("Yeni Oturum") }
            }
        }
    }
}
