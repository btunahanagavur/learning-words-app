package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.popup.LookupUiState
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener

@Composable
fun LookupPopupWindow(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val uiState by appState.lookupController.state.collectAsState()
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
        title = "VocaBolt Hızlı Çeviri",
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

        // Pencere dışına tıklanınca kapan (açılışta odak geçişi için 180 ms tolerans)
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
            popupToast = appState.popupToast,
            onSubmit = { appState.submitPopupManualQuery(it) },
            onSelectWord = { appState.lookupController.selectWordFromMessage(it) },
            onSelectCandidate = { appState.lookupController.selectCandidate(it) },
            onTranslateSentence = { appState.lookupController.translateWholeMessage() },
            onSpeak = { appState.speaker.speak(it) },
            onRefresh = { appState.lookupController.refreshCurrent() },
            onRetry = { appState.lookupController.retryCurrent() },
            onSaveManual = { appState.lookupController.saveManual() },
            onUndo = { appState.lookupController.undo() },
            onOpenInMain = { wordId -> appState.openWordInLibrary(wordId) },
            onDismiss = { appState.dismissPopup() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupContent(
    uiState: LookupUiState,
    autoSave: Boolean,
    popupToast: String?,
    onSubmit: (String) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCandidate: (String) -> Unit,
    onTranslateSentence: () -> Unit,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onOpenInMain: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var queryText by remember(uiState.requestSeq) { mutableStateOf(uiState.activeQuery) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(uiState.requestSeq, uiState.event == null && uiState.pickableWords.isEmpty()) {
        if (uiState.event == null && uiState.pickableWords.isEmpty() && !uiState.sentenceMode) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Başlık satırı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = VocaTheme.colors.streakOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "VocaBolt Hızlı Çeviri",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Esc",
                    style = MaterialTheme.typography.labelMedium,
                    color = VocaTheme.colors.subtleText
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", modifier = Modifier.size(16.dp))
                }
            }

            // Arama kutusu
            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                placeholder = { Text("Kelime yaz veya yapıştır...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (queryText.isNotBlank()) {
                        TextButton(onClick = { onSubmit(queryText) }) { Text("Ara") }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit(queryText) }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .focusRequester(searchFocus)
                    .onPreviewKeyEvent {
                        if (it.type == KeyEventType.KeyDown && (it.key == Key.Enter || it.key == Key.NumPadEnter)) {
                            onSubmit(queryText)
                            true
                        } else false
                    }
            )

            // İçerik
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                popupToast?.let { toast ->
                    Surface(
                        color = VocaTheme.colors.streakSoftBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            toast,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                uiState.clipboardNote?.let { note ->
                    Surface(
                        color = VocaTheme.colors.streakSoftBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // 3+ kelime seçildiyse chip listesi ve Tümünü Çevir
                if (uiState.pickableWords.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Bir kelime seç veya tümünü çevir",
                            style = MaterialTheme.typography.labelMedium,
                            color = VocaTheme.colors.subtleText
                        )
                        TextButton(onClick = onTranslateSentence) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tümünü çevir")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.pickableWords.forEach { token ->
                            SuggestionChip(
                                onClick = {
                                    queryText = token
                                    onSelectWord(token)
                                },
                                label = { Text(token, style = MaterialTheme.typography.bodySmall) }
                            )
                        }
                    }
                    HorizontalDivider(color = VocaTheme.colors.cardBorder)
                }

                if (uiState.sentenceMode) {
                    when (val sev = uiState.sentenceEvent) {
                        is SentenceLookupEvent.Loading, null -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Cümle çevriliyor...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is SentenceLookupEvent.Ready -> {
                            Text(sev.source.badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(sev.result.translation, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (sev.result.keyWords.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Önemli kelimeler", style = MaterialTheme.typography.labelMedium, color = VocaTheme.colors.subtleText)
                                sev.result.keyWords.forEach { kw ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            queryText = kw.word
                                            onSelectWord(kw.word)
                                        }
                                    ) {
                                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(kw.word, fontWeight = FontWeight.SemiBold)
                                            Text(kw.turkish, color = VocaTheme.colors.subtleText)
                                        }
                                    }
                                }
                            }
                        }
                        is SentenceLookupEvent.Error -> {
                            Text(sev.message, color = VocaTheme.colors.dangerRed, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = onRetry) { Text("Tekrar Dene") }
                        }
                    }
                } else {
                    when (val ev = uiState.event) {
                        null -> {
                            if (uiState.pickableWords.isEmpty() && uiState.clipboardNote == null) {
                                Text(
                                    "İngilizce veya Türkçe bir kelime yazıp Enter'a bas.\nİpucu: Bir metin seçip kısayola bastığında anında burada görünür.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VocaTheme.colors.subtleText,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                        is LookupEvent.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("\"${ev.query}\" aranıyor...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is LookupEvent.Choices -> {
                            Text("\"${ev.query}\" için hangisini arıyorsun?", style = MaterialTheme.typography.titleSmall)
                            ev.candidates.forEachIndexed { idx, hit ->
                                Surface(
                                    onClick = { onSelectCandidate(hit.word) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.width(20.dp)
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                if (hit.pos.isBlank()) hit.word else "${hit.word} (${hit.pos})",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(hit.turkish, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                        }
                                    }
                                }
                            }
                        }
                        is LookupEvent.Error -> {
                            Text(ev.message, color = VocaTheme.colors.dangerRed, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = onRetry) { Text("Tekrar Dene") }
                        }
                        is LookupEvent.Ready -> {
                            val entry = ev.entry
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.word, style = MaterialTheme.typography.headlineSmall)
                                    val meta = WordFormat.meta(entry)
                                    if (meta.isNotEmpty()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                                    }
                                }
                                IconButton(onClick = { onSpeak(entry.word) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir")
                                }
                                IconButton(onClick = onRefresh) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = VocaTheme.colors.softAccentBg, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        ev.source.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (ev.isEnriching) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Text("Zenginleştiriliyor...", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                                }
                            }

                            ev.enrichmentNote?.let { note ->
                                Text(
                                    note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ev.isConfigWarning) VocaTheme.colors.dangerRed else VocaTheme.colors.streakOrange
                                )
                            }

                            Text(
                                entry.turkish,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val examples = WordFormat.examples(entry)
                            if (examples.isNotEmpty()) {
                                HorizontalDivider(color = VocaTheme.colors.cardBorder)
                                examples.forEach { ex ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(ex.en, style = MaterialTheme.typography.bodyMedium)
                                        if (ex.tr.isNotBlank()) {
                                            Text(ex.tr, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = VocaTheme.colors.subtleText)
                                        }
                                    }
                                }
                            }

                            if (entry.synonyms.isNotBlank() || entry.antonyms.isNotBlank()) {
                                HorizontalDivider(color = VocaTheme.colors.cardBorder)
                                if (entry.synonyms.isNotBlank()) {
                                    Text("Eş anlam: ${entry.synonyms}", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                                }
                                if (entry.antonyms.isNotBlank()) {
                                    Text("Zıt anlam: ${entry.antonyms}", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                                }
                            }
                        }
                    }
                }
            }

            // Sabit alt eylem çubuğu
            val ready = uiState.event as? LookupEvent.Ready
            if (ready != null && !uiState.sentenceMode) {
                HorizontalDivider(color = VocaTheme.colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val savedInSession = (autoSave && uiState.lastUpsert != null && !uiState.undone) || uiState.savedManually
                    if (savedInSession) {
                        OutlinedButton(onClick = onUndo) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Geri Al")
                        }
                    } else if (!autoSave && !uiState.undone) {
                        Button(onClick = onSaveManual) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kaydet")
                        }
                    } else if (uiState.undone) {
                        Text("Geri alındı", style = MaterialTheme.typography.labelMedium, color = VocaTheme.colors.subtleText)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onOpenInMain(uiState.lastUpsert?.id ?: ready.entry.id.takeIf { it > 0L }) }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Defterde Aç")
                    }
                }
            }
        }
    }
}
