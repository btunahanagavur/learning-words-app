package com.snapword.app.data.remote

import com.snapword.app.data.local.PrefsStore
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object GeminiTranslator {

    class TranslationException(
        message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : Exception(message)

    data class StoryResult(
        val title: String,
        val storyEn: String,
        val storyTr: String,
        val usedModel: String
    )

    private const val MAX_INPUT_LENGTH = 120
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    fun sanitizeInput(raw: String): String {
        val cleaned = raw
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(
                '.', ',', '!', '?', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}',
                '“', '”', '‘', '’', '«', '»', '-', '–', '—', '*', '…'
            )
        if (cleaned.length <= MAX_INPUT_LENGTH) return cleaned
        val cut = cleaned.substring(0, MAX_INPUT_LENGTH)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > 40) cut.substring(0, lastSpace) else cut).trim()
    }

    fun sanitizeModel(model: String): String =
        model.trim()
            .removePrefix("models/")
            .replace(Regex("[^a-zA-Z0-9._-]"), "")
            .ifEmpty { PrefsStore.DEFAULT_MODEL }

    /** Gemma / düşünen modellerin metne sızdırabileceği `<thought>...</thought>` bloklarını temizler. */
    fun stripThoughtTags(raw: String): String = raw
        .replace(Regex("<thought>.*?</thought>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
        .replace(Regex("<\\|thought\\|>.*?<\\|/thought\\|>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
        .trim()

    suspend fun translate(
        word: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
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
        val (text, _) = callWithFallback(
            prompt = buildPrompt(cleanWord),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "MINIMAL",
            client = client
        )
        parseResult(text, cleanWord)
    }

    suspend fun enrichWord(
        partial: WordEntry,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        val target = partial.word.ifBlank { partial.turkish }
        val fresh = translate(target, apiKey, model, client)
        fun pick(existing: String, ai: String) = existing.trim().ifEmpty { ai.trim() }
        partial.copy(
            word = pick(partial.word, fresh.word),
            phonetic = pick(partial.phonetic, fresh.phonetic),
            partOfSpeech = pick(partial.partOfSpeech, fresh.partOfSpeech),
            turkish = pick(partial.turkish, fresh.turkish),
            exampleEn = pick(partial.exampleEn, fresh.exampleEn),
            exampleTr = pick(partial.exampleTr, fresh.exampleTr),
            synonyms = pick(partial.synonyms, fresh.synonyms),
            antonyms = pick(partial.antonyms, fresh.antonyms),
            level = pick(partial.level, fresh.level)
        )
    }

    suspend fun generateStory(
        words: List<WordEntry>,
        level: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): StoryResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw TranslationException(
                "Hikâye üretmek için Ayarlar'dan ücretsiz Gemini API anahtarını gir.",
                isConfigError = true
            )
        }
        val cleanWords = words.map { it.word.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanWords.size < 2) {
            throw TranslationException("Hikâye üretmek için en az 2 kelime gerekli.")
        }
        val safeLevel = level.uppercase().takeIf { it.matches(Regex("[ABC][12]")) } ?: "B1"

        val (text, usedModel) = callWithFallback(
            prompt = buildStoryPrompt(cleanWords, safeLevel),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "LOW",
            client = client
        )

        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(text))).jsonObject
        } catch (_: Exception) {
            throw TranslationException("Hikâye yanıtı anlaşılamadı, tekrar dene.")
        }
        val storyEn = parsed.optString("storyEn")
        val storyTr = parsed.optString("storyTr")
        val title = parsed.optString("title").ifEmpty { "Mini Hikâye" }
        if (storyEn.isEmpty()) {
            throw TranslationException("Hikâye boş döndü, tekrar dene.")
        }
        StoryResult(title = title, storyEn = storyEn, storyTr = storyTr, usedModel = usedModel)
    }

    suspend fun testConnection(
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw TranslationException("Önce API anahtarını gir.", isConfigError = true)
        }
        val cleanModel = sanitizeModel(model)
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel")
            .get()
            .addHeader("x-goog-api-key", cleanKey)
            .build()

        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw TranslationException(
                        friendlyHttpMessage(resp.code, cleanModel, body),
                        isConfigError = resp.code in listOf(400, 401, 403, 404)
                    )
                }
                val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                root?.optString("displayName")?.ifBlank { cleanModel } ?: cleanModel
            }
        } catch (e: TranslationException) {
            throw e
        } catch (_: UnknownHostException) {
            throw TranslationException("İnternet bağlantısı yok.", isNetworkOffline = true)
        } catch (_: SocketTimeoutException) {
            throw TranslationException("Sunucu zamanında yanıt vermedi.")
        } catch (e: Exception) {
            throw TranslationException("Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private suspend fun callWithFallback(
        prompt: String,
        apiKey: String,
        preferredModel: String,
        initialThinkingLevel: String,
        client: OkHttpClient
    ): Pair<String, String> {
        val modelsToTry = (listOf(preferredModel) + PrefsStore.FALLBACK_MODELS).distinct()
        var lastError: TranslationException? = null

        for (candidateModel in modelsToTry) {
            var thinkingLevel: String? = initialThinkingLevel
            var includeJsonMime = true
            var attempt = 0

            modelLoop@ while (true) {
                attempt++
                try {
                    val text = callApi(
                        prompt = prompt,
                        apiKey = apiKey,
                        model = candidateModel,
                        thinkingLevel = thinkingLevel,
                        includeJsonMime = includeJsonMime,
                        client = client
                    )
                    return text to candidateModel
                } catch (e: HttpError) {
                    val bodyLower = e.body.lowercase()
                    when {
                        e.code == 401 || e.code == 403 -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = true
                            )
                        }
                        e.code == 400 && bodyLower.contains("api key") -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = true
                            )
                        }
                        e.code == 400 && thinkingLevel != null -> {
                            thinkingLevel = if (thinkingLevel == "MINIMAL") "LOW" else null
                            continue@modelLoop
                        }
                        e.code == 400 && includeJsonMime -> {
                            includeJsonMime = false
                            continue@modelLoop
                        }
                        (e.code == 500 || e.code == 503) && attempt < 2 -> {
                            delay(800L * attempt)
                            continue@modelLoop
                        }
                        e.code == 429 || e.code == 404 || e.code == 500 || e.code == 503 -> {
                            lastError = TranslationException(friendlyHttpMessage(e.code, candidateModel, e.body))
                            break@modelLoop
                        }
                        else -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = e.code == 400
                            )
                        }
                    }
                } catch (e: TranslationException) {
                    throw e
                } catch (_: UnknownHostException) {
                    throw TranslationException(
                        "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                        isNetworkOffline = true
                    )
                } catch (_: SocketTimeoutException) {
                    if (attempt < 2) continue@modelLoop
                    lastError = TranslationException("Sunucu zamanında yanıt vermedi. Tekrar dene.")
                    break@modelLoop
                } catch (e: Exception) {
                    throw TranslationException("Bağlantı veya ayrıştırma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
                }
            }
        }
        throw lastError ?: TranslationException("Ücretsiz Gemini modellerine şu an ulaşılamıyor.")
    }

    private class HttpError(val code: Int, val body: String) : Exception("HTTP $code")

    private fun callApi(
        prompt: String,
        apiKey: String,
        model: String,
        thinkingLevel: String?,
        includeJsonMime: Boolean,
        client: OkHttpClient
    ): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val payload = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put(
                                "parts",
                                buildJsonArray {
                                    add(buildJsonObject { put("text", prompt) })
                                }
                            )
                        }
                    )
                }
            )
            put(
                "generationConfig",
                buildJsonObject {
                    if (includeJsonMime) {
                        put("responseMimeType", "application/json")
                    }
                    if (thinkingLevel != null) {
                        put("thinkingConfig", buildJsonObject { put("thinkingLevel", thinkingLevel) })
                    }
                }
            )
        }

        val req = Request.Builder()
            .url(endpoint)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .addHeader("Content-Type", "application/json; charset=UTF-8")
            .addHeader("x-goog-api-key", apiKey)
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw HttpError(resp.code, body)

            val root = json.parseToJsonElement(body).jsonObject
            val candidates = root["candidates"]?.jsonArray
            if (candidates.isNullOrEmpty()) {
                val blockReason = root["promptFeedback"]?.jsonObject?.optString("blockReason").orEmpty()
                throw TranslationException(
                    if (blockReason.isNotEmpty()) "İçerik filtrelendi ($blockReason)."
                    else "Model boş yanıt döndü, tekrar dene."
                )
            }
            val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            var text = ""
            for (partEl in parts) {
                val p = partEl.jsonObject
                val isThought = (p["thought"] as? JsonPrimitive)?.booleanOrNull == true
                if (!isThought && p.containsKey("text")) {
                    text = p["text"]?.jsonPrimitive?.content.orEmpty()
                }
            }
            if (text.isBlank()) throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            return text
        }
    }

    internal fun parseResult(rawText: String, cleanWord: String): WordEntry {
        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(rawText))).jsonObject
        } catch (_: Exception) {
            throw TranslationException("Yanıt anlaşılamadı, tekrar dene.")
        }

        val turkish = parsed.optString("turkish")
        if (turkish.isEmpty()) throw TranslationException("Çeviri yanıtı boş döndü, tekrar dene.")

        val level = parsed.optString("level").uppercase().take(2)
            .takeIf { it.matches(Regex("[ABC][12]")) }.orEmpty()

        val enList = mutableListOf<String>()
        val trList = mutableListOf<String>()
        val exArr = parsed["examples"]?.let { runCatching { it.jsonArray }.getOrNull() }
        if (exArr != null) {
            for (el in exArr) {
                val obj = runCatching { el.jsonObject }.getOrNull() ?: continue
                val en = obj.optString("en")
                val tr = obj.optString("tr")
                if (en.isNotEmpty()) {
                    enList.add(en)
                    trList.add(tr)
                }
            }
        }
        if (enList.isEmpty()) {
            val legacyEn = parsed.optString("exampleEn")
            val legacyTr = parsed.optString("exampleTr")
            if (legacyEn.isNotEmpty()) {
                enList.add(legacyEn)
                trList.add(legacyTr)
            }
        }

        return WordEntry(
            word = parsed.optString("word").ifEmpty { cleanWord },
            phonetic = parsed.optString("phonetic"),
            partOfSpeech = parsed.optString("partOfSpeech"),
            turkish = turkish,
            exampleEn = enList.take(2).joinToString("\n"),
            exampleTr = trList.take(2).joinToString("\n"),
            synonyms = parsed.optString("synonyms"),
            antonyms = parsed.optString("antonyms"),
            level = level
        )
    }

    internal fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun buildPrompt(cleanWord: String): String {
        val quoted = Json.encodeToString(cleanWord)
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
              "examples": [
                { "en": "first natural everyday English sentence using the word", "tr": "natural Turkish translation" },
                { "en": "second natural work/academic English sentence showing another context", "tr": "natural Turkish translation" }
              ],
              "synonyms": "up to 3 common English synonyms separated by commas (empty if none)",
              "antonyms": "up to 2 common English antonyms separated by commas (empty if none)",
              "level": "CEFR level estimate: A1, A2, B1, B2, C1 or C2"
            }
        """.trimIndent()
    }

    private fun buildStoryPrompt(words: List<String>, level: String): String {
        val quotedList = words.joinToString(", ") { Json.encodeToString(it) }
        return """
            You are an engaging English tutor for Turkish learners.
            Write a cohesive, memorable short story (110 to 160 words) at CEFR level $level.
            You MUST naturally include ALL of these target English words/phrases in the story: $quotedList.

            Return ONLY a valid JSON object (no markdown, no explanation) with these exact keys:
            {
              "title": "short catchy English title",
              "storyEn": "the English short story using all target words naturally",
              "storyTr": "natural Turkish translation of the entire story"
            }
        """.trimIndent()
    }

    private fun friendlyHttpMessage(code: Int, model: String, body: String): String {
        val apiMsg = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonObject?.optString("message").orEmpty()
        }.getOrDefault("")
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

    private fun JsonObject.optString(key: String): String =
        (this[key] as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content
            ?.trim()
            ?.let { if (it == "null") "" else it }
            .orEmpty()
}
