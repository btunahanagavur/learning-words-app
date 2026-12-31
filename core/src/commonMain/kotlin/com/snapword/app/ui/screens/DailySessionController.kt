package com.snapword.app.ui.screens

import com.snapword.app.data.local.TrLink
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.Badges
import com.snapword.app.domain.ExamplePair
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.AnswerChecker
import com.snapword.app.domain.study.PackStudySource
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionItem
import com.snapword.app.domain.study.SessionPlanner
import com.snapword.app.domain.study.StudyMode
import com.snapword.app.domain.study.StudySource
import com.snapword.app.domain.study.Verdict
import com.snapword.app.platform.nowMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
    val dailyNewLimit: Int = 0,
    val typingEnabled: Boolean = true,
    val studyMode: StudyMode = StudyMode.MIXED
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
    val struggled: List<WordEntry> = emptyList(),
    val customSelection: Boolean = false,
    val packName: String? = null,
    val practiceMode: Boolean = false,
    val newlyEarnedBadges: List<BadgeState> = emptyList()
)

class DailySessionController(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val config: () -> SessionConfig,
    private val clock: () -> Long = { nowMillis() },
    private val random: Random = Random.Default,
    autoStart: Boolean = true,
    private val trLinkLookup: (suspend (String) -> TrLink?)? = null,
    private val extraExamplesProvider: (suspend (String) -> List<ExamplePair>)? = null,
    private val badgeSnapshotProvider: (suspend () -> List<BadgeState>)? = null
) {

    private val _state = MutableStateFlow(DailySessionUiState())
    val state: StateFlow<DailySessionUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<SessionItem>()
    private var factory = QuestionFactory(emptyList())
    private var activeSource: StudySource = repository
    private var current: SessionItem? = null
    private var alreadyKnown = false
    private var overrideStudyMode: StudyMode? = null
    private var badgesBefore: List<BadgeState> = emptyList()
    private var job: Job? = null

    init {
        if (autoStart) start()
    }

    fun startWithMode(mode: StudyMode) {
        overrideStudyMode = mode
        start()
    }

    fun start() = begin(source = repository, customSelection = false, packName = null, practiceMode = false) { words, cfg ->
        val now = clock()
        val newLeft = SessionPlanner.newLeftToday(cfg.dailyNewLimit, repository.countIntroducedToday(now))
        SessionPlanner.plan(words, now, newLeft, cfg.size)
    }

    fun startSelected(ids: Set<Long>) {
        if (ids.isEmpty()) return
        overrideStudyMode = null
        begin(source = repository, customSelection = true, packName = null, practiceMode = false) { _, _ ->
            repository.requeueWords(ids)
            val refreshed = repository.getAllWordsOnce()
            SessionPlanner.planForSelected(refreshed, ids)
        }
    }

    /**
     * Kelime paketini mevcut çalışma ekranında başlatır.
     * Normal modda önce tekrarı gelenler, ardından listedeki sırayla yeni kelimeler gelir.
     * `practiceMode = true` ("Yine de çalış") rastgele kelime sorar ve tekrar tarihlerini değiştirmez.
     * `roundSize = WHOLE_PACK` ile birlikte bütün kelimeler liste sırasıyla sorulur ("Baştan sona çalış").
     */
    fun startPack(
        packRepository: PackRepository,
        packId: Long,
        packName: String,
        roundSize: Int,
        practiceMode: Boolean = false
    ) {
        overrideStudyMode = null
        val packSource = PackStudySource(
            packRepository = packRepository,
            packId = packId,
            practiceMode = practiceMode,
            clock = clock
        )
        begin(
            source = packSource,
            customSelection = true,
            packName = packName,
            practiceMode = practiceMode
        ) { _, _ ->
            val packWords = packRepository.getPackWordsOnce(packId)
            val now = clock()
            val wholePack = practiceMode && roundSize == WHOLE_PACK
            val selected = if (wholePack) {
                packWords.sortedBy { it.position }
            } else if (practiceMode) {
                packWords.shuffled(random)
            } else {
                val dueSeen = packWords.filter { !it.isUnseen && it.dueAt <= now }.sortedBy { it.dueAt }
                val unseen = packWords.filter { it.isUnseen }.sortedBy { it.position }
                val pack = packRepository.getPackById(packId)
                if (pack != null && pack.examDay > 0L) {
                    val today = com.snapword.app.domain.study.ExamPlanner.epochDayOf(now)
                    if (pack.examDay <= today) {
                        packRepository.setPackExamDate(packId, 0L, now)
                        dueSeen + unseen
                    } else {
                        val plan = com.snapword.app.domain.study.ExamPlanner.plan(
                            unseen = unseen.size,
                            today = today,
                            examDay = pack.examDay,
                            startDay = pack.examStartDay.takeIf { it > 0L } ?: today,
                            chosenPerDay = pack.dailyNew
                        )
                        val introducedToday = packSource.countIntroducedToday(now)
                        val newLeft = plan?.let { (it.newPerDay - introducedToday).coerceAtLeast(0) } ?: unseen.size
                        dueSeen + unseen.take(newLeft)
                    }
                } else if (pack != null && pack.dailyNew > 0) {
                    dueSeen + unseen.take((pack.dailyNew - packSource.countIntroducedToday(now)).coerceAtLeast(0))
                } else {
                    dueSeen + unseen
                }
            }
            val limited = when {
                wholePack -> selected
                roundSize > 0 -> selected.take(roundSize)
                selected.size > com.snapword.app.domain.study.ExamPlanner.SPLIT_LOAD_THRESHOLD ->
                    selected.take(com.snapword.app.domain.study.ExamPlanner.SPLIT_SESSION_SIZE)
                else -> selected
            }
            limited.map { SessionItem(it.toWordEntry(), isNew = it.isUnseen) }
        }
    }

    private fun begin(
        source: StudySource,
        customSelection: Boolean,
        packName: String?,
        practiceMode: Boolean,
        buildPlan: suspend (List<WordEntry>, SessionConfig) -> List<SessionItem>
    ) {
        job?.cancel()
        activeSource = source
        job = scope.launch {
            _state.value = DailySessionUiState(
                questionSeq = _state.value.questionSeq,
                customSelection = customSelection,
                packName = packName,
                practiceMode = practiceMode
            )
            guarded {
                val cfg = config()
                val words = source.getAllWordsOnce()
                val items = buildPlan(words, cfg)
                val latestWords = if (customSelection && packName == null) source.getAllWordsOnce() else words
                val traps = if (trLinkLookup != null) {
                    val map = HashMap<String, String>()
                    for (item in items) {
                        val key = SearchFold.normalizeKey(item.entry.word)
                        if (key.isEmpty() || key in map) continue
                        val link = trLinkLookup.invoke(item.entry.word)
                        if (link != null && link.isTrap && link.lookalike.isNotBlank()) {
                            map[key] = link.lookalike
                        }
                    }
                    map
                } else {
                    emptyMap()
                }
                val extraExMap = if (extraExamplesProvider != null) {
                    val map = HashMap<String, List<ExamplePair>>()
                    for (item in items) {
                        val key = SearchFold.normalizeKey(item.entry.word)
                        if (key.isEmpty() || key in map) continue
                        map[key] = extraExamplesProvider.invoke(item.entry.word)
                    }
                    map
                } else {
                    emptyMap()
                }
                badgesBefore = badgeSnapshotProvider?.invoke().orEmpty()
                factory = QuestionFactory(
                    pool = latestWords,
                    typingEnabled = cfg.typingEnabled,
                    random = random,
                    trapLookalikeProvider = { word -> traps[SearchFold.normalizeKey(word)] },
                    extraExamplesProvider = { word -> extraExMap[SearchFold.normalizeKey(word)].orEmpty() },
                    studyMode = overrideStudyMode ?: cfg.studyMode
                )
                queue.clear()
                queue.addAll(items)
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
        job = scope.launch {
            guarded {
                val updated = withContext(NonCancellable) { activeSource.applyReview(item.entry, grade) }
                record(item, updated, grade)
                showNext()
            }
        }
    }

    suspend fun flushPendingReview() {
        if (_state.value.verdict != null && job?.isActive != true) {
            next()
        }
        job?.join()
    }

    suspend fun flushPendingReviewDirect() {
        val activeJob = job
        if (activeJob?.isActive == true) {
            activeJob.join()
            return
        }
        val s = _state.value
        val verdict = s.verdict ?: return
        val item = current ?: return
        val grade = SessionPlanner.gradeFor(verdict, s.hintShown, alreadyKnown)
        guarded {
            val updated = withContext(NonCancellable) { activeSource.applyReview(item.entry, grade) }
            record(item, updated, grade)
            showNext()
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
                val snapshotProvider = badgeSnapshotProvider
                val earned = if (snapshotProvider != null && badgesBefore.isNotEmpty()) {
                    val after = runCatching { snapshotProvider.invoke() }.getOrDefault(emptyList())
                    Badges.newlyEarned(badgesBefore, after)
                } else {
                    emptyList()
                }
                _state.update {
                    it.copy(
                        loading = false,
                        finished = true,
                        question = null,
                        verdict = null,
                        newlyEarnedBadges = earned
                    )
                }
                return
            }
            val row = activeSource.getById(item.entry.id)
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
        /** Tur boyutu yerine geçer: paketin tamamı, liste sırasıyla. */
        const val WHOLE_PACK = -1

        private const val MAX_FAILURES = 3
        private const val REQUEUE_GAP = 3
    }
}
