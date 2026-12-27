package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FilterMode.ALL) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var editorMode by remember { mutableStateOf<EditorState?>(null) }
    var lastDeleted by remember { mutableStateOf<WordEntry?>(null) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(appState.libraryFocusRequest) {
        if (appState.libraryFocusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    val wordsFlow = remember(query, filter, selectedTag, settings.sortMode) {
        appState.repository.observeWords(query, filter, selectedTag, settings.sortMode)
    }
    val words by wordsFlow.collectAsState(initial = emptyList())
    val selectedWord = words.firstOrNull { it.id == appState.selectedLibraryWordId }
        ?: words.firstOrNull()

    Row(modifier = Modifier.fillMaxSize()) {
        // Sol panel: arama, filtre ve liste
        Column(
            modifier = Modifier.width(380.dp).fillMaxHeight().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Defter (${words.size})", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Button(onClick = {
                    editorMode = EditorState(
                        editingId = null,
                        word = "",
                        turkish = "",
                        phonetic = "",
                        pos = "",
                        level = "",
                        exampleEn = "",
                        exampleTr = "",
                        synonyms = "",
                        antonyms = "",
                        tags = "",
                        note = ""
                    )
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekle")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Kelime, anlam, not ara (Ctrl+F)") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocus)
                    .onPreviewKeyEvent {
                        if (it.type == KeyEventType.KeyDown && it.key == Key.Escape && query.isNotEmpty()) {
                            query = ""
                            true
                        } else false
                    }
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterMode.entries.forEach { m ->
                    FilterChip(
                        selected = filter == m,
                        onClick = { filter = m },
                        label = { Text(m.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Sırala: ${settings.sortMode.label}", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText, modifier = Modifier.weight(1f))
                Box {
                    TextButton(onClick = { sortMenuOpen = true }) { Text("Değiştir") }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = {
                                    appState.prefs.setSortMode(mode)
                                    sortMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            lastDeleted?.let { deleted ->
                Surface(color = VocaTheme.colors.streakSoftBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("\"${deleted.word}\" silindi", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            appState.launchAction("Kelime geri yüklenemedi.") {
                                appState.repository.restoreWord(deleted)
                                lastDeleted = null
                            }
                        }) { Text("Geri Al") }
                    }
                }
            }

            if (words.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank()) "Henüz kelime yok. Hızlı Çeviri ile ekle." else "Aramana uygun kelime bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VocaTheme.colors.subtleText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(words, key = { it.id }) { entry ->
                        val isSelected = selectedWord?.id == entry.id && editorMode == null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) VocaTheme.colors.softAccentBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else VocaTheme.colors.cardBorder
                            ),
                            modifier = Modifier.fillMaxWidth().clickable {
                                editorMode = null
                                appState.selectedLibraryWordId = entry.id
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(entry.word, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (entry.level.isNotBlank()) {
                                        Text(entry.level, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Text(entry.turkish, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        VerticalDivider(color = VocaTheme.colors.cardBorder)

        // Sağ panel: seçili kelimenin detayı veya ekle/düzenle formu
        Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(28.dp)) {
            val activeEditor = editorMode
            when {
                activeEditor != null -> WordEditorPane(
                    state = activeEditor,
                    onChange = { editorMode = it },
                    onFillMissing = {
                        appState.launchAction("Alanlar doldurulamadı.") {
                            runCatching {
                                val filled = appState.pipeline.fillMissingFields(activeEditor.toWordEntry())
                                editorMode = EditorState.fromEntry(filled, activeEditor.editingId)
                                appState.showToast("Boş alanlar dolduruldu.")
                            }.onFailure { err ->
                                if (err is kotlinx.coroutines.CancellationException) throw err
                                appState.showToast(err.message ?: "Alanlar doldurulamadı.")
                            }
                        }
                    },
                    onSave = {
                        val entry = activeEditor.toWordEntry()
                        if (entry.word.isBlank() || entry.turkish.isBlank()) {
                            appState.showToast("Kelime ve Türkçe anlam gerekli.")
                        } else {
                            appState.launchAction("Kelime kaydedilemedi.") {
                                val ok = if (activeEditor.editingId != null) {
                                    appState.repository.updateWordContent(entry)
                                } else {
                                    appState.repository.insertManualIfAbsent(entry)
                                }
                                if (ok) {
                                    editorMode = null
                                    appState.showToast("Kelime kaydedildi.")
                                } else {
                                    appState.showToast("Bu kelime zaten defterde mevcut.")
                                }
                            }
                        }
                    },
                    onCancel = { editorMode = null }
                )
                selectedWord != null -> WordDetailPane(
                    entry = selectedWord,
                    onSpeak = { appState.speaker.speak(selectedWord.word) },
                    onEdit = { editorMode = EditorState.fromEntry(selectedWord, selectedWord.id) },
                    onRefreshOnline = {
                        appState.launchAction("Kelime güncellenemedi.") {
                            appState.showToast("\"${selectedWord.word}\" güncelleniyor...")
                            val events = appState.pipeline.lookupAndEnrich(
                                rawText = selectedWord.word,
                                forceRefresh = true,
                                autoSave = true,
                                contextSentence = selectedWord.contextSentence,
                                refreshWordId = selectedWord.id
                            ).toList()
                            val last = events.filterIsInstance<LookupEvent.Ready>().lastOrNull()
                            appState.showToast(last?.enrichmentNote ?: "Kelime güncellendi.")
                        }
                    },
                    onToggleLearned = {
                        appState.launchAction("Kelime durumu güncellenemedi.") {
                            appState.repository.setLearned(selectedWord.id, !selectedWord.learned)
                        }
                    },
                    onToggleSuspended = {
                        appState.launchAction("Kelime durumu güncellenemedi.") {
                            appState.repository.setSuspended(selectedWord.id, !selectedWord.suspended)
                        }
                    },
                    onDelete = {
                        appState.launchAction("Kelime silinemedi.") {
                            lastDeleted = selectedWord
                            appState.repository.deleteWord(selectedWord.id)
                            appState.selectedLibraryWordId = null
                        }
                    }
                )
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Ayrıntısını görmek için soldan bir kelime seç.", color = VocaTheme.colors.subtleText)
                }
            }
        }
    }
}

@Composable
private fun WordDetailPane(
    entry: WordEntry,
    onSpeak: () -> Unit,
    onEdit: () -> Unit,
    onRefreshOnline: () -> Unit,
    onToggleLearned: () -> Unit,
    onToggleSuspended: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(entry.word, style = MaterialTheme.typography.headlineLarge)
                val meta = WordFormat.meta(entry)
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodyMedium, color = VocaTheme.colors.subtleText)
                }
            }
            IconButton(onClick = onSpeak) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir") }
            IconButton(onClick = onRefreshOnline) { Icon(Icons.Rounded.Refresh, contentDescription = "Çevrimiçi Yenile") }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Düzenle") }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = VocaTheme.colors.dangerRed) }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, VocaTheme.colors.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(entry.turkish, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                val examples = WordFormat.examples(entry)
                if (examples.isNotEmpty()) {
                    HorizontalDivider(color = VocaTheme.colors.cardBorder)
                    examples.forEach { ex ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ex.en, style = MaterialTheme.typography.bodyLarge)
                            if (ex.tr.isNotBlank()) {
                                Text(ex.tr, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = VocaTheme.colors.subtleText)
                            }
                        }
                    }
                }
                if (entry.contextSentence.isNotBlank()) {
                    HorizontalDivider(color = VocaTheme.colors.cardBorder)
                    Text("Karşılaştığın cümle", style = MaterialTheme.typography.labelMedium, color = VocaTheme.colors.subtleText)
                    Text(entry.contextSentence, style = MaterialTheme.typography.bodyMedium)
                }
                if (entry.synonyms.isNotBlank()) {
                    Text("Eş anlamlılar: ${entry.synonyms}", style = MaterialTheme.typography.bodyMedium)
                }
                if (entry.antonyms.isNotBlank()) {
                    Text("Zıt anlamlılar: ${entry.antonyms}", style = MaterialTheme.typography.bodyMedium)
                }
                if (entry.note.isNotBlank()) {
                    Text("Not: ${entry.note}", style = MaterialTheme.typography.bodyMedium)
                }
                if (entry.tags.isNotBlank()) {
                    Text("Etiketler: ${entry.tags}", style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onToggleLearned) {
                Text(if (entry.learned) "Tekrara Al" else "Öğrenildi İşaretle")
            }
            OutlinedButton(onClick = onToggleSuspended) {
                Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (entry.suspended) "Askıdan Çıkar" else "Askıya Al")
            }
        }

        Text(
            "Tekrar: ${entry.correctCount} doğru / ${entry.wrongCount} yanlış · Aralık: ${entry.srsInterval} gün · Bakılma: ${entry.lookupCount}",
            style = MaterialTheme.typography.bodySmall,
            color = VocaTheme.colors.subtleText
        )
    }
}

