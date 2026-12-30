package com.snapword.app.domain.study

import com.snapword.app.domain.PackWord
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioStudyConfig(
    val durationMinutes: Int = 5,
    val thinkPauseSeconds: Int = 3,
    val betweenCardsSeconds: Int = 2,
    val includeExample: Boolean = false,
    val repeatWord: Boolean = false
)

data class AudioCard(
    val wordId: Long,
    val word: String,
    val meaning: String,
    val phonetic: String = "",
    val exampleEn: String = "",
    val exampleTr: String = ""
)

enum class AudioPhase {
    IDLE,
    SPEAKING_WORD,
    THINKING,
    SPEAKING_MEANING,
    SPEAKING_EXAMPLE,
    BETWEEN_CARDS,
    PAUSED,
    FINISHED
}

data class AudioStudyUiState(
    val active: Boolean = false,
    val phase: AudioPhase = AudioPhase.IDLE,
    val cards: List<AudioCard> = emptyList(),
    val currentIndex: Int = 0,
    val completedCards: Int = 0,
    val elapsedSeconds: Int = 0,
    val totalSeconds: Int = 300,
    val thinkCountdownSec: Int = 0,
    val config: AudioStudyConfig = AudioStudyConfig(),
    val sourceLabel: String = "",
    val error: String? = null
) {
    val currentCard: AudioCard? get() = cards.getOrNull(currentIndex)
    val remainingSeconds: Int get() = (totalSeconds - elapsedSeconds).coerceAtLeast(0)
}

object AudioStudyPlanner {
    fun selectFromWords(
        words: List<WordEntry>,
        now: Long,
        maxCards: Int = 35
    ): List<AudioCard> {
        val usable = words.filter { it.word.isNotBlank() && it.turkish.isNotBlank() }
        val dueActive = usable.filter { !it.suspended && !it.learned && it.dueAt <= now }.sortedBy { it.dueAt }
        val learningActive = usable.filter { !it.suspended && !it.learned && it.dueAt > now }.sortedBy { it.dueAt }
        val learnedActive = usable.filter { !it.suspended && it.learned }.sortedBy { it.dueAt }
        val others = usable.filter { it.suspended }
        return (dueActive + learningActive + learnedActive + others)
            .take(maxCards.coerceAtLeast(1))
            .map { w ->
                AudioCard(
                    wordId = w.id,
                    word = w.word.trim(),
                    meaning = QuestionFactory.shortMeaning(w.turkish),
                    phonetic = w.phonetic.trim(),
                    exampleEn = w.exampleEn.trim(),
                    exampleTr = w.exampleTr.trim()
                )
            }
    }

    fun selectFromPack(
        words: List<PackWord>,
        maxCards: Int = 35
    ): List<AudioCard> {
        val usable = words.filter { it.word.isNotBlank() && it.meaning.isNotBlank() }
        val ordered = usable.sortedWith(
            compareBy<PackWord> { it.learned }
                .thenBy { !it.isUnseen }
                .thenBy { it.dueAt }
                .thenBy { it.position }
        )
        return ordered
            .take(maxCards.coerceAtLeast(1))
            .map { pw ->
                AudioCard(
                    wordId = pw.id,
                    word = pw.word.trim(),
                    meaning = QuestionFactory.shortMeaning(pw.meaning),
                    exampleEn = pw.exampleSource.trim(),
                    exampleTr = pw.exampleTarget.trim()
                )
            }
    }
}

/**
 * Kulaklıkla eller serbest çalışma oturum kontrolcüsü.
 * Döngü: İngilizce kelime -> düşünme geri sayımı -> Türkçe anlam -> isteğe bağlı örnek -> sonraki kart.
 */
