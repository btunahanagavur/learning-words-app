package com.vocabolt.ui

import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.remote.AiGateway
import com.snapword.app.data.remote.AiProxyConfigCache
import com.snapword.app.data.remote.CatalogPackItem
import com.snapword.app.data.remote.GatewayOutcome
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.PackPart
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.StoryPlan
import com.snapword.app.domain.study.StoryPlanner
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.i18n.stringsFor
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.popup.LookupController
import com.snapword.app.ui.popup.LookupUiState
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.DailySessionUiState
import com.snapword.app.ui.screens.SessionConfig
import com.vocabolt.ui.data.IosDatabase
import com.vocabolt.ui.data.IosOfflineDictionary
import com.vocabolt.ui.data.defaultIosDatabasePath
import com.vocabolt.ui.platform.IosAuthResult
import com.vocabolt.ui.platform.IosBackupService
import com.vocabolt.ui.platform.IosClipboard
import com.vocabolt.ui.platform.IosDriveAuth
import com.vocabolt.ui.platform.IosPrefsStore
import com.vocabolt.ui.platform.IosQrScanner
import com.vocabolt.ui.platform.IosReminderScheduler
import com.vocabolt.ui.platform.IosSecretStore
import com.vocabolt.ui.platform.IosSettings
import com.vocabolt.ui.platform.IosShareCardRenderer
import com.vocabolt.ui.platform.IosSpeaker
import com.vocabolt.ui.platform.IosSyncService
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalForeignApi::class)
class IosAppController : VocaIosHost {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val db = IosDatabase(defaultIosDatabasePath())
    private val dictionary = IosOfflineDictionary()
    private val secretStore = IosSecretStore()
    private val prefs = IosPrefsStore(secretStore)
    private val speaker = IosSpeaker { prefs.settings.value.speechRate }
    private val reminderScheduler = IosReminderScheduler()
    private val packCatalogClient = PackCatalogClient()
    private val qrScanner = IosQrScanner()
    private val aiProxyConfigCache = AiProxyConfigCache()
    private val infoPlistProxyUrl: String by lazy {
        (NSBundle.mainBundle.objectForInfoDictionaryKey("VocaBoltAiProxyUrl") as? String)
            ?.trim()?.trimEnd('/').orEmpty()
    }

    private val packRepository = PackRepository(store = db, txRunner = db)
    private val wordRepository = WordRepository(
        store = db,
        txRunner = db,
        packDailyFlow = packRepository.observePackDailyStats(),
        packReviews = db::getAllPackReviewsOnce
    )
    private val backupService = IosBackupService(wordRepository, packRepository, prefs)
    private val driveAuth = IosDriveAuth(secretStore, prefs)
    private val syncService = IosSyncService(driveAuth, wordRepository, packRepository, prefs, backupService)
    private val pendingQrParts = LinkedHashMap<String, MutableList<PackPart>>()

    override val dictMeta: DictMeta = dictionary.getMeta()

    private val pipeline = TranslationPipeline(
        repository = wordRepository,
        offlineLookup = { q -> dictionary.lookup(q) },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = {
            val s = prefs.settings.value
            s.onlineConsentAsked && s.onlineEnrichment
        },
        turkishCandidates = { q -> dictionary.turkishCandidates(q) },
        spellSuggestions = { q -> dictionary.spellSuggestions(q) },
        recallGateEnabled = { prefs.settings.value.recallGateEnabled },
        trLinkLookup = { w -> dictionary.lookupTrLink(w) },
        proxySentenceTranslate = { sentence ->
            val s = prefs.settings.value
            val proxyUrl = prefs.effectiveAiProxyUrl(infoPlistProxyUrl)
            if (!s.aiProxyEnabled || !s.onlineConsentAsked || !s.onlineEnrichment || prefs.getApiKey().isNotBlank() || proxyUrl.isBlank()) {
                GatewayOutcome.Busy
            } else if (!aiProxyConfigCache.isSentenceAllowed(proxyUrl)) {
                GatewayOutcome.Busy
            } else {
                AiGateway.translateSentence(
                    sentence = sentence,
                    userApiKey = "",
                    model = prefs.getModel(),
                    idTokenProvider = { driveAuth.getValidAiProxyIdToken() },
                    proxyBaseUrl = proxyUrl
                )
            }
        }
    )

    private val mixedWriter = MixedWriter(
        repository = wordRepository,
        offlineLookup = { q -> dictionary.lookup(q) },
        turkishCandidates = { q -> dictionary.turkishCandidates(q) },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = {
            val s = prefs.settings.value
            s.onlineConsentAsked && s.onlineEnrichment
        },
        autoSaveProvider = { prefs.settings.value.autoSave },
        aiProxyEnabled = { prefs.settings.value.aiProxyEnabled },
        proxyUrlProvider = { prefs.effectiveAiProxyUrl(infoPlistProxyUrl) },
        idTokenProvider = { driveAuth.getValidAiProxyIdToken() },
        remoteConfigProvider = { url -> aiProxyConfigCache.get(url) }
    )

    private val lookupController = LookupController(
        scope = scope,
        repository = wordRepository,
        pipeline = pipeline,
        autoSaveProvider = { prefs.settings.value.autoSave }
    )

