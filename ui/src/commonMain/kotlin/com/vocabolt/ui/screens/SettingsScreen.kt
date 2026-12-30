package com.vocabolt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.OpenSourceLicenses
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.sync.SyncOutcome
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbIcons
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalLayoutApi::class, kotlin.time.ExperimentalTime::class)
@Composable
fun SettingsScreen(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by host.settings.collectAsState()

    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var testingConnection by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var leakedHelpOpen by remember { mutableStateOf(false) }
    var proxyDisclosureOpen by remember { mutableStateOf(false) }
    var licensesOpen by remember { mutableStateOf(false) }
    var privacyOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        VbSectionCard {
            Text(s.settingsLanguageTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    VbChoicePill(
                        text = s.label(lang),
                        selected = settings.appLanguage == lang,
                        onClick = { host.setAppLanguage(lang) }
                    )
                }
            }
            HorizontalDivider(color = c.line)
            Text(s.settingsThemeTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    VbChoicePill(
                        text = s.label(mode),
                        selected = settings.themeMode == mode,
                        onClick = { host.setThemeMode(mode) }
                    )
                }
            }
        }

        VbSectionCard {
            Text("Çalışma ve arama", style = MaterialTheme.typography.titleMedium, color = c.text)
            SettingSwitchRow(s.settingsOnlineEnrichment, settings.onlineEnrichment) { host.setOnlineEnrichment(it) }
            SettingSwitchRow(s.settingsRecallGate, settings.recallGateEnabled) { host.setRecallGateEnabled(it) }
            SettingSwitchRow(s.settingsTeacherMode, settings.teacherMode) { host.setTeacherMode(it) }
            SettingSwitchRow(s.settingsAutoSave, settings.autoSave) { host.setAutoSave(it) }
            SettingSwitchRow(s.settingsAutoSpeak, settings.autoSpeak) { host.setAutoSpeak(it) }
            SettingSwitchRow(s.settingsTypingQuestions, settings.typingQuestions) { host.setTypingQuestions(it) }

            HorizontalDivider(color = c.line)
            Text("${s.settingsDailyGoalLabel}: ${settings.dailyGoal}", style = MaterialTheme.typography.labelLarge, color = c.text)
            Slider(
                value = settings.dailyGoal.toFloat(),
                onValueChange = { host.setDailyGoal(it.toInt()) },
                valueRange = 5f..50f,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
            )

            Text("${s.settingsDailySession}: ${settings.sessionSize}", style = MaterialTheme.typography.labelLarge, color = c.text)
            Slider(
                value = settings.sessionSize.toFloat(),
                onValueChange = { host.setSessionSize(it.toInt()) },
                valueRange = 6f..30f,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
            )

            Text(
                text = "Günlük yeni kelime sınırı: ${if (settings.dailyNewLimit == 0) "Sınırsız" else settings.dailyNewLimit}",
                style = MaterialTheme.typography.labelLarge,
                color = c.text
            )
            Slider(
                value = settings.dailyNewLimit.toFloat(),
                onValueChange = { host.setDailyNewLimit(it.toInt()) },
                valueRange = 0f..50f,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Konuşma hızı", style = MaterialTheme.typography.labelLarge, color = c.text)
                IconButton(onClick = { host.speak("vocabulary") }) {
                    Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.accentText)
                }
            }
            Slider(
                value = settings.speechRate,
                onValueChange = { host.setSpeechRate(it) },
                valueRange = 0.35f..0.7f,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
            )

            HorizontalDivider(color = c.line)
            SettingSwitchRow("Günlük hatırlatıcı", settings.reminderEnabled) { host.setReminderEnabled(it) }
            if (settings.reminderEnabled) {
                Text("Saat: ${settings.reminderHour.toString().padStart(2, '0')}:00", style = MaterialTheme.typography.labelLarge, color = c.dim)
                Slider(
                    value = settings.reminderHour.toFloat(),
                    onValueChange = { host.setReminderHour(it.toInt()) },
                    valueRange = 0f..23f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
                )
            }
        }

        VbSectionCard {
            Text("Gemini AI (Keychain)", style = MaterialTheme.typography.titleMedium, color = c.text)
            if (settings.hasApiKey && settings.apiKeyMaskedHint.isNotBlank()) {
                Text(
                    text = s.apiKeySavedHint.replace("{mask}", settings.apiKeyMaskedHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.accentText
                )
            }
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("API Anahtarı") },
                placeholder = { if (settings.hasApiKey) Text(settings.apiKeyMaskedHint.ifBlank { "••••" }) },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) VbIcons.VisibilityOff else VbIcons.Visibility,
                            contentDescription = null,
                            tint = c.dim
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.line,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelCatalog.SUGGESTED_MODELS.forEach { m ->
                    VbChoicePill(
                        text = m,
                        selected = settings.model == m,
                        onClick = { host.setModel(m) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VbPrimaryButton(
                    text = s.actionSave,
                    enabled = apiKeyInput.isNotBlank(),
                    onClick = {
                        val ok = host.setApiKey(apiKeyInput.trim())
                        if (ok) apiKeyInput = ""
                        host.showToast(if (ok) "API anahtarı Keychain'e kaydedildi." else "API anahtarı kaydedilemedi.")
                    },
                    modifier = Modifier.weight(1f)
                )
                VbSecondaryButton(
                    text = if (testingConnection) "Test…" else s.settingsTestConnection,
                    enabled = !testingConnection,
                    onClick = {
                        val keyToTest = apiKeyInput.trim().ifBlank { host.getApiKey() }
                        testingConnection = true
                        testStatus = null
                        host.testGeminiConnection(keyToTest, settings.model) { res ->
                            testingConnection = false
                            testStatus = res.fold(
                                onSuccess = { "Bağlandı: $it" },
                                onFailure = { it.message ?: "Bağlantı hatası" }
                            )
                        }
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VbTextButton(text = s.apiKeyLeakedTitle, onClick = { leakedHelpOpen = true })
                if (settings.hasApiKey) {
                    VbTextButton(
                        text = s.apiKeyDelete,
                        destructive = true,
                        onClick = {
                            host.setApiKey("")
                            apiKeyInput = ""
                            host.showToast("API anahtarı silindi.")
                        }
                    )
                }
            }
            if (!testStatus.isNullOrBlank()) {
                Text(testStatus.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.accentText)
            }
            HorizontalDivider(color = c.line)
            SettingSwitchRow(s.aiProxyTitle, settings.aiProxyEnabled) { enabled ->
                if (enabled && !settings.aiProxyNoticeSeen) {
                    proxyDisclosureOpen = true
                } else {
                    host.setAiProxyEnabled(enabled)
                }
            }
            Text(s.aiProxyDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
            if (settings.aiProxyEnabled) {
                var proxyUrlText by remember(settings.aiProxyUrl) { mutableStateOf(settings.aiProxyUrl) }
                OutlinedTextField(
                    value = proxyUrlText,
                    onValueChange = { proxyUrlText = it },
                    label = { Text("Aracı adresi (HTTPS)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbSecondaryButton(
                        text = s.actionSave,
                        onClick = {
                            host.setAiProxyUrl(proxyUrlText).fold(
                                onSuccess = { host.showToast(if (it.isBlank()) "Aracı adresi temizlendi." else "Aracı adresi kaydedildi.") },
                                onFailure = { err -> host.showToast(err.message ?: "Yalnızca HTTPS aracı adresi kabul edilir.") }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    VbSecondaryButton(
                        text = if (settings.hasAiProxySignIn) s.syncSignOut else s.syncSignIn,
                        onClick = {
                            if (settings.hasAiProxySignIn) host.signOutAiProxy() else host.signInAiProxy()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val syncUi by host.syncState.collectAsState()
        var confirmDeleteCloud by remember { mutableStateOf(false) }

        VbSectionCard {
            Text(s.syncSectionTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            Text(s.syncSectionDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
            val lastSyncText = if (settings.lastSyncAt > 0L) {
                val dt = Instant.fromEpochMilliseconds(settings.lastSyncAt)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                "${dt.date} ${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
            } else s.syncNever
            Text("${s.syncLastAt} $lastSyncText", style = MaterialTheme.typography.bodySmall, color = c.dim)
            when (syncUi.lastOutcome) {
                is SyncOutcome.ClockSkew -> Text(s.syncClockSkew, style = MaterialTheme.typography.bodySmall, color = c.bad)
                is SyncOutcome.UpdateRequired -> Text(s.syncUpdateRequired, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                else -> syncUi.errorHint?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
            }
            if (!settings.syncEnabled) {
                VbPrimaryButton(
                    text = s.syncSignIn,
                    onClick = { host.signInDriveAndSync() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbPrimaryButton(
                        text = if (syncUi.syncing) s.syncInProgress else s.syncNow,
                        enabled = !syncUi.syncing,
                        onClick = { host.syncDriveNow() }
                    )
                    VbSecondaryButton(
                        text = s.syncSignOut,
                        onClick = { host.signOutDrive() }
                    )
                    VbTextButton(
                        text = s.syncDeleteCloud,
                        destructive = true,
                        onClick = { confirmDeleteCloud = true }
                    )
                }
                Text(s.syncDevicesTitle, style = MaterialTheme.typography.labelLarge, color = c.text)
                if (syncUi.devices.isEmpty()) {
                    Text(s.syncDevicesEmpty, style = MaterialTheme.typography.bodySmall, color = c.dim)
                } else {
                    syncUi.devices.forEach { dev ->
                        val tag = if (dev.isCurrentDevice) " (bu cihaz)" else ""
                        val sizeKb = (dev.size + 1023L) / 1024L
                        Text(
                            text = "${dev.deviceId}$tag · ${sizeKb} KB · ${dev.modifiedTime.take(16).replace('T', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.dim
                        )
                    }
                }
            }
        }

        if (confirmDeleteCloud) {
            AlertDialog(
                onDismissRequest = { confirmDeleteCloud = false },
                containerColor = c.panel,
                title = { Text(s.syncDeleteCloud, color = c.text) },
                text = { Text(s.syncDeleteCloudConfirm, style = MaterialTheme.typography.bodyMedium, color = c.dim) },
                dismissButton = { VbTextButton(text = s.actionCancel, onClick = { confirmDeleteCloud = false }) },
                confirmButton = {
                    VbTextButton(
                        text = s.actionDelete,
                        destructive = true,
                        onClick = {
                            confirmDeleteCloud = false
                            host.deleteDriveCloudData()
                        }
                    )
                }
            )
        }

        syncUi.pendingFirstConfirm?.let { info ->
            AlertDialog(
                onDismissRequest = { host.clearSyncDialogs() },
                containerColor = c.panel,
                title = { Text(s.syncFirstTitle, color = c.text) },
                text = {
                    Text(
                        "Bu cihazda ${info.localWordCount} kelime, bulutta ${info.remoteDeviceCount} cihazdan ${info.remoteWordCount} kelime var. Birleşince toplam ${info.mergedWordCount} kelime olacak.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                },
                dismissButton = { VbTextButton(text = s.actionCancel, onClick = { host.clearSyncDialogs() }) },
                confirmButton = {
                    VbPrimaryButton(
                        text = s.actionSave,
                        onClick = { host.syncDriveNow(confirmFirstSync = true) }
                    )
                }
            )
        }

        syncUi.pendingLargeDelete?.let { del ->
            AlertDialog(
                onDismissRequest = { host.clearSyncDialogs() },
                containerColor = c.panel,
                title = { Text(s.syncLargeDeleteTitle, color = c.text) },
                text = {
                    Text(
                        "${del.localWordCount} kelimeden ${del.deleteCount} tanesi silinecek (${del.remainingCount} kalacak). Devam edilsin mi?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                },
                dismissButton = { VbTextButton(text = s.actionCancel, onClick = { host.clearSyncDialogs() }) },
                confirmButton = {
                    VbTextButton(
                        text = s.actionDelete,
                        destructive = true,
                        onClick = { host.syncDriveNow(confirmFirstSync = true, confirmLargeDelete = true) }
                    )
                }
            )
        }

        VbSectionCard {
            Text(s.settingsBackupTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            VbPrimaryButton(
                text = s.actionTransferNotebook,
                onClick = { host.exportNotebook() },
                modifier = Modifier.fillMaxWidth()
            )
            VbSecondaryButton(
                text = "Yedeği başka yere kaydet",
                onClick = { host.saveBackupCopy() },
                modifier = Modifier.fillMaxWidth()
            )
            VbSecondaryButton(
                text = s.actionOpenFile,
                onClick = { host.pickImportFile() },
                modifier = Modifier.fillMaxWidth()
            )
            VbSecondaryButton(
                text = "Şimdi yedekle",
                onClick = { host.runBackupNow() },
                modifier = Modifier.fillMaxWidth()
            )
            val lastBackupText = if (settings.lastAutoBackupAt > 0L) {
                Instant.fromEpochMilliseconds(settings.lastAutoBackupAt)
                    .toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
            } else "Henüz yok"
            Text(
                text = "Son otomatik yedek: $lastBackupText\nHaftalık yedekler Dosyalar → iPhone'umda → VocaBolt klasörüne yazılır. Uygulamayı silersen klasör de silineceğinden düzenli olarak başka yere kaydet.",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
        }

        VbSectionCard {
            Text(s.legalSectionTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            VbSecondaryButton(
                text = s.licensesButton,
                onClick = { licensesOpen = true },
                modifier = Modifier.fillMaxWidth()
            )
            VbSecondaryButton(
                text = s.privacySummaryButton,
                onClick = { privacyOpen = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        VbSectionCard {
            Text("Apple Kısayollar ve sözlük", style = MaterialTheme.typography.titleMedium, color = c.text)
            Text(
                text = "Seçili metni başka uygulamadan çevirmek için Kısayollar'da \"VocaBolt'ta çevir\" oluştur:\n" +
                    "1. Paylaşılan metni al\n" +
                    "2. URL olarak kodla\n" +
                    "3. vocabolt://lookup?text=[Kodlanmış Metin] adresini aç",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
            HorizontalDivider(color = c.line)
            val meta = host.dictMeta
            Text(
                text = if (meta.error != null) {
                    "Sözlük hatası: ${meta.error}"
                } else {
                    "${s.settingsOfflineDictionary}: ${meta.entryCount} kayıt (v${meta.version})"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (meta.error != null) c.bad else c.dim
            )
        }
    }

    if (leakedHelpOpen) {
        AlertDialog(
            onDismissRequest = { leakedHelpOpen = false },
            containerColor = c.panel,
            title = { Text(s.apiKeyLeakedTitle, color = c.text) },
            text = { Text(s.apiKeyLeakedBody, style = MaterialTheme.typography.bodyMedium, color = c.dim) },
            confirmButton = { VbPrimaryButton(text = s.actionClose, onClick = { leakedHelpOpen = false }) }
        )
    }

    if (proxyDisclosureOpen) {
        AlertDialog(
            onDismissRequest = { proxyDisclosureOpen = false },
            containerColor = c.panel,
            title = { Text(s.aiProxyTitle, color = c.text) },
            text = { Text(s.aiProxyDisclosure, style = MaterialTheme.typography.bodyMedium, color = c.dim) },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { proxyDisclosureOpen = false }) },
            confirmButton = {
                VbPrimaryButton(
                    text = s.consentOnlineAllow,
                    onClick = {
                        host.markAiProxyNoticeSeen()
                        host.setAiProxyEnabled(true)
                        proxyDisclosureOpen = false
                    }
                )
            }
        )
    }

    if (licensesOpen) {
        AlertDialog(
            onDismissRequest = { licensesOpen = false },
            containerColor = c.panel,
            title = { Text(s.licensesDialogTitle, color = c.text) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OpenSourceLicenses.items.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${item.name} (${item.license})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.text
                            )
                            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = c.dim)
                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = c.accentText)
                        }
                    }
                }
            },
            confirmButton = { VbPrimaryButton(text = s.actionClose, onClick = { licensesOpen = false }) }
        )
    }

    if (privacyOpen) {
        AlertDialog(
            onDismissRequest = { privacyOpen = false },
            containerColor = c.panel,
            title = { Text(s.privacySummaryButton, color = c.text) },
            text = {
                Text(
                    text = OpenSourceLicenses.PRIVACY_SUMMARY_TR,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim,
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { VbPrimaryButton(text = s.actionClose, onClick = { privacyOpen = false }) }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = VocaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent
            )
        )
    }
}