private data class EditorState(
    val editingId: Long?,
    val word: String,
    val turkish: String,
    val phonetic: String,
    val pos: String,
    val level: String,
    val exampleEn: String,
    val exampleTr: String,
    val synonyms: String,
    val antonyms: String,
    val tags: String,
    val note: String
) {
    fun toWordEntry(): WordEntry = WordEntry(
        id = editingId ?: 0L,
        word = word,
        turkish = turkish,
        phonetic = phonetic,
        partOfSpeech = pos,
        level = level,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms,
        tags = tags,
        note = note
    )

    companion object {
        fun fromEntry(e: WordEntry, id: Long?) = EditorState(
            editingId = id,
            word = e.word,
            turkish = e.turkish,
            phonetic = e.phonetic,
            pos = e.partOfSpeech,
            level = e.level,
            exampleEn = e.exampleEn,
            exampleTr = e.exampleTr,
            synonyms = e.synonyms,
            antonyms = e.antonyms,
            tags = e.tags,
            note = e.note
        )
    }
}

@Composable
private fun WordEditorPane(
    state: EditorState,
    onChange: (EditorState) -> Unit,
    onFillMissing: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (state.editingId == null) "Yeni Kelime Ekle" else "Kelimeyi Düzenle",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onFillMissing) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Boş alanları doldur")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(state.word, { onChange(state.copy(word = it)) }, label = { Text("İngilizce Kelime") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(state.level, { onChange(state.copy(level = it)) }, label = { Text("Seviye (B2)") }, singleLine = true, modifier = Modifier.width(120.dp))
        }
        OutlinedTextField(state.turkish, { onChange(state.copy(turkish = it)) }, label = { Text("Türkçe Anlam") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(state.phonetic, { onChange(state.copy(phonetic = it)) }, label = { Text("Telaffuz (IPA)") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(state.pos, { onChange(state.copy(pos = it)) }, label = { Text("Tür (sıfat/fiil)") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.exampleEn, { onChange(state.copy(exampleEn = it)) }, label = { Text("İngilizce Örnek") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.exampleTr, { onChange(state.copy(exampleTr = it)) }, label = { Text("Türkçe Örnek") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(state.synonyms, { onChange(state.copy(synonyms = it)) }, label = { Text("Eş anlamlılar") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(state.antonyms, { onChange(state.copy(antonyms = it)) }, label = { Text("Zıt anlamlılar") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.tags, { onChange(state.copy(tags = it)) }, label = { Text("Etiketler (virgülle)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.note, { onChange(state.copy(note = it)) }, label = { Text("Not") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onSave) { Text("Kaydet") }
            OutlinedButton(onClick = onCancel) { Text("Vazgeç") }
        }
    }
}
