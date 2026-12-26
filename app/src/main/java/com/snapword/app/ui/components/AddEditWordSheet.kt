package com.snapword.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CEFR_LEVELS = listOf("A1", "A2", "B1", "B2", "C1", "C2")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditWordSheet(
    editingWord: WordEntry? = null,
    initialTab: Int = 0,
    offlineDictionary: OfflineDictionary,
    pipeline: TranslationPipeline,
    onSpeak: (String) -> Unit,
    onUndoQuickSave: suspend (UpsertResult) -> Unit,
    onReSaveQuickWord: suspend (WordEntry) -> UpsertResult,
    onSaveManual: suspend (WordEntry) -> Boolean,
    onDelete: (suspend (WordEntry) -> Unit)? = null,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isExisting = editingWord != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    // Existing word opens in Detail View first; tapping "Düzenle" flips to edit form
    var showDetailMode by rememberSaveable(editingWord?.id) { mutableStateOf(isExisting) }
    var selectedTab by rememberSaveable(editingWord?.id) { mutableIntStateOf(if (isExisting) 1 else initialTab.coerceIn(0, 1)) }

    // Quick Add & inline Preview state
    var quickQuery by rememberSaveable(editingWord?.id) { mutableStateOf("") }
    var quickTags by rememberSaveable(editingWord?.id) { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<DictHit>>(emptyList()) }
    var quickBusy by remember { mutableStateOf(false) }
    var quickError by remember { mutableStateOf<String?>(null) }
    var previewEntry by remember { mutableStateOf<WordEntry?>(null) }
    var choices by remember { mutableStateOf<LookupEvent.Choices?>(null) }
    var previewSource by remember { mutableStateOf<LookupSource?>(null) }
    var previewEnriching by remember { mutableStateOf(false) }
    var previewEnrichingWithAi by remember { mutableStateOf(false) }
    var previewNote by remember { mutableStateOf<String?>(null) }
    var previewIsConfigWarning by remember { mutableStateOf(false) }
    var previewUpsert by remember { mutableStateOf<UpsertResult?>(null) }
    var previewUndone by remember { mutableStateOf(false) }
    var quickLookupJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // Manual / Edit state (preserved across configuration changes via rememberSaveable)
    var word by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.word.orEmpty()) }
    var turkish by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.turkish.orEmpty()) }
    var partOfSpeech by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.partOfSpeech.orEmpty()) }
    var phonetic by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.phonetic.orEmpty()) }
    var level by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.level.orEmpty()) }
    var exampleEn by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.exampleEn.orEmpty()) }
    var exampleTr by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.exampleTr.orEmpty()) }
    var synonyms by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.synonyms.orEmpty()) }
    var antonyms by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.antonyms.orEmpty()) }
    var tags by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.tags.orEmpty()) }
    var note by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.note.orEmpty()) }
    var contextSentence by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.contextSentence.orEmpty()) }
    var manualBusy by remember { mutableStateOf(false) }
    var fillBusy by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf<String?>(null) }

    fun deferUnfinished() {
        val id = previewUpsert?.id ?: return
        if (previewEnriching && !previewUndone) {
            onScheduleDeferredEnrich(id)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            deferUnfinished()
            quickLookupJob?.cancel()
        }
    }

    fun runQuickLookup(target: String) {
        val clean = target.trim()
        if (clean.isEmpty()) {
            quickError = "Bir kelime yaz."
            return
        }
        deferUnfinished()
        quickLookupJob?.cancel()
        quickBusy = true
        quickError = null
        previewUndone = false
        previewNote = null
        previewIsConfigWarning = false
        previewUpsert = null
        choices = null
        quickLookupJob = scope.launch {
            pipeline.lookupAndEnrich(
                rawText = clean,
                forceRefresh = false,
                autoSave = true,
                initialTags = quickTags.trim()
            ).collect { event ->
                if (previewUndone && event is LookupEvent.Ready) return@collect
                when (event) {
                    is LookupEvent.Loading -> {
                        previewEnriching = true
                    }
                    is LookupEvent.Ready -> {
                        previewEntry = event.entry
                        previewSource = event.source
                        previewEnriching = event.isEnriching
                        previewEnrichingWithAi = event.enrichingWithAi
                        previewNote = event.enrichmentNote
                        previewIsConfigWarning = event.isConfigWarning
                        event.upsertResult?.let { previewUpsert = it }
                    }
                    is LookupEvent.Choices -> {
                        choices = event
                        previewEnriching = false
                    }
                    is LookupEvent.Error -> {
                        quickError = event.message
                        previewEnriching = false
                        previewIsConfigWarning = event.isConfigError
                    }
                }
            }
            quickBusy = false
        }
    }

    LaunchedEffect(quickQuery, selectedTab, previewEntry) {
        if (selectedTab != 0 || previewEntry != null || quickQuery.trim().length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(80)
        suggestions = offlineDictionary.autocomplete(quickQuery, limit = 5)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        showDetailMode -> "Kelime Detayı"
                        isExisting -> "Kelimeyi Düzenle"
                        else -> "Yeni Kelime Ekle"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            if (showDetailMode && editingWord != null) {
                WordPreviewCard(
                    entry = editingWord,
                    sourceLabel = Srs.dueLabel(editingWord),
                    isAiSource = false,
                    isEnriching = false,
                    enrichingWithAi = false,
                    noteText = if (editingWord.correctCount + editingWord.wrongCount > 0) {
                        "${editingWord.correctCount} doğru • ${editingWord.wrongCount} yanlış"
                    } else null,
                    onSpeak = onSpeak
                )
                if (editingWord.tags.isNotBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        editingWord.tagList().forEach { t ->
                            PillBadge(
                                text = "#$t",
                                backgroundColor = colors.softAccentBg,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (editingWord.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Not: ${editingWord.note}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TactileSecondaryButton(
                        onClick = { showDetailMode = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Düzenle")
                    }
                    TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Tamam")
                    }
                }
                if (onDelete != null) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                onDelete(editingWord)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.dangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Kelimeyi Sil", color = colors.dangerRed)
                    }
                }
            } else {
                // 2-Tab switcher for Add mode
                if (!isExisting) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text("Hızlı Ekle") }
                        )
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = {
                                if (selectedTab != 1) {
                                    deferUnfinished()
                                    quickLookupJob?.cancel()
                                    quickLookupJob = null
                                    previewEnriching = false
                                    quickBusy = false
                                    selectedTab = 1
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text("Manuel Ekle") }
                        )
                    }
                }

                if (selectedTab == 0 && !isExisting) {
                    val activePreview = previewEntry
                    if (activePreview != null) {
                        // In-app popup-style preview right inside the sheet!
                        WordPreviewCard(
                            entry = activePreview,
                            sourceLabel = previewSource?.badge ?: "Kaydedildi",
                            isAiSource = previewSource == LookupSource.AI,
                            isEnriching = previewEnriching,
                            enrichingWithAi = previewEnrichingWithAi,
                            noteText = previewNote,
                            isConfigWarning = previewIsConfigWarning,
                            onSpeak = onSpeak
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!previewUndone && previewUpsert != null) {
                                TactileSecondaryButton(
                                    onClick = {
                                        val u = previewUpsert ?: return@TactileSecondaryButton
                                        quickLookupJob?.cancel()
                                        quickLookupJob = null
                                        quickBusy = false
                                        previewEnriching = false
                                        previewUndone = true
                                        scope.launch {
                                            onUndoQuickSave(u)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Geri Al")
                                }
                            } else if (previewUndone) {
                                TactileSecondaryButton(
                                    onClick = {
                                        scope.launch {
                                            val res = onReSaveQuickWord(activePreview)
                                            previewUpsert = res
                                            previewUndone = false
                                            if (activePreview.enrichState != WordEntry.ENRICH_DONE) {
                                                onScheduleDeferredEnrich(res.id)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Tekrar Kaydet")
                                }
                            }
                            TactileButton(
                                onClick = {
                                    deferUnfinished()
                                    quickLookupJob?.cancel()
                                    quickLookupJob = null
                                    quickBusy = false
                                    previewEntry = null
                                    previewSource = null
                                    previewEnriching = false
                                    previewNote = null
                                    previewIsConfigWarning = false
                                    previewUpsert = null
                                    previewUndone = false
                                    quickQuery = ""
                                    quickError = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Yeni Kelime")
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (previewUndone) "Kapat" else "Tamam — Defterimde Gör")
                        }
                    } else {
                        OutlinedTextField(
                            value = quickQuery,
                            onValueChange = {
                                quickQuery = it
                                quickError = null
                                choices = null
                            },
                            label = { Text("İngilizce veya Türkçe kelime") },
                            placeholder = { Text("Örn: resilient, give up, kitap...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (quickQuery.isNotEmpty()) {
                                    IconButton(onClick = { quickQuery = ""; choices = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        choices?.let { c ->
                            TurkishChoices(query = c.query, candidates = c.candidates, onPick = { runQuickLookup(it) })
                        }

                        if (suggestions.isNotEmpty() && choices == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    suggestions.forEachIndexed { idx, hit ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { runQuickLookup(hit.word) }
                                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = hit.word,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    if (hit.pos.isNotBlank()) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = hit.pos,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = hit.turkish,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    word = hit.word
                                                    turkish = hit.turkish
                                                    partOfSpeech = hit.pos
                                                    phonetic = hit.ipa
                                                    exampleEn = hit.exampleEn
                                                    exampleTr = hit.exampleTr
                                                    synonyms = hit.synonyms
                                                    antonyms = hit.antonyms
                                                    tags = quickTags
                                                    selectedTab = 1
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = "Düzenleyerek ekle",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (idx < suggestions.lastIndex) {
                                            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = quickTags,
                            onValueChange = { quickTags = it },
                            label = { Text("Etiketler (opsiyonel)") },
                            placeholder = { Text("Örn: YDS, iş, dizi") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        quickError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.dangerRed
                            )
                        }

                        TactileButton(
                            onClick = { runQuickLookup(quickQuery) },
                            enabled = !quickBusy && quickQuery.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (quickBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text(if (quickBusy) "Çevriliyor..." else "Çevir & Kaydet")
                        }

                        Text(
                            text = "Öneriye dokunduğunda çeviri ve örnek cümleler burada anında açılır. Kalem simgesiyle Manuel Ekle formuna geçebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Manual / Edit Form
                    TactileSecondaryButton(
                        onClick = {
                            fillBusy = true
                            manualError = null
                            scope.launch {
                                runCatching {
                                    pipeline.fillMissingFields(
                                        WordEntry(
                                            word = word,
                                            turkish = turkish,
                                            partOfSpeech = partOfSpeech,
                                            phonetic = phonetic,
                                            level = level,
                                            exampleEn = exampleEn,
                                            exampleTr = exampleTr,
                                            synonyms = synonyms,
                                            antonyms = antonyms,
                                            tags = tags,
                                            note = note,
                                            contextSentence = contextSentence
                                        )
                                    )
                                }.onSuccess { filled ->
                                    // S6: Preserve edits made while fillMissingFields was in-flight; keep examples paired.
                                    if (word.isBlank()) word = filled.word
                                    if (turkish.isBlank()) turkish = filled.turkish
                                    if (partOfSpeech.isBlank()) partOfSpeech = filled.partOfSpeech
                                    if (phonetic.isBlank()) phonetic = filled.phonetic
                                    if (level.isBlank()) level = filled.level
                                    if (exampleEn.isBlank() && exampleTr.isBlank()) {
                                        exampleEn = filled.exampleEn
                                        exampleTr = filled.exampleTr
                                    }
                                    if (synonyms.isBlank()) synonyms = filled.synonyms
                                    if (antonyms.isBlank()) antonyms = filled.antonyms
                                }.onFailure {
                                    manualError = it.message ?: "Boş alanlar doldurulamadı."
                                }
                                fillBusy = false
                            }
                        },
                        enabled = !fillBusy && (word.isNotBlank() || turkish.isNotBlank()),
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        if (fillBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(if (fillBusy) "Dolduruluyor..." else "Boş alanları doldur")
                    }

                    OutlinedTextField(
                        value = word,
                        onValueChange = { word = it; manualError = null },
                        label = { Text("İngilizce kelime *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = turkish,
                        onValueChange = { turkish = it; manualError = null },
                        label = { Text("Türkçe anlam *") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = partOfSpeech,
                            onValueChange = { partOfSpeech = it },
                            label = { Text("Tür") },
                            placeholder = { Text("fiil, isim...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = phonetic,
                            onValueChange = { phonetic = it },
                            label = { Text("Okunuş (IPA)") },
                            placeholder = { Text("/ˈwɜːrd/") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CEFR Seviye",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CEFR_LEVELS.forEach { lv ->
                                FilterChip(
                                    selected = level.equals(lv, ignoreCase = true),
                                    onClick = { level = if (level.equals(lv, ignoreCase = true)) "" else lv },
                                    label = { Text(lv) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exampleEn,
                        onValueChange = { exampleEn = it },
                        label = { Text("Örnek cümle (EN, satır başına 1)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exampleTr,
                        onValueChange = { exampleTr = it },
                        label = { Text("Örnek çevirisi (TR, satır başına 1)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = synonyms,
                            onValueChange = { synonyms = it },
                            label = { Text("Eş anlam") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = antonyms,
                            onValueChange = { antonyms = it },
                            label = { Text("Zıt anlam") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Etiketler (virgülle)") },
                        placeholder = { Text("YDS, iş, film") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Kişisel not") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contextSentence,
                        onValueChange = { contextSentence = it },
                        label = { Text("Görüldüğü bağlam cümlesi (opsiyonel)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    manualError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dangerRed
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    TactileButton(
                        onClick = {
                            if (word.isBlank() || turkish.isBlank()) {
                                manualError = "İngilizce kelime ve Türkçe anlam zorunludur."
                                return@TactileButton
                            }
                            manualBusy = true
                            manualError = null
                            val entry = (editingWord ?: WordEntry(word = word, turkish = turkish)).copy(
                                word = word.trim(),
                                turkish = turkish.trim(),
                                partOfSpeech = partOfSpeech.trim(),
                                phonetic = phonetic.trim(),
                                level = level.trim().uppercase(),
                                exampleEn = exampleEn.trim(),
                                exampleTr = exampleTr.trim(),
                                synonyms = synonyms.trim(),
                                antonyms = antonyms.trim(),
                                tags = tags.trim(),
                                note = note.trim(),
                                contextSentence = contextSentence.trim()
                            )
                            scope.launch {
                                val ok = onSaveManual(entry)
                                manualBusy = false
                                if (ok) onDismiss() else manualError = "Bu kelime zaten defterinde mevcut."
                            }
                        },
                        enabled = !manualBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (isExisting) "Değişiklikleri Kaydet" else "Defterime Kaydet")
                    }

                    if (editingWord != null && onDelete != null) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    onDelete(editingWord)
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.dangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Kelimeyi Sil", color = colors.dangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordPreviewCard(
    entry: WordEntry,
    sourceLabel: String,
    isAiSource: Boolean,
    isEnriching: Boolean,
    enrichingWithAi: Boolean,
    noteText: String?,
    isConfigWarning: Boolean = false,
    onSpeak: (String) -> Unit
) {
    val colors = SnapTheme.colors
    val examples = remember(entry.exampleEn, entry.exampleTr) { WordFormat.examples(entry) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    if (entry.level.isNotBlank()) CefrBadge(entry.level)
                }
                val meta = WordFormat.meta(entry)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { onSpeak(entry.word) }) {
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Seslendir",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillBadge(
                text = sourceLabel,
                backgroundColor = if (isAiSource) colors.violetSoftBg else colors.softAccentBg,
                contentColor = if (isAiSource) colors.violetAccent else MaterialTheme.colorScheme.primary
            )
            if (isEnriching) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (enrichingWithAi) "AI ile zenginleştiriliyor..." else "Örnekler zenginleştiriliyor...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!noteText.isNullOrBlank()) {
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConfigWarning) colors.dangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = entry.turkish,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        if (entry.contextSentence.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.softAccentBg.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Bağlam: \"${entry.contextSentence}\"",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (examples.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                examples.forEach { ex ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.en,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
                                )
                                if (ex.tr.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = ex.tr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onSpeak(ex.en) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Örneği seslendir",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val extra = WordFormat.extra(entry)
        if (extra.isNotBlank()) {
            Text(
                text = extra,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