    private val sessionController = DailySessionController(
        scope = scope,
        repository = wordRepository,
        config = {
            val s = prefs.settings.value
            SessionConfig(
                size = s.sessionSize,
                dailyNewLimit = s.dailyNewLimit,
                typingEnabled = s.typingQuestions
            )
        },
        autoStart = false,
        trLinkLookup = { w -> dictionary.lookupTrLink(w) },
        extraExamplesProvider = { w -> dictionary.examplesForWord(w, 5) },
        badgeSnapshotProvider = { computeCurrentBadges().first }
    )

    override val settings: StateFlow<IosUiSettings> = prefs.settings
        .map { it.toUi() }
        .stateIn(scope, SharingStarted.Eagerly, prefs.settings.value.toUi())

    override val stats: StateFlow<DashboardStats> = prefs.settings
        .map { it.dailyGoal }
        .flatMapLatest { goal -> wordRepository.observeDashboardStats(goal) }
        .stateIn(scope, SharingStarted.Eagerly, DashboardStats(dailyGoal = prefs.settings.value.dailyGoal))

    override val statusCounts: StateFlow<WordStatusCounts> = wordRepository
        .observeStatusCounts()
        .stateIn(scope, SharingStarted.Eagerly, WordStatusCounts())

    override val sessionCounts: StateFlow<SessionCounts> = prefs.settings
        .map { it.sessionSize to it.dailyNewLimit }
        .flatMapLatest { (size, newLimit) -> wordRepository.observeSessionCounts(size, newLimit) }
        .stateIn(scope, SharingStarted.Eagerly, SessionCounts())

    override val learningReport: StateFlow<LearningReport> = wordRepository
        .observeLearningReport()
        .stateIn(scope, SharingStarted.Eagerly, LearningReport())

    override val missingWords: StateFlow<List<String>> = wordRepository
        .observeMissingLookupWords()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _badges = MutableStateFlow<List<BadgeState>>(emptyList())
    override val badges: StateFlow<List<BadgeState>> = _badges.asStateFlow()

    private val _topField = MutableStateFlow<String?>(null)
    override val topField: StateFlow<String?> = _topField.asStateFlow()

    private val _bestHour = MutableStateFlow(com.snapword.app.domain.study.BestHourReport())
    override val bestHour: StateFlow<com.snapword.app.domain.study.BestHourReport> = _bestHour.asStateFlow()

    private val _mixedResult = MutableStateFlow<MixedResult?>(null)
    override val mixedResult: StateFlow<MixedResult?> = _mixedResult.asStateFlow()

    private val _mixedLoading = MutableStateFlow(false)
    override val mixedLoading: StateFlow<Boolean> = _mixedLoading.asStateFlow()

    private val _storyState = MutableStateFlow(IosStoryUiState())
    override val storyState: StateFlow<IosStoryUiState> = _storyState.asStateFlow()

    override val syncState: StateFlow<IosSyncUiState> = syncService.uiState

    override val allWords: StateFlow<List<WordEntry>> = wordRepository
        .observeAllWords()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val packSummaries: StateFlow<List<PackSummary>> = packRepository
        .observePackSummaries()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val sessionState: StateFlow<DailySessionUiState> = sessionController.state
    override val lookupState: StateFlow<LookupUiState> = lookupController.state

    private val _lookupSheetOpen = MutableStateFlow(false)
    override val lookupSheetOpen: StateFlow<Boolean> = _lookupSheetOpen.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    override val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingPackFile = MutableStateFlow<VocaboltFile.PackFile?>(null)
    override val pendingPackFile: StateFlow<VocaboltFile.PackFile?> = _pendingPackFile.asStateFlow()

    private val _pendingDuplicatePack = MutableStateFlow<Pair<Pack, VocaboltFile.PackFile>?>(null)
    override val pendingDuplicatePack: StateFlow<Pair<Pack, VocaboltFile.PackFile>?> = _pendingDuplicatePack.asStateFlow()

    private val _sessionActive = MutableStateFlow(false)
    override val sessionActive: StateFlow<Boolean> = _sessionActive.asStateFlow()

    private val _selectedTab = MutableStateFlow(IosTab.TODAY)
    override val selectedTab: StateFlow<IosTab> = _selectedTab.asStateFlow()

    init {
        val bootMsg = "VOCABOLT_IOS_BOOT fts4=${db.ftsAvailable} dictEntries=${dictMeta.entryCount} dictErr=${dictMeta.error}"
        println(bootMsg)
        scope.launch(ioDispatcher) {
            backupService.maybeRunWeeklyAutoBackup()
        }
        syncService.start(scope)
        scope.launch {
            var prevFinished = false
            sessionController.state.collect { st ->
                if (!prevFinished && st.finished) {
                    syncService.onSessionEnded()
                }
                prevFinished = st.finished
            }
        }
        scope.launch {
            stats.collect { refreshBadges() }
        }
    }

    private suspend fun computeCurrentBadges(): Pair<List<BadgeState>, String?> {
        val (facts, list) = wordRepository.computeProgressBadges(
            fieldLookup = { words -> dictionary.fieldsForWords(words) },
            trapLookup = { words -> dictionary.trapWords(words) }
        )
        return list to facts.topField
    }

    private fun refreshBadges() {
        scope.launch {
            runCatching { computeCurrentBadges() }.onSuccess { (list, field) ->
                _badges.value = list
                _topField.value = field
            }
            runCatching { wordRepository.computeBestStudyHour() }.onSuccess { report ->
                _bestHour.value = report
            }
        }
    }

