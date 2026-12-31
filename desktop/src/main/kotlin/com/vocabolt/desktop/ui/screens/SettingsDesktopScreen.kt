package com.vocabolt.desktop.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.readAtMost
import com.snapword.app.domain.sync.SyncOutcome
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.service.DesktopAuthResult
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbDialog
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDesktopScreen(appState: DesktopAppState) {
    var showWipeDialog by remember { mutableStateOf(false) }
    if (showWipeDialog) {
        VbDialog(
            title = VocaTheme.strings.wipeTitle,
            onDismiss = { showWipeDialog = false },
            dismissText = VocaTheme.strings.actionCancel,
            confirmText = VocaTheme.strings.wipeConfirm,
            destructive = true,
            onConfirm = {
                appState.paths.requestWipe()
                appState.close()
                kotlin.system.exitProcess(0)
            }
        ) {
            Text(VocaTheme.strings.wipeWarning, color = VocaTheme.colors.dim)
        }
    }
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    val syncUi by appState.syncService.uiState.collectAsState()
    val hotkeyState by appState.hotkeyManager.state.collectAsState()
    val writeHotkeyState by appState.hotkeyManager.writeState.collectAsState()
    val captureDiag by appState.selectionCapturer.lastDiagnostic.collectAsState()
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<String?>(null) }
    var recordingHotkey by remember { mutableStateOf(false) }
    var hotkeyWarning by remember { mutableStateOf<String?>(null) }
    var recordingWriteHotkey by remember { mutableStateOf(false) }
    var writeHotkeyWarning by remember { mutableStateOf<String?>(null) }
    var dictMeta by remember { mutableStateOf<DictMeta?>(null) }
    var crashText by remember { mutableStateOf(appState.crashLog.read()) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        dictMeta = appState.dictionary.getMeta()
    }
    LaunchedEffect(settings.syncEnabled) {
        if (settings.syncEnabled) appState.syncService.refreshConnectedDevices()
    }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp), contentAlignment = Alignment.TopStart) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            val s = VocaTheme.strings
            Text(s.tabSettings, style = MaterialTheme.typography.headlineLarge, color = c.text)

            SettingsSection(s.settingsShortcutTranslation) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.setHotkeyGlobal.replace("{hotkey}", settings.hotkeySpec), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(
                            if (hotkeyState.registered) s.setHotkeyReady else hotkeyState.errorMessage ?: s.setHotkeyUnreg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hotkeyState.registered) c.ok else c.accentText
                        )
                        captureDiag?.let { diag ->
                            Text("Son deneme: $diag", style = MaterialTheme.typography.bodySmall, color = c.dim)
                        }
                    }
                    VbButton(
                        text = if (recordingHotkey) s.setHotkeyPress else s.setHotkeyChange,
                        primary = recordingHotkey,
                        onClick = { recordingHotkey = !recordingHotkey },
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (recordingHotkey && ev.type == KeyEventType.KeyDown) {
                                val spec = HotkeySpec.fromAwtKeyCode(
                                    awtCode = ev.key.nativeKeyCode,
                                    ctrl = ev.isCtrlPressed,
                                    shift = ev.isShiftPressed,
                                    alt = ev.isAltPressed,
                                    win = ev.isMetaPressed
                                )
                                if (spec != null) {
                                    recordingHotkey = false
                                    hotkeyWarning = appState.applyHotkey(spec)
                                    true
                                } else false
                            } else false
                        }
                    )
                }
                hotkeyWarning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.bad) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotkeySpec.PRESETS.forEach { preset ->
                        VbChoicePill(
                            text = preset,
                            selected = settings.hotkeySpec == preset,
                            onClick = {
                                HotkeySpec.parse(preset)?.let { hotkeyWarning = appState.applyHotkey(it) }
                            }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${s.writeHotkeyLabel}: ${settings.writeHotkeySpec}", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(
                            if (writeHotkeyState.registered) s.setHotkeyReady else writeHotkeyState.errorMessage ?: s.setHotkeyUnreg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (writeHotkeyState.registered) c.ok else c.accentText
                        )
                    }
                    VbButton(
                        text = if (recordingWriteHotkey) s.setHotkeyPress else s.setHotkeyChange,
                        primary = recordingWriteHotkey,
                        onClick = { recordingWriteHotkey = !recordingWriteHotkey },
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (recordingWriteHotkey && ev.type == KeyEventType.KeyDown) {
                                val spec = HotkeySpec.fromAwtKeyCode(
                                    awtCode = ev.key.nativeKeyCode,
                                    ctrl = ev.isCtrlPressed,
                                    shift = ev.isShiftPressed,
                                    alt = ev.isAltPressed,
                                    win = ev.isMetaPressed
                                )
                                if (spec != null) {
                                    recordingWriteHotkey = false
                                    writeHotkeyWarning = appState.applyWriteHotkey(spec)
                                    true
                                } else false
                            } else false
                        }
                    )
                }
                writeHotkeyWarning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.bad) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotkeySpec.WRITE_PRESETS.forEach { preset ->
                        VbChoicePill(
                            text = preset,
                            selected = settings.writeHotkeySpec == preset,
                            onClick = {
                                HotkeySpec.parse(preset)?.let { writeHotkeyWarning = appState.applyWriteHotkey(it) }
                            }
                        )
                    }
                }
                ToggleRow(s.settingsAutoSave, s.setAutoSaveDesktopSub, settings.autoSave, appState.prefs::setAutoSave)
                ToggleRow(s.settingsSelectionBolt, s.settingsSelectionBoltSub, settings.selectionBoltEnabled, appState.prefs::setSelectionBoltEnabled)
                ToggleRow(s.settingsRecallGate, s.settingsRecallGateSub, settings.recallGateEnabled, appState.prefs::setRecallGateEnabled)
                ToggleRow(s.miniCardShow, s.miniCardTitle, settings.miniCardEnabled, appState.prefs::setMiniCardEnabled)
                if (settings.miniCardEnabled) {
                    ToggleRow(s.miniCardAlwaysOnTop, s.miniCardTitle, settings.miniCardAlwaysOnTop, appState.prefs::setMiniCardAlwaysOnTop)
                }
                ToggleRow(s.settingsOnlineEnrichment, s.setOnlineAndroidSub, settings.effectiveOnlineEnrichment, appState.prefs::setOnlineEnrichment)
                ToggleRow(s.settingsAutoSpeak, s.setAutoSpeakSub, settings.autoSpeak, appState.prefs::setAutoSpeak)
                Text(s.setSpeechRate.replace("{rate}", "${"%.1f".format(settings.speechRate)}×"), style = MaterialTheme.typography.labelMedium, color = c.dim)
                Slider(
                    value = settings.speechRate,
                    onValueChange = appState.prefs::setSpeechRate,
                    valueRange = 0.6f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.raised)
                )
            }

            SettingsSection(s.settingsDailySession) {
                Text(s.setSessionSizeLabel, style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 12, 20, 30).forEach { n ->
                        VbChoicePill("$n", selected = settings.sessionSize == n, onClick = { appState.prefs.setSessionSize(n) })
                    }
                }
                Text(s.setDailyNewLabel, style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 20).forEach { n ->
                        VbChoicePill(
                            text = if (n == 0) s.setUnlimited else "$n",
                            selected = settings.dailyNewLimit == n,
                            onClick = { appState.prefs.setDailyNewLimit(n) }
                        )
                    }
                }
                ToggleRow(s.settingsTypingQuestions, s.setTypingSub, settings.typingQuestions, appState.prefs::setTypingQuestions)
                Text("${s.settingsDailyGoalLabel}: ${settings.dailyGoal}", style = MaterialTheme.typography.labelMedium, color = c.dim)
                Slider(
                    value = settings.dailyGoal.toFloat(),
                    onValueChange = { appState.prefs.setDailyGoal(it.toInt()) },
                    valueRange = 5f..50f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.raised)
                )
                ToggleRow(
                    s.setReminderTray,
                    s.setReminderTraySub,
                    settings.reminderEnabled,
                    appState.prefs::setReminderEnabled
                )
                if (settings.reminderEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(9, 12, 15, 18, 20, 21, 22).forEach { h ->
                            VbChoicePill(
                                text = "${h.toString().padStart(2, '0')}:00",
                                selected = settings.reminderHour == h,
                                onClick = { appState.prefs.setReminderHour(h) }
                            )
                        }
                    }
                }
            }

            var showLeakedHelp by remember { mutableStateOf(false) }
            val maskedHint = remember(settings.hasApiKey, settings.apiKeyError, settings.apiKeyMemoryOnly) {
                appState.prefs.getMaskedApiKeyHint()
            }
            SettingsSection(s.setGeminiOptTitle) {
                Text(
                    when {
                        settings.apiKeyError -> s.setKeyUnreadable
                        settings.apiKeyMemoryOnly -> s.setKeyMemoryDesktop
                        settings.hasApiKey -> s.apiKeySavedHint.replace("{mask}", maskedHint) + " (Windows DPAPI)"
                        else -> s.setGeminiDesktopDesc
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.apiKeyError) c.bad else c.dim
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(s.setGeminiKeyLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text,
                        cursorColor = c.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbButton(
                        text = s.actionSave,
                        enabled = apiKeyInput.isNotBlank(),
                        onClick = {
                            val saved = appState.prefs.setApiKey(apiKeyInput)
                            apiKeyInput = ""
                            testResult = if (saved) s.setKeyEncryptedSaved else s.setKeySavedMem
                            if (appState.prefs.settings.value.effectiveOnlineEnrichment) {
                                appState.launchAction(s.setRequeuePendingErr) {
                                    appState.repository.requeueFailed()
                                    appState.enrichScheduler.clearRateLimitCooldown()
                                    appState.enrichScheduler.triggerSweep(includeRecent = true)
                                }
                            }
                        }
                    )
                    VbButton(
                        text = s.settingsTestConnection,
                        primary = false,
                        enabled = settings.hasApiKey,
                        onClick = {
                            val key = appState.prefs.getApiKey()
                            scope.launch {
                                testResult = "Test ediliyor…"
                                runCatching {
                                    GeminiTranslator.testConnection(key, appState.prefs.getModel())
                                }.onSuccess { displayName ->
                                    testResult = s.setConnOk.replace("{model}", displayName)
                                }.onFailure {
                                    if (it is CancellationException) throw it
                                    testResult = it.message ?: s.setConnFail
                                }
                            }
                        }
                    )
                    if (settings.hasApiKey) {
                        VbTextButton(s.apiKeyDelete, destructive = true, onClick = {
                            appState.prefs.setApiKey("")
                            testResult = s.setKeyRemoved
                        })
                    }
                    VbTextButton(s.apiKeyLeakedTitle, onClick = { showLeakedHelp = !showLeakedHelp })
                }
                if (showLeakedHelp) {
                    Text(s.apiKeyLeakedBody, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.dim) }
                Text("Model", style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModelCatalog.SUGGESTED_MODELS.forEach { model ->
                        VbChoicePill(
                            text = model,
                            selected = settings.model == model,
                            onClick = {
                                appState.prefs.setModel(model)
                                if (appState.prefs.settings.value.effectiveOnlineEnrichment) {
                                    appState.launchAction(s.setRequeuePendingErr) {
                                        appState.repository.requeueFailed()
                                        appState.enrichScheduler.clearRateLimitCooldown()
                                        appState.enrichScheduler.triggerSweep(includeRecent = true)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            SettingsSection(s.settingsBackupTitle) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbButton(s.setTransferBtn, primary = true, onClick = {
                        chooseSaveFile("boltfolio_defter.vocabolt", "vocabolt", s.setTransferFilter)?.let { file ->
                            appState.launchAction(s.setWriteFileErr) {
                                val count = appState.backupService.exportJsonToFile(file)
                                appState.showToast("$count kelime ve paketlerin .vocabolt olarak kaydedildi.")
                            }
                        }
                    })
                    VbButton(s.actionOpenFile, primary = false, onClick = {
                        chooseOpenFile("vocabolt", "Boltfolio / Yedek (*.vocabolt, *.json)")?.let { file ->
                            appState.launchAction(s.packsFileReadErr) {
                                runCatching {
                                    val bytes = file.readAtMost(com.snapword.app.domain.BackupManager.MAX_BACKUP_BYTES)
                                    val parsed = com.snapword.app.domain.BackupManager.parseVocaboltFile(bytes.decodeToString())
                                    when (parsed) {
                                        is com.snapword.app.domain.VocaboltFile.NotebookFile -> {
                                            val (stats, safety) = appState.backupService.importNotebookBackup(parsed.backup)
                                            val note = if (safety != null) s.packsSafetyBackupNote else ""
                                            val pCount = parsed.backup.packs.size
                                            val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                                            val truncSuffix = if (parsed.backup.truncatedFieldCount > 0) s.packsTruncatedNote.replace("{count}", parsed.backup.truncatedFieldCount.toString()) else ""
                                            appState.showToast(s.setImportDesktopSummary.replace("{added}", stats.added.toString()).replace("{updated}", stats.updated.toString()).replace("{reviews}", stats.reviewsAdded.toString()).replace("{extra}", pSuffix + note + truncSuffix))
                                        }
                                        is com.snapword.app.domain.VocaboltFile.PackFile -> {
                                            appState.pendingPackImportFile = parsed
                                            appState.selectedTab = com.vocabolt.desktop.ui.DesktopTab.PACKS
                                        }
                                    }
                                }.onFailure {
                                    if (it is CancellationException) throw it
                                    appState.showToast(it.message ?: s.packsFileReadErr)
                                }
                            }
                        }
                    })
                    VbButton(s.setJsonExport, primary = false, onClick = {
                        chooseSaveFile("boltfolio_backup.json", "json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction(s.setWriteFileErr) {
                                val count = appState.backupService.exportJsonToFile(file)
                                appState.showToast(s.setJsonExportDone.replace("{count}", count.toString()))
                            }
                        }
                    })
                    VbButton(s.setJsonImport, primary = false, onClick = {
                        chooseOpenFile("json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction(s.setBackupReadErr) {
                                runCatching { appState.backupService.importBackupFromFile(file) }
                                    .onSuccess { (stats, safety) ->
                                        val note = if (safety != null) s.packsSafetyBackupNote else ""
                                        appState.showToast(s.setImportDesktopSummary.replace("{added}", stats.added.toString()).replace("{updated}", stats.updated.toString()).replace("{reviews}", stats.reviewsAdded.toString()).replace("{extra}", note))
                                    }
                                    .onFailure {
                                        if (it is CancellationException) throw it
                                        appState.showToast(it.message ?: s.setBackupReadErr)
                                    }
                            }
                        }
                    })
                    VbButton("Anki TSV", primary = false, onClick = {
                        chooseSaveFile("boltfolio_anki.tsv", "tsv", "Anki TSV (*.tsv)")?.let { file ->
                            appState.launchAction(s.setWriteFileErr) {
                                val count = appState.backupService.exportAnkiToFile(file)
                                appState.showToast("$count kelime Anki TSV olarak kaydedildi.")
                            }
                        }
                    })
                    VbButton("CSV", primary = false, onClick = {
                        chooseSaveFile("boltfolio_export.csv", "csv", "CSV (*.csv)")?.let { file ->
                            appState.launchAction(s.setWriteFileErr) {
                                val count = appState.backupService.exportCsvToFile(file)
                                appState.showToast("$count kelime CSV olarak kaydedildi.")
                            }
                        }
                    })
                }
                Text(
                    when {
                        settings.backupFolder.isBlank() -> s.setAutoBackupOff
                        settings.lastBackupAt == 0L -> s.setAutoBackupOn.replace("{folder}", settings.backupFolder)
                        else -> "Son otomatik yedek: ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(settings.lastBackupAt))}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                if (settings.backupError.isNotBlank()) {
                    Text(settings.backupError, style = MaterialTheme.typography.bodySmall, color = c.bad)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    VbButton(
                        text = if (settings.backupFolder.isBlank()) s.setAutoBackupPick else s.setAutoBackupChange,
                        primary = false,
                        onClick = {
                            chooseFolder()?.let { dir ->
                                appState.prefs.setBackupFolder(dir.absolutePath)
                                appState.launchAction(s.setAutoBackupFail) {
                                    if (appState.backupService.runAutoBackupNow()) {
                                        appState.showToast(s.setAutoBackupStarted)
                                    }
                                }
                            }
                        }
                    )
                    if (settings.backupFolder.isNotBlank()) {
                        VbTextButton(s.setBackupNow, onClick = {
                            appState.launchAction(s.setAutoBackupFail) {
                                val ok = appState.backupService.runAutoBackupNow()
                                appState.showToast(if (ok) s.setAutoBackupDone else s.setAutoBackupFail)
                            }
                        })
                        VbTextButton("Kapat", destructive = true, onClick = { appState.prefs.setBackupFolder("") })
                    }
                }
            }

            SettingsSection(s.settingsSystemAppearance) {
                ToggleRow(s.settingsTeacherMode, s.settingsTeacherModeDesc, settings.teacherMode, appState.prefs::setTeacherMode)
                ToggleRow(s.settingsLaunchStartup, s.setStartupSub, settings.launchOnStartup, appState::setLaunchOnStartup)
                ToggleRow(s.settingsBrowserBridge, s.settingsBrowserBridgeDesc, settings.browserBridgeEnabled, appState::setBrowserBridgeEnabled)
                Text(VocaTheme.strings.settingsLanguageTitle, style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.snapword.app.domain.AppLanguage.entries.forEach { lang ->
                        VbChoicePill(
                            text = VocaTheme.strings.label(lang),
                            selected = settings.appLanguage == lang,
                            onClick = { appState.prefs.setAppLanguage(lang) }
                        )
                    }
                }
                Text(VocaTheme.strings.settingsThemeTitle, style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        VbChoicePill(
                            text = VocaTheme.strings.label(mode),
                            selected = settings.themeMode == mode,
                            onClick = { appState.prefs.setThemeMode(mode) }
                        )
                    }
                }
                dictMeta?.let { meta ->
                    Text(
                        if (meta.error != null) s.setDictErr.replace("{err}", meta.error.orEmpty())
                        else s.setDictDesktopInfo.replace("{count}", meta.entryCount.toString()).replace("{ver}", meta.version) +
                            "Kaynak: Wiktionary (Kaikki.org, CC BY-SA 4.0), WikDict (CC BY-SA 4.0), Tatoeba (CC BY 2.0) · Kapsama: hermitdave/FrequencyWords\n" +
                            s.setDataDir.replace("{path}", appState.paths.rootDir.absolutePath),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
                Text(s.wipeInfo, style = MaterialTheme.typography.bodySmall, color = c.dim)
                VbTextButton(s.wipeTitle, destructive = true, onClick = { showWipeDialog = true })
            }

            SettingsSection(s.syncSectionTitle) {
                Text(s.syncSectionDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
                val configured = appState.driveAuth.isConfigured()
                var oauthIdInput by remember(settings.customOAuthClientId) { mutableStateOf(settings.customOAuthClientId) }
                var oauthSecretInput by remember { mutableStateOf("") }

                if (!configured) {
                    Text(s.syncOauthSetupHint, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                    OutlinedTextField(
                        value = oauthIdInput,
                        onValueChange = { oauthIdInput = it },
                        label = { Text(s.syncOauthClientId) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = oauthSecretInput,
                        onValueChange = { oauthSecretInput = it },
                        label = { Text(s.syncOauthClientSecret) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbButton(
                            text = s.syncOauthSaveBtn,
                            primary = true,
                            enabled = oauthIdInput.isNotBlank(),
                            onClick = {
                                appState.prefs.setCustomOAuthClientId(oauthIdInput)
                                if (oauthSecretInput.isNotBlank()) {
                                    appState.secretStore.setCustomOAuthClientSecret(oauthSecretInput)
                                    oauthSecretInput = ""
                                }
                                appState.showToast(s.syncOauthSavedToast)
                            }
                        )
                    }
                } else {
                    val lastText = if (settings.lastSyncAt > 0L) {
                        "${s.syncLastAt} ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.lastSyncAt))}"
                    } else {
                        "${s.syncLastAt} ${s.syncNever}"
                    }
                    val signedIn = settings.syncEnabled && appState.driveAuth.isSignedIn()
                    Text(
                        if (signedIn) lastText else s.syncNever,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (signedIn && settings.lastSyncAt > 0L) c.ok else c.dim
                    )
                    when (syncUi.lastOutcome) {
                        is SyncOutcome.ClockSkew -> Text(s.syncClockSkew, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                        is SyncOutcome.UpdateRequired -> Text(s.syncUpdateRequired, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                        else -> syncUi.errorHint?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!signedIn) {
                            VbButton(
                                text = s.syncSignIn,
                                primary = true,
                                onClick = {
                                    scope.launch {
                                        when (val authRes = appState.driveAuth.signInInteractive()) {
                                            is DesktopAuthResult.Success -> {
                                                val syncRes = appState.syncService.syncNow(manual = true)
                                                if (syncRes is SyncOutcome.Success) {
                                                    appState.showToast(s.syncSuccessToast)
                                                }
                                            }
                                            is DesktopAuthResult.NotConfigured -> appState.showToast(authRes.message)
                                            is DesktopAuthResult.Failed -> appState.showToast(authRes.message)
                                        }
                                    }
                                }
                            )
                        } else {
                            VbButton(
                                text = if (syncUi.syncing) s.syncInProgress else s.syncNow,
                                primary = true,
                                enabled = !syncUi.syncing,
                                onClick = {
                                    scope.launch {
                                        val res = appState.syncService.syncNow(manual = true)
                                        if (res is SyncOutcome.Success) {
                                            appState.showToast(s.syncSuccessToast)
                                        }
                                    }
                                }
                            )
                            VbButton(
                                text = s.syncSignOut,
                                onClick = {
                                    scope.launch {
                                        appState.driveAuth.signOut()
                                    }
                                }
                            )
                            VbTextButton(
                                text = s.syncDeleteCloud,
                                destructive = true,
                                onClick = { confirmDeleteCloud = true }
                            )
                        }
                        if (settings.customOAuthClientId.isNotBlank()) {
                            VbTextButton(
                                text = s.syncOauthClearBtn,
                                destructive = true,
                                onClick = {
                                    scope.launch {
                                        if (signedIn) appState.driveAuth.signOut()
                                        appState.prefs.setCustomOAuthClientId("")
                                        appState.secretStore.setCustomOAuthClientSecret("")
                                    }
                                }
                            )
                        }
                    }
                    if (signedIn) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(s.syncDevicesTitle, style = MaterialTheme.typography.labelMedium, color = c.text)
                            if (syncUi.devices.isEmpty()) {
                                Text(s.syncDevicesEmpty, style = MaterialTheme.typography.bodySmall, color = c.dim)
                            } else {
                                syncUi.devices.forEach { dev ->
                                    val tag = if (dev.isCurrentDevice) " (bu cihaz)" else ""
                                    val sizeKb = (dev.size + 1023L) / 1024L
                                    Text(
                                        "${dev.deviceId}$tag · ${sizeKb} KB · ${dev.modifiedTime.take(16).replace('T', ' ')}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.dim
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection(s.legalSectionTitle) {
                var showProxyDisclosure by remember { mutableStateOf(false) }
                var showLicensesDialog by remember { mutableStateOf(false) }
                var showPrivacyDialog by remember { mutableStateOf(false) }

                ToggleRow(
                    title = s.aiProxyTitle,
                    subtitle = s.aiProxyDesc,
                    checked = settings.aiProxyEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !settings.aiProxyNoticeSeen) {
                            showProxyDisclosure = true
                        } else {
                            appState.prefs.setAiProxyEnabled(enabled)
                        }
                    }
                )
                if (settings.aiProxyEnabled) {
                    var proxyUrlText by remember(settings.aiProxyUrl) { mutableStateOf(settings.aiProxyUrl) }
                    var proxySignedIn by remember { mutableStateOf(appState.aiProxyAuth.isSignedIn()) }
                    androidx.compose.material3.OutlinedTextField(
                        value = proxyUrlText,
                        onValueChange = { proxyUrlText = it },
                        label = { Text(s.setProxyUrlLabel) },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbButton(
                            text = s.actionSave,
                            onClick = {
                                appState.prefs.setAiProxyUrl(proxyUrlText).fold(
                                    onSuccess = { appState.showToast(if (it.isBlank()) s.setProxyUrlCleared else s.setProxyUrlSaved) },
                                    onFailure = { err -> appState.showToast(err.message ?: s.setProxyHttpsOnly) }
                                )
                            }
                        )
                        VbButton(
                            text = if (proxySignedIn) s.syncSignOut else s.syncSignIn,
                            onClick = {
                                scope.launch {
                                    if (proxySignedIn) {
                                        appState.aiProxyAuth.signOut()
                                        proxySignedIn = false
                                        appState.showToast(s.setProxySignedOut)
                                    } else {
                                        when (val authRes = appState.aiProxyAuth.signInInteractive()) {
                                            is DesktopAuthResult.Success -> {
                                                proxySignedIn = true
                                                appState.showToast(s.setProxyConnected)
                                            }
                                            is DesktopAuthResult.NotConfigured -> appState.showToast(authRes.message)
                                            is DesktopAuthResult.Failed -> appState.showToast(authRes.message)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbButton(text = s.licensesButton, onClick = { showLicensesDialog = true })
                    VbButton(text = s.privacySummaryButton, onClick = { showPrivacyDialog = true })
                }

                if (showProxyDisclosure) {
                    AlertDialog(
                        onDismissRequest = { showProxyDisclosure = false },
                        title = { Text(s.aiProxyTitle) },
                        text = { Text(s.aiProxyDisclosure) },
                        confirmButton = {
                            VbButton(
                                text = s.actionSave,
                                primary = true,
                                onClick = {
                                    appState.prefs.setAiProxyNoticeSeen(true)
                                    appState.prefs.setAiProxyEnabled(true)
                                    showProxyDisclosure = false
                                }
                            )
                        },
                        dismissButton = {
                            VbTextButton(text = s.actionCancel, onClick = { showProxyDisclosure = false })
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
                                        Text("${item.name} — ${item.license}", style = MaterialTheme.typography.labelLarge, color = c.text)
                                        Text(item.summary, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                        Text(item.url, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            VbButton(text = s.actionClose, onClick = { showLicensesDialog = false })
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
                                    com.snapword.app.domain.OpenSourceLicenses.PRIVACY_SUMMARY_TR,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text
                                )
                            }
                        },
                        confirmButton = {
                            VbButton(text = s.actionClose, onClick = { showPrivacyDialog = false })
                        }
                    )
                }
            }

            crashText?.let { log ->
                SettingsSection(s.setCrashLogTitle) {
                    Text(s.setCrashLogDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    Text(log.take(1200), style = MaterialTheme.typography.bodySmall, color = c.text)
                    VbTextButton(s.actionDeleteLog, destructive = true, onClick = {
                        appState.crashLog.clear()
                        crashText = null
                    })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmDeleteCloud) {
        val s = VocaTheme.strings
        AlertDialog(
            onDismissRequest = { confirmDeleteCloud = false },
            title = { Text(s.syncDeleteCloud) },
            text = { Text(s.syncDeleteCloudConfirm) },
            confirmButton = {
                VbButton(
                    text = s.actionDelete,
                    onClick = {
                        confirmDeleteCloud = false
                        scope.launch {
                            runCatching { appState.syncService.deleteCloudData() }
                                .onSuccess { count -> appState.showToast("Buluttan $count dosya silindi.") }
                                .onFailure { err -> appState.showToast(err.message ?: "Silinemedi.") }
                        }
                    }
                )
            },
            dismissButton = {
                VbTextButton(text = s.actionCancel, onClick = { confirmDeleteCloud = false })
            }
        )
    }

    syncUi.pendingFirstConfirm?.let { first ->
        val s = VocaTheme.strings
        AlertDialog(
            onDismissRequest = { appState.syncService.clearPendingDialogs() },
            title = { Text(s.syncFirstTitle) },
            text = {
                Text(
                    "Bu cihazda ${first.localWordCount}, bulutta ${first.remoteWordCount} kelime. " +
                        s.setSyncMergeNote.replace("{count}", first.mergedWordCount.toString())
                )
            },
            confirmButton = {
                VbButton(
                    text = s.syncNow,
                    primary = true,
                    onClick = {
                        scope.launch {
                            val res = appState.syncService.syncNow(manual = true, confirmFirstSync = true)
                            if (res is SyncOutcome.Success) appState.showToast(s.syncSuccessToast)
                        }
                    }
                )
            },
            dismissButton = {
                VbTextButton(text = s.actionCancel, onClick = { appState.syncService.clearPendingDialogs() })
            }
        )
    }

    syncUi.pendingLargeDelete?.let { del ->
        val s = VocaTheme.strings
        AlertDialog(
            onDismissRequest = { appState.syncService.clearPendingDialogs() },
            title = { Text(s.syncLargeDeleteTitle) },
            text = {
                Text("${del.localWordCount} kelimeden ${del.deleteCount} tanesi silinecek (${del.remainingCount} kalacak). Devam edilsin mi?")
            },
            confirmButton = {
                VbButton(
                    text = s.actionDelete,
                    onClick = {
                        scope.launch {
                            val res = appState.syncService.syncNow(
                                manual = true,
                                confirmFirstSync = true,
                                confirmLargeDelete = true
                            )
                            if (res is SyncOutcome.Success) appState.showToast(s.syncSuccessToast)
                        }
                    }
                )
            },
            dismissButton = {
                VbTextButton(text = s.actionCancel, onClick = { appState.syncService.clearPendingDialogs() })
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val c = VocaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        content()
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = c.line, thickness = 1.dp)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = VocaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.dim,
                uncheckedTrackColor = c.raised,
                uncheckedBorderColor = c.line
            )
        )
    }
}

private fun chooseSaveFile(defaultName: String, ext: String, description: String): File? {
    val chooser = JFileChooser().apply {
        selectedFile = File(defaultName)
        fileFilter = FileNameExtensionFilter(description, ext)
    }
    return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
        val f = chooser.selectedFile
        if (f.name.endsWith(".$ext", ignoreCase = true)) f else File(f.parentFile, "${f.name}.$ext")
    } else null
}

private fun chooseOpenFile(ext: String, description: String): File? {
    val chooser = JFileChooser().apply {
        fileFilter = FileNameExtensionFilter(description, ext)
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

private fun chooseFolder(): File? {
    val chooser = JFileChooser().apply {
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
