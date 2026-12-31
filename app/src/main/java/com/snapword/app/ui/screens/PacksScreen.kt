package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.data.local.AndroidSafetyBackup
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.CatalogExamDate
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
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
import com.snapword.app.ui.components.AndroidQrScanner
import com.snapword.app.ui.components.QrCodeBox
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbDialog
import com.snapword.app.ui.components.VbSearchField
import com.snapword.app.ui.components.VbStatus
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacksScreen(
    packRepository: PackRepository,
    wordRepository: WordRepository,
    offlineDictionary: OfflineDictionary,
    packCatalog: PackCatalogClient,
    prefs: PrefsStore,
    pendingCreateEntries: List<WordEntry>?,
    onConsumeCreateEntries: () -> Unit,
    pendingPackFile: VocaboltFile.PackFile?,
    onConsumePendingPackFile: () -> Unit,
    onStartPackStudy: (packId: Long, packName: String, roundSize: Int, practiceMode: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by prefs.settings.collectAsStateWithLifecycle()
    val summaries by remember { packRepository.observePackSummaries() }.collectAsStateWithLifecycle(emptyList())

    var openPackId by remember { mutableStateOf<Long?>(null) }
    var showAddChooser by remember { mutableStateOf(false) }
    var showPasteModal by remember { mutableStateOf(false) }
    var pasteTargetPackId by remember { mutableStateOf<Long?>(null) }
    var pasteText by remember { mutableStateOf("") }
    var previewName by remember { mutableStateOf("") }
    var previewTargetPackId by remember { mutableStateOf<Long?>(null) }
    var previewData by remember { mutableStateOf<PackImportPreview?>(null) }
    var previewRawLines by remember { mutableStateOf<List<PackLine>>(emptyList()) }
    var splitterSuggestion by remember { mutableStateOf<List<String>?>(null) }
    var fillingGemini by remember { mutableStateOf(false) }
    var duplicateDialog by remember { mutableStateOf<Pair<Pack, VocaboltFile.PackFile>?>(null) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var catalogIndex by remember { mutableStateOf<PackCatalogIndex?>(packCatalog.cachedIndex) }
    var catalogReloadTick by remember { mutableStateOf(0) }
    var downloadingPackId by remember { mutableStateOf<String?>(null) }
    var showQrImportDialog by remember { mutableStateOf(false) }
    var qrParts by remember { mutableStateOf<Map<Int, PackPart>>(emptyMap()) }
    var qrPasteInput by remember { mutableStateOf("") }
    var pendingClassPack by remember { mutableStateOf<ClassPack?>(null) }

    fun handleIncomingQrPart(raw: String) {
        val part = ClassQr.decodePart(raw.trim()) ?: ClassQr.plainTextPart(raw.trim())
        if (part == null) {
            onShowMessage(s.packsQrInvalidPart)
            return
        }
        val existingFirst = qrParts.values.firstOrNull()
        if (existingFirst != null && (existingFirst.id != part.id || existingFirst.total != part.total)) {
            onShowMessage(s.packsQrWrongPack)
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
                    PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
                }
                pendingClassPack = assembled
                previewName = assembled.name
                previewTargetPackId = null
                previewRawLines = lines
                splitterSuggestion = null
                previewData = built
            }
        } else {
            onShowMessage(s.packsQrPartRead.replace("{idx}", part.index.toString()).replace("{total}", part.total.toString()).replace("{have}", next.size.toString()))
        }
    }

    val qrPackImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) { AndroidQrScanner.decodeQrFromUri(context, uri) }
            if (decoded != null) handleIncomingQrPart(decoded)
            else onShowMessage(s.packsQrNotFound)
        }
    }

    LaunchedEffect(showCatalogDialog, catalogReloadTick) {
        if (showCatalogDialog && catalogIndex == null && !catalogLoading) {
            catalogLoading = true
            catalogError = null
            runCatching { packCatalog.fetchCatalog() }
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
                PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
            }
            previewName = name
            previewTargetPackId = targetPackId
            previewRawLines = lines
            splitterSuggestion = suggestion
            previewData = built
        }
    }

    fun openFileParsed(fileName: String, bytes: ByteArray) {
        scope.launch {
            runCatching {
                val decoded = withContext(Dispatchers.IO) { PackTextParser.decodePackBytes(bytes) }
                val lower = fileName.lowercase()
                if (lower.endsWith(".vocabolt") || lower.endsWith(".json") || decoded.trimStart().startsWith("{")) {
                    val file = BackupManager.parseVocaboltFile(decoded)
                    when (file) {
                        is VocaboltFile.PackFile -> {
                            if (file.truncatedFieldCount > 0) {
                                onShowMessage(s.backupTruncatedNote.replace("{count}", file.truncatedFieldCount.toString()))
                            }
                            val existing = packRepository.findPackByName(file.name)
                            if (existing != null) {
                                duplicateDialog = existing to file
                            } else {
                                val built = withContext(Dispatchers.IO) {
                                    PackTextParser.buildPreview(file.words) { offlineDictionary.lookup(it) }
                                }
                                previewName = file.name
                                previewTargetPackId = null
                                previewRawLines = file.words
                                splitterSuggestion = null
                                previewData = built
                            }
                        }
                        is VocaboltFile.NotebookFile -> {
                            AndroidSafetyBackup.createIfNonEmpty(context, wordRepository, packRepository)
                            val stats = wordRepository.importBackup(file.backup)
                            val pCount = packRepository.importPacksFromBackup(file.backup.packs)
                            val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                            val truncSuffix = if (file.backup.truncatedFieldCount > 0) {
                                " " + s.backupTruncatedNote.replace("{count}", file.backup.truncatedFieldCount.toString())
                            } else ""
                            onShowMessage(s.packsImportedSummary.replace("{added}", stats.added.toString()).replace("{updated}", stats.updated.toString()).replace("{extra}", pSuffix + truncSuffix))
                        }
                    }
                } else {
                    val guessedName = fileName.substringBeforeLast('.').ifBlank { "Yeni Paket" }
                    openPreview(guessedName, decoded, targetPackId = pasteTargetPackId, checkSplitter = true)
                }
            }.onFailure {
                onShowMessage(it.message ?: s.packsFileOpenErr)
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "liste.txt"
                    val maxBytes = if (displayName.endsWith(".vocabolt", true) || displayName.endsWith(".json", true)) {
                        BackupManager.MAX_BACKUP_BYTES
                    } else {
                        PackTextParser.MAX_FILE_BYTES
                    }
                    context.contentResolver.openInputStream(uri)?.use { it.readAtMost(maxBytes) }
                        ?: throw IllegalStateException(s.packsFileReadErr)
                }
                val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "liste.txt"
                openFileParsed(displayName, bytes)
            }.onFailure {
                onShowMessage(it.message ?: s.packsFileReadErr)
            }
        }
    }

    LaunchedEffect(pendingCreateEntries) {
        val entries = pendingCreateEntries ?: return@LaunchedEffect
        onConsumeCreateEntries()
        val lines = entries.map { PackLine(it.word, it.turkish, it.exampleEn, it.exampleTr) }
        val built = withContext(Dispatchers.IO) {
            PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
        }
        previewName = s.packsNotebookSelection
        previewTargetPackId = null
        previewRawLines = lines
        splitterSuggestion = null
        previewData = built
    }

    LaunchedEffect(pendingPackFile) {
        val pf = pendingPackFile ?: return@LaunchedEffect
        onConsumePendingPackFile()
        if (pf.truncatedFieldCount > 0) {
            onShowMessage(s.backupTruncatedNote.replace("{count}", pf.truncatedFieldCount.toString()))
        }
        val existing = packRepository.findPackByName(pf.name)
        if (existing != null) {
            duplicateDialog = existing to pf
        } else {
            val built = withContext(Dispatchers.IO) {
                PackTextParser.buildPreview(pf.words) { offlineDictionary.lookup(it) }
            }
            previewName = pf.name
            previewTargetPackId = null
            previewRawLines = pf.words
            splitterSuggestion = null
            previewData = built
        }
    }

    val activeSummary = summaries.firstOrNull { it.pack.id == openPackId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = 20.dp)
    ) {
        if (activeSummary == null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.packsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
                Spacer(Modifier.weight(1f))
                VbTextButton(s.tabSettings, onClick = onOpenSettings, accent = false)
                VbButton(s.packsAdd, primary = true, onClick = {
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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VbButton(s.classAddByQr, primary = false, onClick = {
                                qrParts = emptyMap()
                                qrPasteInput = ""
                                showQrImportDialog = true
                            })
                            if (PackCatalogClient.CATALOG_PUBLIC_KEY_HEX.isNotBlank()) {
                                VbButton(s.packsReadyDownload, primary = false, onClick = { showCatalogDialog = true })
                            }
                            VbButton(s.packsAdd, primary = true, onClick = {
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
                    item(key = "ready_packs_cta") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (PackCatalogClient.CATALOG_PUBLIC_KEY_HEX.isNotBlank()) {
                                VbButton(
                                    text = s.packsReadyDownload,
                                    primary = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { showCatalogDialog = true }
                                )
                            }
                            VbButton(
                                text = s.classAddByQr,
                                primary = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    qrParts = emptyMap()
                                    qrPasteInput = ""
                                    showQrImportDialog = true
                                }
                            )
                        }
                    }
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
                            PackSummaryRow(summary = cs, onClick = { openPackId = cs.pack.id })
                        }
                        if (regularSummaries.isNotEmpty()) {
                            item(key = "regular_packs_header") {
                                Text(
                                    s.packsTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.text,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                    items(regularSummaries, key = { it.pack.id }) { summaryItem ->
                        PackSummaryRow(
                            summary = summaryItem,
                            onClick = { openPackId = summaryItem.pack.id }
                        )
                    }
                }
            }
        } else {
            PackDetailView(
                summary = activeSummary,
                packRepository = packRepository,
                wordRepository = wordRepository,
                offlineDictionary = offlineDictionary,
                cachedExamDates = (catalogIndex ?: packCatalog.cachedIndex)?.examDates.orEmpty(),
                teacherMode = settings.teacherMode,
                roundSize = settings.packRoundSize,
                onRoundSizeChange = { prefs.setPackRoundSize(it) },
                onBack = { openPackId = null },
                onStartStudy = { practice, roundOverride ->
                    onStartPackStudy(
                        activeSummary.pack.id,
                        activeSummary.pack.name,
                        roundOverride ?: settings.packRoundSize,
                        practice
                    )
                },
                onAddWords = {
                    pasteTargetPackId = activeSummary.pack.id
                    showAddChooser = true
                },
                onShare = {
                    scope.launch {
                        runCatching {
                            val json = packRepository.exportPackVocabolt(activeSummary.pack.id)
                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val safe = activeSummary.pack.name.replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_").ifBlank { "paket" }
                            val file = File(dir, "$safe.vocabolt")
                            file.writeText(json, Charsets.UTF_8)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, s.packsShareChooser))
                        }.onFailure {
                            onShowMessage(s.packsShareErr.replace("{err}", it.localizedMessage.orEmpty()))
                        }
                    }
                },
                onShowMessage = onShowMessage
            )
        }
    }

    if (showAddChooser) {
        VbDialog(
            title = if (pasteTargetPackId == null) s.packsAdd else s.packsAddWords,
            onDismiss = { showAddChooser = false },
            confirmText = s.actionClose,
            onConfirm = { showAddChooser = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                VbButton(
                    text = "${s.actionOpenFile} (.vocabolt, .json, .csv, .txt)",
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        showAddChooser = false
                        fileLauncher.launch(arrayOf("*/*"))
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
            title = if (pasteTargetPackId == null) s.packsPaste else s.packsAddWords,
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
                        VbTextButton(s.actionCopy, accent = true, onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Örnek biçim", PackTextParser.EXAMPLE_FORMAT))
                            onShowMessage(s.packsExampleCopied)
                        })
                    }
                }
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    placeholder = { Text("resistor = direnç\ncapacitor\ndiode") },
                    modifier = Modifier.fillMaxWidth().height(160.dp)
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
                scope.launch {
                    runCatching {
                        if (classPack != null && targetId == null) {
                            val newId = packRepository.createClassPackFromQr(classPack.copy(name = name), items)
                            openPackId = newId
                            s.packsClassCreated.replace("{name}", name).replace("{count}", classPack.words.size.toString())
                        } else if (targetId == null) {
                            val newId = packRepository.createPackWithPreview(name, items)
                            openPackId = newId
                            s.packsCreatedToast.replace("{name}", name).replace("{count}", items.size.toString())
                        } else {
                            val added = packRepository.addWordsToPack(targetId, items)
                            "$added yeni kelime eklendi."
                        }
                    }.onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.message ?: "Paket kaydedilemedi.") }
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
                if (currentPreview.truncatedCount > 0) {
                    Text(
                        s.packsLimitTruncated.replace("{count}", currentPreview.truncatedCount.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.bad
                    )
                }
                if (currentPreview.truncatedFieldCount > 0) {
                    Text(
                        s.backupTruncatedNote.replace("{count}", currentPreview.truncatedFieldCount.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.bad
                    )
                }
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
                        Text(
                            s.packsSplitQuestion.replace("{count}", sug.size.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton(s.packsSplitYes, accent = true, onClick = {
                            splitterSuggestion = null
                            val lines = sug.map { PackLine(it, "") }
                            scope.launch {
                                val rebuilt = withContext(Dispatchers.IO) {
                                    PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
                                }
                                previewData = rebuilt
                            }
                        })
                        VbTextButton(s.actionKeep, onClick = { splitterSuggestion = null })
                    }
                }
                if (currentPreview.missingCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (settings.hasApiKey && settings.effectiveOnlineEnrichment) {
                            VbButton(
                                text = if (fillingGemini) "Dolduruluyor…" else "Eksikleri doldur (Gemini)",
                                primary = false,
                                enabled = !fillingGemini,
                                onClick = {
                                    val missingWords = currentPreview.items.filter { it.meaning.isBlank() }.map { it.word }
                                    val (sensitiveWords, safeWords) = missingWords.partition { SensitiveText.find(it) != null }
                                    if (safeWords.isEmpty()) {
                                        onShowMessage(s.sensitiveSkippedNote)
                                        return@VbButton
                                    }
                                    if (sensitiveWords.isNotEmpty()) {
                                        onShowMessage("${s.sensitiveSkippedNote} (${sensitiveWords.size})")
                                    }
                                    fillingGemini = true
                                    scope.launch {
                                        runCatching {
                                            GeminiTranslator.translateBatch(safeWords, prefs.getApiKey(), prefs.getModel())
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
                                            onShowMessage(it.message ?: s.packsGeminiFail)
                                        }
                                        fillingGemini = false
                                    }
                                }
                            )
                        } else if (settings.hasApiKey) {
                            Text(
                                s.packsOnlineDisabled.replace("{label}", s.settingsOnlineEnrichment),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dim,
                                modifier = Modifier.weight(1f)
                            )
                            VbTextButton(s.tabSettings, accent = true, onClick = {
                                previewData = null
                                onOpenSettings()
                            })
                        } else {
                            VbTextButton(s.actionAddGeminiKey, accent = true, onClick = {
                                previewData = null
                                onOpenSettings()
                            })
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(currentPreview.items.take(80), key = { it.wordKey }) { item ->
                        PreviewItemRow(
                            item = item,
                            onRemove = {
                                val next = currentPreview.items.filterNot { it.wordKey == item.wordKey }
                                val missing = next.count { it.meaning.isBlank() }
                                previewData = currentPreview.copy(
                                    items = next,
                                    readyCount = next.size - missing,
                                    missingCount = missing
                                )
                            }
                        )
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
                scope.launch {
                    val (added, updated) = packRepository.updatePackPreservingProgress(existingPack.id, incoming.words)
                    openPackId = existingPack.id
                    onShowMessage(s.packsUpdatedToast.replace("{added}", added.toString()).replace("{updated}", updated.toString()))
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
                            PackTextParser.buildPreview(incoming.words) { offlineDictionary.lookup(it) }
                        }
                        previewName = "${incoming.name} (2)"
                        previewTargetPackId = null
                        previewRawLines = incoming.words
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
                                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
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
                                                            val lines = packCatalog.downloadPackLines(item)
                                                            val existing = packRepository.findPackByName(item.name)
                                                            if (existing != null) {
                                                                val (added, updated) = packRepository.updatePackPreservingProgress(existing.id, lines)
                                                                openPackId = existing.id
                                                                s.packsUpdatedToast.replace("{added}", added.toString()).replace("{updated}", updated.toString())
                                                            } else {
                                                                val built = withContext(Dispatchers.IO) {
                                                                    PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
                                                                }
                                                                val newId = packRepository.createPackWithPreview(item.name, built.items)
                                                                openPackId = newId
                                                                "\"${item.name}\" indirildi (${built.items.size} kelime)."
                                                            }
                                                        }.onSuccess { msg ->
                                                            onShowMessage(msg)
                                                            showCatalogDialog = false
                                                        }.onFailure { err ->
                                                            onShowMessage(err.message ?: "Paket indirilemedi.")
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
                VbButton(
                    text = s.classScanCamera,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        AndroidQrScanner.scanQrCode(
                            context = context,
                            onResult = { raw -> handleIncomingQrPart(raw) },
                            onCancelled = {},
                            onUnavailable = { msg -> onShowMessage(msg) }
                        )
                    }
                )
                VbButton(
                    text = s.classScanImage,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { qrPackImageLauncher.launch("image/*") }
                )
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
private fun PreviewItemRow(item: PackPreviewItem, onRemove: () -> Unit) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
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
private fun PackSummaryRow(summary: PackSummary, onClick: () -> Unit) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val progress = if (summary.totalCount > 0) summary.learnedCount.toFloat() / summary.totalCount else 0f
    val plan = summary.examPlan
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp))
            .background(c.panel)
            .border(1.dp, c.line, RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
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
                Text(
                    s.packsDueReady.replace("{count}", summary.dueCount.toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accentText
                )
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

