package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DeletedWordRecord
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BackupPack
import com.snapword.app.domain.RecallGate
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.ui.popup.LookupController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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

class Stage3CoreTest {

    @Test
    fun recallGateThreeEarlyKnewAnswersKeepSixDayInterval() = runBlocking {
        val now = 100L * Srs.DAY_MS
        val store = Stage3MemoryStore()
        val repo = WordRepository(store)
        val id = store.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                srsInterval = 6,
                srsReps = 2,
                srsEase = 2.5,
                dueAt = now + 6L * Srs.DAY_MS,
                lastReviewedAt = now - 2L * Srs.DAY_MS,
                createdAt = now - 10L * Srs.DAY_MS,
                updatedAt = now - 2L * Srs.DAY_MS
            )
        )

        val initial = store.getById(id)!!
        assertTrue(RecallGate.shouldAsk(initial, initial.lastReviewedAt, now))
        assertFalse(RecallGate.shouldAsk(initial, now - (11L * 60 * 60 * 1000), now))
        assertFalse(RecallGate.shouldAsk(initial.copy(suspended = true), initial.lastReviewedAt, now))
        assertNull(RecallGate.gradeFor(initial, remembered = true, now = now))
        assertEquals(Srs.Grade.GOOD, RecallGate.gradeFor(initial.copy(dueAt = now - 1L), remembered = true, now = now))
        assertEquals(Srs.Grade.AGAIN, RecallGate.gradeFor(initial, remembered = false, now = now))

        repeat(3) { step ->
            repo.resolveRecallGate(id, remembered = true, now = now + step * Srs.DAY_MS)
        }
        val afterEarlyKnew = store.getById(id)!!
        assertEquals(6, afterEarlyKnew.srsInterval)
        assertEquals(now + 6L * Srs.DAY_MS, afterEarlyKnew.dueAt)
        assertEquals(3, store.lookupEvents.count { it.result == LearningReport.RESULT_KNEW })
        assertTrue(store.reviews.isEmpty())

        // Forgot applies AGAIN without extra registerLookup penalty
        val forgotNow = now + 3L * Srs.DAY_MS
        repo.resolveRecallGate(id, remembered = false, now = forgotNow)
        val afterForgot = store.getById(id)!!
        assertEquals(0, afterForgot.srsInterval)
        assertEquals(0, afterForgot.srsReps)
        assertFalse(afterForgot.learned)
        assertEquals(1, afterForgot.lookupCount)
        assertEquals(1, store.reviews.size)
        assertEquals(Srs.Grade.AGAIN.name, store.reviews.single().grade)
        assertEquals(1, store.lookupEvents.count { it.result == LearningReport.RESULT_FORGOT })

        // Due + remembered applies GOOD
        val dueNow = afterForgot.dueAt + 1_000L
        repo.resolveRecallGate(id, remembered = true, now = dueNow)
        val afterDueKnew = store.getById(id)!!
        assertEquals(Srs.Grade.GOOD.name, store.reviews.last().grade)
        assertTrue(afterDueKnew.lastReviewedAt == dueNow)
    }

    @Test
    fun wordRepositoryStampUpdatesOnlyChangedDomain() {
        val base = WordEntry(
            id = 1L,
            word = "anchor",
            turkish = "çapa",
            note = "eski not",
            tags = "t1",
            srsInterval = 4,
            dueAt = 5_000L,
            contentAt = 100L,
            personalAt = 200L,
            srsAt = 300L
        )
        val onlyNote = WordRepository.stamp(base, base.copy(note = "yeni not"), now = 900L)
        assertEquals(100L, onlyNote.contentAt)
        assertEquals(900L, onlyNote.personalAt)
        assertEquals(300L, onlyNote.srsAt)

        val onlyMeaning = WordRepository.stamp(base, base.copy(turkish = "demir"), now = 1_000L)
        assertEquals(1_000L, onlyMeaning.contentAt)
        assertEquals(200L, onlyMeaning.personalAt)
        assertEquals(300L, onlyMeaning.srsAt)

        val onlySrs = WordRepository.stamp(base, base.copy(srsInterval = 10, dueAt = 99_000L), now = 1_100L)
        assertEquals(100L, onlySrs.contentAt)
        assertEquals(200L, onlySrs.personalAt)
        assertEquals(1_100L, onlySrs.srsAt)
    }

    @Test
    fun learningReportRequiresTwentyAnswersAndRanksStubbornWordsAndMedian() {
        val now = 60L * Srs.DAY_MS
        val words = (1..7).associate { i ->
            "w$i" to WordEntry(id = i.toLong(), word = "w$i", turkish = "anlam $i", createdAt = now - 20L * Srs.DAY_MS)
        }
        val nineteenEvents = (1..19).map { i ->
            LookupEventRecord(
                id = i.toLong(),
                wordLower = "w1",
                at = now - (20 - i) * Srs.DAY_MS,
                source = LookupEventRecord.SOURCE_POPUP,
                result = LearningReport.RESULT_KNEW
            )
        }
        val insufficient = LearningReport.compute(nineteenEvents, words, now)
        assertFalse(insufficient.hasEnoughData)
        assertNull(insufficient.recallRatePct)
        assertTrue(insufficient.stubbornWords.isEmpty())

        val events = mutableListOf<LookupEventRecord>()
        var seq = 1L
        // Seed prior lookup for w1..w6 so forget gaps are 2, 4, 6, 8, 10, 12 days (median = 7.0 or exact)
        val forgotCounts = mapOf("w1" to 4, "w2" to 3, "w3" to 2, "w4" to 2, "w5" to 2, "w6" to 1)
        var gapDays = 2L
        for ((key, count) in forgotCounts) {
            repeat(count) { idx ->
                // Space pairs cleanly so prior seen event is strictly gapDays before forgotAt
                val pairBase = now - (idx.toLong() * (gapDays + 2L) + 1L) * Srs.DAY_MS
                events.add(LookupEventRecord(seq++, key, pairBase - gapDays * Srs.DAY_MS, "popup", ""))
                events.add(LookupEventRecord(seq++, key, pairBase, "popup", LearningReport.RESULT_FORGOT))
            }
            gapDays += 2L
        }
        // Add 10 knew answers -> total answers = 14 forgot + 10 knew = 24 -> 10/24 = 42%
        repeat(10) { i ->
            events.add(LookupEventRecord(seq++, "w7", now - (10L - i) * Srs.DAY_MS, "popup", LearningReport.RESULT_KNEW))
        }
        val report = LearningReport.compute(events, words, now)
        assertTrue(report.hasEnoughData)
        assertEquals(24, report.answerCount)
        assertEquals(42, report.recallRatePct)
        assertEquals(5, report.stubbornWords.size)
        assertEquals("w1", report.stubbornWords.first().entry.word)
        assertEquals(4, report.stubbornWords.first().forgotCount)
        assertNotNull(report.medianForgetDays)
        assertEquals(5.0, report.medianForgetDays!!, 0.001)
    }

    @Test
    fun questionFactoryUsesTrapLookalikeAsWrongOption() {
        val pasta = WordEntry(id = 1L, word = "pasta", turkish = "makarna", srsReps = 0, srsInterval = 0)
        val pool = listOf(
            pasta,
            WordEntry(id = 2L, word = "bread", turkish = "ekmek"),
            WordEntry(id = 3L, word = "apple", turkish = "elma"),
            WordEntry(id = 4L, word = "water", turkish = "su"),
            WordEntry(id = 5L, word = "book", turkish = "kitap")
        )
        val factory = QuestionFactory(
            pool = pool,
            typingEnabled = false,
            random = Random(42),
            trapLookalikeProvider = { word -> if (word.lowercase() == "pasta") "pasta" else null }
        )
        val q = factory.create(pasta)
        assertEquals(QuestionKind.MEANING_CHOICE, q.kind)
        assertEquals(4, q.options.size)
        assertEquals("makarna", q.correctOption)
        assertTrue(q.options.contains("pasta"), "Expected trap lookalike 'pasta' in ${q.options}")
    }

    @Test
    fun backupManagerRoundTripsV5PackMetadataAndReadsLegacyV4Json() {
        val json = BackupManager.exportJson(
            words = listOf(WordEntry(word = "focus", turkish = "odak")),
            packs = listOf(
                BackupPack(
                    name = "YDS 2027",
                    srcLang = "en",
                    dstLang = "tr",
                    createdAt = 1000L,
                    examDay = 20900L,
                    examStartDay = 20810L,
                    classId = "10A",
                    uid = "abcdef0123456789"
                )
            ),
            now = 2000L
        )
        val parsed = BackupManager.parseBackup(json, now = 3000L)
        val pack = parsed.packs.single()
        assertEquals(20900L, pack.examDay)
        assertEquals(20810L, pack.examStartDay)
        assertEquals("10A", pack.classId)
        assertEquals("abcdef0123456789", pack.uid)

        val legacyV4 = """
            {
              "type": "notebook",
              "version": 4,
              "exportedAt": 1000,
              "words": [{"word":"anchor","turkish":"çapa"}],
              "packs": [{"name":"OldPack","srcLang":"en","dstLang":"tr","createdAt":500,"words":[]}]
            }
        """.trimIndent()
        val legacyParsed = BackupManager.parseBackup(legacyV4, now = 3000L)
        val oldPack = legacyParsed.packs.single()
        assertEquals("OldPack", oldPack.name)
        assertEquals(0L, oldPack.examDay)
        assertEquals(0L, oldPack.examStartDay)
        assertEquals("", oldPack.classId)
        assertEquals("", oldPack.uid)
    }

    @Test
    fun lookupControllerRecallGateLifecycle() = runBlocking {
        val now = 100L * Srs.DAY_MS
        val store = Stage3MemoryStore()
        val repo = WordRepository(store)
        val savedId = store.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                srsInterval = 6,
                srsReps = 2,
                srsEase = 2.5,
                dueAt = now + 6L * Srs.DAY_MS,
                lastReviewedAt = now - 2L * Srs.DAY_MS,
                createdAt = now - 10L * Srs.DAY_MS,
                updatedAt = now - 2L * Srs.DAY_MS
            )
        )
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { false },
            recallGateEnabled = { true },
            clock = { now }
        )
        val ctrlScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val controller = LookupController(
            scope = ctrlScope,
            repository = repo,
            pipeline = pipeline,
            autoSaveProvider = { true },
            clock = { now }
        )
        try {
            // 1. Triggers on saved word >= 12h even with allowAutoSave = false; dismiss does NOT penalize
            controller.startWithText("resilient", allowAutoSave = false)
            val gate1 = withTimeout(5_000L) {
                controller.state.first { it.event is LookupEvent.Ready }.event as LookupEvent.Ready
            }
            assertTrue(gate1.recallGate)
            assertFalse(controller.state.value.recallRevealed)
            controller.onDismissed()
            delay(100L)
            assertEquals(1, store.getById(savedId)!!.lookupCount)

            // 2. Reveal + answerRecall(true) keeps 6-day interval
            val seqBefore2 = controller.state.value.requestSeq
            controller.startWithText("resilient", allowAutoSave = true)
            withTimeout(5_000L) {
                controller.state.first { it.requestSeq > seqBefore2 && it.event is LookupEvent.Ready }
            }
            controller.revealRecall()
            assertTrue(controller.state.value.recallRevealed)
            controller.answerRecall(remembered = true)
            withTimeout(5_000L) {
                controller.state.first { (it.event as? LookupEvent.Ready)?.recallGate == false }
            }
            assertEquals(6, store.getById(savedId)!!.srsInterval)
            assertFalse((controller.state.value.event as LookupEvent.Ready).recallGate)

            // 3. With autoSave = true, dismissing unanswered RecallGate increments lookupCount
            val nextNow = now + 2L * Srs.DAY_MS
            val store2 = Stage3MemoryStore()
            val repo2 = WordRepository(store2)
            val id2 = store2.insertWord(
                WordEntry(
                    word = "anchor",
                    turkish = "çapa",
                    srsInterval = 6,
                    dueAt = nextNow + 4L * Srs.DAY_MS,
                    lastReviewedAt = now,
                    createdAt = now - Srs.DAY_MS,
                    updatedAt = now
                )
            )
            store2.insertLookupEvent(LookupEventRecord(wordLower = "anchor", at = now, source = "popup", result = ""))
            val ctrl2 = LookupController(
                scope = ctrlScope,
                repository = repo2,
                pipeline = TranslationPipeline(
                    repository = repo2,
                    offlineLookup = { null },
                    apiKeyProvider = { "" },
                    modelProvider = { "gemini-2.5-flash" },
                    onlineEnrichmentEnabled = { false },
                    recallGateEnabled = { true },
                    clock = { nextNow }
                ),
                autoSaveProvider = { true },
                clock = { nextNow }
            )
            ctrl2.startWithText("anchor", allowAutoSave = true)
            val gate2 = withTimeout(5_000L) {
                ctrl2.state.first { it.event is LookupEvent.Ready }.event as LookupEvent.Ready
            }
            assertTrue(gate2.recallGate)
            ctrl2.onDismissed()
            withTimeout(5_000L) {
                while (store2.getById(id2)!!.lookupCount != 2) delay(10L)
            }
            assertEquals(2, store2.getById(id2)!!.lookupCount)

            // 4. disableRecallGateAndReveal() reveals without penalizing
            val ctrl3 = LookupController(
                scope = ctrlScope,
                repository = repo2,
                pipeline = TranslationPipeline(
                    repository = repo2,
                    offlineLookup = { null },
                    apiKeyProvider = { "" },
                    modelProvider = { "gemini-2.5-flash" },
                    onlineEnrichmentEnabled = { false },
                    recallGateEnabled = { true },
                    clock = { nextNow + Srs.DAY_MS }
                ),
                autoSaveProvider = { true },
                clock = { nextNow + Srs.DAY_MS }
            )
            ctrl3.startWithText("anchor", allowAutoSave = true)
            val gate3 = withTimeout(5_000L) {
                ctrl3.state.first { it.event is LookupEvent.Ready }.event as LookupEvent.Ready
            }
            assertTrue(gate3.recallGate)
            ctrl3.disableRecallGateAndReveal()
            assertTrue(ctrl3.state.value.recallRevealed)
            assertFalse((ctrl3.state.value.event as LookupEvent.Ready).recallGate)
            ctrl3.onDismissed()
            delay(100L)
            assertEquals(2, store2.getById(id2)!!.lookupCount)

            // 5. saveCustomMeaning saves entry and clears missing lookup events
            store2.insertLookupEvent(
                LookupEventRecord(
                    wordLower = "glimmer",
                    at = nextNow,
                    source = "popup",
                    result = LearningReport.RESULT_MISSING
                )
            )
            ctrl3.saveCustomMeaning("glimmer", "pırıltı")
            withTimeout(5_000L) {
                ctrl3.state.first { (it.event as? LookupEvent.Ready)?.entry?.word == "glimmer" }
            }
            assertEquals("pırıltı", store2.findByWordLower("glimmer")?.turkish)
            assertTrue(store2.lookupEvents.none { it.wordLower == "glimmer" && it.result == LearningReport.RESULT_MISSING })
        } finally {
            ctrlScope.cancel()
        }
    }

    private class Stage3MemoryStore : WordStore {
        private val items = MutableStateFlow<List<WordEntry>>(emptyList())
        private val reviewsFlow = MutableStateFlow<List<ReviewRecord>>(emptyList())
        private val lookupEventsFlow = MutableStateFlow<List<LookupEventRecord>>(emptyList())
        private val deletedWordsFlow = MutableStateFlow<Map<String, DeletedWordRecord>>(emptyMap())

        val reviews: List<ReviewRecord> get() = reviewsFlow.value
        val lookupEvents: List<LookupEventRecord> get() = lookupEventsFlow.value
        val deletedWords: Map<String, DeletedWordRecord> get() = deletedWordsFlow.value

        override fun observeAllWords(): Flow<List<WordEntry>> = items
        override fun observeById(id: Long): Flow<WordEntry?> = items.map { list -> list.firstOrNull { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = items
        override fun observeTotalCount(): Flow<Int> = items.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = flowOf(0)
        override fun observeDueCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = items
        override fun observeHardest(): Flow<List<WordEntry>> = items
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? = items.value.firstOrNull { it.word.lowercase() == wordLower }
        override suspend fun getById(id: Long): WordEntry? = items.value.firstOrNull { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = items.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = emptyList()
        override suspend fun getDueCountOnce(now: Long): Int = 0
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
        override suspend fun getAnyRandomWord(): WordEntry? = null
        override suspend fun insertWord(entry: WordEntry): Long {
            var assignedId = 0L
            items.update { list ->
                assignedId = if (entry.id > 0L) entry.id else (list.maxOfOrNull { it.id } ?: 0L) + 1L
                list + entry.copy(id = assignedId)
            }
            return assignedId
        }
        override suspend fun upsertRestore(entry: WordEntry): Long = insertWord(entry)
        override suspend fun updateWord(entry: WordEntry) {
            items.update { list -> list.map { if (it.id == entry.id) entry else it } }
        }
        override suspend fun deleteWordById(id: Long) {
            items.update { list -> list.filterNot { it.id == id } }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = reviewsFlow.value
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long {
            var assignedId = 0L
            reviewsFlow.update { list ->
                assignedId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
                list + review.copy(id = assignedId)
            }
            return assignedId
        }
        override suspend fun deleteLatestReviewForWord(wordId: Long) {
            reviewsFlow.update { list ->
                val idx = list.indexOfLast { it.wordId == wordId }
                if (idx >= 0) list.filterIndexed { i, _ -> i != idx } else list
            }
        }
        override suspend fun insertLookupEvent(event: LookupEventRecord): Long {
            var assignedId = 0L
            lookupEventsFlow.update { list ->
                assignedId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
                list + event.copy(id = assignedId)
            }
            return assignedId
        }
        override suspend fun getLastLookupEventAt(wordLower: String): Long =
            lookupEventsFlow.value.filter { it.wordLower == wordLower && it.result != LearningReport.RESULT_MISSING }
                .maxOfOrNull { it.at } ?: 0L
        override suspend fun getLookupEventsSince(since: Long): List<LookupEventRecord> =
            lookupEventsFlow.value.filter { it.at >= since }
        override fun observeLookupEventsSince(since: Long): Flow<List<LookupEventRecord>> =
            lookupEventsFlow.map { list -> list.filter { it.at >= since } }
        override fun observeMissingLookupWords(): Flow<List<String>> =
            lookupEventsFlow.map { list -> list.filter { it.result == LearningReport.RESULT_MISSING }.map { it.wordLower }.distinct() }
        override suspend fun clearMissingLookupWords(wordLower: String) {
            lookupEventsFlow.update { list -> list.filterNot { it.wordLower == wordLower && it.result == LearningReport.RESULT_MISSING } }
        }
        override suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) {
            deletedWordsFlow.update { map -> map + (wordLower to DeletedWordRecord(wordLower, deletedAt)) }
        }
        override suspend fun removeDeletedWord(wordLower: String) {
            deletedWordsFlow.update { map -> map - wordLower }
        }
        override suspend fun getDeletedWordsOnce(): List<DeletedWordRecord> = deletedWordsFlow.value.values.toList()
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
