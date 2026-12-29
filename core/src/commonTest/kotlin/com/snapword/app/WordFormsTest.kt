package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordForms
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WordFormsTest {

    @Test
    fun generatesExpectedDictionaryAndSpellingCandidates() {
        val dict = setOf(
            "involve", "hate", "sing", "oxidize", "cell membrane", "amino acid",
            "black hole", "cell", "sulfate", "clothe", "gape", "tumour", "tumor",
            "big", "large", "carry", "study"
        )
        fun hit(w: String): String? = WordForms.candidates(w).firstOrNull { it in dict }

        val expected = mapOf(
            "involves" to "involve",
            "hated" to "hate",
            "singing" to "sing",
            "oxidised" to "oxidize",
            "cell membranes" to "cell membrane",
            "amino acids" to "amino acid",
            "black holes" to "black hole",
            "cell's" to "cell",
            "sulphate" to "sulfate",
            "clothed" to "clothe",
            "gaping" to "gape",
            "tumours" to "tumour",
            "bigger" to "big",
            "larger" to "large",
            "carried" to "carry",
            "studies" to "study"
        )
        for ((form, lemma) in expected) {
            assertEquals(lemma, hit(form), "Expected '$form' -> '$lemma'")
        }
    }

    @Test
    fun skipsProperNameShortRoots() {
        val shortRoots = setOf("con", "for", "web", "olive")
        for (name in listOf("conner", "forrest", "webber", "oliver")) {
            val matched = WordForms.candidates(name).firstOrNull { it in shortRoots }
            assertNull(matched, "Proper name '$name' must not match '$matched'")
        }
    }

    @Test
    fun wordRepositoryFindByWordOrFormMatchesSavedRoots() = runBlocking {
        val store = FormMemoryStore()
        store.insertWord(WordEntry(word = "involve", turkish = "içermek"))
        store.insertWord(WordEntry(word = "cell membrane", turkish = "hücre zarı"))
        store.insertWord(WordEntry(word = "cell", turkish = "hücre"))
        val repo = WordRepository(store)

        assertEquals("involve", repo.findByWordOrForm("involves")?.word)
        assertEquals("cell membrane", repo.findByWordOrForm("cell membranes")?.word)
        assertEquals("cell", repo.findByWordOrForm("CELL'S")?.word)
        assertNull(repo.findByWordOrForm("conner"))
    }

    private class FormMemoryStore : WordStore {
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
