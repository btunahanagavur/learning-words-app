package com.vocabolt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.ThemeMode
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.datetime.Instant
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

    var apiKeyInput by remember { mutableStateOf(host.getApiKey()) }
    var showKey by remember { mutableStateOf(false) }
    var testingConnection by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }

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
            SettingSwitchRow("Çevrimiçi zenginleştirme", settings.onlineEnrichment) { host.setOnlineEnrichment(it) }
            SettingSwitchRow("Otomatik kaydet", settings.autoSave) { host.setAutoSave(it) }
            SettingSwitchRow("Otomatik seslendir", settings.autoSpeak) { host.setAutoSpeak(it) }
            SettingSwitchRow("Yazmalı sorular", settings.typingQuestions) { host.setTypingQuestions(it) }

            HorizontalDivider(color = c.line)
            Text("Günlük hedef: ${settings.dailyGoal}", style = MaterialTheme.typography.labelLarge, color = c.text)
            Slider(
                value = settings.dailyGoal.toFloat(),
                onValueChange = { host.setDailyGoal(it.toInt()) },
                valueRange = 5f..50f,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
            )

            Text("Oturum boyutu: ${settings.sessionSize}", style = MaterialTheme.typography.labelLarge, color = c.text)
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
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = c.accentText)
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
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("API Anahtarı") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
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
                    onClick = {
                        val ok = host.setApiKey(apiKeyInput.trim())
                        host.showToast(if (ok) "API anahtarı Keychain'e kaydedildi." else "API anahtarı kaydedilemedi.")
                    },
                    modifier = Modifier.weight(1f)
                )
                VbSecondaryButton(
                    text = if (testingConnection) "Test…" else "Test et",
                    enabled = !testingConnection,
                    onClick = {
                        testingConnection = true
                        testStatus = null
                        host.testGeminiConnection(apiKeyInput.trim(), settings.model) { res ->
                            testingConnection = false
                            testStatus = res.fold(
                                onSuccess = { "Bağlandı: $it" },
                                onFailure = { it.message ?: "Bağlantı hatası" }
                            )
                        }
                    }
                )
            }
            if (!testStatus.isNullOrBlank()) {
                Text(testStatus.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.accentText)
            }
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
                    "Çevrimdışı sözlük: ${meta.entryCount} kayıt (v${meta.version})"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (meta.error != null) c.bad else c.dim
            )
        }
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
