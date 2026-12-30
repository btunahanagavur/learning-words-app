package com.snapword.app

import com.snapword.app.data.local.PackStore
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

private class InMemoryPackStore : PackStore {
    private var pSeq = 1L
    private var wSeq = 1L
    private var rSeq = 1L
    private val packs = MutableStateFlow<List<Pack>>(emptyList())
    private val words = MutableStateFlow<List<PackWord>>(emptyList())
    private val reviews = MutableStateFlow<List<PackReview>>(emptyList())

    override fun observePacks(): Flow<List<Pack>> = packs
    override fun observePackWords(packId: Long): Flow<List<PackWord>> =
        words.map { l -> l.filter { it.packId == packId }.sortedBy { it.position } }
    override fun observeAllPackWords(): Flow<List<PackWord>> = words
    override fun observePackReviewDays(): Flow<List<String>> = reviews.map { emptyList() }
    override suspend fun getPacksOnce(): List<Pack> = packs.value
    override suspend fun getPackById(id: Long): Pack? = packs.value.firstOrNull { it.id == id }
    override suspend fun findPackByName(name: String): Pack? = packs.value.firstOrNull { it.name == name }
    override suspend fun insertPack(pack: Pack): Long {
        val id = pSeq++
        packs.value = packs.value + pack.copy(id = id)
        return id
    }
    override suspend fun updatePackName(packId: Long, name: String) {
        packs.value = packs.value.map { if (it.id == packId) it.copy(name = name) else it }
    }
    override suspend fun deletePackCascade(packId: Long) {
        val wIds = words.value.filter { it.packId == packId }.map { it.id }.toSet()
        reviews.value = reviews.value.filterNot { it.packWordId in wIds }
        words.value = words.value.filterNot { it.packId == packId }
        packs.value = packs.value.filterNot { it.id == packId }
    }
    override suspend fun getPackWordsOnce(packId: Long): List<PackWord> =
        words.value.filter { it.packId == packId }.sortedBy { it.position }
    override suspend fun getPackWordById(id: Long): PackWord? = words.value.firstOrNull { it.id == id }
    override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? =
        words.value.firstOrNull { it.packId == packId && it.wordKey == wordKey }
    override suspend fun insertPackWord(word: PackWord): Long {
        val existing = words.value.firstOrNull { it.packId == word.packId && it.wordKey == word.wordKey }
        if (existing != null) return existing.id
        val id = wSeq++
        words.value = words.value + word.copy(id = id)
        return id
    }
    override suspend fun insertPackWords(words: List<PackWord>) { words.forEach { insertPackWord(it) } }
    override suspend fun updatePackWord(word: PackWord) {
        this.words.value = this.words.value.map { if (it.id == word.id) word else it }
    }
    override suspend fun deletePackWordById(id: Long) {
        words.value = words.value.filterNot { it.id == id }
    }
    override suspend fun resetPackProgress(packId: Long, now: Long) {
        val wIds = words.value.filter { it.packId == packId }.map { it.id }.toSet()
        reviews.value = reviews.value.filterNot { it.packWordId in wIds }
        words.value = words.value.map {
            if (it.packId == packId) it.copy(srsInterval = 0, srsReps = 0, dueAt = 0L, lastReviewedAt = 0L, learned = false, correctCount = 0, wrongCount = 0) else it
        }
    }
    override suspend fun insertPackReview(review: PackReview): Long {
        val id = rSeq++
        reviews.value = reviews.value + review.copy(id = id)
        return id
    }
    override suspend fun getAllPackReviewsOnce(): List<PackReview> = reviews.value
    override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> {
        val wIds = words.value.filter { it.packId == packId }.map { it.id }.toSet()
        return reviews.value.filter { it.packWordId in wIds }
    }
    override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int =
        reviews.value.count { it.packWordId == packWordId && it.reviewedAt == reviewedAt }

    override suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) {
        packs.value = packs.value.map {
            if (it.id == packId) it.copy(examDay = examDay, examStartDay = examStartDay) else it
        }
    }

    override suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int {
        val wordIds = words.value.filter { it.packId == packId }.map { it.id }.toSet()
        return reviews.value
            .filter { it.packWordId in wordIds }
            .groupBy { it.packWordId }
            .count { (_, list) -> (list.minOfOrNull { it.reviewedAt } ?: Long.MIN_VALUE) >= since }
    }
}

