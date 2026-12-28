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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordListSplitter
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbBanner
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSearchField
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbStatus
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.launch

@Composable
fun PacksScreen(
    host: VocaIosHost,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val summaries by host.packSummaries.collectAsState()
    val pendingFile by host.pendingPackFile.collectAsState()

    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var importOpen by remember { mutableStateOf(false) }
    var importTargetPackId by remember { mutableStateOf<Long?>(null) }
    var importInitialName by remember { mutableStateOf("") }
    var importInitialText by remember { mutableStateOf("") }

    LaunchedEffect(pendingFile) {
        val pf = pendingFile ?: return@LaunchedEffect
        importTargetPackId = null
        importInitialName = pf.name
        importInitialText = pf.words.joinToString("\n") { line ->
            val parts = listOf(line.word, line.meaning, line.example, line.exampleMeaning)
            when {
                line.exampleMeaning.isNotBlank() -> parts.joinToString("\t")
                line.example.isNotBlank() -> parts.take(3).joinToString("\t")
                line.meaning.isNotBlank() -> "${line.word} = ${line.meaning}"
                else -> line.word
            }
        }
        importOpen = true
        host.consumePendingPackFile()
    }

    LaunchedEffect(summaries) {
        if (selectedPackId != null && summaries.none { it.pack.id == selectedPackId }) {
            selectedPackId = null
        }
    }

    val selectedSummary = summaries.firstOrNull { it.pack.id == selectedPackId }

    if (isWide) {
        Row(modifier = modifier.fillMaxSize()) {
            PackListPane(
                summaries = summaries,
                selectedPackId = selectedPackId,
                onSelectPack = { selectedPackId = it },
                onAddPack = {
                    importTargetPackId = null
                    importInitialName = ""
                    importInitialText = ""
                    importOpen = true
                },
                onOpenFile = { host.pickImportFile() },
                modifier = Modifier.weight(0.42f)
            )
            Box(modifier = Modifier.width(1.dp).fillMaxSize().background(VocaTheme.colors.line))
            if (selectedSummary != null) {
                PackDetailPane(
                    summary = selectedSummary,
                    host = host,
                    showBack = false,
                    onBack = { selectedPackId = null },
                    onAddWords = {
                        importTargetPackId = selectedSummary.pack.id
                        importInitialName = selectedSummary.pack.name
                        importInitialText = ""
                        importOpen = true
                    },
                    modifier = Modifier.weight(0.58f)
                )
            } else {
                Box(modifier = Modifier.weight(0.58f).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(VocaTheme.strings.packsEmpty, style = MaterialTheme.typography.bodyMedium, color = VocaTheme.colors.dim)
                }
            }
        }
    } else {
        if (selectedSummary != null) {
            PackDetailPane(
                summary = selectedSummary,
                host = host,
                showBack = true,
                onBack = { selectedPackId = null },
                onAddWords = {
                    importTargetPackId = selectedSummary.pack.id
                    importInitialName = selectedSummary.pack.name
                    importInitialText = ""
                    importOpen = true
                },
                modifier = modifier.fillMaxSize()
            )
        } else {
            PackListPane(
                summaries = summaries,
                selectedPackId = null,
                onSelectPack = { selectedPackId = it },
                onAddPack = {
                    importTargetPackId = null
                    importInitialName = ""
                    importInitialText = ""
                    importOpen = true
                },
                onOpenFile = { host.pickImportFile() },
                modifier = modifier.fillMaxSize()
            )
        }
    }

    if (importOpen) {
        PackImportDialog(
            host = host,
            targetPackId = importTargetPackId,
            initialName = importInitialName,
            initialText = importInitialText,
            onDismiss = { importOpen = false }
        )
    }
}

