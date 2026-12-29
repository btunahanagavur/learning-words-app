package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupSecurityTest {

    @Test
    fun malformedJsonDoesNotMutateRepository() = runBlocking {
        val store = InMemoryWordStore()
        store.insertWord(WordEntry(word = "anchor", turkish = "çapa"))
        val repo = WordRepository(store)

        assertFailsWith<Exception> {
            val parsed = BackupManager.parseBackup("{not valid json")
            repo.importBackup(parsed)
        }
        val words = repo.getAllWordsOnce()
        assertEquals(1, words.size)
        assertEquals("anchor", words.single().word)
    }

    @Test
    fun rejectsBackupExceedingMaxWords() {
        val sb = StringBuilder(2_000_000)
        sb.append("""{"version":5,"words":[""")
        for (i in 0..BackupManager.MAX_BACKUP_WORDS) {
            if (i > 0) sb.append(',')
            sb.append("""{"word":"w$i","turkish":"t$i"}""")
        }
        sb.append("]}")
        assertFailsWith<IllegalArgumentException> {
            BackupManager.parseBackup(sb.toString())
        }
    }

    @Test
    fun truncatesOversizedFieldsAndCountsThem() {
        val longWord = "a".repeat(BackupManager.MAX_WORD_LEN + 30)
        val longMeaning = "b".repeat(BackupManager.MAX_MEANING_LEN + 40)
        val longExample = "c".repeat(BackupManager.MAX_EXAMPLE_LEN + 50)
        val longNote = "d".repeat(BackupManager.MAX_NOTE_LEN + 60)
        val json = """
            {"version":5,"words":[
              {"word":"$longWord","turkish":"$longMeaning","exampleEn":"$longExample","note":"$longNote"}
            ]}
        """.trimIndent()
        val parsed = BackupManager.parseBackup(json)
        val w = parsed.words.single()
        assertEquals(BackupManager.MAX_WORD_LEN, w.word.length)
        assertEquals(BackupManager.MAX_MEANING_LEN, w.turkish.length)
        assertEquals(BackupManager.MAX_EXAMPLE_LEN, w.exampleEn.length)
        assertEquals(BackupManager.MAX_NOTE_LEN, w.note.length)
        assertTrue(parsed.truncatedFieldCount >= 4)
    }

    @Test
    fun csvPreventsFormulaAndUnescapesOnImportAndAnkiEscapesHtml() {
        val entry = WordEntry(
            word = "=1+1",
            turkish = "<script>&\"test\"",
            exampleEn = "Use <b>bold</b> & check",
            note = "+SUM(A1:A2)"
        )
        val csv = BackupManager.exportCsv(listOf(entry))
        assertTrue(csv.contains("'=1+1"), "CSV must prefix leading '=' with single quote: $csv")
        assertTrue(csv.contains("'+SUM(A1:A2)"))

        val lines = PackTextParser.parse("'=1+1,meaning")
        assertEquals("=1+1", lines.single().word)

        val tsv = BackupManager.exportAnkiTsv(listOf(entry))
        assertFalse(tsv.contains("<script>"))
        assertTrue(tsv.contains("&lt;script&gt;&amp;"))
        assertTrue(tsv.contains("&lt;b&gt;bold&lt;/b&gt; &amp; check"))
    }

    private class InMemoryWordStore : WordStore {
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
