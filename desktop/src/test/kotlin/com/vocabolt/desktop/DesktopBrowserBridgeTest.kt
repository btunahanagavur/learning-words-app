package com.vocabolt.desktop

import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.service.BrowserSaveResult
import com.vocabolt.desktop.service.DesktopBrowserBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class DesktopBrowserBridgeTest {
    private var bridge: DesktopBrowserBridge? = null
    private val savedWords = mutableListOf<WordEntry>()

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

    private fun request(port: Int, method: String, path: String, body: String? = null): Pair<Int, String> {
        val conn = URL("http://127.0.0.1:$port$path").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 2000
        conn.readTimeout = 2000
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code >= 400) conn.errorStream else conn.inputStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        return code to text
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
}
