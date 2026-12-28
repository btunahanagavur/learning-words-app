package com.vocabolt.ui

import com.snapword.app.data.local.DictMeta
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.ui.popup.LookupUiState
import com.snapword.app.ui.screens.DailySessionUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class IosTab {
    TODAY, LIBRARY, PACKS, STATS, SETTINGS
}

data class IosUiSettings(
    val hasApiKey: Boolean = false,
    val model: String = "",
    val onlineEnrichment: Boolean = true,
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
    val lastAutoBackupAt: Long = 0L
)

/**
 * Ortak Compose ekranlarının iOS platform katmanına eriştiği ince arayüz.
 */
interface VocaIosHost {
    val settings: StateFlow<IosUiSettings>
    val stats: StateFlow<DashboardStats>
    val statusCounts: StateFlow<WordStatusCounts>
    val sessionCounts: StateFlow<SessionCounts>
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
    fun lookupRefresh()
    fun lookupRetry()
    fun lookupSaveManual()
    fun lookupUndo()
    fun speak(text: String)
    fun copyToClipboard(text: String)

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

    // Library words
    fun addOrUpdateWord(entry: WordEntry)
    fun deleteWords(ids: Collection<Long>)
    fun requeueWords(ids: Collection<Long>)
    fun markWordsLearned(ids: Collection<Long>)
    fun pauseWords(ids: Collection<Long>)
    fun addTagToWords(ids: Collection<Long>, tag: String)
    fun createPackFromWords(name: String, entries: List<WordEntry>)

    // Packs
    fun observePackWords(packId: Long): Flow<List<PackWord>>
    suspend fun buildPackPreview(raw: String): PackImportPreview
    suspend fun fillMissingWithGemini(words: List<String>): Result<Map<String, PackLine>>
    suspend fun savePackFromPreview(name: String, preview: PackImportPreview, targetPackId: Long?)
    fun renamePack(packId: Long, newName: String)
    fun deletePack(packId: Long)
    fun resetPackProgress(packId: Long)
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

    // Settings
    fun getApiKey(): String
    fun setApiKey(key: String): Boolean
    fun testGeminiConnection(key: String, model: String, onResult: (Result<String>) -> Unit)
    fun setModel(model: String)
    fun setOnlineEnrichment(v: Boolean)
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
}
