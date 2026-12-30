package com.vocabolt.desktop.service

import com.snapword.app.data.remote.DriveAppDataClient
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.sync.ConnectedDeviceInfo
import com.snapword.app.domain.sync.SyncEngine
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.domain.sync.SyncPayload
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.SqliteWordStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

data class DesktopSyncUiState(
    val syncing: Boolean = false,
    val lastOutcome: SyncOutcome? = null,
    val pendingFirstConfirm: SyncOutcome.NeedsFirstSyncConfirm? = null,
    val pendingLargeDelete: SyncOutcome.NeedsLargeDeleteConfirm? = null,
    val devices: List<ConnectedDeviceInfo> = emptyList(),
    val errorHint: String? = null
)

class DesktopSyncService(
    private val auth: DesktopDriveAuth,
    private val store: SqliteWordStore,
    private val repository: WordRepository,
    private val packRepository: PackRepository,
    private val prefs: DesktopPrefsStore,
    private val backupService: DesktopBackupService,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val mutex = Mutex()
    private val applyingRemote = AtomicBoolean(false)
    private var scope: CoroutineScope? = null
    private var periodicJob: Job? = null
    private var debounceJob: Job? = null
    private var watchJob: Job? = null

    private val _uiState = MutableStateFlow(DesktopSyncUiState())
    val uiState: StateFlow<DesktopSyncUiState> = _uiState.asStateFlow()

    private val driveClient = DriveAppDataClient(
        accessTokenProvider = {
            when (val res = auth.getValidAccessToken()) {
                is DesktopAuthResult.Success -> res.accessToken
                is DesktopAuthResult.NotConfigured -> throw IOException(res.message)
                is DesktopAuthResult.Failed -> throw IOException(res.message)
            }
        }
    )

    private val engine = SyncEngine(
        port = driveClient,
        exportLocalDoc = {
            val deviceId = prefs.getOrCreateSyncDeviceId()
            SyncPayload.buildDocument(
                deviceId = deviceId,
                deviceName = runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrDefault("Windows PC"),
                platform = "windows",
                exportedAt = clock(),
                localWords = repository.exportSyncData(),
                localPacks = packRepository.exportSyncPacks()
            )
        },
        applyMerged = { merged ->
            applyingRemote.set(true)
            try {
                repository.applySyncMerge(merged.words, merged.counters, merged.reviews)
                packRepository.applySyncMerge(merged.packs, merged.packWords, merged.packCounters, merged.packReviews)
            } finally {
                applyingRemote.set(false)
            }
        },
        onBeforeFirstSyncBackup = {
            backupService.createSafetyBackupIfNonEmpty()
        },
        clock = clock
    )

    fun start(scope: CoroutineScope) {
        this.scope = scope
        if (periodicJob?.isActive != true) {
            periodicJob = scope.launch(Dispatchers.IO) {
                delay(STARTUP_DELAY_MS)
                if (prefs.settings.value.syncEnabled && auth.isSignedIn()) {
                    runCatching { syncNow(manual = false) }
                }
                while (isActive) {
                    delay(PERIODIC_INTERVAL_MS)
                    if (prefs.settings.value.syncEnabled && auth.isSignedIn()) {
                        runCatching { syncNow(manual = false) }
                    }
                }
            }
        }
        if (watchJob?.isActive != true) {
            var initialized = false
            watchJob = scope.launch(Dispatchers.IO) {
                store.dataVersion.collect {
                    if (!initialized) {
                        initialized = true
                        return@collect
                    }
                    if (!applyingRemote.get() && prefs.settings.value.syncEnabled && auth.isSignedIn()) {
                        scheduleDebouncedSync()
                    }
                }
            }
        }
    }

    fun onSessionEnded() {
        val s = scope ?: return
        if (!prefs.settings.value.syncEnabled || !auth.isSignedIn()) return
        s.launch(Dispatchers.IO) {
            runCatching { syncNow(manual = false) }
        }
    }

    fun scheduleDebouncedSync() {
        val s = scope ?: return
        debounceJob?.cancel()
        debounceJob = s.launch(Dispatchers.IO) {
            delay(DEBOUNCE_DELAY_MS)
            if (prefs.settings.value.syncEnabled && auth.isSignedIn()) {
                runCatching { syncNow(manual = false) }
            }
        }
    }

    fun stop() {
        debounceJob?.cancel()
        periodicJob?.cancel()
        watchJob?.cancel()
        debounceJob = null
        periodicJob = null
        watchJob = null
        scope = null
    }

    fun clearPendingDialogs() {
        _uiState.update { it.copy(pendingFirstConfirm = null, pendingLargeDelete = null) }
    }

    suspend fun syncNow(
        manual: Boolean = true,
        confirmFirstSync: Boolean = false,
        confirmLargeDelete: Boolean = false
    ): SyncOutcome {
        if (!auth.isSignedIn()) {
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
        if (!auth.isSignedIn()) return emptyList()
        return runCatching {
            val devices = engine.listConnectedDevices(prefs.getOrCreateSyncDeviceId())
            _uiState.update { it.copy(devices = devices) }
            devices
        }.getOrDefault(emptyList())
    }

    suspend fun deleteCloudData(): Int {
        if (!auth.isSignedIn()) return 0
        return mutex.withLock {
            val deleted = engine.deleteAllCloudData()
            prefs.setLastSyncSuccess(0L, emptyMap())
            prefs.setSyncFirstConfirmed(false)
            _uiState.update { it.copy(devices = emptyList(), pendingFirstConfirm = null, pendingLargeDelete = null) }
            deleted
        }
    }

    companion object {
        private const val STARTUP_DELAY_MS = 5_000L
        private const val DEBOUNCE_DELAY_MS = 2L * 60L * 1_000L
        private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1_000L
    }
}
