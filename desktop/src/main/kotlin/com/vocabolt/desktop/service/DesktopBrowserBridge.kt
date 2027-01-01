package com.vocabolt.desktop.service

import com.snapword.app.data.local.DictHit
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.WordEntry
import com.snapword.app.platform.nowMillis
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

data class BrowserSaveResult(
    val saved: Boolean,
    val word: String,
    val turkish: String,
    val alreadyExisted: Boolean
)

/**
 * Chrome / Edge / Brave eklentisi için yalnızca `127.0.0.1` loopback arayüzünü dinleyen
 * yerel köprü sunucusu. Hiçbir dış ağ çağrısı yapmaz ve hassas metinleri reddeder.
 * Yalnızca kimliği [ALLOWED_ORIGINS] içinde olan eklentiden gelen isteği kabul eder; web siteleri ve diğer eklentiler 403 alır.
 */
class DesktopBrowserBridge(
    private val port: Int = DEFAULT_PORT,
    private val offlineLookup: suspend (String) -> WordEntry?,
    private val turkishCandidate: suspend (String) -> DictHit? = { null },
    private val onSaveWord: suspend (WordEntry) -> BrowserSaveResult
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    @Volatile
    private var server: HttpServer? = null

    fun isRunning(): Boolean = synchronized(lock) { server != null }

    fun boundPort(): Int = synchronized(lock) { server?.address?.port ?: -1 }

    fun start() {
        synchronized(lock) {
            if (server != null) return
            // Yarım bırakılan istek iş parçacığını tutmasın (sunucu ilk kurulmadan okunur)
            if (System.getProperty("sun.net.httpserver.maxReqTime") == null) System.setProperty("sun.net.httpserver.maxReqTime", "10")
            val loopback = InetAddress.getByName("127.0.0.1")
            val created = HttpServer.create(InetSocketAddress(loopback, port), 0)
            val threadSeq = AtomicInteger(1)
            created.executor = Executors.newFixedThreadPool(WORKERS) { r ->
                Thread(r, "boltfolio-bridge-${threadSeq.getAndIncrement()}").apply { isDaemon = true }
            }
            created.createContext("/health") { ex -> handleHealth(ex) }
            created.createContext("/lookup") { ex -> handleLookup(ex) }
            created.createContext("/save") { ex -> handleSave(ex) }
            created.start()
            server = created
        }
    }

    fun stop() {
        val current = synchronized(lock) {
            val s = server
            server = null
            s
        } ?: return
        runCatching { current.stop(0) }
        (current.executor as? ExecutorService)?.shutdown()
    }

    private fun handleHealth(ex: HttpExchange) {
        if (handlePreflight(ex)) return
        if (!ex.requestMethod.equals("GET", ignoreCase = true)) {
            sendJson(ex, 405, buildJsonObject { put("error", "method_not_allowed") })
            return
        }
        sendJson(
            ex,
            200,
            buildJsonObject {
                put("ok", true)
                put("app", "Boltfolio")
                put("version", BRIDGE_VERSION)
            }
        )
    }

    private fun handleLookup(ex: HttpExchange) {
        if (handlePreflight(ex)) return
        if (!ex.requestMethod.equals("POST", ignoreCase = true)) {
            sendJson(ex, 405, buildJsonObject { put("error", "method_not_allowed") })
            return
        }
        val body = readJsonBody(ex) ?: return
        val word = body.stringField("word").trim()
        if (word.isEmpty() || word.length > MAX_QUERY_LEN) {
            sendJson(ex, 400, buildJsonObject { put("error", "invalid_word") })
            return
        }
        if (SensitiveText.find(word) != null) {
            sendJson(ex, 400, buildJsonObject { put("error", "sensitive") })
            return
        }
        val entry = runBlocking { offlineLookup(word) }
        if (entry != null) {
            sendJson(
                ex,
                200,
                buildJsonObject {
                    put("found", true)
                    put("word", entry.word)
                    put("turkish", entry.turkish)
                    put("phonetic", entry.phonetic)
                    put("partOfSpeech", entry.partOfSpeech)
                    put("exampleEn", entry.exampleEn)
                    put("exampleTr", entry.exampleTr)
                    put("level", entry.level)
                }
            )
            return
        }
        val trHit = runBlocking { turkishCandidate(word) }
        if (trHit != null) {
            sendJson(
                ex,
                200,
                buildJsonObject {
                    put("found", true)
                    put("word", trHit.word)
                    put("turkish", trHit.turkish)
                    put("phonetic", "")
                    put("partOfSpeech", trHit.pos)
                    put("exampleEn", "")
                    put("exampleTr", "")
                    put("level", "")
                }
            )
            return
        }
        sendJson(
            ex,
            200,
            buildJsonObject {
                put("found", false)
                put("word", word)
            }
        )
    }

    private fun handleSave(ex: HttpExchange) {
        if (handlePreflight(ex)) return
        if (!ex.requestMethod.equals("POST", ignoreCase = true)) {
            sendJson(ex, 405, buildJsonObject { put("error", "method_not_allowed") })
            return
        }
        val body = readJsonBody(ex) ?: return
        val word = body.stringField("word").trim()
        val rawTurkish = body.stringField("turkish").trim()
        val context = body.stringField("context").trim().take(240)
        if (word.isEmpty() || word.length > MAX_QUERY_LEN) {
            sendJson(ex, 400, buildJsonObject { put("error", "invalid_word") })
            return
        }
        if (SensitiveText.find(word) != null ||
            (rawTurkish.isNotEmpty() && SensitiveText.find(rawTurkish) != null) ||
            (context.isNotEmpty() && SensitiveText.find(context) != null)
        ) {
            sendJson(ex, 400, buildJsonObject { put("error", "sensitive") })
            return
        }
        val dictEntry = runBlocking { offlineLookup(word) }
        val now = nowMillis()
        val entry = (dictEntry ?: WordEntry(word = word, turkish = rawTurkish)).let { base ->
            base.copy(
                word = base.word.ifBlank { word },
                turkish = rawTurkish.ifBlank { base.turkish },
                contextSentence = context.ifBlank { base.contextSentence },
                createdAt = now,
                updatedAt = now,
                dueAt = now,
                enrichState = if (base.exampleEn.isNotBlank()) WordEntry.ENRICH_DONE else WordEntry.ENRICH_PENDING
            )
        }
        val result = runCatching {
            runBlocking { onSaveWord(entry) }
        }.getOrElse {
            sendJson(ex, 500, buildJsonObject { put("error", "save_failed") })
            return
        }
        sendJson(
            ex,
            200,
            buildJsonObject {
                put("saved", result.saved)
                put("word", result.word)
                put("turkish", result.turkish)
                put("alreadyExisted", result.alreadyExisted)
            }
        )
    }

    private fun handlePreflight(ex: HttpExchange): Boolean {
        val origin = ex.requestHeaders.getFirst("Origin")?.trim().orEmpty()
        // DNS rebinding: site kendi alan adını 127.0.0.1'e çevirse bile Host başlığı onu ele verir
        val host = ex.requestHeaders.getFirst("Host")?.trim().orEmpty()
        if (host != "127.0.0.1:${ex.localAddress.port}") {
            sendJson(ex, 403, buildJsonObject { put("error", "forbidden_host") })
            return true
        }
        val needsOrigin = !ex.requestMethod.equals("GET", ignoreCase = true)
        if ((origin.isNotEmpty() || needsOrigin) && !isAllowedExtensionOrigin(origin)) {
            sendJson(ex, 403, buildJsonObject { put("error", "forbidden_origin") })
            return true
        }
        applyCorsHeaders(ex, origin)
        if (ex.requestMethod.equals("OPTIONS", ignoreCase = true)) {
            ex.sendResponseHeaders(204, -1)
            ex.close()
            return true
        }
        return false
    }

    private fun isAllowedExtensionOrigin(origin: String): Boolean =
        origin in ALLOWED_ORIGINS

    private fun applyCorsHeaders(ex: HttpExchange, origin: String) {
        if (isAllowedExtensionOrigin(origin)) {
            ex.responseHeaders.set("Access-Control-Allow-Origin", origin)
            ex.responseHeaders.set("Vary", "Origin")
            ex.responseHeaders.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
            ex.responseHeaders.set("Access-Control-Allow-Headers", "Content-Type")
        }
    }

    private fun readJsonBody(ex: HttpExchange): JsonObject? {
        val bytes = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        var total = 0
        ex.requestBody.use { input ->
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                total += read
                if (total > MAX_BODY_BYTES) {
                    sendJson(ex, 413, buildJsonObject { put("error", "payload_too_large") })
                    return null
                }
                bytes.write(buf, 0, read)
            }
        }
        return runCatching {
            json.parseToJsonElement(bytes.toString(Charsets.UTF_8.name())).jsonObject
        }.getOrElse {
            sendJson(ex, 400, buildJsonObject { put("error", "invalid_json") })
            null
        }
    }

    private fun JsonObject.stringField(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun sendJson(ex: HttpExchange, status: Int, payload: JsonObject) {
        val data = payload.toString().toByteArray(Charsets.UTF_8)
        ex.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        ex.sendResponseHeaders(status, data.size.toLong())
        ex.responseBody.use { it.write(data) }
        ex.close()
    }

    companion object {
        const val DEFAULT_PORT = 47831
        private const val WORKERS = 4

        /** chrome-extension/manifest.json içindeki `key` alanından gelen sabit kimlik. Mağazaya çıkınca mağaza kimliği de eklenir. */
        val ALLOWED_ORIGINS: Set<String> = setOf("chrome-extension://gnfcilokgcpgjoomjifmiohbdpddjpgj")
        const val BRIDGE_VERSION = "1.4.1"
        private const val MAX_BODY_BYTES = 8 * 1024
        private const val MAX_QUERY_LEN = 80
    }
}
