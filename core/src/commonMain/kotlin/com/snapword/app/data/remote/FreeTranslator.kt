package com.snapword.app.data.remote

import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.optString
import kotlinx.coroutines.CancellationException
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.lowercaseTr
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * API anahtarı gerektirmeyen ücretsiz hibrit çeviri ve sözlük motoru:
 * - Free Dictionary API (IPA, tür, örnek cümle, eş/zıt anlam)
 * - MyMemory Public REST API (EN ↔ TR çeviri)
 * İki istek paralel çalışarak bekleme süresini yarıya indirir.
 */
object FreeTranslator {

    data class DictInfo(
        val word: String,
        val phonetic: String = "",
        val partOfSpeech: String = "",
        val exampleEn: String = "",
        val synonyms: String = "",
        val antonyms: String = ""
    )

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun translate(
        rawWord: String,
        transport: HttpTransport = defaultHttpTransport()
    ): WordEntry = withContext(ioDispatcher) {
        val cleanWord = GeminiTranslator.sanitizeInput(rawWord)
        if (cleanWord.isEmpty()) {
            throw LookupException("Geçerli bir kelime seçilmedi.")
        }

        try {
            if (looksTurkish(cleanWord)) {
                return@withContext translateFromTurkish(cleanWord, transport)
            }

            val (dict, trMeaning) = coroutineScope {
                val dictDeferred = async { suspendRunCatching { fetchDictionary(cleanWord, transport) }.getOrNull() }
                val trDeferred = async { fetchMyMemory(cleanWord, "en|tr", transport) }
                dictDeferred.await() to trDeferred.await()
            }

            val enWord = dict?.word?.ifBlank { cleanWord } ?: cleanWord

            // Türkçe diakritiksiz yazılmış kelime (ör. "kalem") ise ters yönü dene
            if (dict == null && (trMeaning.isBlank() || trMeaning.equals(cleanWord, ignoreCase = true))) {
                val reverseEn = fetchMyMemory(cleanWord, "tr|en", transport)
                if (reverseEn.isNotBlank() && !reverseEn.equals(cleanWord, ignoreCase = true)) {
                    val primaryEn = reverseEn.substringBefore(',').trim()
                    val reverseDict = suspendRunCatching { fetchDictionary(primaryEn, transport) }.getOrNull()
                    val exampleTr = reverseDict?.exampleEn?.takeIf { it.isNotBlank() }
                        ?.let { suspendRunCatching { fetchMyMemory(it, "en|tr", transport) }.getOrDefault("") }
                        .orEmpty()
                    return@withContext WordEntry(
                        word = reverseDict?.word?.ifBlank { primaryEn } ?: primaryEn,
                        phonetic = reverseDict?.phonetic.orEmpty(),
                        partOfSpeech = reverseDict?.partOfSpeech.orEmpty(),
                        turkish = cleanWord.lowercaseTr(),
                        exampleEn = reverseDict?.exampleEn.orEmpty(),
                        exampleTr = exampleTr,
                        synonyms = reverseDict?.synonyms.orEmpty(),
                        antonyms = reverseDict?.antonyms.orEmpty()
                    )
                }
            }

            if (trMeaning.isBlank()) {
                throw LookupException("Ücretsiz sözlükten çeviri alınamadı, tekrar dene.")
            }

            val exampleEn = dict?.exampleEn.orEmpty()
            val exampleTr = if (exampleEn.isNotBlank()) {
                suspendRunCatching { fetchMyMemory(exampleEn, "en|tr", transport) }.getOrDefault("")
            } else ""

            WordEntry(
                word = enWord,
                phonetic = dict?.phonetic.orEmpty(),
                partOfSpeech = dict?.partOfSpeech.orEmpty(),
                turkish = trMeaning,
                exampleEn = exampleEn,
                exampleTr = exampleTr,
                synonyms = dict?.synonyms.orEmpty(),
                antonyms = dict?.antonyms.orEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            throw e
        } catch (e: NetworkException) {
            if (e.kind == NetworkException.Kind.TIMEOUT) {
                throw LookupException("Sözlük sunucusu zamanında yanıt vermedi. Tekrar dene.", isTransient = true)
            }
            if (e.isNetworkOfflineError()) {
                throw LookupException(
                    "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                    isNetworkOffline = true
                )
            }
            val safeMsg = com.snapword.app.domain.SensitiveText.redactForLogs(e.message ?: "Bilinmeyen hata")
            throw LookupException("Ücretsiz çeviri hatası: $safeMsg")
        } catch (e: Exception) {
            val safeMsg = com.snapword.app.domain.SensitiveText.redactForLogs(e.message ?: "Bilinmeyen hata")
            throw LookupException("Ücretsiz çeviri hatası: $safeMsg")
        }
    }

    private const val MAX_SENTENCE_LENGTH = 450

    suspend fun translateSentence(
        rawSentence: String,
        transport: HttpTransport = defaultHttpTransport()
    ): SentenceTranslation = withContext(ioDispatcher) {
        val normalized = rawSentence.replace(Regex("\\s+"), " ").trim()
        val wasTruncated = normalized.length > MAX_SENTENCE_LENGTH
        val clean = if (wasTruncated) {
            val cut = normalized.substring(0, MAX_SENTENCE_LENGTH)
            val lastSpace = cut.lastIndexOf(' ')
            (if (lastSpace > MAX_SENTENCE_LENGTH / 2) cut.substring(0, lastSpace) else cut).trim()
        } else {
            normalized
        }
        if (clean.isEmpty()) {
            throw LookupException("Çevrilecek geçerli bir metin bulunamadı.")
        }
        try {
            val isTurkish = looksTurkish(clean)
            val pair = if (isTurkish) "tr|en" else "en|tr"
            val translated = fetchMyMemory(clean, pair, transport)
            if (translated.isBlank()) {
                throw LookupException("Ücretsiz çeviri alınamadı, tekrar dene.")
            }
            val englishSource = if (isTurkish) translated else clean
            val keywords = TextTokenizer.extractPickableWords(englishSource, maxCount = 12)
                .filter { it.length >= 4 }
                .distinctBy { it.lowercase() }
                .take(3)
                .map { KeyWordHint(word = it, turkish = "") }
            SentenceTranslation(
                original = clean,
                translation = translated,
                keyWords = keywords,
                wasTruncated = wasTruncated
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            throw e
        } catch (e: NetworkException) {
            if (e.kind == NetworkException.Kind.TIMEOUT) {
                throw LookupException("Çeviri sunucusu zamanında yanıt vermedi. Tekrar dene.", isTransient = true)
            }
            if (e.isNetworkOfflineError()) {
                throw LookupException(
                    "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                    isNetworkOffline = true
                )
            }
            val safeMsg = com.snapword.app.domain.SensitiveText.redactForLogs(e.message ?: "Bilinmeyen hata")
            throw LookupException("Ücretsiz çeviri hatası: $safeMsg")
        } catch (e: Exception) {
            val safeMsg = com.snapword.app.domain.SensitiveText.redactForLogs(e.message ?: "Bilinmeyen hata")
            throw LookupException("Ücretsiz çeviri hatası: $safeMsg")
        }
    }

    private suspend fun translateFromTurkish(cleanTr: String, transport: HttpTransport): WordEntry {
        val enCandidate = fetchMyMemory(cleanTr, "tr|en", transport).substringBefore(',').trim()
        if (enCandidate.isEmpty()) {
            throw LookupException("Türkçe kelimenin İngilizce karşılığı bulunamadı.")
        }
        val dict = suspendRunCatching { fetchDictionary(enCandidate, transport) }.getOrNull()
        val finalEn = dict?.word?.ifBlank { enCandidate } ?: enCandidate
        val exampleEn = dict?.exampleEn.orEmpty()
        val exampleTr = if (exampleEn.isNotBlank()) {
            suspendRunCatching { fetchMyMemory(exampleEn, "en|tr", transport) }.getOrDefault("")
        } else ""
        return WordEntry(
            word = finalEn,
            phonetic = dict?.phonetic.orEmpty(),
            partOfSpeech = dict?.partOfSpeech.orEmpty(),
            turkish = cleanTr,
            exampleEn = exampleEn,
            exampleTr = exampleTr,
            synonyms = dict?.synonyms.orEmpty(),
            antonyms = dict?.antonyms.orEmpty()
        )
    }

    private suspend fun fetchMyMemory(text: String, langPair: String, transport: HttpTransport): String {
        val encoded = urlEncodeUtf8(text)
        val encodedPair = urlEncodeUtf8(langPair)
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$encodedPair"
        val body = httpGet(url, transport) ?: return ""
        return parseMyMemoryJson(body, text)
    }

    private suspend fun fetchDictionary(word: String, transport: HttpTransport): DictInfo? {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || trimmed.split(' ').size > 2) return null
        val encoded = urlEncodeUtf8(trimmed.lowercase())
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
        val body = httpGet(url, transport, ignore404 = true) ?: return null
        return runCatching { parseDictionaryJson(body, trimmed) }.getOrNull()
    }

    private suspend fun httpGet(url: String, transport: HttpTransport, ignore404: Boolean = false): String? {
        val resp = transport.execute(
            HttpRequest(
                url = url,
                method = "GET",
                headers = mapOf("Accept" to "application/json")
            )
        )
        if (resp.code == 404 && ignore404) return null
        if (!resp.isSuccessful) {
            if (ignore404) return null
            val message = if (resp.code == 429) {
                "Ücretsiz çeviri şu an yoğun. Biraz sonra tekrar dene veya Ayarlar'dan Gemini anahtarı ekle."
            } else {
                "Ücretsiz çeviri sunucusu hata döndü (HTTP ${resp.code})."
            }
            throw LookupException(
                message,
                isRateLimit = resp.code == 429,
                isTransient = resp.code >= 500
            )
        }
        return resp.body
    }

    internal fun urlEncodeUtf8(raw: String): String {
        val bytes = raw.encodeToByteArray()
        val hex = "0123456789ABCDEF"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            val ch = v.toChar()
            if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                sb.append(ch)
            } else {
                sb.append('%')
                sb.append(hex[(v ushr 4) and 0x0F])
                sb.append(hex[v and 0x0F])
            }
        }
        return sb.toString()
    }

    fun looksTurkish(text: String): Boolean =
        text.any { it in "çğıöşüÇĞİÖŞÜ" }

    fun mapPartOfSpeech(en: String): String = when (en.trim().lowercase()) {
        "noun" -> "isim"
        "verb" -> "fiil"
        "adjective" -> "sıfat"
        "adverb" -> "zarf"
        "pronoun" -> "zamir"
        "preposition" -> "edat"
        "conjunction" -> "bağlaç"
        "interjection" -> "ünlem"
        else -> en.trim()
    }

    fun parseMyMemoryJson(rawJson: String, source: String): String {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val candidates = mutableListOf<String>()

                val sourceTrimmed = source.trim()
        val isShortPhrase = sourceTrimmed.split(' ').size <= 3
        val sourceIsSingleLower = !sourceTrimmed.contains(' ') && sourceTrimmed.firstOrNull()?.isLowerCase() == true
        val maxCandidateLen = if (isShortPhrase) 140 else 600

        fun addCandidate(raw: String) {
            var clean = raw.trim().trim('"', '\'')
            if (isShortPhrase) clean = clean.trimEnd('.')
            if (clean.isEmpty()) return
            if (clean.contains("MYMEMORY WARNING", ignoreCase = true)) return
            if (isShortPhrase && clean.equals(sourceTrimmed, ignoreCase = true)) return
            if (clean.length > maxCandidateLen) return
            if (sourceIsSingleLower && clean.split(' ').size <= 2 && clean.firstOrNull()?.isUpperCase() == true) {
                clean = clean.replaceFirstChar { it.toString().lowercaseTr() }
            }
            if (candidates.none { it.equals(clean, ignoreCase = true) }) {
                candidates.add(clean)
            }
        }

        val primary = root["responseData"]?.jsonObject?.optString("translatedText").orEmpty()
        addCandidate(primary)

        val matches = root["matches"] as? JsonArray
        if (matches != null && isShortPhrase) {
            for (el in matches) {
                val m = el as? JsonObject ?: continue
                val seg = m.optString("segment")
                val trans = m.optString("translation")
                val quality = (m["quality"] as? JsonPrimitive)?.doubleOrNull ?: 0.0
                if (seg.equals(sourceTrimmed, ignoreCase = true) && quality >= 50.0 && !trans.equals(sourceTrimmed, ignoreCase = true)) {
                    addCandidate(trans)
                }
                if (candidates.size >= 3) break
            }
        }

        return if (isShortPhrase) candidates.take(3).joinToString(", ") else candidates.firstOrNull().orEmpty()
    }

    fun parseDictionaryJson(rawJson: String, fallbackWord: String): DictInfo {
        val arr = json.parseToJsonElement(rawJson).jsonArray
        if (arr.isEmpty()) return DictInfo(word = fallbackWord)
        val entry = arr[0].jsonObject
        val word = entry.optString("word").ifEmpty { fallbackWord }

        var phonetic = entry.optString("phonetic")
        if (phonetic.isEmpty()) {
            val phonetics = entry["phonetics"] as? JsonArray
            if (phonetics != null) {
                for (el in phonetics) {
                    val t = (el as? JsonObject)?.optString("text").orEmpty()
                    if (t.isNotEmpty()) {
                        phonetic = t
                        break
                    }
                }
            }
        }

        var pos = ""
        var exampleEn = ""
        val synonyms = linkedSetOf<String>()
        val antonyms = linkedSetOf<String>()

        val meanings = entry["meanings"] as? JsonArray
        if (meanings != null) {
            for (el in meanings) {
                val m = el as? JsonObject ?: continue
                if (pos.isEmpty()) pos = mapPartOfSpeech(m.optString("partOfSpeech"))
                collectStrings(m["synonyms"] as? JsonArray, synonyms, 3)
                collectStrings(m["antonyms"] as? JsonArray, antonyms, 2)
                val defs = m["definitions"] as? JsonArray
                if (defs != null) {
                    for (defEl in defs) {
                        val d = defEl as? JsonObject ?: continue
                        if (exampleEn.isEmpty()) exampleEn = d.optString("example")
                        collectStrings(d["synonyms"] as? JsonArray, synonyms, 3)
                        collectStrings(d["antonyms"] as? JsonArray, antonyms, 2)
                    }
                }
            }
        }

        return DictInfo(
            word = word,
            phonetic = phonetic,
            partOfSpeech = pos,
            exampleEn = exampleEn,
            synonyms = synonyms.joinToString(", "),
            antonyms = antonyms.joinToString(", ")
        )
    }

    private fun collectStrings(arr: JsonArray?, target: MutableSet<String>, limit: Int) {
        if (arr == null) return
        for (el in arr) {
            val s = (el as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim().orEmpty()
            if (s.isNotEmpty() && target.size < limit) target.add(s)
        }
    }
}
