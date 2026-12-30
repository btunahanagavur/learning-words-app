package com.snapword.app

import com.snapword.app.data.local.PackStore
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.study.ExamPreset
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Stage4ExamPlanTest {

    @Test
    fun examPlannerCoreAssertionsAndPresetsExcludeAles() {
        val p = ExamPlanner.plan(900, 0, 89)!!
        assertEquals(12, p.newPerDay)
        assertEquals(0, p.wordsLeftOut)
        assertFalse(p.reviewOnly)

        assertNull(ExamPlanner.plan(900, 5, 5))
        val overflow = ExamPlanner.plan(5000, 0, 30)!!
        assertEquals(40, overflow.newPerDay)
        assertTrue(overflow.wordsLeftOut > 0)

        assertEquals(0, ExamPlanner.plan(0, 0, 30)!!.newPerDay)
        assertEquals(10, ExamPlanner.plan(10, 0, 1)!!.newPerDay)

        // ALES has no English questions and must never appear
        assertTrue(ExamPreset.entries.none { it.name.contains("ALES", ignoreCase = true) || it.label.contains("ALES", ignoreCase = true) })

        // Load estimate for 900 words / 89 days -> 12 new/day, ~84-85 answers, 15-20 min
        val est = ExamPlanner.estimateLoad(unseen = 900, dueToday = 0, plan = p, avgSecondsPerAnswer = null)
        assertEquals(12, est.newPerDay)
        assertEquals(83, est.estimatedAnswers)
        assertTrue(est.minMinutes in 14..16 && est.maxMinutes in 19..21, "Unexpected minutes: $est")
        assertFalse(est.shouldSplit)
        assertFalse(est.personalizedSpeed)

        val splitEst = ExamPlanner.estimateLoad(
            unseen = 500,
            dueToday = 140,
            plan = ExamPlanner.plan(500, 0, 30)!!,
            avgSecondsPerAnswer = 10.0
        )
        assertTrue(splitEst.shouldSplit)
        assertTrue(splitEst.personalizedSpeed)

        // Personalized speed requires >=7 days and >=20 samples
        val now = 20L * Srs.DAY_MS
        val tooRecent = (0..25).map { now - (25 - it) * 10_000L }
        assertNull(ExamPlanner.estimateSecondsPerAnswer(tooRecent, now))
        val valid = listOf(now - 8L * Srs.DAY_MS) + (0..24).map { now - (24 - it) * 12_000L }
        val speed = ExamPlanner.estimateSecondsPerAnswer(valid, now)
        assertNotNull(speed)
        assertEquals(12.0, speed, 0.01)

        // Date parsing
        val dayIso = ExamPlanner.parseIsoDateEpochDay("2027-03-15")
        val dayTr = ExamPlanner.parseIsoDateEpochDay("15.03.2027")
        assertNotNull(dayIso)
        assertEquals(dayIso, dayTr)
        assertEquals("2027-03-15", ExamPlanner.formatIsoDate(dayIso))
        assertEquals("15.03.2027", ExamPlanner.formatDisplayDate(dayIso))
        assertNull(ExamPlanner.parseIsoDateEpochDay("invalid"))
    }

    @Test
    fun fourMultiDaySimulationsSeeAllWordsAndRevisitInFinalWindow() {
        val scenarios = listOf(
            Triple(900, 89, 0.0),
            Triple(900, 89, 0.2),
            Triple(422, 40, 0.0),
            Triple(562, 180, 0.1)
        )
        for ((total, exam, miss) in scenarios) {
            val r = Random(7)
            val w = MutableList(total) { WordEntry(word = "w$it", turkish = "a", dueAt = 0L) }
            val lastSeen = IntArray(total) { -1 }
            var peak = 0
            var sum = 0
            var days = 0
            for (day in 0 until exam) {
                if (r.nextDouble() < miss) continue
                val now = day * Srs.DAY_MS + 1
                val unseen = w.indices.filter { lastSeen[it] < 0 }
                val fresh = unseen.take(ExamPlanner.plan(unseen.size, day.toLong(), exam.toLong(), 0L)!!.newPerDay)
                val due = w.indices.filter { lastSeen[it] >= 0 && w[it].dueAt <= now }
                days++
                sum += due.size + fresh.size
                peak = maxOf(peak, due.size + fresh.size)
                for (i in due + fresh) {
                    val x = Srs.schedule(w[i], if (r.nextDouble() < 0.85) Srs.Grade.GOOD else Srs.Grade.AGAIN, now)
                    val dd = ExamPlanner.dueDay(x.dueAt / Srs.DAY_MS, day.toLong(), 0L, exam.toLong(), i)
                    w[i] = w[i].copy(
                        srsInterval = x.interval,
                        srsEase = x.ease,
                        srsReps = x.reps,
                        learned = x.learned,
                        dueAt = if (dd == x.dueAt / Srs.DAY_MS) x.dueAt else dd * Srs.DAY_MS
                    )
                    lastSeen[i] = day
                }
            }
            val win = ExamPlanner.windowStart(0, exam.toLong())
            assertEquals(0, lastSeen.count { it < 0 }, "Scenario $total/$exam/$miss had unseen words")
            assertEquals(total, lastSeen.count { it >= win }, "Scenario $total/$exam/$miss missed final review window")
            assertTrue(days > 0 && sum / days > 0 && peak > 0)
        }
    }

    @Test
    fun packRepositoryRedistributesDueDatesClearsExpiredAndSessionRespectsCapAndSplit() = runBlocking {
        val packStore = Stage4PackMemoryStore()
        val packRepo = PackRepository(packStore)
        val wordRepo = WordRepository(Stage4DummyWordStore())
        val baseNow = ExamPlanner.startOfEpochDayMillis(ExamPlanner.parseIsoDateEpochDay("2027-01-10")!!) + 3_600_000L
        val today = ExamPlanner.epochDayOf(baseNow)
        val examDay = today + 30L

        val packId = packRepo.createPackWithWords(
            name = "YDS Deneme",
            lines = (0 until 200).map { PackLine("term$it", "anlam$it") },
            now = baseNow
        )
        packRepo.setPackExamDate(packId, examDay, now = baseNow)
        val savedPack = packRepo.getPackById(packId)!!
        assertEquals(examDay, savedPack.examDay)
        assertEquals(today, savedPack.examStartDay)

        // Review word with huge interval -> pulled into [windowStart, examDay)
        val firstWord = packRepo.getPackWordsOnce(packId).first()
        packStore.updatePackWord(
            firstWord.copy(srsInterval = 40, srsReps = 5, srsEase = 2.5, lastReviewedAt = baseNow - Srs.DAY_MS, dueAt = baseNow)
        )
        val reviewed = packRepo.applyPackReview(packId, firstWord.id, Srs.Grade.EASY, practiceMode = false, now = baseNow)
        val reviewedDay = ExamPlanner.epochDayOf(reviewed.dueAt)
        val winStart = ExamPlanner.windowStart(today, examDay)
        assertTrue(reviewedDay in winStart until examDay, "Expected $reviewedDay in [$winStart, $examDay)")

        // Summary reports exam plan & introduced today count
        val summary = packRepo.observePackSummaries { baseNow }.first().single()
        assertNotNull(summary.examPlan)
        assertEquals(1, summary.introducedTodayCount)
        assertEquals((summary.examPlan!!.newPerDay - 1).coerceAtLeast(0), summary.newTodayCount)

        // DailySessionController respects newPerDay - introducedToday
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val ctrl = DailySessionController(
                scope = scope,
                repository = wordRepo,
                config = { SessionConfig(size = 12, dailyNewLimit = 0, typingEnabled = false) },
                clock = { baseNow },
                autoStart = false
            )
            ctrl.startPack(packRepo, packId, "YDS Deneme", roundSize = 0, practiceMode = false)
            val planned = withTimeout(5_000L) {
                ctrl.state.first { !it.loading }.planned
            }
            assertEquals(summary.newTodayCount, planned)

            // Huge due load (>150) splits to SPLIT_SESSION_SIZE (50) when roundSize == 0
            val splitPackId = packRepo.createPackWithWords(
                name = "Büyük Paket",
                lines = (0 until 180).map { PackLine("big$it", "b$it") },
                now = baseNow
            )
            val bigWords = packRepo.getPackWordsOnce(splitPackId)
            bigWords.forEach { pw ->
                packStore.updatePackWord(pw.copy(lastReviewedAt = baseNow - Srs.DAY_MS, srsReps = 1, dueAt = baseNow - 1_000L))
            }
            ctrl.startPack(packRepo, splitPackId, "Büyük Paket", roundSize = 0, practiceMode = false)
            val splitPlanned = withTimeout(5_000L) {
                ctrl.state.first { !it.loading && it.packName == "Büyük Paket" }.planned
            }
            assertEquals(ExamPlanner.SPLIT_SESSION_SIZE, splitPlanned)
        } finally {
            scope.cancel()
        }

        // Expired exam date clears silently on review
        val expiredNow = ExamPlanner.startOfEpochDayMillis(examDay) + 1_000L
        val targetWord = packRepo.getPackWordsOnce(packId)[1]
        packRepo.applyPackReview(packId, targetWord.id, Srs.Grade.GOOD, practiceMode = false, now = expiredNow)
        assertEquals(0L, packRepo.getPackById(packId)!!.examDay)
        assertEquals(0L, packRepo.getPackById(packId)!!.examStartDay)
    }

    private class Stage4PackMemoryStore : PackStore {
        private val packsFlow = MutableStateFlow<List<Pack>>(emptyList())
        private val wordsFlow = MutableStateFlow<List<PackWord>>(emptyList())
        private val reviewsFlow = MutableStateFlow<List<PackReview>>(emptyList())

        override fun observePacks(): Flow<List<Pack>> = packsFlow
        override fun observePackWords(packId: Long): Flow<List<PackWord>> =
            wordsFlow.map { l -> l.filter { it.packId == packId }.sortedBy { it.position } }
        override fun observeAllPackWords(): Flow<List<PackWord>> = wordsFlow
        override fun observePackReviewDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun getPacksOnce(): List<Pack> = packsFlow.value
        override suspend fun getPackById(id: Long): Pack? = packsFlow.value.firstOrNull { it.id == id }
        override suspend fun findPackByName(name: String): Pack? = packsFlow.value.firstOrNull { it.name == name }
        override suspend fun insertPack(pack: Pack): Long {
            var id = 0L
            packsFlow.update { l ->
                id = (l.maxOfOrNull { it.id } ?: 0L) + 1L
                l + pack.copy(id = id)
            }
            return id
        }
        override suspend fun updatePackName(packId: Long, name: String) {
            packsFlow.update { l -> l.map { if (it.id == packId) it.copy(name = name) else it } }
        }
        override suspend fun deletePackCascade(packId: Long) {
            val wIds = wordsFlow.value.filter { it.packId == packId }.map { it.id }.toSet()
            reviewsFlow.update { l -> l.filterNot { it.packWordId in wIds } }
            wordsFlow.update { l -> l.filterNot { it.packId == packId } }
            packsFlow.update { l -> l.filterNot { it.id == packId } }
        }
        override suspend fun getPackWordsOnce(packId: Long): List<PackWord> =
            wordsFlow.value.filter { it.packId == packId }.sortedBy { it.position }
        override suspend fun getPackWordById(id: Long): PackWord? = wordsFlow.value.firstOrNull { it.id == id }
        override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? =
            wordsFlow.value.firstOrNull { it.packId == packId && it.wordKey == wordKey }
        override suspend fun insertPackWord(word: PackWord): Long {
            var id = 0L
            wordsFlow.update { l ->
                val ex = l.firstOrNull { it.packId == word.packId && it.wordKey == word.wordKey }
                if (ex != null) {
                    id = ex.id
                    l
                } else {
                    id = (l.maxOfOrNull { it.id } ?: 0L) + 1L
                    l + word.copy(id = id)
                }
            }
            return id
        }
        override suspend fun insertPackWords(words: List<PackWord>) { words.forEach { insertPackWord(it) } }
        override suspend fun updatePackWord(word: PackWord) {
            wordsFlow.update { l -> l.map { if (it.id == word.id) word else it } }
        }
        override suspend fun deletePackWordById(id: Long) {
            wordsFlow.update { l -> l.filterNot { it.id == id } }
        }
        override suspend fun resetPackProgress(packId: Long, now: Long) {
            val wIds = wordsFlow.value.filter { it.packId == packId }.map { it.id }.toSet()
            reviewsFlow.update { l -> l.filterNot { it.packWordId in wIds } }
            wordsFlow.update { l ->
                l.map { if (it.packId == packId) it.copy(srsInterval = 0, srsReps = 0, dueAt = 0L, lastReviewedAt = 0L, learned = false, correctCount = 0, wrongCount = 0) else it }
            }
        }
        override suspend fun insertPackReview(review: PackReview): Long {
            var id = 0L
            reviewsFlow.update { l ->
                id = (l.maxOfOrNull { it.id } ?: 0L) + 1L
                l + review.copy(id = id)
            }
            return id
        }
        override suspend fun getAllPackReviewsOnce(): List<PackReview> = reviewsFlow.value
        override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> {
            val wIds = wordsFlow.value.filter { it.packId == packId }.map { it.id }.toSet()
            return reviewsFlow.value.filter { it.packWordId in wIds }
        }
        override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int =
            reviewsFlow.value.count { it.packWordId == packWordId && it.reviewedAt == reviewedAt }
        override suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) {
            packsFlow.update { l -> l.map { if (it.id == packId) it.copy(examDay = examDay, examStartDay = examStartDay) else it } }
        }
        override suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int {
            val wIds = wordsFlow.value.filter { it.packId == packId }.map { it.id }.toSet()
            return reviewsFlow.value
                .filter { it.packWordId in wIds }
                .groupBy { it.packWordId }
                .count { (_, list) -> (list.minOfOrNull { it.reviewedAt } ?: Long.MIN_VALUE) >= since }
        }
    }

    private class Stage4DummyWordStore : WordStore {
        override fun observeAllWords(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeById(id: Long): Flow<WordEntry?> = flowOf(null)
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeTotalCount(): Flow<Int> = flowOf(0)
        override fun observeLearnedCount(): Flow<Int> = flowOf(0)
        override fun observeDueCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeHardest(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<com.snapword.app.data.local.DailyReviewStat>> = flowOf(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? = null
        override suspend fun getById(id: Long): WordEntry? = null
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = emptyList()
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = emptyList()
        override suspend fun getDueCountOnce(now: Long): Int = 0
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
        override suspend fun getAnyRandomWord(): WordEntry? = null
        override suspend fun insertWord(entry: WordEntry): Long = 0L
        override suspend fun upsertRestore(entry: WordEntry): Long = 0L
        override suspend fun updateWord(entry: WordEntry) = Unit
        override suspend fun deleteWordById(id: Long) = Unit
        override suspend fun getAllReviewsOnce(): List<com.snapword.app.data.local.ReviewRecord> = emptyList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: com.snapword.app.data.local.ReviewRecord): Long = 0L
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
