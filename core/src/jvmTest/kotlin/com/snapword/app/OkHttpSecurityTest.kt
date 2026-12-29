package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.remote.HttpClientFactory
import com.snapword.app.data.remote.HttpRequest
import com.snapword.app.data.remote.NetworkException
import com.snapword.app.data.remote.OkHttpTransport
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.readAtMost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OkHttpSecurityTest {

    private class MiniHttpServer(
        private val handler: (rawRequest: String) -> ByteArray
    ) : AutoCloseable {
        val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).apply { soTimeout = 250 }
        val port: Int get() = server.localPort
        val requestCount = AtomicInteger(0)

        @Volatile
        private var running = true

        private val worker = thread(isDaemon = true, name = "mini-http-${server.localPort}") {
            while (running) {
                val sock = try {
                    server.accept()
                } catch (_: SocketTimeoutException) {
                    continue
                } catch (_: IOException) {
                    break
                }
                sock.use { s ->
                    s.soTimeout = 2_000
                    requestCount.incrementAndGet()
                    val req = readHeaders(s.getInputStream())
                    val resp = handler(req)
                    s.getOutputStream().write(resp)
                    s.getOutputStream().flush()
                }
            }
        }

        private fun readHeaders(input: InputStream): String {
            val buf = ByteArray(8192)
            var total = 0
            while (total < buf.size) {
                val n = input.read(buf, total, buf.size - total)
                if (n <= 0) break
                total += n
                val text = String(buf, 0, total, Charsets.ISO_8859_1)
                if ("\r\n\r\n" in text) return text
            }
            return String(buf, 0, total, Charsets.ISO_8859_1)
        }

        override fun close() {
            running = false
            runCatching { server.close() }
            worker.join(1_000)
        }
    }

    @Test
    fun doesNotFollowRedirectOrLeakApiKey() = runBlocking {
        MiniHttpServer {
            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray()
        }.use { target ->
            MiniHttpServer {
                val loc = "http://127.0.0.1:${target.port}/stolen"
                "HTTP/1.1 302 Found\r\nLocation: $loc\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()
            }.use { origin ->
                val transport = OkHttpTransport(
                    client = HttpClientFactory.client,
                    allowedHosts = setOf("127.0.0.1"),
                    allowLocalHttpForTests = true
                )
                val resp = transport.execute(
                    HttpRequest(
                        url = "http://127.0.0.1:${origin.port}/start",
                        headers = mapOf("x-goog-api-key" to "secret-key-value")
                    ),
                    timeoutMs = 5_000L
                )
                assertEquals(302, resp.code)
                assertEquals(1, origin.requestCount.get())
                assertEquals(0, target.requestCount.get(), "Redirect target must never receive API key")
            }
        }
    }

    @Test
    fun rejectsResponseLargerThanOneMegabyte(): Unit = runBlocking {
        val oversizedLen = 1_000_001
        val body = ByteArray(oversizedLen) { 'a'.code.toByte() }
        val header = "HTTP/1.1 200 OK\r\nContent-Length: $oversizedLen\r\nConnection: close\r\n\r\n".toByteArray()
        MiniHttpServer { header + body }.use { server ->
            val transport = OkHttpTransport(
                client = HttpClientFactory.client,
                allowedHosts = setOf("127.0.0.1"),
                allowLocalHttpForTests = true
            )
            assertFailsWith<IOException> {
                transport.execute(HttpRequest(url = "http://127.0.0.1:${server.port}/big"), timeoutMs = 5_000L)
            }
        }
    }

    @Test
    fun rejectsHttpAndDisallowedHosts(): Unit = runBlocking {
        val transport = OkHttpTransport(HttpClientFactory.client)
        assertFailsWith<NetworkException> {
            transport.execute(HttpRequest("http://generativelanguage.googleapis.com/v1beta/models"), 2_000L)
        }
        assertFailsWith<NetworkException> {
            transport.execute(HttpRequest("https://evil.example.com/steal"), 2_000L)
        }
    }

    @Test
    fun onlineDisabledMakesZeroSocketConnections() = runBlocking {
        MiniHttpServer {
            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\n{}".toByteArray()
        }.use { server ->
            val transport = OkHttpTransport(
                client = HttpClientFactory.client,
                allowedHosts = setOf("127.0.0.1"),
                allowLocalHttpForTests = true
            )
            val pipeline = TranslationPipeline(
                repository = WordRepository(EmptyWordStore()),
                offlineLookup = { null },
                apiKeyProvider = { "dummy-key" },
                modelProvider = { "gemini-3.5-flash-lite" },
                onlineEnrichmentEnabled = { false },
                aiTranslate = { _, _, _, _, _ ->
                    transport.execute(HttpRequest("http://127.0.0.1:${server.port}/ai"), 2_000L)
                    error("unreachable")
                },
                freeTranslate = {
                    transport.execute(HttpRequest("http://127.0.0.1:${server.port}/free"), 2_000L)
                    error("unreachable")
                },
                freeServerCooldown = FreeServerCooldown()
            )
            pipeline.lookupAndEnrich("obscureword", autoSave = false).toList()
            pipeline.translateSentence("Some sentence with obscure words").toList()
            assertEquals(0, server.requestCount.get())
        }
    }

    @Test
    fun readAtMostRejects21MbStream() {
        val total = 21 * 1024 * 1024
        var readBytes = 0
        val stream = object : InputStream() {
            override fun read(): Int = if (readBytes++ < total) 65 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val remaining = total - readBytes
                if (remaining <= 0) return -1
                val n = minOf(len, remaining)
                b.fill(65, off, off + n)
                readBytes += n
                return n
            }
        }
        assertFailsWith<IllegalArgumentException> {
            stream.readAtMost(BackupManager.MAX_BACKUP_BYTES)
        }
        assertTrue(readBytes < total, "Stream must abort before reading entire 21 MB")
    }

    private class EmptyWordStore : WordStore {
        private val items = MutableStateFlow<List<WordEntry>>(emptyList())
        override fun observeAllWords(): Flow<List<WordEntry>> = items
        override fun observeById(id: Long): Flow<WordEntry?> = items.map { null }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = items
        override fun observeTotalCount(): Flow<Int> = MutableStateFlow(0)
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
