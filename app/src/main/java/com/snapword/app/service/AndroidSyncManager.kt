package com.snapword.app.service

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.snapword.app.data.local.AndroidSafetyBackup
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.DriveAppDataClient
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.sync.ConnectedDeviceInfo
import com.snapword.app.domain.sync.SyncEngine
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.domain.sync.SyncPayload
import com.snapword.app.worker.SyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AndroidSyncUiState(
    val syncing: Boolean = false,
    val lastOutcome: SyncOutcome? = null,
    val pendingFirstConfirm: SyncOutcome.NeedsFirstSyncConfirm? = null,
    val pendingLargeDelete: SyncOutcome.NeedsLargeDeleteConfirm? = null,
    val devices: List<ConnectedDeviceInfo> = emptyList(),
    val errorHint: String? = null
)

sealed interface AndroidSyncCallResult {
    data class Outcome(val outcome: SyncOutcome) : AndroidSyncCallResult
    data class NeedsAuthResolution(val pendingIntent: PendingIntent) : AndroidSyncCallResult
}

class AndroidSyncManager(
    private val context: Context,
    val auth: AndroidDriveAuth,
    private val repository: WordRepository,
    private val packRepository: PackRepository,
    private val prefs: PrefsStore,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    @Volatile
    private var activeAccessToken: String = ""

    private val _uiState = MutableStateFlow(AndroidSyncUiState())
    val uiState: StateFlow<AndroidSyncUiState> = _uiState.asStateFlow()

    private val driveClient = DriveAppDataClient(
        accessTokenProvider = {
            activeAccessToken.ifBlank {
                throw IOException("Google oturumu hazır değil.")
            }
        }
    )

    private val engine = SyncEngine(
        port = driveClient,
        exportLocalDoc = {
            val deviceId = prefs.getOrCreateSyncDeviceId()
            val label = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifEmpty { "Android" }
            SyncPayload.buildDocument(
                deviceId = deviceId,
                deviceName = label,
                platform = "android",
                exportedAt = clock(),
                localWords = repository.exportSyncData(),
                localPacks = packRepository.exportSyncPacks()
            )
        },
        applyMerged = { merged ->
            repository.applySyncMerge(merged.words, merged.counters, merged.reviews)
            packRepository.applySyncMerge(merged.packs, merged.packWords, merged.packCounters, merged.packReviews)
        },
        onBeforeFirstSyncBackup = {
            AndroidSafetyBackup.createIfNonEmpty(appContext, repository, packRepository)
        },
        clock = clock
    )

    fun clearPendingDialogs() {
        _uiState.update { it.copy(pendingFirstConfirm = null, pendingLargeDelete = null) }
    }

    suspend fun syncNow(
        manual: Boolean = true,
        confirmFirstSync: Boolean = false,
        confirmLargeDelete: Boolean = false,
        accessTokenOverride: String? = null
    ): AndroidSyncCallResult = withContext(Dispatchers.IO) {
        val token = if (!accessTokenOverride.isNullOrBlank()) {
            accessTokenOverride
        } else {
            when (val authRes = auth.authorizeSilent()) {
                is AndroidAuthResult.Authorized -> authRes.accessToken
                is AndroidAuthResult.NeedsResolution -> {
                    return@withContext if (manual) {
                        AndroidSyncCallResult.NeedsAuthResolution(authRes.pendingIntent)
                    } else {
                        AndroidSyncCallResult.Outcome(SyncOutcome.Error("Yeniden giriş gerekiyor."))
                    }
                }
                is AndroidAuthResult.Failed -> {
                    val err = SyncOutcome.Error(authRes.message)
                    if (manual) _uiState.update { it.copy(lastOutcome = err, errorHint = err.message) }
                    return@withContext AndroidSyncCallResult.Outcome(err)
                }
            }
        }

        val outcome = mutex.withLock {
            activeAccessToken = token
            _uiState.update { it.copy(syncing = true, errorHint = if (manual) null else it.errorHint) }
            try {
                val settings = prefs.settings.value
                val deviceId = prefs.getOrCreateSyncDeviceId()
                val res = engine.sync(
                    deviceId = deviceId,
                    cachedChecksums = settings.syncCachedChecksums,
                    firstSyncConfirmed = settings.syncFirstConfirmed,
                    confirmFirstSync = confirmFirstSync,
                    confirmLargeDelete = confirmLargeDelete
                )
                when (res) {
                    is SyncOutcome.Success -> {
                        prefs.setSyncFirstConfirmed(true)
                        prefs.setLastSyncSuccess(clock(), res.updatedChecksums)
                        _uiState.update {
                            it.copy(
                                syncing = false,
                                lastOutcome = res,
                                pendingFirstConfirm = null,
                                pendingLargeDelete = null,
                                errorHint = null
                            )
                        }
                        if (manual) {
                            runCatching {
                                val devices = engine.listConnectedDevices(deviceId)
                                _uiState.update { it.copy(devices = devices) }
                            }
                        }
                    }
                    is SyncOutcome.NeedsFirstSyncConfirm -> {
                        _uiState.update { it.copy(syncing = false, lastOutcome = res, pendingFirstConfirm = res) }
                    }
                    is SyncOutcome.NeedsLargeDeleteConfirm -> {
                        _uiState.update { it.copy(syncing = false, lastOutcome = res, pendingLargeDelete = res) }
                    }
                    is SyncOutcome.ClockSkew -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = res, errorHint = "Cihazının saati yanlış.")
                        }
                    }
                    is SyncOutcome.UpdateRequired -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = res, errorHint = "Uygulamayı güncelle.")
                        }
                    }
                    is SyncOutcome.Error -> {
                        _uiState.update {
                            it.copy(
                                syncing = false,
                                lastOutcome = if (manual) res else it.lastOutcome,
                                errorHint = if (manual) res.message else it.errorHint
                            )
                        }
                    }
                }
                res
            } catch (e: CancellationException) {
                _uiState.update { it.copy(syncing = false) }
                throw e
            } catch (e: Exception) {
                val err = SyncOutcome.Error(e.message ?: "Eşitleme başarısız.")
                _uiState.update {
                    it.copy(
                        syncing = false,
                        lastOutcome = if (manual) err else it.lastOutcome,
                        errorHint = if (manual) err.message else it.errorHint
                    )
                }
                err
            } finally {
                activeAccessToken = ""
            }
        }
        AndroidSyncCallResult.Outcome(outcome)
    }

    suspend fun refreshConnectedDevices(): List<ConnectedDeviceInfo> = withContext(Dispatchers.IO) {
        val authRes = auth.authorizeSilent()
        if (authRes !is AndroidAuthResult.Authorized) return@withContext emptyList()
        mutex.withLock {
            activeAccessToken = authRes.accessToken
            try {
                val devices = engine.listConnectedDevices(prefs.getOrCreateSyncDeviceId())
                _uiState.update { it.copy(devices = devices) }
                devices
            } catch (_: Exception) {
                emptyList()
            } finally {
                activeAccessToken = ""
            }
        }
    }

    suspend fun deleteCloudData(): Int = withContext(Dispatchers.IO) {
        val authRes = auth.authorizeSilent()
        if (authRes !is AndroidAuthResult.Authorized) {
            throw IOException("Önce Google hesabını yeniden bağla.")
        }
        mutex.withLock {
            activeAccessToken = authRes.accessToken
            try {
                val count = engine.deleteAllCloudData()
                prefs.setLastSyncSuccess(0L, emptyMap())
                prefs.setSyncFirstConfirmed(false)
                _uiState.update { it.copy(devices = emptyList(), pendingFirstConfirm = null, pendingLargeDelete = null) }
                count
            } finally {
                activeAccessToken = ""
            }
        }
    }

    fun scheduleDebouncedSync() {
        if (!prefs.settings.value.syncEnabled) return
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setInitialDelay(2L, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(appContext)
            .enqueueUniqueWork(UNIQUE_DEBOUNCED_WORK, ExistingWorkPolicy.REPLACE, req)
    }

    fun triggerImmediateBackgroundSync() {
        if (!prefs.settings.value.syncEnabled) return
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(appContext)
            .enqueueUniqueWork(UNIQUE_IMMEDIATE_WORK, ExistingWorkPolicy.KEEP, req)
    }

    companion object {
        private const val UNIQUE_DEBOUNCED_WORK = "vocabolt_drive_sync_debounced"
        private const val UNIQUE_IMMEDIATE_WORK = "vocabolt_drive_sync_immediate"
    }
}
