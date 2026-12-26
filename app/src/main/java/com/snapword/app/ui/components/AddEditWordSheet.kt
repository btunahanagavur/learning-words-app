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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.domain.WordEntry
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
    onSaveManual: suspend (WordEntry) -> Boolean,
    onDelete: (suspend (WordEntry) -> Unit)? = null,
    onQuickAdded: (WordEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val isEdit = editingWord != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(if (isEdit) 1 else initialTab.coerceIn(0, 1)) }

    // Quick Add state
    var quickQuery by remember { mutableStateOf("") }
    var quickTags by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<DictHit>>(emptyList()) }
    var quickBusy by remember { mutableStateOf(false) }
    var quickStatus by remember { mutableStateOf<String?>(null) }
    var quickError by remember { mutableStateOf<String?>(null) }

    // Manual / Edit state
    var word by remember { mutableStateOf(editingWord?.word.orEmpty()) }
    var turkish by remember { mutableStateOf(editingWord?.turkish.orEmpty()) }
    var partOfSpeech by remember { mutableStateOf(editingWord?.partOfSpeech.orEmpty()) }
    var phonetic by remember { mutableStateOf(editingWord?.phonetic.orEmpty()) }
    var level by remember { mutableStateOf(editingWord?.level.orEmpty()) }
    var exampleEn by remember { mutableStateOf(editingWord?.exampleEn.orEmpty()) }
    var exampleTr by remember { mutableStateOf(editingWord?.exampleTr.orEmpty()) }
    var synonyms by remember { mutableStateOf(editingWord?.synonyms.orEmpty()) }
    var antonyms by remember { mutableStateOf(editingWord?.antonyms.orEmpty()) }
    var tags by remember { mutableStateOf(editingWord?.tags.orEmpty()) }
    var note by remember { mutableStateOf(editingWord?.note.orEmpty()) }
    var manualBusy by remember { mutableStateOf(false) }
    var fillBusy by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf<String?>(null) }

    // Instant offline autocomplete (<5 ms)
    LaunchedEffect(quickQuery, selectedTab) {
        if (selectedTab != 0 || quickQuery.trim().length < 2) {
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
                    text = if (isEdit) "Kelimeyi Düzenle" else "Yeni Kelime Ekle",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // 2-Tab switcher for Add mode
            if (!isEdit) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("Hızlı Ekle") }
                    )
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("Manuel Ekle") }
                    )
                }
            }

            if (selectedTab == 0 && !isEdit) {
                OutlinedTextField(
                    value = quickQuery,
                    onValueChange = {
                        quickQuery = it
                        quickError = null
                    },
                    label = { Text("İngilizce veya Türkçe kelime") },
                    placeholder = { Text("Örn: resilient, give up, kitap...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (quickQuery.isNotEmpty()) {
                            IconButton(onClick = { quickQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Offline dictionary autocomplete suggestions
                if (suggestions.isNotEmpty()) {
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
                                        .clickable {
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
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    Text(
                                        text = "Düzenle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (idx < suggestions.lastIndex) {
                                    HorizontalDivider(color = SnapTheme.colors.cardBorder.copy(alpha = 0.6f))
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

                quickStatus?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                quickError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = SnapTheme.colors.dangerRed
                    )
                }

                TactileButton(
                    onClick = {
                        val target = quickQuery.trim()
                        if (target.isEmpty()) {
                            quickError = "Bir kelime yaz."
                            return@TactileButton
                        }
                        quickBusy = true
                        quickError = null
                        quickStatus = "Sözlükte aranıyor..."
                        scope.launch {
                            var lastReady: WordEntry? = null
                            pipeline.lookupAndEnrich(
                                rawText = target,
                                forceRefresh = false,
                                autoSave = true,
                                initialTags = quickTags.trim()
                            ).collect { event ->
                                when (event) {
                                    is LookupEvent.Loading -> quickStatus = "Çevriliyor..."
                                    is LookupEvent.Ready -> {
                                        lastReady = event.entry
                                        quickStatus = if (event.isEnriching) {
                                            "Eklendi — AI zenginleştiriyor..."
                                        } else {
                                            "Kaydedildi (${event.source.badge})"
                                        }
                                    }
                                    is LookupEvent.Error -> {
                                        quickError = event.message
                                        quickStatus = null
                                    }
                                }
                            }
                            quickBusy = false
                            lastReady?.let {
                                onQuickAdded(it)
                                onDismiss()
                            }
                        }
                    },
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
                    Text(if (quickBusy) "Kaydediliyor..." else "Çevir & Kaydet")
                }

                Text(
                    text = "İpucu: Önerilerden birine dokunarak bilgileri Manuel Ekle formunda inceleyip kaydedebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                                        note = note
                                    )
                                )
                            }.onSuccess { filled ->
                                word = filled.word
                                turkish = filled.turkish
                                partOfSpeech = filled.partOfSpeech
                                phonetic = filled.phonetic
                                level = filled.level
                                exampleEn = filled.exampleEn
                                exampleTr = filled.exampleTr
                                synonyms = filled.synonyms
                                antonyms = filled.antonyms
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
                    label = { Text("Örnek cümle (EN)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleTr,
                    onValueChange = { exampleTr = it },
                    label = { Text("Örnek çevirisi (TR)") },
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

                manualError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = SnapTheme.colors.dangerRed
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
                            note = note.trim()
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
                    Text(if (isEdit) "Değişiklikleri Kaydet" else "Defterime Kaydet")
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
                            tint = SnapTheme.colors.dangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Kelimeyi Sil", color = SnapTheme.colors.dangerRed)
                    }
                }
            }
        }
    }
}
