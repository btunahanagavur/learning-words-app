package com.snapword.app

import com.snapword.app.data.local.PackStore
import com.snapword.app.data.remote.JvmPackDownloadTransport
import com.snapword.app.data.remote.MAX_PACK_BYTES
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.remote.PackCatalogException
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.domain.Ed25519
import com.snapword.app.domain.HexCodec
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.Sha256
import com.snapword.app.domain.Sha512
import com.snapword.app.domain.Srs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Stage4PackCatalogTest {

    private class LocalHttpServer(
        private val handler: (path: String, headers: String) -> ByteArray
    ) : AutoCloseable {
        val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).apply { soTimeout = 250 }
        val port: Int get() = server.localPort
        val lastHeaders = AtomicReference("")

        @Volatile
        private var running = true

        private val worker = thread(isDaemon = true, name = "pack-http-${server.localPort}") {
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
                    val raw = readHeaders(s.getInputStream())
                    lastHeaders.set(raw)
                    val firstLine = raw.lineSequence().firstOrNull().orEmpty()
                    val path = firstLine.split(' ').getOrNull(1).orEmpty()
                    val resp = handler(path, raw)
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
    fun sha256AndSha512MatchJdkMessageDigest() {
        val inputs = listOf(
            ByteArray(0),
            "abc".encodeToByteArray(),
            "VocaBolt hazır paket doğrulama testi çğıöşü".encodeToByteArray(),
            ByteArray(1000) { (it * 31).toByte() }
        )
        for (input in inputs) {
            val j256 = MessageDigest.getInstance("SHA-256").digest(input)
            val j512 = MessageDigest.getInstance("SHA-512").digest(input)
            assertContentEquals(j256, Sha256.digest(input))
            assertContentEquals(j512, Sha512.digest(input))
        }
    }

    @Test
    fun ed25519MatchesRfc8032VectorsAndJdkCrossVerification() {
        // RFC 8032 Section 7.1 Test 1 (empty message)
        val pk1 = HexCodec.decode("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")!!
        val sig1 = HexCodec.decode("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b")!!
        assertTrue(Ed25519.verify(pk1, ByteArray(0), sig1))
        assertFalse(Ed25519.verify(pk1, byteArrayOf(1), sig1))

        // RFC 8032 Section 7.1 Test 2 (single byte 0x72)
        val pk2 = HexCodec.decode("3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c")!!
        val sig2 = HexCodec.decode("92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00")!!
        assertTrue(Ed25519.verify(pk2, byteArrayOf(0x72), sig2))

        // RFC 8032 Section 7.1 Test 3 (0xaf82)
        val pk3 = HexCodec.decode("fc51cd8e6218a1a38da47ed00230f0580816ed13ba3303ac5deb911548908025")!!
        val sig3 = HexCodec.decode("6291d657deec24024827e69c3abe01a30ce548a284743a445e3680d7db5ac3ac18ff9b538d16f290ae67f760984dc6594a7c15e9716ed28dc027beceea1ec40a")!!
        assertTrue(Ed25519.verify(pk3, byteArrayOf(0xaf.toByte(), 0x82.toByte()), sig3))

        // Non-canonical S >= L rejected
        val badS = sig1.copyOf()
        val lBytes = HexCodec.decode("edd3f55c1a631258d69cf7a2def9de1400000000000000000000000000000010")!!
        lBytes.copyInto(badS, destinationOffset = 32)
        assertFalse(Ed25519.verify(pk1, ByteArray(0), badS))

        // 25 random JDK Ed25519 keypairs & signatures
        val kpg = KeyPairGenerator.getInstance("Ed25519")
        val rng = Random(42)
        repeat(25) {
            val kp = kpg.generateKeyPair()
            val x509 = kp.public.encoded
            val rawPub = x509.copyOfRange(x509.size - 32, x509.size)
            val msg = rng.nextBytes(1 + rng.nextInt(300))
            val signer = Signature.getInstance("Ed25519")
            signer.initSign(kp.private)
            signer.update(msg)
            val sig = signer.sign()
            assertTrue(Ed25519.verify(rawPub, msg, sig))
            val flipped = sig.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
            assertFalse(Ed25519.verify(rawPub, msg, flipped))
            val wrongPub = rawPub.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
            assertFalse(Ed25519.verify(wrongPub, msg, sig))
        }
    }

    @Test
    fun packCatalogClientVerifiesRedirectHeadersSizeEd25519Sha256AndPreservesProgress() = runBlocking {
        assertEquals(5L * 1024L * 1024L, MAX_PACK_BYTES)

        val kpg = KeyPairGenerator.getInstance("Ed25519")
        val kp = kpg.generateKeyPair()
        val rawPub = kp.public.encoded.let { it.copyOfRange(it.size - 32, it.size) }
        val pubHex = HexCodec.encode(rawPub)

        val packJson = """
            {"type":"pack","version":1,"name":"YDS Çekirdek","srcLang":"en","dstLang":"tr","words":[
              {"word":"resilient","meaning":"dayanıklı","example":"","exampleMeaning":""},
              {"word":"mitigate","meaning":"hafifletmek","example":"","exampleMeaning":""}
            ]}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val packHash = Sha256.hex(packJson)

        val indexHolder = AtomicReference(ByteArray(0))
        val sigHolder = AtomicReference(ByteArray(0))
        val packHolder = AtomicReference(packJson)

        LocalHttpServer { path, _ ->
            when (path) {
                "/index.json" -> okResp(indexHolder.get())
                "/index.json.sig" -> okResp(sigHolder.get())
                "/redirect-pack" -> "HTTP/1.1 302 Found\r\nLocation: /pack.vocabolt\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()
                "/bad-redirect" -> "HTTP/1.1 302 Found\r\nLocation: https://evil.example/pack.vocabolt\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()
                "/pack.vocabolt" -> okResp(packHolder.get())
                "/too-big" -> okResp(ByteArray(2048) { 'a'.code.toByte() })
                else -> "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()
            }
        }.use { srv ->
            val base = "http://127.0.0.1:${srv.port}"
            val indexBytes = """
                {
                  "version": 1,
                  "updatedAt": "2026-12-29",
                  "examDates": [{"exam":"yds","label":"YDS 2027/1","date":"2027-04-11"}],
                  "packs": [{
                    "id": "yds",
                    "name": "YDS Çekirdek",
                    "description": "Başlangıç listesi",
                    "wordCount": 2,
                    "version": 1,
                    "sha256": "$packHash",
                    "url": "$base/redirect-pack",
                    "examKey": "yds"
                  }]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            indexHolder.set(indexBytes)
            val signer = Signature.getInstance("Ed25519").apply {
                initSign(kp.private)
                update(indexBytes)
            }
            sigHolder.set(HexCodec.encode(signer.sign()).toByteArray(Charsets.UTF_8))

            val transport = JvmPackDownloadTransport(
                allowedHosts = setOf("127.0.0.1"),
                allowLocalHttpForTests = true
            )
            val client = PackCatalogClient(
                indexUrl = "$base/index.json",
                sigUrl = "$base/index.json.sig",
                publicKeyHex = pubHex,
                allowedHosts = setOf("127.0.0.1"),
                allowLocalHttpForTests = true,
                transport = transport
            )

            // Valid signed catalog + allowed 302 redirect + zero credential headers
            val index: PackCatalogIndex = client.fetchCatalog()
            assertEquals(1, index.packs.size)
            assertEquals(1, index.examDates.size)
            val lines = client.downloadPackLines(index.packs.single())
            assertEquals(2, lines.size)
            val hdrs = srv.lastHeaders.get().lowercase()
            assertFalse("authorization:" in hdrs)
            assertFalse("cookie:" in hdrs)
            assertFalse("x-goog-api-key:" in hdrs)

            // Reject redirect to non-allowlisted host
            assertFailsWith<IllegalArgumentException> {
                transport.downloadBytes("$base/bad-redirect")
            }

            // Reject oversized download
            assertFailsWith<IOException> {
                transport.downloadBytes("$base/too-big", maxBytes = 1024L)
            }

            // Reject tampered signature
            sigHolder.set("0".repeat(128).toByteArray(Charsets.UTF_8))
            assertFailsWith<PackCatalogException> {
                client.fetchCatalog()
            }

            // Reject tampered pack bytes (SHA-256 mismatch)
            packHolder.set(packJson + " ".toByteArray())
            assertFailsWith<PackCatalogException> {
                client.downloadPackLines(index.packs.single())
            }

            // Re-downloading updated catalog pack preserves SRS progress
            val store = SimplePackMemoryStore()
            val repo = PackRepository(store)
            val packId = repo.createPackWithWords("YDS Çekirdek", listOf(PackLine("resilient", "eski anlam")))
            val w = repo.getPackWordsOnce(packId).single()
            repo.applyPackReview(packId, w.id, Srs.Grade.GOOD, practiceMode = false, now = 1_000_000L)
            val before = repo.getPackWordById(w.id)!!
            val (added, updated) = repo.updatePackPreservingProgress(packId, lines)
            assertEquals(1, added)
            assertEquals(0, updated)
            val after = repo.getPackWordById(w.id)!!
            assertEquals(before.srsReps, after.srsReps)
            assertEquals(before.dueAt, after.dueAt)
            assertEquals(2, repo.getPackWordsOnce(packId).size)
        }
    }

    private fun okResp(body: ByteArray): ByteArray {
        val header = "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.ISO_8859_1)
        return header + body
    }

    private class SimplePackMemoryStore : PackStore {
        private val packsFlow = MutableStateFlow<List<Pack>>(emptyList())
        private val wordsFlow = MutableStateFlow<List<PackWord>>(emptyList())
        private val reviewsFlow = MutableStateFlow<List<PackReview>>(emptyList())
        override fun observePacks(): Flow<List<Pack>> = packsFlow
        override fun observePackWords(packId: Long): Flow<List<PackWord>> = wordsFlow.map { l -> l.filter { it.packId == packId } }
        override fun observeAllPackWords(): Flow<List<PackWord>> = wordsFlow
        override fun observePackReviewDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun getPacksOnce(): List<Pack> = packsFlow.value
        override suspend fun getPackById(id: Long): Pack? = packsFlow.value.firstOrNull { it.id == id }
        override suspend fun findPackByName(name: String): Pack? = packsFlow.value.firstOrNull { it.name == name }
        override suspend fun insertPack(pack: Pack): Long {
            var id = 0L
            packsFlow.update { l -> id = (l.maxOfOrNull { it.id } ?: 0L) + 1L; l + pack.copy(id = id) }
            return id
        }
        override suspend fun updatePackName(packId: Long, name: String) {
            packsFlow.update { l -> l.map { if (it.id == packId) it.copy(name = name) else it } }
        }
        override suspend fun deletePackCascade(packId: Long) = Unit
        override suspend fun getPackWordsOnce(packId: Long): List<PackWord> = wordsFlow.value.filter { it.packId == packId }
        override suspend fun getPackWordById(id: Long): PackWord? = wordsFlow.value.firstOrNull { it.id == id }
        override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? = wordsFlow.value.firstOrNull { it.packId == packId && it.wordKey == wordKey }
        override suspend fun insertPackWord(word: PackWord): Long {
            var id = 0L
            wordsFlow.update { l -> id = (l.maxOfOrNull { it.id } ?: 0L) + 1L; l + word.copy(id = id) }
            return id
        }
        override suspend fun insertPackWords(words: List<PackWord>) { words.forEach { insertPackWord(it) } }
        override suspend fun updatePackWord(word: PackWord) { wordsFlow.update { l -> l.map { if (it.id == word.id) word else it } } }
        override suspend fun deletePackWordById(id: Long) = Unit
        override suspend fun resetPackProgress(packId: Long, now: Long) = Unit
        override suspend fun insertPackReview(review: PackReview): Long {
            var id = 0L
            reviewsFlow.update { l -> id = (l.maxOfOrNull { it.id } ?: 0L) + 1L; l + review.copy(id = id) }
            return id
        }
        override suspend fun getAllPackReviewsOnce(): List<PackReview> = reviewsFlow.value
        override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> = reviewsFlow.value
        override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int = 0
    }
}
