package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.HttpRequest
import com.snapword.app.data.remote.HttpResponse
import com.snapword.app.data.remote.HttpTransport
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.domain.MixedText
import com.snapword.app.domain.MixedWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Stage6MixedWriterTest {

    @Test
    fun mixedTextSkipsMidSentenceProperNounsAndIgnoresBareDotlessI() = runBlocking {
        val enWords = setOf("i", "want", "to", "visit", "today", "because", "it", "is", "nice")
        val trDict = setOf("yarın", "başvurmak", "güzel", "kalem", "yazin")
        val sentence = "I want to visit Istanbul yarın because it is güzel and yazin with şapka and xı."

        val found = MixedText.turkishWords(
            text = sentence,
            isEnglish = { it in enWords },
            isTurkish = { it in trDict }
        )
        assertEquals(listOf("yarın", "güzel", "yazin", "şapka"), found)
    }

    @Test
    fun mixedTextDetectsSentenceStartTurkishWord() = runBlocking {
        val found = MixedText.turkishWords(
            text = "Yarın I will apply.",
            isEnglish = { it in setOf("i", "will", "apply") },
            isTurkish = { it == "yarın" }
        )
        assertEquals(listOf("Yarın"), found)
    }

    @Test
    fun parseMixedResultRejectsBlankAndOver3xLength() {
        val blankErr = runCatching {
            GeminiTranslator.parseMixedResult("""{"text":"   ","words":[]}""", "short text")
        }.exceptionOrNull()
        assertTrue(blankErr != null)

        val longText = "a".repeat(31)
        val tooLongErr = runCatching {
            GeminiTranslator.parseMixedResult("""{"text":"$longText","words":[]}""", "0123456789")
        }.exceptionOrNull()
        assertTrue(tooLongErr != null)

        val ok = GeminiTranslator.parseMixedResult(
            """{"text":"I want to apply tomorrow.","words":[{"tr":"başvurmak","en":"apply"}]}""",
            "I want to başvurmak tomorrow."
        )
        assertEquals("I want to apply tomorrow.", ok.text)
        assertEquals(listOf(MixedWord("başvurmak", "apply")), ok.words)
    }

    @Test
    fun writerEnforces400CharLimitAndSensitiveDataGateAndOfflineFallback() = runBlocking {
        val store = InMemoryMixedWordStore()
        val repo = com.snapword.app.data.repository.WordRepository(store)
        var calls = 0
        val writer = MixedWriter(
            repository = repo,
            offlineLookup = { q ->
                when (q.lowercase()) {
                    "i", "want", "to", "tomorrow" -> DictHit(q, "", "", q, "", "", "", "")
                    "apply" -> DictHit("apply", "/əˈplaɪ/", "fiil", "başvurmak", "Apply now.", "Şimdi başvur.", "", "")
                    else -> null
                }
            },
            turkishCandidates = { q ->
                if (q == "başvurmak") listOf(DictHit("apply", "", "fiil", "başvurmak", "", "", "", ""))
                else emptyList()
            },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { true },
            transportProvider = {
                object : HttpTransport {
                    override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                        calls++
                        val body = """{"candidates":[{"content":{"parts":[{"text":"{\"text\":\"I want to apply tomorrow.\",\"words\":[{\"tr\":\"başvurmak\",\"en\":\"apply\"},{\"tr\":\"ve\",\"en\":\"and\"}]}"}]}}]}"""
                        return HttpResponse(200, body)
                    }
                }
            }
        )

        // > 400 chars fails locally without network call
        val tooLong = writer.complete("a".repeat(401))
        assertTrue(tooLong is MixedResult.Failed)
        assertEquals(0, calls)

        // Sensitive text triggers NeedsConsent without calling API
        val sensitive = writer.complete("My key is AIzaSyABCDEF1234567890123456789012345")
        assertTrue(sensitive is MixedResult.NeedsConsent)
        assertEquals(0, calls)

        // Offline fallback when online disabled
        val offlineWriter = MixedWriter(
            repository = repo,
            offlineLookup = { q -> if (q.lowercase() in setOf("i", "want", "to")) DictHit(q, "", "", q, "", "", "", "") else null },
            turkishCandidates = { q ->
                if (q == "başvurmak") listOf(DictHit("apply", "", "fiil", "başvurmak", "", "", "", "")) else emptyList()
            },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { false }
        )
        val offline = offlineWriter.complete("I want to başvurmak")
        assertTrue(offline is MixedResult.Suggestions)
        assertEquals("apply", offline.byWord["başvurmak"]?.first()?.word)

        // Existing word is not overwritten, function word "and" is skipped, undo deletes only newly created
        repo.upsertWord(WordEntry(word = "remember", turkish = "hatırlamak özel not", note = "keep-me"))
        val existingBefore = repo.findByWord("remember")!!
        val queuedExisting = writer.queueWords(
            listOf(MixedWord("hatırlamak", "remember"), MixedWord("başvurmak", "apply"), MixedWord("ve", "and")),
            "Please remember to apply."
        )
        assertEquals(2, queuedExisting.size)
        val rem = queuedExisting.first { it.word == "remember" }
        val app = queuedExisting.first { it.word == "apply" }
        assertFalse(rem.newlyCreated)
        assertTrue(app.newlyCreated)
        assertEquals(existingBefore.turkish, repo.findByWord("remember")?.turkish)
        assertEquals("yazarken", repo.findByWord("apply")?.tags)
        assertTrue(store.lookupEvents.all { it.source == LookupEventRecord.SOURCE_WRITE })

        val removed = writer.undoQueuedWords(queuedExisting)
        assertEquals(1, removed)
        assertTrue(repo.findByWord("remember") != null)
        assertEquals(null, repo.findByWord("apply"))

        // autoSave=false does not auto-queue
        val manualWriter = MixedWriter(
            repository = repo,
            offlineLookup = { null },
            turkishCandidates = { emptyList() },
            apiKeyProvider = { "test-key" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { false },
            transportProvider = {
                object : HttpTransport {
                    override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                        calls++
                        val body = """{"candidates":[{"content":{"parts":[{"text":"{\"text\":\"I want to apply tomorrow.\",\"words\":[{\"tr\":\"başvurmak\",\"en\":\"apply\"}]}"}]}}]}"""
                        return HttpResponse(200, body)
                    }
                }
            }
        )
        val doneManual = manualWriter.complete("I want to başvurmak tomorrow.") as MixedResult.Done
        assertTrue(doneManual.queued.isEmpty())
        assertEquals(null, repo.findByWord("apply"))
        assertEquals(1, calls)
    }

    private class InMemoryMixedWordStore : WordStore {
        private val words = MutableStateFlow<List<WordEntry>>(emptyList())
        private var nextId = 1L
        val lookupEvents = mutableListOf<LookupEventRecord>()

        override fun observeAllWords(): Flow<List<WordEntry>> = words
        override fun observeById(id: Long): Flow<WordEntry?> = words.map { l -> l.find { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = words
        override fun observeTotalCount(): Flow<Int> = words.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = words.map { l -> l.count { it.learned } }
        override fun observeDueCount(now: Long): Flow<Int> = words.map { 0 }
        override fun observeDueReviewCount(now: Long): Flow<Int> = words.map { 0 }
        override fun observeUnseenCount(now: Long): Flow<Int> = words.map { 0 }
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeHardest(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? =
            words.value.find { SearchFold.normalizeKey(it.word) == wordLower }
        override suspend fun getById(id: Long): WordEntry? = words.value.find { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = words.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = emptyList()
        override suspend fun getDueCountOnce(now: Long): Int = 0
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
        override suspend fun getAnyRandomWord(): WordEntry? = null
        override suspend fun insertWord(entry: WordEntry): Long {
            val id = nextId++
            words.value = words.value + entry.copy(id = id)
            return id
        }
        override suspend fun upsertRestore(entry: WordEntry): Long = insertWord(entry)
        override suspend fun updateWord(entry: WordEntry) {
            words.value = words.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteWordById(id: Long) {
            words.value = words.value.filterNot { it.id == id }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = emptyList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long = 0L
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun insertLookupEvent(event: LookupEventRecord): Long {
            lookupEvents.add(event)
            return lookupEvents.size.toLong()
        }
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
