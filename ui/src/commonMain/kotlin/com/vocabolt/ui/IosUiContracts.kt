package com.vocabolt.ui

import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.remote.CatalogPackItem
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.sync.ConnectedDeviceInfo
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.ui.popup.LookupUiState
import com.snapword.app.ui.screens.DailySessionUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class IosTab {
    TODAY, LIBRARY, PACKS, STATS, SETTINGS
}

enum class IosStorySource(val label: String) {
    DUE("Tekrar Bekleyenler"),
    RECENT("Son Eklenenler"),
    HARDEST("Zorlandıklarım"),
    RANDOM("Rastgele")
}

data class IosStoryUiState(
    val source: IosStorySource = IosStorySource.DUE,
    val level: String = "B1",
    val preferredGenre: String? = null,
    val loading: Boolean = false,
    val targetWords: List<WordEntry> = emptyList(),
    val story: GeminiTranslator.StoryResult? = null,
    val error: String? = null,
    val showTurkish: Boolean = false,
    val pickedAnswers: Map<Int, Int> = emptyMap()
)

data class IosSyncUiState(
    val syncing: Boolean = false,
    val lastOutcome: SyncOutcome? = null,
    val pendingFirstConfirm: SyncOutcome.NeedsFirstSyncConfirm? = null,
    val pendingLargeDelete: SyncOutcome.NeedsLargeDeleteConfirm? = null,
    val devices: List<ConnectedDeviceInfo> = emptyList(),
    val errorHint: String? = null
)

data class IosUiSettings(
    val hasApiKey: Boolean = false,
    val apiKeyMaskedHint: String = "",
    val model: String = "",
    val onlineEnrichment: Boolean = false,
    val onlineConsentAsked: Boolean = false,
    val recallGateEnabled: Boolean = true,
    val recallGateIntroSeen: Boolean = false,
    val teacherMode: Boolean = false,
    val aiProxyEnabled: Boolean = false,
    val aiProxyNoticeSeen: Boolean = false,
    val aiProxyUrl: String = "",
    val hasAiProxySignIn: Boolean = false,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: SortMode = SortMode.RECENT,
    val speechRate: Float = 0.5f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val typingQuestions: Boolean = true,
    val packRoundSize: Int = 10,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val lastAutoBackupAt: Long = 0L,
    val syncEnabled: Boolean = false,
    val syncAccountEmail: String = "",
    val lastSyncAt: Long = 0L
)

/**
 * Ortak Compose ekranlarının iOS platform katmanına eriştiği ince arayüz.
 */
interface VocaIosHost {
    val settings: StateFlow<IosUiSettings>
    val stats: StateFlow<DashboardStats>
    val statusCounts: StateFlow<WordStatusCounts>
    val sessionCounts: StateFlow<SessionCounts>
    val learningReport: StateFlow<LearningReport>
    val missingWords: StateFlow<List<String>>
    val badges: StateFlow<List<BadgeState>>
    val topField: StateFlow<String?>
    val bestHour: StateFlow<com.snapword.app.domain.study.BestHourReport>
    val mixedResult: StateFlow<MixedResult?>
    val mixedLoading: StateFlow<Boolean>
    val storyState: StateFlow<IosStoryUiState>
    val syncState: StateFlow<IosSyncUiState>
    val allWords: StateFlow<List<WordEntry>>
    val packSummaries: StateFlow<List<PackSummary>>
    val sessionState: StateFlow<DailySessionUiState>
    val lookupState: StateFlow<LookupUiState>
    val lookupSheetOpen: StateFlow<Boolean>
    val toastMessage: StateFlow<String?>
    val dictMeta: DictMeta
    val pendingPackFile: StateFlow<VocaboltFile.PackFile?>
    val pendingDuplicatePack: StateFlow<Pair<Pack, VocaboltFile.PackFile>?>
    val sessionActive: StateFlow<Boolean>
    val selectedTab: StateFlow<IosTab>

    fun selectTab(tab: IosTab)
    fun clearToast()
    fun showToast(msg: String)

    // Lookup & Clipboard (reads pasteboard ONLY on explicit tap)
    fun openManualLookup(note: String? = null)
    fun openLookup(query: String)
    fun pasteAndTranslate()
    fun closeLookup()
    fun lookupSubmitManual(query: String)
    fun lookupSelectWord(word: String)
    fun lookupSelectCandidate(word: String)
    fun lookupTranslateSentence()
    fun lookupConfirmSensitive()
    fun lookupDeclineSensitive()
    fun lookupRevealRecall()
    fun lookupAnswerRecall(remembered: Boolean)
    fun lookupDisableRecallGate()
    fun lookupSaveCustomMeaning(word: String, turkish: String)
    fun lookupRefresh()
    fun lookupRetry()
    fun lookupSaveManual()
    fun lookupUndo()
    fun speak(text: String)
    fun stopSpeaking()
    fun copyToClipboard(text: String)

    // Mixed writing (explicit tap only for pasteboard)
    fun runMixedWrite(text: String, userConfirmed: Boolean = false)
    fun clearMixedResult()
    fun pasteIntoMixedWrite(): String

    // Story mode (Stage 7)
    fun setStorySource(source: IosStorySource)
    fun setStoryLevel(level: String)
    fun setStoryGenre(genre: String?)
    fun generateStory()
    fun toggleStoryTurkish()
    fun answerStoryQuestion(questionIdx: Int, optionIdx: Int)
    fun clearStory()

