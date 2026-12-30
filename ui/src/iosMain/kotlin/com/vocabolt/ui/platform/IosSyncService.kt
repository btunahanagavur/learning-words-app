package com.vocabolt.ui.platform

import com.snapword.app.data.remote.IosDriveAppDataClient
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.sync.ConnectedDeviceInfo
import com.snapword.app.domain.sync.SyncEngine
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.domain.sync.SyncPayload
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.IosSyncUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.UIKit.UIDevice

class IosSyncService(
    private val auth: IosDriveAuth,
    private val wordRepository: WordRepository,
    private val packRepository: PackRepository,
    private val prefs: IosPrefsStore,
    private val backupService: IosBackupService,
    private val clock: () -> Long = { nowMillis() }
) {
    private val mutex = Mutex()
    private var scope: CoroutineScope? = null
    private var periodicJob: Job? = null

    private val _uiState = MutableStateFlow(IosSyncUiState())
    val uiState: StateFlow<IosSyncUiState> = _uiState.asStateFlow()

    private val driveClient = IosDriveAppDataClient(
        accessTokenProvider = {
            when (val res = auth.getValidDriveAccessToken()) {
                is IosAuthResult.Success -> res.token
                is IosAuthResult.NotConfigured -> throw IllegalStateException(res.message)
                is IosAuthResult.Failed -> throw IllegalStateException(res.message)
            }
        }
    )

    private val engine = SyncEngine(
        port = driveClient,
        exportLocalDoc = {
            val deviceId = prefs.getOrCreateSyncDeviceId()
            SyncPayload.buildDocument(
                deviceId = deviceId,
                deviceName = runCatching { UIDevice.currentDevice.name }.getOrDefault("iPhone"),
                platform = "ios",
                exportedAt = clock(),
                localWords = wordRepository.exportSyncData(),
                localPacks = packRepository.exportSyncPacks()
            )
        },
        applyMerged = { merged ->
            wordRepository.applySyncMerge(merged.words, merged.counters, merged.reviews)
            packRepository.applySyncMerge(merged.packs, merged.packWords, merged.packCounters, merged.packReviews)
        },
        onBeforeFirstSyncBackup = {
            backupService.takeSafetyBackup("ilk-esitleme")
        },
        clock = clock
    )

    fun start(scope: CoroutineScope) {
        this.scope = scope
        if (periodicJob?.isActive != true) {
            periodicJob = scope.launch(ioDispatcher) {
                delay(STARTUP_DELAY_MS)
                if (prefs.settings.value.syncEnabled && auth.isDriveSignedIn()) {
                    runCatching { syncNow(manual = false) }
                }
                while (isActive) {
                    delay(PERIODIC_INTERVAL_MS)
                    if (prefs.settings.value.syncEnabled && auth.isDriveSignedIn()) {
                        runCatching { syncNow(manual = false) }
                    }
                }
            }
        }
    }

    fun onSessionEnded() {
        val s = scope ?: return
        if (!prefs.settings.value.syncEnabled || !auth.isDriveSignedIn()) return
        s.launch(ioDispatcher) {
            runCatching { syncNow(manual = false) }
        }
    }

    fun clearPendingDialogs() {
        _uiState.update { it.copy(pendingFirstConfirm = null, pendingLargeDelete = null) }
    }

    suspend fun syncNow(
        manual: Boolean = true,
        confirmFirstSync: Boolean = false,
        confirmLargeDelete: Boolean = false
    ): SyncOutcome {
        if (!auth.isDriveSignedIn()) {
            val err = SyncOutcome.Error("Google hesabı bağlı değil.")
            if (manual) _uiState.update { it.copy(lastOutcome = err, errorHint = err.message) }
            return err
        }
        return mutex.withLock {
            _uiState.update { it.copy(syncing = true, errorHint = if (manual) null else it.errorHint) }
            try {
                val settings = prefs.settings.value
                val deviceId = prefs.getOrCreateSyncDeviceId()
                val outcome = engine.sync(
                    deviceId = deviceId,
                    cachedChecksums = settings.syncCachedChecksums,
                    firstSyncConfirmed = settings.syncFirstConfirmed,
                    confirmFirstSync = confirmFirstSync,
                    confirmLargeDelete = confirmLargeDelete
                )
                when (outcome) {
                    is SyncOutcome.Success -> {
                        prefs.setSyncFirstConfirmed(true)
                        prefs.setLastSyncSuccess(clock(), outcome.updatedChecksums)
                        _uiState.update {
                            it.copy(
                                syncing = false,
                                lastOutcome = outcome,
                                pendingFirstConfirm = null,
                                pendingLargeDelete = null,
                                errorHint = null
                            )
                        }
                        if (manual) refreshConnectedDevices()
                    }
                    is SyncOutcome.NeedsFirstSyncConfirm -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = outcome, pendingFirstConfirm = outcome)
                        }
                    }
                    is SyncOutcome.NeedsLargeDeleteConfirm -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = outcome, pendingLargeDelete = outcome)
                        }
                    }
                    is SyncOutcome.ClockSkew -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = outcome, errorHint = "Cihazının saati yanlış.")
                        }
                    }
                    is SyncOutcome.UpdateRequired -> {
                        _uiState.update {
                            it.copy(syncing = false, lastOutcome = outcome, errorHint = "Uygulamayı güncelle.")
                        }
                    }
                    is SyncOutcome.Error -> {
                        _uiState.update {
                            it.copy(
                                syncing = false,
                                lastOutcome = if (manual) outcome else it.lastOutcome,
                                errorHint = if (manual) outcome.message else it.errorHint
                            )
                        }
                    }
                }
                outcome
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
            }
        }
    }

    suspend fun refreshConnectedDevices(): List<ConnectedDeviceInfo> {
        if (!auth.isDriveSignedIn()) return emptyList()
        return runCatching {
            val devices = engine.listConnectedDevices(prefs.getOrCreateSyncDeviceId())
            _uiState.update { it.copy(devices = devices) }
            devices
        }.getOrDefault(emptyList())
    }

    suspend fun deleteCloudData(): Int {
        if (!auth.isDriveSignedIn()) return 0
        return mutex.withLock {
            val deleted = engine.deleteAllCloudData()
            prefs.setLastSyncSuccess(0L, emptyMap())
            prefs.setSyncFirstConfirmed(false)
            _uiState.update { it.copy(devices = emptyList(), pendingFirstConfirm = null, pendingLargeDelete = null) }
            deleted
        }
    }

    fun resetStateOnSignOut() {
        _uiState.value = IosSyncUiState()
    }

    companion object {
        private const val STARTUP_DELAY_MS = 5_000L
        private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1_000L
    }
}