@Composable
private fun PackListPane(
    summaries: List<PackSummary>,
    selectedPackId: Long?,
    onSelectPack: (Long) -> Unit,
    onAddPack: () -> Unit,
    onOpenFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VbPrimaryButton(text = s.packsAdd, onClick = onAddPack, modifier = Modifier.weight(1f))
            VbSecondaryButton(text = s.actionOpenFile, onClick = onOpenFile)
        }

        if (summaries.isEmpty()) {
            VbSectionCard {
                Text(s.packsEmpty, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                VbPrimaryButton(text = s.packsAdd, onClick = onAddPack, modifier = Modifier.fillMaxWidth())
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(summaries, key = { it.pack.id }) { summary ->
                    val selected = summary.pack.id == selectedPackId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPack(summary.pack.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) c.accent.copy(alpha = 0.12f) else c.panel,
                        border = BorderStroke(1.dp, if (selected) c.accent else c.line)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = summary.pack.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${summary.totalCount} kelime, ${summary.studiedCount} çalışıldı, ${summary.learnedCount} öğrenildi",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dim
                            )
                            val prog = if (summary.totalCount > 0) summary.learnedCount.toFloat() / summary.totalCount.toFloat() else 0f
                            LinearProgressIndicator(
                                progress = { prog.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                color = c.accent,
                                trackColor = c.line
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackDetailPane(
    summary: PackSummary,
    host: VocaIosHost,
    showBack: Boolean,
    onBack: () -> Unit,
    onAddWords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by host.settings.collectAsState()
    val words by remember(summary.pack.id) { host.observePackWords(summary.pack.id) }.collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val now = nowMillis()

    val filtered = remember(words, search) {
        val q = SearchFold.fold(search.trim())
        if (q.isEmpty()) words else words.filter {
            SearchFold.buildSearchNorm(it.word, it.meaning, "", "", "").contains(q)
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.actionBack, tint = c.text)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.pack.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.totalCount} · ${summary.dueCount} tekrar · ${summary.unseenCount} yeni",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = c.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = c.panel) {
                    DropdownMenuItem(text = { Text(s.packsRename, color = c.text) }, onClick = { menuOpen = false; renameOpen = true })
                    DropdownMenuItem(text = { Text(s.packsAddWords, color = c.text) }, onClick = { menuOpen = false; onAddWords() })
                    DropdownMenuItem(text = { Text(s.packsShare, color = c.text) }, onClick = { menuOpen = false; host.sharePack(summary.pack.id) })
                    DropdownMenuItem(text = { Text(s.packsReset, color = c.text) }, onClick = { menuOpen = false; host.resetPackProgress(summary.pack.id) })
                    DropdownMenuItem(text = { Text(s.actionDelete, color = c.bad) }, onClick = { menuOpen = false; deleteConfirm = true })
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(10 to "10", 20 to "20", 0 to s.packsAllRound).forEach { (size, label) ->
                VbChoicePill(
                    text = label,
                    selected = settings.packRoundSize == size,
                    onClick = { host.setPackRoundSize(size) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val hasWork = summary.dueCount + summary.unseenCount > 0
            VbPrimaryButton(
                text = if (hasWork) s.actionStartStudy else s.actionPracticeAnyway,
                enabled = summary.totalCount > 0,
                onClick = {
                    host.startPackSession(
                        packId = summary.pack.id,
                        packName = summary.pack.name,
                        roundSize = settings.packRoundSize,
                        practiceMode = !hasWork
                    )
                },
                modifier = Modifier.weight(1f)
            )
            if (hasWork && summary.totalCount > 0) {
                VbSecondaryButton(
                    text = s.actionPracticeAnyway,
                    onClick = {
                        host.startPackSession(
                            packId = summary.pack.id,
                            packName = summary.pack.name,
                            roundSize = settings.packRoundSize,
                            practiceMode = true
                        )
                    }
                )
            }
        }

        VbSearchField(
            value = search,
            onValueChange = { search = it },
            placeholder = s.packsSearchPlaceholder
        )

        if (selectedIds.isNotEmpty()) {
            VbBanner(
                text = s.selectedCount.format(selectedIds.size),
                dotColor = c.accent,
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        VbTextButton(
                            text = s.actionAddToNotebook,
                            accent = true,
                            onClick = {
                                val chosen = words.filter { it.id in selectedIds }
                                host.copyPackToNotebook(chosen)
                                selectedIds = emptySet()
                            }
                        )
                        VbTextButton(text = s.actionClear, onClick = { selectedIds = emptySet() })
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { pw ->
                val checked = pw.id in selectedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (checked) c.accent.copy(alpha = 0.12f) else c.panel,
                    border = BorderStroke(1.dp, if (checked) c.accent else c.line)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (checked) c.accentText else c.dim,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(pw.word, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                VbStatus(status = pw.status(now))
                            }
                            Text(
                                text = pw.meaning.ifBlank { s.packsMissingMeaning },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pw.meaning.isBlank()) c.bad else c.dim,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { host.speak(pw.word) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (renameOpen) {
        var name by remember { mutableStateOf(summary.pack.name) }
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            containerColor = c.panel,
            title = { Text(s.packsRename, color = c.text) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    )
                )
            },
            confirmButton = {
                VbPrimaryButton(
                    text = s.actionSave,
                    enabled = name.isNotBlank(),
                    onClick = {
                        host.renamePack(summary.pack.id, name.trim())
                        renameOpen = false
                    }
                )
            },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { renameOpen = false }) }
        )
    }

    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            containerColor = c.panel,
            title = { Text(s.actionDelete, color = c.text) },
            text = { Text("\"${summary.pack.name}\" silinsin mi?", color = c.dim) },
            confirmButton = {
                VbTextButton(
                    text = s.actionDelete,
                    destructive = true,
                    onClick = {
                        host.deletePack(summary.pack.id)
                        deleteConfirm = false
                        onBack()
                    }
                )
            },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { deleteConfirm = false }) }
        )
    }
}

@Composable
private fun PackImportDialog(
    host: VocaIosHost,
    targetPackId: Long?,
    initialName: String,
    initialText: String,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by host.settings.collectAsState()
    val scope = rememberCoroutineScope()

    var name by remember(initialName) { mutableStateOf(initialName) }
    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var preview by remember { mutableStateOf<PackImportPreview?>(null) }
    var splitDismissed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var fillingGemini by remember { mutableStateOf(false) }

    val splitSuggestion = remember(rawText, splitDismissed) {
        if (splitDismissed) null else WordListSplitter.suggest(rawText)
    }

    fun runPreview(text: String) {
        busy = true
        scope.launch {
            preview = host.buildPackPreview(text)
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (targetPackId == null) s.packsAdd else s.packsAddWords, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = s.actionClose, tint = c.dim)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (preview == null) {
                    if (targetPackId == null) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Paket adı") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.accent,
                                unfocusedBorderColor = c.line,
                                focusedTextColor = c.text,
                                unfocusedTextColor = c.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbSecondaryButton(
                            text = s.actionOpenFile,
                            onClick = {
                                host.pickPackFileForPreview { fileName, text ->
                                    if (name.isBlank()) name = fileName.substringBeforeLast('.')
                                    rawText = text
                                    splitDismissed = false
                                }
                            }
                        )
                        VbTextButton(
                            text = s.actionCopy,
                            onClick = {
                                host.copyToClipboard(PackTextParser.EXAMPLE_FORMAT)
                                host.showToast("Örnek biçim kopyalandı.")
                            }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.raised)
                            .border(1.dp, c.line, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = PackTextParser.EXAMPLE_FORMAT,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = c.dim
                        )
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = {
                            rawText = it
                            splitDismissed = false
                        },
                        placeholder = { Text(s.packsPaste) },
                        minLines = 5,
                        maxLines = 10,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.accent,
                            unfocusedBorderColor = c.line,
                            focusedTextColor = c.text,
                            unfocusedTextColor = c.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (busy) {
                        CircularProgressIndicator(color = c.accent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else {
                    val pv = preview!!
                    if (splitSuggestion != null) {
                        VbBanner(
                            text = "Bunlar ${splitSuggestion.size} ayrı kelime mi?",
                            dotColor = c.accent,
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VbTextButton(
                                        text = "Evet, ayır",
                                        accent = true,
                                        onClick = {
                                            val separated = splitSuggestion.joinToString("\n")
                                            rawText = separated
                                            splitDismissed = true
                                            runPreview(separated)
                                        }
                                    )
                                    VbTextButton(text = "Kalsın", onClick = { splitDismissed = true })
                                }
                            }
                        )
                    }

                    Text(
                        text = "${pv.readyCount} hazır · ${pv.missingCount} anlam eksik · ${pv.duplicateCount} tekrar" +
                            if (pv.truncatedCount > 0) " · ${pv.truncatedCount} sınır dışı" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accentText
                    )

                    if (pv.missingCount > 0 && settings.hasApiKey) {
                        VbSecondaryButton(
                            text = if (fillingGemini) "Dolduruluyor…" else "Eksikleri doldur (Gemini)",
                            enabled = !fillingGemini,
                            onClick = {
                                fillingGemini = true
                                scope.launch {
                                    val missingWords = pv.items.filter { it.meaning.isBlank() }.map { it.word }
                                    val res = host.fillMissingWithGemini(missingWords)
                                    res.onSuccess { map ->
                                        val updatedItems = pv.items.map { item ->
                                            if (item.userProvidedMeaning || item.meaning.isNotBlank()) item
                                            else {
                                                val hit = map[item.wordKey]
                                                if (hit != null && hit.meaning.isNotBlank()) {
                                                    item.copy(
                                                        meaning = hit.meaning,
                                                        exampleSource = item.exampleSource.ifBlank { hit.example },
                                                        exampleTarget = item.exampleTarget.ifBlank { hit.exampleMeaning }
                                                    )
                                                } else item
                                            }
                                        }
                                        val miss = updatedItems.count { it.meaning.isBlank() }
                                        preview = pv.copy(items = updatedItems, readyCount = updatedItems.size - miss, missingCount = miss)
                                    }.onFailure { err ->
                                        host.showToast(err.message ?: "Gemini doldurma başarısız.")
                                    }
                                    fillingGemini = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = c.line)
                    pv.items.take(80).forEachIndexed { idx, item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.raised)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.word, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        val nextItems = pv.items.toMutableList().also { it.removeAt(idx) }
                                        val miss = nextItems.count { it.meaning.isBlank() }
                                        preview = pv.copy(items = nextItems, readyCount = nextItems.size - miss, missingCount = miss)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = s.actionDelete, tint = c.dim, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = item.meaning.ifBlank { s.packsMissingMeaning },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.meaning.isBlank()) c.bad else c.dim
                            )
                            if (item.suspectJoined) {
                                Text(s.packsSuspectJoined, style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                    if (pv.items.size > 80) {
                        Text("+${pv.items.size - 80} kelime daha", style = MaterialTheme.typography.bodySmall, color = c.dim)
                    }
                }
            }
        },
        confirmButton = {
            if (preview == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbTextButton(text = s.actionCancel, onClick = onDismiss)
                    VbPrimaryButton(
                        text = "Önizle",
                        enabled = rawText.isNotBlank() && !busy,
                        onClick = { runPreview(rawText) }
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbSecondaryButton(text = s.actionBack, onClick = { preview = null })
                    VbPrimaryButton(
                        text = s.actionSave,
                        enabled = preview!!.items.isNotEmpty() && !busy && !fillingGemini,
                        onClick = {
                            busy = true
                            scope.launch {
                                host.savePackFromPreview(
                                    name = name.trim().ifEmpty { "Yeni Paket" },
                                    preview = preview!!,
                                    targetPackId = targetPackId
                                )
                                busy = false
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    )
}
