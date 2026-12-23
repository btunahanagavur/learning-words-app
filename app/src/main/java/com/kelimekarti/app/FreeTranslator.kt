package com.kelimekarti.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale

/**
 * API anahtarı gerektirmeyen ücretsiz hibrit çeviri ve sözlük motoru:
 * - MyMemory Public REST API (EN ↔ TR çeviri)
 * - Free Dictionary API (IPA okunuş, tür, örnek cümle, eş/zıt anlam)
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

    fun translate(rawWord: String): WordEntry {
        val cleanWord = GeminiTranslator.sanitizeInput(rawWord)
        if (cleanWord.isEmpty()) {
            throw GeminiTranslator.TranslationException("Geçerli bir kelime seçilmedi.")
        }

        try {
            if (looksTurkish(cleanWord)) {
                return translateFromTurkish(cleanWord)
            }

            val dict = fetchDictionary(cleanWord)
            val enWord = dict?.word?.ifBlank { cleanWord } ?: cleanWord
            val trMeaning = fetchMyMemory(enWord, "en|tr")

            // Türkçe diakritiksiz yazılmış kelime (ör. "kalem", "bilgisayar") ise ters yönü dene
            if (dict == null && (trMeaning.isBlank() || trMeaning.equals(cleanWord, ignoreCase = true))) {
                val reverseEn = fetchMyMemory(cleanWord, "tr|en")
                if (reverseEn.isNotBlank() && !reverseEn.equals(cleanWord, ignoreCase = true)) {
                    val primaryEn = reverseEn.substringBefore(',').trim()
                    val reverseDict = fetchDictionary(primaryEn)
                    val exampleTr = reverseDict?.exampleEn?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { fetchMyMemory(it, "en|tr") }.getOrDefault("") }
                        .orEmpty()
                    return WordEntry(
                        word = reverseDict?.word?.ifBlank { primaryEn } ?: primaryEn,
                        phonetic = reverseDict?.phonetic.orEmpty(),
                        partOfSpeech = reverseDict?.partOfSpeech.orEmpty(),
                        turkish = cleanWord.replaceFirstChar { it.lowercase(Locale("tr", "TR")) },
                        exampleEn = reverseDict?.exampleEn.orEmpty(),
                        exampleTr = exampleTr,
                        synonyms = reverseDict?.synonyms.orEmpty(),
                        antonyms = reverseDict?.antonyms.orEmpty()
                    )
                }
            }

            if (trMeaning.isBlank()) {
                throw GeminiTranslator.TranslationException("Ücretsiz sözlükten çeviri alınamadı, tekrar dene.")
            }

            val exampleEn = dict?.exampleEn.orEmpty()
            val exampleTr = if (exampleEn.isNotBlank()) {
                runCatching { fetchMyMemory(exampleEn, "en|tr") }.getOrDefault("")
            } else ""

            return WordEntry(
                word = enWord,
                phonetic = dict?.phonetic.orEmpty(),
                partOfSpeech = dict?.partOfSpeech.orEmpty(),
                turkish = trMeaning,
                exampleEn = exampleEn,
                exampleTr = exampleTr,
                synonyms = dict?.synonyms.orEmpty(),
                antonyms = dict?.antonyms.orEmpty()
            )
        } catch (e: GeminiTranslator.TranslationException) {
            throw e
        } catch (_: UnknownHostException) {
            throw GeminiTranslator.TranslationException(
                "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                isNetworkOffline = true
            )
        } catch (_: SocketTimeoutException) {
            throw GeminiTranslator.TranslationException("Sözlük sunucusu zamanında yanıt vermedi. Tekrar dene.")
        } catch (e: Exception) {
            throw GeminiTranslator.TranslationException("Ücretsiz çeviri hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private fun translateFromTurkish(cleanTr: String): WordEntry {
        val enCandidate = fetchMyMemory(cleanTr, "tr|en").substringBefore(',').trim()
        if (enCandidate.isEmpty()) {
            throw GeminiTranslator.TranslationException("Türkçe kelimenin İngilizce karşılığı bulunamadı.")
        }
        val dict = fetchDictionary(enCandidate)
        val finalEn = dict?.word?.ifBlank { enCandidate } ?: enCandidate
        val exampleEn = dict?.exampleEn.orEmpty()
        val exampleTr = if (exampleEn.isNotBlank()) {
            runCatching { fetchMyMemory(exampleEn, "en|tr") }.getOrDefault("")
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

    private fun fetchMyMemory(text: String, langPair: String): String {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val encodedPair = URLEncoder.encode(langPair, "UTF-8")
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$encodedPair"
        val body = httpGet(url) ?: return ""
        return parseMyMemoryJson(body, text)
    }

    private fun fetchDictionary(word: String): DictInfo? {
        val trimmed = word.trim()
        // Free Dictionary API çoğunlukla tek kelimelerde sonuç verir; 3+ kelimede boşuna çağırma
        if (trimmed.isEmpty() || trimmed.split(' ').size > 2) return null
        val encoded = URLEncoder.encode(trimmed.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
        val body = httpGet(url, ignore404 = true) ?: return null
        return runCatching { parseDictionaryJson(body, trimmed) }.getOrNull()
    }

    private fun httpGet(url: String, ignore404: Boolean = false): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code == 404 && ignore404) return null
            if (code !in 200..299) {
                if (ignore404) return null
                throw GeminiTranslator.TranslationException("Ücretsiz çeviri sunucusu hata döndü (HTTP $code).")
            }
            return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    internal fun looksTurkish(text: String): Boolean =
        text.any { it in "çğıöşüÇĞİÖŞÜ" }

    internal fun mapPartOfSpeech(en: String): String = when (en.trim().lowercase(Locale.ROOT)) {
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

    internal fun parseMyMemoryJson(json: String, source: String): String {
        val root = JSONObject(json)
        val candidates = mutableListOf<String>()

        fun addCandidate(raw: String) {
            val clean = raw.trim().trim('.', '"', '\'')
            if (clean.isEmpty()) return
            if (clean.equals("MYMEMORY WARNING", ignoreCase = true) || clean.contains("MYMEMORY WARNING", ignoreCase = true)) return
            if (clean.length > 140) return
            if (candidates.none { it.equals(clean, ignoreCase = true) }) {
                candidates.add(clean)
            }
        }

        val primary = root.optJSONObject("responseData")?.optString("translatedText", "").orEmpty()
        addCandidate(primary)

        val matches = root.optJSONArray("matches")
        if (matches != null && source.split(' ').size <= 3) {
            for (i in 0 until matches.length()) {
                val m = matches.optJSONObject(i) ?: continue
                val seg = m.optString("segment", "").trim()
                val trans = m.optString("translation", "").trim()
                val quality = m.optDouble("quality", 0.0)
                if (seg.equals(source.trim(), ignoreCase = true) && quality >= 50.0 && !trans.equals(source.trim(), ignoreCase = true)) {
                    addCandidate(trans)
                }
                if (candidates.size >= 3) break
            }
        }

        return candidates.take(3).joinToString(", ")
    }

    internal fun parseDictionaryJson(json: String, fallbackWord: String): DictInfo {
        val arr = JSONArray(json)
        if (arr.length() == 0) return DictInfo(word = fallbackWord)
        val entry = arr.getJSONObject(0)
        val word = entry.optString("word", fallbackWord).trim().ifEmpty { fallbackWord }

        var phonetic = entry.optString("phonetic", "").trim()
        if (phonetic.isEmpty()) {
            val phonetics = entry.optJSONArray("phonetics")
            if (phonetics != null) {
                for (i in 0 until phonetics.length()) {
                    val t = phonetics.optJSONObject(i)?.optString("text", "").orEmpty().trim()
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

        val meanings = entry.optJSONArray("meanings")
        if (meanings != null) {
            for (i in 0 until meanings.length()) {
                val m = meanings.optJSONObject(i) ?: continue
                if (pos.isEmpty()) {
                    pos = mapPartOfSpeech(m.optString("partOfSpeech", ""))
                }
                m.optJSONArray("synonyms")?.let { sy ->
                    for (j in 0 until sy.length()) {
                        val s = sy.optString(j).trim()
                        if (s.isNotEmpty() && synonyms.size < 3) synonyms.add(s)
                    }
                }
                m.optJSONArray("antonyms")?.let { an ->
                    for (j in 0 until an.length()) {
                        val a = an.optString(j).trim()
                        if (a.isNotEmpty() && antonyms.size < 2) antonyms.add(a)
                    }
                }
                val defs = m.optJSONArray("definitions")
                if (defs != null) {
                    for (j in 0 until defs.length()) {
                        val d = defs.optJSONObject(j) ?: continue
                        if (exampleEn.isEmpty()) {
                            exampleEn = d.optString("example", "").trim()
                        }
                        d.optJSONArray("synonyms")?.let { sy ->
                            for (k in 0 until sy.length()) {
                                val s = sy.optString(k).trim()
                                if (s.isNotEmpty() && synonyms.size < 3) synonyms.add(s)
                            }
                        }
                        d.optJSONArray("antonyms")?.let { an ->
                            for (k in 0 until an.length()) {
                                val a = an.optString(k).trim()
                                if (a.isNotEmpty() && antonyms.size < 2) antonyms.add(a)
                            }
                        }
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
}
