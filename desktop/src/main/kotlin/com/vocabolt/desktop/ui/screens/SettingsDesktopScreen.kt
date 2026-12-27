package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val hotkeyState by appState.hotkeyManager.state.collectAsState()
    val captureDiag by appState.selectionCapturer.lastDiagnostic.collectAsState()
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<String?>(null) }
    var recordingHotkey by remember { mutableStateOf(false) }
    var hotkeyWarning by remember { mutableStateOf<String?>(null) }
    var dictMeta by remember { mutableStateOf<DictMeta?>(null) }
    var crashText by remember { mutableStateOf(appState.crashLog.read()) }

    LaunchedEffect(Unit) {
        dictMeta = appState.dictionary.getMeta()
    }

    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("Ayarlar", style = MaterialTheme.typography.headlineLarge)

            // 1. Kısayol & Çeviri
            SectionCard("Kısayol ve Çeviri") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Global kısayol: ${settings.hotkeySpec}", style = MaterialTheme.typography.titleMedium)
                        val statusText = when {
                            hotkeyState.registered -> "Etkin ve hazır"
                            else -> hotkeyState.errorMessage ?: "Kaydedilmedi"
                        }
                        Text(
                            statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hotkeyState.registered) VocaTheme.colors.successGreen else VocaTheme.colors.streakOrange
                        )
                        captureDiag?.let { diag ->
                            Text(
                                "Son deneme: $diag",
                                style = MaterialTheme.typography.bodySmall,
                                color = VocaTheme.colors.subtleText
                            )
                        }
                    }
                    OutlinedButton(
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
                    ) {
                        Text(if (recordingHotkey) "Tuşlara bas..." else "Kısayol Değiştir")
                    }
                }
                hotkeyWarning?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.dangerRed)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotkeySpec.PRESETS.forEach { preset ->
                        FilterChip(
                            selected = settings.hotkeySpec == preset,
                            onClick = {
                                HotkeySpec.parse(preset)?.let {
                                    hotkeyWarning = appState.applyHotkey(it)
                                }
                            },
                            label = { Text(preset) }
                        )
                    }
                }
                ToggleRow("Otomatik kaydet", "Çevirdiğin kelimeler doğrudan deftere eklenir", settings.autoSave, appState.prefs::setAutoSave)
                ToggleRow("Çevrimiçi zenginleştirme", "Örnek cümle ve Gemini AI ile detayları tamamla", settings.onlineEnrichment, appState.prefs::setOnlineEnrichment)
                ToggleRow("Otomatik seslendirme", "Kelime açıldığında İngilizce telaffuzu çal", settings.autoSpeak, appState.prefs::setAutoSpeak)
                Text("Konuşma hızı: ${"%.1f".format(settings.speechRate)}×", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.speechRate,
                    onValueChange = appState.prefs::setSpeechRate,
                    valueRange = 0.6f..1.4f
                )
            }

            // 2. Gemini AI (İsteğe bağlı)
            SectionCard("Gemini AI (İsteğe Bağlı)") {
                Text(
                    when {
                        settings.apiKeyError -> "Anahtar çözülemedi; yeniden gir."
                        settings.apiKeyMemoryOnly -> "Linux/test ortamı: anahtar yalnızca bellekte tutulur, diske yazılmaz."
                        settings.hasApiKey -> "Anahtar Windows DPAPI ile şifrelenerek saklanıyor."
                        else -> "Ücretsiz Gemini API anahtarı eklersen bağlama duyarlı anlam ve örnekler üretilir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.apiKeyError) VocaTheme.colors.dangerRed else VocaTheme.colors.subtleText
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API Anahtarı") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val saved = appState.prefs.setApiKey(apiKeyInput)
                        apiKeyInput = ""
                        testResult = if (saved) "Şifreli olarak kaydedildi." else "Yalnızca bu oturum için belleğe alındı."
                        appState.launchAction("Bekleyen kelimeler yeniden kuyruğa alınamadı.") {
                            appState.repository.requeueFailed()
                            appState.enrichScheduler.clearRateLimitCooldown()
                            appState.enrichScheduler.triggerSweep(includeRecent = true)
                        }
                    }, enabled = apiKeyInput.isNotBlank()) { Text("Kaydet") }
                    OutlinedButton(onClick = {
                        val key = appState.prefs.getApiKey()
                        scope.launch {
                            testResult = "Test ediliyor..."
                            runCatching {
                                GeminiTranslator.testConnection(key, appState.prefs.getModel())
                            }.onSuccess {
                                testResult = "Bağlantı başarılı: $it"
                            }.onFailure {
                                if (it is kotlinx.coroutines.CancellationException) throw it
                                testResult = it.message ?: "Bağlantı başarısız."
                            }
                        }
                    }, enabled = settings.hasApiKey) { Text("Bağlantıyı Test Et") }
                    if (settings.hasApiKey) {
                        TextButton(onClick = {
                            appState.prefs.setApiKey("")
                            testResult = "API anahtarı silindi."
                        }) { Text("Sil") }
                    }
                }
                testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText) }
                Text("Model", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModelCatalog.SUGGESTED_MODELS.forEach { model ->
                        FilterChip(
                            selected = settings.model == model,
                            onClick = {
                                appState.prefs.setModel(model)
                                appState.launchAction("Bekleyen kelimeler yeniden kuyruğa alınamadı.") {
                                    appState.repository.requeueFailed()
                                    appState.enrichScheduler.clearRateLimitCooldown()
                                    appState.enrichScheduler.triggerSweep(includeRecent = true)
                                }
                            },
                            label = { Text(model) }
                        )
                    }
                }
            }

            // 3. Günlük Oturum
            SectionCard("Günlük Oturum") {
                Text("Oturumdaki kelime sayısı", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 12, 20, 30).forEach { n ->
                        FilterChip(selected = settings.sessionSize == n, onClick = { appState.prefs.setSessionSize(n) }, label = { Text("$n") })
                    }
                }
                Text("Günde en fazla yeni kelime", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 3, 5, 10, 20).forEach { n ->
                        FilterChip(selected = settings.newPerDay == n, onClick = { appState.prefs.setNewPerDay(n) }, label = { Text("$n") })
                    }
                }
                ToggleRow("Yazma soruları", "Kapalıyken tüm sorular seçmeli olur", settings.typingQuestions, appState.prefs::setTypingQuestions)
                Text("Günlük hedef: ${settings.dailyGoal} tekrar", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.dailyGoal.toFloat(),
                    onValueChange = { appState.prefs.setDailyGoal(it.toInt()) },
                    valueRange = 5f..50f
                )
            }

            // 4. Telefonla Aktarma ve Yedekleme
            SectionCard("Telefonla Elle Aktarma ve Yedekleme") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        chooseSaveFile("vocabolt_backup.json", "json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı. Başka bir programda açıksa kapatıp tekrar dene.") {
                                val count = appState.backupService.exportJsonToFile(file)
                                appState.showToast("$count kelime JSON olarak dışa aktarıldı.")
                            }
                        }
                    }) { Text("JSON Dışa Aktar") }
                    OutlinedButton(onClick = {
                        chooseOpenFile("json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction("Yedek okunamadı.") {
                                runCatching { appState.backupService.importBackupFromFile(file) }
                                    .onSuccess { (stats, safety) ->
                                        val safetyNote = if (safety != null) " (Önce güvenlik yedeği alındı)" else ""
                                        appState.showToast("${stats.added} yeni, ${stats.updated} güncellenen kelime, ${stats.reviewsAdded} tekrar eklendi$safetyNote.")
                                    }
                                    .onFailure {
                                        if (it is kotlinx.coroutines.CancellationException) throw it
                                        appState.showToast(it.message ?: "Yedek okunamadı.")
                                    }
                            }
                        }
                    }) { Text("JSON İçe Aktar") }
                    OutlinedButton(onClick = {
                        chooseSaveFile("vocabolt_anki.tsv", "tsv", "Anki TSV (*.tsv)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı. Başka bir programda açıksa kapatıp tekrar dene.") {
                                val c = appState.backupService.exportAnkiToFile(file)
                                appState.showToast("$c kelime Anki TSV olarak kaydedildi.")
                            }
                        }
                    }) { Text("Anki TSV") }
                    OutlinedButton(onClick = {
                        chooseSaveFile("vocabolt_export.csv", "csv", "CSV (*.csv)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı. Başka bir programda açıksa kapatıp tekrar dene.") {
                                val c = appState.backupService.exportCsvToFile(file)
                                appState.showToast("$c kelime CSV olarak kaydedildi.")
                            }
                        }
                    }) { Text("CSV") }
                }

                // Haftalık otomatik yedek
                Text(
                    when {
                        settings.backupFolder.isBlank() -> "Haftalık otomatik yedek kapalı (son 4 kopya saklanır)."
                        settings.lastBackupAt == 0L -> "Otomatik yedek açık: ${settings.backupFolder}"
                        else -> "Son otomatik yedek: ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(settings.lastBackupAt))}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VocaTheme.colors.subtleText
                )
                if (settings.backupError.isNotBlank()) {
                    Text(settings.backupError, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.dangerRed)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        chooseFolder()?.let { dir ->
                            appState.prefs.setBackupFolder(dir.absolutePath)
                            appState.launchAction("Yedek alınamadı.") {
                                if (appState.backupService.runAutoBackupNow()) {
                                    appState.showToast("Otomatik yedek açıldı ve ilk kopya alındı.")
                                }
                            }
                        }
                    }) { Text(if (settings.backupFolder.isBlank()) "Otomatik Yedek Klasörü Seç" else "Klasörü Değiştir") }
                    if (settings.backupFolder.isNotBlank()) {
                        TextButton(onClick = {
                            appState.launchAction("Yedek alınamadı.") {
                                val ok = appState.backupService.runAutoBackupNow()
                                appState.showToast(if (ok) "Otomatik yedek alındı." else "Yedek alınamadı.")
                            }
                        }) { Text("Şimdi yedekle") }
                        TextButton(onClick = { appState.prefs.setBackupFolder("") }) { Text("Kapat") }
                    }
                }

                // Plan §6'daki açık sınırlamalar
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Elle aktarma sınırları", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "• Yeni kelimeler ve daha yeni tekrar ilerlemesi karşıya geçer.\n" +
                                "• Silinen kelime karşı cihazda silinmez, sonraki aktarımda geri gelebilir.\n" +
                                "• İki cihazda da olan kelimenin anlamını düzenlersen değişiklik karşı tarafa geçmez.\n" +
                                "• Aynı gün aynı kelimeyi iki cihazda çalışma. Yalnızca son tekrarın ilerlemesi kalır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VocaTheme.colors.subtleText
                        )
                    }
                }
            }

            // 5. Sistem ve Görünüm
            SectionCard("Sistem ve Görünüm") {
                ToggleRow("Windows ile başlat", "Oturum açınca tepside sessizce hazır bekler", settings.launchOnStartup, appState::setLaunchOnStartup)
                Text("Tema", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { appState.prefs.setThemeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                dictMeta?.let { meta ->
                    Text(
                        if (meta.error != null) "Sözlük hatası: ${meta.error}"
                        else "Çevrimdışı sözlük: ${meta.entryCount} kayıt · Sürüm ${meta.version} · Veri klasörü: ${appState.paths.rootDir.absolutePath}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VocaTheme.colors.subtleText
                    )
                }
            }

            crashText?.let { log ->
                SectionCard("Son Çökme Kaydı") {
                    Text(
                        "Kayıt yalnızca bilgisayarında duruyor, hiçbir yere gönderilmez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VocaTheme.colors.subtleText
                    )
                    Text(log.take(1200), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        appState.crashLog.clear()
                        crashText = null
                    }) { Text("Kaydı Sil") }
                }
            }
            Spacer(Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VocaTheme.colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VocaTheme.colors.subtleText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
