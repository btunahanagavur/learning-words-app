package com.snapword.app.domain

import com.snapword.app.platform.nowMillis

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

data class BackupPackWord(
    val word: String,
    val meaning: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val exampleSource: String = "",
    val exampleTarget: String = "",
    val position: Int = 0,
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val learned: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
)

data class BackupPackReview(
    val wordKey: String,
    val reviewedAt: Long,
    val correct: Boolean
)

data class BackupPack(
    val name: String,
    val srcLang: String = "en",
    val dstLang: String = "tr",
    val createdAt: Long = 0L,
    val examDay: Long = 0L,
    val examStartDay: Long = 0L,
    val classId: String = "",
    val uid: String = "",
    val dailyNew: Int = 0,
    val words: List<BackupPackWord> = emptyList(),
    val reviews: List<BackupPackReview> = emptyList()
)

data class ParsedBackup(
    val words: List<WordEntry>,
    val reviews: List<BackupReview> = emptyList(),
    val packs: List<BackupPack> = emptyList(),
    val truncatedFieldCount: Int = 0
)

sealed interface VocaboltFile {
    data class PackFile(
        val name: String,
        val srcLang: String,
        val dstLang: String,
        val words: List<PackLine>,
        val truncatedFieldCount: Int = 0
    ) : VocaboltFile

    data class NotebookFile(
        val backup: ParsedBackup
    ) : VocaboltFile
}

object BackupManager {

    private const val BACKUP_VERSION = 5
    private const val PACK_FORMAT_VERSION = 1
    const val MAX_BACKUP_BYTES = 20 * 1024 * 1024
    const val MAX_BACKUP_WORDS = 50_000
    const val MAX_WORD_LEN = 120
    const val MAX_MEANING_LEN = 500
    const val MAX_EXAMPLE_LEN = 1_000
    const val MAX_NOTE_LEN = 2_000
    const val NEWER_VERSION_ERROR = "Bu dosya daha yeni bir VocaBolt ile oluşturulmuş."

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
    private data class BackupPackWordDto(
        val word: String,
        val meaning: String = "",
        val phonetic: String = "",
        val partOfSpeech: String = "",
        val exampleSource: String = "",
        val exampleTarget: String = "",
        val position: Int = 0,
        val srsInterval: Int = 0,
        val srsEase: Double = Srs.DEFAULT_EASE,
        val srsReps: Int = 0,
        val dueAt: Long = 0L,
        val lastReviewedAt: Long = 0L,
        val learned: Boolean = false,
        val correctCount: Int = 0,
        val wrongCount: Int = 0
    )

    @Serializable
    private data class BackupPackReviewDto(
        val wordKey: String,
        val reviewedAt: Long,
        val correct: Boolean
    )

    @Serializable
    private data class BackupPackDto(
        val name: String,
        val srcLang: String = "en",
        val dstLang: String = "tr",
        val createdAt: Long = 0L,
        val examDay: Long = 0L,
        val examStartDay: Long = 0L,
        val classId: String = "",
        val uid: String = "",
        val words: List<BackupPackWordDto> = emptyList(),
        val reviews: List<BackupPackReviewDto> = emptyList()
    )

    @Serializable
    private data class BackupEnvelopeDto(
        val type: String = "notebook",
        val version: Int = BACKUP_VERSION,
        val exportedAt: Long,
        val words: List<BackupWordDto>,
        val reviews: List<BackupReviewDto> = emptyList(),
        val packs: List<BackupPackDto> = emptyList()
    )

    @Serializable
    private data class SharedPackWordDto(
        val word: String,
        val meaning: String = "",
        val exampleSource: String = "",
        val exampleTarget: String = ""
    )

    @Serializable
    private data class SharedPackEnvelopeDto(
        val type: String = "pack",
        val version: Int = PACK_FORMAT_VERSION,
        val name: String,
        val srcLang: String = "en",
        val dstLang: String = "tr",
        val words: List<SharedPackWordDto>
    )

