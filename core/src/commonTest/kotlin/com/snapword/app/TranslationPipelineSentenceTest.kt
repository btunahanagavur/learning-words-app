package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class TranslationPipelineSentenceTest {

    @Test fun rateLimitedFreeServerFallsBackToGlossaryAndSetsSharedCooldown() = runBlocking {
        var now = 1_000_000L
        val cooldown = FreeServerCooldown(clock = { now })
        var serverCalls = 0
        val fakeDict = mapOf(
            "resilient" to DictHit(word = "resilient", turkish = "dayanıklı"),
            "systems" to DictHit(word = "systems", turkish = "sistemler"),
            "adapt" to DictHit(word = "adapt", turkish = "uyum sağlamak")
        )
        val pipeline = TranslationPipeline(
            repository = WordRepository(DummyWordStore()),
            offlineLookup = { q -> fakeDict[q.lowercase()] },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            freeTranslateSentence = {
                serverCalls++
                throw LookupException("HTTP 429", isRateLimit = true)
            },
            freeServerCooldown = cooldown
        )

        val startMs = com.snapword.app.platform.nowMillis()
        val firstEvents = pipeline.translateSentence("The resilient systems of nature adapt").toList()
        val elapsedMs = com.snapword.app.platform.nowMillis() - startMs
        val glossary1 = firstEvents.filterIsInstance<SentenceLookupEvent.Glossary>().single()

        assertTrue(elapsedMs < 1_000L, "Glossary fallback must return in <1s, took ${elapsedMs}ms")
        assertEquals(listOf("resilient", "systems", "adapt"), glossary1.words.map { it.word })
        assertTrue(cooldown.isActive())
        assertEquals(1, serverCalls)

        // Second call within 10-minute cooldown must NOT hit the free server again
        now += 60_000L
        val secondEvents = pipeline.translateSentence("The resilient systems adapt").toList()
        val glossary2 = secondEvents.filterIsInstance<SentenceLookupEvent.Glossary>().single()
        assertEquals(listOf("resilient", "systems", "adapt"), glossary2.words.map { it.word })
        assertEquals(1, serverCalls, "Server must be skipped during active cooldown")
    }

    @Test fun sentenceCacheServesRepeatedSentenceWithoutNetworkCall() = runBlocking {
        var serverCalls = 0
        val pipeline = TranslationPipeline(
            repository = WordRepository(DummyWordStore()),
            offlineLookup = { null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            freeTranslateSentence = { s ->
                serverCalls++
                SentenceTranslation(original = s, translation = "Türkçe karşılık")
            },
            freeServerCooldown = FreeServerCooldown()
        )

        val first = pipeline.translateSentence("Keep learning every day").toList()
            .filterIsInstance<SentenceLookupEvent.Ready>().single()
        val second = pipeline.translateSentence("keep learning every day").toList()
            .filterIsInstance<SentenceLookupEvent.Ready>().single()

        assertEquals(1, serverCalls)
        assertEquals(LookupSource.FREE_ONLINE, first.source)
        assertEquals("Türkçe karşılık", second.result.translation)
    }

    @Test fun offlineHitWithoutApiKeyMarksDoneImmediately() = runBlocking {
        val store = DummyWordStore()
        val repo = WordRepository(store)
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "içermek") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            freeTranslate = { throw AssertionError("Must not call FreeTranslator for offline hit with meaning") },
            freeServerCooldown = FreeServerCooldown()
        )

        val events = pipeline.lookupAndEnrich("involve", autoSave = true).toList()
        val ready = events.filterIsInstance<LookupEvent.Ready>().single()
        assertFalse(ready.isEnriching)
        assertEquals(WordEntry.ENRICH_DONE, ready.entry.enrichState)
    }

    private class DummyWordStore : WordStore {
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
