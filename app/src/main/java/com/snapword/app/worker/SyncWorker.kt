package com.snapword.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.snapword.app.SnapWordApp
import kotlinx.coroutines.CancellationException

/**
 * Arka plan sessiz Google Drive eşitleme işçisi.
 * Oturum yenileme penceresi gerekiyorsa kullanıcıyı bölmez; bir sonraki elle eşitlemeyi bekler.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? SnapWordApp)?.container ?: return Result.success()
        if (!container.prefs.settings.value.syncEnabled) return Result.success()
        return try {
            container.syncManager.syncNow(manual = false)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success()
        }
    }
}
