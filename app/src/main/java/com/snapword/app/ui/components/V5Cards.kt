package com.snapword.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.util.CrashLog
import com.snapword.app.worker.AutoBackupWorker
import java.text.DateFormat
import java.util.Date

/** Ana sayfanın tek ana eylemi. */
@Composable
fun DailySessionCard(counts: SessionCounts, onStart: () -> Unit, modifier: Modifier = Modifier) {
    SnapCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${counts.totalQueued} kelime sırada", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = when {
                    counts.totalQueued == 0 -> "Sırada kelime yok. Yeni kelimeler çevirdikçe burada birikir."
                    counts.total < counts.totalQueued -> "İlk tur ${counts.total} kelime · yaklaşık ${counts.minutes} dakika"
                    else -> "Yaklaşık ${counts.minutes} dakika"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (counts.totalQueued > 0) {
                VbButton("Çalışmaya başla", onClick = onStart, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Türkçe aramada "hangi İngilizce kelime?" listesi. Popup ve Hızlı Ekle ortak kullanır. */
@Composable
fun TurkishChoices(query: String, candidates: List<DictHit>, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("\"$query\" için hangisini arıyorsun?", style = MaterialTheme.typography.titleMedium)
        candidates.forEach { hit ->
            Surface(
                onClick = { onPick(hit.word) },
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = if (hit.pos.isBlank()) hit.word else "${hit.word} (${hit.pos})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(hit.turkish, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSettingsCard(settings: AppSettings, prefs: PrefsStore) {
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Günlük oturum", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text("Oturumdaki kelime sayısı", style = MaterialTheme.typography.labelMedium, color = SnapTheme.colors.dim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8, 12, 20, 30).forEach { n ->
                    VbChoicePill(
                        text = "$n",
                        selected = settings.sessionSize == n,
                        onClick = { prefs.setSessionSize(n) }
                    )
                }
            }
            Text("Günlük yeni kelime sınırı", style = MaterialTheme.typography.labelMedium, color = SnapTheme.colors.dim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 20).forEach { n ->
                    VbChoicePill(
                        text = if (n == 0) "Sınırsız" else "$n",
                        selected = settings.dailyNewLimit == n,
                        onClick = { prefs.setDailyNewLimit(n) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Yazma soruları")
                    Text(
                        "Kapalıyken bütün sorular seçmeli olur",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.typingQuestions, onCheckedChange = prefs::setTypingQuestions)
            }
        }
    }
}

@Composable
fun AutoBackupCard(settings: AppSettings, prefs: PrefsStore, onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            .onSuccess {
                prefs.setBackupFolder(uri.toString())
                AutoBackupWorker.schedule(context)
                AutoBackupWorker.runNow(context)
                onShowMessage("Otomatik yedek açıldı, ilk yedek alınıyor.")
            }
            .onFailure { onShowMessage("Bu klasöre kalıcı erişim alınamadı, başka bir klasör seç.") }
    }
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Otomatik Yedek", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                text = when {
                    settings.backupFolder.isBlank() -> "Seçtiğin klasöre haftada bir tam yedek alınır, son 4 yedek saklanır."
                    settings.lastBackupAt == 0L -> "Açık. Henüz yedek alınmadı."
                    else -> "Son yedek: " +
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(settings.lastBackupAt))
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (settings.backupError.isNotBlank()) {
                Text(settings.backupError, style = MaterialTheme.typography.bodySmall, color = SnapTheme.colors.dangerRed)
            }
            TactileSecondaryButton(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.backupFolder.isBlank()) "Klasör Seç" else "Klasörü Değiştir")
            }
            if (settings.backupFolder.isNotBlank()) {
                Row {
                    TextButton(onClick = { AutoBackupWorker.runNow(context) }) { Text("Şimdi yedekle") }
                    TextButton(
                        onClick = {
                            AutoBackupWorker.cancel(context)
                            prefs.setBackupFolder("")
                        }
                    ) { Text("Kapat") }
                }
            }
        }
    }
}

/** Yalnızca önceki bir çökme varsa görünür. Kayıt cihazda kalır, kullanıcı isterse paylaşır. */
@Composable
fun CrashLogCard() {
    val context = LocalContext.current
    var log by remember { mutableStateOf(CrashLog.read(context)) }
    val text = log ?: return
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Uygulama en son beklenmedik şekilde kapandı", style = MaterialTheme.typography.titleSmall)
            Text(
                "Teknik kayıt yalnızca telefonunda duruyor. Paylaşmadan önce içeriğini görebilirsin.",
                style = MaterialTheme.typography.bodySmall
            )
            Row {
                TextButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(send, "Hata kaydını paylaş"))
                    }
                ) { Text("Paylaş") }
                TextButton(
                    onClick = {
                        CrashLog.clear(context)
                        log = null
                    }
                ) { Text("Sil") }
            }
        }
    }
}
