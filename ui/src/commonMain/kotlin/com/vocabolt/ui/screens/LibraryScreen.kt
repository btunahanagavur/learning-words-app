package com.vocabolt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.vocabolt.ui.components.VbIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.status
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSearchField
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbStatus
import com.vocabolt.ui.components.VbTabItem
import com.vocabolt.ui.components.VbTabs
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val allWords by host.allWords.collectAsState()
    val counts by host.statusCounts.collectAsState()
    val settings by host.settings.collectAsState()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FilterMode.ALL) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var editingWord by remember { mutableStateOf<WordEntry?>(null) }
    var creatingWord by remember { mutableStateOf(false) }
    var createPackOpen by remember { mutableStateOf(false) }

    val now = nowMillis()
    val filteredWords = remember(allWords, query, filter, settings.sortMode, now) {
        val foldQuery = SearchFold.fold(query.trim())
        val base = allWords.filter { w ->
            val matchesQuery = foldQuery.isEmpty() ||
                SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                    .contains(foldQuery)
            val st = w.status(now)
            val matchesFilter = when (filter) {
                FilterMode.ALL -> true
                FilterMode.QUEUED -> st == WordStatus.QUEUED
                FilterMode.LEARNING -> st == WordStatus.LEARNING
                FilterMode.LEARNED -> st == WordStatus.LEARNED
                FilterMode.PAUSED -> st == WordStatus.PAUSED
            }
            matchesQuery && matchesFilter
        }
        when (settings.sortMode) {
            SortMode.RECENT -> base.sortedByDescending { it.updatedAt }
            SortMode.ALPHABETIC -> base.sortedBy { it.word.lowercase() }
            SortMode.MOST_LOOKED -> base.sortedWith(compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt })
            SortMode.DUE_SOON -> base.sortedWith(compareBy<WordEntry> { it.suspended }.thenBy { it.dueAt })
            SortMode.HARDEST -> base.sortedWith(compareByDescending<WordEntry> { it.wrongCount }.thenByDescending { it.lookupCount })
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VbSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = s.actionSearch,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    selectMode = !selectMode
                    if (!selectMode) selectedIds = emptySet()
                }
            ) {
                Icon(
                    VbIcons.Checklist,
                    contentDescription = "Seç",
                    tint = if (selectMode) c.accentText else c.dim
                )
            }
            IconButton(onClick = { creatingWord = true }) {
                Icon(VbIcons.Add, contentDescription = "Kelime ekle", tint = c.accentText)
            }
        }

        val missingWords by host.missingWords.collectAsState()
        var missingExpanded by remember { mutableStateOf(false) }
        var fillingMissing by remember { mutableStateOf(false) }
        val missingScope = androidx.compose.runtime.rememberCoroutineScope()

        val tabs = listOf(
            VbTabItem(s.filterAll, counts.total),
            VbTabItem(s.filterQueued, counts.queued),
            VbTabItem(s.filterLearning, counts.learning),
            VbTabItem(s.filterLearned, counts.learned),
            VbTabItem(s.filterPaused, counts.paused)
        )
        VbTabs(
            items = tabs,
            selectedIndex = FilterMode.entries.indexOf(filter).coerceAtLeast(0),
            onSelect = { idx -> filter = FilterMode.entries[idx] }
        )

        if (missingWords.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { missingExpanded = !missingExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.missingTitle} (${missingWords.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.accentText
                        )
                        Text(
                            text = if (missingExpanded) "▲" else "▼",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.dim
                        )
                    }
                    if (missingExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbSecondaryButton(
                                text = s.missingCopyList,
                                onClick = {
                                    host.copyToClipboard(missingWords.joinToString("\n"))
                                    host.showToast(s.missingCopied)
                                }
                            )
                            VbPrimaryButton(
                                text = if (fillingMissing) s.writeLoading else s.missingFillAll,
                                enabled = !fillingMissing,
                                onClick = {
                                    fillingMissing = true
                                    missingScope.launch {
                                        val res = host.fillMissingWordsWithGemini(missingWords)
                                        fillingMissing = false
                                        res.fold(
                                            onSuccess = { n -> host.showToast("$n kelime eklendi.") },
                                            onFailure = { err -> host.showToast(err.message ?: "Tamamlanamadı.") }
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            missingWords.take(20).forEach { w ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = c.raised,
                                    modifier = Modifier.clickable { host.clearMissingWord(w) }
                                ) {
                                    Text(
                                        text = "$w ×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.dim,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = s.wordsCount.format(filteredWords.size),
                style = MaterialTheme.typography.labelMedium,
                color = c.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { sortMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(VbIcons.Sort, contentDescription = null, tint = c.dim, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${s.actionSortPrefix} ${s.label(settings.sortMode)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DropdownMenu(
                    expanded = sortMenuOpen,
                    onDismissRequest = { sortMenuOpen = false },
                    containerColor = c.panel
                ) {
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(s.label(mode), color = if (mode == settings.sortMode) c.accentText else c.text) },
                            onClick = {
                                host.setSortMode(mode)
                                sortMenuOpen = false
                            }
                        )
                    }
                }
            }
        }

        if (selectMode) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = c.raised,
                border = BorderStroke(1.dp, c.line)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.selectedCount.format(selectedIds.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accentText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            VbTextButton(
                                text = "Tümü",
                                onClick = { selectedIds = filteredWords.map { it.id }.toSet() }
                            )
                            VbTextButton(
                                text = s.actionClear,
                                onClick = {
                                    selectedIds = emptySet()
                                    selectMode = false
                                }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VbTextButton(
                            text = "Tekrara al",
                            enabled = selectedIds.isNotEmpty(),
                            accent = true,
                            onClick = {
                                host.requeueWords(selectedIds)
                                selectedIds = emptySet()
                                selectMode = false
                            }
                        )
                        VbTextButton(
                            text = s.statusLearned,
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                host.markWordsLearned(selectedIds)
                                selectedIds = emptySet()
                                selectMode = false
                            }
                        )
                        VbTextButton(
                            text = s.statusPaused,
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                host.pauseWords(selectedIds)
                                selectedIds = emptySet()
                                selectMode = false
                            }
                        )
                        VbTextButton(
                            text = s.actionCreatePack,
                            enabled = selectedIds.isNotEmpty(),
                            accent = true,
                            onClick = { createPackOpen = true }
                        )
                        VbTextButton(
                            text = s.actionDelete,
                            enabled = selectedIds.isNotEmpty(),
                            destructive = true,
                            onClick = {
                                host.deleteWords(selectedIds)
                                selectedIds = emptySet()
                                selectMode = false
                            }
                        )
                    }
                }
            }
        }

        if (filteredWords.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Henüz eşleşen kelime yok.", style = MaterialTheme.typography.bodyMedium, color = c.dim)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredWords, key = { it.id }) { word ->
                    val isSelected = word.id in selectedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (selectMode) {
                                    selectedIds = if (isSelected) selectedIds - word.id else selectedIds + word.id
                                } else {
                                    editingWord = word
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) c.accent.copy(alpha = 0.12f) else c.panel,
                        border = BorderStroke(1.dp, if (isSelected) c.accent else c.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (selectMode) {
                                Icon(
                                    imageVector = if (isSelected) VbIcons.CheckBox else VbIcons.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (isSelected) c.accentText else c.dim
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = word.word,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VbStatus(status = word.status(now))
                                }
                                Text(
                                    text = word.turkish,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.dim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { host.speak(word.word) }, modifier = Modifier.size(34.dp)) {
                                Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingWord || editingWord != null) {
        WordEditorDialog(
            initial = editingWord,
            onDismiss = {
                creatingWord = false
                editingWord = null
            },
            onSave = { entry ->
                host.addOrUpdateWord(entry)
                creatingWord = false
                editingWord = null
            },
            onDelete = editingWord?.let { target ->
                {
                    host.deleteWords(listOf(target.id))
                    editingWord = null
                }
            }
        )
    }

    if (createPackOpen) {
        var packName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createPackOpen = false },
            containerColor = c.panel,
            title = { Text(s.actionCreatePack, color = c.text) },
            text = {
                OutlinedTextField(
                    value = packName,
                    onValueChange = { packName = it },
                    singleLine = true,
                    placeholder = { Text("Paket adı") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                VbPrimaryButton(
                    text = s.actionSave,
                    enabled = packName.isNotBlank(),
                    onClick = {
                        val chosen = allWords.filter { it.id in selectedIds }
                        host.createPackFromWords(packName.trim(), chosen)
                        selectedIds = emptySet()
                        selectMode = false
                        createPackOpen = false
                    }
                )
            },
            dismissButton = {
                VbTextButton(text = s.actionCancel, onClick = { createPackOpen = false })
            }
        )
    }
}

@Composable
private fun WordEditorDialog(
    initial: WordEntry?,
    onDismiss: () -> Unit,
    onSave: (WordEntry) -> Unit,
    onDelete: (() -> Unit)?
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var word by remember(initial) { mutableStateOf(initial?.word.orEmpty()) }
    var turkish by remember(initial) { mutableStateOf(initial?.turkish.orEmpty()) }
    var exampleEn by remember(initial) { mutableStateOf(initial?.exampleEn.orEmpty()) }
    var exampleTr by remember(initial) { mutableStateOf(initial?.exampleTr.orEmpty()) }
    var tags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.line,
        focusedTextColor = c.text,
        unfocusedTextColor = c.text
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (initial == null) "Kelime ekle" else "Kelimeyi düzenle", color = c.text)
                IconButton(onClick = onDismiss) {
                    Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("İngilizce") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = turkish, onValueChange = { turkish = it }, label = { Text("Türkçe") }, singleLine = false, maxLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = exampleEn, onValueChange = { exampleEn = it }, label = { Text("Örnek cümle") }, maxLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = exampleTr, onValueChange = { exampleTr = it }, label = { Text("Örnek anlamı") }, maxLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Etiketler") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Not") }, maxLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    VbTextButton(text = s.actionDelete, destructive = true, onClick = onDelete)
                }
                VbTextButton(text = s.actionCancel, onClick = onDismiss)
            }
        },
        confirmButton = {
            VbPrimaryButton(
                text = s.actionSave,
                enabled = word.isNotBlank() && turkish.isNotBlank(),
                onClick = {
                    val base = initial ?: WordEntry(word = word.trim(), turkish = turkish.trim())
                    onSave(
                        base.copy(
                            word = word.trim(),
                            turkish = turkish.trim(),
                            exampleEn = exampleEn.trim(),
                            exampleTr = exampleTr.trim(),
                            tags = tags.trim(),
                            note = note.trim()
                        )
                    )
                }
            )
        }
    )
}
