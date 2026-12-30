package com.snapword.app.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.domain.study.SessionCounts
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatsViewModel(
    private val repository: WordRepository,
    private val prefs: PrefsStore,
    private val offlineDictionary: OfflineDictionary? = null
) : ViewModel() {
    val stats: StateFlow<DashboardStats> = prefs.settings
        .map { it.dailyGoal to it.legacyBestStreak }
        .distinctUntilChanged()
        .let { paramsFlow ->
            @OptIn(ExperimentalCoroutinesApi::class)
            paramsFlow.flatMapLatest { (goal, legacyBest) -> repository.observeDashboardStats(goal, legacyBest) }
        }
        .onEach { ds ->
            if (ds.bestStreak > prefs.settings.value.legacyBestStreak) {
                prefs.setLegacyBestStreak(ds.bestStreak)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardStats(dailyGoal = prefs.settings.value.dailyGoal)
        )

    private val _badges = MutableStateFlow<List<BadgeState>>(emptyList())
    val badges: StateFlow<List<BadgeState>> = _badges.asStateFlow()

    private val _topField = MutableStateFlow<String?>(null)
    val topField: StateFlow<String?> = _topField.asStateFlow()

    private val _bestHour = MutableStateFlow(com.snapword.app.domain.study.BestHourReport())
    val bestHour: StateFlow<com.snapword.app.domain.study.BestHourReport> = _bestHour.asStateFlow()

    init {
        viewModelScope.launch {
            stats.collect { s ->
                val (facts, list) = repository.computeProgressBadges(
                    fieldLookup = { words -> offlineDictionary?.fieldsForWords(words).orEmpty() },
                    trapLookup = { words -> offlineDictionary?.trapWords(words).orEmpty() },
                    legacyBestStreak = maxOf(s.bestStreak, prefs.settings.value.legacyBestStreak)
                )
                _badges.value = list
                _topField.value = facts.topField
                _bestHour.value = repository.computeBestStudyHour()
            }
        }
    }

    val statusCounts: StateFlow<WordStatusCounts> = repository.observeStatusCounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WordStatusCounts()
        )

    val pausedUnseenCount: StateFlow<Int> = repository.observePausedUnseenCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val learningReport: StateFlow<LearningReport> = repository.observeLearningReport()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LearningReport()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionCounts: StateFlow<SessionCounts> = prefs.settings
        .map { it.sessionSize to it.dailyNewLimit }
        .distinctUntilChanged()
        .flatMapLatest { (size, dailyNewLimit) -> repository.observeSessionCounts(size, dailyNewLimit) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionCounts(0, 0)
        )

    companion object {
        fun factory(
            repository: WordRepository,
            prefs: PrefsStore,
            offlineDictionary: OfflineDictionary? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StatsViewModel(repository, prefs, offlineDictionary) as T
            }
    }
}

class LibraryViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: WordRepository,
    prefs: PrefsStore
) : ViewModel() {
    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    private val _filter = MutableStateFlow(FilterMode.ALL)
    val filter: StateFlow<FilterMode> = _filter

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag

    private val _editingWord = MutableStateFlow<WordEntry?>(null)
    val editingWord: StateFlow<WordEntry?> = _editingWord

    @OptIn(ExperimentalCoroutinesApi::class)
    val words: StateFlow<List<WordEntry>> = combine(
        query,
        _filter,
        _selectedTag,
        prefs.settings.map { it.sortMode }.distinctUntilChanged()
    ) { q, f, tag, sort ->
        LibraryParams(q, f, tag, sort)
    }.flatMapLatest { p ->
        repository.observeWords(p.query, p.filter, p.tag, p.sort)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allWordIds: StateFlow<Set<Long>> = repository.observeAllWordIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val missingWords: StateFlow<List<String>> = repository.observeMissingLookupWords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setQuery(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun setFilter(mode: FilterMode) {
        _filter.value = mode
    }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag
    }

    fun setEditingWord(word: WordEntry?) {
        _editingWord.value = word
    }

    private data class LibraryParams(
        val query: String,
        val filter: FilterMode,
        val tag: String?,
        val sort: com.snapword.app.domain.SortMode
    )

    companion object {
        private const val KEY_QUERY = "library_query"

        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    val handle = extras.createSavedStateHandle()
                    return LibraryViewModel(handle, repository, prefs) as T
                }
            }
    }
}