class AudioStudyController(
    private val scope: CoroutineScope,
    private val speakEn: suspend (String) -> Unit,
    private val speakTr: suspend (String) -> Unit,
    private val stopSpeech: () -> Unit,
    private val tickDelayMs: Long = 1_000L
) {
    private val _state = MutableStateFlow(AudioStudyUiState())
    val state: StateFlow<AudioStudyUiState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var timerJob: Job? = null

    fun updateConfig(config: AudioStudyConfig) {
        _state.update { it.copy(config = config, totalSeconds = (config.durationMinutes.coerceIn(1, 30)) * 60) }
    }

    fun start(
        cards: List<AudioCard>,
        config: AudioStudyConfig = _state.value.config,
        sourceLabel: String = ""
    ) {
        cancelJobs()
        if (cards.isEmpty()) {
            _state.value = AudioStudyUiState(config = config, error = "Çalışılacak kelime bulunamadı.")
            return
        }
        val totalSec = config.durationMinutes.coerceIn(1, 30) * 60
        _state.value = AudioStudyUiState(
            active = true,
            phase = AudioPhase.SPEAKING_WORD,
            cards = cards,
            currentIndex = 0,
            completedCards = 0,
            elapsedSeconds = 0,
            totalSeconds = totalSec,
            thinkCountdownSec = config.thinkPauseSeconds.coerceIn(1, 10),
            config = config,
            sourceLabel = sourceLabel,
            error = null
        )
        launchTimer()
        launchPlayback()
    }

    fun pause() {
        val current = _state.value
        if (!current.active || current.phase == AudioPhase.PAUSED || current.phase == AudioPhase.FINISHED) return
        playbackJob?.cancel()
        playbackJob = null
        stopSpeech()
        _state.update { it.copy(phase = AudioPhase.PAUSED, thinkCountdownSec = 0) }
    }

    fun resume() {
        val current = _state.value
        if (!current.active || current.phase != AudioPhase.PAUSED || current.cards.isEmpty()) return
        if (current.elapsedSeconds >= current.totalSeconds) {
            finishSession()
            return
        }
        _state.update { it.copy(phase = AudioPhase.SPEAKING_WORD) }
        launchPlayback()
    }

    fun skipNext() {
        val current = _state.value
        if (!current.active || current.cards.isEmpty()) return
        val nextIdx = (current.currentIndex + 1) % current.cards.size
        jumpTo(nextIdx, incrementCompleted = true)
    }

    fun previous() {
        val current = _state.value
        if (!current.active || current.cards.isEmpty()) return
        val prevIdx = if (current.currentIndex == 0) current.cards.lastIndex else current.currentIndex - 1
        jumpTo(prevIdx, incrementCompleted = false)
    }

    fun replayCurrent() {
        val current = _state.value
        if (!current.active || current.cards.isEmpty()) return
        jumpTo(current.currentIndex, incrementCompleted = false)
    }

    fun stop() {
        cancelJobs()
        stopSpeech()
        val cfg = _state.value.config
        _state.value = AudioStudyUiState(config = cfg, totalSeconds = cfg.durationMinutes.coerceIn(1, 30) * 60)
    }

    private fun jumpTo(index: Int, incrementCompleted: Boolean) {
        playbackJob?.cancel()
        playbackJob = null
        stopSpeech()
        _state.update { s ->
            s.copy(
                currentIndex = index,
                completedCards = if (incrementCompleted) s.completedCards + 1 else s.completedCards,
                phase = AudioPhase.SPEAKING_WORD,
                thinkCountdownSec = 0
            )
        }
        launchPlayback()
    }

    private fun finishSession() {
        cancelJobs()
        stopSpeech()
        _state.update { it.copy(phase = AudioPhase.FINISHED, thinkCountdownSec = 0) }
    }

    private fun cancelJobs() {
        timerJob?.cancel()
        timerJob = null
        playbackJob?.cancel()
        playbackJob = null
    }

    private fun launchTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(tickDelayMs)
                val s = _state.value
                if (!s.active || s.phase == AudioPhase.FINISHED) break
                if (s.phase == AudioPhase.PAUSED) continue
                val nextElapsed = s.elapsedSeconds + 1
                _state.update { it.copy(elapsedSeconds = nextElapsed) }
                if (nextElapsed >= s.totalSeconds) {
                    finishSession()
                    break
                }
            }
        }
    }

    private fun launchPlayback() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            try {
                while (isActive) {
                    val s = _state.value
                    if (!s.active || s.phase == AudioPhase.PAUSED || s.phase == AudioPhase.FINISHED) break
                    val card = s.currentCard ?: break
                    val cfg = s.config

                    _state.update { it.copy(phase = AudioPhase.SPEAKING_WORD, thinkCountdownSec = 0) }
                    speakEn(card.word)
                    if (cfg.repeatWord) {
                        delay(maxOf(200L, tickDelayMs / 2))
                        speakEn(card.word)
                    }

                    val pauseSec = cfg.thinkPauseSeconds.coerceIn(1, 10)
                    for (rem in pauseSec downTo 1) {
                        _state.update { it.copy(phase = AudioPhase.THINKING, thinkCountdownSec = rem) }
                        delay(tickDelayMs)
                    }

                    _state.update { it.copy(phase = AudioPhase.SPEAKING_MEANING, thinkCountdownSec = 0) }
                    speakTr(card.meaning)

                    if (cfg.includeExample && card.exampleEn.isNotBlank()) {
                        _state.update { it.copy(phase = AudioPhase.SPEAKING_EXAMPLE) }
                        speakEn(card.exampleEn)
                    }

                    _state.update { st ->
                        st.copy(
                            completedCards = st.completedCards + 1,
                            phase = AudioPhase.BETWEEN_CARDS,
                            thinkCountdownSec = 0
                        )
                    }
                    delay(cfg.betweenCardsSeconds.coerceIn(1, 5) * tickDelayMs)

                    val latest = _state.value
                    if (!latest.active || latest.phase == AudioPhase.FINISHED || latest.phase == AudioPhase.PAUSED) break
                    val nextIdx = (latest.currentIndex + 1) % latest.cards.size
                    _state.update { it.copy(currentIndex = nextIdx) }
                }
            } catch (e: CancellationException) {
                stopSpeech()
                throw e
            }
        }
    }
}
