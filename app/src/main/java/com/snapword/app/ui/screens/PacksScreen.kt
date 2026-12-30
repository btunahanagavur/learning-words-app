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
import com.snapword.app.domain.readAtMost
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.study.ExamPreset
import com.snapword.app.platform.nowMillis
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

    LaunchedEffect(showCatalogDialog, catalogReloadTick) {
        if (showCatalogDialog && catalogIndex == null && !catalogLoading) {
            catalogLoading = true
            catalogError = null
            runCatching { packCatalog.fetchCatalog() }
                .onSuccess { catalogIndex = it }
                .onFailure { catalogError = it.message ?: "Paket listesi yüklenemedi." }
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
                            onShowMessage("İçe aktarıldı: ${stats.added} yeni, ${stats.updated} güncel$pSuffix.$truncSuffix")
                        }
                    }
                } else {
                    val guessedName = fileName.substringBeforeLast('.').ifBlank { "Yeni Paket" }
                    openPreview(guessedName, decoded, targetPackId = pasteTargetPackId, checkSplitter = true)
                }
            }.onFailure {
                onShowMessage(it.message ?: "Dosya açılamadı.")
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
                        ?: throw IllegalStateException("Dosya okunamadı.")
                }
                val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "liste.txt"
                openFileParsed(displayName, bytes)
            }.onFailure {
                onShowMessage(it.message ?: "Dosya okunamadı.")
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
        previewName = "Defter Seçimi"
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton(s.packsReadyDownload, primary = false, onClick = { showCatalogDialog = true })
                            VbButton(s.packsAdd, primary = true, onClick = {
                                pasteTargetPackId = null
                                showAddChooser = true
                            })
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item(key = "ready_packs_cta") {
                        VbButton(
                            text = s.packsReadyDownload,
                            primary = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showCatalogDialog = true }
                        )
                    }
                    items(summaries, key = { it.pack.id }) { summaryItem ->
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
                cachedExamDates = (catalogIndex ?: packCatalog.cachedIndex)?.examDates.orEmpty(),
                roundSize = settings.packRoundSize,
                onRoundSizeChange = { prefs.setPackRoundSize(it) },
                onBack = { openPackId = null },
                onStartStudy = { practice ->
                    onStartPackStudy(activeSummary.pack.id, activeSummary.pack.name, settings.packRoundSize, practice)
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
                            context.startActivity(Intent.createChooser(share, "Paketi paylaş"))
                        }.onFailure {
                            onShowMessage("Paket paylaşılamadı: ${it.localizedMessage}")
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
            confirmText = "Önizle",
            onConfirm = {
                val raw = pasteText
                showPasteModal = false
                if (raw.isNotBlank()) {
                    openPreview("Yeni Paket", raw, targetPackId = pasteTargetPackId, checkSplitter = true)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Örnek biçim (yalnızca kelime yazarsan anlamı sözlük doldurur):", style = MaterialTheme.typography.bodySmall, color = c.dim)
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
                            onShowMessage("Örnek biçim kopyalandı.")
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
            title = if (previewTargetPackId == null) "Paket önizleme" else "Eklenecek kelimeler",
            onDismiss = { if (!fillingGemini) previewData = null },
            confirmText = if (previewTargetPackId == null) "Paketi kaydet" else "Pakete ekle",
            onConfirm = {
                if (fillingGemini) return@VbDialog
                val items = currentPreview.items
                val targetId = previewTargetPackId
                val name = previewName.ifBlank { "Yeni Paket" }
                previewData = null
                scope.launch {
                    if (targetId == null) {
                        val newId = packRepository.createPackWithPreview(name, items)
                        openPackId = newId
                        onShowMessage("\"$name\" oluşturuldu (${items.size} kelime).")
                    } else {
                        val added = packRepository.addWordsToPack(targetId, items)
                        onShowMessage("$added yeni kelime eklendi.")
                    }
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (previewTargetPackId == null) {
                    OutlinedTextField(
                        value = previewName,
                        onValueChange = { previewName = it },
                        label = { Text("Paket adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val dupNote = if (currentPreview.duplicateCount > 0) ", ${currentPreview.duplicateCount} tekrar eden" else ""
                Text(
                    "${currentPreview.readyCount} hazır, ${currentPreview.missingCount} anlamı eksik$dupNote",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text
                )
                if (currentPreview.truncatedCount > 0) {
                    Text(
                        "Paket başına en fazla 5.000 kelime alınır (${currentPreview.truncatedCount} atlandı).",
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
                            "Bunlar ${sug.size} ayrı kelime mi?",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton("Evet, ayır", accent = true, onClick = {
                            splitterSuggestion = null
                            val lines = sug.map { PackLine(it, "") }
                            scope.launch {
                                val rebuilt = withContext(Dispatchers.IO) {
                                    PackTextParser.buildPreview(lines) { offlineDictionary.lookup(it) }
                                }
                                previewData = rebuilt
                            }
                        })
                        VbTextButton("Kalsın", onClick = { splitterSuggestion = null })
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
                                            onShowMessage(it.message ?: "Gemini doldurulamadı.")
                                        }
                                        fillingGemini = false
                                    }
                                }
                            )
                        } else if (settings.hasApiKey) {
                            Text(
                                "${s.settingsOnlineEnrichment} kapalı.",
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
                    onShowMessage("Güncellendi: $added yeni, $updated tamamlanan (ilerleme korundu).")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "\"${existingPack.name}\" paketi zaten mevcut. İlerlemeyi koruyarak güncellemek mi, ayrı paket olarak eklemek mi istersin?",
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
                            Text("Listede henüz hazır paket yok.", style = MaterialTheme.typography.bodyMedium, color = c.dim)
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
                                                                "Güncellendi: $added yeni, $updated tamamlanan (ilerleme korundu)."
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
        VbTextButton("Çıkar", onClick = onRemove)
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
                    "${summary.dueCount} hazır",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accentText
                )
            }
        }
        Text(
            "${summary.totalCount} kelime, ${summary.studiedCount} çalışıldı, ${summary.learnedCount} öğrenildi",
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
private fun PackDetailView(
    summary: PackSummary,
    packRepository: PackRepository,
    wordRepository: WordRepository,
    cachedExamDates: List<CatalogExamDate>,
    roundSize: Int,
    onRoundSizeChange: (Int) -> Unit,
    onBack: () -> Unit,
    onStartStudy: (practiceMode: Boolean) -> Unit,
    onAddWords: () -> Unit,
    onShare: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val scope = rememberCoroutineScope()
    val words by remember(summary.pack.id) { packRepository.observePackWords(summary.pack.id) }
        .collectAsStateWithLifecycle(emptyList())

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

    LaunchedEffect(examDialogOpen, summary.pack.id) {
        if (examDialogOpen) {
            avgSecPerAnswer = packRepository.estimateUserSecondsPerAnswer(summary.pack.id)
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
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.text)
            }
            Text(
                summary.pack.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(VbIcons.MoreHoriz, contentDescription = "Menü", tint = c.text)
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
                    DropdownMenuItem(text = { Text(s.packsRename) }, onClick = {
                        menuOpen = false; renameInput = summary.pack.name; renameOpen = true
                    })
                    DropdownMenuItem(text = { Text(s.packsAddWords) }, onClick = {
                        menuOpen = false; onAddWords()
                    })
                    DropdownMenuItem(text = { Text(s.packsShare) }, onClick = {
                        menuOpen = false; onShare()
                    })
                    DropdownMenuItem(text = { Text(s.packsReset) }, onClick = {
                        menuOpen = false; resetConfirm = true
                    })
                    DropdownMenuItem(text = { Text(s.actionDelete, color = c.bad) }, onClick = {
                        menuOpen = false; deleteConfirm = true
                    })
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
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accentText,
                        modifier = Modifier.weight(1f)
                    )
                    VbTextButton(s.examChangeDate, accent = true, onClick = {
                        dateInput = ExamPlanner.formatIsoDate(summary.pack.examDay)
                        examDialogOpen = true
                    })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${summary.studiedCount}/${summary.totalCount} çalışıldı · ${summary.learnedCount} öğrenildi",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        modifier = Modifier.weight(1f)
                    )
                    VbTextButton(s.examClearDate, onClick = {
                        scope.launch { packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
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
                    "${summary.studiedCount}/${summary.totalCount} çalışıldı · ${summary.learnedCount} öğrenildi",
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
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            listOf(10 to "10", 20 to "20", 0 to s.packsAllRound).forEach { (value, label) ->
                VbChoicePill(text = label, selected = roundSize == value, onClick = { onRoundSizeChange(value) })
            }
            Spacer(Modifier.weight(1f))
            if (hasDueOrNew) {
                VbButton(s.actionStartStudy, primary = true, onClick = { onStartStudy(false) })
            } else if (words.isNotEmpty()) {
                VbButton(s.actionPracticeAnyway, primary = false, onClick = { onStartStudy(true) })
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
                Text("${selectedIds.size} seçili", color = c.text, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                VbButton(s.actionAddToNotebook, primary = true, onClick = {
                    val picked = words.filter { it.id in selectedIds }
                    selectedIds = emptySet()
                    scope.launch {
                        val added = packRepository.copyWordsToNotebook(picked, wordRepository)
                        onShowMessage("$added kelime deftere eklendi.")
                    }
                })
                VbTextButton(s.actionClear, onClick = { selectedIds = emptySet() })
            }
        }

        VbSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = s.packsSearchPlaceholder,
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
            title = "Paketi yeniden adlandır",
            onDismiss = { renameOpen = false },
            confirmText = "Kaydet",
            onConfirm = {
                renameOpen = false
                scope.launch { packRepository.renamePack(summary.pack.id, renameInput) }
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
            title = "İlerlemeyi sıfırla",
            onDismiss = { resetConfirm = false },
            confirmText = "Sıfırla",
            destructive = true,
            onConfirm = {
                resetConfirm = false
                scope.launch {
                    packRepository.resetProgress(summary.pack.id)
                    onShowMessage("Paket ilerlemesi sıfırlandı.")
                }
            }
        ) {
            Text("Bu paketteki kelimeler silinmez; yalnızca tekrar ilerlemesi ve geçmişi sıfırlanır.", color = c.dim)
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
                scope.launch {
                    packRepository.deletePack(summary.pack.id)
                    onShowMessage("Paket silindi.")
                }
            }
        ) {
            Text("\"${summary.pack.name}\" paketi kalıcı olarak silinecek. Defterindeki kelimeler etkilenmez.", color = c.dim)
        }
    }

    if (examDialogOpen) {
        val parsedDay = ExamPlanner.parseIsoDateEpochDay(dateInput)
        val validDay = parsedDay != null && parsedDay > todayDay
        val previewPlan = if (validDay) {
            ExamPlanner.plan(summary.unseenCount, todayDay, parsedDay!!)
        } else null
        val load = if (previewPlan != null) {
            ExamPlanner.estimateLoad(summary.unseenCount, summary.dueReviewsCount, previewPlan, avgSecPerAnswer)
        } else null
        val suggestedDates = if (selectedPreset != ExamPreset.CUSTOM) {
            cachedExamDates.filter { it.exam.equals(selectedPreset.key, ignoreCase = true) }
        } else emptyList()

        VbDialog(
            title = if (plan == null) s.examSetDate else s.examChangeDate,
            onDismiss = { examDialogOpen = false },
            confirmText = s.actionSave,
            onConfirm = {
                if (!validDay) {
                    onShowMessage(s.examInvalidDate)
                    return@VbDialog
                }
                val chosenDay = parsedDay!!
                examDialogOpen = false
                scope.launch {
                    packRepository.setPackExamDate(summary.pack.id, chosenDay)
                    onShowMessage("Sınav tarihi kaydedildi.")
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
                        scope.launch { packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
            }
        }
    }
}
