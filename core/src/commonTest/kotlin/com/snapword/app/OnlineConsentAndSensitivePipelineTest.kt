package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.popup.LookupController
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.EnrichStepOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnlineConsentAndSensitivePipelineTest {

    @Test
    fun sensitiveLookupNeedsConsentBeforeOnlineCall() = runBlocking {
        var aiCalls = 0
        var freeCalls = 0
        val pipeline = TranslationPipeline(
            repository = WordRepository(MemoryStore()),
            offlineLookup = { null },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            aiTranslate = { w, _, _, _, _ ->
                aiCalls++
                WordEntry(word = w, turkish = "ok")
            },
            freeTranslate = { w ->
                freeCalls++
                WordEntry(word = w, turkish = "ok")
            },
            freeServerCooldown = FreeServerCooldown()
        )

        val blocked = pipeline.lookupAndEnrich("user@example.com", autoSave = false).toList()
        val consent = blocked.filterIsInstance<LookupEvent.NeedsConsent>().single()
        assertEquals(SensitiveText.Kind.EMAIL, consent.kind)
        assertEquals(0, aiCalls)
        assertEquals(0, freeCalls)

        val confirmed = pipeline.lookupAndEnrich("user@example.com", autoSave = false, userConfirmed = true).toList()
        assertEquals(1, confirmed.filterIsInstance<LookupEvent.Ready>().size)
        assertEquals(1, aiCalls)
    }

    @Test
    fun sensitiveContextSentenceIsStrippedAndNeverSentOnline() = runBlocking {
        var capturedContext = "UNSET"
        val store = MemoryStore()
        val pipeline = TranslationPipeline(
            repository = WordRepository(store),
            offlineLookup = { null },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            aiTranslate = { w, ctx, _, _, _ ->
                capturedContext = ctx
                WordEntry(word = w, turkish = "dayanıklı")
            },
            freeServerCooldown = FreeServerCooldown()
        )

        pipeline.lookupAndEnrich(
            rawText = "resilient",
            autoSave = true,
            contextSentence = "Send card 4111 1111 1111 1111 to user@example.com"
        ).toList()

        assertEquals("", capturedContext)
        assertEquals("", store.getAllWordsOnce().single().contextSentence)
    }

    @Test
    fun sensitiveSentenceNeedsConsentAndOfflineDisabledNeverCallsNetwork() = runBlocking {
        var onlineCalls = 0
        val pipelineOnline = TranslationPipeline(
            repository = WordRepository(MemoryStore()),
            offlineLookup = { null },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            aiTranslateSentence = { s, _, _ ->
                onlineCalls++
                SentenceTranslation(s, "ok")
            },
            freeServerCooldown = FreeServerCooldown()
        )
        val events = pipelineOnline.translateSentence("My card is 4111 1111 1111 1111").toList()
        assertEquals(SensitiveText.Kind.CARD, events.filterIsInstance<SentenceLookupEvent.NeedsConsent>().single().kind)
        assertEquals(0, onlineCalls)

        val pipelineOffline = TranslationPipeline(
            repository = WordRepository(MemoryStore()),
            offlineLookup = { q -> if (q == "anchor") DictHit(word = "anchor", turkish = "çapa") else null },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { false },
            aiTranslate = { _, _, _, _, _ -> onlineCalls++; error("should not call") },
            freeTranslate = { onlineCalls++; error("should not call") },
            aiTranslateSentence = { _, _, _ -> onlineCalls++; error("should not call") },
            freeTranslateSentence = { onlineCalls++; error("should not call") },
            freeServerCooldown = FreeServerCooldown()
        )
        val hit = pipelineOffline.lookupAndEnrich("anchor", autoSave = true).toList()
            .filterIsInstance<LookupEvent.Ready>().single()
        assertEquals(LookupSource.OFFLINE_DICT, hit.source)
        assertEquals(0, onlineCalls)
    }

    @Test
    fun enrichExecutorSkipsSensitiveRowsWithoutNetworkCall() = runBlocking {
        val store = MemoryStore()
        val id = store.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                contextSentence = "şifre: supersecret",
                enrichState = WordEntry.ENRICH_PENDING
            )
        )
        val row = store.getById(id)!!
        var networkCalls = 0
        val outcome = EnrichExecutor.enrichRow(
            row = row,
            repo = WordRepository(store),
            apiKey = "test-key",
            model = "gemini-3.5-flash-lite",
            aiTranslate = { _, _, _, _, _ -> networkCalls++; error("must not call") },
            freeTranslate = { networkCalls++; error("must not call") }
        )
        assertEquals(EnrichStepOutcome.DONE, outcome)
        assertEquals(0, networkCalls)
        assertEquals(WordEntry.ENRICH_DONE, store.getById(id)?.enrichState)
    }

    @Test
    fun lookupControllerCapsInputAndDisablesAutoSaveForUntrustedIntents() = runBlocking {
        val store = MemoryStore()
        val repo = WordRepository(store)
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "anchor", turkish = "çapa") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { false },
            freeServerCooldown = FreeServerCooldown()
        )
        val scope = CoroutineScope(SupervisorJob())
        try {
            val controller = LookupController(
                scope = scope,
                repository = repo,
                pipeline = pipeline,
                autoSaveProvider = { true }
            )
            val huge = "x".repeat(LookupController.MAX_INPUT_CHARS + 500)
            controller.startWithText(huge, allowAutoSave = false)
            assertEquals(LookupController.MAX_INPUT_CHARS, controller.state.value.rawInput.length)
            assertTrue(store.getAllWordsOnce().isEmpty())
            assertNull(controller.state.value.lastUpsert)
        } finally {
            scope.cancel()
        }
    }

    private class MemoryStore : WordStore {
        private val items = MutableStateFlow<List<WordEntry>>(emptyList())
        private var nextId = 1L
        override fun observeAllWords(): Flow<List<WordEntry>> = items
        override fun observeById(id: Long): Flow<WordEntry?> = items.map { list -> list.firstOrNull { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = items
        override fun observeTotalCount(): Flow<Int> = items.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = MutableStateFlow(0)
        override fun observeDueCount(now: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = items
        override fun observeHardest(): Flow<List<WordEntry>> = items
        override fun observeNonEmptyTags(): Flow<List<String>> = MutableStateFlow(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = MutableStateFlow(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = MutableStateFlow(emptyList())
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
            val id = nextId++
            items.value = items.value + entry.copy(id = id)
            return id
        }
        override suspend fun upsertRestore(entry: WordEntry): Long = insertWord(entry)
        override suspend fun updateWord(entry: WordEntry) {
            items.value = items.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteWordById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = emptyList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long = 1L
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
