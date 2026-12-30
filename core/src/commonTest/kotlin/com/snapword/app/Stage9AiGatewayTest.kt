package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.AiGateway
import com.snapword.app.data.remote.AiProxyConfigCache
import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.GatewayOutcome
import com.snapword.app.data.remote.HttpRequest
import com.snapword.app.data.remote.HttpResponse
import com.snapword.app.data.remote.HttpTransport
import com.snapword.app.data.remote.RemoteFeatureConfig
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.OpenSourceLicenses
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.sync.OAuthHelper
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

    @Test
    fun configCacheRespectsTtlAndDisabledEmptyUrl() = runBlocking<Unit> {
        var now = 1_000L
        var calls = 0
        val cache = AiProxyConfigCache(
            ttlMs = 60_000L,
            clock = { now },
            fetcher = {
                calls++
                RemoteFeatureConfig(proxyEnabled = true, mixedEnabled = calls == 1, sentenceEnabled = true)
            }
        )
        val empty = cache.get("   ")
        assertFalse(empty.proxyEnabled)
        assertFalse(empty.mixedEnabled)
        assertFalse(empty.sentenceEnabled)
        assertEquals(0, calls)

        assertTrue(cache.isMixedAllowed("https://proxy.vocabolt.example"))
        assertEquals(1, calls)
        now += 30_000L
        assertTrue(cache.isMixedAllowed("https://proxy.vocabolt.example/"))
        assertEquals(1, calls)

        now += 40_000L
        assertFalse(cache.isMixedAllowed("https://proxy.vocabolt.example"))
        assertEquals(2, calls)

        cache.invalidate()
        cache.isSentenceAllowed("https://proxy.vocabolt.example")
        assertEquals(3, calls)
    }

    @Test
    fun mixedWriterHonorsRemoteKillSwitchAndOwnKeyBypass() = runBlocking<Unit> {
        var proxyCalls = 0
        var tokenCalls = 0
        var directCalls = 0
        val fakeProxy = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                proxyCalls++
                return HttpResponse(200, """{"text":"I want to go.","words":[{"tr":"gitmek","en":"go"}]}""")
            }
        }
        val fakeDirect = object : HttpTransport {
            override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                directCalls++
                return HttpResponse(
                    200,
                    """{"candidates":[{"content":{"parts":[{"text":"{\"text\":\"I want to go.\",\"words\":[{\"tr\":\"gitmek\",\"en\":\"go\"}]}"}]}}]}"""
                )
            }
        }

        val disabledWriter = MixedWriter(
            repository = WordRepository(EmptyStore()),
            offlineLookup = { null },
            turkishCandidates = { q -> listOf(DictHit(word = "go", turkish = q, viaTurkish = true)) },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { false },
            aiProxyEnabled = { true },
            proxyUrlProvider = { "https://proxy.vocabolt.example" },
            idTokenProvider = {
                tokenCalls++
                "tok"
            },
            proxyTransportProvider = { fakeProxy },
            remoteConfigProvider = { RemoteFeatureConfig(proxyEnabled = true, mixedEnabled = false, sentenceEnabled = true) }
        )
        assertIs<MixedResult.Suggestions>(disabledWriter.complete("I want to gitmek"))
        assertEquals(0, proxyCalls)
        assertEquals(0, tokenCalls)

        val proxyOffWriter = MixedWriter(
            repository = WordRepository(EmptyStore()),
            offlineLookup = { null },
            turkishCandidates = { q -> listOf(DictHit(word = "go", turkish = q, viaTurkish = true)) },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { false },
            aiProxyEnabled = { true },
            proxyUrlProvider = { "https://proxy.vocabolt.example" },
            idTokenProvider = {
                tokenCalls++
                "tok"
            },
            proxyTransportProvider = { fakeProxy },
            remoteConfigProvider = { RemoteFeatureConfig(proxyEnabled = false, mixedEnabled = true, sentenceEnabled = true) }
        )
        assertIs<MixedResult.Suggestions>(proxyOffWriter.complete("I want to gitmek"))
        assertEquals(0, proxyCalls)
        assertEquals(0, tokenCalls)

        val ownKeyWriter = MixedWriter(
            repository = WordRepository(EmptyStore()),
            offlineLookup = { null },
            turkishCandidates = { emptyList() },
            apiKeyProvider = { "own-gemini-key" },
            modelProvider = { "gemini-2.5-flash-lite" },
            onlineEnrichmentEnabled = { true },
            autoSaveProvider = { false },
            transportProvider = { fakeDirect },
            aiProxyEnabled = { true },
            proxyUrlProvider = { "https://proxy.vocabolt.example" },
            idTokenProvider = {
                tokenCalls++
                "tok"
            },
            proxyTransportProvider = { fakeProxy },
            remoteConfigProvider = { RemoteFeatureConfig(proxyEnabled = false, mixedEnabled = false, sentenceEnabled = false) }
        )
        val done = assertIs<MixedResult.Done>(ownKeyWriter.complete("I want to gitmek"))
        assertEquals("I want to go.", done.text)
        assertEquals(1, directCalls)
        assertEquals(0, proxyCalls)
        assertEquals(0, tokenCalls)
    }

    @Test
    fun oauthHelperRoundTripsEncodingQueriesTokensAndIosScheme() {
        assertEquals("", OAuthHelper.base64UrlNoPadding(ByteArray(0)))
        assertEquals("Zg", OAuthHelper.base64UrlNoPadding("f".encodeToByteArray()))
        assertEquals("Zm8", OAuthHelper.base64UrlNoPadding("fo".encodeToByteArray()))
        assertEquals("Zm9v", OAuthHelper.base64UrlNoPadding("foo".encodeToByteArray()))
        assertEquals("a+b%20c", OAuthHelper.percentEncode("a+b c").replace("%2B", "+"))
        assertEquals("hello%20world%2F%C3%A7", OAuthHelper.percentEncode("hello world/ç"))
        val params = OAuthHelper.parseQueryParams("?code=abc%2F123&state=s_1&extra=hello+world")
        assertEquals("abc/123", params["code"])
        assertEquals("s_1", params["state"])
        assertEquals("hello world", params["extra"])

        val tok = OAuthHelper.parseTokenResponse(
            """{"access_token":"at","refresh_token":"rt","id_token":"id.jwt.sig","expires_in":1800,"scope":"openid"}"""
        )
        assertEquals("at", tok.access_token)
        assertEquals("rt", tok.refresh_token)
        assertEquals("id.jwt.sig", tok.id_token)
        assertEquals(1800L, tok.expires_in)

        assertEquals(
            "com.googleusercontent.apps.12345-abc_def",
            OAuthHelper.reversedIosClientScheme("12345-abc_def.apps.googleusercontent.com")
        )
        assertEquals(null, OAuthHelper.reversedIosClientScheme("not-a-google-client-id"))
        assertEquals(null, OAuthHelper.reversedIosClientScheme(".apps.googleusercontent.com"))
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
