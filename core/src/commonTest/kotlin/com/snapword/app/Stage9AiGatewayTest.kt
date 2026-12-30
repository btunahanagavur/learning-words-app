package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.AiGateway
import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.GatewayOutcome
import com.snapword.app.data.remote.HttpRequest
import com.snapword.app.data.remote.HttpResponse
import com.snapword.app.data.remote.HttpTransport
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.OpenSourceLicenses
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class Stage9AiGatewayTest {

    @Test
    fun ownApiKeyAlwaysBypassesProxyAndIdTokenProvider() = runBlocking<Unit> {
        var tokenCalled = false
        var proxyCalled = false
        var directCalled = false
        val direct = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                directCalled = true
                return HttpResponse(
                    200,
                    """{"candidates":[{"content":{"parts":[{"text":"{\"text\":\"I want to apply tomorrow.\",\"words\":[{\"tr\":\"başvurmak\",\"en\":\"apply\"}]}"}]}}]}"""
                )
            }
        }
        val proxy = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                proxyCalled = true
                return HttpResponse(500, "")
            }
        }
        val res = AiGateway.completeMixed(
            text = "I want to başvurmak tomorrow.",
            userApiKey = "user-own-key",
            model = "gemini-2.5-flash-lite",
            idTokenProvider = {
                tokenCalled = true
                "id-tok"
            },
            proxyBaseUrl = "https://proxy.vocabolt.example",
            directTransport = direct,
            proxyTransport = proxy
        )
        val ok = assertIs<GatewayOutcome.Ok<*>>(res)
        assertFalse(ok.viaProxy)
        assertTrue(directCalled)
        assertFalse(proxyCalled)
        assertFalse(tokenCalled)
    }

    @Test
    fun proxyRoutesMixedAndSentenceAndHandlesDailyLimitAndBusy() = runBlocking<Unit> {
        var nextResp = HttpResponse(200, """{"text":"I want to apply tomorrow.","words":[{"tr":"başvurmak","en":"apply"}]}""")
        var lastReq: HttpRequest? = null
        val proxy = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                lastReq = request
                return nextResp
            }
        }

        val mixedOk = AiGateway.completeMixed(
            text = "I want to başvurmak tomorrow.",
            userApiKey = "",
            model = "gemini-2.5-flash-lite",
            idTokenProvider = { "google-id-token" },
            proxyBaseUrl = "https://proxy.vocabolt.example",
            proxyTransport = proxy
        )
        assertTrue(assertIs<GatewayOutcome.Ok<*>>(mixedOk).viaProxy)
        assertEquals("Bearer google-id-token", lastReq?.headers?.get("Authorization"))
        assertTrue(lastReq?.body?.contains("\"task\":\"mixed\"") == true)

        nextResp = HttpResponse(200, """{"text":"Yarın başvurmak istiyorum."}""")
        val sentOk = AiGateway.translateSentence(
            sentence = "I want to apply tomorrow.",
            userApiKey = "",
            model = "gemini-2.5-flash-lite",
            idTokenProvider = { "google-id-token" },
            proxyBaseUrl = "https://proxy.vocabolt.example",
            proxyTransport = proxy
        )
        assertEquals("Yarın başvurmak istiyorum.", assertIs<GatewayOutcome.Ok<SentenceTranslation>>(sentOk).value.translation)

        nextResp = HttpResponse(429, """{"error":"daily_limit"}""")
        val limit = AiGateway.completeMixed(
            text = "I want to başvurmak",
            userApiKey = "",
            model = "gemini-2.5-flash-lite",
            idTokenProvider = { "google-id-token" },
            proxyBaseUrl = "https://proxy.vocabolt.example",
            proxyTransport = proxy
        )
        assertEquals(AiGateway.DAILY_LIMIT_MESSAGE, assertIs<GatewayOutcome.DailyLimit>(limit).message)

        nextResp = HttpResponse(503, """{"error":"busy"}""")
        assertIs<GatewayOutcome.Busy>(
            AiGateway.translateSentence(
                sentence = "Hello world",
                userApiKey = "",
                model = "gemini-2.5-flash-lite",
                idTokenProvider = { "google-id-token" },
                proxyBaseUrl = "https://proxy.vocabolt.example",
                proxyTransport = proxy
            )
        )

        nextResp = HttpResponse(200, """{"proxyEnabled":true,"mixedEnabled":false,"sentenceEnabled":true}""")
        val cfg = AiGateway.fetchConfig("https://proxy.vocabolt.example", proxyTransport = proxy)
        assertTrue(cfg.proxyEnabled)
        assertFalse(cfg.mixedEnabled)
        assertTrue(cfg.sentenceEnabled)
    }

    @Test
    fun mixedWriterBlocksSensitiveTextBeforeProxyAndFallsBackOnBusyAndDailyLimit() = runBlocking<Unit> {
        var proxyCalls = 0
        var nextCode = 429
        val fakeProxy = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                proxyCalls++
                return HttpResponse(nextCode, """{"error":"x"}""")
            }
        }
        val writer = MixedWriter(
            repository = WordRepository(EmptyStore()),
            offlineLookup = { null },
            turkishCandidates = { q -> listOf(DictHit(word = "apply", turkish = q, viaTurkish = true)) },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { false },
            aiProxyEnabled = { true },
            proxyUrlProvider = { "https://proxy.vocabolt.example" },
            idTokenProvider = { "tok" },
            proxyTransportProvider = { fakeProxy }
        )

        val sensitive = writer.complete("My password: 12345678 and I want to gitmek")
        assertIs<MixedResult.NeedsConsent>(sensitive)
        assertEquals(0, proxyCalls)

        val daily = writer.complete("I want to gitmek")
        assertEquals(AiGateway.DAILY_LIMIT_MESSAGE, assertIs<MixedResult.Failed>(daily).message)

        nextCode = 503
        val busy = writer.complete("I want to gitmek")
        assertIs<MixedResult.Suggestions>(busy)
    }

    @Test
    fun translationPipelineFallsThroughFromProxyDailyLimitToFreeTranslator() = runBlocking<Unit> {
        val pipeline = TranslationPipeline(
            repository = WordRepository(EmptyStore()),
            offlineLookup = { null },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            freeTranslateSentence = { s -> SentenceTranslation(s, "Ücretsiz çeviri") },
            proxySentenceTranslate = { GatewayOutcome.DailyLimit() }
        )
        val events = pipeline.translateSentence("This is a test sentence.").toList()
        val ready = assertIs<SentenceLookupEvent.Ready>(events.last())
        assertEquals("Ücretsiz çeviri", ready.result.translation)
        assertEquals(LookupSource.FREE_ONLINE, ready.source)
    }

    @Test
    fun proxyUrlValidationAndAllowedHostsAndLicensesCatalogAreIntact() {
        assertEquals(
            setOf("generativelanguage.googleapis.com", "api.mymemory.translated.net", "api.dictionaryapi.dev"),
            AllowedRemoteHosts.ALLOWED_HOSTS
        )
        assertEquals("proxy.vocabolt.example", AllowedRemoteHosts.validateProxyUrl("https://proxy.vocabolt.example/v1"))
        assertFailsWith<IllegalArgumentException> {
            AllowedRemoteHosts.validateProxyUrl("http://proxy.vocabolt.example")
        }
        assertFailsWith<IllegalArgumentException> {
            AllowedRemoteHosts.validateProxyUrl("https://user:pass@proxy.vocabolt.example")
        }
        val names = OpenSourceLicenses.items.map { it.name }.joinToString(" ")
        assertTrue("Wiktionary" in names)
        assertTrue("WikDict" in names)
        assertTrue("Tatoeba" in names)
        assertTrue("Figtree" in names)
    }

    private class EmptyStore : WordStore {
        private val flow = MutableStateFlow<List<WordEntry>>(emptyList())
        override fun observeAllWords(): Flow<List<WordEntry>> = flow
        override fun observeById(id: Long): Flow<WordEntry?> = flowOf(null)
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = flow
        override fun observeTotalCount(): Flow<Int> = flowOf(0)
        override fun observeLearnedCount(): Flow<Int> = flowOf(0)
        override fun observeDueCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = flow
        override fun observeHardest(): Flow<List<WordEntry>> = flow
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())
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
        override suspend fun insertWord(entry: WordEntry): Long = 1L
        override suspend fun upsertRestore(entry: WordEntry): Long = 1L
        override suspend fun updateWord(entry: WordEntry) = Unit
        override suspend fun deleteWordById(id: Long) = Unit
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