    // Study session (aligned with DailySessionController)
    fun startDailySession()
    fun startSelectedSession(ids: Set<Long>)
    fun startPackSession(packId: Long, packName: String, roundSize: Int, practiceMode: Boolean)
    fun exitSession()
    fun sessionChoose(option: String)
    fun sessionSubmitTyped(text: String)
    fun sessionShowHint()
    fun sessionReveal()
    fun sessionSelfGrade(knew: Boolean)
    fun sessionDontKnow()
    fun sessionAlreadyKnowIt()
    fun sessionAcceptAnyway()
    fun sessionNext()

    // Library words & missing lookups
    fun addOrUpdateWord(entry: WordEntry)
    fun deleteWords(ids: Collection<Long>)
    fun requeueWords(ids: Collection<Long>)
    fun markWordsLearned(ids: Collection<Long>)
    fun pauseWords(ids: Collection<Long>)
    fun addTagToWords(ids: Collection<Long>, tag: String)
    fun createPackFromWords(name: String, entries: List<WordEntry>)
    fun clearMissingWord(word: String)
    suspend fun fillMissingWordsWithGemini(words: List<String>): Result<Int>

    // Packs, exam plan, catalog & classroom QR
    fun observePackWords(packId: Long): Flow<List<PackWord>>
    suspend fun buildPackPreview(raw: String): PackImportPreview
    suspend fun fillMissingWithGemini(words: List<String>): Result<Map<String, PackLine>>
    suspend fun savePackFromPreview(name: String, preview: PackImportPreview, targetPackId: Long?)
    fun renamePack(packId: Long, newName: String)
    fun deletePack(packId: Long)
    fun resetPackProgress(packId: Long)
    fun setPackExamDate(packId: Long, examDay: Long)
    fun setPackDailyNew(packId: Long, dailyNew: Int)
    suspend fun fetchReadyPackCatalog(): Result<PackCatalogIndex>
    suspend fun downloadReadyPack(item: CatalogPackItem): Result<Pack>
    suspend fun buildPackQrPayloads(packId: Long): Result<List<String>>
    suspend fun buildStudentResultQrPayload(packId: Long, studentNumber: String): String?
    suspend fun importClassQrPayload(raw: String, targetPackId: Long? = null): Result<String>
    fun scanQrWithCamera(targetPackId: Long? = null, onScanned: ((String) -> Unit)? = null)
    fun createPackFromHardest(className: String, words: List<PackWord>)
    fun deleteClassPack(packId: Long)
    fun observeClassResults(classId: String): Flow<List<ClassResultRecord>>
    fun sharePack(packId: Long)
    fun copyPackWordToNotebook(packWord: PackWord)
    fun copyPackToNotebook(packWords: List<PackWord>)
    fun consumePendingPackFile()
    fun resolveDuplicatePack(updateExisting: Boolean)
    fun dismissDuplicatePack()
    fun pickImportFile()
    fun pickPackFileForPreview(onText: (fileName: String, text: String) -> Unit)
    fun exportNotebook()
    fun saveBackupCopy()
    fun runBackupNow()

    // Share cards (Stage 7)
    fun shareAchievementCard(type: ShareCardType, includeWords: Boolean)

    // Google Drive Sync (Stage 8)
    fun signInDriveAndSync()
    fun signOutDrive()
    fun syncDriveNow(confirmFirstSync: Boolean = false, confirmLargeDelete: Boolean = false)
    fun clearSyncDialogs()
    fun deleteDriveCloudData()

    // Settings & AI Proxy (Stage 9)
    fun getApiKey(): String
    fun setApiKey(key: String): Boolean
    fun testGeminiConnection(key: String, model: String, onResult: (Result<String>) -> Unit)
    fun setModel(model: String)
    fun completeOnlineConsent(allowOnline: Boolean)
    fun setOnlineEnrichment(v: Boolean)
    fun setRecallGateEnabled(v: Boolean)
    fun markRecallGateIntroSeen()
    fun setTeacherMode(v: Boolean)
    fun setAiProxyEnabled(v: Boolean)
    fun markAiProxyNoticeSeen()
    fun setAiProxyUrl(url: String): Result<String>
    fun signInAiProxy()
    fun signOutAiProxy()
    fun setAutoSave(v: Boolean)
    fun setAutoSpeak(v: Boolean)
    fun setSortMode(mode: SortMode)
    fun setSpeechRate(rate: Float)
    fun setThemeMode(mode: ThemeMode)
    fun setAppLanguage(lang: AppLanguage)
    fun setDailyGoal(goal: Int)
    fun setSessionSize(size: Int)
    fun setDailyNewLimit(limit: Int)
    fun setTypingQuestions(v: Boolean)
    fun setPackRoundSize(size: Int)
    fun setReminderEnabled(v: Boolean)
    fun setReminderHour(hour: Int)

    // Stage 10 helpers (code-only parity)
    suspend fun speakAndWait(text: String, turkish: Boolean = false)
    suspend fun lookupTrapHint(word: String): String?
    suspend fun randomDuelWords(difficulty: com.snapword.app.domain.duel.DuelDifficulty, limit: Int = 40): List<Pair<String, String>>
    suspend fun getPackWordsOnce(packId: Long): List<PackWord>
    suspend fun getAllWordsOnce(): List<WordEntry>
    fun saveExamWrongWordsToNotebook(words: List<com.snapword.app.domain.study.PackExamQuestion>)
}
