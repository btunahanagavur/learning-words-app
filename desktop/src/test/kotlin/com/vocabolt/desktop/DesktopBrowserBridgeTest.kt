package com.vocabolt.desktop

import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.service.BrowserSaveResult
import com.vocabolt.desktop.service.DesktopBrowserBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class DesktopBrowserBridgeTest {
    private var bridge: DesktopBrowserBridge? = null
    private val savedWords = mutableListOf<WordEntry>()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    @After
    fun tearDown() {
        bridge?.stop()
    }

    private fun startTestBridge(): Int {
        val instance = DesktopBrowserBridge(
            port = 0,
            offlineLookup = { query ->
                if (query.equals("resilient", ignoreCase = true)) {
                    WordEntry(
                        word = "resilient",
                        turkish = "dayanıklı",
                        phonetic = "/rɪˈzɪljənt/",
                        partOfSpeech = "adj",
                        exampleEn = "Children are often resilient.",
                        exampleTr = "Çocuklar genellikle dayanıklıdır."
                    )
                } else {
                    null
                }
            },
            onSaveWord = { entry ->
                savedWords.add(entry)
                BrowserSaveResult(
                    saved = true,
                    word = entry.word,
                    turkish = entry.turkish,
                    alreadyExisted = false
                )
            }
        )
        instance.start()
        bridge = instance
        return instance.boundPort()
    }

    private fun request(
        port: Int,
        method: String,
        path: String,
        body: String? = null,
        origin: String? = EXTENSION,
        host: String? = null
    ): Pair<Int, String> {
        val builder = Request.Builder().url("http://127.0.0.1:$port$path")
        if (origin != null) {
            builder.header("Origin", origin)
        }
        if (host != null) builder.header("Host", host)
        val reqBody = body?.toRequestBody("application/json".toMediaType())
        builder.method(method, reqBody)
        return httpClient.newCall(builder.build()).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty()
        }
    }

    @Test
    fun healthLookupSaveAndSensitiveGuard() {
        val port = startTestBridge()

        val (hCode, hBody) = request(port, "GET", "/health")
        assertEquals(200, hCode)
        assertTrue(hBody.contains("\"ok\":true"))
        assertTrue(hBody.contains("Boltfolio"))

        val (lCode, lBody) = request(port, "POST", "/lookup", """{"word":"resilient"}""")
        assertEquals(200, lCode)
        assertTrue(lBody.contains("\"found\":true"))
        assertTrue(lBody.contains("dayanıklı"))

        val (sCode, sBody) = request(port, "POST", "/save", """{"word":"resilient","turkish":"dayanıklı"}""")
        assertEquals(200, sCode)
        assertTrue(sBody.contains("\"saved\":true"))
        assertEquals(1, savedWords.size)
        assertEquals("resilient", savedWords.first().word)

        val (sensLookupCode, sensLookupBody) = request(port, "POST", "/lookup", """{"word":"user@example.com"}""")
        assertEquals(400, sensLookupCode)
        assertTrue(sensLookupBody.contains("sensitive"))

        val (sensSaveCode, sensSaveBody) = request(port, "POST", "/save", """{"word":"4111 1111 1111 1111","turkish":"card"}""")
        assertEquals(400, sensSaveCode)
        assertTrue(sensSaveBody.contains("sensitive"))
        assertEquals(1, savedWords.size)
    }

    @Test
    fun rejectsWebOriginsAndAllowsExtensionOrigins() {
        val port = startTestBridge()

        val (evilCode, evilBody) = request(
            port,
            "POST",
            "/save",
            """{"word":"resilient","turkish":"dayanıklı"}""",
            origin = "https://evil.com"
        )
        assertEquals(403, evilCode)
        assertTrue(evilBody.contains("forbidden_origin"))
        assertEquals(0, savedWords.size)

        val (extCode, extBody) = request(
            port,
            "GET",
            "/health"
        )
        assertEquals(200, extCode)
        assertTrue(extBody.contains("\"ok\":true"))
    }

    @Test
    fun rejectsOtherExtensionsMissingOriginAndForeignHost() {
        val port = startTestBridge()
        val body = """{"word":"resilient","turkish":"dayanıklı"}"""
        assertEquals(403, request(port, "POST", "/save", body, origin = "chrome-extension://baskaeklenti").first)
        assertEquals(403, request(port, "POST", "/save", body, origin = null).first)
        assertEquals(403, request(port, "POST", "/save", body, host = "evil.com:$port").first)
        assertEquals(403, request(port, "GET", "/health", host = "evil.com:$port").first)
        assertEquals(0, savedWords.size)
        // Beklenmeyen JSON türü bağlantıyı düşürmemeli
        assertEquals(400, request(port, "POST", "/save", """{"word":{"a":1}}""").first)
    }

    private companion object {
        val EXTENSION = DesktopBrowserBridge.ALLOWED_ORIGINS.first()
    }
}