    /**
     * Başkasıyla paylaşılan .vocabolt paket dosyası (v1).
     * Kişisel not, bağlam cümlesi, ilerleme, tekrar geçmişi ve API anahtarı içermez.
     */
    fun exportPackVocabolt(pack: Pack, words: List<PackWord>): String {
        val dto = SharedPackEnvelopeDto(
            type = "pack",
            version = PACK_FORMAT_VERSION,
            name = pack.name.trim(),
            srcLang = pack.srcLang.ifBlank { "en" },
            dstLang = pack.dstLang.ifBlank { "tr" },
            words = words.sortedBy { it.position }.map { w ->
                SharedPackWordDto(
                    word = w.word,
                    meaning = w.meaning,
                    exampleSource = w.exampleSource,
                    exampleTarget = w.exampleTarget
                )
            }
        )
        return prettyJson.encodeToString(dto)
    }

    fun exportJson(
        words: List<WordEntry>,
        reviews: List<BackupReview> = emptyList(),
        now: Long = nowMillis(),
        packs: List<BackupPack> = emptyList()
    ): String {
        val dto = BackupEnvelopeDto(
            type = "notebook",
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
            },
            packs = packs.map { p ->
                BackupPackDto(
                    name = p.name,
                    srcLang = p.srcLang,
                    dstLang = p.dstLang,
                    createdAt = p.createdAt,
                    examDay = p.examDay,
                    examStartDay = p.examStartDay,
                    classId = p.classId,
                    uid = p.uid,
                    words = p.words.map { pw ->
                        BackupPackWordDto(
                            word = pw.word,
                            meaning = pw.meaning,
                            phonetic = pw.phonetic,
                            partOfSpeech = pw.partOfSpeech,
                            exampleSource = pw.exampleSource,
                            exampleTarget = pw.exampleTarget,
                            position = pw.position,
                            srsInterval = pw.srsInterval,
                            srsEase = pw.srsEase,
                            srsReps = pw.srsReps,
                            dueAt = pw.dueAt,
                            lastReviewedAt = pw.lastReviewedAt,
                            learned = pw.learned,
                            correctCount = pw.correctCount,
                            wrongCount = pw.wrongCount
                        )
                    },
                    reviews = p.reviews.map { r ->
                        BackupPackReviewDto(
                            wordKey = r.wordKey,
                            reviewedAt = r.reviewedAt,
                            correct = r.correct
                        )
                    }
                )
            }
        )
        return prettyJson.encodeToString(dto)
    }

    /** Tek "Dosya aç" girişi: .vocabolt veya .json içeriğinden türü ve sürümü kendisi algılar. */
    fun parseVocaboltFile(raw: String, now: Long = nowMillis()): VocaboltFile {
        val rawBytes = raw.encodeToByteArray().size
        require(rawBytes <= MAX_BACKUP_BYTES) { "Dosya çok büyük." }
        val trimmed = raw.trim().removePrefix("\uFEFF")
        val element = runCatching { prettyJson.parseToJsonElement(trimmed) }
            .getOrElse { throw IllegalArgumentException("Geçersiz VocaBolt dosyası.") }
        if (element is JsonArray) {
            return VocaboltFile.NotebookFile(parseBackup(trimmed, now))
        }
        val obj = element as? JsonObject
            ?: throw IllegalArgumentException("Geçersiz VocaBolt dosyası.")
        val type = obj.optRawString("type").lowercase()
        val version = obj.optInt("version", 1)

        return when (type) {
            "pack" -> {
                require(rawBytes <= PackTextParser.MAX_FILE_BYTES) { "Paket dosyası 5 MB sınırını aşıyor." }
                if (version > PACK_FORMAT_VERSION) {
                    throw IllegalArgumentException(NEWER_VERSION_ERROR)
                }
                var truncatedFields = 0
                fun cap(value: String, max: Int): String {
                    val t = value.trim()
                    return if (t.length > max) {
                        truncatedFields++
                        t.take(max)
                    } else t
                }
                val name = cap(obj.optRawString("name").ifBlank { "Paket" }, MAX_WORD_LEN)
                val srcLang = obj.optRawString("srcLang").ifBlank { "en" }.take(16)
                val dstLang = obj.optRawString("dstLang").ifBlank { "tr" }.take(16)
                val wordsArr = obj["words"] as? JsonArray
                    ?: throw IllegalArgumentException("Paket dosyasında 'words' alanı bulunamadı.")
                require(wordsArr.size <= PackTextParser.MAX_WORDS_PER_PACK) { "Paket en fazla ${PackTextParser.MAX_WORDS_PER_PACK} kelime içerebilir." }
                val words = wordsArr.mapNotNull { item ->
                    val wObj = item as? JsonObject ?: return@mapNotNull null
                    val word = cap(wObj.optRawString("word"), MAX_WORD_LEN)
                    if (word.isEmpty()) return@mapNotNull null
                    PackLine(
                        word = word,
                        meaning = cap(wObj.optRawString("meaning").ifBlank { wObj.optRawString("turkish") }, MAX_MEANING_LEN),
                        example = cap(wObj.optRawString("exampleSource").ifBlank { wObj.optRawString("exampleEn") }, MAX_EXAMPLE_LEN),
                        exampleMeaning = cap(wObj.optRawString("exampleTarget").ifBlank { wObj.optRawString("exampleTr") }, MAX_EXAMPLE_LEN)
                    )
                }
                VocaboltFile.PackFile(
                    name = name,
                    srcLang = srcLang,
                    dstLang = dstLang,
                    words = words,
                    truncatedFieldCount = truncatedFields
                )
            }
            "", "notebook" -> {
                if (version > BACKUP_VERSION) {
                    throw IllegalArgumentException(NEWER_VERSION_ERROR)
                }
                VocaboltFile.NotebookFile(parseBackup(trimmed, now))
            }
            else -> throw IllegalArgumentException(NEWER_VERSION_ERROR)
        }
    }

    /** v1/v2/v3/v4/v5 nesne (`{ "words": [...], "reviews": [...], "packs": [...] }`) veya doğrudan dizi (`[...]`) JSON yedeğini okur. */
    fun parseBackup(json: String, now: Long = nowMillis()): ParsedBackup {
        require(json.encodeToByteArray().size <= MAX_BACKUP_BYTES) { "Yedek dosyası 20 MB sınırını aşıyor." }
        val trimmed = json.trim().removePrefix("\uFEFF")
        val element = runCatching { prettyJson.parseToJsonElement(trimmed) }
            .getOrElse { throw IllegalArgumentException("Geçersiz JSON yedek dosyası.") }

        if (element is JsonObject) {
            val type = element.optRawString("type").lowercase()
            if (type.isNotEmpty() && type != "notebook") {
                throw IllegalArgumentException(NEWER_VERSION_ERROR)
            }
            val version = element.optInt("version", 1)
            if (version > BACKUP_VERSION) {
                throw IllegalArgumentException(NEWER_VERSION_ERROR)
            }
        }

        val legacy = (element as? JsonObject)?.optInt("version", 1)?.let { it < 3 } ?: true

        val arr: JsonArray = when (element) {
            is JsonObject -> element["words"]?.jsonArray
                ?: throw IllegalArgumentException("Yedek dosyasında 'words' alanı bulunamadı.")
            is JsonArray -> element
            else -> throw IllegalArgumentException("Geçersiz JSON yedek dosyası.")
        }
        require(arr.size <= MAX_BACKUP_WORDS) { "Yedek en fazla $MAX_BACKUP_WORDS kelime içerebilir." }

        var truncatedFields = 0
        fun cap(value: String, max: Int): String =
            if (value.length > max) {
                truncatedFields++
                value.take(max)
            } else value

        val words = mutableListOf<WordEntry>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val word = cap(obj.optRawString("word"), MAX_WORD_LEN)
            val turkish = cap(obj.optRawString("turkish"), MAX_MEANING_LEN)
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
                    phonetic = cap(obj.optRawString("phonetic"), MAX_WORD_LEN),
                    partOfSpeech = cap(obj.optRawString("partOfSpeech"), MAX_WORD_LEN),
                    turkish = turkish,
                    exampleEn = cap(obj.optRawString("exampleEn"), MAX_EXAMPLE_LEN),
                    exampleTr = cap(obj.optRawString("exampleTr"), MAX_EXAMPLE_LEN),
                    synonyms = cap(obj.optRawString("synonyms"), MAX_MEANING_LEN),
                    antonyms = cap(obj.optRawString("antonyms"), MAX_MEANING_LEN),
                    level = obj.optRawString("level").take(16),
                    note = cap(obj.optRawString("note"), MAX_NOTE_LEN),
                    tags = cap(obj.optRawString("tags"), MAX_MEANING_LEN),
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
                    contextSentence = cap(obj.optRawString("contextSentence"), MAX_EXAMPLE_LEN),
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
                val word = cap(obj.optRawString("word"), MAX_WORD_LEN)
                val reviewedAt = obj.optLong("reviewedAt", 0L)
                if (word.isEmpty() || reviewedAt <= 0L) continue
                val ease = obj.optDouble("ease", Srs.DEFAULT_EASE)
                    .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                val kind = obj.optRawString("kind").ifBlank { "review" }.take(32)
                reviews.add(
                    BackupReview(
                        word = word,
                        reviewedAt = reviewedAt,
                        correct = obj.optBoolean("correct", false),
                        kind = kind,
                        grade = obj.optRawString("grade").take(32),
                        prevInterval = obj.optInt("prevInterval", 0).coerceAtLeast(0),
                        ease = ease
                    )
                )
            }
        }

        val packs = mutableListOf<BackupPack>()
        val packsArr = if (element is JsonObject) element["packs"] as? JsonArray else null
        if (packsArr != null) {
            for (item in packsArr) {
                val pObj = item as? JsonObject ?: continue
                val name = cap(pObj.optRawString("name").trim(), MAX_WORD_LEN)
                if (name.isEmpty()) continue
                val srcLang = pObj.optRawString("srcLang").ifBlank { "en" }.take(16)
                val dstLang = pObj.optRawString("dstLang").ifBlank { "tr" }.take(16)
                val createdAt = pObj.optLong("createdAt", now)
                val examDay = pObj.optLong("examDay", 0L).coerceAtLeast(0L)
                val examStartDay = pObj.optLong("examStartDay", 0L).coerceAtLeast(0L)
                val classId = pObj.optRawString("classId").trim().take(64)
                val uid = pObj.optRawString("uid").trim().take(64)
                val pwArr = pObj["words"] as? JsonArray
                val pwList = mutableListOf<BackupPackWord>()
                if (pwArr != null) {
                    pwArr.forEachIndexed { idx, wItem ->
                        if (pwList.size >= MAX_BACKUP_WORDS) return@forEachIndexed
                        val wObj = wItem as? JsonObject ?: return@forEachIndexed
                        val word = cap(wObj.optRawString("word").trim(), MAX_WORD_LEN)
                        if (word.isEmpty()) return@forEachIndexed
                        val ease = wObj.optDouble("srsEase", Srs.DEFAULT_EASE)
                            .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                        pwList.add(
                            BackupPackWord(
                                word = word,
                                meaning = cap(wObj.optRawString("meaning").ifBlank { wObj.optRawString("turkish") }, MAX_MEANING_LEN),
                                phonetic = cap(wObj.optRawString("phonetic"), MAX_WORD_LEN),
                                partOfSpeech = cap(wObj.optRawString("partOfSpeech"), MAX_WORD_LEN),
                                exampleSource = cap(wObj.optRawString("exampleSource"), MAX_EXAMPLE_LEN),
                                exampleTarget = cap(wObj.optRawString("exampleTarget"), MAX_EXAMPLE_LEN),
                                position = wObj.optInt("position", idx).coerceAtLeast(0),
                                srsInterval = wObj.optInt("srsInterval", 0).coerceAtLeast(0),
                                srsEase = ease,
                                srsReps = wObj.optInt("srsReps", 0).coerceAtLeast(0),
                                dueAt = wObj.optLong("dueAt", 0L),
                                lastReviewedAt = wObj.optLong("lastReviewedAt", 0L),
                                learned = wObj.optBoolean("learned", false),
                                correctCount = wObj.optInt("correctCount", 0).coerceAtLeast(0),
                                wrongCount = wObj.optInt("wrongCount", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
                val prArr = pObj["reviews"] as? JsonArray
                val prList = mutableListOf<BackupPackReview>()
                if (prArr != null) {
                    for (rItem in prArr) {
                        val rObj = rItem as? JsonObject ?: continue
                        val wordKey = cap(rObj.optRawString("wordKey").trim(), MAX_WORD_LEN)
                        val reviewedAt = rObj.optLong("reviewedAt", 0L)
                        if (wordKey.isEmpty() || reviewedAt <= 0L) continue
                        prList.add(
                            BackupPackReview(
                                wordKey = wordKey,
                                reviewedAt = reviewedAt,
                                correct = rObj.optBoolean("correct", false)
                            )
                        )
                    }
                }
                packs.add(
                    BackupPack(
                        name = name,
                        srcLang = srcLang,
                        dstLang = dstLang,
                        createdAt = createdAt,
                        examDay = examDay,
                        examStartDay = examStartDay,
                        classId = classId,
                        uid = uid,
                        words = pwList,
                        reviews = prList
                    )
                )
            }
        }

        return ParsedBackup(
            words = words,
            reviews = reviews,
            packs = packs,
            truncatedFieldCount = truncatedFields
        )
    }

    /** v1/v2/v3/v4/v5 nesne (`{ "words": [...] }`) veya doğrudan dizi (`[...]`) formatındaki JSON yedeğini okur. */
    fun parseJson(json: String, now: Long = nowMillis()): List<WordEntry> =
        parseBackup(json, now).words

    /**
     * Düz metin / pano yedeğini ayrıştırır:
     * 1) `1. ubiquitous (sıfat) = her yerde bulunan` + sonraki `EN:` / `TR:` satırları
     * 2) `ubiquitous = her yerde bulunan`, `ubiquitous - her yerde bulunan`, `ubiquitous: her yerde bulunan`
     */
    fun parsePlainText(raw: String, now: Long = nowMillis()): List<WordEntry> {
        val result = mutableListOf<WordEntry>()
        val headerRegex = Regex("^\\s*(?:\\d+[.)]\\s*)?(.+?)\\s*(?:\\(([^)]+)\\))?\\s*(?:=|\\s-\\s|\\s–\\s|:)\\s*(.+?)\\s*$")

        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("EN:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleEn = line.substring(3).trim().take(MAX_EXAMPLE_LEN)))
                }
                continue
            }
            if (line.startsWith("TR:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleTr = line.substring(3).trim().take(MAX_EXAMPLE_LEN)))
                }
                continue
            }

            if (result.size >= MAX_BACKUP_WORDS) continue
            val m = headerRegex.matchEntire(line) ?: continue
            val word = m.groupValues[1].trim().take(MAX_WORD_LEN)
            val pos = m.groupValues[2].trim().take(MAX_WORD_LEN)
            val turkish = m.groupValues[3].trim().take(MAX_MEANING_LEN)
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

    /** Excel ve Google Sheets uyumlu UTF-8 BOM'lu RFC-4180 CSV. Formül hücreleri `'=` ile korunur. */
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
            append(cols.joinToString(",") { csvCell(it) })
            append("\r\n")
        }
    }

    /** Anki "Dosya → İçe Aktar" ile doğrudan açılabilen sekmeyle ayrılmış deste. HTML karakterleri kaçırılır. */
    fun exportAnkiTsv(words: List<WordEntry>): String = buildString {
        for (w in words) {
            val safeWord = escapeHtml(w.word)
            val safePhonetic = escapeHtml(w.phonetic)
            val front = if (w.phonetic.isNotBlank()) "$safeWord ($safePhonetic)" else safeWord
            val backParts = mutableListOf(escapeHtml(w.turkish))
            if (w.partOfSpeech.isNotBlank()) backParts.add("<i>${escapeHtml(w.partOfSpeech)}</i>")
            if (w.exampleEn.isNotBlank()) backParts.add(escapeHtml(w.exampleEn))
            if (w.exampleTr.isNotBlank()) backParts.add("<i>${escapeHtml(w.exampleTr)}</i>")
            if (w.synonyms.isNotBlank()) backParts.add("Eş anlam: ${escapeHtml(w.synonyms)}")
            if (w.note.isNotBlank()) backParts.add("Not: ${escapeHtml(w.note)}")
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

    private fun tsvEscape(value: String): String =
        value.replace("\t", " ")
            .replace("\r\n", "<br>")
            .replace("\n", "<br>")
            .replace("\r", "<br>")
}
