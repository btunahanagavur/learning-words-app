package com.vocabolt.desktop.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.ui.popup.LookupController
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.CaptureResult
import com.vocabolt.desktop.platform.DesktopSpeaker
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.PopupPositioner
import com.vocabolt.desktop.platform.SingleInstanceGuard
import com.vocabolt.desktop.platform.WindowsAutostart
import com.vocabolt.desktop.platform.WindowsHotkeyManager
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import com.vocabolt.desktop.service.DesktopBackupService
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import java.io.Closeable
import java.util.concurrent.atomic.AtomicReference

enum class DesktopTab(val label: String) {
    TODAY("Bugün"),
    LIBRARY("Defter"),
    STATS("İstatistik"),
    SETTINGS("Ayarlar")
}

class DesktopAppState(
    val paths: DesktopPaths,
    val crashLog: DesktopCrashLog,
    private val singleInstanceGuard: SingleInstanceGuard
) : Closeable {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)

    val secretStore = DesktopSecretStore(paths.secretFile)
    val prefs = DesktopPrefsStore(paths.settingsFile, secretStore)
    val store = SqliteWordStore(paths.dbFile)
    val dictionary = DesktopOfflineDictionary(paths.dictDir)
    val repository = WordRepository(store = store, txRunner = store)
    val speaker = DesktopSpeaker { prefs.settings.value.speechRate }
    val enrichScheduler = DesktopEnrichScheduler(scope, repository, prefs)
    val backupService = DesktopBackupService(repository, prefs, paths.safetyBackupDir)
    val selectionCapturer = WindowsSelectionCapturer()

    // PDF satır sonunda bölünen tireli kelimeleri (örn. well-\nknown) bellek içinde yedek olarak dene
    private val lastHyphenFallback = AtomicReference<String?>(null)

    val pipeline = TranslationPipeline(
        repository = repository,
        offlineLookup = { query ->
            val fallback = lastHyphenFallback.get()
            dictionary.lookupWithHyphenFallback(query, fallback)
        },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = { prefs.settings.value.onlineEnrichment },
        onScheduleDeferredEnrich = { id -> enrichScheduler.enqueueDeferred(id) },
        onScheduleDelayedSweep = { enrichScheduler.triggerSweep(includeRecent = false) },
        turkishCandidates = { q -> dictionary.turkishCandidates(q) }
    )

    val lookupController = LookupController(
        scope = scope,
        repository = repository,
        pipeline = pipeline,
        autoSaveProvider = { prefs.settings.value.autoSave },
        onScheduleDeferredEnrich = { id -> enrichScheduler.enqueueDeferred(id) },
        onScheduleDelayedSweep = { enrichScheduler.triggerSweep(includeRecent = false) }
    )

    val sessionController = DailySessionController(
        scope = scope,
        repository = repository,
        config = {
            val s = prefs.settings.value
            SessionConfig(s.sessionSize, s.newPerDay, s.typingQuestions)
        },
        autoStart = false
    )

    val hotkeyManager = WindowsHotkeyManager(
        initialSpec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec(),
        onHotkeyPressed = { handleHotkeyTrigger() }
    )

    var selectedTab by mutableStateOf(DesktopTab.TODAY)
    var sessionActive by mutableStateOf(false)
    var mainWindowVisible by mutableStateOf(true)
    var popupVisible by mutableStateOf(false)
    var popupOrigin by mutableStateOf(160 to 160)
    var popupOpenedAtMs by mutableStateOf(0L)
    var libraryFocusRequest by mutableStateOf(0)
    var selectedLibraryWordId by mutableStateOf<Long?>(null)
    var statusMessage by mutableStateOf<String?>(null)
    var trayNotificationPending by mutableStateOf<Pair<String, String>?>(null)

    val popupSize = DpSize(440.dp, 500.dp)

    fun startServices() {
        scope.launch(Dispatchers.IO) { dictionary.warmUp() }
        enrichScheduler.start()
        backupService.startPeriodicScheduler(scope)
        hotkeyManager.start()
    }

    fun showMainWindow(tab: DesktopTab? = null) {
        if (tab != null) selectedTab = tab
        mainWindowVisible = true
    }

    fun hideMainWindowToTray() {
        mainWindowVisible = false
        if (!prefs.settings.value.trayNoticeShown) {
            prefs.setTrayNoticeShown(true)
            trayNotificationPending = "VocaBolt arka planda çalışıyor" to
                "${prefs.settings.value.hotkeySpec} kısayolu hazır. Tam çıkış için sağ alttaki tepsi simgesini kullan."
        }
    }

    fun handleHotkeyTrigger() {
        val spec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec()
        scope.launch(Dispatchers.IO) {
            val capture = selectionCapturer.capture(spec)
            val origin = PopupPositioner.currentOrigin(
                widthDp = popupSize.width.value.toInt(),
                heightDp = popupSize.height.value.toInt()
            )
            scope.launch(Dispatchers.Swing) {
                popupOrigin = origin
                popupOpenedAtMs = System.currentTimeMillis()
                when (capture) {
                    is CaptureResult.SelectedText -> {
                        lastHyphenFallback.set(capture.hyphenatedFallback)
                        lookupController.startWithText(capture.cleaned)
                    }
                    is CaptureResult.NonTextClipboardPreserved -> {
                        lastHyphenFallback.set(null)
                        lookupController.openManualSearch(capture.message)
                    }
                    CaptureResult.NoSelection -> {
                        lastHyphenFallback.set(null)
                        lookupController.openManualSearch(null)
                    }
                }
                popupVisible = true
            }
        }
    }

    fun openQuickLookupManual() {
        val origin = PopupPositioner.currentOrigin(
            widthDp = popupSize.width.value.toInt(),
            heightDp = popupSize.height.value.toInt()
        )
        popupOrigin = origin
        popupOpenedAtMs = System.currentTimeMillis()
        lastHyphenFallback.set(null)
        lookupController.openManualSearch(null)
        popupVisible = true
    }

    fun dismissPopup() {
        if (!popupVisible) return
        popupVisible = false
        lastHyphenFallback.set(null)
    }

    fun openWordInLibrary(wordId: Long?) {
        dismissPopup()
        selectedLibraryWordId = wordId
        selectedTab = DesktopTab.LIBRARY
        mainWindowVisible = true
    }

    fun startDailySession() {
        sessionActive = true
        sessionController.start()
    }

    fun exitDailySession() {
        sessionController.next()
        sessionActive = false
    }

    fun applyHotkey(spec: HotkeySpec): String? {
        val warning = spec.validationWarning()
        if (spec.isBlocked()) return warning
        prefs.setHotkeySpec(spec.format())
        hotkeyManager.updateHotkey(spec)
        return warning
    }

    fun setLaunchOnStartup(enabled: Boolean) {
        val ok = WindowsAutostart.setEnabled(enabled)
        prefs.setLaunchOnStartup(if (DesktopPaths.isWindows()) ok && enabled else enabled)
        if (DesktopPaths.isWindows() && !ok) {
            showToast("Windows başlangıç ayarı güncellenemedi.")
        }
    }

    fun showToast(message: String) {
        statusMessage = message
    }

    override fun close() {
        lookupController.dispose()
        hotkeyManager.stop()
        enrichScheduler.stop()
        backupService.stop()
        speaker.shutdown()
        dictionary.close()
        store.close()
        singleInstanceGuard.close()
        scope.cancel()
    }
}
