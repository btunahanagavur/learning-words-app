package com.vocabolt.desktop.ui.popup

import com.vocabolt.desktop.ui.components.VbIcons
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.data.local.TrLink
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.popup.LookupUiState
import com.vocabolt.desktop.platform.WindowsFrameStyler
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbSearchField
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.components.boltReveal
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener

@Composable
fun LookupPopupWindow(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    val uiState by appState.lookupController.state.collectAsState()
    var searchFocused by remember { mutableStateOf(false) }
    var searchHasDraftEdit by remember(uiState.requestSeq) { mutableStateOf(false) }
    val windowState = rememberWindowState(
        size = appState.popupSize,
        position = WindowPosition(appState.popupOrigin.first.dp, appState.popupOrigin.second.dp)
    )

    LaunchedEffect(appState.popupOrigin, appState.popupVisible) {
        if (appState.popupVisible) {
            windowState.position = WindowPosition(appState.popupOrigin.first.dp, appState.popupOrigin.second.dp)
        }
    }

    var spokenKey by remember { mutableStateOf("") }
    LaunchedEffect(uiState.event, settings.autoSpeak, uiState.requestSeq) {
        val ready = uiState.event as? LookupEvent.Ready ?: return@LaunchedEffect
        val key = "${uiState.requestSeq}:${ready.entry.word}"
        if (settings.autoSpeak && spokenKey != key) {
            spokenKey = key
            appState.speaker.speak(ready.entry.word)
        }
    }

    Window(
        onCloseRequest = { appState.dismissPopup() },
        visible = appState.popupVisible,
        state = windowState,
        title = "Boltfolio Hızlı Çeviri",
        undecorated = true,
        transparent = false,
        alwaysOnTop = true,
        resizable = false,
        focusable = true,
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown) {
                when (ev.key) {
                    Key.Escape -> {
                        appState.dismissPopup()
                        true
                    }
                    Key.Spacebar -> {
                        val ready = uiState.event as? LookupEvent.Ready
                        if (ready?.recallGate == true && !uiState.recallRevealed && (!searchFocused || !searchHasDraftEdit)) {
                            appState.lookupController.revealRecall()
                            true
                        } else false
                    }
                    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six,
                    Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4, Key.NumPad5, Key.NumPad6 -> {
                        val choices = uiState.event as? LookupEvent.Choices
                        if (choices != null) {
                            val idx = when (ev.key) {
                                Key.One, Key.NumPad1 -> 0
                                Key.Two, Key.NumPad2 -> 1
                                Key.Three, Key.NumPad3 -> 2
                                Key.Four, Key.NumPad4 -> 3
                                Key.Five, Key.NumPad5 -> 4
                                else -> 5
                            }
                            choices.candidates.getOrNull(idx)?.let {
                                appState.lookupController.selectCandidate(it.word)
                                true
                            } ?: false
                        } else false
                    }
                    else -> false
                }
            } else false
        }
    ) {
        LaunchedEffect(window, c.isDark, c.panelArgb, c.lineArgb, appState.popupVisible) {
            WindowsFrameStyler.stylePopupWindow(window, c.isDark, c.panelArgb, c.lineArgb)
        }

        LaunchedEffect(appState.popupVisible, appState.popupOpenedAtMs) {
            if (appState.popupVisible) {
                window.toFront()
                window.requestFocus()
                kotlinx.coroutines.delay(300L)
                if (appState.popupVisible && !window.isFocused) {
                    window.toFront()
                    window.requestFocus()
                }
            }
        }

        LaunchedEffect(appState.popupToast) {
            if (appState.popupToast != null) {
                kotlinx.coroutines.delay(5_000L)
                appState.popupToast = null
            }
        }

        DisposableEffect(window) {
            val listener = object : WindowFocusListener {
                override fun windowGainedFocus(e: WindowEvent?) = Unit
                override fun windowLostFocus(e: WindowEvent?) {
                    val elapsed = System.currentTimeMillis() - appState.popupOpenedAtMs
                    if (appState.popupVisible && elapsed > 180L) {
                        appState.dismissPopup()
                    }
                }
            }
            window.addWindowFocusListener(listener)
            onDispose { window.removeWindowFocusListener(listener) }
        }

        PopupContent(
            uiState = uiState,
            autoSave = settings.autoSave,
            hasApiKey = settings.hasApiKey,
            onlineEnrichmentEnabled = settings.effectiveOnlineEnrichment,
            recallGateIntroSeen = settings.recallGateIntroSeen,
            popupToast = appState.popupToast,
            onSearchFocusChanged = { searchFocused = it },
            onDraftEditChanged = { searchHasDraftEdit = it },
            onEnableOnlineAndRetry = {
                appState.prefs.setOnlineEnrichment(true)
                appState.lookupController.retryCurrent()
            },
            onSubmit = { appState.submitPopupManualQuery(it) },
            onSelectWord = { appState.lookupController.selectWordFromMessage(it) },
            onSelectCandidate = { appState.lookupController.selectCandidate(it) },
            onTranslateSentence = { appState.lookupController.translateWholeMessage() },
            onSpeak = { appState.speaker.speak(it) },
            onRefresh = { appState.lookupController.refreshCurrent() },
            onRetry = { appState.lookupController.retryCurrent() },
            onSaveManual = { appState.lookupController.saveManual() },
            onUndo = { appState.lookupController.undo() },
            onRevealRecall = { appState.lookupController.revealRecall() },
            onAnswerRecall = { remembered ->
                appState.prefs.setRecallGateIntroSeen(true)
                appState.lookupController.answerRecall(remembered)
            },
            onDisableRecallGate = {
                appState.prefs.setRecallGateEnabled(false)
                appState.prefs.setRecallGateIntroSeen(true)
                appState.lookupController.disableRecallGateAndReveal()
            },
            onSaveCustomMeaning = { word, meaning ->
                appState.lookupController.saveCustomMeaning(word, meaning)
            },
            onOpenInMain = { wordId -> appState.openWordInLibrary(wordId) },
            onOpenSettings = {
                appState.dismissPopup()
                appState.showMainWindow(com.vocabolt.desktop.ui.DesktopTab.SETTINGS)
            },
            onConfirmSensitive = { appState.lookupController.confirmSensitiveLookup() },
            onDeclineSensitive = { appState.lookupController.declineSensitiveLookup() },
            onDismiss = { appState.dismissPopup() },
            openedAt = appState.popupOpenedAtMs
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupContent(
    uiState: LookupUiState,
    autoSave: Boolean,
    hasApiKey: Boolean,
    onlineEnrichmentEnabled: Boolean,
    recallGateIntroSeen: Boolean,
    popupToast: String?,
    onSearchFocusChanged: (Boolean) -> Unit,
    onDraftEditChanged: (Boolean) -> Unit,
    onEnableOnlineAndRetry: () -> Unit,
    onSubmit: (String) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCandidate: (String) -> Unit,
    onTranslateSentence: () -> Unit,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onRevealRecall: () -> Unit,
    onAnswerRecall: (Boolean) -> Unit,
    onDisableRecallGate: () -> Unit,
    onSaveCustomMeaning: (String, String) -> Unit,
    onOpenInMain: (Long?) -> Unit,
    onOpenSettings: () -> Unit,
    onConfirmSensitive: () -> Unit,
    onDeclineSensitive: () -> Unit,
    onDismiss: () -> Unit,
    openedAt: Long = 0L
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var queryText by remember(uiState.requestSeq) { mutableStateOf(uiState.activeQuery) }
    var writingCustomMeaning by remember(uiState.requestSeq, uiState.event) { mutableStateOf(false) }
    var customMeaningInput by remember(uiState.requestSeq, uiState.event) { mutableStateOf("") }
    var wordsExpanded by remember(uiState.requestSeq) { mutableStateOf(true) }
    val contentScrollState = rememberScrollState()
    val chipRowState = rememberLazyListState()
    val searchFocus = remember { FocusRequester() }
    val popupRootFocus = remember { FocusRequester() }

    LaunchedEffect(uiState.requestSeq, uiState.activeQuery, uiState.sentenceMode) {
        if (uiState.activeQuery.isNotBlank() || uiState.sentenceMode) {
            wordsExpanded = false
            contentScrollState.scrollTo(0)
            val idx = uiState.pickableWords.indexOfFirst { it.equals(uiState.activeQuery, ignoreCase = true) }
            if (idx >= 0) {
                runCatching { chipRowState.animateScrollToItem(idx) }
            }
        }
    }

    LaunchedEffect(uiState.requestSeq, uiState.event == null && uiState.pickableWords.isEmpty()) {
        if (uiState.event == null && uiState.pickableWords.isEmpty() && !uiState.sentenceMode) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    LaunchedEffect(uiState.requestSeq, uiState.event is LookupEvent.Ready) {
        if (uiState.event is LookupEvent.Ready) {
            runCatching { popupRootFocus.requestFocus() }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(c.panel)
            .focusRequester(popupRootFocus)
            .focusable()
            .boltReveal(openedAt),
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Üst arama satırı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VbSearchField(
                    value = queryText,
                    onValueChange = {
                        queryText = it
                        onDraftEditChanged(it != uiState.activeQuery)
                    },
                    placeholder = s.popupSearchHint,
                    focusRequester = searchFocus,
                    backgroundColor = c.bg,
                    onSubmit = { onSubmit(queryText) },
                    modifier = Modifier.weight(1f).onFocusChanged { onSearchFocusChanged(it.hasFocus) }
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }

            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)

            // İçerik
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(contentScrollState)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                popupToast?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                uiState.clipboardNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }

                if (uiState.pickableWords.isNotEmpty()) {
                    val hasResultView = uiState.event != null || uiState.sentenceMode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (hasResultView) {
                            VbTextButton(
                                text = if (wordsExpanded) "Kelimeleri gizle (${uiState.pickableWords.size}) ▴" else "Kelimeler (${uiState.pickableWords.size}) ▾",
                                onClick = { wordsExpanded = !wordsExpanded }
                            )
                        } else {
                            Text("Bir kelime seç", style = MaterialTheme.typography.labelMedium, color = c.dim)
                        }
                        VbTextButton(
                            "Tümünü çevir",
                            onClick = {
                                wordsExpanded = false
                                onTranslateSentence()
                            },
                            accent = true
                        )
                    }
                    if (wordsExpanded) {
                        val gridModifier = if (hasResultView) {
                            Modifier.fillMaxWidth().heightIn(max = 168.dp).verticalScroll(rememberScrollState())
                        } else {
                            Modifier.fillMaxWidth()
                        }
                        FlowRow(
                            modifier = gridModifier,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.pickableWords.forEach { token ->
                                VbChoicePill(
                                    text = token,
                                    selected = uiState.activeQuery.equals(token, ignoreCase = true),
                                    onClick = {
                                        queryText = token
                                        wordsExpanded = false
                                        onSelectWord(token)
                                    }
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            state = chipRowState,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(uiState.pickableWords) { token ->
                                VbChoicePill(
                                    text = token,
                                    selected = !uiState.sentenceMode && uiState.activeQuery.equals(token, ignoreCase = true),
                                    onClick = {
                                        queryText = token
                                        wordsExpanded = false
                                        onSelectWord(token)
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                }

                if (uiState.sentenceMode) {
                    when (val sev = uiState.sentenceEvent) {
                        is SentenceLookupEvent.Loading, null -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                                Text("Cümle çevriliyor…", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is SentenceLookupEvent.Ready -> {
                            Text(VocaTheme.strings.badge(sev.source), style = MaterialTheme.typography.labelMedium, color = c.dim)
                            Text(sev.result.translation, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.text)
                            if (sev.result.keyWords.isNotEmpty()) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                                sev.result.keyWords.forEach { kw ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                queryText = kw.word
                                                onSelectWord(kw.word)
                                            }
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(kw.word, fontWeight = FontWeight.SemiBold, color = c.text)
                                        Text(kw.turkish, color = c.dim)
                                    }
                                }
                            }
                        }
                        is SentenceLookupEvent.Glossary -> {
                            Text(
                                VocaTheme.strings.popupGlossaryTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.text
                            )
                            sev.reason?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = c.dim)
                            }
                            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                            sev.words.forEach { hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            queryText = hit.word
                                            onSelectWord(hit.word)
                                        }
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(hit.word, fontWeight = FontWeight.SemiBold, color = c.text)
                                    Text(hit.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, modifier = Modifier.weight(1f))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!hasApiKey) {
                                    VbButton("Gemini anahtarı ekle", primary = true, onClick = onOpenSettings)
                                }
                                VbButton("Tekrar dene", primary = false, onClick = onRetry)
                            }
                        }
                        is SentenceLookupEvent.NeedsConsent -> {
                            val s = VocaTheme.strings
                            val kindLabel = when (sev.kind) {
                                com.snapword.app.domain.SensitiveText.Kind.CARD -> s.sensitiveKindCard
                                com.snapword.app.domain.SensitiveText.Kind.IBAN -> s.sensitiveKindIban
                                com.snapword.app.domain.SensitiveText.Kind.NATIONAL_ID -> s.sensitiveKindNationalId
                                com.snapword.app.domain.SensitiveText.Kind.EMAIL -> s.sensitiveKindEmail
                                com.snapword.app.domain.SensitiveText.Kind.SECRET -> s.sensitiveKindSecret
                                com.snapword.app.domain.SensitiveText.Kind.PHONE -> s.sensitiveKindPhone
                            }
                            Text(s.sensitiveWarningTitle, style = MaterialTheme.typography.titleSmall, color = c.accentText)
                            Text(s.sensitiveWarningBody.replace("{kind}", kindLabel), style = MaterialTheme.typography.bodySmall, color = c.dim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.sensitiveSendAnyway, primary = false, onClick = onConfirmSensitive)
                                VbTextButton(s.actionCancel, onClick = onDeclineSensitive)
                            }
                        }
                        is SentenceLookupEvent.Error -> {
                            Text(sev.message, color = c.bad, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!hasApiKey || sev.isConfigError) {
                                    VbButton(VocaTheme.strings.actionAddGeminiKey, primary = true, onClick = onOpenSettings)
                                }
                                VbButton(VocaTheme.strings.actionRetry, primary = false, onClick = onRetry)
                            }
                        }
                    }
                } else {
                    when (val ev = uiState.event) {
                        null -> {
                            if (uiState.pickableWords.isEmpty() && uiState.clipboardNote == null) {
                                Text(
                                    "İngilizce veya Türkçe bir kelime yazıp Enter'a bas.\nMetin seçip kısayola bastığında anında burada açılır.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.dim
                                )
                            }
                        }
                        is LookupEvent.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                                Text("\"${ev.query}\" aranıyor…", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is LookupEvent.Choices -> {
                            Text(VocaTheme.strings.popupChooseMeaning, style = MaterialTheme.typography.titleSmall, color = c.text)
                            ev.candidates.forEachIndexed { idx, hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp))
                                        .background(c.bg)
                                        .clickable { onSelectCandidate(hit.word) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = c.accentText, modifier = Modifier.width(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (hit.pos.isBlank()) hit.word else "${hit.word} (${hit.pos})",
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.text
                                        )
                                        Text(hit.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 2)
                                    }
                                }
                            }
                        }
                        is LookupEvent.NeedsConsent -> {
                            val s = VocaTheme.strings
                            val kindLabel = when (ev.kind) {
                                com.snapword.app.domain.SensitiveText.Kind.CARD -> s.sensitiveKindCard
                                com.snapword.app.domain.SensitiveText.Kind.IBAN -> s.sensitiveKindIban
                                com.snapword.app.domain.SensitiveText.Kind.NATIONAL_ID -> s.sensitiveKindNationalId
                                com.snapword.app.domain.SensitiveText.Kind.EMAIL -> s.sensitiveKindEmail
                                com.snapword.app.domain.SensitiveText.Kind.SECRET -> s.sensitiveKindSecret
                                com.snapword.app.domain.SensitiveText.Kind.PHONE -> s.sensitiveKindPhone
                            }
                            Text(s.sensitiveWarningTitle, style = MaterialTheme.typography.titleSmall, color = c.accentText)
                            Text(s.sensitiveWarningBody.replace("{kind}", kindLabel), style = MaterialTheme.typography.bodySmall, color = c.dim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.sensitiveSendAnyway, primary = false, onClick = onConfirmSensitive)
                                VbTextButton(s.actionCancel, onClick = onDeclineSensitive)
                            }
                        }
                        is LookupEvent.Error -> {
                            Text(ev.message, color = c.bad, style = MaterialTheme.typography.bodyMedium)
                            if (writingCustomMeaning) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customMeaningInput,
                                        onValueChange = { customMeaningInput = it },
                                        label = { Text(s.popupWriteMeaning) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = c.accent,
                                            unfocusedBorderColor = c.line,
                                            focusedTextColor = c.text,
                                            unfocusedTextColor = c.text,
                                            cursorColor = c.accent
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VbButton(
                                            text = s.actionSave,
                                            primary = true,
                                            enabled = customMeaningInput.isNotBlank(),
                                            onClick = {
                                                val targetWord = uiState.activeQuery.ifBlank { queryText }
                                                onSaveCustomMeaning(targetWord, customMeaningInput)
                                                writingCustomMeaning = false
                                                customMeaningInput = ""
                                            }
                                        )
                                        VbTextButton(s.actionCancel, onClick = { writingCustomMeaning = false })
                                    }
                                }
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!onlineEnrichmentEnabled && ev.isNotFound) {
                                        VbButton(
                                            text = s.popupEnableOnlineBtn,
                                            primary = true,
                                            onClick = onEnableOnlineAndRetry
                                        )
                                    }
                                    VbButton(
                                        text = s.popupWriteMeaning,
                                        primary = onlineEnrichmentEnabled || !ev.isNotFound,
                                        onClick = { writingCustomMeaning = true }
                                    )
                                    VbButton(s.actionRetry, primary = false, onClick = onRetry)
                                    if (!hasApiKey || ev.isConfigError) {
                                        VbTextButton(s.actionAddGeminiKey, accent = true, onClick = onOpenSettings)
                                    }
                                }
                            }
                        }
                        is LookupEvent.Ready -> {
                            val entry = ev.entry
                            val showMeaning = !ev.recallGate || uiState.recallRevealed
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        entry.word,
                                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                                        color = c.text
                                    )
                                    if (entry.phonetic.isNotBlank()) {
                                        Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 13.5.sp, color = c.dim)
                                    }
                                    val meta = listOfNotNull(
                                        entry.partOfSpeech.takeIf { it.isNotBlank() },
                                        entry.level.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                    }
                                }
                                IconButton(onClick = { onSpeak(entry.word) }, modifier = Modifier.size(32.dp)) {
                                    Icon(VbIcons.VolumeUp, contentDescription = "Seslendir", tint = c.dim, modifier = Modifier.size(18.dp))
                                }
                                if (showMeaning) {
                                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                                        Icon(VbIcons.Refresh, contentDescription = "Yenile", tint = c.dim, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = showMeaning,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(220)) + scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )) togetherWith fadeOut(animationSpec = tween(120))
                                },
                                label = "desktopRecallReveal"
                            ) { revealed ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!revealed) {
                                        val promptText = if (ev.recallDaysAgo > 0) {
                                            s.recallPromptDays.replace("{days}", ev.recallDaysAgo.toString())
                                        } else {
                                            s.recallPromptToday
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                                            color = c.accent.copy(alpha = 0.08f),
                                            border = BorderStroke(1.5.dp, c.accent.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                                                    Text(promptText, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    VbButton(s.recallRevealDesktop, primary = true, onClick = onRevealRecall)
                                                    if (!recallGateIntroSeen) {
                                                        VbTextButton(s.recallDisableLink, onClick = onDisableRecallGate)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            entry.turkish,
                                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                                            color = c.text
                                        )
                                        ev.trLink?.let { link ->
                                            if (link.isSame) {
                                                Text(
                                                    s.trLinkSame.replace("{word}", TrLink.capitalizeTr(link.lookalike)),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.dim
                                                )
                                            } else if (link.isTrap) {
                                                val prefix = s.trLinkTrapPrefix
                                                    .replace("{lookalike}", link.lookalike)
                                                    .replace("{meaning}", link.realMeaning)
                                                val suffix = if (link.useInstead.isNotBlank()) {
                                                    " " + s.trLinkTrapUse
                                                        .replace("{lookalike}", link.lookalike)
                                                        .replace("{instead}", link.useInstead)
                                                } else ""
                                                Text(prefix + suffix, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                                            }
                                        }

                                        if (ev.recallGate) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                VbButton(s.recallKnew, primary = true, onClick = { onAnswerRecall(true) })
                                                VbButton(s.recallForgot, primary = false, onClick = { onAnswerRecall(false) })
                                            }
                                        }

                                        if (ev.isEnriching) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp, color = c.accent)
                                                Text("Detaylar tamamlanıyor…", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                            }
                                        }
                                        ev.enrichmentNote?.let { note ->
                                            Text(note, style = MaterialTheme.typography.bodySmall, color = if (ev.isConfigWarning) c.bad else c.accentText)
                                        }

                                        val examples = WordFormat.examples(entry)
                                        if (examples.isNotEmpty()) {
                                            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
                                            examples.take(2).forEach { ex ->
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(ex.en, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                                    if (ex.tr.isNotBlank()) {
                                                        Text(ex.tr, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = c.dim)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sabit alt çubuk: ● Sıraya eklendi / Geri al / Kaydet / Defterde aç
            val ready = uiState.event as? LookupEvent.Ready
            if (ready != null && !ready.recallGate && !uiState.sentenceMode) {
                HorizontalDivider(color = c.line, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.bg.copy(alpha = 0.6f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val savedInSession = (autoSave && !ready.skippedAutoSave && uiState.lastUpsert != null && !uiState.undone) || uiState.savedManually
                    var pulseTrigger by remember(ready.entry.word, savedInSession) { mutableStateOf(false) }
                    LaunchedEffect(ready.entry.word, savedInSession) {
                        if (savedInSession) {
                            pulseTrigger = true
                            kotlinx.coroutines.delay(240)
                            pulseTrigger = false
                        }
                    }
                    val badgeScale by animateFloatAsState(
                        targetValue = if (pulseTrigger) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "desktopSavePulse"
                    )
                    when {
                        savedInSession -> {
                            Row(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (pulseTrigger) c.accent else c.ok))
                                Text(
                                    if (uiState.lastUpsert?.wasExisting == true) "Defterde" else "Sıraya eklendi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pulseTrigger) c.accentText else c.dim
                                )
                            }
                            VbTextButton("Geri al", onClick = onUndo)
                        }
                        ready.source == LookupSource.SAVED && !uiState.undone -> {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                            Text("Defterde", style = MaterialTheme.typography.labelMedium, color = c.dim)
                        }
                        !uiState.undone && (!autoSave || ready.skippedAutoSave) -> {
                            if (ready.skippedAutoSave) {
                                Text("Sık kullanılan sözcük", style = MaterialTheme.typography.bodySmall, color = c.dim)
                            }
                            VbButton("Kaydet", primary = true, onClick = onSaveManual)
                        }
                        else -> {
                            Text("Geri alındı", style = MaterialTheme.typography.labelMedium, color = c.dim)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    VbTextButton(
                        text = "Defterde aç",
                        accent = true,
                        onClick = { onOpenInMain(uiState.lastUpsert?.id ?: ready.entry.id.takeIf { it > 0L }) }
                    )
                }
            }
        }
    }
}
