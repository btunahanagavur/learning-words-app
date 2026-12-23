package com.kelimekarti.app

import org.json.JSONArray
import org.json.JSONObject

/**
 * Kelime defterini JSON (tam yedek + geri yükleme), CSV, Anki TSV ve düz metin olarak dışa/içe aktarır.
 */
object BackupManager {

    private const val BACKUP_VERSION = 2

    fun exportJson(words: List<WordEntry>, now: Long = System.currentTimeMillis()): String {
        val arr = JSONArray()
        for (w in words) {
            arr.put(JSONObject().apply {
                put("word", w.word)
                put("phonetic", w.phonetic)
                put("partOfSpeech", w.partOfSpeech)
                put("turkish", w.turkish)
                put("exampleEn", w.exampleEn)
                put("exampleTr", w.exampleTr)
                put("synonyms", w.synonyms)
                put("antonyms", w.antonyms)
                put("level", w.level)
                put("note", w.note)
                put("learned", w.learned)
                put("lookupCount", w.lookupCount)
                put("createdAt", w.createdAt)
                put("updatedAt", w.updatedAt)
                put("srsInterval", w.srsInterval)
                put("srsEase", w.srsEase)
                put("srsReps", w.srsReps)
                put("dueAt", w.dueAt)
                put("lastReviewedAt", w.lastReviewedAt)
                put("correctCount", w.correctCount)
                put("wrongCount", w.wrongCount)
            })
        }
        return JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("exportedAt", now)
            put("words", arr)
        }.toString(2)
    }

    /** v2 nesne (`{ "words": [...] }`) veya doğrudan dizi (`[...]`) formatındaki JSON yedeğini okur. */
    fun parseJson(json: String, now: Long = System.currentTimeMillis()): List<WordEntry> {
        val trimmed = json.trim().removePrefix("\uFEFF")
        val arr = when {
            trimmed.startsWith("{") -> JSONObject(trimmed).getJSONArray("words")
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> throw IllegalArgumentException("Geçersiz JSON yedek dosyası.")
        }

        val result = mutableListOf<WordEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val word = obj.optString("word", "").trim()
            val turkish = obj.optString("turkish", "").trim()
            if (word.isEmpty() || turkish.isEmpty()) continue
            result.add(
                WordEntry(
                    word = word,
                    phonetic = obj.optString("phonetic", ""),
                    partOfSpeech = obj.optString("partOfSpeech", ""),
                    turkish = turkish,
                    exampleEn = obj.optString("exampleEn", ""),
                    exampleTr = obj.optString("exampleTr", ""),
                    synonyms = obj.optString("synonyms", ""),
                    antonyms = obj.optString("antonyms", ""),
                    level = obj.optString("level", ""),
                    note = obj.optString("note", ""),
                    learned = obj.optBoolean("learned", false),
                    lookupCount = obj.optInt("lookupCount", 1).coerceAtLeast(1),
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    srsInterval = obj.optInt("srsInterval", 0).coerceAtLeast(0),
                    srsEase = obj.optDouble("srsEase", Srs.DEFAULT_EASE).takeIf { !it.isNaN() && it >= 1.3 }
                        ?: Srs.DEFAULT_EASE,
                    srsReps = obj.optInt("srsReps", 0).coerceAtLeast(0),
                    dueAt = obj.optLong("dueAt", now),
                    lastReviewedAt = obj.optLong("lastReviewedAt", 0L),
                    correctCount = obj.optInt("correctCount", 0).coerceAtLeast(0),
                    wrongCount = obj.optInt("wrongCount", 0).coerceAtLeast(0)
                )
            )
        }
        return result
    }

    /** Excel ve Google Sheets uyumlu UTF-8 BOM'lu RFC-4180 CSV. */
    fun exportCsv(words: List<WordEntry>): String = buildString {
        append("\uFEFF")
        append("Word,Turkish,Phonetic,PartOfSpeech,Level,ExampleEN,ExampleTR,Synonyms,Antonyms,Note,Learned,LookupCount\r\n")
        for (w in words) {
            val cols = listOf(
                w.word,
                w.turkish,
                w.phonetic,
                w.partOfSpeech,
                w.level,
                w.exampleEn,
                w.exampleTr,
                w.synonyms,
                w.antonyms,
                w.note,
                if (w.learned) "1" else "0",
                w.lookupCount.toString()
            )
            append(cols.joinToString(",") { csvEscape(it) })
            append("\r\n")
        }
    }

    /** Anki "Dosya → İçe Aktar" ile doğrudan açılabilen sekmeyle ayrılmış deste. */
    fun exportAnkiTsv(words: List<WordEntry>): String = buildString {
        for (w in words) {
            val front = if (w.phonetic.isNotBlank()) "${w.word} (${w.phonetic})" else w.word
            val backParts = mutableListOf(w.turkish)
            if (w.partOfSpeech.isNotBlank()) backParts.add("<i>${w.partOfSpeech}</i>")
            if (w.exampleEn.isNotBlank()) backParts.add(w.exampleEn)
            if (w.exampleTr.isNotBlank()) backParts.add("<i>${w.exampleTr}</i>")
            if (w.synonyms.isNotBlank()) backParts.add("Eş anlam: ${w.synonyms}")
            if (w.note.isNotBlank()) backParts.add("Not: ${w.note}")
            val tags = buildList {
                if (w.level.isNotBlank()) add(w.level)
                add(if (w.learned) "learned" else "learning")
            }.joinToString(" ")
            append(tsvEscape(front))
            append('\t')
            append(tsvEscape(backParts.joinToString("<br>")))
            append('\t')
            append(tsvEscape(tags))
            append('\n')
        }
    }

    fun exportPlainText(words: List<WordEntry>): String {
        if (words.isEmpty()) return ""
        return buildString {
            words.forEachIndexed { index, item ->
                append("${index + 1}. ${item.word}")
                if (item.partOfSpeech.isNotBlank()) append(" (${item.partOfSpeech})")
                append(" = ${item.turkish}\n")
                if (item.exampleEn.isNotBlank()) append("   EN: ${item.exampleEn}\n")
                if (item.exampleTr.isNotBlank()) append("   TR: ${item.exampleTr}\n")
                append("\n")
            }
        }.trim()
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun tsvEscape(value: String): String =
        value.replace("\t", " ")
            .replace("\r\n", "<br>")
            .replace("\n", "<br>")
            .replace("\r", "<br>")
}