    override fun selectTab(tab: IosTab) {
        _selectedTab.value = tab
    }

    override fun clearToast() {
        _toastMessage.value = null
    }

    override fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Deep links ---

    fun handleLookupUrl(rawText: String) {
        val clean = rawText.trim().take(500)
        if (clean.isEmpty()) return
        _selectedTab.value = IosTab.TODAY
        _lookupSheetOpen.value = true
        lookupController.startWithText(clean)
    }

    fun handleIncomingFile(path: String) {
        scope.launch {
            val isTempCopy = path.startsWith(NSTemporaryDirectory())
            try {
                val bytes = backupService.readFileBytes(path)
                val fileName = path.substringAfterLast('/').substringAfter('_').ifBlank { "import.vocabolt" }
                importDecodedBytes(fileName, bytes)
            } catch (t: Throwable) {
                showToast(t.message ?: "Dosya açılamadı.")
            } finally {
                if (isTempCopy) {
                    NSFileManager.defaultManager.removeItemAtPath(path, error = null)
                }
            }
        }
    }

    private suspend fun importDecodedBytes(fileName: String, bytes: ByteArray) {
        val decoded = try {
            PackTextParser.decodePackBytes(bytes)
        } catch (t: Throwable) {
            showToast(t.message ?: "Dosya okunamadı.")
            return
        }
        val trimmed = decoded.trimStart()
        val parsedFile = try {
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                BackupManager.parseVocaboltFile(decoded)
            } else {
                null
            }
        } catch (e: IllegalArgumentException) {
            showToast(e.message ?: "Geçersiz dosya biçimi.")
            return
        }

