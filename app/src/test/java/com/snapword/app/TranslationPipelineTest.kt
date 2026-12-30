package com.snapword.app

import com.snapword.app.data.local.DailyReviewStatRow
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.WordEntity
import com.snapword.app.data.local.toEntity
import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.remote.KeyWordHint
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BackupReview
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong

internal class FakeWordDao(
    private val throwOnFind: Boolean = false
) : WordDao {
    private val seq = AtomicLong(1L)
    private val words = linkedMapOf<Long, WordEntity>()
    private val reviews = mutableListOf<ReviewLogEntity>()
    private val lookupEvents = mutableListOf<com.snapword.app.data.local.LookupEventEntity>()
    private val deletedWords = linkedMapOf<String, com.snapword.app.data.local.DeletedWordEntity>()
    private val wordsFlow = MutableStateFlow<List<WordEntity>>(emptyList())

    private fun publish() {
        wordsFlow.value = words.values.sortedByDescending { it.updatedAt }
    }

    override fun observeAllWords(): Flow<List<WordEntity>> = wordsFlow

    override fun observeById(id: Long): Flow<WordEntity?> =
        wordsFlow.map { list -> list.firstOrNull { it.id == id } }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>> =
        wordsFlow.map { list ->
            val needle = ftsQuery.replace("*", "").trim().lowercase()
            list.filter { it.searchNorm.contains(needle) }
        }

    private fun isUnseen(w: WordEntity) = w.lastReviewedAt == 0L && w.srsReps == 0 && !w.learned

    override fun observeTotalCount(): Flow<Int> = wordsFlow.map { it.size }

    override fun observeLearnedCount(): Flow<Int> = wordsFlow.map { l -> l.count { it.learned } }

    override fun observeDueCount(now: Long): Flow<Int> =
        wordsFlow.map { l -> l.count { !it.suspended && it.dueAt <= now } }

    override fun observeStatusCounts(now: Long): Flow<com.snapword.app.data.local.WordStatusCountsRow> =
        wordsFlow.map { l ->
            com.snapword.app.data.local.WordStatusCountsRow(
                total = l.size,
                queued = l.count { !it.suspended && it.dueAt <= now },
                learning = l.count { !it.suspended && it.dueAt > now && !it.learned },
                learned = l.count { !it.suspended && it.dueAt > now && it.learned },
                paused = l.count { it.suspended }
            )
        }

    override fun observePausedUnseenCount(): Flow<Int> =
        wordsFlow.map { l -> l.count { it.suspended && it.lastReviewedAt == 0L } }

    override fun observeDueReviewCount(now: Long): Flow<Int> =
        wordsFlow.map { l -> l.count { !it.suspended && it.dueAt <= now && !isUnseen(it) } }

    override fun observeUnseenCount(now: Long): Flow<Int> =
        wordsFlow.map { l -> l.count { !it.suspended && it.dueAt <= now && isUnseen(it) } }

    override fun observeIntroducedSince(since: Long): Flow<Int> =
        kotlinx.coroutines.flow.flowOf(
            reviews.filter { it.kind == "review" && !it.undone }
                .groupBy { it.wordId }
                .count { (_, r) -> r.minOf { it.reviewedAt } >= since }
        )

    override suspend fun insertLookupEvent(event: com.snapword.app.data.local.LookupEventEntity): Long {
        val id = lookupEvents.size + 1L
        lookupEvents += event.copy(id = id)
        return id
    }

    override suspend fun getLastLookupEventAt(wordLower: String): Long =
        lookupEvents.filter { it.wordLower == wordLower && it.result != "missing" }.maxOfOrNull { it.at } ?: 0L

    override suspend fun getLookupEventsSince(since: Long): List<com.snapword.app.data.local.LookupEventEntity> =
        lookupEvents.filter { it.at >= since }

    override fun observeLookupEventsSince(since: Long): Flow<List<com.snapword.app.data.local.LookupEventEntity>> =
        kotlinx.coroutines.flow.flowOf(lookupEvents.filter { it.at >= since })

    override fun observeMissingLookupWords(): Flow<List<String>> =
        kotlinx.coroutines.flow.flowOf(
            lookupEvents.filter { it.result == "missing" }
                .groupBy { it.wordLower }
                .entries.sortedByDescending { e -> e.value.maxOf { it.at } }
                .map { it.key }
        )

    override suspend fun clearMissingLookupWords(wordLower: String) {
        lookupEvents.removeAll { it.wordLower == wordLower && it.result == "missing" }
    }

    override suspend fun upsertDeletedWord(entity: com.snapword.app.data.local.DeletedWordEntity) {
        deletedWords[entity.wordLower] = entity
    }

    override suspend fun removeDeletedWord(wordLower: String) {
        deletedWords.remove(wordLower)
    }

    override suspend fun getDeletedWordsOnce(): List<com.snapword.app.data.local.DeletedWordEntity> =
        deletedWords.values.toList()

    override fun observeMostLooked(): Flow<List<WordEntity>> =
        wordsFlow.map { l -> l.sortedByDescending { it.lookupCount }.take(5) }

    override fun observeHardest(): Flow<List<WordEntity>> =
        wordsFlow.map { l -> l.filter { it.wrongCount > 0 }.sortedByDescending { it.wrongCount }.take(5) }

    override fun observeNonEmptyTags(): Flow<List<String>> =
        wordsFlow.map { l -> l.map { it.tags }.filter { it.isNotBlank() } }

    override fun observeDailyReviewStats(): Flow<List<DailyReviewStatRow>> =
        MutableStateFlow(emptyList())

    override fun observeWordCreationDays(): Flow<List<String>> =
        MutableStateFlow(emptyList())

    override suspend fun findByWordLower(wordLower: String): WordEntity? {
        if (throwOnFind) throw IllegalStateException("Simulated DB failure")
        return words.values.firstOrNull { it.wordLower == wordLower }
    }

    override suspend fun getById(id: Long): WordEntity? = words[id]

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> =
        words.values
            .filter { it.enrichState == WordEntry.ENRICH_PENDING && it.updatedAt < before }
            .sortedBy { it.updatedAt }
            .take(limit)
            .map { it.id }

    override suspend fun requeueFailed() {
        for ((id, entity) in words.toMap()) {
            if (entity.enrichState == WordEntry.ENRICH_FAILED) {
                words[id] = entity.copy(enrichState = WordEntry.ENRICH_PENDING)
            }
        }
        publish()
    }

    override suspend fun getAllWordsOnce(): List<WordEntity> =
        words.values.sortedByDescending { it.updatedAt }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntity> =
        words.values.filter { !it.suspended && it.dueAt <= now }.sortedBy { it.dueAt }

    override suspend fun getDueCountOnce(now: Long): Int =
        words.values.count { !it.suspended && it.dueAt <= now }

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntity? =
        words.values.firstOrNull { it.id != excludeId }

    override suspend fun getAnyRandomWord(): WordEntity? = words.values.firstOrNull()

    override suspend fun insertWord(entity: WordEntity): Long {
        val dup = words.values.firstOrNull { it.wordLower == entity.wordLower }
        if (dup != null) throw IllegalStateException("UNIQUE constraint failed: ${entity.wordLower}")
        val id = if (entity.id > 0L) entity.id else seq.getAndIncrement()
        val stored = entity.copy(id = id)
        words[id] = stored
        publish()
        return id
    }

    override suspend fun upsertRestore(entity: WordEntity): Long {
        val id = if (entity.id > 0L) entity.id else seq.getAndIncrement()
        words[id] = entity.copy(id = id)
        publish()
        return id
    }

    override suspend fun updateWord(entity: WordEntity) {
        words[entity.id] = entity
        publish()
    }

    override suspend fun deleteWordById(id: Long) {
        words.remove(id)
        publish()
    }

    override suspend fun getAllReviewsOnce(): List<ReviewLogEntity> =
        reviews.sortedBy { it.reviewedAt }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int =
        reviews.count { it.wordId == wordId && it.reviewedAt == reviewedAt && it.kind == kind }

    override suspend fun insertReview(review: ReviewLogEntity): Long {
        val id = reviews.size + 1L
        reviews.add(review.copy(id = id))
        return id
    }

    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        val idx = reviews.indexOfLast { it.wordId == wordId }
        if (idx >= 0) reviews.removeAt(idx)
    }

    override suspend fun markLatestReviewUndone(wordId: Long) {
        val idx = reviews.indexOfLast { it.wordId == wordId && !it.undone }
        if (idx >= 0) reviews[idx] = reviews[idx].copy(undone = true)
    }

    override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {
        for (i in reviews.indices) {
            val r = reviews[i]
            if (r.wordId == wordId && r.reviewedAt == reviewedAt && r.kind == kind) {
                reviews[i] = r.copy(undone = true)
            }
        }
    }

    override suspend fun incrementCorrect(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(correctCount = it.correctCount + 1) }
        publish()
    }

    override suspend fun incrementWrong(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(wrongCount = it.wrongCount + 1) }
        publish()
    }

    override suspend fun decrementCorrect(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(correctCount = (it.correctCount - 1).coerceAtLeast(0)) }
        publish()
    }

    override suspend fun decrementWrong(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(wrongCount = (it.wrongCount - 1).coerceAtLeast(0)) }
        publish()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TranslationPipelineTest {

    @Before
    fun setUp() {
        com.snapword.app.data.remote.FreeServerCooldown.shared.clear()
        Dispatchers.setMain(StandardTestDispatcher(TestCoroutineScheduler()))
    }

    @After
    fun tearDown() {
        com.snapword.app.data.remote.FreeServerCooldown.shared.clear()
        Dispatchers.resetMain()
    }

    /**
     * Mandatory Regression Test #1 (P0-1):
     * Undo while AI enrichment is in-flight must NOT resurrect the deleted word.
     */
    @Test
    fun undoDuringInFlightEnrichmentDoesNotResurrectWord() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val baselineShown = CompletableDeferred<Long>()
        val releaseAi = CompletableDeferred<Unit>()

        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı") },
            apiKeyProvider = { "fake-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                releaseAi.await()
                WordEntry(
                    word = "resilient",
                    turkish = "dirençli, esnek",
                    exampleEn = "Children are resilient.",
                    exampleTr = "Çocuklar dirençlidir.",
                    level = "B2"
                )
            }
        )

        val events = mutableListOf<LookupEvent>()
        val job = launch {
            pipeline.lookupAndEnrich("resilient", autoSave = true).collect { ev ->
                events.add(ev)
                if (ev is LookupEvent.Ready && ev.isEnriching && ev.upsertResult != null) {
                    baselineShown.complete(ev.upsertResult!!.id)
                }
            }
        }

        val savedId = baselineShown.await()
        // Simulate user pressing Undo BEFORE AI completes
        repo.deleteWord(savedId)
        assertNull(repo.getById(savedId))

        // Now AI finishes and returns enrichment for "resilient"
        releaseAi.complete(Unit)
        job.join()

        assertNull("Word must NOT be resurrected after Undo!", repo.getById(savedId))
        assertTrue(repo.getAllWordsOnce().isEmpty())
    }

    /**
     * Mandatory Regression Test #2 (P0-1):
     * Existing "pen" (with SRS interval 14) must remain completely untouched when
     * searching "kalem" (offline hits "pencil", AI returns "pen") and pressing Undo.
     */
    @Test
    fun existingPenSurvivesWhenKalemMapsToPencilOfflineAndPenInAi() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val originalPenId = dao.insertWord(
            WordEntry(
                word = "pen",
                turkish = "tükenmez kalem (benim notum)",
                note = "Kişisel not",
                srsInterval = 14,
                srsReps = 4,
                srsEase = 2.6,
                learned = false
            ).toEntity()
        )

        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q ->
                if (q == "kalem") DictHit(word = "pencil", turkish = "kurşun kalem") else null
            },
            apiKeyProvider = { "fake-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                // AI returns different word ("pen") than offline baseline ("pencil")
                WordEntry(
                    word = "pen",
                    turkish = "dolma kalem",
                    exampleEn = "Sign with a pen.",
                    exampleTr = "Kalemle imzala."
                )
            }
        )

        val events = pipeline.lookupAndEnrich("kalem", autoSave = true).toList()
        val lastReady = events.filterIsInstance<LookupEvent.Ready>().last()
        val upsert = lastReady.upsertResult
        assertNotNull(upsert)
        assertEquals("pencil", lastReady.entry.word)
        assertFalse("Undo upsert must point to newly created pencil, not existing pen", upsert!!.wasExisting)
        assertNull(upsert.previous)

        // User presses Undo on the lookup result
        repo.deleteWord(upsert.id)

        // "pencil" is gone; original "pen" is untouched with all SRS and user fields intact
        assertNull(repo.findByWord("pencil"))
        val pen = repo.findByWord("pen")
        assertNotNull(pen)
        assertEquals(originalPenId, pen!!.id)
        assertEquals("tükenmez kalem (benim notum)", pen.turkish)
        assertEquals("Kişisel not", pen.note)
        assertEquals(14, pen.srsInterval)
        assertEquals(4, pen.srsReps)
    }

    /**
     * Mandatory Regression Test #3 (P0-1):
     * Manually edited existing "run" must NOT be overwritten when looking up "running".
     */
    @Test
    fun manuallyEditedRunPreservedWhenLookingUpRunning() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        dao.insertWord(
            WordEntry(
                word = "run",
                turkish = "işletmek (elle düzenlendi)",
                exampleEn = "She runs a small bakery.",
                exampleTr = "Küçük bir fırın işletiyor.",
                note = "Özel anlam",
                enrichState = WordEntry.ENRICH_PENDING
            ).toEntity()
        )

        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q ->
                if (q == "running") DictHit(word = "run", turkish = "koşmak", matchedFromLemma = "running")
                else null
            },
            apiKeyProvider = { "fake-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(
                    word = "run",
                    turkish = "koşmak, akmak",
                    exampleEn = "I run every morning.",
                    exampleTr = "Her sabah koşarım.",
                    level = "A1",
                    phonetic = "/rʌn/"
                )
            }
        )

        pipeline.lookupAndEnrich("running", autoSave = true).toList()

        val run = repo.findByWord("run")
        assertNotNull(run)
        // User's edited Turkish meaning and example MUST stay intact; only blank fields get filled
        assertEquals("işletmek (elle düzenlendi)", run!!.turkish)
        assertEquals("She runs a small bakery.", run.exampleEn)
        assertEquals("Küçük bir fırın işletiyor.", run.exampleTr)
        assertEquals("Özel anlam", run.note)
        assertEquals("A1", run.level)
        assertEquals("/rʌn/", run.phonetic)
    }

    @Test
    fun forceRefreshDoesNotWipeCefrOrResetLearnedOrIncrementLookup() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val id = dao.insertWord(
            WordEntry(
                word = "ephemeral",
                turkish = "geçici",
                level = "C1",
                phonetic = "/ɪˈfɛm.ər.əl/",
                learned = true,
                lookupCount = 3,
                srsInterval = 30,
                srsReps = 5
            ).toEntity()
        )

        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "" }, // free mode returns empty level & phonetic
            modelProvider = { "gemini-3.5-flash-lite" },
            freeTranslate = {
                WordEntry(word = "ephemeral", turkish = "kısa ömürlü", level = "", phonetic = "")
            }
        )

        pipeline.lookupAndEnrich("ephemeral", forceRefresh = true, autoSave = true, refreshWordId = id).toList()

        val updated = repo.getById(id)!!
        assertEquals("C1", updated.level)
        assertEquals("/ɪˈfɛm.ər.əl/", updated.phonetic)
        assertTrue(updated.learned)
        assertEquals(3, updated.lookupCount)
        assertEquals(30, updated.srsInterval)
    }

    @Test
    fun freeTranslatorDoesNotOverwriteOfflineWiktionaryMeaning() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = {
                DictHit(word = "book", turkish = "kitap, rezervasyon yapmak", ipa = "/bʊk/", pos = "isim")
            },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ -> throw LookupException("HTTP 429", isRateLimit = true) },
            freeTranslate = {
                WordEntry(
                    word = "book",
                    turkish = "rezerve",
                    exampleEn = "Read this book.",
                    exampleTr = "Bu kitabı oku."
                )
            }
        )

        val events = pipeline.lookupAndEnrich("book", autoSave = true).toList()
        val finalReady = events.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.FREE_ONLINE, finalReady.source)
        assertEquals("kitap, rezervasyon yapmak", finalReady.entry.turkish)
        assertEquals("Read this book.", finalReady.entry.exampleEn)
    }

    @Test
    fun geminiRateLimitFallsBackToFreeTranslatorAndConfigErrorShowsWarning() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val fallbackPipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ -> throw LookupException("HTTP 429", isRateLimit = true) },
            freeTranslate = { WordEntry(word = "vivid", turkish = "canlı") }
        )

        val fallbackEvents = fallbackPipeline.lookupAndEnrich("vivid", autoSave = true).toList()
        val ready = fallbackEvents.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.FREE_ONLINE, ready.source)
        assertEquals("canlı", ready.entry.turkish)

        val badKeyPipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "calm", turkish = "sakin", ipa = "/kɑːm/") },
            apiKeyProvider = { "bad-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ -> throw LookupException("Invalid API key", isConfigError = true) }
        )
        val badKeyEvents = badKeyPipeline.lookupAndEnrich("calm", autoSave = true).toList()
        val warning = badKeyEvents.filterIsInstance<LookupEvent.Ready>().last()
        assertTrue(warning.isConfigWarning)
        assertTrue(warning.enrichmentNote.orEmpty().contains("API anahtarı"))
    }

    @Test
    fun translateSentenceDoesNotInsertIntoDatabase() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslateSentence = { s, _, _ ->
                SentenceTranslation(
                    original = s,
                    translation = "Bu ekip baskı altında oldukça dayanıklı.",
                    keyWords = listOf(KeyWordHint("resilient", "dayanıklı"))
                )
            }
        )

        val events = pipeline.translateSentence("This team is quite resilient under pressure.").toList()
        val ready = events.filterIsInstance<SentenceLookupEvent.Ready>().single()
        assertEquals(LookupSource.AI, ready.source)
        assertEquals("Bu ekip baskı altında oldukça dayanıklı.", ready.result.translation)
        assertEquals("resilient", ready.result.keyWords.first().word)
        assertTrue("Sentence translation must never auto-save", repo.getAllWordsOnce().isEmpty())
    }

    @Test
    fun dbExceptionEmitsErrorInsteadOfCrashing() = runTest {
        val repo = WordRepository(RoomWordStore(FakeWordDao(throwOnFind = true)))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" }
        )
        val events = pipeline.lookupAndEnrich("hello", autoSave = true).toList()
        assertTrue(events.last() is LookupEvent.Error)
    }

    /** N1: applyRefresh must ignore mismatched word ("bin" -> "thousand"). */
    @Test
    fun applyRefreshIgnoresMismatchedWordFromAi() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val binId = dao.insertWord(
            WordEntry(
                word = "bin",
                turkish = "çöp kutusu",
                exampleEn = "Put it in the bin.",
                exampleTr = "Çöp kutusuna at."
            ).toEntity()
        )
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(word = "thousand", turkish = "bin (sayı)", exampleEn = "A thousand stars.")
            }
        )

        val events = pipeline.lookupAndEnrich("bin", forceRefresh = true, autoSave = true, refreshWordId = binId).toList()
        val last = events.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals("bin", last.entry.word)
        assertEquals("çöp kutusu", last.entry.turkish)
        assertTrue(last.enrichmentNote.orEmpty().contains("Farklı kelime"))

        val stored = repo.getById(binId)!!
        assertEquals("bin", stored.word)
        assertEquals("çöp kutusu", stored.turkish)
    }

    /** N2: Manual setLearned(true) sets srsReps >= 2 so subsequent GOOD never drops to 1 day. */
    @Test
    fun manuallyLearnedWordExtendsOnGoodReview() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val id = dao.insertWord(WordEntry(word = "anchor", turkish = "çapa", srsInterval = 0, srsReps = 0).toEntity())

        repo.setLearned(id, true)
        val learned = repo.getById(id)!!
        assertTrue(learned.srsReps >= 2)
        assertEquals(21, learned.srsInterval)

        val afterGood = repo.applyReview(learned, com.snapword.app.domain.Srs.Grade.GOOD)
        assertTrue("Expected interval > 21 after GOOD on learned word, got ${afterGood.srsInterval}", afterGood.srsInterval > 21)
    }

    /** N3: Looking up the same word 3 times in one day penalizes SRS only once. */
    @Test
    fun threeLookupsSameDayPenalizeSrsOnlyOnce() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val futureDue = System.currentTimeMillis() + 10 * com.snapword.app.domain.Srs.DAY_MS
        val id = dao.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                srsInterval = 20,
                srsReps = 4,
                srsEase = 2.5,
                dueAt = futureDue
            ).toEntity()
        )

        repo.registerLookup(id)
        repo.registerLookup(id)
        repo.registerLookup(id)

        val after = repo.getById(id)!!
        assertEquals(10, after.srsInterval)
        assertEquals(2.4, after.srsEase, 0.001)
        assertEquals(4, after.lookupCount)
    }

    /** N4: ENRICH_FAILED words resume enrichment when looked up again. */
    @Test
    fun enrichFailedWordResumesOnNextLookup() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        dao.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "canlı",
                enrichState = WordEntry.ENRICH_FAILED
            ).toEntity()
        )
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "valid-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(word = "vivid", turkish = "canlı, parlak", level = "B2")
            }
        )

        val events = pipeline.lookupAndEnrich("vivid", autoSave = true).toList()
        val last = events.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.AI, last.source)
        assertEquals(WordEntry.ENRICH_DONE, repo.findByWord("vivid")?.enrichState)
    }

    /** N7: Looking up "running" when "run" is already ENRICH_DONE skips online AI call. */
    @Test
    fun lemmaMatchToAlreadyDoneWordSkipsOnlineEnrichment() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        dao.insertWord(
            WordEntry(
                word = "run",
                turkish = "koşmak",
                enrichState = WordEntry.ENRICH_DONE
            ).toEntity()
        )
        var aiCalled = false
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> if (q == "running") DictHit(word = "run", turkish = "koşmak") else null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                aiCalled = true
                WordEntry(word = "run", turkish = "koşmak")
            }
        )

        val events = pipeline.lookupAndEnrich("running", autoSave = true).toList()
        assertFalse("Must skip online AI call when matched row is already DONE", aiCalled)
        assertEquals(LookupSource.SAVED, events.filterIsInstance<LookupEvent.Ready>().last().source)
    }

    /** N7: Slow Gemini exceeding its sub-budget falls back cleanly to FreeTranslator. */
    @Test
    fun slowGeminiTimeoutFallsBackToFreeTranslator() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                kotlinx.coroutines.delay(5_000L)
                WordEntry(word = "calm", turkish = "sakin (ai)")
            },
            freeTranslate = { WordEntry(word = "calm", turkish = "sakin (free)") },
            popupTimeoutMs = 900L
        )

        val events = pipeline.lookupAndEnrich("calm", autoSave = true).toList()
        val ready = events.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.FREE_ONLINE, ready.source)
        assertEquals("sakin (free)", ready.entry.turkish)
    }

    /** R3: getPendingWordIds skips recent rows (<2m) and FAILED rows until requeueFailed(). */
    @Test
    fun pendingWordIdsSkipsRecentAndFailedUntilRequeued() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val now = 1_000_000L
        val oldFailedId = dao.insertWord(
            WordEntry(word = "fail", turkish = "hata", enrichState = WordEntry.ENRICH_FAILED, updatedAt = now - 300_000L).toEntity()
        )
        val oldPendingId = dao.insertWord(
            WordEntry(word = "old", turkish = "eski", enrichState = WordEntry.ENRICH_PENDING, updatedAt = now - 200_000L).toEntity()
        )
        dao.insertWord(
            WordEntry(word = "fresh", turkish = "yeni", enrichState = WordEntry.ENRICH_PENDING, updatedAt = now - 10_000L).toEntity()
        )

        val cutoff = now - 120_000L
        assertEquals(listOf(oldPendingId), repo.getPendingWordIds(cutoff, 10))
        repo.requeueFailed()
        assertEquals(listOf(oldFailedId, oldPendingId), repo.getPendingWordIds(cutoff, 10))
    }

    /** R6: lockWord=true when baseline exists or on refresh; false for brand-new online lookup. */
    @Test
    fun pipelinePassesLockWordTrueForBaselineAndRefreshOnly() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val lockFlags = mutableListOf<Boolean>()
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> if (q == "bin") DictHit(word = "bin", turkish = "çöp kutusu") else null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { w, _, _, _, lockWord ->
                lockFlags.add(lockWord)
                WordEntry(word = w, turkish = "anlam-$w", level = "B1")
            }
        )

        pipeline.lookupAndEnrich("kalem", autoSave = false).toList()
        pipeline.lookupAndEnrich("bin", autoSave = true).toList()
        val binId = repo.findByWord("bin")!!.id
        pipeline.lookupAndEnrich("bin", forceRefresh = true, autoSave = true, refreshWordId = binId).toList()

        assertEquals(listOf(false, true, true), lockFlags)
    }

    /** P2-1: Gemini 429 fallback to FreeTranslator keeps ENRICH_PENDING and schedules delayed sweep. */
    @Test
    fun geminiQuotaFallbackToFreeKeepsEnrichPendingAndSchedulesDelayedSweep() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        var sweepScheduled = 0
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ -> throw LookupException("HTTP 429", isRateLimit = true) },
            freeTranslate = { WordEntry(word = "vivid", turkish = "canlı") },
            onScheduleDelayedSweep = { sweepScheduled++ }
        )

        val events = pipeline.lookupAndEnrich("vivid", autoSave = true).toList()
        val ready = events.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.FREE_ONLINE, ready.source)
        assertEquals(WordEntry.ENRICH_PENDING, ready.entry.enrichState)
        assertEquals(WordEntry.ENRICH_PENDING, repo.findByWord("vivid")?.enrichState)
        assertTrue(ready.enrichmentNote.orEmpty().contains("Gemini yoğun"))
        assertEquals(1, sweepScheduled)
    }

    /** P2-2: Slow Gemini sentence translation exceeding its sub-budget falls back to FreeTranslator. */
    @Test
    fun slowGeminiSentenceTimeoutFallsBackToFreeTranslator() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslateSentence = { _, _, _ ->
                kotlinx.coroutines.delay(5_000L)
                SentenceTranslation(original = "Hello", translation = "AI")
            },
            freeTranslateSentence = { s ->
                SentenceTranslation(original = s, translation = "Merhaba dünya")
            },
            popupTimeoutMs = 900L
        )

        val events = pipeline.translateSentence("Hello world").toList()
        val ready = events.filterIsInstance<SentenceLookupEvent.Ready>().single()
        assertEquals(LookupSource.FREE_ONLINE, ready.source)
        assertEquals("Merhaba dünya", ready.result.translation)
    }

    /** P2: forceRefresh without refreshWordId (autoSave=false) still locks the English word. */
    @Test
    fun forceRefreshWithoutRowIdStillPassesLockWordTrue() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        var capturedLock: Boolean? = null
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { w, _, _, _, lockWord ->
                capturedLock = lockWord
                WordEntry(word = w, turkish = "çöp kutusu")
            }
        )

        pipeline.lookupAndEnrich("bin", forceRefresh = true, autoSave = false, refreshWordId = null).toList()
        assertEquals(true, capturedLock)
    }

    /** S6: fillMissingFields returns offline dictionary result if online enrichment times out. */
    @Test
    fun fillMissingFieldsReturnsOfflineResultOnOnlineTimeout() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı", ipa = "/rɪˈzɪl.jənt/") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiEnrich = { p, _, _ ->
                kotlinx.coroutines.delay(10_000L)
                p.copy(level = "B2")
            },
            freeTranslate = {
                kotlinx.coroutines.delay(10_000L)
                WordEntry(word = "resilient", turkish = "uzun")
            },
            popupTimeoutMs = 300L
        )

        val result = pipeline.fillMissingFields(WordEntry(word = "resilient", turkish = ""))
        assertEquals("dayanıklı", result.turkish)
        assertEquals("/rɪˈzɪl.jənt/", result.phonetic)
    }

    /** T2: Importing backup over a freshly looked-up word adopts the backup's more advanced SRS progress. */
    @Test
    fun importWordsAdoptsMoreAdvancedProgressForExistingWord() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val existingId = dao.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                learned = false,
                srsInterval = 0,
                srsReps = 0,
                srsEase = 2.5,
                dueAt = 100L,
                lastReviewedAt = 0L,
                correctCount = 1,
                wrongCount = 2,
                lookupCount = 3,
                createdAt = 100L,
                updatedAt = 200L
            ).toEntity()
        )

        val backupEntry = WordEntry(
            word = "resilient",
            turkish = "dirençli",
            learned = true,
            suspended = true,
            srsInterval = 30,
            srsReps = 4,
            srsEase = 2.7,
            dueAt = 90_000L,
            lastReviewedAt = 5_000L,
            correctCount = 6,
            wrongCount = 1,
            lookupCount = 2,
            createdAt = 50L,
            updatedAt = 5_000L
        )
        val stats = repo.importWords(listOf(backupEntry))
        assertEquals(0, stats.added)
        assertEquals(1, stats.updated)

        val merged = repo.getById(existingId)!!
        assertEquals(100L, merged.createdAt) // Must preserve existing createdAt
        assertTrue(merged.learned)
        assertTrue(merged.suspended)
        assertEquals(30, merged.srsInterval)
        assertEquals(4, merged.srsReps)
        assertEquals(2.7, merged.srsEase, 0.001)
        assertEquals(90_000L, merged.dueAt)
        assertEquals(5_000L, merged.lastReviewedAt)
        assertEquals(6, merged.correctCount)
        assertEquals(2, merged.wrongCount)
        assertEquals(3, merged.lookupCount)
    }

    /** T2: When local word has newer review progress than backup, local progress is preserved. */
    @Test
    fun importWordsKeepsLocalProgressWhenLocalIsNewer() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val existingId = dao.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                learned = true,
                srsInterval = 40,
                srsReps = 5,
                srsEase = 2.8,
                dueAt = 100_000L,
                lastReviewedAt = 9_000L,
                correctCount = 10,
                wrongCount = 1,
                lookupCount = 4
            ).toEntity()
        )

        val olderBackup = WordEntry(
            word = "anchor",
            turkish = "dayanak",
            learned = false,
            srsInterval = 10,
            srsReps = 2,
            srsEase = 2.3,
            dueAt = 20_000L,
            lastReviewedAt = 5_000L,
            correctCount = 2,
            wrongCount = 5,
            lookupCount = 1
        )
        repo.importWords(listOf(olderBackup))

        val merged = repo.getById(existingId)!!
        assertTrue(merged.learned)
        assertEquals(40, merged.srsInterval)
        assertEquals(5, merged.srsReps)
        assertEquals(2.8, merged.srsEase, 0.001)
        assertEquals(100_000L, merged.dueAt)
        assertEquals(9_000L, merged.lastReviewedAt)
        assertEquals(10, merged.correctCount)
        assertEquals(1, merged.wrongCount)
        assertEquals(4, merged.lookupCount)
    }

    /** T4: Importing a v4 backup restores review logs once without duplicating on second import. */
    @Test
    fun importBackupRestoresReviewsWithoutDuplicatesOnReimport() = runTest {
        val words = listOf(WordEntry(word = "resilient", turkish = "dayanıklı"))
        val reviews = listOf(
            BackupReview(
                word = "resilient",
                reviewedAt = 1_000L,
                correct = true,
                kind = "review",
                grade = "GOOD",
                prevInterval = 3,
                ease = 2.6
            ),
            BackupReview(
                word = "Resilient",
                reviewedAt = 2_000L,
                correct = false,
                kind = "quiz",
                grade = "",
                prevInterval = 0,
                ease = 2.5
            )
        )
        val json = BackupManager.exportJson(words, reviews = reviews, now = 3_000L)
        val parsed = BackupManager.parseBackup(json, now = 3_000L)

        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))

        val firstImport = repo.importBackup(parsed)
        assertEquals(1, firstImport.added)
        assertEquals(2, firstImport.reviewsAdded)
        val stored = repo.getBackupReviewsOnce()
        assertEquals(2, stored.size)
        assertEquals("GOOD", stored[0].grade)
        assertEquals(3, stored[0].prevInterval)
        assertEquals(2.6, stored[0].ease, 0.001)
        assertEquals("quiz", stored[1].kind)

        val secondImport = repo.importBackup(parsed)
        assertEquals(0, secondImport.added)
        assertEquals(1, secondImport.updated)
        assertEquals(0, secondImport.reviewsAdded)
        assertEquals(2, repo.getBackupReviewsOnce().size)
    }

    /** Stage 3: Turkish query with multiple dictionary candidates emits Choices and writes nothing to DB. */
    @Test
    fun turkishQueryWithMultipleCandidatesEmitsChoicesWithoutWritingToDb() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pen = DictHit(word = "pen", turkish = "kalem", pos = "isim", viaTurkish = true)
        val pencil = DictHit(word = "pencil", turkish = "kurşun kalem, kalem", pos = "isim")
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> if (q == "kalem") pen else null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            turkishCandidates = { q -> if (q == "kalem") listOf(pen, pencil) else emptyList() }
        )

        val events = pipeline.lookupAndEnrich("kalem", autoSave = true).toList()
        val choices = events.filterIsInstance<LookupEvent.Choices>().single()
        assertEquals("kalem", choices.query)
        assertEquals(listOf("pen", "pencil"), choices.candidates.map { it.word })
        assertTrue("DB must remain empty until user chooses a candidate", repo.getAllWordsOnce().isEmpty())
    }

    /** P1-11: Rate-limited single-word lookup emits Choices when spell suggestions exist and fires onRateLimited. */
    @Test
    fun rateLimitedSingleWordEmitsSpellSuggestionsAndNotifiesHook() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        var rateLimitHits = 0
        val quality = DictHit(word = "quality", turkish = "kalite", pos = "isim")
        val pipelineWithSug = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            freeTranslate = {
                throw LookupException(
                    "Ücretsiz çeviri şu an yoğun. Biraz sonra tekrar dene veya Ayarlar'dan Gemini anahtarı ekle.",
                    isRateLimit = true
                )
            },
            spellSuggestions = { q -> if (q == "quailty") listOf(quality) else emptyList() },
            onRateLimited = { rateLimitHits++ }
        )

        val events1 = pipelineWithSug.lookupAndEnrich("quailty", autoSave = true).toList()
        val choices = events1.filterIsInstance<LookupEvent.Choices>().single()
        assertEquals(listOf("quality"), choices.candidates.map { it.word })
        assertEquals(1, rateLimitHits)

        // Reset cooldown before the second independent scenario in this test
        FreeServerCooldown.shared.clear()

        // Multi-word miss or no suggestions -> returns friendly 429 error instead of Choices
        val events2 = pipelineWithSug.lookupAndEnrich("two words", autoSave = true).toList()
        val err = events2.filterIsInstance<LookupEvent.Error>().single()
        assertTrue(err.message.contains("yoğun"))
        assertEquals(2, rateLimitHits)
    }

    /** P2-4: flushPendingReview saves an answered verdict before shutdown. */
    @Test
    fun dailySessionFlushPendingReviewPersistsVerdict() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        dao.insertWord(WordEntry(word = "anchor", turkish = "çapa", dueAt = 1_000L).toEntity())
        dao.insertWord(WordEntry(word = "brisk", turkish = "canlı", dueAt = 1_000L).toEntity())
        dao.insertWord(WordEntry(word = "calm", turkish = "sakin", dueAt = 1_000L).toEntity())
        dao.insertWord(WordEntry(word = "dense", turkish = "yoğun", dueAt = 1_000L).toEntity())
        val controller = com.snapword.app.ui.screens.DailySessionController(
            scope = this,
            repository = repo,
            config = { com.snapword.app.ui.screens.SessionConfig(size = 5, dailyNewLimit = 5, typingEnabled = false) },
            clock = { 2_000L },
            autoStart = true
        )
        testScheduler.advanceUntilIdle()
        val q = controller.state.value.question!!
        assertTrue("Expected choice question with 4 seeded words", q.kind.isChoice)
        val answeredId = q.entry.id
        controller.choose(q.correctOption)
        assertEquals(0L, repo.getById(answeredId)!!.lastReviewedAt)
        controller.flushPendingReview()
        testScheduler.advanceUntilIdle()
        val updated = repo.getById(answeredId)!!
        assertEquals(1, updated.correctCount)
        assertTrue(updated.lastReviewedAt > 0L)
    }
}
