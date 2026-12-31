package com.vocabolt.desktop.ui.screens

import com.vocabolt.desktop.ui.components.VbIcons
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordListSplitter
import com.snapword.app.domain.classroom.ClassPack
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.PackPart
import com.snapword.app.domain.classroom.QrEcc
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.readAtMost
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.study.ExamPreset
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.screens.DailySessionController
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.DesktopTab
import com.vocabolt.desktop.ui.components.QrCodeBox
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbDialog
import com.vocabolt.desktop.ui.components.VbSearchField
import com.vocabolt.desktop.ui.components.VbStatus
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.components.decodeQrFromClipboard
import com.vocabolt.desktop.ui.components.decodeQrFromFile
import com.vocabolt.desktop.ui.components.qrMatrixToPng
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacksDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val settings by appState.prefs.settings.collectAsState()
    val summaries by remember { appState.packRepository.observePackSummaries() }.collectAsState(emptyList())

    var showAddChooser by remember { mutableStateOf(false) }
    var showPasteModal by remember { mutableStateOf(false) }
    var pasteTargetPackId by remember { mutableStateOf<Long?>(null) }
    var pasteText by remember { mutableStateOf("") }
    var previewName by remember { mutableStateOf("") }
    var previewTargetPackId by remember { mutableStateOf<Long?>(null) }
    var previewData by remember { mutableStateOf<PackImportPreview?>(null) }
    var splitterSuggestion by remember { mutableStateOf<List<String>?>(null) }
    var fillingGemini by remember { mutableStateOf(false) }
    var duplicateDialog by remember { mutableStateOf<Pair<Pack, VocaboltFile.PackFile>?>(null) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var catalogIndex by remember { mutableStateOf<PackCatalogIndex?>(appState.packCatalog.cachedIndex) }
    var catalogReloadTick by remember { mutableStateOf(0) }
    var downloadingPackId by remember { mutableStateOf<String?>(null) }
    var showQrImportDialog by remember { mutableStateOf(false) }
    var qrParts by remember { mutableStateOf<Map<Int, PackPart>>(emptyMap()) }
    var qrPasteInput by remember { mutableStateOf("") }
    var pendingClassPack by remember { mutableStateOf<ClassPack?>(null) }

    fun handleIncomingQrPart(raw: String) {
        val part = ClassQr.decodePart(raw.trim()) ?: ClassQr.plainTextPart(raw.trim())
        if (part == null) {
            appState.showToast(s.packsQrInvalidPart)
            return
        }
        val existingFirst = qrParts.values.firstOrNull()
        if (existingFirst != null && (existingFirst.id != part.id || existingFirst.total != part.total)) {
            appState.showToast(s.packsQrWrongPack)
            return
        }
        val next = qrParts + (part.index to part)
        qrParts = next
        val assembled = ClassQr.assemble(next.values)
        if (assembled != null) {
            showQrImportDialog = false
            qrParts = emptyMap()
            qrPasteInput = ""
            scope.launch {
                val lines = assembled.words.map { (w, m) -> PackLine(w, m) }
                val built = withContext(Dispatchers.IO) {
                    PackTextParser.buildPreview(lines) { appState.dictionary.lookup(it) }
                }
                pendingClassPack = assembled
                previewName = assembled.name
                previewTargetPackId = null
                splitterSuggestion = null
                previewData = built
            }
        } else {
            appState.showToast(s.packsQrPartRead.replace("{idx}", part.index.toString()).replace("{total}", part.total.toString()).replace("{have}", next.size.toString()))
        }
    }

    LaunchedEffect(showCatalogDialog, catalogReloadTick) {
        if (showCatalogDialog && catalogIndex == null && !catalogLoading) {
            catalogLoading = true
            catalogError = null
            runCatching { appState.packCatalog.fetchCatalog() }
                .onSuccess { catalogIndex = it }
                .onFailure { catalogError = it.message ?: s.packsCatalogFail }
            catalogLoading = false
        }
    }

    fun openPreview(name: String, raw: String, targetPackId: Long? = null, checkSplitter: Boolean = true) {
        scope.launch {
            val suggestion = if (checkSplitter) WordListSplitter.suggest(raw) else null
            val lines = PackTextParser.parse(raw)
            val built = withContext(Dispatchers.IO) {
                PackTextParser.buildPreview(lines) { appState.dictionary.lookup(it) }
            }
            previewName = name
            previewTargetPackId = targetPackId
            splitterSuggestion = suggestion
            previewData = built
        }
    }

    fun handleOpenedFile(file: File) {
        scope.launch {
            runCatching {
                val lower = file.name.lowercase()
                val isJsonOrVb = lower.endsWith(".vocabolt") || lower.endsWith(".json")
                val maxBytes = if (isJsonOrVb) BackupManager.MAX_BACKUP_BYTES else PackTextParser.MAX_FILE_BYTES
                val bytes = withContext(Dispatchers.IO) { file.readAtMost(maxBytes) }
                val decoded = withContext(Dispatchers.IO) { PackTextParser.decodePackBytes(bytes) }
                if (isJsonOrVb || decoded.trimStart().startsWith("{")) {
                    when (val parsed = BackupManager.parseVocaboltFile(decoded)) {
                        is VocaboltFile.PackFile -> {
                            val existing = appState.packRepository.findPackByName(parsed.name)
                            if (existing != null) {
                                duplicateDialog = existing to parsed
                            } else {
                                val built = withContext(Dispatchers.IO) {
                                    PackTextParser.buildPreview(parsed.words) { appState.dictionary.lookup(it) }
                                }
                                previewName = parsed.name
                                previewTargetPackId = null
                                splitterSuggestion = null
                                previewData = built
                                val truncTotal = parsed.truncatedFieldCount + built.truncatedFieldCount
                                if (truncTotal > 0) {
                                    appState.showToast(s.backupTruncatedNote.replace("{count}", truncTotal.toString()))
                                }
                            }
                        }
                        is VocaboltFile.NotebookFile -> {
                            val (stats, safety) = appState.backupService.importNotebookBackup(parsed.backup)
                            val note = if (safety != null) s.packsSafetyBackupNote else ""
                            val pCount = parsed.backup.packs.size
                            val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                            val truncSuffix = if (parsed.backup.truncatedFieldCount > 0) s.packsTruncatedNote.replace("{count}", parsed.backup.truncatedFieldCount.toString()) else ""
                            appState.showToast(s.packsImportedSummary.replace("{added}", stats.added.toString()).replace("{updated}", stats.updated.toString()).replace("{extra}", pSuffix + note + truncSuffix))
                        }
                    }
                } else {
                    val guessedName = file.name.substringBeforeLast('.').ifBlank { "Yeni Paket" }
                    openPreview(guessedName, decoded, targetPackId = pasteTargetPackId, checkSplitter = true)
                }
            }.onFailure {
                appState.showToast(it.message ?: s.packsFileOpenErr)
            }
        }
    }

    LaunchedEffect(appState.pendingCreatePackEntries) {
        val entries = appState.pendingCreatePackEntries ?: return@LaunchedEffect
        appState.pendingCreatePackEntries = null
        val lines = entries.map { PackLine(it.word, it.turkish, it.exampleEn, it.exampleTr) }
        val built = withContext(Dispatchers.IO) {
            PackTextParser.buildPreview(lines) { appState.dictionary.lookup(it) }
        }
        previewName = s.packsNotebookSelection
        previewTargetPackId = null
        splitterSuggestion = null
        previewData = built
    }

    LaunchedEffect(appState.pendingPackImportFile) {
        val pf = appState.pendingPackImportFile ?: return@LaunchedEffect
        appState.pendingPackImportFile = null
        val existing = appState.packRepository.findPackByName(pf.name)
        if (existing != null) {
            duplicateDialog = existing to pf
        } else {
            val built = withContext(Dispatchers.IO) {
                PackTextParser.buildPreview(pf.words) { appState.dictionary.lookup(it) }
            }
            previewName = pf.name
            previewTargetPackId = null
            splitterSuggestion = null
            previewData = built
        }
    }

    val activeSummary = summaries.firstOrNull { it.pack.id == appState.selectedPackId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        if (activeSummary == null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Paketler",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
                Spacer(Modifier.weight(1f))
                VbButton(s.classAddByQr, primary = false, onClick = {
                    qrParts = emptyMap()
                    qrPasteInput = ""
                    showQrImportDialog = true
                })
                if (PackCatalogClient.CATALOG_PUBLIC_KEY_HEX.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    VbButton(s.packsReadyDownload, primary = false, onClick = { showCatalogDialog = true })
                }
                Spacer(Modifier.width(8.dp))
                VbButton("Paket ekle", primary = true, onClick = {
                    pasteTargetPackId = null
                    showAddChooser = true
                })
            }

            if (summaries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            s.packsEmpty,
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.dim
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton(s.classAddByQr, primary = false, onClick = {
                                qrParts = emptyMap()
                                qrPasteInput = ""
                                showQrImportDialog = true
                            })
                            if (PackCatalogClient.CATALOG_PUBLIC_KEY_HEX.isNotBlank()) {
                                VbButton(s.packsReadyDownload, primary = false, onClick = { showCatalogDialog = true })
                            }
                            VbButton("Paket ekle", primary = true, onClick = {
                                pasteTargetPackId = null
                                showAddChooser = true
                            })
                        }
                    }
                }
            } else {
                val classSummaries = if (settings.teacherMode) summaries.filter { it.pack.classId.isNotBlank() } else emptyList()
                val regularSummaries = if (settings.teacherMode) summaries.filter { it.pack.classId.isBlank() } else summaries
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (classSummaries.isNotEmpty()) {
                        item(key = "my_classes_header") {
                            Text(
                                s.classSectionTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.accentText,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(classSummaries, key = { "cls_${it.pack.id}" }) { cs ->
                            DesktopPackSummaryCard(summary = cs, onClick = { appState.selectedPackId = cs.pack.id })
                        }
                        if (regularSummaries.isNotEmpty()) {
                            item(key = "regular_packs_header") {
                                Text(
                                    s.packsTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.text,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                    items(regularSummaries, key = { it.pack.id }) { itemSummary ->
                        DesktopPackSummaryCard(summary = itemSummary, onClick = { appState.selectedPackId = itemSummary.pack.id })
                    }
                }
            }
        } else {
            DesktopPackDetail(
                appState = appState,
                summary = activeSummary,
                teacherMode = settings.teacherMode,
                roundSize = settings.packRoundSize,
                onRoundSizeChange = { appState.prefs.setPackRoundSize(it) },
                onBack = { appState.selectedPackId = null },
                onAddWords = {
                    pasteTargetPackId = activeSummary.pack.id
                    showAddChooser = true
                },
                onShare = {
                    val safe = activeSummary.pack.name.replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_").ifBlank { "paket" }
                    pickSavePackFile("$safe.vocabolt")?.let { target ->
                        appState.launchAction("Paket kaydedilemedi.") {
                            val json = appState.packRepository.exportPackVocabolt(activeSummary.pack.id)
                            withContext(Dispatchers.IO) { target.writeText(json, Charsets.UTF_8) }
                            appState.showToast("Paket kaydedildi: ${target.name}")
                        }
                    }
                }
            )
        }
    }

    if (showAddChooser) {
        VbDialog(
            title = if (pasteTargetPackId == null) "Paket ekle" else "Kelime ekle",
            onDismiss = { showAddChooser = false },
            confirmText = "Kapat",
            onConfirm = { showAddChooser = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                VbButton(
                    text = s.packsOpenFileTypes,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        showAddChooser = false
                        pickOpenPackFile()?.let { handleOpenedFile(it) }
                    }
                )
                VbButton(
                    text = s.packsPaste,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        showAddChooser = false
                        pasteText = ""
                        showPasteModal = true
                    }
                )
            }
        }
    }

    if (showPasteModal) {
        VbDialog(
            title = if (pasteTargetPackId == null) s.packsPasteTitle else s.packsPasteIntoTitle,
            onDismiss = { showPasteModal = false },
            confirmText = s.actionPreview,
            onConfirm = {
                val raw = pasteText
                showPasteModal = false
                if (raw.isNotBlank()) {
                    openPreview("Yeni Paket", raw, targetPackId = pasteTargetPackId, checkSplitter = true)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(s.packsExampleFormatHint, style = MaterialTheme.typography.bodySmall, color = c.dim)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.raised)
                        .border(1.dp, c.line, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            PackTextParser.EXAMPLE_FORMAT,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton("Kopyala", accent = true, onClick = {
                            runCatching {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                    StringSelection(PackTextParser.EXAMPLE_FORMAT),
                                    null
                                )
                            }
                            appState.showToast(s.packsExampleCopied)
                        })
                    }
                }
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    placeholder = { Text("resistor = direnç\ncapacitor\ndiode") },
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }
        }
    }

    val currentPreview = previewData
    if (currentPreview != null) {
        VbDialog(
            title = if (previewTargetPackId == null) s.packsPreviewTitle else s.packsPreviewAddTitle,
            onDismiss = {
                if (!fillingGemini) {
                    previewData = null
                    pendingClassPack = null
                }
            },
            confirmText = if (previewTargetPackId == null) "Paketi kaydet" else "Pakete ekle",
            onConfirm = {
                if (fillingGemini) return@VbDialog
                val items = currentPreview.items
                val targetId = previewTargetPackId
                val name = previewName.ifBlank { "Yeni Paket" }
                val classPack = pendingClassPack
                previewData = null
                pendingClassPack = null
                appState.launchAction("Paket kaydedilemedi.") {
                    if (classPack != null && targetId == null) {
                        val newId = appState.packRepository.createClassPackFromQr(classPack.copy(name = name), items)
                        appState.selectedPackId = newId
                        appState.showToast(s.packsClassCreated.replace("{name}", name).replace("{count}", classPack.words.size.toString()))
                    } else if (targetId == null) {
                        val newId = appState.packRepository.createPackWithPreview(name, items)
                        appState.selectedPackId = newId
                        appState.showToast(s.packsCreatedToast.replace("{name}", name).replace("{count}", items.size.toString()))
                    } else {
                        val added = appState.packRepository.addWordsToPack(targetId, items)
                        appState.showToast("$added yeni kelime eklendi.")
                    }
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (previewTargetPackId == null) {
                    OutlinedTextField(
                        value = previewName,
                        onValueChange = { previewName = it },
                        label = { Text(s.packsNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val dupNote = if (currentPreview.duplicateCount > 0) ", ${currentPreview.duplicateCount} tekrar eden" else ""
                Text(
                    s.packsPreviewCounts.replace("{ready}", currentPreview.readyCount.toString()).replace("{missing}", currentPreview.missingCount.toString()).replace("{dup}", dupNote),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text
                )
                val sug = splitterSuggestion
                if (sug != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.raised)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(s.packsSplitQuestion.replace("{count}", sug.size.toString()), style = MaterialTheme.typography.bodySmall, color = c.text, modifier = Modifier.weight(1f))
                        VbTextButton(s.packsSplitYes, accent = true, onClick = {
                            splitterSuggestion = null
                            val lines = sug.map { PackLine(it, "") }
                            scope.launch {
                                previewData = withContext(Dispatchers.IO) {
                                    PackTextParser.buildPreview(lines) { appState.dictionary.lookup(it) }
                                }
                            }
                        })
                        VbTextButton(s.actionKeep, onClick = { splitterSuggestion = null })
                    }
                }
                if (currentPreview.missingCount > 0) {
                    if (settings.hasApiKey && settings.effectiveOnlineEnrichment) {
                        VbButton(
                            text = if (fillingGemini) "Dolduruluyor…" else "Eksikleri doldur (Gemini)",
                            primary = false,
                            enabled = !fillingGemini,
                            onClick = {
                                fillingGemini = true
                                scope.launch {
                                    runCatching {
                                        val allMissing = currentPreview.items.filter { it.meaning.isBlank() }.map { it.word }
                                        val missingWords = allMissing.filter { SensitiveText.find(it) == null }
                                        val skipped = allMissing.size - missingWords.size
                                        if (skipped > 0) {
                                            appState.showToast(s.packsSensitiveSkipped.replace("{count}", skipped.toString()))
                                        }
                                        if (missingWords.isEmpty()) emptyMap()
                                        else GeminiTranslator.translateBatch(missingWords, appState.prefs.getApiKey(), appState.prefs.getModel())
                                    }.onSuccess { map ->
                                        val updated = currentPreview.items.map { item ->
                                            if (item.meaning.isNotBlank()) item
                                            else map[item.wordKey]?.let { found ->
                                                item.copy(
                                                    meaning = found.meaning,
                                                    exampleSource = item.exampleSource.ifBlank { found.example },
                                                    exampleTarget = item.exampleTarget.ifBlank { found.exampleMeaning }
                                                )
                                            } ?: item
                                        }
                                        val missing = updated.count { it.meaning.isBlank() }
                                        previewData = currentPreview.copy(
                                            items = updated,
                                            readyCount = updated.size - missing,
                                            missingCount = missing
                                        )
                                    }.onFailure {
                                        appState.showToast(it.message ?: s.packsGeminiFail)
                                    }
                                    fillingGemini = false
                                }
                            }
                        )
                    } else {
                        VbTextButton(s.actionAddGeminiKey, accent = true, onClick = {
                            previewData = null
                            appState.selectedTab = DesktopTab.SETTINGS
                        })
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(currentPreview.items.take(100), key = { it.wordKey }) { item ->
                        DesktopPreviewRow(item = item) {
                            val next = currentPreview.items.filterNot { it.wordKey == item.wordKey }
                            val missing = next.count { it.meaning.isBlank() }
                            previewData = currentPreview.copy(
                                items = next,
                                readyCount = next.size - missing,
                                missingCount = missing
                            )
                        }
                    }
                }
            }
        }
    }

    val dup = duplicateDialog
    if (dup != null) {
        val (existingPack, incoming) = dup
        VbDialog(
            title = s.packsDuplicateTitle,
            onDismiss = { duplicateDialog = null },
            confirmText = s.packsDuplicateUpdate,
            onConfirm = {
                duplicateDialog = null
                appState.launchAction(s.packsUpdateFail) {
                    val (added, updated) = appState.packRepository.updatePackPreservingProgress(existingPack.id, incoming.words)
                    appState.selectedPackId = existingPack.id
                    appState.showToast(s.packsUpdatedToast.replace("{added}", added.toString()).replace("{updated}", updated.toString()))
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    s.packsDuplicateBody.replace("{name}", existingPack.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim
                )
                VbButton(s.packsDuplicateSeparate, primary = false, onClick = {
                    duplicateDialog = null
                    scope.launch {
                        val built = withContext(Dispatchers.IO) {
                            PackTextParser.buildPreview(incoming.words) { appState.dictionary.lookup(it) }
                        }
                        previewName = "${incoming.name} (2)"
                        previewTargetPackId = null
                        splitterSuggestion = null
                        previewData = built
                    }
                })
            }
        }
    }

    if (showCatalogDialog) {
        VbDialog(
            title = s.packsReadyTitle,
            onDismiss = { if (downloadingPackId == null) showCatalogDialog = false },
            confirmText = s.actionClose,
            onConfirm = { if (downloadingPackId == null) showCatalogDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(s.packsReadyNote, style = MaterialTheme.typography.bodySmall, color = c.dim)
                Text(s.packsOsymDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                when {
                    catalogLoading -> {
                        Text(s.packsLoadingCatalog, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                    catalogError != null -> {
                        Text(catalogError ?: "", style = MaterialTheme.typography.bodySmall, color = c.bad)
                        VbButton("Tekrar dene", primary = false, onClick = { catalogReloadTick++ })
                    }
                    catalogIndex != null -> {
                        val items = catalogIndex?.packs.orEmpty()
                        if (items.isEmpty()) {
                            Text(s.packsCatalogEmpty, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(items, key = { it.id }) { item ->
                                    val exists = summaries.any {
                                        SearchFold.normalizeKey(it.pack.name) == SearchFold.normalizeKey(item.name)
                                    }
                                    val busy = downloadingPackId == item.id
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(c.raised)
                                            .border(1.dp, c.line, RoundedCornerShape(8.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                                                Text("${item.wordCount} kelime", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                            }
                                            VbButton(
                                                text = if (busy) "…" else if (exists) s.packsUpdate else s.packsInstall,
                                                primary = !exists,
                                                enabled = downloadingPackId == null,
                                                onClick = {
                                                    downloadingPackId = item.id
                                                    scope.launch {
                                                        runCatching {
                                                            val lines = appState.packCatalog.downloadPackLines(item)
                                                            val existing = appState.packRepository.findPackByName(item.name)
                                                            if (existing != null) {
                                                                val (added, updated) = appState.packRepository.updatePackPreservingProgress(existing.id, lines)
                                                                appState.selectedPackId = existing.id
                                                                s.packsUpdatedToast.replace("{added}", added.toString()).replace("{updated}", updated.toString())
                                                            } else {
                                                                val built = withContext(Dispatchers.IO) {
                                                                    PackTextParser.buildPreview(lines) { appState.dictionary.lookup(it) }
                                                                }
                                                                val newId = appState.packRepository.createPackWithPreview(item.name, built.items)
                                                                appState.selectedPackId = newId
                                                                "\"${item.name}\" indirildi (${built.items.size} kelime)."
                                                            }
                                                        }.onSuccess { msg ->
                                                            appState.showToast(msg)
                                                            showCatalogDialog = false
                                                        }.onFailure { err ->
                                                            appState.showToast(err.message ?: "Paket indirilemedi.")
                                                        }
                                                        downloadingPackId = null
                                                    }
                                                }
                                            )
                                        }
                                        if (item.description.isNotBlank()) {
                                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                        }
                                        Text(
                                            item.disclaimer.ifBlank { s.packsOsymDisclaimer },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.dim
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrImportDialog) {
        val firstPart = qrParts.values.firstOrNull()
        val totalParts = firstPart?.total ?: 0
        val missingIndices = if (totalParts > 0) (1..totalParts).filter { it !in qrParts.keys } else emptyList()
        VbDialog(
            title = s.classAddByQr,
            onDismiss = { showQrImportDialog = false },
            confirmText = s.actionClose,
            onConfirm = { showQrImportDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (firstPart != null) {
                    Text(
                        s.packsQrProgress.replace("{name}", firstPart.name).replace("{have}", qrParts.size.toString()).replace("{total}", totalParts.toString()) +
                            if (missingIndices.isNotEmpty()) " (Eksik: ${missingIndices.joinToString(", ")})" else "",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accentText
                    )
                } else {
                    Text(
                        "${s.packsQrImportHint}\n${s.qrPlainHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.classScanImage, primary = true, onClick = {
                        pickOpenPackFile()?.let { file ->
                            scope.launch {
                                val decoded = withContext(Dispatchers.IO) { decodeQrFromFile(file) }
                                if (decoded != null) handleIncomingQrPart(decoded)
                                else appState.showToast(s.packsQrNotFound)
                            }
                        }
                    })
                    VbButton(s.classScanClipboard, primary = false, onClick = {
                        val decoded = decodeQrFromClipboard()
                        if (decoded != null) handleIncomingQrPart(decoded)
                        else appState.showToast(s.packsQrClipEmpty)
                    })
                }
                OutlinedTextField(
                    value = qrPasteInput,
                    onValueChange = { qrPasteInput = it },
                    label = { Text(s.classPasteQrText) },
                    placeholder = { Text("VBP1|...") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                VbButton(
                    text = s.packsQrAddPart,
                    primary = false,
                    enabled = qrPasteInput.isNotBlank(),
                    onClick = {
                        val text = qrPasteInput
                        qrPasteInput = ""
                        handleIncomingQrPart(text)
                    }
                )
            }
        }
    }
}

@Composable
private fun DesktopPreviewRow(item: PackPreviewItem, onRemove: () -> Unit) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(c.raised)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.word, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.text)
            Text(
                when {
                    item.meaning.isNotBlank() -> item.meaning
                    item.suspectJoined -> s.packsSuspectJoined
                    else -> s.packsMissingMeaning
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (item.meaning.isNotBlank()) c.dim else c.bad,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        VbTextButton(s.actionRemove, onClick = onRemove)
    }
}

@Composable
private fun DesktopPackSummaryCard(summary: PackSummary, onClick: () -> Unit) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val progress = if (summary.totalCount > 0) summary.learnedCount.toFloat() / summary.totalCount else 0f
    val plan = summary.examPlan
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(c.panel)
            .border(1.dp, c.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                summary.pack.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            if (summary.dueCount > 0) {
                Text(s.packsDueReady.replace("{count}", summary.dueCount.toString()), style = MaterialTheme.typography.labelMedium, color = c.accentText)
            }
        }
        Text(
            s.packsCardSummary.replace("{total}", summary.totalCount.toString()).replace("{studied}", summary.studiedCount.toString()).replace("{learned}", summary.learnedCount.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = c.dim
        )
        if (plan != null) {
            val daysText = s.examDaysLeft.replace("{days}", plan.daysLeft.toString())
            val todayText = s.examTodaySummary
                .replace("{new}", summary.newTodayCount.toString())
                .replace("{due}", summary.dueReviewsCount.toString())
            val suffix = if (plan.reviewOnly) " · ${s.examReviewPhase}" else ""
            Text(
                "$daysText · $todayText$suffix",
                style = MaterialTheme.typography.labelMedium,
                color = c.accentText
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = c.accent,
            trackColor = c.raised,
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopPackDetail(
    appState: DesktopAppState,
    summary: PackSummary,
    teacherMode: Boolean,
    roundSize: Int,
    onRoundSizeChange: (Int) -> Unit,
    onBack: () -> Unit,
    onAddWords: () -> Unit,
    onShare: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val words by remember(summary.pack.id) { appState.packRepository.observePackWords(summary.pack.id) }
        .collectAsState(emptyList())
    val isClassPack = summary.pack.classId.isNotBlank()
    val classResults by remember(summary.pack.classId) {
        if (isClassPack) appState.packRepository.observeClassResults(summary.pack.classId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(emptyList())

    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf(summary.pack.name) }
    var resetConfirm by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var examDialogOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(ExamPreset.YDS) }
    val todayDay = ExamPlanner.epochDayOf(nowMillis())
    var dateInput by remember { mutableStateOf("") }
    var avgSecPerAnswer by remember { mutableStateOf<Double?>(null) }

    var packQrDialogOpen by remember { mutableStateOf(false) }
    var packQrIndex by remember { mutableStateOf(0) }
    var studentResultDialogOpen by remember { mutableStateOf(false) }
    var studentNumberInput by remember { mutableStateOf("") }
    var collectResultsDialogOpen by remember { mutableStateOf(false) }
    var resultPasteInput by remember { mutableStateOf("") }
    var lastCollectedLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(examDialogOpen, summary.pack.id) {
        if (examDialogOpen) {
            avgSecPerAnswer = appState.packRepository.estimateUserSecondsPerAnswer(summary.pack.id)
        }
    }

    val filtered = remember(words, query) {
        val q = SearchFold.fold(query.trim())
        if (q.isEmpty()) words
        else words.filter { SearchFold.fold(it.word).contains(q) || SearchFold.fold(it.meaning).contains(q) }
    }
    val hasDueOrNew = summary.dueCount > 0 || summary.unseenCount > 0
    val plan = summary.examPlan

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(VbIcons.ArrowBack, contentDescription = "Geri", tint = c.text)
            }
            Text(
                summary.pack.name,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(VbIcons.MoreHoriz, contentDescription = s.actionMenu, tint = c.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(if (plan == null) s.examSetDate else s.examChangeDate) }, onClick = {
                        menuOpen = false
                        dateInput = if (summary.pack.examDay > todayDay) {
                            ExamPlanner.formatIsoDate(summary.pack.examDay)
                        } else {
                            ExamPlanner.formatIsoDate(todayDay + 90L)
                        }
                        examDialogOpen = true
                    })
                    if (!isClassPack && teacherMode) {
                        DropdownMenuItem(text = { Text(s.classMakeClassPack) }, onClick = {
                            menuOpen = false
                            if (words.size > ClassQr.MAX_WORDS || words.isEmpty()) {
                                appState.showToast(if (words.isEmpty()) s.packsDetailEmpty else s.classTooManyWords)
                            } else {
                                scope.launch {
                                    runCatching { appState.packRepository.enableClassModeOnPack(summary.pack.id) }
                                        .onSuccess { packQrIndex = 0; packQrDialogOpen = true }
                                        .onFailure { appState.showToast(it.message ?: s.packsClassCreateErr) }
                                }
                            }
                        })
                    }
                    if (isClassPack && teacherMode) {
                        DropdownMenuItem(text = { Text(s.classShowPackQr) }, onClick = {
                            menuOpen = false; packQrIndex = 0; packQrDialogOpen = true
                        })
                        DropdownMenuItem(text = { Text(s.classCollectResults) }, onClick = {
                            menuOpen = false; resultPasteInput = ""; lastCollectedLabel = null; collectResultsDialogOpen = true
                        })
                    }
                    DropdownMenuItem(text = { Text(s.packsRename) }, onClick = {
                        menuOpen = false; renameInput = summary.pack.name; renameOpen = true
                    })
                    if (!isClassPack) {
                        DropdownMenuItem(text = { Text(s.packsAddWords) }, onClick = {
                            menuOpen = false; onAddWords()
                        })
                    }
                    DropdownMenuItem(text = { Text(s.packsShare) }, onClick = {
                        menuOpen = false; onShare()
                    })
                    DropdownMenuItem(text = { Text(s.packsReset) }, onClick = {
                        menuOpen = false; resetConfirm = true
                    })
                    DropdownMenuItem(
                        text = { Text(if (isClassPack && teacherMode) s.classDelete else s.actionDelete, color = c.bad) },
                        onClick = { menuOpen = false; deleteConfirm = true }
                    )
                }
            }
        }

        if (isClassPack) {
            val classPack = remember(summary.pack, words) { ClassroomHelper.toClassPack(summary.pack, words) }
            val decodedResults = remember(classResults, classPack) {
                classResults.mapNotNull { ClassQr.decodeResult(it.payload, classPack) }
            }
            val report = remember(classPack, decodedResults) { ClassQr.report(classPack, decodedResults) }
            val stale = remember(summary.pack, classResults) {
                ClassroomHelper.isClassStale(summary.pack, classResults, nowMillis())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.raised)
                    .border(1.dp, c.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(s.classOrderLocked, style = MaterialTheme.typography.labelMedium, color = c.accentText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.classShowMyResult, primary = false, onClick = { studentResultDialogOpen = true })
                    if (teacherMode) {
                        VbButton(s.classShowPackQr, primary = false, onClick = {
                            packQrIndex = 0; packQrDialogOpen = true
                        })
                        VbButton(s.classCollectResults, primary = true, onClick = {
                            resultPasteInput = ""; lastCollectedLabel = null; collectResultsDialogOpen = true
                        })
                    }
                }
                if (teacherMode) {
                    Text(
                        s.packsClassReportLine.replace("{title}", s.classReportTitle).replace("{students}", report.students.toString()).replace("{avg}", report.averagePercent.toString()),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text
                    )
                    Text(s.classResultDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    if (report.hardest.isNotEmpty()) {
                        Text(
                            "${s.classHardestWords}: " + report.hardest.joinToString(", ") { "${it.first} (${it.second})" },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text
                        )
                        VbTextButton(s.classMakePackFromHardest, accent = true, onClick = {
                            val hardWords = ClassroomHelper.hardestPackWords(words, report)
                            if (hardWords.isNotEmpty()) {
                                scope.launch {
                                    val items = hardWords.map {
                                        PackPreviewItem(
                                            word = it.word,
                                            wordKey = it.wordKey,
                                            meaning = it.meaning,
                                            phonetic = it.phonetic,
                                            partOfSpeech = it.partOfSpeech,
                                            exampleSource = it.exampleSource,
                                            exampleTarget = it.exampleTarget
                                        )
                                    }
                                    val newId = appState.packRepository.createPackWithPreview("${summary.pack.name} — Zor kelimeler", items)
                                    appState.selectedPackId = newId
                                    appState.showToast(s.packsHardPackCreated.replace("{count}", items.size.toString()))
                                }
                            }
                        })
                    }
                    if (stale) {
                        Text(s.classStaleNotice, style = MaterialTheme.typography.bodySmall, color = c.bad)
                    }
                    VbTextButton(s.classDelete, destructive = true, onClick = { deleteConfirm = true })
                }
            }
        }

        if (plan != null) {
            val daysText = s.examDaysLeft.replace("{days}", plan.daysLeft.toString())
            val todayText = s.examTodaySummary
                .replace("{new}", summary.newTodayCount.toString())
                .replace("{due}", summary.dueReviewsCount.toString())
            val phaseSuffix = if (plan.reviewOnly) " · ${s.examReviewPhase}" else ""
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.raised)
                    .border(1.dp, c.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${ExamPlanner.formatDisplayDate(summary.pack.examDay)} · $daysText · $todayText$phaseSuffix",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accentText,
                        modifier = Modifier.weight(1f)
                    )
                    VbTextButton(s.examChangeDate, accent = true, onClick = {
                        dateInput = ExamPlanner.formatIsoDate(summary.pack.examDay)
                        examDialogOpen = true
                    })
                    VbTextButton(s.examClearDate, onClick = {
                        scope.launch { appState.packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
                LinearProgressIndicator(
                    progress = {
                        if (summary.totalCount > 0) (summary.studiedCount.toFloat() / summary.totalCount.toFloat()).coerceIn(0f, 1f) else 0f
                    },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                    color = c.accent,
                    trackColor = c.line
                )
                Text(
                    s.packsDetailSummary.replace("{studied}", summary.studiedCount.toString()).replace("{total}", summary.totalCount.toString()).replace("{learned}", summary.learnedCount.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                if (plan.wordsLeftOut > 0) {
                    Text(
                        s.examWordsLeftOut.replace("{count}", plan.wordsLeftOut.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.bad
                    )
                }
                if (summary.dueReviewsCount + summary.newTodayCount > ExamPlanner.SPLIT_LOAD_THRESHOLD) {
                    Text(
                        s.examSplitNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.packsDetailSummary.replace("{studied}", summary.studiedCount.toString()).replace("{total}", summary.totalCount.toString()).replace("{learned}", summary.learnedCount.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                Spacer(Modifier.weight(1f))
                VbTextButton(s.examSetDate, accent = true, onClick = {
                    dateInput = ExamPlanner.formatIsoDate(todayDay + 90L)
                    examDialogOpen = true
                })
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            listOf(10 to "10", 20 to "20", 30 to "30", 0 to s.packsAllRound).forEach { (value, label) ->
                VbChoicePill(text = label, selected = roundSize == value, onClick = { onRoundSizeChange(value) })
            }
            Spacer(Modifier.weight(1f))
            if (hasDueOrNew) {
                VbButton(s.packsStudyDaily, primary = true, onClick = {
                    appState.startPackSession(summary.pack.id, summary.pack.name, roundSize, practiceMode = false)
                })
            } else if (words.isNotEmpty()) {
                VbButton(s.actionPracticeAnyway, primary = false, onClick = {
                    appState.startPackSession(summary.pack.id, summary.pack.name, roundSize, practiceMode = true)
                })
            }
            if (words.isNotEmpty()) {
                VbButton(s.packsStudyAll, primary = false, onClick = {
                    appState.startPackSession(summary.pack.id, summary.pack.name, roundSize = DailySessionController.WHOLE_PACK, practiceMode = true)
                })
            }
            if (words.size in 1..ClassQr.MAX_WORDS) {
                VbButton(s.packsQrShare, primary = false, onClick = {
                    packQrIndex = 0
                    packQrDialogOpen = true
                })
            }
            if (words.size >= com.snapword.app.domain.study.PackExamEngine.MIN_WORDS) {
                var packExamOpen by remember(summary.pack.id) { mutableStateOf(false) }
                VbButton(s.packExamStart, primary = false, onClick = { packExamOpen = true })
                if (packExamOpen) {
                    PackExamDesktopDialog(
                        appState = appState,
                        packName = summary.pack.name,
                        words = words,
                        onDismiss = { packExamOpen = false }
                    )
                }
            }
        }

        if (selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.raised)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.packsSelectedCount.replace("{count}", selectedIds.size.toString()), color = c.text, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                VbButton("Deftere ekle", primary = true, onClick = {
                    val picked = words.filter { it.id in selectedIds }
                    selectedIds = emptySet()
                    appState.launchAction("Deftere eklenemedi.") {
                        val added = appState.packRepository.copyWordsToNotebook(picked, appState.repository)
                        appState.showToast("$added kelime deftere eklendi.")
                    }
                })
                VbTextButton("Temizle", onClick = { selectedIds = emptySet() })
            }
        }

        VbSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Pakette ara…",
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filtered, key = { it.id }) { pw ->
                val checked = pw.id in selectedIds
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pw.word, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(
                                pw.meaning.ifBlank { "Anlam yok" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pw.meaning.isNotBlank()) c.dim else c.bad,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        VbStatus(pw.status())
                    }
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                }
            }
        }
    }

    if (renameOpen) {
        VbDialog(
            title = s.packsRenameTitle,
            onDismiss = { renameOpen = false },
            confirmText = "Kaydet",
            onConfirm = {
                renameOpen = false
                appState.launchAction(s.packsRenameErr) {
                    appState.packRepository.renamePack(summary.pack.id, renameInput)
                }
            }
        ) {
            OutlinedTextField(
                value = renameInput,
                onValueChange = { renameInput = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (resetConfirm) {
        VbDialog(
            title = s.packsReset,
            onDismiss = { resetConfirm = false },
            confirmText = s.actionReset,
            destructive = true,
            onConfirm = {
                resetConfirm = false
                appState.launchAction(s.packsResetErr) {
                    appState.packRepository.resetProgress(summary.pack.id)
                    appState.showToast(s.packsResetDone)
                }
            }
        ) {
            Text(s.packsResetBody, color = c.dim)
        }
    }

    if (deleteConfirm) {
        VbDialog(
            title = "Paketi sil",
            onDismiss = { deleteConfirm = false },
            confirmText = "Sil",
            destructive = true,
            onConfirm = {
                deleteConfirm = false
                onBack()
                appState.launchAction("Silinemedi.") {
                    appState.packRepository.deletePack(summary.pack.id)
                    appState.showToast("Paket silindi.")
                }
            }
        ) {
            Text(s.packsDeleteBody.replace("{name}", summary.pack.name), color = c.dim)
        }
    }

    if (examDialogOpen) {
        var dailyChoice by remember(summary.pack.id) { mutableStateOf(summary.pack.dailyNew) }
        val parsedDay = ExamPlanner.parseIsoDateEpochDay(dateInput)
        val validDay = parsedDay != null && parsedDay > todayDay
        val previewPlan = if (validDay) {
            ExamPlanner.plan(summary.unseenCount, todayDay, parsedDay!!, chosenPerDay = dailyChoice)
        } else null
        val load = if (previewPlan != null) {
            ExamPlanner.estimateLoad(summary.unseenCount, summary.dueReviewsCount, previewPlan, avgSecPerAnswer)
        } else null
        val suggestedDates = if (selectedPreset != ExamPreset.CUSTOM) {
            appState.packCatalog.cachedIndex?.examDates
                ?.filter { it.exam.equals(selectedPreset.key, ignoreCase = true) }
                .orEmpty()
        } else emptyList()

        VbDialog(
            title = if (plan == null) s.examSetDate else s.examChangeDate,
            onDismiss = { examDialogOpen = false },
            confirmText = s.actionSave,
            onConfirm = {
                if (!validDay) {
                    appState.showToast(s.examInvalidDate)
                    return@VbDialog
                }
                val chosenDay = parsedDay!!
                examDialogOpen = false
                appState.launchAction(s.packsExamSaveErr) {
                    appState.packRepository.setPackExamDate(summary.pack.id, chosenDay)
                    appState.packRepository.setPackDailyNew(summary.pack.id, dailyChoice)
                    appState.showToast(s.packsExamSaved)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamPreset.entries.forEach { preset ->
                        VbChoicePill(
                            text = preset.label,
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset }
                        )
                    }
                }
                if (suggestedDates.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedDates.forEach { ed ->
                            VbChoicePill(
                                text = "${ed.label} (${ed.date})",
                                selected = dateInput.trim() == ed.date,
                                onClick = { dateInput = ed.date }
                            )
                        }
                    }
                    Text(s.examOsymCheck, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30L, 60L, 90L, 180L).forEach { offset ->
                        val iso = ExamPlanner.formatIsoDate(todayDay + offset)
                        VbChoicePill(
                            text = "+${offset}g",
                            selected = dateInput.trim() == iso,
                            onClick = { dateInput = iso }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text(s.examDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(s.packDailyTitle, style = MaterialTheme.typography.labelLarge, color = c.text)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 5, 10, 15, 20, 30, 40).forEach { n ->
                        VbChoicePill(
                            text = if (n == 0) s.packDailyAuto else n.toString(),
                            selected = dailyChoice == n,
                            onClick = { dailyChoice = n }
                        )
                    }
                }
                if (validDay && load != null) {
                    val previewText = s.examLoadPreview
                        .replace("{new}", load.newPerDay.toString())
                        .replace("{answers}", load.estimatedAnswers.toString())
                        .replace("{min}", load.minMinutes.toString())
                        .replace("{max}", load.maxMinutes.toString())
                    Text(previewText, style = MaterialTheme.typography.bodySmall, color = c.text)
                    if (load.wordsLeftOut > 0) {
                        Text(
                            s.examWordsLeftOut.replace("{count}", load.wordsLeftOut.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.bad
                        )
                    }
                    if (load.shouldSplit) {
                        Text(s.examSplitNotice, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    }
                } else {
                    Text(s.examInvalidDate, style = MaterialTheme.typography.bodySmall, color = c.bad)
                }
                if (plan != null) {
                    VbTextButton(s.examClearDate, onClick = {
                        examDialogOpen = false
                        scope.launch { appState.packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
            }
        }
    }

    if (packQrDialogOpen && words.isNotEmpty() && words.size <= ClassQr.MAX_WORDS) {
        val orderedPairs = remember(words) {
            words.sortedWith(compareBy<com.snapword.app.domain.PackWord> { it.position }.thenBy { it.id })
                .map { it.word to it.meaning }
        }
        val parts = remember(summary.pack.name, orderedPairs) { ClassQr.encodePack(summary.pack.name, orderedPairs) }
        val safeIdx = packQrIndex.coerceIn(0, parts.lastIndex)
        val currentText = parts[safeIdx]
        val matrix = remember(currentText) { QrEncoder.encode(currentText, QrEcc.LOW) }

        VbDialog(
            title = "${s.classShowPackQr} (${safeIdx + 1} / ${parts.size})",
            onDismiss = { packQrDialogOpen = false },
            confirmText = s.actionClose,
            onConfirm = { packQrDialogOpen = false }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.72f))
                Text(
                    s.packsQrMeta.replace("{idx}", (safeIdx + 1).toString()).replace("{total}", parts.size.toString()).replace("{words}", orderedPairs.size.toString()).replace("{bytes}", currentText.encodeToByteArray().size.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.actionPrevious, primary = false, enabled = safeIdx > 0, onClick = { packQrIndex = safeIdx - 1 })
                    VbButton("Sonraki", primary = true, enabled = safeIdx < parts.lastIndex, onClick = { packQrIndex = safeIdx + 1 })
                    VbButton("PNG kaydet", primary = false, onClick = {
                        val safe = summary.pack.name.replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_").ifBlank { "sinif" }
                        pickSavePackFile("${safe}_qr_${safeIdx + 1}.png")?.let { target ->
                            scope.launch {
                                runCatching {
                                    val png = withContext(Dispatchers.Default) { qrMatrixToPng(matrix, modulePx = 8) }
                                    withContext(Dispatchers.IO) { target.writeBytes(png) }
                                }.onSuccess { appState.showToast("QR kaydedildi: ${target.name}") }
                                    .onFailure { appState.showToast("QR kaydedilemedi.") }
                            }
                        }
                    })
                    VbTextButton(s.actionCopy, accent = true, onClick = {
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(currentText), null)
                        }
                        appState.showToast(s.packsQrCopied)
                    })
                }
            }
        }
    }

    if (studentResultDialogOpen) {
        val orderedWords = remember(words) {
            words.sortedWith(compareBy<com.snapword.app.domain.PackWord> { it.position }.thenBy { it.id })
        }
        val cleanNum = studentNumberInput.filter(Char::isDigit).take(4)
        val result = remember(summary.pack.classId, cleanNum, orderedWords) {
            ClassroomHelper.buildStudentResult(summary.pack.classId, cleanNum, orderedWords)
        }
        val resultText = remember(result) { ClassQr.encodeResult(result) }
        val hardNames = remember(result.hard, orderedWords) {
            result.hard.mapNotNull { orderedWords.getOrNull(it)?.word }
        }
        VbDialog(
            title = s.classShowMyResult,
            onDismiss = { studentResultDialogOpen = false },
            confirmText = s.actionClose,
            onConfirm = { studentResultDialogOpen = false }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = studentNumberInput,
                    onValueChange = { studentNumberInput = it.filter(Char::isDigit).take(4) },
                    label = { Text(s.classStudentNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    s.packsResultShareBody.replace("{num}", cleanNum.ifEmpty { "-" }).replace("{studied}", result.studied.toString()).replace("{total}", orderedWords.size.toString()).replace("{learned}", result.learned.toString()).replace("{correct}", result.correct.toString()).replace("{wrong}", result.wrong.toString()) + "${s.classHardestWords}: ${if (hardNames.isEmpty()) "-" else hardNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                    modifier = Modifier.fillMaxWidth()
                )
                if (cleanNum.isNotEmpty()) {
                    val matrix = remember(resultText) { QrEncoder.encode(resultText, QrEcc.LOW) }
                    QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.58f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbButton("PNG kaydet", primary = false, onClick = {
                            pickSavePackFile("sonuc_$cleanNum.png")?.let { target ->
                                scope.launch {
                                    runCatching {
                                        val png = withContext(Dispatchers.Default) { qrMatrixToPng(matrix, modulePx = 8) }
                                        withContext(Dispatchers.IO) { target.writeBytes(png) }
                                    }.onSuccess { appState.showToast(s.packsQrSaved) }
                                }
                            }
                        })
                        VbTextButton(s.actionCopy, accent = true, onClick = {
                            runCatching {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(resultText), null)
                            }
                            appState.showToast(s.packsResultCopied)
                        })
                    }
                }
            }
        }
    }

    if (collectResultsDialogOpen) {
        val handleResultRaw: suspend (String) -> Unit = { raw ->
            val saved = appState.packRepository.saveScannedStudentResult(summary.pack.id, raw)
            if (saved != null) {
                val count = appState.packRepository.getClassResultsOnce(summary.pack.classId).size
                val msg = "No ${saved.number} kaydedildi (Toplam $count)"
                lastCollectedLabel = msg
                appState.showToast(msg)
            } else {
                appState.showToast(s.packsQrInvalidResult)
            }
        }
        VbDialog(
            title = s.classCollectResults,
            onDismiss = { collectResultsDialogOpen = false },
            confirmText = s.actionClose,
            onConfirm = { collectResultsDialogOpen = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(s.packsResultsScannedCount.replace("{count}", classResults.size.toString()), style = MaterialTheme.typography.bodyMedium, color = c.text)
                lastCollectedLabel?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                Text(s.classResultDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.classScanImage, primary = true, onClick = {
                        pickOpenPackFile()?.let { file ->
                            scope.launch {
                                val decoded = withContext(Dispatchers.IO) { decodeQrFromFile(file) }
                                if (decoded != null) handleResultRaw(decoded)
                                else appState.showToast(s.packsQrNotFound)
                            }
                        }
                    })
                    VbButton(s.classScanClipboard, primary = false, onClick = {
                        val decoded = decodeQrFromClipboard()
                        if (decoded != null) scope.launch { handleResultRaw(decoded) }
                        else appState.showToast(s.packsQrResultClipEmpty)
                    })
                }
                OutlinedTextField(
                    value = resultPasteInput,
                    onValueChange = { resultPasteInput = it },
                    label = { Text(s.classPasteQrText) },
                    placeholder = { Text("VBR1|...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                VbButton(
                    text = "Sonucu ekle",
                    primary = false,
                    enabled = resultPasteInput.isNotBlank(),
                    onClick = {
                        val text = resultPasteInput
                        resultPasteInput = ""
                        scope.launch { handleResultRaw(text) }
                    }
                )
            }
        }
    }
}

private fun pickOpenPackFile(
    title: String = com.snapword.app.i18n.stringsFor(com.snapword.app.domain.AppLanguage.SYSTEM).packsOpenFileTypes
): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val name = dialog.file ?: return null
    return File(dir, name)
}

private fun pickSavePackFile(defaultName: String): File? {
    val dialog = FileDialog(null as Frame?, "Paketi kaydet", FileDialog.SAVE)
    dialog.file = defaultName
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val name = dialog.file ?: return null
    return File(dir, name)
}
