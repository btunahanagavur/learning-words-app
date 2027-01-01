package com.vocabolt.desktop.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.QueuedMixedWord
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.CopiedText
import com.snapword.app.domain.MixedWord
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
import com.vocabolt.desktop.service.DesktopDriveAuth
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import com.vocabolt.desktop.service.DesktopSyncService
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

data class WriteNoticeState(
    val message: String,
    val queued: List<QueuedMixedWord> = emptyList()
)

data class MixedPopupState(
    val result: MixedResult,
    val origin: Pair<Int, Int>
)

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

    val secretStore = DesktopSecretStore(
        secretFile = paths.secretFile,
        driveRefreshFile = paths.driveRefreshFile,
        aiProxyRefreshFile = paths.aiProxyRefreshFile,
        driveOAuthSecretFile = paths.driveOAuthSecretFile
    )
    val prefs = DesktopPrefsStore(paths.settingsFile, secretStore)
    val store = SqliteWordStore(paths.dbFile)
    val dictionary = DesktopOfflineDictionary(paths.dictDir)
    val packRepository = PackRepository(store = store, txRunner = store)
    val packCatalog = PackCatalogClient()
    val repository = WordRepository(
        store = store,
        txRunner = store,
        packDailyFlow = store.observePackDailyStats(),
        packReviews = store::getAllPackReviewsOnce
    )
    val speaker = DesktopSpeaker(
        speechRateProvider = { prefs.settings.value.speechRate },
        onError = { showToast(it) }
    )
    val enrichScheduler = DesktopEnrichScheduler(scope, repository, prefs)
    val backupService = DesktopBackupService(repository, prefs, paths.safetyBackupDir, packRepository = packRepository)
    val browserBridge = com.vocabolt.desktop.service.DesktopBrowserBridge(
        offlineLookup = { query -> dictionary.lookup(query)?.toWordEntry() },
        turkishCandidate = { query -> dictionary.turkishCandidates(query).firstOrNull() },
        onSaveWord = { entry ->
            val res = repository.upsertWord(
                entry = entry,
                overwriteContent = false,
                incrementLookup = true
            )
            com.vocabolt.desktop.service.BrowserSaveResult(
                saved = res.id > 0L,
                word = entry.word,
                turkish = entry.turkish,
                alreadyExisted = res.wasExisting
            )
        }
    )
    val driveAuth = DesktopDriveAuth(secretStore, prefs)
    val aiProxyAuth = com.vocabolt.desktop.service.DesktopAiProxyAuth(secretStore)
    val aiProxyConfigCache = com.snapword.app.data.remote.AiProxyConfigCache()
    val syncService = DesktopSyncService(driveAuth, store, repository, packRepository, prefs, backupService)

    val hotkeyManager = WindowsHotkeyManager(
        initialSpec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec(),
        onHotkeyPressed = { handleHotkeyTrigger() },
        initialWriteSpec = HotkeySpec.parse(prefs.settings.value.writeHotkeySpec) ?: HotkeySpec.parse(HotkeySpec.DEFAULT_WRITE),
        onWriteHotkeyPressed = { handleWriteHotkeyTrigger() }
    )

    val selectionCapturer = WindowsSelectionCapturer(
        WindowsSelectionCapturer.defaultBridge { hotkeyManager.windowHandle() }
    )

    data class SelectionBoltState(val x: Int, val y: Int, val seq: Long)

    private val selectionBoltSeq = java.util.concurrent.atomic.AtomicLong(0L)

    /** Seçimin yanında gösterilen şimşeğin yeri ve sıra numarası. null ise görünmez. */
    var selectionBoltAt by mutableStateOf<SelectionBoltState?>(null)

    private val selectionWatcher = com.vocabolt.desktop.platform.SelectionBoltWatcher(
        onSelected = { _, _ ->
            if (prefs.settings.value.browserBridgeEnabled &&
                com.vocabolt.desktop.platform.ForegroundWindowInfo.isForegroundSuppressedBrowser()
            ) {
                return@SelectionBoltWatcher
            }
            // Yer AWT biriminde alınır, ekran ölçeklemesinde kaymaz. Kendi pencerelerimizde gösterilmez.
            val (x, y) = PopupPositioner.currentOrigin(widthDp = 36, heightDp = 36)
            scope.launch(Dispatchers.Swing) {
                val ownWindow = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow != null
                if (!ownWindow && !popupVisible && prefs.settings.value.selectionBoltEnabled) {
                    selectionBoltAt = SelectionBoltState(x, y, selectionBoltSeq.incrementAndGet())
                }
            }
        },
        onPressed = { _, _ ->
            val p = runCatching { java.awt.MouseInfo.getPointerInfo()?.location }.getOrNull()
            scope.launch(Dispatchers.Swing) {
                val at = selectionBoltAt
                if (at != null && (p == null || !java.awt.Rectangle(at.x - 6, at.y - 6, 48, 48).contains(p))) {
                    selectionBoltAt = null
                }
            }
        }
    )

    fun updateSelectionBolt(enabled: Boolean) {
        if (enabled) selectionWatcher.start() else {
            selectionWatcher.stop()
            selectionBoltAt = null
        }
    }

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
        trLinkLookup = { q -> dictionary.lookupTrLink(q) },
        proxySentenceTranslate = { sentence ->
            val settings = prefs.settings.value
            val proxyUrl = prefs.effectiveAiProxyUrl()
            if (!settings.aiProxyEnabled || !settings.effectiveOnlineEnrichment || prefs.getApiKey().isNotBlank() || proxyUrl.isBlank()) {
                com.snapword.app.data.remote.GatewayOutcome.Busy
            } else if (!aiProxyConfigCache.isSentenceAllowed(proxyUrl)) {
                com.snapword.app.data.remote.GatewayOutcome.Busy
            } else {
                com.snapword.app.data.remote.AiGateway.translateSentence(
                    sentence = sentence,
                    userApiKey = "",
                    model = prefs.getModel(),
                    idTokenProvider = { aiProxyAuth.getValidIdToken() },
                    proxyBaseUrl = proxyUrl
                )
            }
        }
    )

    val mixedWriter = MixedWriter(
        repository = repository,
        offlineLookup = { query -> dictionary.lookup(query) },
        turkishCandidates = { query -> dictionary.turkishCandidates(query) },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = { prefs.settings.value.effectiveOnlineEnrichment },
        autoSaveProvider = { prefs.settings.value.autoSave },
        aiProxyEnabled = { prefs.settings.value.aiProxyEnabled },
        proxyUrlProvider = { prefs.effectiveAiProxyUrl() },
        idTokenProvider = { aiProxyAuth.getValidIdToken() },
        remoteConfigProvider = { url -> aiProxyConfigCache.get(url) }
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
        trLinkLookup = { q -> dictionary.lookupTrLink(q) },
        extraExamplesProvider = { q -> dictionary.examplesForWord(q) },
        badgeSnapshotProvider = {
            repository.computeProgressBadges(
                fieldLookup = { words -> dictionary.fieldsForWords(words) },
                trapLookup = { words -> dictionary.trapWords(words) },
                legacyBestStreak = prefs.settings.value.legacyBestStreak
            ).second
        }
    )

    private val _widgetSnapshot = kotlinx.coroutines.flow.MutableStateFlow(
        com.snapword.app.domain.WidgetSnapshot(
            dueCount = 0,
            streak = 0,
            todayAnswers = 0,
            goal = prefs.settings.value.dailyGoal
        )
    )
    val widgetSnapshot: kotlinx.coroutines.flow.StateFlow<com.snapword.app.domain.WidgetSnapshot> = _widgetSnapshot

    fun refreshWidgetSnapshot() {
        scope.launch(Dispatchers.IO) {
            val s = prefs.settings.value
            val prevId = _widgetSnapshot.value.wordId.takeIf { it > 0L } ?: -1L
            _widgetSnapshot.value = repository.buildWidgetSnapshot(
                dailyGoal = s.dailyGoal,
                sessionSize = s.sessionSize,
                dailyNewLimit = s.dailyNewLimit,
                preferredWordId = prevId
            )
        }
    }

    var selectedTab by mutableStateOf(DesktopTab.TODAY)
    var sessionActive by mutableStateOf(false)
    var storyActive by mutableStateOf(false)
    var audioActive by mutableStateOf(false)
    var duelActive by mutableStateOf(false)
    var mainWindowVisible by mutableStateOf(true)
    var mainWindowFocusRequest by mutableStateOf(0)
    var popupVisible by mutableStateOf(false)
    var popupOrigin by mutableStateOf(160 to 160)
    var popupOpenedAtMs by mutableStateOf(0L)
    var popupToast by mutableStateOf<String?>(null)
    var writeNotice by mutableStateOf<WriteNoticeState?>(null)
    var writeNoticeOrigin by mutableStateOf(160 to 160)
    var mixedPopup by mutableStateOf<MixedPopupState?>(null)
    private var writeNoticeDismissJob: Job? = null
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
        scope.launch(Dispatchers.IO) {
            store.dataVersion.collect {
                val s = prefs.settings.value
                val prevId = _widgetSnapshot.value.wordId.takeIf { it > 0L } ?: -1L
                _widgetSnapshot.value = repository.buildWidgetSnapshot(
                    dailyGoal = s.dailyGoal,
                    sessionSize = s.sessionSize,
                    dailyNewLimit = s.dailyNewLimit,
                    preferredWordId = prevId
                )
            }
        }
        enrichScheduler.start()
        backupService.startPeriodicScheduler(scope)
        syncService.start(scope)
        startDailyReminderLoop()
        scope.launch {
            var prevFinished = false
            sessionController.state.collect { st ->
                if (!prevFinished && st.finished) {
                    syncService.onSessionEnded()
                }
                prevFinished = st.finished
            }
        }
        hotkeyManager.start()
        if (prefs.settings.value.browserBridgeEnabled) {
            runCatching { browserBridge.start() }
                .onFailure { err -> showToast("Tarayıcı köprüsü başlatılamadı: ${err.message ?: "port kullanımda"}") }
        }
    }

    fun setBrowserBridgeEnabled(enabled: Boolean) {
        if (enabled) {
            val started = runCatching { browserBridge.start() }
            if (started.isSuccess) {
                prefs.setBrowserBridgeEnabled(true)
                showToast("Tarayıcı eklentisi köprüsü açıldı (127.0.0.1:${browserBridge.boundPort()}).")
            } else {
                prefs.setBrowserBridgeEnabled(false)
                showToast("Tarayıcı köprüsü açılamadı: ${started.exceptionOrNull()?.message ?: "port kullanımda"}")
            }
        } else {
            browserBridge.stop()
            prefs.setBrowserBridgeEnabled(false)
            showToast("Tarayıcı eklentisi köprüsü kapatıldı.")
        }
    }

    private fun startDailyReminderLoop() {
        scope.launch(Dispatchers.IO) {
            while (!closed.get()) {
                runCatching {
                    val s = prefs.settings.value
                    if (s.reminderEnabled) {
                        val now = java.time.ZonedDateTime.now()
                        val todayStr = now.toLocalDate().toString()
                        if (now.hour == s.reminderHour && s.lastReminderDate != todayStr) {
                            val due = repository.getDueWordsOnce(com.snapword.app.platform.nowMillis())
                            if (due.isNotEmpty()) {
                                prefs.setLastReminderDate(todayStr)
                                SwingUtilities.invokeLater {
                                    trayNotificationPending = "Boltfolio" to "Bugün tekrar bekleyen ${due.size} kelimen var."
                                }
                            }
                        }
                    }
                }
                delay(60_000L)
            }
        }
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
            trayNotificationPending = "Boltfolio arka planda çalışıyor" to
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

    fun openQuickLookupFromClipboard() {
        val raw = runCatching {
            val cb = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            if (cb.isDataFlavorAvailable(java.awt.datatransfer.DataFlavor.stringFlavor)) {
                cb.getData(java.awt.datatransfer.DataFlavor.stringFlavor) as? String
            } else null
        }.getOrNull()?.trim().orEmpty()
        if (raw.isEmpty()) {
            openQuickLookupManual()
            return
        }
        val cleaned = CopiedText.clean(raw).take(LookupController.MAX_INPUT_CHARS)
        if (cleaned.isBlank()) {
            openQuickLookupManual()
            return
        }
        val origin = PopupPositioner.currentOrigin(
            widthDp = popupSize.width.value.toInt(),
            heightDp = popupSize.height.value.toInt()
        )
        popupOrigin = origin
        popupOpenedAtMs = System.currentTimeMillis()
        popupToast = null
        lastHyphenAlternatives.set(CopiedText.hyphenAlternatives(raw))
        lookupController.startWithText(cleaned)
        popupVisible = true
    }

    fun dismissPopup() {
        if (!popupVisible) return
        lookupController.onDismissed()
        popupVisible = false
        popupToast = null
        lastHyphenAlternatives.set(emptyMap())
    }

    fun handleWriteHotkeyTrigger() {
        if (!capturing.compareAndSet(false, true)) return
        val writeSpec = HotkeySpec.parse(prefs.settings.value.writeHotkeySpec)
            ?: HotkeySpec.parse(HotkeySpec.DEFAULT_WRITE)
            ?: HotkeySpec()
        scope.launch(Dispatchers.IO) {
            try {
                val origin = PopupPositioner.currentOrigin(widthDp = 440, heightDp = 360)
                val noticeOrigin = PopupPositioner.currentOrigin(widthDp = 420, heightDp = 88)
                val outcome = runMixedWriteFlow(
                    spec = writeSpec,
                    capturer = selectionCapturer,
                    writer = mixedWriter
                )
                scope.launch(Dispatchers.Swing) {
                    when (outcome) {
                        is MixedWriteOutcome.Replaced -> {
                            mixedPopup = null
                            showWriteNotice(formatWriteNotice(outcome.done), outcome.done.queued, noticeOrigin)
                        }
                        is MixedWriteOutcome.ShowPopup -> {
                            dismissWriteNotice()
                            mixedPopup = MixedPopupState(outcome.result, origin)
                        }
                        is MixedWriteOutcome.Hint -> {
                            mixedPopup = null
                            showWriteNotice(outcome.message, emptyList(), noticeOrigin)
                        }
                    }
                }
            } finally {
                capturing.set(false)
            }
        }
    }

    fun retryMixedWriteAllowSensitive(text: String) {
        val origin = mixedPopup?.origin ?: PopupPositioner.currentOrigin(widthDp = 440, heightDp = 360)
        scope.launch(Dispatchers.IO) {
            val result = withTimeoutOrNull(8_000L) {
                mixedWriter.complete(text, allowSensitiveOnce = true)
            } ?: MixedResult.Failed("Sunucu zamanında yanıt vermedi. Tekrar dene.")
            scope.launch(Dispatchers.Swing) {
                mixedPopup = MixedPopupState(result, origin)
            }
        }
    }

    fun saveMixedWordsManually(words: List<MixedWord>, contextSentence: String) {
        val current = mixedPopup ?: return
        val done = current.result as? MixedResult.Done ?: return
        launchAction("Kelimeler kaydedilemedi.") {
            val queued = mixedWriter.queueWords(words, contextSentence)
            mixedPopup = current.copy(result = done.copy(queued = queued))
            queued.firstOrNull()?.let { first ->
                val trLabel = first.tr.ifBlank { first.word }
                showToast("$trLabel → ${first.word}, sıraya eklendi")
            }
        }
    }

    fun undoWriteQueued(queued: List<QueuedMixedWord>) {
        dismissWriteNotice()
        val currentPopup = mixedPopup
        if (currentPopup != null && currentPopup.result is MixedResult.Done) {
            mixedPopup = currentPopup.copy(result = currentPopup.result.copy(queued = emptyList()))
        }
        launchAction("Geri alma başarısız.") {
            val removed = mixedWriter.undoQueuedWords(queued)
            showToast(if (removed > 0) "$removed kelime geri alındı." else "Geri alınacak yeni kelime yok.")
        }
    }

    fun showWriteNotice(message: String, queued: List<QueuedMixedWord>, origin: Pair<Int, Int>) {
        writeNoticeDismissJob?.cancel()
        writeNoticeOrigin = origin
        writeNotice = WriteNoticeState(message, queued)
        writeNoticeDismissJob = scope.launch {
            delay(8_000L)
            writeNotice = null
        }
    }

    fun dismissWriteNotice() {
        writeNoticeDismissJob?.cancel()
        writeNoticeDismissJob = null
        writeNotice = null
    }

    fun dismissMixedPopup() {
        mixedPopup = null
    }

    private fun formatWriteNotice(done: MixedResult.Done): String {
        val first = done.queued.firstOrNull()
        return if (first != null) {
            val trLabel = first.tr.ifBlank { first.word }
            val base = "$trLabel → ${first.word}, sıraya eklendi"
            if (done.queued.size > 1) "$base (+${done.queued.size - 1})" else base
        } else {
            "Cümle İngilizceye tamamlandı."
        }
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

    fun startDailySession(mode: com.snapword.app.domain.study.StudyMode = com.snapword.app.domain.study.StudyMode.MIXED) {
        showPendingUndo(null)
        storyActive = false
        audioActive = false
        duelActive = false
        sessionActive = true
        sessionController.startWithMode(mode)
    }

    fun startSelectedSession(ids: Set<Long>) {
        if (ids.isEmpty()) return
        showPendingUndo(null)
        storyActive = false
        audioActive = false
        duelActive = false
        selectedTab = DesktopTab.TODAY
        sessionActive = true
        sessionController.startSelected(ids)
    }

    fun startPackSession(packId: Long, packName: String, roundSize: Int, practiceMode: Boolean) {
        showPendingUndo(null)
        storyActive = false
        audioActive = false
        duelActive = false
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
        if (spec.format() == prefs.settings.value.writeHotkeySpec) {
            return "Bu kısayol karışık yaz özelliği tarafından kullanılıyor."
        }
        prefs.setHotkeySpec(spec.format())
        hotkeyManager.updateHotkey(spec)
        return warning
    }

    fun applyWriteHotkey(spec: HotkeySpec): String? {
        val warning = spec.validationWarning()
        if (spec.isBlocked()) return warning
        if (spec.format() == prefs.settings.value.hotkeySpec) {
            return "Bu kısayol çeviri penceresi tarafından kullanılıyor."
        }
        prefs.setWriteHotkeySpec(spec.format())
        hotkeyManager.updateWriteHotkey(spec)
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
        selectionWatcher.stop()
        hotkeyManager.stop()
        enrichScheduler.stop()
        backupService.stop()
        browserBridge.stop()
        syncService.stop()
        speaker.shutdown()
        dictionary.close()
        store.close()
        singleInstanceGuard.close()
        scope.cancel()
    }
}

internal sealed interface MixedWriteOutcome {
    data class Replaced(val done: MixedResult.Done) : MixedWriteOutcome
    data class ShowPopup(val result: MixedResult) : MixedWriteOutcome
    data class Hint(val message: String) : MixedWriteOutcome
}

internal suspend fun runMixedWriteFlow(
    spec: HotkeySpec,
    capturer: WindowsSelectionCapturer,
    writer: MixedWriter,
    timeoutMs: Long = 8_000L
): MixedWriteOutcome {
    val window = capturer.foregroundWindow()
    val original = when (val capture = capturer.capture(spec)) {
        is CaptureResult.SelectedText -> capture.cleaned
        is CaptureResult.Failed -> return MixedWriteOutcome.Hint(capture.reason)
        CaptureResult.NoSelection -> return MixedWriteOutcome.Hint("Önce cümleyi seç")
    }
    val result = withTimeoutOrNull(timeoutMs) {
        writer.complete(original)
    } ?: MixedResult.Failed("Sunucu zamanında yanıt vermedi. Tekrar dene.")

    if (result !is MixedResult.Done) {
        return MixedWriteOutcome.ShowPopup(result)
    }
    val still = (capturer.capture(spec) as? CaptureResult.SelectedText)?.cleaned
    if (capturer.foregroundWindow() != window || still != original) {
        return MixedWriteOutcome.ShowPopup(result)
    }
    return if (capturer.replaceSelection(result.text)) {
        MixedWriteOutcome.Replaced(result)
    } else {
        MixedWriteOutcome.ShowPopup(result)
    }
}

