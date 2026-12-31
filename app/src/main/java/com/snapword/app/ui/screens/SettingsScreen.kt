package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.os.Build
import java.io.IOException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.snapword.app.ui.components.VbChoicePill
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.snapword.app.data.local.AppSettings
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.readAtMost
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.service.AndroidAuthResult
import com.snapword.app.service.AndroidSyncCallResult
import com.snapword.app.service.AndroidSyncManager
import com.snapword.app.ui.components.AutoBackupCard
import com.snapword.app.ui.components.CrashLogCard
import com.snapword.app.ui.components.SessionSettingsCard
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val DAILY_GOAL_OPTIONS = listOf(5, 10, 15, 20, 30)
private val REMINDER_HOURS = listOf(8, 12, 18, 20, 21, 22)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    prefs: PrefsStore,
    repository: WordRepository,
    offlineDictionary: OfflineDictionary,
    onSpeakSample: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    packRepository: com.snapword.app.data.repository.PackRepository? = null,
    onOpenPackFromFile: (com.snapword.app.domain.VocaboltFile.PackFile) -> Unit = {},
    syncManager: AndroidSyncManager? = null,
    aiProxyAuth: com.snapword.app.service.AndroidAiProxyAuth? = null,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors
    val s = SnapTheme.strings

    var apiKeyText by remember { mutableStateOf("") }
    var keyTouched by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var showLeakedHelp by remember { mutableStateOf(false) }
    var modelText by remember { mutableStateOf(settings.model) }
    var testing by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var dictMeta by remember { mutableStateOf<DictMeta?>(null) }
    var showPlainImport by remember { mutableStateOf(false) }
    var plainInput by remember { mutableStateOf("") }
    val maskedKeyHint = remember(settings.hasApiKey, settings.apiKeyError, settings.apiKeyMemoryOnly) {
        prefs.getMaskedApiKeyHint()
    }

    androidx.compose.runtime.DisposableEffect(context) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    LaunchedEffect(Unit) {
        dictMeta = offlineDictionary.getMeta()
    }

    // Android 13+ notification permission launcher
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            prefs.setReminderEnabled(true)
            ReminderScheduler.scheduleNext(context, prefs.settings.value.reminderHour)
            onShowMessage("Günlük hatırlatma açıldı.")
        } else {
            prefs.setReminderEnabled(false)
            onShowMessage("Bildirim izni verilmediği için hatırlatma açılamadı.")
        }
    }

    val exportVocaboltLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                val reviews = repository.getBackupReviewsOnce()
                val packs = packRepository?.exportPacksForBackup().orEmpty()
                writeTextToUri(context, uri) { BackupManager.exportJson(words, reviews, packs = packs) }
                words.size to packs.size
            }.onSuccess { (wordCount, packCount) ->
                val pSuffix = if (packCount > 0) " ve $packCount paket" else ""
                onShowMessage("$wordCount kelime$pSuffix .vocabolt olarak kaydedildi.")
            }.onFailure { onShowMessage("Taşıma hatası: ${it.localizedMessage}") }
        }
    }

    val openVocaboltLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        it.readAtMost(BackupManager.MAX_BACKUP_BYTES)
                    } ?: throw IOException("Dosya okuma akışı açılamadı.")
                    com.snapword.app.domain.PackTextParser.decodePackBytes(bytes)
                }
                BackupManager.parseVocaboltFile(raw)
            }.onSuccess { file ->
                when (file) {
                    is com.snapword.app.domain.VocaboltFile.PackFile -> onOpenPackFromFile(file)
                    is com.snapword.app.domain.VocaboltFile.NotebookFile -> {
                        runCatching {
                            if (packRepository != null) {
                                com.snapword.app.data.local.AndroidSafetyBackup.createIfNonEmpty(context, repository, packRepository)
                            }
                            val stats = repository.importBackup(file.backup)
                            val pCount = packRepository?.importPacksFromBackup(file.backup.packs) ?: 0
                            if (file.backup.words.any { it.enrichState == WordEntry.ENRICH_PENDING } &&
                                prefs.settings.value.effectiveOnlineEnrichment
                            ) {
                                EnrichSweepWorker.enqueue(context, includeRecent = true)
                            }
                            Triple(stats, pCount, file.backup.truncatedFieldCount)
                        }.onSuccess { (stats, pCount, truncCount) ->
                            val revSuffix = if (stats.reviewsAdded > 0) ", ${stats.reviewsAdded} tekrar geçmişi" else ""
                            val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                            val truncSuffix = if (truncCount > 0) {
                                " " + s.backupTruncatedNote.replace("{count}", truncCount.toString())
                            } else ""
                            onShowMessage("İçe aktarıldı: ${stats.added} yeni, ${stats.updated} güncel$revSuffix$pSuffix.$truncSuffix")
                        }.onFailure {
                            onShowMessage("Dosya içe aktarılamadı: ${it.localizedMessage}")
                        }
                    }
                }
            }.onFailure {
                onShowMessage(it.message ?: "Dosya okunamadı.")
            }
        }
    }

    // Export JSON (S4: "wt" truncate + null-stream error + off-main serialization; T4: includes reviews; v5: includes packs)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                val reviews = repository.getBackupReviewsOnce()
                val packs = packRepository?.exportPacksForBackup().orEmpty()
                writeTextToUri(context, uri) { BackupManager.exportJson(words, reviews, packs = packs) }
                words.size to reviews.size
            }.onSuccess { (wordCount, reviewCount) ->
                val msg = if (reviewCount > 0) {
                    "$wordCount kelime ve $reviewCount tekrar kaydı JSON olarak yedeklendi."
                } else {
                    "$wordCount kelime JSON olarak yedeklendi."
                }
                onShowMessage(msg)
            }.onFailure { onShowMessage("Yedekleme hatası: ${it.localizedMessage}") }
        }
    }

    // Import JSON (S4: read & parse on Dispatchers.IO; T4: restores reviews; P2: triggers sweep for PENDING; v5: safety backup + packs)
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val parsed = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        it.readAtMost(BackupManager.MAX_BACKUP_BYTES)
                    } ?: throw IOException("Dosya okuma akışı açılamadı.")
                    BackupManager.parseBackup(com.snapword.app.domain.PackTextParser.decodePackBytes(bytes))
                }
                if (packRepository != null) {
                    com.snapword.app.data.local.AndroidSafetyBackup.createIfNonEmpty(context, repository, packRepository)
                }
                val stats = repository.importBackup(parsed)
                val pCount = packRepository?.importPacksFromBackup(parsed.packs) ?: 0
                if (parsed.words.any { it.enrichState == WordEntry.ENRICH_PENDING } &&
                    prefs.settings.value.effectiveOnlineEnrichment
                ) {
                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                }
                Triple(stats, pCount, parsed.truncatedFieldCount)
            }.onSuccess { (stats, pCount, truncCount) ->
                val revSuffix = if (stats.reviewsAdded > 0) ", ${stats.reviewsAdded} tekrar geçmişi" else ""
                val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                val truncSuffix = if (truncCount > 0) {
                    " " + s.backupTruncatedNote.replace("{count}", truncCount.toString())
                } else ""
                onShowMessage("İçe aktarıldı: ${stats.added} yeni, ${stats.updated} güncel$revSuffix$pSuffix.$truncSuffix")
            }.onFailure {
                onShowMessage(it.message ?: "JSON okunamadı: ${it.localizedMessage}")
            }
        }
    }

    // Export CSV
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                writeTextToUri(context, uri) { BackupManager.exportCsv(words) }
                words.size
            }.onSuccess { onShowMessage("$it kelime CSV olarak dışa aktarıldı.") }
                .onFailure { onShowMessage("CSV hatası: ${it.localizedMessage}") }
        }
    }

    // Export Anki TSV
    val exportAnkiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                writeTextToUri(context, uri) { BackupManager.exportAnkiTsv(words) }
                words.size
            }.onSuccess { onShowMessage("$it kelime Anki destesi olarak aktarıldı.") }
                .onFailure { onShowMessage("Anki aktarma hatası: ${it.localizedMessage}") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = VbIcons.ArrowBack,
                        contentDescription = SnapTheme.strings.actionBack,
                        tint = colors.text
                    )
                }
            }
            Text(
                text = SnapTheme.strings.tabSettings,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        CrashLogCard()
        SessionSettingsCard(settings = settings, prefs = prefs)

        // App Language Picker
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Translate, title = SnapTheme.strings.settingsLanguageTitle)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.snapword.app.domain.AppLanguage.entries.forEach { lang ->
                    VbChoicePill(
                        text = SnapTheme.strings.label(lang),
                        selected = settings.appLanguage == lang,
                        onClick = { prefs.setAppLanguage(lang) }
                    )
                }
            }
        }

        // Theme Picker
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Palette, title = SnapTheme.strings.settingsThemeTitle)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    VbChoicePill(
                        text = SnapTheme.strings.label(mode),
                        selected = settings.themeMode == mode,
                        onClick = { prefs.setThemeMode(mode) }
                    )
                }
            }
        }

        // Gemini AI Settings (Encrypted Keystore)
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Key, title = "Gemini AI (Ücretsiz)")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "API anahtarı olmadan da çevrimdışı sözlük + ücretsiz mod çalışır. Anahtarın cihazında Android Keystore ile şifrelenerek saklanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (settings.apiKeyError) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Kayıtlı API anahtarı okunamadı. Güvenlik için anahtarını yeniden girip kaydet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerRed
                )
            } else if (settings.apiKeyMemoryOnly) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bu cihazda Keystore kullanılamadı; anahtar yalnızca uygulama açıkken bellekte tutuluyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.streakOrange
                )
            } else if (settings.hasApiKey && maskedKeyHint.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = s.apiKeySavedHint.replace("{mask}", maskedKeyHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.successGreen
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = apiKeyText,
                onValueChange = {
                    apiKeyText = it
                    keyTouched = true
                    testMessage = null
                },
                label = { Text("Gemini API Anahtarı") },
                placeholder = { Text(if (settings.hasApiKey) maskedKeyHint.ifBlank { "AIza..." } else "AIza...") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) VbIcons.VisibilityOff else VbIcons.Visibility,
                            contentDescription = if (showKey) "Gizle" else "Göster"
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Ücretsiz Tier Modelleri (0 TL)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrefsStore.SUGGESTED_MODELS.forEach { m ->
                    VbChoicePill(
                        text = m,
                        selected = modelText == m,
                        onClick = {
                            modelText = m
                            prefs.setModel(m)
                            testMessage = null
                            if (settings.effectiveOnlineEnrichment) {
                                scope.launch {
                                    repository.requeueFailed()
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = modelText,
                onValueChange = { modelText = it; testMessage = null },
                label = { Text("Model adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileButton(
                    onClick = {
                        // S3: Only persist the API key if user actually touched the field and entered text.
                        val updatingKey = keyTouched && apiKeyText.isNotBlank()
                        val persisted = if (updatingKey) {
                            keyTouched = false
                            val ok = prefs.setApiKey(apiKeyText)
                            apiKeyText = ""
                            showKey = false
                            ok
                        } else {
                            true
                        }
                        prefs.setModel(modelText)
                        if (settings.effectiveOnlineEnrichment) {
                            scope.launch {
                                repository.requeueFailed()
                                EnrichSweepWorker.enqueue(context, includeRecent = true)
                            }
                        }
                        onShowMessage(
                            when {
                                !updatingKey -> "Model ayarı kaydedildi."
                                persisted -> "API ayarları şifrelenerek kaydedildi."
                                else -> "Keystore hatası: anahtar yalnızca bellekte tutuldu."
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.actionSave)
                }
                TactileSecondaryButton(
                    onClick = {
                        testing = true
                        testMessage = null
                        val enteredKey = apiKeyText.trim()
                        val keyToTest = enteredKey.ifBlank { prefs.getApiKey() }
                        scope.launch {
                            runCatching {
                                GeminiTranslator.testConnection(keyToTest, modelText)
                            }.onSuccess { displayName ->
                                if (enteredKey.isNotBlank()) {
                                    prefs.setApiKey(enteredKey)
                                    apiKeyText = ""
                                    showKey = false
                                    keyTouched = false
                                }
                                prefs.setModel(modelText)
                                if (prefs.settings.value.effectiveOnlineEnrichment) {
                                    repository.requeueFailed()
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                                testMessage = true to "Bağlantı başarılı: $displayName"
                            }.onFailure { err ->
                                testMessage = false to (err.message ?: "Bağlantı başarısız.")
                            }
                            testing = false
                        }
                    },
                    enabled = !testing && (apiKeyText.isNotBlank() || settings.hasApiKey),
                    modifier = Modifier.weight(1f)
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(s.settingsTestConnection)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showLeakedHelp = !showLeakedHelp }) {
                    Text(s.apiKeyLeakedTitle)
                }
                if (settings.hasApiKey || settings.apiKeyError || settings.apiKeyMemoryOnly) {
                    TextButton(
                        onClick = {
                            prefs.setApiKey("")
                            apiKeyText = ""
                            showKey = false
                            keyTouched = false
                            testMessage = null
                            if (settings.effectiveOnlineEnrichment) {
                                scope.launch {
                                    repository.requeueFailed()
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                            }
                            onShowMessage("API anahtarı kaldırıldı.")
                        }
                    ) {
                        Text(s.apiKeyDelete, color = colors.dangerRed)
                    }
                }
            }
            if (showLeakedHelp) {
                Text(
                    text = s.apiKeyLeakedBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.streakOrange
                )
            }
            testMessage?.let { (ok, msg) ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ok) {
                        Icon(
                            VbIcons.CheckCircle,
                            contentDescription = null,
                            tint = colors.successGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) colors.successGreen else colors.dangerRed
                    )
                }
            }
        }

        // Offline Dictionary Info
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Book, title = s.settingsOfflineDictionary)
            Spacer(Modifier.height(8.dp))
            val meta = dictMeta
            val statusText = when {
                meta == null -> "Çevrimdışı sözlük yükleniyor..."
                meta.error != null -> "Sözlük hatası: ${meta.error}"
                meta.entryCount > 0 -> buildString {
                    append("Sürüm: ${meta.version} • ${meta.entryCount} İngilizce kelime")
                    if (meta.lemmaCount > 0) append(" • ${meta.lemmaCount} kök")
                    if (meta.bilingualExampleCount > 0) append("\n${meta.bilingualExampleCount} kelimede EN+TR örnek cümle")
                    else if (meta.exampleCount > 0) append("\n${meta.exampleCount} kelimede örnek cümle")
                }
                else -> "Çevrimdışı sözlük boş görünüyor."
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (meta?.error != null) colors.dangerRed else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Kaynak: ${meta?.source ?: "Wiktionary (Kaikki.org, CC BY-SA 4.0), WikDict (CC BY-SA 4.0) & Tatoeba (CC BY 2.0)"}\nKapsama listesi: hermitdave/FrequencyWords",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Optional Android ML Kit Offline Sentence Translation (~30 MB)
        val mlKitTranslator = remember(context) {
            (context.applicationContext as com.snapword.app.SnapWordApp).container.mlKitTranslator
        }
        var mlKitReady by remember { mutableStateOf(false) }
        var mlKitBusy by remember { mutableStateOf(false) }
        LaunchedEffect(mlKitTranslator) {
            mlKitReady = mlKitTranslator.areModelsDownloaded()
        }
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Book, title = "Çevrimdışı Cümle Çevirisi (ML Kit)")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "İsteğe bağlı: EN ↔ TR modelini indirirsen (yaklaşık 30 MB) internet olmadan da cümle çevirisi yapılır. Gemini anahtarı varsa önce Gemini kullanılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "ML Kit çevrimdışı çeviri",
                subtitle = if (mlKitReady) "Model indirildi ve hazır" else "Kullanmak için modeli indir",
                checked = settings.mlKitOfflineTranslate,
                onCheckedChange = { enabled ->
                    prefs.setMlKitOfflineTranslate(enabled)
                    if (enabled && !mlKitReady) {
                        onShowMessage("Çevrimdışı çeviri için aşağıdaki \"Modeli indir\" düğmesine dokun.")
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!mlKitReady) {
                    TactileSecondaryButton(
                        onClick = {
                            if (mlKitBusy) return@TactileSecondaryButton
                            mlKitBusy = true
                            scope.launch {
                                runCatching { mlKitTranslator.downloadModels() }
                                    .onSuccess {
                                        mlKitReady = true
                                        prefs.setMlKitOfflineTranslate(true)
                                        onShowMessage("ML Kit modeli indirildi ve etkinleştirildi.")
                                    }
                                    .onFailure {
                                        onShowMessage("Model indirilemedi: ${it.localizedMessage ?: "Bağlantıyı kontrol et."}")
                                    }
                                mlKitBusy = false
                            }
                        },
                        enabled = !mlKitBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (mlKitBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("İndiriliyor…")
                        } else {
                            Text("Modeli indir (~30 MB)")
                        }
                    }
                } else {
                    TactileSecondaryButton(
                        onClick = {
                            if (mlKitBusy) return@TactileSecondaryButton
                            mlKitBusy = true
                            scope.launch {
                                mlKitTranslator.deleteModels()
                                mlKitReady = false
                                prefs.setMlKitOfflineTranslate(false)
                                mlKitBusy = false
                                onShowMessage("ML Kit modeli silindi.")
                            }
                        },
                        enabled = !mlKitBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Modeli sil")
                    }
                }
            }
        }

        // WhatsApp & Instagram Quick Settings Tile guide
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Bolt, title = "WhatsApp & Instagram İpucu")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Metin seçilemeyen uygulamalarda mesajı kopyala, bildirim panelini indir ve \"Boltfolio Çevir\" karesine dokun. Tüm mesaj kelimeleri dokunulabilir chip olarak açılır; sinir bozucu arka plan bildirimi gelmez.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(10.dp))
                TactileSecondaryButton(
                    onClick = {
                        val sbm = context.getSystemService(StatusBarManager::class.java)
                        if (sbm == null) {
                            onShowMessage("Bildirim paneli yöneticisine ulaşılamadı.")
                            return@TactileSecondaryButton
                        }
                        sbm.requestAddTileService(
                            ComponentName(context, com.snapword.app.ui.popup.SnapWordTileService::class.java),
                            "Boltfolio Çevir",
                            AndroidIcon.createWithResource(context, com.snapword.app.R.drawable.ic_stat_snapword),
                            context.mainExecutor
                        ) { result ->
                            val msg = when (result) {
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "\"Boltfolio Çevir\" bildirim paneline eklendi!"
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "\"Boltfolio Çevir\" zaten panelde ekli."
                                else -> "Bildirim panelini düzenle menüsünden elle ekleyebilirsin."
                            }
                            onShowMessage(msg)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(VbIcons.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Bildirim Paneline Ekle")
                }
            }
        }

        // Study & Audio Settings
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.RecordVoiceOver, title = "Çalışma ve Ses")
            Spacer(Modifier.height(10.dp))
            Text(
                text = s.settingsDailyGoalLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DAILY_GOAL_OPTIONS.forEach { goal ->
                    VbChoicePill(
                        text = "$goal",
                        selected = settings.dailyGoal == goal,
                        onClick = { prefs.setDailyGoal(goal) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = s.settingsOnlineEnrichment,
                subtitle = "Açıkken seçili kelime ile geçtiği tek cümle (link, e-posta ve uzun sayılar maskelenerek) — \"Tümünü çevir\" seçilirse mesajın ilk bölümü — Gemini AI veya MyMemory/FreeDictionary servislerine gönderilir",
                checked = settings.effectiveOnlineEnrichment,
                onCheckedChange = { enabled ->
                    prefs.setOnlineEnrichment(enabled)
                    if (enabled) {
                        EnrichSweepWorker.enqueue(context, includeRecent = false)
                    }
                }
            )
            SwitchRow(
                title = s.settingsAutoSave,
                subtitle = "Kapalıysa çeviri sonrası Kaydet butonuna basarsın",
                checked = settings.autoSave,
                onCheckedChange = { prefs.setAutoSave(it) }
            )
            SwitchRow(
                title = s.settingsRecallGate,
                subtitle = s.settingsRecallGateSub,
                checked = settings.recallGateEnabled,
                onCheckedChange = { prefs.setRecallGateEnabled(it) }
            )
            SwitchRow(
                title = s.settingsTeacherMode,
                subtitle = s.settingsTeacherModeDesc,
                checked = settings.teacherMode,
                onCheckedChange = { prefs.setTeacherMode(it) }
            )
            SwitchRow(
                title = s.settingsAutoSpeak,
                subtitle = "Kart ve popup açıldığında İngilizce kelimeyi oku",
                checked = settings.autoSpeak,
                onCheckedChange = { prefs.setAutoSpeak(it) }
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Konuşma hızı: ${String.format(Locale.US, "%.1fx", settings.speechRate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSpeakSample("resilient") }) {
                    Icon(VbIcons.VolumeUp, contentDescription = "Sesi dene")
                }
            }
            Slider(
                value = settings.speechRate,
                onValueChange = { prefs.setSpeechRate(it) },
                valueRange = 0.6f..1.4f,
                steps = 7
            )
        }

        // Daily Reminder (WorkManager)
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.NotificationsActive, title = "Günlük Hatırlatma")
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "Hatırlatma bildirimi",
                subtitle = "Tekrar bekleyen kelime varsa günde 1 kez bildir",
                checked = settings.reminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            prefs.setReminderEnabled(true)
                            ReminderScheduler.scheduleNext(context, settings.reminderHour)
                            onShowMessage("Günlük hatırlatma ${settings.reminderHour}:00 olarak ayarlandı.")
                        }
                    } else {
                        prefs.setReminderEnabled(false)
                        ReminderScheduler.cancel(context)
                        onShowMessage("Günlük hatırlatma kapatıldı.")
                    }
                }
            )
            if (settings.reminderEnabled) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMINDER_HOURS.forEach { h ->
                        VbChoicePill(
                            text = String.format(Locale.US, "%02d:00", h),
                            selected = settings.reminderHour == h,
                            onClick = {
                                prefs.setReminderHour(h)
                                ReminderScheduler.scheduleNext(context, h)
                            }
                        )
                    }
                }
            }
        }

        AutoBackupCard(settings = settings, prefs = prefs, onShowMessage = onShowMessage)

        // Backup & Import
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = VbIcons.Backup, title = s.settingsBackupTitle)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileButton(
                    onClick = { exportVocaboltLauncher.launch("vocabolt_defter.vocabolt") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.actionTransferNotebook)
                }
                TactileSecondaryButton(
                    onClick = { openVocaboltLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.actionOpenFile)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(
                    onClick = { exportJsonLauncher.launch("vocabolt_backup.json") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(VbIcons.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("JSON Yedek")
                }
                TactileSecondaryButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(VbIcons.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("JSON Yükle")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(
                    onClick = { exportAnkiLauncher.launch("vocabolt_anki.tsv") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Anki TSV")
                }
                TactileSecondaryButton(
                    onClick = { exportCsvLauncher.launch("vocabolt_export.csv") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(VbIcons.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("CSV")
                }
            }
            Spacer(Modifier.height(8.dp))
            TactileSecondaryButton(
                onClick = { showPlainImport = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(VbIcons.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Düz Metin / Pano İçe Aktar")
            }
        }

        if (syncManager != null) {
            val syncUi by syncManager.uiState.collectAsState()
            var confirmDeleteCloud by remember { mutableStateOf(false) }

            val authLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { res ->
                when (val parsed = syncManager.auth.handleAuthorizationResult(res.data)) {
                    is AndroidAuthResult.Authorized -> {
                        scope.launch {
                            when (val callRes = syncManager.syncNow(manual = true, accessTokenOverride = parsed.accessToken)) {
                                is AndroidSyncCallResult.Outcome -> if (callRes.outcome is SyncOutcome.Success) {
                                    onShowMessage(s.syncSuccessToast)
                                }
                                is AndroidSyncCallResult.NeedsAuthResolution -> Unit
                            }
                        }
                    }
                    is AndroidAuthResult.NeedsResolution -> onShowMessage("Google yetkilendirmesi tamamlanamadı.")
                    is AndroidAuthResult.Failed -> onShowMessage(parsed.message)
                }
            }

            LaunchedEffect(settings.syncEnabled) {
                if (settings.syncEnabled) syncManager.refreshConnectedDevices()
            }

            SnapCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(VbIcons.Backup, s.syncSectionTitle)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = s.syncSectionDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val lastText = if (settings.lastSyncAt > 0L) {
                    "${s.syncLastAt} ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.lastSyncAt))}"
                } else {
                    "${s.syncLastAt} ${s.syncNever}"
                }
                Text(
                    text = if (settings.syncEnabled) lastText else s.syncNever,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.syncEnabled && settings.lastSyncAt > 0L) colors.ok else MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (syncUi.lastOutcome) {
                    is SyncOutcome.ClockSkew -> {
                        Spacer(Modifier.height(4.dp))
                        Text(s.syncClockSkew, style = MaterialTheme.typography.bodySmall, color = colors.bad)
                    }
                    is SyncOutcome.UpdateRequired -> {
                        Spacer(Modifier.height(4.dp))
                        Text(s.syncUpdateRequired, style = MaterialTheme.typography.bodySmall, color = colors.bad)
                    }
                    else -> syncUi.errorHint?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = colors.bad)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (!settings.syncEnabled) {
                    TactileButton(
                        onClick = {
                            scope.launch {
                                when (val callRes = syncManager.syncNow(manual = true)) {
                                    is AndroidSyncCallResult.NeedsAuthResolution -> {
                                        authLauncher.launch(IntentSenderRequest.Builder(callRes.pendingIntent).build())
                                    }
                                    is AndroidSyncCallResult.Outcome -> if (callRes.outcome is SyncOutcome.Success) {
                                        onShowMessage(s.syncSuccessToast)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.syncSignIn)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TactileButton(
                            onClick = {
                                scope.launch {
                                    when (val callRes = syncManager.syncNow(manual = true)) {
                                        is AndroidSyncCallResult.NeedsAuthResolution -> {
                                            authLauncher.launch(IntentSenderRequest.Builder(callRes.pendingIntent).build())
                                        }
                                        is AndroidSyncCallResult.Outcome -> if (callRes.outcome is SyncOutcome.Success) {
                                            onShowMessage(s.syncSuccessToast)
                                        }
                                    }
                                }
                            },
                            enabled = !syncUi.syncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (syncUi.syncing) s.syncInProgress else s.syncNow)
                        }
                        TactileSecondaryButton(
                            onClick = { syncManager.auth.signOut() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.syncSignOut)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = s.syncDevicesTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (syncUi.devices.isEmpty()) {
                        Text(
                            text = s.syncDevicesEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        syncUi.devices.forEach { dev ->
                            val tag = if (dev.isCurrentDevice) " (bu cihaz)" else ""
                            val sizeKb = (dev.size + 1023L) / 1024L
                            Text(
                                text = "${dev.deviceId}$tag · ${sizeKb} KB · ${dev.modifiedTime.take(16).replace('T', ' ')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { confirmDeleteCloud = true }) {
                        Text(s.syncDeleteCloud, color = colors.bad)
                    }
                }
            }

            if (confirmDeleteCloud) {
                AlertDialog(
                    onDismissRequest = { confirmDeleteCloud = false },
                    title = { Text(s.syncDeleteCloud) },
                    text = { Text(s.syncDeleteCloudConfirm) },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDeleteCloud = false
                            scope.launch {
                                runCatching { syncManager.deleteCloudData() }
                                    .onSuccess { count -> onShowMessage("Buluttan $count dosya silindi.") }
                                    .onFailure { err -> onShowMessage(err.message ?: "Silinemedi.") }
                            }
                        }) { Text(s.actionDelete, color = colors.bad) }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDeleteCloud = false }) { Text(s.actionCancel) }
                    }
                )
            }

            syncUi.pendingFirstConfirm?.let { first ->
                AlertDialog(
                    onDismissRequest = { syncManager.clearPendingDialogs() },
                    title = { Text(s.syncFirstTitle) },
                    text = {
                        Text(
                            "Bu cihazda ${first.localWordCount}, bulutta ${first.remoteWordCount} kelime. " +
                                "Birleşince ${first.mergedWordCount} olacak. Devam etmeden önce güvenlik yedeği alınır."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch {
                                when (val callRes = syncManager.syncNow(manual = true, confirmFirstSync = true)) {
                                    is AndroidSyncCallResult.NeedsAuthResolution -> {
                                        authLauncher.launch(IntentSenderRequest.Builder(callRes.pendingIntent).build())
                                    }
                                    is AndroidSyncCallResult.Outcome -> if (callRes.outcome is SyncOutcome.Success) {
                                        onShowMessage(s.syncSuccessToast)
                                    }
                                }
                            }
                        }) { Text(s.syncNow) }
                    },
                    dismissButton = {
                        TextButton(onClick = { syncManager.clearPendingDialogs() }) { Text(s.actionCancel) }
                    }
                )
            }

            syncUi.pendingLargeDelete?.let { del ->
                AlertDialog(
                    onDismissRequest = { syncManager.clearPendingDialogs() },
                    title = { Text(s.syncLargeDeleteTitle) },
                    text = {
                        Text("${del.localWordCount} kelimeden ${del.deleteCount} tanesi silinecek (${del.remainingCount} kalacak). Devam edilsin mi?")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch {
                                when (
                                    val callRes = syncManager.syncNow(
                                        manual = true,
                                        confirmFirstSync = true,
                                        confirmLargeDelete = true
                                    )
                                ) {
                                    is AndroidSyncCallResult.NeedsAuthResolution -> {
                                        authLauncher.launch(IntentSenderRequest.Builder(callRes.pendingIntent).build())
                                    }
                                    is AndroidSyncCallResult.Outcome -> if (callRes.outcome is SyncOutcome.Success) {
                                        onShowMessage(s.syncSuccessToast)
                                    }
                                }
                            }
                        }) { Text(s.actionDelete, color = colors.bad) }
                    },
                    dismissButton = {
                        TextButton(onClick = { syncManager.clearPendingDialogs() }) { Text(s.actionCancel) }
                    }
                )
            }
        }

        // Aşama 9: Anahtarsız AI Aracısı (eşitlemeden bağımsız) + Gizlilik / Lisanslar
        var showProxyDisclosure by remember { mutableStateOf(false) }
        var showLicensesDialog by remember { mutableStateOf(false) }
        var showPrivacyDialog by remember { mutableStateOf(false) }

        SnapCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(VbIcons.Book, s.legalSectionTitle)
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = s.aiProxyTitle,
                subtitle = s.aiProxyDesc,
                checked = settings.aiProxyEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !settings.aiProxyNoticeSeen) {
                        showProxyDisclosure = true
                    } else {
                        prefs.setAiProxyEnabled(enabled)
                    }
                }
            )
            if (settings.aiProxyEnabled) {
                var proxyUrlText by remember(settings.aiProxyUrl) { mutableStateOf(settings.aiProxyUrl) }
                val proxySignInLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    val auth = aiProxyAuth ?: return@rememberLauncherForActivityResult
                    auth.handleSignInResult(result.data).fold(
                        onSuccess = { onShowMessage("AI aracısı için Google kimliği bağlandı.") },
                        onFailure = { err -> onShowMessage(err.message ?: "Google girişi başarısız.") }
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = proxyUrlText,
                    onValueChange = { proxyUrlText = it },
                    label = { Text("Aracı adresi (HTTPS)") },
                    placeholder = { Text(com.snapword.app.BuildConfig.AI_PROXY_URL.ifBlank { "https://..." }) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileSecondaryButton(
                        onClick = {
                            prefs.setAiProxyUrl(proxyUrlText).fold(
                                onSuccess = { onShowMessage(if (it.isBlank()) "Aracı adresi temizlendi." else "Aracı adresi kaydedildi.") },
                                onFailure = { err -> onShowMessage(err.message ?: "Yalnızca HTTPS aracı adresi kabul edilir.") }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.actionSave)
                    }
                    if (aiProxyAuth != null) {
                        TactileSecondaryButton(
                            onClick = {
                                if (settings.hasAiProxySignIn) {
                                    aiProxyAuth.signOut()
                                    onShowMessage("AI aracısı Google oturumu kapatıldı.")
                                } else {
                                    scope.launch {
                                        aiProxyAuth.createSignInIntent().fold(
                                            onSuccess = { intent ->
                                                proxySignInLauncher.launch(IntentSenderRequest.Builder(intent).build())
                                            },
                                            onFailure = { err ->
                                                onShowMessage(err.message ?: "Google girişi başlatılamadı.")
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (settings.hasAiProxySignIn) s.syncSignOut else s.syncSignIn)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(
                    onClick = { showLicensesDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.licensesButton)
                }
                TactileSecondaryButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.privacySummaryButton)
                }
            }
        }

        if (showProxyDisclosure) {
            AlertDialog(
                onDismissRequest = { showProxyDisclosure = false },
                title = { Text(s.aiProxyTitle) },
                text = { Text(s.aiProxyDisclosure) },
                confirmButton = {
                    TextButton(onClick = {
                        prefs.setAiProxyNoticeSeen(true)
                        prefs.setAiProxyEnabled(true)
                        showProxyDisclosure = false
                    }) { Text(s.actionSave) }
                },
                dismissButton = {
                    TextButton(onClick = { showProxyDisclosure = false }) { Text(s.actionCancel) }
                }
            )
        }

        if (showLicensesDialog) {
            AlertDialog(
                onDismissRequest = { showLicensesDialog = false },
                title = { Text(s.licensesDialogTitle) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.snapword.app.domain.OpenSourceLicenses.items.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${item.name} — ${item.license}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = item.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLicensesDialog = false }) { Text(s.actionClose) }
                }
            )
        }

        if (showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = { showPrivacyDialog = false },
                title = { Text(s.privacySummaryButton) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = com.snapword.app.domain.OpenSourceLicenses.PRIVACY_SUMMARY_TR,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPrivacyDialog = false }) { Text(s.actionClose) }
                }
            )
        }
    }

    if (showPlainImport) {
        AlertDialog(
            onDismissRequest = { showPlainImport = false },
            title = { Text("Düz Metin İçe Aktar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Her satıra bir kelime yaz:\nresilient = dayanıklı\nubiquitous: her yerde bulunan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = plainInput,
                        onValueChange = { plainInput = it },
                        minLines = 5,
                        maxLines = 8,
                        placeholder = { Text("Metni buraya yapıştır...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val raw = plainInput
                        showPlainImport = false
                        plainInput = ""
                        scope.launch {
                            val entries = BackupManager.parsePlainText(raw)
                            if (entries.isEmpty()) {
                                onShowMessage("Geçerli satır bulunamadı.")
                            } else {
                                val res = repository.importWords(entries)
                                if (res.added > 0 && settings.effectiveOnlineEnrichment) {
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                                onShowMessage("Aktarıldı: ${res.added} yeni, ${res.updated} güncel.")
                            }
                        }
                    }
                ) { Text("İçe Aktar") }
            },
            dismissButton = {
                TextButton(onClick = { showPlainImport = false }) { Text(s.actionCancel) }
            }
        )
    }
}

private suspend fun writeTextToUri(
    context: Context,
    uri: Uri,
    build: () -> String
) = withContext(Dispatchers.IO) {
    val content = build()
    val out = context.contentResolver.openOutputStream(uri, "wt")
        ?: throw IOException("Dosya yazma akışı açılamadı.")
    out.use { it.write(content.toByteArray(Charsets.UTF_8)) }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
