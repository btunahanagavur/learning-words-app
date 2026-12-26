package com.snapword.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

/**
 * Kelime defterini JSON (v4 tam yedek), CSV, Anki TSV ve düz metin olarak dışa/içe aktarır.
 * Tamamen pure Kotlin + kotlinx.serialization kullanır.
 */
data class BackupReview(
    val word: String,
    val reviewedAt: Long,
    val correct: Boolean,
    val kind: String = "review",
    val grade: String = "",
    val prevInterval: Int = 0,
    val ease: Double = Srs.DEFAULT_EASE
)

data class ParsedBackup(
    val words: List<WordEntry>,
    val reviews: List<BackupReview> = emptyList()
)

object BackupManager {

    private const val BACKUP_VERSION = 4

    private val VALID_ENRICH_STATES = setOf(
        WordEntry.ENRICH_PENDING,
        WordEntry.ENRICH_DONE,
        WordEntry.ENRICH_FAILED
    )

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class BackupWordDto(
        val word: String,
        val phonetic: String = "",
        val partOfSpeech: String = "",
        val turkish: String,
        val exampleEn: String = "",
        val exampleTr: String = "",
        val synonyms: String = "",
        val antonyms: String = "",
        val level: String = "",
        val note: String = "",
        val tags: String = "",
        val learned: Boolean = false,
        val lookupCount: Int = 1,
        val createdAt: Long = 0L,
        val updatedAt: Long = 0L,
        val srsInterval: Int = 0,
        val srsEase: Double = Srs.DEFAULT_EASE,
        val srsReps: Int = 0,
        val dueAt: Long = 0L,
        val lastReviewedAt: Long = 0L,
        val correctCount: Int = 0,
        val wrongCount: Int = 0,
        val contextSentence: String = "",
        val suspended: Boolean = false,
        val enrichState: String = WordEntry.ENRICH_DONE
    )

    @Serializable
    private data class BackupReviewDto(
        val word: String,
        val reviewedAt: Long,
        val correct: Boolean,
        val kind: String = "review",
        val grade: String = "",
        val prevInterval: Int = 0,
        val ease: Double = Srs.DEFAULT_EASE
    )

    @Serializable
    private data class BackupEnvelopeDto(
        val version: Int = BACKUP_VERSION,
        val exportedAt: Long,
        val words: List<BackupWordDto>,
        val reviews: List<BackupReviewDto> = emptyList()
    )

    fun exportJson(
        words: List<WordEntry>,
        reviews: List<BackupReview> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): String {
        val dto = BackupEnvelopeDto(
            version = BACKUP_VERSION,
            exportedAt = now,
            words = words.map { w ->
                BackupWordDto(
                    word = w.word,
                    phonetic = w.phonetic,
                    partOfSpeech = w.partOfSpeech,
                    turkish = w.turkish,
                    exampleEn = w.exampleEn,
                    exampleTr = w.exampleTr,
                    synonyms = w.synonyms,
                    antonyms = w.antonyms,
                    level = w.level,
                    note = w.note,
                    tags = w.tags,
                    learned = w.learned,
                    lookupCount = w.lookupCount,
                    createdAt = w.createdAt,
                    updatedAt = w.updatedAt,
                    srsInterval = w.srsInterval,
                    srsEase = w.srsEase,
                    srsReps = w.srsReps,
                    dueAt = w.dueAt,
                    lastReviewedAt = w.lastReviewedAt,
                    correctCount = w.correctCount,
                    wrongCount = w.wrongCount,
                    contextSentence = w.contextSentence,
                    suspended = w.suspended,
                    enrichState = w.enrichState
                )
            },
            reviews = reviews.map { r ->
                BackupReviewDto(
                    word = r.word,
                    reviewedAt = r.reviewedAt,
                    correct = r.correct,
                    kind = r.kind,
                    grade = r.grade,
                    prevInterval = r.prevInterval,
                    ease = r.ease
                )
            }
        )
        return prettyJson.encodeToString(dto)
    }

