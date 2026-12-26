package com.snapword.app.ui.popup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LookupUiState(
    val rawInput: String = "",
    val pickableWords: List<String> = emptyList(),
    val activeQuery: String = "",
    val sentenceMode: Boolean = false,
    val waitingForClipboard: Boolean = false,
    val event: LookupEvent? = null,
    val sentenceEvent: SentenceLookupEvent? = null,
    val lastUpsert: UpsertResult? = null,
    val savedManually: Boolean = false,
    val undone: Boolean = false,
    val requestSeq: Int = 0
)

class LookupViewModel(
    private val repository: WordRepository,
    private val pipeline: TranslationPipeline,
    private val autoSaveProvider: () -> Boolean,
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {}
) : ViewModel() {

    private val _state = MutableStateFlow(LookupUiState())
    val state: StateFlow<LookupUiState> = _state.asStateFlow()

    var hasRequest: Boolean = false
        private set

    private var lookupJob: Job? = null
    private var sentenceJob: Job? = null
    private var manualSavedMeta: Triple<Long, Long, Boolean>? = null // (id, updatedAt, wasNew)
    private var refreshedUnsaved: Boolean = false

    fun startWithText(rawText: String) {
        // N4: Defer any in-flight enrichment on the previous word BEFORE resetting state.
        deferUnfinished()
        hasRequest = true
        val trimmed = rawText.trim()
        val pickable = if (TextTokenizer.shouldOfferWordPicker(trimmed)) {
            TextTokenizer.extractPickableWords(trimmed)
        } else {
            emptyList()
        }
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            LookupUiState(
                rawInput = trimmed,
                pickableWords = pickable,
                activeQuery = if (pickable.isEmpty()) trimmed else "",
                waitingForClipboard = false,
                requestSeq = it.requestSeq + 1
            )
        }
        if (pickable.isEmpty() && trimmed.isNotEmpty()) {
            launchLookup(
                query = trimmed,
                contextSentence = "",
                forceRefresh = false,
                refreshWordId = null
            )
        }
    }

    fun startWaitingForClipboard() {
        deferUnfinished()
        hasRequest = true
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            LookupUiState(
                waitingForClipboard = true,
                requestSeq = it.requestSeq + 1
            )
        }
    }

    fun onClipboardResolved(text: String) {
        if (text.isNotBlank()) {
            startWithText(text)
        } else {
            _state.update { it.copy(waitingForClipboard = false) }
        }
    }

    fun selectWordFromMessage(token: String) {
        val raw = _state.value.rawInput
        // N5: Send ONLY the single sentence containing the token (URLs/emails/numbers masked).
        val ctx = TextTokenizer.sentenceContaining(raw, token)
        sentenceJob?.cancel()
        _state.update {
            it.copy(
                activeQuery = token,
                sentenceMode = false,
                sentenceEvent = null
            )
        }
        launchLookup(
            query = token,
            contextSentence = ctx,
            forceRefresh = false,
            refreshWordId = null
        )
    }

    /** Türkçe aramada gösterilen adaylardan biri seçildi. */
    fun selectCandidate(word: String) {
        if (_state.value.event !is LookupEvent.Choices) return
        launchLookup(
            query = word,
            contextSentence = "",
            forceRefresh = false,
            refreshWordId = null
        )
    }

    fun submitManualQuery(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        startWithText(clean)
    }

    fun translateWholeMessage() {
        val raw = _state.value.rawInput.trim()
        if (raw.isEmpty()) return
        deferUnfinished()
        lookupJob?.cancel()
        sentenceJob?.cancel()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            it.copy(
                activeQuery = raw,
                sentenceMode = true,
                event = null,
                lastUpsert = null,
                savedManually = false,
                undone = false,
                sentenceEvent = SentenceLookupEvent.Loading(raw)
            )
        }
        sentenceJob = viewModelScope.launch {
            pipeline.translateSentence(raw).collect { ev ->
                _state.update { it.copy(sentenceEvent = ev) }
            }
        }
    }

    fun refreshCurrent() {
        val s = _state.value
        // N1: Never refresh after Undo.
        if (s.undone) return
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val ready = s.event as? LookupEvent.Ready
        val targetWord = ready?.entry?.word?.takeIf { it.isNotBlank() } ?: s.activeQuery
        val candidateId = s.lastUpsert?.id?.takeIf { it > 0L } ?: ready?.entry?.id?.takeIf { it > 0L }
        // R1: Only persist refresh on a known row when autoSave is on or user manually saved in this session.
        val refreshWordId = candidateId?.takeIf { autoSaveProvider() || s.savedManually }
        if (targetWord.isBlank()) return
        launchLookup(
            query = targetWord,
            contextSentence = ready?.entry?.contextSentence.orEmpty(),
            forceRefresh = true,
            refreshWordId = refreshWordId
        )
    }

    fun retryCurrent() {
        val s = _state.value
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val q = s.activeQuery.trim()
        if (q.isEmpty()) return
        val ctx = if (s.pickableWords.isNotEmpty()) TextTokenizer.sentenceContaining(s.rawInput, q) else ""
        launchLookup(
            query = q,
            contextSentence = ctx,
            forceRefresh = false,
            refreshWordId = null
        )
    }

    fun saveManual() {
        val ready = _state.value.event as? LookupEvent.Ready ?: return
        val entry = ready.entry
        val overwrite = refreshedUnsaved
        refreshedUnsaved = false
        viewModelScope.launch {
            // S8: Overwrite DB content when user explicitly refreshed an unsaved lookup before saving.
            val res = repository.upsertWord(
                entry = entry,
                overwriteContent = overwrite,
                incrementLookup = !overwrite
            )
            val savedRow = repository.getById(res.id)
            if (savedRow != null) {
                manualSavedMeta = Triple(savedRow.id, savedRow.updatedAt, !res.wasExisting)
                if (savedRow.enrichState != WordEntry.ENRICH_DONE && lookupJob?.isActive != true) {
                    onScheduleDeferredEnrich(savedRow.id)
                }
            }
            _state.update {
                it.copy(
                    lastUpsert = res,
                    savedManually = true,
                    undone = false,
                    event = (it.event as? LookupEvent.Ready)?.copy(entry = savedRow ?: entry) ?: it.event
                )
            }
        }
    }

    fun undo() {
        val upsert = _state.value.lastUpsert ?: return
        // P0-1: Cancel active lookup job BEFORE deleting/restoring so in-flight AI never resurrects it.
        lookupJob?.cancel()
        lookupJob = null
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            it.copy(
                undone = true,
                savedManually = false,
                event = (it.event as? LookupEvent.Ready)?.copy(isEnriching = false) ?: it.event
            )
        }
        viewModelScope.launch {
            if (upsert.previous != null) {
                repository.restoreWord(upsert.previous)
            } else {
                repository.deleteWord(upsert.id)
            }
        }
    }

    private fun deferUnfinished() {
        val s = _state.value
        val ready = s.event as? LookupEvent.Ready ?: return
        val id = s.lastUpsert?.id ?: return
        if (ready.isEnriching && !s.undone) {
            onScheduleDeferredEnrich(id)
        }
    }

    private fun launchLookup(
        query: String,
        contextSentence: String,
        forceRefresh: Boolean,
        refreshWordId: Long?
    ) {
        if (!forceRefresh) {
            deferUnfinished()
        }
        val before = (_state.value.event as? LookupEvent.Ready)?.takeIf { forceRefresh }
        lookupJob?.cancel()
        manualSavedMeta = null
        refreshedUnsaved = false
        val autoSave = autoSaveProvider()
        _state.update {
            if (before != null) {
                it.copy(
                    event = before.copy(
                        isEnriching = true,
                        enrichmentNote = null,
                        isConfigWarning = false
                    )
                )
            } else {
                it.copy(
                    savedManually = false,
                    undone = false,
                    lastUpsert = null,
                    event = LookupEvent.Loading(query)
                )
            }
        }
        lookupJob = viewModelScope.launch {
            pipeline.lookupAndEnrich(
                rawText = query,
                forceRefresh = forceRefresh,
                autoSave = autoSave,
                contextSentence = contextSentence,
                refreshWordId = refreshWordId
            ).collect { incoming ->
                if (_state.value.undone && incoming is LookupEvent.Ready) return@collect
                if (before != null && incoming is LookupEvent.Loading) return@collect
                if (before != null && incoming is LookupEvent.Error) {
                    _state.update {
                        it.copy(
                            event = before.copy(
                                isEnriching = false,
                                enrichmentNote = incoming.message,
                                isConfigWarning = incoming.isConfigError
                            )
                        )
                    }
                    return@collect
                }
                if (forceRefresh && refreshWordId == null && incoming is LookupEvent.Ready && !incoming.isEnriching) {
                    refreshedUnsaved = true
                }
                if (!forceRefresh && incoming is LookupEvent.Ready && !autoSave && !incoming.isEnriching) {
                    val savedMeta = manualSavedMeta
                    if (savedMeta != null && !_state.value.undone) {
                        val (rowId, expectedUpdatedAt, wasNew) = savedMeta
                        val online = incoming.source == LookupSource.AI || incoming.source == LookupSource.FREE_ONLINE
                        if (online) {
                            repository.applyEnrichment(
                                baseId = rowId,
                                expectedUpdatedAt = expectedUpdatedAt,
                                ai = incoming.entry,
                                isNewRow = wasNew,
                                preferEnrichment = incoming.source == LookupSource.AI,
                                targetEnrichState = incoming.entry.enrichState
                            )
                            if (incoming.entry.enrichState != WordEntry.ENRICH_DONE) {
                                onScheduleDelayedSweep()
                            }
                        } else if (incoming.isConfigWarning) {
                            repository.markEnrichState(rowId, WordEntry.ENRICH_FAILED)
                        } else {
                            onScheduleDeferredEnrich(rowId)
                        }
                    }
                }
                _state.update { curr ->
                    val nextUpsert = when {
                        forceRefresh -> curr.lastUpsert
                        incoming is LookupEvent.Ready && incoming.upsertResult != null -> incoming.upsertResult
                        else -> curr.lastUpsert
                    }
                    curr.copy(event = incoming, lastUpsert = nextUpsert)
                }
            }
        }
    }

    private fun cancelJobs() {
        lookupJob?.cancel()
        lookupJob = null
        sentenceJob?.cancel()
        sentenceJob = null
    }

    override fun onCleared() {
        deferUnfinished()
        cancelJobs()
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: WordRepository,
            pipeline: TranslationPipeline,
            autoSaveProvider: () -> Boolean,
            onScheduleDeferredEnrich: (Long) -> Unit,
            onScheduleDelayedSweep: () -> Unit = {}
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LookupViewModel(
                    repository,
                    pipeline,
                    autoSaveProvider,
                    onScheduleDeferredEnrich,
                    onScheduleDelayedSweep
                ) as T
        }
    }
}
