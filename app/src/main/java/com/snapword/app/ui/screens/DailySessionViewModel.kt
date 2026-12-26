package com.snapword.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.AnswerChecker
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionItem
import com.snapword.app.domain.study.SessionPlanner
import com.snapword.app.domain.study.Verdict
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class SessionConfig(
    val size: Int = 12,
    val newPerDay: Int = 5,
    val typingEnabled: Boolean = true
)

data class DailySessionUiState(
    val loading: Boolean = true,
    val finished: Boolean = false,
    val error: String? = null,
    val question: Question? = null,
    val isNew: Boolean = false,
    /** Her soruda artar; aynı kelime tekrar gelse de arayüzün alanlarını sıfırlar. */
    val questionSeq: Int = 0,
    val completed: Int = 0,
    val planned: Int = 0,
    /** null iken cevap bekleniyor, doluyken sonuç gösteriliyor. */
    val verdict: Verdict? = null,
    val answer: String = "",
    val hintShown: Boolean = false,
    val revealed: Boolean = false,
    val firstTryCorrect: Int = 0,
    val newWords: Int = 0,
    val struggled: List<WordEntry> = emptyList()
)

/**
 * "Bugünkü 5 dakikan". Cevap, kullanıcı sonucu görüp devam edince kaydedilir;
 * böylece "Doğru saymalıydı" düzeltmesi geri alma gerektirmez.
 */
class DailySessionViewModel(
    private val repository: WordRepository,
    private val config: () -> SessionConfig,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default
) : ViewModel() {

    private val _state = MutableStateFlow(DailySessionUiState())
    val state: StateFlow<DailySessionUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<SessionItem>()
    private var factory = QuestionFactory(emptyList())
    private var current: SessionItem? = null
    private var alreadyKnown = false
    private var job: Job? = null

    init {
        start()
    }

    fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = DailySessionUiState(questionSeq = _state.value.questionSeq)
            guarded {
                val cfg = config()
                val words = repository.getAllWordsOnce()
                val newLeft = cfg.newPerDay - repository.countIntroducedToday(clock())
                factory = QuestionFactory(words, cfg.typingEnabled, random)
                queue.clear()
                queue.addAll(SessionPlanner.plan(words, clock(), newLeft, cfg.size))
                _state.update { it.copy(planned = queue.size) }
                showNext()
            }
        }
    }

    fun choose(option: String) {
        val q = askable() ?: return
        if (!q.kind.isChoice) return
        settle(if (option == q.correctOption) Verdict.CORRECT else Verdict.WRONG, option)
    }

    fun submitTyped(text: String) {
        val q = askable() ?: return
        if (!q.kind.isTyped || text.isBlank()) return
        settle(AnswerChecker.check(text, q.accepted, factory.knownWords), text.trim())
    }

    fun showHint() {
        if (askable()?.kind?.isTyped == true) _state.update { it.copy(hintShown = true) }
    }

    fun reveal() {
        if (askable()?.kind == QuestionKind.SELF) _state.update { it.copy(revealed = true) }
    }

    fun selfGrade(knew: Boolean) {
        val q = askable() ?: return
        if (q.kind != QuestionKind.SELF || !_state.value.revealed) return
        settle(if (knew) Verdict.CORRECT else Verdict.WRONG, "")
        next()
    }

    fun dontKnow() {
        if (askable() != null) settle(Verdict.WRONG, "")
    }

    /** Yeni kelimeyi zaten bilen kullanıcı onu 4 gün ileri atar. */
    fun alreadyKnowIt() {
        if (askable() == null || current?.isNew != true) return
        alreadyKnown = true
        settle(Verdict.CORRECT, "")
        next()
    }

    /** Yazılan cevap geçerli bir eş anlamlıysa kullanıcı kararı düzeltir. */
    fun acceptAnyway() {
        val s = _state.value
        if (s.verdict == Verdict.WRONG && s.question?.kind?.isTyped == true && s.answer.isNotBlank()) {
            _state.update { it.copy(verdict = Verdict.CORRECT) }
        }
    }

    fun next() {
        if (job?.isActive == true) return
        val s = _state.value
        val verdict = s.verdict ?: return
        val item = current ?: return
        val grade = SessionPlanner.gradeFor(verdict, s.hintShown, alreadyKnown)
        job = viewModelScope.launch {
            guarded {
                // Kullanıcı sonuç ekranından çıksa bile verilen cevap kaydedilsin
                val updated = withContext(NonCancellable) { repository.applyReview(item.entry, grade) }
                record(item, updated, grade)
                showNext()
            }
        }
    }

    private fun record(item: SessionItem, updated: WordEntry, grade: Srs.Grade) {
        val failed = grade == Srs.Grade.AGAIN
        val failures = item.failures + if (failed) 1 else 0
        val askAgain = failed && failures < MAX_FAILURES
        if (askAgain) {
            queue.add(minOf(REQUEUE_GAP, queue.size), item.copy(entry = updated, failures = failures))
        }
        _state.update { s ->
            s.copy(
                completed = s.completed + if (askAgain) 0 else 1,
                firstTryCorrect = s.firstTryCorrect + if (!failed && item.failures == 0) 1 else 0,
                newWords = s.newWords + if (item.isNew && item.failures == 0) 1 else 0,
                struggled = if (failed && item.failures == 0) s.struggled + updated else s.struggled
            )
        }
    }

    private suspend fun showNext() {
        alreadyKnown = false
        while (true) {
            val item = queue.removeFirstOrNull()
            if (item == null) {
                current = null
                _state.update { it.copy(loading = false, finished = true, question = null, verdict = null) }
                return
            }
            // Oturum sırasında silinen kelimeyi atla, AI ile zenginleşeni güncel hâliyle sor.
            val row = repository.getById(item.entry.id)
            if (row == null || row.suspended) {
                _state.update { it.copy(planned = (it.planned - 1).coerceAtLeast(0)) }
                continue
            }
            current = item.copy(entry = row)
            _state.update {
                it.copy(
                    loading = false,
                    error = null,
                    question = factory.create(row),
                    isNew = item.isNew && item.failures == 0,
                    questionSeq = it.questionSeq + 1,
                    verdict = null,
                    answer = "",
                    hintShown = false,
                    revealed = false
                )
            }
            return
        }
    }

    private fun askable(): Question? {
        val s = _state.value
        return s.question?.takeIf { s.verdict == null && job?.isActive != true }
    }

    private fun settle(verdict: Verdict, answer: String) {
        _state.update { it.copy(verdict = verdict, answer = answer) }
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, error = "Oturum kaydedilemedi. Tekrar dene.") }
        }
    }

    companion object {
        /** Aynı kelime bir oturumda en fazla 3 kez sorulur; fazlası yorar, öğretmez. */
        private const val MAX_FAILURES = 3
        private const val REQUEUE_GAP = 3

        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.newPerDay, s.typingQuestions)
                        }
                    ) as T
            }
    }
}