    /** v1/v2/v3/v4 nesne (`{ "words": [...], "reviews": [...] }`) veya doğrudan dizi (`[...]`) JSON yedeğini okur. */
    fun parseBackup(json: String, now: Long = System.currentTimeMillis()): ParsedBackup {
        val trimmed = json.trim().removePrefix("\uFEFF")
        val element = runCatching { prettyJson.parseToJsonElement(trimmed) }
            .getOrElse { throw IllegalArgumentException("Geçersiz JSON yedek dosyası.") }

        val legacy = (element as? JsonObject)?.optInt("version", 1)?.let { it < 3 } ?: true

        val arr: JsonArray = when (element) {
            is JsonObject -> element["words"]?.jsonArray
                ?: throw IllegalArgumentException("Yedek dosyasında 'words' alanı bulunamadı.")
            is JsonArray -> element
            else -> throw IllegalArgumentException("Geçersiz JSON yedek dosyası.")
        }

        val words = mutableListOf<WordEntry>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val word = obj.optRawString("word")
            val turkish = obj.optRawString("turkish")
            if (word.isEmpty() || turkish.isEmpty()) continue
            val ease = obj.optDouble("srsEase", Srs.DEFAULT_EASE)
                .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
            val enrichState = obj.optRawString("enrichState")
                .takeIf { it in VALID_ENRICH_STATES } ?: WordEntry.ENRICH_DONE
            val learned = obj.optBoolean("learned", false)
            val reps = obj.optInt("srsReps", 0).coerceAtLeast(0)
            val due = obj.optLong("dueAt", now)
            words.add(
                WordEntry(
                    word = word,
                    phonetic = obj.optRawString("phonetic"),
                    partOfSpeech = obj.optRawString("partOfSpeech"),
                    turkish = turkish,
                    exampleEn = obj.optRawString("exampleEn"),
                    exampleTr = obj.optRawString("exampleTr"),
                    synonyms = obj.optRawString("synonyms"),
                    antonyms = obj.optRawString("antonyms"),
                    level = obj.optRawString("level"),
                    note = obj.optRawString("note"),
                    tags = obj.optRawString("tags"),
                    learned = learned,
                    lookupCount = obj.optInt("lookupCount", 1).coerceAtLeast(1),
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    srsInterval = obj.optInt("srsInterval", 0).coerceAtLeast(0),
                    srsEase = ease,
                    srsReps = if (learned) maxOf(reps, 2) else reps,
                    dueAt = if (legacy && learned && due < now) now + (words.size % 14) * Srs.DAY_MS else due,
                    lastReviewedAt = obj.optLong("lastReviewedAt", 0L),
                    correctCount = obj.optInt("correctCount", 0).coerceAtLeast(0),
                    wrongCount = obj.optInt("wrongCount", 0).coerceAtLeast(0),
                    contextSentence = obj.optRawString("contextSentence"),
                    suspended = obj.optBoolean("suspended", false),
                    enrichState = enrichState
                )
            )
        }

        val reviews = mutableListOf<BackupReview>()
        val reviewArr = if (element is JsonObject) element["reviews"] as? JsonArray else null
        if (reviewArr != null) {
            for (item in reviewArr) {
                val obj = item as? JsonObject ?: continue
                val word = obj.optRawString("word")
                val reviewedAt = obj.optLong("reviewedAt", 0L)
                if (word.isEmpty() || reviewedAt <= 0L) continue
                val ease = obj.optDouble("ease", Srs.DEFAULT_EASE)
                    .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                val kind = obj.optRawString("kind").ifBlank { "review" }
                reviews.add(
                    BackupReview(
                        word = word,
                        reviewedAt = reviewedAt,
                        correct = obj.optBoolean("correct", false),
                        kind = kind,
                        grade = obj.optRawString("grade"),
                        prevInterval = obj.optInt("prevInterval", 0).coerceAtLeast(0),
                        ease = ease
                    )
                )
            }
        }

        return ParsedBackup(words = words, reviews = reviews)
    }

    /** v1/v2/v3/v4 nesne (`{ "words": [...] }`) veya doğrudan dizi (`[...]`) formatındaki JSON yedeğini okur. */
    fun parseJson(json: String, now: Long = System.currentTimeMillis()): List<WordEntry> =
        parseBackup(json, now).words

    /**
     * Düz metin / pano yedeğini ayrıştırır:
     * 1) `1. ubiquitous (sıfat) = her yerde bulunan` + sonraki `EN:` / `TR:` satırları
     * 2) `ubiquitous = her yerde bulunan`, `ubiquitous - her yerde bulunan`, `ubiquitous: her yerde bulunan`
     */
    fun parsePlainText(raw: String, now: Long = System.currentTimeMillis()): List<WordEntry> {
        val result = mutableListOf<WordEntry>()
        val headerRegex = Regex("^\\s*(?:\\d+[.)]\\s*)?(.+?)\\s*(?:\\(([^)]+)\\))?\\s*(?:=|\\s-\\s|\\s–\\s|:)\\s*(.+?)\\s*$")

        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("EN:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleEn = line.substring(3).trim()))
                }
                continue
            }
            if (line.startsWith("TR:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleTr = line.substring(3).trim()))
                }
                continue
            }

            val m = headerRegex.matchEntire(line) ?: continue
            val word = m.groupValues[1].trim()
            val pos = m.groupValues[2].trim()
            val turkish = m.groupValues[3].trim()
            if (word.isEmpty() || turkish.isEmpty()) continue
            result.add(
                WordEntry(
                    word = word,
                    partOfSpeech = pos,
                    turkish = turkish,
                    createdAt = now,
                    updatedAt = now + 1, // T1: user-authored content; AI only fills blank fields
                    dueAt = now,
                    enrichState = WordEntry.ENRICH_PENDING
                )
            )
        }
        return result
    }

    /** Excel ve Google Sheets uyumlu UTF-8 BOM'lu RFC-4180 CSV. */
    fun exportCsv(words: List<WordEntry>): String = buildString {
        append("\uFEFF")
        append("Word,Turkish,Phonetic,PartOfSpeech,Level,ExampleEN,ExampleTR,Synonyms,Antonyms,Note,Tags,Learned,LookupCount\r\n")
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
                w.tags,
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
                w.tagList().forEach { add(it.replace(' ', '_')) }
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
