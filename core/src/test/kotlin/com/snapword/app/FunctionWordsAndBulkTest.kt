package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.FunctionWords
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FunctionWordsAndBulkTest {

    @Test fun functionWordsDetectedCorrectly() {
        assertTrue(FunctionWords.count >= 100)
        listOf("the", "THE", "of", "or", "and", "in", "to", "with", "is", "that").forEach {
            assertTrue("Expected function word: $it", FunctionWords.shouldSkipAutoSave(it))
        }
        listOf("resilient", "run", "give up", "quality", "in order to").forEach {
            assertFalse("Expected non-function query: $it", FunctionWords.shouldSkipAutoSave(it))
        }
    }

    @Test fun unseenFunctionWordSkipsAutoSaveButSavedOneStaysSaved() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "tanımlık", pos = "art") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { false }
        )

        val events1 = pipeline.lookupAndEnrich("the", autoSave = true).toList()
        val ready1 = events1.filterIsInstance<LookupEvent.Ready>().last()
        assertTrue(ready1.skippedAutoSave)
        assertNull(ready1.upsertResult)
        assertNull(repo.findByWord("the"))

        // If user manually saves it later, subsequent lookups return SAVED normally.
        repo.upsertWord(ready1.entry)
        val events2 = pipeline.lookupAndEnrich("the", autoSave = true).toList()
        val ready2 = events2.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.SAVED, ready2.source)
        assertFalse(ready2.skippedAutoSave)
    }

    @Test fun bulkOperationsAndUndoPreserveConcurrentTextEdits() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val id1 = store.insertWord(WordEntry(word = "vivid", turkish = "canlı", note = "eski not", dueAt = 100L))
        val id2 = store.insertWord(WordEntry(word = "sturdy", turkish = "sağlam", suspended = true, lastReviewedAt = 0L))

        val prevLearned = repo.markWordsLearned(listOf(id1))
        assertTrue(repo.getById(id1)!!.learned)

        // Simulate concurrent text edit before undo
        val edited = repo.getById(id1)!!.copy(note = "yeni not", turkish = "çok canlı")
        repo.updateWordContent(edited)

        repo.restoreReviewStates(prevLearned)
        val restored = repo.getById(id1)!!
        assertFalse(restored.learned)
        assertEquals("yeni not", restored.note)
        assertEquals("çok canlı", restored.turkish)

        val prevPaused = repo.requeuePausedUnseen()
        assertEquals(listOf(id2), prevPaused.map { it.id })
        assertFalse(repo.getById(id2)!!.suspended)

        val prevTags = repo.addTagToWords(listOf(id1, id2), "B2")
        assertEquals(2, prevTags.size)
        repo.restoreTags(prevTags)
        assertEquals("", repo.getById(id1)!!.tags)

        val deleted = repo.deleteWords(listOf(id2))
        assertEquals(1, deleted.size)
        assertNull(repo.getById(id2))
        assertEquals(1, repo.restoreDeletedWords(deleted))
        assertNotNull(repo.getById(id2))

        // Restore review state skips a word reviewed in the meantime
        val prevReviewed = repo.requeueWords(listOf(id1))
        val afterReq = repo.getById(id1)!!
        store.updateWord(afterReq.copy(lastReviewedAt = afterReq.lastReviewedAt + 5_000L, srsInterval = 3, learned = false))
        assertEquals(0, repo.restoreReviewStates(prevReviewed))
        assertEquals(3, repo.getById(id1)!!.srsInterval)

        // Restore deleted skips a word that was re-added in the meantime without throwing
        val id3 = store.insertWord(WordEntry(word = "candid", turkish = "açık sözlü", dueAt = 100L))
        val deletedTwo = repo.deleteWords(listOf(id2, id3))
        store.insertWord(WordEntry(word = "sturdy", turkish = "yeniden eklendi", dueAt = 200L))
        assertEquals(1, repo.restoreDeletedWords(deletedTwo))
        assertNotNull(repo.getById(id3))
        assertEquals("yeniden eklendi", repo.findByWord("sturdy")?.turkish)
    }

    @Test fun dailySessionControllerStartSelectedRequeuesAndRunsOnlySelected() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val id1 = store.insertWord(WordEntry(word = "alpha", turkish = "alfa", suspended = true, dueAt = Long.MAX_VALUE))
        store.insertWord(WordEntry(word = "beta", turkish = "beta", dueAt = 100L))
        store.insertWord(WordEntry(word = "gamma", turkish = "gama", dueAt = 100L))
        store.insertWord(WordEntry(word = "delta", turkish = "delta", dueAt = 100L))

        val controller = DailySessionController(
            scope = this,
            repository = repo,
            config = { SessionConfig(size = 12, dailyNewLimit = 0, typingEnabled = false) },
            autoStart = false
        )
        controller.startSelected(setOf(id1))
        val settled = kotlinx.coroutines.withTimeout(5_000L) {
            controller.state.first { !it.loading }
        }

        assertTrue(settled.customSelection)
        assertEquals(1, settled.planned)
        assertEquals("alpha", settled.question?.entry?.word)
        assertFalse(repo.getById(id1)!!.suspended)
    }

    private class FakeWordStore : WordStore {
        private val items = MutableStateFlow<List<WordEntry>>(emptyList())
        private val reviews = mutableListOf<ReviewRecord>()
        private var nextId = 1L

        override fun observeAllWords(): Flow<List<WordEntry>> = items
        override fun observeById(id: Long): Flow<WordEntry?> = items.map { list -> list.firstOrNull { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = items
        override fun observeTotalCount(): Flow<Int> = items.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = items.map { list -> list.count { it.learned } }
        override fun observeDueCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now } }
        override fun observeDueReviewCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now && it.lastReviewedAt > 0L } }
        override fun observeUnseenCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now && it.lastReviewedAt == 0L } }
        override fun observeIntroducedSince(since: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = items
        override fun observeHardest(): Flow<List<WordEntry>> = items
        override fun observeNonEmptyTags(): Flow<List<String>> = items.map { list -> list.map { it.tags }.filter { it.isNotBlank() } }
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = MutableStateFlow(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = MutableStateFlow(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? = items.value.firstOrNull { it.word.lowercase() == wordLower }
        override suspend fun getById(id: Long): WordEntry? = items.value.firstOrNull { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = items.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = items.value.filter { !it.suspended && it.dueAt <= now }
        override suspend fun getDueCountOnce(now: Long): Int = items.value.count { !it.suspended && it.dueAt <= now }
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = items.value.firstOrNull { it.id != excludeId }
        override suspend fun getAnyRandomWord(): WordEntry? = items.value.firstOrNull()
        override suspend fun insertWord(entry: WordEntry): Long {
            val id = nextId++
            items.value = items.value + entry.copy(id = id)
            return id
        }
        override suspend fun upsertRestore(entry: WordEntry): Long {
            val id = if (entry.id > 0L) entry.id else nextId++
            items.value = items.value.filterNot { it.id == id } + entry.copy(id = id)
            return id
        }
        override suspend fun updateWord(entry: WordEntry) {
            items.value = items.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteWordById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = reviews.toList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long {
            reviews.add(review)
            return reviews.size.toLong()
        }
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