private class MinimalWordStore : WordStore {
    private var seq = 1L
    private val data = MutableStateFlow<List<WordEntry>>(emptyList())
    override fun observeAllWords() = data
    override fun observeById(id: Long) = data.map { l -> l.firstOrNull { it.id == id } }
    override fun observeFtsSearch(ftsQuery: String) = data
    override fun observeTotalCount() = data.map { it.size }
    override fun observeLearnedCount() = data.map { l -> l.count { it.learned } }
    override fun observeDueCount(now: Long) = data.map { l -> l.count { !it.suspended && it.dueAt <= now } }
    override fun observeDueReviewCount(now: Long) = data.map { 0 }
    override fun observeUnseenCount(now: Long) = data.map { l -> l.count { it.lastReviewedAt == 0L && it.srsReps == 0 && !it.learned } }
    override fun observeIntroducedSince(since: Long) = data.map { 0 }
    override fun observeMostLooked() = data
    override fun observeHardest() = data
    override fun observeNonEmptyTags() = data.map { emptyList<String>() }
    override fun observeDailyReviewStats() = data.map { emptyList<com.snapword.app.data.local.DailyReviewStat>() }
    override fun observeWordCreationDays() = data.map { emptyList<String>() }
    override suspend fun findByWordLower(wordLower: String) = data.value.firstOrNull { it.word.lowercase() == wordLower }
    override suspend fun getById(id: Long) = data.value.firstOrNull { it.id == id }
    override suspend fun getPendingWordIds(before: Long, limit: Int) = emptyList<Long>()
    override suspend fun requeueFailed() = Unit
    override suspend fun getAllWordsOnce() = data.value
    override suspend fun getDueWordsOnce(now: Long) = data.value
    override suspend fun getDueCountOnce(now: Long) = data.value.size
    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
    override suspend fun getAnyRandomWord(): WordEntry? = null
    override suspend fun insertWord(entry: WordEntry): Long {
        val id = seq++
        data.value = data.value + entry.copy(id = id)
        return id
    }
    override suspend fun upsertRestore(entry: WordEntry) = insertWord(entry)
    override suspend fun updateWord(entry: WordEntry) { data.value = data.value.map { if (it.id == entry.id) entry else it } }
    override suspend fun deleteWordById(id: Long) { data.value = data.value.filterNot { it.id == id } }
    override suspend fun getAllReviewsOnce() = emptyList<com.snapword.app.data.local.ReviewRecord>()
    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String) = 0
    override suspend fun insertReview(review: com.snapword.app.data.local.ReviewRecord) = 1L
    override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
    override suspend fun incrementCorrect(wordId: Long) = Unit
    override suspend fun incrementWrong(wordId: Long) = Unit
    override suspend fun decrementCorrect(wordId: Long) = Unit
    override suspend fun decrementWrong(wordId: Long) = Unit
}

class PackStudySessionTest {

    @Test
    fun packWithLessThanFourWordsUsesSelfAssessmentAndIsolatesFromNotebook() = runBlocking {
        val wordRepo = WordRepository(MinimalWordStore())
        repeat(5) { i ->
            wordRepo.insertManualIfAbsent(WordEntry(word = "nb$i", turkish = "defter$i", dueAt = 1_000L))
        }
        val packRepo = PackRepository(InMemoryPackStore())
        val packId = packRepo.createPackWithWords(
            "Küçük Paket",
            listOf(PackLine("resistor", "direnç"), PackLine("diode", "diyot"))
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val controller = DailySessionController(
                scope = scope,
                repository = wordRepo,
                config = { SessionConfig(size = 10, typingEnabled = false) },
                clock = { 10_000L },
                autoStart = false
            )
            controller.startPack(packRepo, packId, "Küçük Paket", roundSize = 10, practiceMode = false)
            val q = withTimeout(5_000L) {
                controller.state.first { !it.loading && it.question != null }.question!!
            }
            assertEquals(QuestionKind.SELF, q.kind)
            assertEquals("Küçük Paket", controller.state.value.packName)
            controller.reveal()
            controller.selfGrade(knew = true)
            withTimeout(5_000L) {
                controller.state.first { it.completed >= 1 }
            }

            assertEquals(5, wordRepo.getAllWordsOnce().size)
            val studied = packRepo.getPackWordsOnce(packId).first { it.id == q.entry.id }
            assertTrue(studied.lastReviewedAt > 0L)
            assertTrue(studied.dueAt > 10_000L)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun practiceModeDoesNotChangeDueDatesOrReviews() = runBlocking {
        val wordRepo = WordRepository(MinimalWordStore())
        val packStore = InMemoryPackStore()
        val packRepo = PackRepository(packStore)
        val packId = packRepo.createPackWithWords(
            "Test",
            listOf(
                PackLine("alpha", "alfa"),
                PackLine("beta", "beta anlam"),
                PackLine("gamma", "gama"),
                PackLine("delta", "delta anlam")
            )
        )
        val futureDue = 999_999_999L
        packRepo.getPackWordsOnce(packId).forEach { w ->
            packStore.updatePackWord(w.copy(dueAt = futureDue, lastReviewedAt = 5_000L, srsReps = 2, srsInterval = 7))
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val controller = DailySessionController(
                scope = scope,
                repository = wordRepo,
                config = { SessionConfig(size = 10, typingEnabled = false) },
                clock = { 10_000L },
                autoStart = false
            )
            controller.startPack(packRepo, packId, "Test", roundSize = 2, practiceMode = true)
            val q = withTimeout(5_000L) {
                controller.state.first { !it.loading && it.question != null }.question!!
            }
            assertTrue(controller.state.value.practiceMode)
            controller.choose(q.correctOption)
            withTimeout(5_000L) {
                controller.state.first { it.verdict != null }
            }
            controller.next()
            withTimeout(5_000L) {
                controller.state.first { it.completed >= 1 }
            }

            val after = packRepo.getPackWordById(q.entry.id)!!
            assertEquals(futureDue, after.dueAt)
            assertEquals(5_000L, after.lastReviewedAt)
            assertTrue(packStore.getAllPackReviewsOnce().isEmpty())
        } finally {
            scope.cancel()
        }
    }
}
