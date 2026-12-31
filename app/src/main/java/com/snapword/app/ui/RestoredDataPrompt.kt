package com.snapword.app.ui

import android.app.ActivityManager
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.ui.components.VbDialog
import com.snapword.app.ui.theme.SnapTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Uygulama silinip yeniden kurulunca Google yedeği eski kelimeleri sessizce geri getirir.
 * İşaret dosyası `noBackupFilesDir` içinde durduğu için yedekle geri gelmez.
 * Güncellemede kurulum ve güncelleme tarihleri farklı olduğundan soru çıkmaz.
 */
object RestoredData {
    private fun marker(context: Context) = File(context.noBackupFilesDir, "ilk_acilis_goruldu")

    fun isFirstRunAfterInstall(context: Context): Boolean {
        if (marker(context).exists()) return false
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return info.firstInstallTime == info.lastUpdateTime
    }

    fun markSeen(context: Context) {
        runCatching { marker(context).createNewFile() }
    }
}

@Composable
fun RestoredDataPrompt(repository: WordRepository) {
    val context = LocalContext.current
    var restored by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        restored = withContext(Dispatchers.IO) {
            val count = if (RestoredData.isFirstRunAfterInstall(context)) repository.getAllWordsOnce().size else 0
            if (count == 0) RestoredData.markSeen(context)
            count
        }
    }
    if (restored == 0) return
    val s = SnapTheme.strings
    val keep = {
        RestoredData.markSeen(context)
        restored = 0
    }
    VbDialog(
        title = s.restoredTitle,
        onDismiss = keep,
        dismissText = s.restoredKeep,
        confirmText = s.restoredErase,
        destructive = true,
        // Uygulamanın tüm verisini siler ve kapatır; Android'in "Verileri temizle" düğmesiyle aynı iş.
        onConfirm = { context.getSystemService(ActivityManager::class.java).clearApplicationUserData() }
    ) {
        Text(s.restoredInfo.replace("{count}", restored.toString()), style = MaterialTheme.typography.bodyMedium, color = SnapTheme.colors.dim)
    }
}