        when (parsedFile) {
            is VocaboltFile.NotebookFile -> {
                backupService.takeSafetyBackup("import-oncesi")
                val stats = wordRepository.importBackup(parsedFile.backup)
                val packCount = packRepository.importPacksFromBackup(parsedFile.backup.packs)
                showToast("Defter aktarıldı: +${stats.added} yeni, ${stats.updated} güncelleme, $packCount paket.")
            }
            is VocaboltFile.PackFile -> {
                routeIncomingPack(parsedFile)
            }
            null -> {
                val lines = PackTextParser.parse(decoded)
                if (lines.isEmpty()) {
                    showToast("Dosyada kelime bulunamadı.")
                    return
                }
                val packName = fileName.substringBeforeLast('.').ifBlank { "Yeni Paket" }
                routeIncomingPack(
                    VocaboltFile.PackFile(
                        name = packName,
                        srcLang = "en",
                        dstLang = "tr",
                        words = lines
                    )
                )
            }
        }
    }

    private suspend fun routeIncomingPack(packFile: VocaboltFile.PackFile) {
        val existing = packRepository.findPackByName(packFile.name)
        if (existing != null) {
            _pendingDuplicatePack.value = existing to packFile
        } else {
            _pendingPackFile.value = packFile
            _selectedTab.value = IosTab.PACKS
        }
    }

    // --- Lookup & Clipboard ---

    override fun openManualLookup(note: String?) {
        _lookupSheetOpen.value = true
        lookupController.openManualSearch(note)
    }

    override fun openLookup(query: String) {
        val clean = query.trim().take(500)
        if (clean.isEmpty()) {
            openManualLookup()
            return
        }
        _lookupSheetOpen.value = true
        lookupController.startWithText(clean)
    }

    override fun pasteAndTranslate() {
        val clip = IosClipboard.readTextOnUserTap().take(500)
        if (clip.isBlank()) {
            openManualLookup("Pano boş.")
        } else {
            _lookupSheetOpen.value = true
            lookupController.startWithText(clip)
        }
    }

    override fun closeLookup() {
        _lookupSheetOpen.value = false
    }

    override fun lookupSubmitManual(query: String) {
        lookupController.submitManualQuery(query.trim().take(500))
    }

    override fun lookupSelectWord(word: String) {
        lookupController.selectWordFromMessage(word)
    }

    override fun lookupSelectCandidate(word: String) {
        lookupController.selectCandidate(word)
    }

    override fun lookupTranslateSentence() {
        lookupController.translateWholeMessage()
    }

    override fun lookupConfirmSensitive() {
        lookupController.confirmSensitiveLookup()
    }

    override fun lookupDeclineSensitive() {
        lookupController.declineSensitiveLookup()
    }

    override fun lookupRevealRecall() {
        lookupController.revealRecall()
    }

    override fun lookupAnswerRecall(remembered: Boolean) {
        lookupController.answerRecall(remembered)
    }

    override fun lookupDisableRecallGate() {
        prefs.setRecallGateEnabled(false)
        lookupController.disableRecallGateAndReveal()
        showToast("Hatırlama kontrolü kapatıldı.")
    }

    override fun lookupSaveCustomMeaning(word: String, turkish: String) {
        lookupController.saveCustomMeaning(word, turkish)
        showToast("Deftere kaydedildi.")
    }

    override fun lookupRefresh() {
        lookupController.refreshCurrent()
    }

    override fun lookupRetry() {
        lookupController.retryCurrent()
    }

    override fun lookupSaveManual() {
        lookupController.saveManual()
        showToast("Deftere kaydedildi.")
    }

    override fun lookupUndo() {
        lookupController.undo()
        showToast("Geri alındı.")
    }

    override fun speak(text: String) {
        speaker.speak(text)
    }

    override fun stopSpeaking() {
        speaker.stop()
    }

    override fun copyToClipboard(text: String) {
        IosClipboard.copyText(text)
        showToast("Kopyalandı.")
    }

    // --- Mixed writing ---

    override fun runMixedWrite(text: String, userConfirmed: Boolean) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        scope.launch {
            _mixedLoading.value = true
            val res = runCatching {
                mixedWriter.complete(clean, allowSensitiveOnce = userConfirmed)
            }.getOrElse {
                MixedResult.Failed(it.message ?: "Tamamlama başarısız.")
            }
            _mixedResult.value = res
            _mixedLoading.value = false
        }
    }

    override fun clearMixedResult() {
        _mixedResult.value = null
    }

    override fun pasteIntoMixedWrite(): String = IosClipboard.readTextOnUserTap().take(400)

    // --- Story mode (Stage 7) ---

    override fun setStorySource(source: IosStorySource) {
        _storyState.update { it.copy(source = source) }
    }

    override fun setStoryLevel(level: String) {
        _storyState.update { it.copy(level = level) }
    }

    override fun setStoryGenre(genre: String?) {
        _storyState.update { it.copy(preferredGenre = genre) }
    }

    override fun toggleStoryTurkish() {
        _storyState.update { it.copy(showTurkish = !it.showTurkish) }
    }

    override fun answerStoryQuestion(questionIdx: Int, optionIdx: Int) {
        _storyState.update { it.copy(pickedAnswers = it.pickedAnswers + (questionIdx to optionIdx)) }
    }

    override fun clearStory() {
        speaker.stop()
        _storyState.value = IosStoryUiState()
    }

    override fun generateStory() {
        if (_storyState.value.loading) return
        scope.launch {
            _storyState.update { it.copy(loading = true, error = null, showTurkish = false, pickedAnswers = emptyMap()) }
            val all = wordRepository.getAllWordsOnce()
            val now = nowMillis()
            val chosen = when (_storyState.value.source) {
                IosStorySource.DUE -> all.filter { !it.suspended && it.dueAt <= now }.take(6).ifEmpty { all.take(6) }
                IosStorySource.RECENT -> all.sortedByDescending { it.createdAt }.take(6)
                IosStorySource.HARDEST -> all.filter { it.wrongCount > 0 }.sortedByDescending { it.wrongCount }.take(6)
                    .ifEmpty { all.take(6) }
                IosStorySource.RANDOM -> all.shuffled().take(6)
            }
            if (chosen.size < 2) {
                _storyState.update {
                    it.copy(loading = false, error = "Hikâye üretmek için defterinde en az 2 kelime olmalı.")
                }
                return@launch
            }
            val s = prefs.settings.value
            if (!s.onlineConsentAsked || !s.onlineEnrichment) {
                _storyState.update {
                    it.copy(loading = false, error = "Hikâye üretmek için Ayarlar'dan çevrimiçi aramaya izin ver.")
                }
                return@launch
            }
            val apiKey = prefs.getApiKey().trim()
            if (apiKey.isEmpty()) {
                _storyState.update {
                    it.copy(loading = false, error = "Hikâye üretmek için Ayarlar'dan Gemini API anahtarı ekle.")
                }
                return@launch
            }
            val safeChosen = chosen.filter {
                SensitiveText.find(it.word) == null && SensitiveText.find(it.turkish) == null
            }
            if (safeChosen.size < 2) {
                _storyState.update {
                    it.copy(loading = false, error = "Hassas bilgi içeren kelimeler atlandı; hikâye için en az 2 uygun kelime gerekli.")
                }
                return@launch
            }
            val fields = dictionary.fieldsForWords(safeChosen.map { it.word }).values.flatten().toSet()
            val recent = s.recentStoryPlanKeys.mapNotNull { StoryPlan.fromKey(it) }
            val plan = StoryPlanner.next(
                fields = fields,
                recent = recent,
                random = Random.Default,
                preferredGenre = _storyState.value.preferredGenre
            )
            runCatching {
                GeminiTranslator.generateStory(
                    words = safeChosen,
                    level = _storyState.value.level,
                    apiKey = apiKey,
                    model = prefs.getModel(),
                    plan = plan
                )
            }.onSuccess { res ->
                prefs.addRecentStoryPlanKey(plan.key)
                _storyState.update {
                    it.copy(loading = false, targetWords = safeChosen, story = res, error = null)
                }
            }.onFailure { err ->
                _storyState.update {
                    it.copy(loading = false, error = err.message ?: "Hikâye üretilemedi.")
                }
            }
        }
    }

    // --- Study session ---

    override fun startDailySession() {
        _selectedTab.value = IosTab.TODAY
        _sessionActive.value = true
        sessionController.start()
    }

    override fun startSelectedSession(ids: Set<Long>) {
        if (ids.isEmpty()) return
        _selectedTab.value = IosTab.TODAY
        _sessionActive.value = true
        sessionController.startSelected(ids)
    }

    override fun startPackSession(packId: Long, packName: String, roundSize: Int, practiceMode: Boolean) {
        _selectedTab.value = IosTab.TODAY
        _sessionActive.value = true
        sessionController.startPack(
            packRepository = packRepository,
            packId = packId,
            packName = packName,
            roundSize = roundSize,
            practiceMode = practiceMode
        )
    }

    override fun exitSession() {
        scope.launch {
            sessionController.flushPendingReviewDirect()
            _sessionActive.value = false
            refreshBadges()
        }
    }

    override fun sessionChoose(option: String) = sessionController.choose(option)
    override fun sessionSubmitTyped(text: String) = sessionController.submitTyped(text)
    override fun sessionShowHint() = sessionController.showHint()
    override fun sessionReveal() = sessionController.reveal()
    override fun sessionSelfGrade(knew: Boolean) = sessionController.selfGrade(knew)
    override fun sessionDontKnow() = sessionController.dontKnow()
    override fun sessionAlreadyKnowIt() = sessionController.alreadyKnowIt()
    override fun sessionAcceptAnyway() = sessionController.acceptAnyway()
    override fun sessionNext() = sessionController.next()

    // --- Library ---

    override fun addOrUpdateWord(entry: WordEntry) {
        scope.launch {
            if (entry.id > 0L) {
                wordRepository.updateWordContent(entry)
                showToast("Kelime güncellendi.")
            } else {
                val now = nowMillis()
                wordRepository.upsertWord(
                    entry = entry.copy(createdAt = now, updatedAt = now, dueAt = now, enrichState = WordEntry.ENRICH_DONE),
                    overwriteContent = true,
                    incrementLookup = false
                )
                wordRepository.clearMissingLookupWords(entry.word.trim().lowercase())
                showToast("Kelime eklendi.")
            }
        }
    }

    override fun deleteWords(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        scope.launch {
            wordRepository.deleteWords(ids)
            showToast("${ids.size} kelime silindi.")
        }
    }

    override fun requeueWords(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        scope.launch {
            wordRepository.requeueWords(ids)
            showToast("${ids.size} kelime sıraya alındı.")
        }
    }

    override fun markWordsLearned(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        scope.launch {
            wordRepository.markWordsLearned(ids)
            showToast("${ids.size} kelime öğrenildi işaretlendi.")
        }
    }

    override fun pauseWords(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        scope.launch {
            wordRepository.pauseWords(ids)
            showToast("${ids.size} kelime duraklatıldı.")
        }
    }

    override fun addTagToWords(ids: Collection<Long>, tag: String) {
        if (ids.isEmpty() || tag.isBlank()) return
        scope.launch {
            wordRepository.addTagToWords(ids, tag)
        }
    }

    override fun createPackFromWords(name: String, entries: List<WordEntry>) {
        if (entries.isEmpty()) return
        scope.launch {
            packRepository.createPackFromNotebookWords(name, entries)
            showToast("\"$name\" paketi oluşturuldu.")
            _selectedTab.value = IosTab.PACKS
        }
    }

    override fun clearMissingWord(word: String) {
        scope.launch {
            wordRepository.clearMissingLookupWords(word.trim().lowercase())
        }
    }

    override suspend fun fillMissingWordsWithGemini(words: List<String>): Result<Int> = runCatching {
        val key = prefs.getApiKey()
        require(key.isNotBlank()) { "Önce Ayarlar'dan Gemini API anahtarını ekle." }
        val translated = GeminiTranslator.translateBatch(words.take(40), key, prefs.getModel())
        var added = 0
        val now = nowMillis()
        for ((w, line) in translated) {
            if (line.meaning.isBlank()) continue
            wordRepository.upsertWord(
                entry = WordEntry(
                    word = line.word.ifBlank { w },
                    turkish = line.meaning,
                    exampleEn = line.example,
                    exampleTr = line.exampleMeaning,
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now,
                    enrichState = WordEntry.ENRICH_DONE
                ),
                overwriteContent = false,
                incrementLookup = false
            )
            wordRepository.clearMissingLookupWords(w.trim().lowercase())
            added++
        }
        added
    }

    // --- Packs ---

    override fun observePackWords(packId: Long): Flow<List<PackWord>> = packRepository.observePackWords(packId)

    override suspend fun buildPackPreview(raw: String): PackImportPreview = withContext(ioDispatcher) {
        val lines = PackTextParser.parse(raw)
        PackTextParser.buildPreview(lines) { word -> dictionary.lookup(word) }
    }

    override suspend fun fillMissingWithGemini(words: List<String>): Result<Map<String, PackLine>> =
        runCatching {
            GeminiTranslator.translateBatch(
                words = words,
                apiKey = prefs.getApiKey(),
                model = prefs.getModel()
            )
        }

    override suspend fun savePackFromPreview(name: String, preview: PackImportPreview, targetPackId: Long?) {
        if (targetPackId != null) {
            val added = packRepository.addWordsToPack(targetPackId, preview.items)
            showToast("$added kelime eklendi.")
        } else {
            packRepository.createPackWithPreview(name, preview.items)
            showToast("\"$name\" kaydedildi.")
        }
    }

    override fun renamePack(packId: Long, newName: String) {
        scope.launch { packRepository.renamePack(packId, newName) }
    }

    override fun deletePack(packId: Long) {
        scope.launch {
            packRepository.deletePack(packId)
            showToast("Paket silindi.")
        }
    }

    override fun resetPackProgress(packId: Long) {
        scope.launch {
            packRepository.resetProgress(packId)
            showToast("Paket ilerlemesi sıfırlandı.")
        }
    }

    override fun setPackExamDate(packId: Long, examDay: Long) {
        scope.launch {
            packRepository.setPackExamDate(packId, examDay, nowMillis())
            showToast(if (examDay > 0L) "Sınav planı güncellendi." else "Sınav tarihi kaldırıldı.")
        }
    }

    override fun setPackDailyNew(packId: Long, dailyNew: Int) {
        scope.launch {
            packRepository.setPackDailyNew(packId, dailyNew)
        }
    }

    override suspend fun fetchReadyPackCatalog(): Result<PackCatalogIndex> = runCatching {
        packCatalogClient.fetchCatalog()
    }

    override suspend fun downloadReadyPack(item: CatalogPackItem): Result<Pack> = runCatching {
        val lines = packCatalogClient.downloadPackLines(item)
        val packId = packRepository.createPackWithWords(name = item.name, lines = lines)
        packRepository.getPackById(packId) ?: Pack(id = packId, name = item.name)
    }

    override suspend fun buildPackQrPayloads(packId: Long): Result<List<String>> = runCatching {
        val classPack = packRepository.enableClassModeOnPack(packId)
        ClassQr.encodePack(classPack.name, classPack.words)
    }

    override suspend fun buildStudentResultQrPayload(packId: Long, studentNumber: String): String? {
        val pack = packRepository.getPackById(packId) ?: return null
        val words = packRepository.getPackWordsOnce(packId)
        val classPack = ClassroomHelper.toClassPack(pack, words)
        val res = ClassroomHelper.buildStudentResult(classPack.id, studentNumber, words)
        return ClassQr.encodeResult(res)
    }

    override suspend fun importClassQrPayload(raw: String, targetPackId: Long?): Result<String> = runCatching {
        val clean = raw.trim()
        if (clean.startsWith("VBR1|")) {
            val packId = targetPackId ?: error("Öğrenci sonucunu eklemek için önce ilgili sınıf paketini aç.")
            val res = packRepository.saveScannedStudentResult(packId, clean)
                ?: error("Öğrenci sonuç kodu bu paketle eşleşmiyor.")
            return@runCatching "No ${res.number} sonucu kaydedildi."
        }
        val part = ClassQr.decodePart(clean) ?: ClassQr.plainTextPart(clean) ?: error("Geçersiz QR / paket kodu.")
        val list = pendingQrParts.getOrPut(part.id) { mutableListOf() }
        list.removeAll { it.index == part.index }
        list.add(part)
        val assembled = ClassQr.assemble(list)
        if (assembled != null) {
            pendingQrParts.remove(part.id)
            val rawText = assembled.words.joinToString("\n") { "${it.first}\t${it.second}" }
            val preview = buildPackPreview(rawText)
            packRepository.createClassPackFromQr(assembled, preview.items)
            "\"${assembled.name}\" sınıf paketi eklendi (${assembled.words.size} kelime)."
        } else {
            "Parça ${list.size}/${part.total} alındı. Kalan parçaları yapıştır."
        }
    }

    override fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> =
        packRepository.observeClassResults(classId)

    override fun scanQrWithCamera(targetPackId: Long?, onScanned: ((String) -> Unit)?) {
        qrScanner.scan(
            onResult = { code ->
                if (onScanned != null) {
                    onScanned(code)
                } else {
                    scope.launch {
                        importClassQrPayload(code, targetPackId = targetPackId).fold(
                            onSuccess = { msg -> showToast(msg) },
                            onFailure = { err -> showToast(err.message ?: "Kod okunamadı.") }
                        )
                    }
                }
            },
            onError = { msg -> showToast(msg) }
        )
    }

    override fun createPackFromHardest(className: String, words: List<PackWord>) {
        if (words.isEmpty()) return
        scope.launch {
            val lines = words.map {
                PackLine(
                    word = it.word,
                    meaning = it.meaning,
                    example = it.exampleSource,
                    exampleMeaning = it.exampleTarget
                )
            }
            val newName = "$className — Zorlanılanlar"
            packRepository.createPackWithWords(name = newName, lines = lines)
            showToast("\"$newName\" paketi oluşturuldu (${lines.size} kelime).")
        }
    }

    override fun deleteClassPack(packId: Long) {
        scope.launch {
            packRepository.deletePack(packId)
            showToast("Sınıf ve sonuçları silindi.")
        }
    }

    override fun sharePack(packId: Long) {
        scope.launch {
            val pack = packRepository.getPackById(packId) ?: return@launch
            val content = packRepository.exportPackVocabolt(packId)
            val safe = pack.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "paket" }
            backupService.shareTextAsFile("$safe.vocabolt", content)
        }
    }

    override fun copyPackWordToNotebook(packWord: PackWord) {
        copyPackToNotebook(listOf(packWord))
    }

    override fun copyPackToNotebook(packWords: List<PackWord>) {
        if (packWords.isEmpty()) return
        scope.launch {
            val added = packRepository.copyWordsToNotebook(packWords, wordRepository)
            showToast("$added kelime deftere eklendi.")
        }
    }

    override fun consumePendingPackFile() {
        _pendingPackFile.value = null
    }

    override fun resolveDuplicatePack(updateExisting: Boolean) {
        val pair = _pendingDuplicatePack.value ?: return
        _pendingDuplicatePack.value = null
        val (existing, incoming) = pair
        scope.launch {
            if (updateExisting) {
                val (added, updated) = packRepository.updatePackPreservingProgress(existing.id, incoming.words)
                showToast("\"${existing.name}\" güncellendi: +$added yeni, $updated güncelleme.")
                _selectedTab.value = IosTab.PACKS
            } else {
                _pendingPackFile.value = incoming.copy(name = "${incoming.name} (2)")
                _selectedTab.value = IosTab.PACKS
            }
        }
    }

    override fun dismissDuplicatePack() {
        _pendingDuplicatePack.value = null
    }

    override fun pickImportFile() {
        backupService.pickDocument(
            onPicked = { fileName, bytes ->
                scope.launch { importDecodedBytes(fileName, bytes) }
            },
            onError = { msg -> showToast(msg) }
        )
    }

    override fun pickPackFileForPreview(onText: (fileName: String, text: String) -> Unit) {
        backupService.pickDocument(
            onPicked = { fileName, bytes ->
                scope.launch {
                    val decoded = runCatching { PackTextParser.decodePackBytes(bytes) }
                        .getOrElse {
                            showToast(it.message ?: "Dosya okunamadı.")
                            return@launch
                        }
                    onText(fileName, decoded)
                }
            },
            onError = { msg -> showToast(msg) }
        )
    }

    override fun exportNotebook() {
        scope.launch {
            val content = backupService.buildNotebookVocabolt()
            backupService.shareTextAsFile("vocabolt-defter.vocabolt", content)
        }
    }

    override fun saveBackupCopy() {
        scope.launch {
            val content = backupService.buildNotebookVocabolt()
            backupService.shareTextAsFile("vocabolt-yedek.vocabolt", content)
        }
    }

    override fun runBackupNow() {
        scope.launch {
            val ok = backupService.runAutoBackupNow()
            showToast(if (ok) "Yedek Dosyalar/VocaBolt klasörüne kaydedildi." else "Yedeklenecek veri yok.")
        }
    }

    // --- Share cards (Stage 7) ---

    override fun shareAchievementCard(type: ShareCardType, includeWords: Boolean) {
        val sampleWords = if (includeWords) {
            allWords.value.filter { it.learned }.take(6).map { it.word }
        } else {
            emptyList()
        }
        val content = ShareCardContent.fromStats(
            type = type,
            stats = stats.value,
            badges = badges.value,
            includeWords = includeWords,
            sampleWords = sampleWords,
            topField = topField.value
        )
        IosShareCardRenderer.shareCard(content) { err -> showToast(err) }
    }

    // --- Google Drive Sync (Stage 8) ---

    override fun signInDriveAndSync() {
        scope.launch {
            when (val res = driveAuth.signInDrive()) {
                is IosAuthResult.Success -> {
                    val syncRes = syncService.syncNow(manual = true)
                    if (syncRes is SyncOutcome.Success) {
                        showToast(stringsFor(prefs.settings.value.appLanguage).syncSuccessToast)
                    }
                }
                is IosAuthResult.NotConfigured -> showToast(res.message)
                is IosAuthResult.Failed -> showToast(res.message)
            }
        }
    }

    override fun signOutDrive() {
        scope.launch {
            driveAuth.signOutDrive()
            syncService.resetStateOnSignOut()
            showToast("Google Drive bağlantısı kesildi.")
        }
    }

    override fun syncDriveNow(confirmFirstSync: Boolean, confirmLargeDelete: Boolean) {
        scope.launch {
            val res = syncService.syncNow(
                manual = true,
                confirmFirstSync = confirmFirstSync,
                confirmLargeDelete = confirmLargeDelete
            )
            if (res is SyncOutcome.Success) {
                showToast(stringsFor(prefs.settings.value.appLanguage).syncSuccessToast)
            }
        }
    }

    override fun clearSyncDialogs() {
        syncService.clearPendingDialogs()
    }

    override fun deleteDriveCloudData() {
        scope.launch {
            runCatching { syncService.deleteCloudData() }
                .onSuccess { count -> showToast("Buluttan $count dosya silindi.") }
                .onFailure { err -> showToast(err.message ?: "Bulut verileri silinemedi.") }
        }
    }

    // --- Settings & AI Proxy ---

    override fun getApiKey(): String = prefs.getApiKey()
    override fun setApiKey(key: String): Boolean = prefs.setApiKey(key)

    override fun testGeminiConnection(key: String, model: String, onResult: (Result<String>) -> Unit) {
        scope.launch {
            val res = runCatching { GeminiTranslator.testConnection(key, model) }
            onResult(res)
        }
    }

    override fun setModel(model: String) = prefs.setModel(model)
    override fun completeOnlineConsent(allowOnline: Boolean) = prefs.completeOnlineConsent(allowOnline)
    override fun setOnlineEnrichment(v: Boolean) = prefs.setOnlineEnrichment(v)
    override fun setRecallGateEnabled(v: Boolean) = prefs.setRecallGateEnabled(v)
    override fun markRecallGateIntroSeen() = prefs.markRecallGateIntroSeen()
    override fun setTeacherMode(v: Boolean) = prefs.setTeacherMode(v)
    override fun setAiProxyEnabled(v: Boolean) = prefs.setAiProxyEnabled(v)
    override fun markAiProxyNoticeSeen() = prefs.markAiProxyNoticeSeen()
    override fun setAiProxyUrl(url: String): Result<String> = prefs.setAiProxyUrl(url)

    override fun signInAiProxy() {
        scope.launch {
            when (val res = driveAuth.signInAiProxy()) {
                is IosAuthResult.Success -> showToast("AI aracısı için Google kimliği bağlandı.")
                is IosAuthResult.NotConfigured -> showToast(res.message)
                is IosAuthResult.Failed -> showToast(res.message)
            }
        }
    }

    override fun signOutAiProxy() {
        scope.launch {
            driveAuth.signOutAiProxy()
            showToast("AI aracısı Google oturumu kapatıldı.")
        }
    }

    override fun setAutoSave(v: Boolean) = prefs.setAutoSave(v)
    override fun setAutoSpeak(v: Boolean) = prefs.setAutoSpeak(v)
    override fun setSortMode(mode: SortMode) = prefs.setSortMode(mode)
    override fun setSpeechRate(rate: Float) = prefs.setSpeechRate(rate)
    override fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    override fun setAppLanguage(lang: AppLanguage) = prefs.setAppLanguage(lang)
    override fun setDailyGoal(goal: Int) = prefs.setDailyGoal(goal)
    override fun setSessionSize(size: Int) = prefs.setSessionSize(size)
    override fun setDailyNewLimit(limit: Int) = prefs.setDailyNewLimit(limit)
    override fun setTypingQuestions(v: Boolean) = prefs.setTypingQuestions(v)
    override fun setPackRoundSize(size: Int) = prefs.setPackRoundSize(size)

    override fun setReminderEnabled(v: Boolean) {
        prefs.setReminderEnabled(v)
        syncReminder()
    }

    override fun setReminderHour(hour: Int) {
        prefs.setReminderHour(hour)
        syncReminder()
    }

    private fun syncReminder() {
        val s = prefs.settings.value
        val strings = stringsFor(s.appLanguage)
        reminderScheduler.sync(
            enabled = s.reminderEnabled,
            hour = s.reminderHour,
            title = "VocaBolt",
            body = strings.tabToday,
            onDenied = {
                prefs.setReminderEnabled(false)
                showToast("Bildirim izni verilmedi.")
            }
        )
    }

    override suspend fun speakAndWait(text: String, turkish: Boolean) {
        speaker.speakAndWait(text, turkish = turkish)
    }

    override suspend fun lookupTrapHint(word: String): String? =
        kotlinx.coroutines.withContext(ioDispatcher) {
            dictionary.lookupTrLink(word)?.takeIf { it.isTrap }?.lookalike?.takeIf { it.isNotBlank() }
        }

    override suspend fun randomDuelWords(
        difficulty: com.snapword.app.domain.duel.DuelDifficulty,
        limit: Int
    ): List<Pair<String, String>> = kotlinx.coroutines.withContext(ioDispatcher) {
        dictionary.randomDuelWords(difficulty, limit)
    }

    override suspend fun getPackWordsOnce(packId: Long): List<PackWord> =
        kotlinx.coroutines.withContext(ioDispatcher) {
            packRepository.getPackWordsOnce(packId)
        }

    override suspend fun getAllWordsOnce(): List<WordEntry> =
        kotlinx.coroutines.withContext(ioDispatcher) {
            wordRepository.getAllWordsOnce()
        }

    override fun saveExamWrongWordsToNotebook(words: List<com.snapword.app.domain.study.PackExamQuestion>) {
        if (words.isEmpty()) return
        scope.launch {
            for (wq in words) {
                wordRepository.upsertWord(
                    WordEntry(
                        word = wq.word,
                        turkish = wq.correctMeaning,
                        tags = "sinav-yanlis",
                        enrichState = WordEntry.ENRICH_DONE
                    ),
                    overwriteContent = false,
                    incrementLookup = false
                )
            }
            showToast("${words.size} kelime deftere eklendi.")
        }
    }

    private fun IosSettings.toUi(): IosUiSettings {
        val storedKey = if (hasApiKey) prefs.getApiKey() else ""
        val hint = if (storedKey.length >= 4) "••••${storedKey.takeLast(4)}" else if (hasApiKey) "••••" else ""
        return IosUiSettings(
            hasApiKey = hasApiKey,
            apiKeyMaskedHint = hint,
            model = model,
            onlineEnrichment = onlineEnrichment,
            onlineConsentAsked = onlineConsentAsked,
            recallGateEnabled = recallGateEnabled,
            recallGateIntroSeen = recallGateIntroSeen,
            teacherMode = teacherMode,
            aiProxyEnabled = aiProxyEnabled,
            aiProxyNoticeSeen = aiProxyNoticeSeen,
            aiProxyUrl = aiProxyUrl,
            hasAiProxySignIn = hasAiProxySignIn,
            autoSave = autoSave,
            autoSpeak = autoSpeak,
            sortMode = sortMode,
            speechRate = speechRate,
            themeMode = themeMode,
            appLanguage = appLanguage,
            dailyGoal = dailyGoal,
            sessionSize = sessionSize,
            dailyNewLimit = dailyNewLimit,
            typingQuestions = typingQuestions,
            packRoundSize = packRoundSize,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            lastAutoBackupAt = lastAutoBackupAt,
            syncEnabled = syncEnabled,
            syncAccountEmail = syncAccountEmail,
            lastSyncAt = lastSyncAt
        )
    }
}
