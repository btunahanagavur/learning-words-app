package com.snapword.app.ui.popup

import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.platform.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LookupUiState(
    val rawInput: String = "",
    val pickableWords: List<String> = emptyList(),
    val activeQuery: String = "",
    val sentenceMode: Boolean = false,
    val waitingForClipboard: Boolean = false,
    val clipboardNote: String? = null,
    val event: LookupEvent? = null,
    val sentenceEvent: SentenceLookupEvent? = null,
    val lastUpsert: UpsertResult? = null,
    val savedManually: Boolean = false,
    val undone: Boolean = false,
    val recallRevealed: Boolean = false,
    val requestSeq: Int = 0
)

class LookupController(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val pipeline: TranslationPipeline,
    private val autoSaveProvider: () -> Boolean,
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {},
    private val clock: () -> Long = { nowMillis() }
) {

    private val _state = MutableStateFlow(LookupUiState())
    val state: StateFlow<LookupUiState> = _state.asStateFlow()

    var hasRequest: Boolean = false
        private set

    private var lookupJob: Job? = null
    private var sentenceJob: Job? = null
    private var manualSavedMeta: Triple<Long, Long, Boolean>? = null
    private var refreshedUnsaved: Boolean = false
    private var currentAllowAutoSave: Boolean = true
    private var pendingLookup: Triple<String, String, Pair<Boolean, Long?>>? = null
    private var pendingRecallEntry: WordEntry? = null
    private var pendingRecallAutoSave: Boolean = true
    private var recallResolved: Boolean = false

    fun openManualSearch(note: String? = null) {
        deferUnfinished()
        hasRequest = true
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        currentAllowAutoSave = true
        pendingLookup = null
        _state.update {
            LookupUiState(
                clipboardNote = note,
                requestSeq = it.requestSeq + 1
            )
        }
    }

    fun startWithText(rawText: String, allowAutoSave: Boolean = true) {
        deferUnfinished()
        hasRequest = true
        currentAllowAutoSave = allowAutoSave
        pendingLookup = null
        val trimmed = rawText.trim().take(MAX_INPUT_CHARS)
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
                clipboardNote = null,
                requestSeq = it.requestSeq + 1
            )
        }
        if (pickable.isEmpty() && trimmed.isNotEmpty()) {
            launchLookup(
                query = trimmed,
                contextSentence = "",
                forceRefresh = false,
                refreshWordId = null,
                userConfirmed = false
            )
        }
    }

    fun startWaitingForClipboard() {
        deferUnfinished()
        hasRequest = true
        currentAllowAutoSave = true
        pendingLookup = null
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
            startWithText(text, allowAutoSave = currentAllowAutoSave)
        } else {
            _state.update { it.copy(waitingForClipboard = false) }
        }
    }

    fun selectWordFromMessage(token: String) {
        val raw = _state.value.rawInput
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
            refreshWordId = null,
            userConfirmed = false
        )
    }

    /** Türkçe aramada gösterilen adaylardan biri seçildi. */
    fun selectCandidate(word: String) {
        if (_state.value.event !is LookupEvent.Choices) return
        _state.update { it.copy(activeQuery = word) }
        launchLookup(
            query = word,
            contextSentence = "",
            forceRefresh = false,
            refreshWordId = null,
            userConfirmed = false
        )
    }

    fun submitManualQuery(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        startWithText(clean, allowAutoSave = true)
    }

    fun translateWholeMessage(userConfirmed: Boolean = false) {
        val raw = _state.value.rawInput.trim().take(MAX_INPUT_CHARS)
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
        sentenceJob = scope.launch {
            pipeline.translateSentence(raw, userConfirmed = userConfirmed).collect { ev ->
                _state.update { it.copy(sentenceEvent = ev) }
            }
        }
    }

    fun confirmSensitiveLookup() {
        val s = _state.value
        if (s.sentenceMode && s.sentenceEvent is SentenceLookupEvent.NeedsConsent) {
            translateWholeMessage(userConfirmed = true)
            return
        }
        if (s.event is LookupEvent.NeedsConsent) {
            val pending = pendingLookup
            val q = pending?.first ?: s.activeQuery.trim()
            val ctx = pending?.second.orEmpty()
            val force = pending?.third?.first ?: false
            val refreshId = pending?.third?.second
            if (q.isNotEmpty()) {
                launchLookup(
                    query = q,
                    contextSentence = ctx,
                    forceRefresh = force,
                    refreshWordId = refreshId,
                    userConfirmed = true
                )
            }
        }
    }

    fun declineSensitiveLookup() {
        pendingLookup = null
        val s = _state.value
        if (s.sentenceMode && s.sentenceEvent is SentenceLookupEvent.NeedsConsent) {
            _state.update {
                it.copy(
                    sentenceEvent = SentenceLookupEvent.Error(
                        message = "Hassas bilgi çevrimiçi gönderilmedi.",
                        isNetworkOffline = true
                    )
                )
            }
        } else if (s.event is LookupEvent.NeedsConsent) {
            _state.update {
                it.copy(
                    event = LookupEvent.Error(
                        message = "Hassas bilgi çevrimiçi gönderilmedi.",
                        isNetworkOffline = true
                    )
                )
            }
        }
    }

    fun refreshCurrent() {
        val s = _state.value
        if (s.undone) return
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val ready = s.event as? LookupEvent.Ready
        val targetWord = ready?.entry?.word?.takeIf { it.isNotBlank() } ?: s.activeQuery
        val candidateId = s.lastUpsert?.id?.takeIf { it > 0L } ?: ready?.entry?.id?.takeIf { it > 0L }
        val refreshWordId = candidateId?.takeIf { (currentAllowAutoSave && autoSaveProvider()) || s.savedManually }
        if (targetWord.isBlank()) return
        launchLookup(
            query = targetWord,
            contextSentence = ready?.entry?.contextSentence.orEmpty(),
            forceRefresh = true,
            refreshWordId = refreshWordId,
            userConfirmed = false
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
            refreshWordId = null,
            userConfirmed = false
        )
    }

    fun saveManual() {
        val ready = _state.value.event as? LookupEvent.Ready ?: return
        val entry = ready.entry
        val overwrite = refreshedUnsaved
        refreshedUnsaved = false
        scope.launch {
            val (res, savedRow) = withContext(NonCancellable) {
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
                res to savedRow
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
        scope.launch {
            withContext(NonCancellable) {
                if (upsert.previous != null) {
                    repository.restoreWord(upsert.previous)
                } else {
                    repository.deleteWord(upsert.id)
                }
            }
        }
    }

    fun revealRecall() {
        val ready = _state.value.event as? LookupEvent.Ready ?: return
        if (ready.recallGate) {
            _state.update { it.copy(recallRevealed = true) }
        }
    }

    fun answerRecall(remembered: Boolean) {
        val entry = pendingRecallEntry ?: return
        if (recallResolved) return
        recallResolved = true
        pendingRecallEntry = null
        val now = clock()
        scope.launch {
            val updated = withContext(NonCancellable) {
                repository.resolveRecallGate(entry.id, remembered, now)
            }
            _state.update { curr ->
                val ready = curr.event as? LookupEvent.Ready
                curr.copy(
                    recallRevealed = true,
                    event = ready?.copy(
                        entry = updated ?: ready.entry,
                        recallGate = false
                    ) ?: curr.event
                )
            }
        }
    }

    fun disableRecallGateAndReveal() {
        pendingRecallEntry = null
        recallResolved = true
        _state.update { curr ->
            val ready = curr.event as? LookupEvent.Ready
            curr.copy(
                recallRevealed = true,
                event = ready?.copy(recallGate = false) ?: curr.event
            )
        }
    }

    fun saveCustomMeaning(word: String, turkish: String) {
        val cleanWord = word.trim()
        val cleanTr = turkish.trim()
        if (cleanWord.isEmpty() || cleanTr.isEmpty()) return
        scope.launch {
            val entry = WordEntry(
                word = cleanWord,
                turkish = cleanTr,
                enrichState = WordEntry.ENRICH_DONE
            )
            val (res, savedRow) = withContext(NonCancellable) {
                val res = repository.upsertWord(
                    entry = entry,
                    overwriteContent = false,
                    incrementLookup = false
                )
                val savedRow = repository.getById(res.id) ?: entry.copy(id = res.id)
                res to savedRow
            }
            _state.update {
                it.copy(
                    activeQuery = cleanWord,
                    lastUpsert = res,
                    savedManually = true,
                    undone = false,
                    event = LookupEvent.Ready(
                        entry = savedRow,
                        source = LookupSource.SAVED,
                        isEnriching = false,
                        upsertResult = res
                    )
                )
            }
        }
    }

    fun onDismissed() {
        deferUnfinished()
    }

    fun dispose() {
        deferUnfinished()
        cancelJobs()
    }

    private fun deferUnfinished() {
        val recallEntry = pendingRecallEntry
        val shouldPenalize = pendingRecallAutoSave
        if (recallEntry != null && !recallResolved) {
            recallResolved = true
            pendingRecallEntry = null
            if (shouldPenalize) {
                val now = clock()
                scope.launch(NonCancellable) {
                    repository.registerLookup(recallEntry.id)
                    repository.recordLookupEvent(recallEntry.word, LookupEventRecord.SOURCE_POPUP, "", now)
                }
            }
        }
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
        refreshWordId: Long?,
        userConfirmed: Boolean
    ) {
        if (!forceRefresh) {
            deferUnfinished()
        }
        val before = (_state.value.event as? LookupEvent.Ready)?.takeIf { forceRefresh }
        lookupJob?.cancel()
        manualSavedMeta = null
        refreshedUnsaved = false
        pendingLookup = Triple(query, contextSentence, forceRefresh to refreshWordId)
        val autoSave = currentAllowAutoSave && autoSaveProvider()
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
                    recallRevealed = false,
                    lastUpsert = null,
                    event = LookupEvent.Loading(query)
                )
            }
        }
        lookupJob = scope.launch {
            pipeline.lookupAndEnrich(
                rawText = query,
                forceRefresh = forceRefresh,
                autoSave = autoSave,
                contextSentence = contextSentence,
                refreshWordId = refreshWordId,
                userConfirmed = userConfirmed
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
                if (incoming !is LookupEvent.NeedsConsent && incoming !is LookupEvent.Loading) {
                    pendingLookup = null
                }
                if (incoming is LookupEvent.Ready && incoming.recallGate) {
                    pendingRecallEntry = incoming.entry
                    pendingRecallAutoSave = autoSave
                    recallResolved = false
                }
                if (forceRefresh && refreshWordId == null && incoming is LookupEvent.Ready && !incoming.isEnriching) {
                    refreshedUnsaved = true
                }
                if (!forceRefresh && incoming is LookupEvent.Ready && (!autoSave || incoming.skippedAutoSave) && !incoming.isEnriching) {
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

    companion object {
        const val MAX_INPUT_CHARS = 5_000
    }
}
