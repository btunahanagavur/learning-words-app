package com.vocabolt.desktop.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withTimeoutOrNull
import java.io.Closeable
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities

sealed interface BulkUndoAction {
    val label: String

    data class ReviewStates(override val label: String, val snapshots: List<WordEntry>) : BulkUndoAction
    data class Tags(override val label: String, val snapshots: List<Pair<Long, String>>) : BulkUndoAction
    data class Deleted(override val label: String, val snapshots: List<WordEntry>) : BulkUndoAction
}

enum class DesktopTab(val label: String) {
    TODAY("Bugün"),
    LIBRARY("Defter"),
    PACKS("Paketler"),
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
    val packRepository = PackRepository(store = store, txRunner = store)
    val packCatalog = PackCatalogClient()
    val repository = WordRepository(
        store = store,
        txRunner = store,
        extraStreakDaysFlow = store.observePackReviewDays()
    )
    val speaker = DesktopSpeaker(
        speechRateProvider = { prefs.settings.value.speechRate },
        onError = { showToast(it) }
    )
    val enrichScheduler = DesktopEnrichScheduler(scope, repository, prefs)
    val backupService = DesktopBackupService(repository, prefs, paths.safetyBackupDir, packRepository = packRepository)

    val hotkeyManager = WindowsHotkeyManager(
        initialSpec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec(),
        onHotkeyPressed = { handleHotkeyTrigger() }
    )

    val selectionCapturer = WindowsSelectionCapturer(
        WindowsSelectionCapturer.defaultBridge { hotkeyManager.windowHandle() }
    )

    // PDF satır sonunda bölünen tireli kelimelerin yalnızca bu seçimdeki eşlemesi (ör. wellknown -> well-known)
    private val lastHyphenAlternatives = AtomicReference<Map<String, String>>(emptyMap())
    private val capturing = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    @Volatile
    private var flushedBeforeClose = false

