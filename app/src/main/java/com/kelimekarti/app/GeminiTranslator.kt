package com.kelimekarti.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

object GeminiTranslator {

    class TranslationException(message: String, val isConfigError: Boolean = false) : Exception(message)

    private const val MAX_INPUT_LENGTH = 120

    fun sanitizeInput(raw: String): String {
        val cleaned = raw
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.', ',', '!', '?', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}', '“', '”', '‘', '’', '«', '»', '-', '–', '—', '*', '…')
        if (cleaned.length <= MAX_INPUT_LENGTH) return cleaned
        // Kelimenin ortasından kesmemek için son boşlukta kes
        val cut = cleaned.substring(0, MAX_INPUT_LENGTH)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > 40) cut.substring(0, lastSpace) else cut).trim()
    }

    fun translate(word: String, apiKey: String, model: String): WordEntry {
        if (apiKey.isBlank()) {
            throw TranslationException(
                "Gemini API anahtarı ayarlanmamış. Ayarlar'dan ücretsiz anahtarını gir.",
                isConfigError = true
            )
        }

        val cleanWord = sanitizeInput(word)
        if (cleanWord.isEmpty()) {
            throw TranslationException("Geçerli bir kelime seçilmedi.")
        }

        val cleanModel = sanitizeModel(model)

        // Önce hızlı mod (thinking kapalı) ile dene; model desteklemiyorsa sade istekle tekrar dene.
        val useThinkingOff = cleanModel.contains("flash")
        var attempt = 0
        var disableThinkingConfig = !useThinkingOff
        while (true) {
            attempt++
            try {
                val text = callApi(cleanWord, apiKey.trim(), cleanModel, includeThinkingConfig = !disableThinkingConfig)
                return parseResult(text, cleanWord)
            } catch (e: HttpError) {
                when {
                    e.code == 400 && !disableThinkingConfig -> {
                        disableThinkingConfig = true // thinkingConfig desteklenmiyor olabilir
                    }
                    (e.code == 429 || e.code == 500 || e.code == 503) && attempt < 3 -> {
                        Thread.sleep(1200L * attempt)
                    }
                    else -> throw TranslationException(friendlyHttpMessage(e.code, cleanModel, e.body), e.code in listOf(400, 401, 403, 404))
                }
            } catch (e: TranslationException) {
                throw e
            } catch (e: UnknownHostException) {
                throw TranslationException("İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.")
            } catch (e: SocketTimeoutException) {
                if (attempt < 2) continue
                throw TranslationException("Sunucu zamanında yanıt vermedi. Tekrar dene.")
            } catch (e: InterruptedException) {
                throw TranslationException("İşlem iptal edildi.")
            } catch (e: Exception) {
                val detail = e.localizedMessage ?: "Bilinmeyen hata"
                throw TranslationException("Bağlantı veya ayrıştırma hatası: $detail")
            }
        }
    }

    fun sanitizeModel(model: String): String =
        model.trim()
            .removePrefix("models/")
            .replace(Regex("[^a-zA-Z0-9._-]"), "")
            .ifEmpty { Prefs.DEFAULT_MODEL }

    /** API anahtarı ve model adını hafif bir GET isteğiyle doğrular; model görünen adını döner. */
    fun testConnection(apiKey: String, model: String): String {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw TranslationException("Önce API anahtarını gir.", isConfigError = true)
        }
        val cleanModel = sanitizeModel(model)
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("x-goog-api-key", cleanKey)
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            if (code !in 200..299) {
                throw TranslationException(friendlyHttpMessage(code, cleanModel, body), code in listOf(400, 401, 403, 404))
            }
            val json = JSONObject(body)
            return json.optString("displayName").ifBlank { cleanModel }
        } catch (e: TranslationException) {
            throw e
        } catch (e: UnknownHostException) {
            throw TranslationException("İnternet bağlantısı yok.")
        } catch (e: SocketTimeoutException) {
            throw TranslationException("Sunucu zamanında yanıt vermedi.")
        } catch (e: Exception) {
            throw TranslationException("Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        } finally {
            conn.disconnect()
        }
    }

    private class HttpError(val code: Int, val body: String) : Exception("HTTP $code")

    private fun buildPrompt(cleanWord: String): String {
        // Kullanıcı metni JSON olarak kaçışlanır; prompt enjeksiyonu ve tırnak bozulması önlenir.
        val quoted = JSONObject.quote(cleanWord)
        return """
            You are a concise English-to-Turkish vocabulary tutor.
            The user selected this text: $quoted

            Rules:
            - If the text is English, analyze it as an English word or short expression.
            - If the text is Turkish, find the most common English equivalent and analyze THAT English word.
            - If the text is an inflected form (e.g. "running", "went", "mice"), use the base/dictionary form in "word"
              unless the inflected form is itself a common lexical item.
            - If it is a long sentence, pick the most important/difficult word or idiom in it.

            Return ONLY a valid JSON object (no markdown, no explanation) with these exact keys:
            {
              "word": "cleaned English word or phrase as normally written",
              "phonetic": "brief IPA pronunciation like /ˈwɜːrd/ (empty string for long phrases)",
              "partOfSpeech": "Turkish part of speech label like fiil, isim, sıfat, zarf, deyim, edat",
              "turkish": "most common, natural Turkish meanings (max 3, separated by commas)",
              "exampleEn": "one natural, clear English sentence using the word/phrase",
              "exampleTr": "natural Turkish translation of that exact English sentence",
              "synonyms": "up to 3 common English synonyms separated by commas (empty if none)",
              "antonyms": "up to 2 common English antonyms separated by commas (empty if none)",
              "level": "CEFR level estimate: A1, A2, B1, B2, C1 or C2"
            }
        """.trimIndent()
    }

    private fun callApi(cleanWord: String, apiKey: String, model: String, includeThinkingConfig: Boolean): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

        val requestBody = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", buildPrompt(cleanWord))))
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.3)
                    put("responseMimeType", "application/json")
                    if (includeThinkingConfig) {
                        // Düşünme modunu kapatmak yanıtı ~10 kat hızlandırır
                        put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                    }
                }
            )
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            // Anahtar URL yerine header'da: loglara/proxy'lere sızmaz
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(requestBody.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()

            if (code !in 200..299) throw HttpError(code, responseText)

            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
                throw TranslationException(
                    if (blockReason.isNotEmpty()) "İçerik filtrelendi ($blockReason)." else "Model boş yanıt döndü, tekrar dene."
                )
            }
            val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
                ?: throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            // Bazı modellerde ilk part "thought" olabilir; metin içeren son part'ı al
            var text = ""
            for (i in 0 until parts.length()) {
                val p = parts.getJSONObject(i)
                if (!p.optBoolean("thought", false) && p.has("text")) text = p.getString("text")
            }
            if (text.isBlank()) throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun parseResult(rawText: String, cleanWord: String): WordEntry {
        val parsed = try {
            JSONObject(extractJsonObject(rawText))
        } catch (e: Exception) {
            throw TranslationException("Yanıt anlaşılamadı, tekrar dene.")
        }

        fun field(key: String) = parsed.optString(key, "").trim().let { if (it == "null") "" else it }

        val turkish = field("turkish")
        if (turkish.isEmpty()) throw TranslationException("Çeviri yanıtı boş döndü, tekrar dene.")

        return WordEntry(
            word = field("word").ifEmpty { cleanWord },
            phonetic = field("phonetic"),
            partOfSpeech = field("partOfSpeech"),
            turkish = turkish,
            exampleEn = field("exampleEn"),
            exampleTr = field("exampleTr"),
            synonyms = field("synonyms"),
            antonyms = field("antonyms"),
            level = field("level").uppercase().take(2).takeIf { it.matches(Regex("[ABC][12]")) }.orEmpty()
        )
    }

    private fun friendlyHttpMessage(code: Int, model: String, body: String): String {
        val apiMsg = try {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) { "" }
        return when {
            code == 400 && apiMsg.contains("API key", ignoreCase = true) ->
                "API anahtarı geçersiz. Ayarlar'dan kontrol et."
            code == 400 -> "İstek reddedildi (HTTP 400). Model adını kontrol et.${if (apiMsg.isNotEmpty()) "\n$apiMsg" else ""}"
            code == 401 || code == 403 -> "API anahtarı geçersiz veya yetkisiz (HTTP $code). Ayarlar'ı kontrol et."
            code == 404 -> "Seçili model ($model) bulunamadı. Ayarlar'dan model adını kontrol et."
            code == 429 -> "Ücretsiz API kullanım sınırına ulaşıldı. Biraz bekleyip tekrar dene."
            code >= 500 -> "Gemini sunucusu şu an yanıt veremiyor (HTTP $code). Biraz sonra tekrar dene."
            else -> "Sunucu hatası (HTTP $code)."
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