    val pipeline = TranslationPipeline(
        repository = repository,
        offlineLookup = { query ->
            val alt = lastHyphenAlternatives.get()[query.trim().lowercase(Locale.ROOT)]
            dictionary.lookupWithHyphenFallback(query, alt)
        },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = { prefs.settings.value.effectiveOnlineEnrichment },
        onScheduleDeferredEnrich = { id -> enrichScheduler.enqueueDeferred(id) },
        onScheduleDelayedSweep = { enrichScheduler.triggerSweep(includeRecent = false) },
        turkishCandidates = { q -> dictionary.turkishCandidates(q) },
        spellSuggestions = { q -> dictionary.spellSuggestions(q) },
        onRateLimited = { enrichScheduler.notifyRateLimited() },
        recallGateEnabled = { prefs.settings.value.recallGateEnabled },
        trLinkLookup = { q -> dictionary.lookupTrLink(q) }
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
            SessionConfig(s.sessionSize, s.dailyNewLimit, s.typingQuestions)
        },
        autoStart = false,
        trLinkLookup = { q -> dictionary.lookupTrLink(q) }
    )

    var selectedTab by mutableStateOf(DesktopTab.TODAY)
    var sessionActive by mutableStateOf(false)
    var mainWindowVisible by mutableStateOf(true)
    var mainWindowFocusRequest by mutableStateOf(0)
    var popupVisible by mutableStateOf(false)
    var popupOrigin by mutableStateOf(160 to 160)
    var popupOpenedAtMs by mutableStateOf(0L)
    var popupToast by mutableStateOf<String?>(null)
    var libraryFocusRequest by mutableStateOf(0)
    var librarySelectionModeRequest by mutableStateOf(false)
    var selectedLibraryWordId by mutableStateOf<Long?>(null)
    var selectedPackId by mutableStateOf<Long?>(null)
    var pendingCreatePackEntries by mutableStateOf<List<WordEntry>?>(null)
    var pendingPackImportFile by mutableStateOf<VocaboltFile.PackFile?>(null)
    var statusMessage by mutableStateOf<String?>(null)
    var pendingUndo by mutableStateOf<BulkUndoAction?>(null)
        private set
    private var undoDismissJob: Job? = null
    var trayNotificationPending by mutableStateOf<Pair<String, String>?>(null)

    fun showPendingUndo(action: BulkUndoAction?) {
        undoDismissJob?.cancel()
        undoDismissJob = null
        pendingUndo = action
        if (action != null) {
            undoDismissJob = scope.launch {
                delay(15_000L)
                if (pendingUndo === action) pendingUndo = null
            }
        }
    }

    val popupSize = DpSize(440.dp, 470.dp)

    fun startServices() {
        WindowsAutostart.refreshIfEnabled()
        scope.launch(Dispatchers.IO) { dictionary.warmUp() }
        enrichScheduler.start()
        backupService.startPeriodicScheduler(scope)
        hotkeyManager.start()
    }

    fun showMainWindow(tab: DesktopTab? = null) {
        val action: () -> Unit = {
            if (tab != null) selectedTab = tab
            mainWindowVisible = true
            mainWindowFocusRequest++
        }
        if (SwingUtilities.isEventDispatchThread()) {
            action()
        } else {
            SwingUtilities.invokeLater(action)
        }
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
        if (!capturing.compareAndSet(false, true)) return
        val spec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec()
        scope.launch(Dispatchers.IO) {
            try {
                val capture = selectionCapturer.capture(spec)
                val origin = PopupPositioner.currentOrigin(
                    widthDp = popupSize.width.value.toInt(),
                    heightDp = popupSize.height.value.toInt()
                )
                scope.launch(Dispatchers.Swing) {
                    popupOrigin = origin
                    popupOpenedAtMs = System.currentTimeMillis()
                    popupToast = null
                    when (capture) {
                        is CaptureResult.SelectedText -> {
                            lastHyphenAlternatives.set(capture.hyphenAlternatives)
                            lookupController.startWithText(capture.cleaned)
                        }
                        is CaptureResult.Failed -> {
                            lastHyphenAlternatives.set(emptyMap())
                            lookupController.openManualSearch(capture.reason)
                        }
                        CaptureResult.NoSelection -> {
                            lastHyphenAlternatives.set(emptyMap())
                            lookupController.openManualSearch(null)
                        }
                    }
                    popupVisible = true
                }
            } finally {
                capturing.set(false)
            }
        }
    }

    fun submitPopupManualQuery(text: String) {
        lastHyphenAlternatives.set(emptyMap())
        lookupController.submitManualQuery(text)
    }

    fun openQuickLookupManual() {
        val origin = PopupPositioner.currentOrigin(
            widthDp = popupSize.width.value.toInt(),
            heightDp = popupSize.height.value.toInt()
        )
        popupOrigin = origin
        popupOpenedAtMs = System.currentTimeMillis()
        popupToast = null
        lastHyphenAlternatives.set(emptyMap())
        lookupController.openManualSearch(null)
        popupVisible = true
    }

    fun dismissPopup() {
        if (!popupVisible) return
        lookupController.onDismissed()
        popupVisible = false
        popupToast = null
        lastHyphenAlternatives.set(emptyMap())
    }

    suspend fun fillMissingWordsWithGemini(missing: List<String>): Int {
        val settings = prefs.settings.value
        val apiKey = prefs.getApiKey()
        if (!settings.effectiveOnlineEnrichment || apiKey.isBlank()) return 0
        val safeWords = missing
            .map { it.trim() }
            .filter { it.isNotEmpty() && SensitiveText.find(it) == null }
            .distinctBy { SearchFold.normalizeKey(it) }
            .take(20)
        if (safeWords.isEmpty()) return 0
        val translated = GeminiTranslator.translateBatch(safeWords, apiKey, settings.model)
        var added = 0
        for (original in safeWords) {
            val origKey = SearchFold.normalizeKey(original)
            val line = translated[origKey] ?: continue
            val entry = WordEntry(
                word = line.word.ifBlank { original },
                turkish = line.meaning,
                exampleEn = line.example,
                exampleTr = line.exampleMeaning,
                enrichState = WordEntry.ENRICH_DONE
            )
            repository.upsertWord(entry, overwriteContent = false, incrementLookup = false)
            repository.clearMissingLookupWords(origKey)
            val lineKey = SearchFold.normalizeKey(line.word)
            if (lineKey.isNotEmpty() && lineKey != origKey) {
                repository.clearMissingLookupWords(lineKey)
            }
            added++
        }
        // Also clear any returned key that may have differed from original casing/lemma
        for ((k, line) in translated) {
            if (k !in safeWords.map { SearchFold.normalizeKey(it) }) {
                repository.upsertWord(
                    WordEntry(
                        word = line.word,
                        turkish = line.meaning,
                        exampleEn = line.example,
                        exampleTr = line.exampleMeaning,
                        enrichState = WordEntry.ENRICH_DONE
                    ),
                    overwriteContent = false,
                    incrementLookup = false
                )
                repository.clearMissingLookupWords(k)
                added++
            }
        }
        return added
    }

    fun openWordInLibrary(wordId: Long?) {
        dismissPopup()
        selectedLibraryWordId = wordId
        showMainWindow(DesktopTab.LIBRARY)
    }

    fun openLibraryForSelection() {
        librarySelectionModeRequest = true
        selectedTab = DesktopTab.LIBRARY
    }

    fun startDailySession() {
        showPendingUndo(null)
        sessionActive = true
        sessionController.start()
    }

    fun startSelectedSession(ids: Set<Long>) {
        if (ids.isEmpty()) return
        showPendingUndo(null)
        selectedTab = DesktopTab.TODAY
        sessionActive = true
        sessionController.startSelected(ids)
    }

    fun startPackSession(packId: Long, packName: String, roundSize: Int, practiceMode: Boolean) {
        showPendingUndo(null)
        selectedTab = DesktopTab.TODAY
        sessionActive = true
        sessionController.startPack(
            packRepository = packRepository,
            packId = packId,
            packName = packName,
            roundSize = roundSize,
            practiceMode = practiceMode
        )
    }

    fun openCreatePackFromSelection(entries: List<WordEntry>) {
        if (entries.isEmpty()) return
        pendingCreatePackEntries = entries
        selectedPackId = null
        selectedTab = DesktopTab.PACKS
    }

    fun exitDailySession() {
        sessionController.next()
        sessionActive = false
    }

    fun performUndo() {
        val action = pendingUndo ?: return
        showPendingUndo(null)
        launchAction("Geri alma başarısız.") {
            val restored = when (action) {
                is BulkUndoAction.ReviewStates -> repository.restoreReviewStates(action.snapshots)
                is BulkUndoAction.Tags -> repository.restoreTags(action.snapshots)
                is BulkUndoAction.Deleted -> repository.restoreDeletedWords(action.snapshots)
            }
            showToast(if (restored > 0) "$restored kelime geri alındı." else "Geri alınacak değişiklik kalmadı.")
        }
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

    fun launchAction(errorText: String, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showToast(errorText)
            }
        }
    }

    fun showToast(message: String) {
        val update = {
            statusMessage = message
            if (popupVisible) popupToast = message
        }
        if (SwingUtilities.isEventDispatchThread()) {
            update()
        } else {
            SwingUtilities.invokeLater(update)
        }
    }

    suspend fun flushBeforeClose() {
        withTimeoutOrNull(2_000L) {
            sessionController.flushPendingReview()
        }
        flushedBeforeClose = true
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        if (!flushedBeforeClose && !SwingUtilities.isEventDispatchThread()) {
            runCatching {
                runBlocking {
                    withTimeoutOrNull(2_000L) {
                        sessionController.flushPendingReviewDirect()
                    }
                }
            }
        }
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
