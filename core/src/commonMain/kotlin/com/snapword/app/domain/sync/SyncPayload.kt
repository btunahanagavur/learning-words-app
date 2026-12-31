package com.snapword.app.domain.sync

import com.snapword.app.data.local.DeletedWordRecord
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class SyncPartDto(
    val json: String,
    val at: Long
)

@Serializable
data class SyncWordDto(
    val key: String,
    val parts: Map<String, SyncPartDto> = emptyMap(),
    val deletedAt: Long = 0L
) {
    fun toSyncWord(): SyncWord = SyncWord(
        key = key,
        parts = parts.mapValues { (_, p) -> Part(p.json, p.at) },
        deletedAt = deletedAt
    )

    companion object {
        fun from(word: SyncWord): SyncWordDto = SyncWordDto(
            key = word.key,
            parts = word.parts.entries
                .sortedBy { it.key }
                .associate { (k, v) -> k to SyncPartDto(v.json, v.at) },
            deletedAt = word.deletedAt
        )
    }
}

@Serializable
data class WordContentPart(
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val turkish: String = "",
    val exampleEn: String = "",
    val exampleTr: String = "",
    val synonyms: String = "",
    val antonyms: String = "",
    val level: String = "",
    val contextSentence: String = "",
    val enrichState: String = WordEntry.ENRICH_DONE,
    val createdAt: Long = 0L
)

@Serializable
data class WordPersonalPart(
    val note: String = "",
    val tags: String = ""
)

@Serializable
data class WordSrsPart(
    val learned: Boolean = false,
    val suspended: Boolean = false,
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = 0L,
    val lastReviewedAt: Long = 0L
)

@Serializable
data class SyncWordCounters(
    val lookupCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
)

@Serializable
data class SyncReviewDto(
    val wordKey: String,
    val reviewedAt: Long,
    val correct: Boolean,
    val kind: String = "review",
    val grade: String = "",
    val prevInterval: Int = 0,
    val ease: Double = Srs.DEFAULT_EASE,
    val undone: Boolean = false
)

@Serializable
data class SyncPackMeta(
    val uid: String,
    val name: String,
    val srcLang: String = "en",
    val dstLang: String = "tr",
    val createdAt: Long = 0L,
    val examDay: Long = 0L,
    val examStartDay: Long = 0L,
    val classId: String = "",
    val updatedAt: Long = 0L,
    val deletedAt: Long = 0L,
    val dailyNew: Int = 0
) {
    val isDeleted: Boolean get() = deletedAt > 0L && deletedAt >= updatedAt
}

@Serializable
data class PackWordContentPart(
    val packUid: String,
    val wordKey: String,
    val position: Int = 0,
    val word: String,
    val meaning: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val exampleSource: String = "",
    val exampleTarget: String = ""
)

@Serializable
data class PackWordSrsPart(
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val learned: Boolean = false
)

@Serializable
data class SyncPackWordCounters(
    val correctCount: Int = 0,
    val wrongCount: Int = 0
)

@Serializable
data class SyncPackReviewDto(
    val packUid: String,
    val wordKey: String,
    val reviewedAt: Long,
    val correct: Boolean
)

/**
 * Bulut eşitleme belgesi (`format = 1`).
 * Hiçbir zaman API anahtarı, ayarlar, `lookup_events` veya `class_results` içermez.
 */
@Serializable
data class SyncDocument(
    val format: Int = CURRENT_FORMAT,
    val deviceId: String,
    val deviceName: String = "",
    val platform: String = "",
    val exportedAt: Long = 0L,
    val words: List<SyncWordDto> = emptyList(),
    val counters: Map<String, SyncWordCounters> = emptyMap(),
    val reviews: List<SyncReviewDto> = emptyList(),
    val packs: List<SyncPackMeta> = emptyList(),
    val packWords: List<SyncWordDto> = emptyList(),
    val packCounters: Map<String, SyncPackWordCounters> = emptyMap(),
    val packReviews: List<SyncPackReviewDto> = emptyList()
) {
    companion object {
        const val CURRENT_FORMAT = 1
    }
}

data class LocalWordSyncData(
    val words: List<WordEntry>,
    val reviews: List<ReviewRecord>,
    val deletedWords: List<DeletedWordRecord>
)

data class LocalPackSyncData(
    val packs: List<Pack>,
    val wordsByPackId: Map<Long, List<PackWord>>,
    val reviewsByPackId: Map<Long, List<PackReview>>,
    val marks: Map<String, com.snapword.app.domain.PackSyncMark> = emptyMap()
)

data class MergedSyncState(
    val words: Map<String, SyncWord>,
    val counters: Map<String, SyncWordCounters>,
    val reviews: List<SyncReviewDto>,
    val packs: List<SyncPackMeta>,
    val packWords: Map<String, SyncWord>,
    val packCounters: Map<String, SyncPackWordCounters>,
    val packReviews: List<SyncPackReviewDto>
)

sealed interface SyncDecodeResult {
    data class Ok(val doc: SyncDocument) : SyncDecodeResult
    data class UpdateRequired(val foundFormat: Int) : SyncDecodeResult
    data object Invalid : SyncDecodeResult
}

object SyncPayload {
    const val PART_CONTENT = "content"
    const val PART_PERSONAL = "personal"
    const val PART_SRS = "srs"

    val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encodeJson(doc: SyncDocument): String = json.encodeToString(doc)

    fun decodeJson(raw: String): SyncDecodeResult {
        val elem = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: return SyncDecodeResult.Invalid
        val fmt = elem["format"]?.jsonPrimitive?.intOrNull ?: return SyncDecodeResult.Invalid
        if (fmt > SyncDocument.CURRENT_FORMAT) {
            return SyncDecodeResult.UpdateRequired(fmt)
        }
        val doc = runCatching { json.decodeFromString<SyncDocument>(raw) }.getOrNull()
            ?: return SyncDecodeResult.Invalid
        return SyncDecodeResult.Ok(doc)
    }

    fun encodeWordContent(part: WordContentPart): String = json.encodeToString(part)
    fun decodeWordContent(raw: String): WordContentPart? = runCatching { json.decodeFromString<WordContentPart>(raw) }.getOrNull()

    fun encodeWordPersonal(part: WordPersonalPart): String = json.encodeToString(part)
    fun decodeWordPersonal(raw: String): WordPersonalPart? = runCatching { json.decodeFromString<WordPersonalPart>(raw) }.getOrNull()

    fun encodeWordSrs(part: WordSrsPart): String = json.encodeToString(part)
    fun decodeWordSrs(raw: String): WordSrsPart? = runCatching { json.decodeFromString<WordSrsPart>(raw) }.getOrNull()

    fun encodePackWordContent(part: PackWordContentPart): String = json.encodeToString(part)
    fun decodePackWordContent(raw: String): PackWordContentPart? =
        runCatching { json.decodeFromString<PackWordContentPart>(raw) }.getOrNull()

    fun encodePackWordSrs(part: PackWordSrsPart): String = json.encodeToString(part)
    fun decodePackWordSrs(raw: String): PackWordSrsPart? =
        runCatching { json.decodeFromString<PackWordSrsPart>(raw) }.getOrNull()

    fun buildDocument(
        deviceId: String,
        deviceName: String,
        platform: String,
        exportedAt: Long,
        localWords: LocalWordSyncData,
        localPacks: LocalPackSyncData = LocalPackSyncData(emptyList(), emptyMap(), emptyMap())
    ): SyncDocument {
        val deletedByKey = localWords.deletedWords.associate { SearchFold.normalizeKey(it.wordLower) to it.deletedAt }
        val wordIdToKey = HashMap<Long, String>(localWords.words.size)
        val syncWords = LinkedHashMap<String, SyncWordDto>()
        val counters = LinkedHashMap<String, SyncWordCounters>()

        for (w in localWords.words) {
            val key = SearchFold.normalizeKey(w.word)
            if (key.isEmpty()) continue
            wordIdToKey[w.id] = key
            val contentAt = w.contentAt.takeIf { it > 0L } ?: maxOf(w.updatedAt, w.createdAt)
            val personalAt = w.personalAt.takeIf { it > 0L } ?: maxOf(w.updatedAt, w.createdAt)
            val srsAt = w.srsAt.takeIf { it > 0L } ?: maxOf(w.lastReviewedAt, w.createdAt)
            val parts = linkedMapOf(
                PART_CONTENT to SyncPartDto(
                    json = encodeWordContent(
                        WordContentPart(
                            word = w.word,
                            phonetic = w.phonetic,
                            partOfSpeech = w.partOfSpeech,
                            turkish = w.turkish,
                            exampleEn = w.exampleEn,
                            exampleTr = w.exampleTr,
                            synonyms = w.synonyms,
                            antonyms = w.antonyms,
                            level = w.level,
                            contextSentence = w.contextSentence,
                            enrichState = w.enrichState,
                            createdAt = w.createdAt
                        )
                    ),
                    at = contentAt
                ),
                PART_PERSONAL to SyncPartDto(
                    json = encodeWordPersonal(WordPersonalPart(note = w.note, tags = w.tags)),
                    at = personalAt
                ),
                PART_SRS to SyncPartDto(
                    json = encodeWordSrs(
                        WordSrsPart(
                            learned = w.learned,
                            suspended = w.suspended,
                            srsInterval = w.srsInterval,
                            srsEase = w.srsEase,
                            srsReps = w.srsReps,
                            dueAt = w.dueAt,
                            lastReviewedAt = w.lastReviewedAt
                        )
                    ),
                    at = srsAt
                )
            )
            syncWords[key] = SyncWordDto(
                key = key,
                parts = parts,
                deletedAt = deletedByKey[key] ?: 0L
            )
            counters[key] = SyncWordCounters(
                lookupCount = w.lookupCount,
                correctCount = w.correctCount,
                wrongCount = w.wrongCount
            )
        }

        for ((key, delAt) in deletedByKey) {
            if (key.isNotEmpty() && key !in syncWords) {
                syncWords[key] = SyncWordDto(key = key, parts = emptyMap(), deletedAt = delAt)
            }
        }

        val syncReviews = localWords.reviews.mapNotNull { r ->
            val key = wordIdToKey[r.wordId] ?: return@mapNotNull null
            SyncReviewDto(
                wordKey = key,
                reviewedAt = r.reviewedAt,
                correct = r.correct,
                kind = r.kind.ifBlank { "review" },
                grade = r.grade,
                prevInterval = r.prevInterval,
                ease = r.ease,
                undone = r.undone
            )
        }.sortedWith(compareBy({ it.wordKey }, { it.reviewedAt }, { it.kind }))

        val packMetas = mutableListOf<SyncPackMeta>()
        val packWords = LinkedHashMap<String, SyncWordDto>()
        val packCounters = LinkedHashMap<String, SyncPackWordCounters>()
        val packReviews = mutableListOf<SyncPackReviewDto>()

        for (pack in localPacks.packs) {
            val uid = pack.uid.trim()
            if (uid.isEmpty()) continue
            val updatedAt = localPacks.marks[com.snapword.app.domain.PackSyncMark.pack(uid)]?.updatedAt?.takeIf { it > 0L } ?: pack.createdAt
            packMetas += SyncPackMeta(
                uid = uid,
                name = pack.name,
                srcLang = pack.srcLang,
                dstLang = pack.dstLang,
                createdAt = pack.createdAt,
                examDay = pack.examDay,
                examStartDay = pack.examStartDay,
                classId = pack.classId,
                updatedAt = updatedAt,
                deletedAt = 0L,
                dailyNew = pack.dailyNew
            )
            val words = localPacks.wordsByPackId[pack.id].orEmpty()
            val pwIdToKey = HashMap<Long, String>(words.size)
            for (pw in words) {
                val wk = pw.wordKey.ifBlank { SearchFold.normalizeKey(pw.word) }
                if (wk.isEmpty()) continue
                pwIdToKey[pw.id] = wk
                val compositeKey = "$uid/$wk"
                packWords[compositeKey] = SyncWordDto(
                    key = compositeKey,
                    parts = linkedMapOf(
                        PART_CONTENT to SyncPartDto(
                            json = encodePackWordContent(
                                PackWordContentPart(
                                    packUid = uid,
                                    wordKey = wk,
                                    position = pw.position,
                                    word = pw.word,
                                    meaning = pw.meaning,
                                    phonetic = pw.phonetic,
                                    partOfSpeech = pw.partOfSpeech,
                                    exampleSource = pw.exampleSource,
                                    exampleTarget = pw.exampleTarget
                                )
                            ),
                            at = localPacks.marks[com.snapword.app.domain.PackSyncMark.content(uid, wk)]?.updatedAt?.takeIf { it > 0L }
                                ?: pack.createdAt.takeIf { it > 0L } ?: 1L
                        ),
                        PART_SRS to SyncPartDto(
                            json = encodePackWordSrs(
                                PackWordSrsPart(
                                    srsInterval = pw.srsInterval,
                                    srsEase = pw.srsEase,
                                    srsReps = pw.srsReps,
                                    dueAt = pw.dueAt,
                                    lastReviewedAt = pw.lastReviewedAt,
                                    learned = pw.learned
                                )
                            ),
                            at = localPacks.marks[com.snapword.app.domain.PackSyncMark.srs(uid, wk)]?.updatedAt?.takeIf { it > 0L } ?: pw.lastReviewedAt
                        )
                    )
                )
                packCounters[compositeKey] = SyncPackWordCounters(
                    correctCount = pw.correctCount,
                    wrongCount = pw.wrongCount
                )
            }
            for (pr in localPacks.reviewsByPackId[pack.id].orEmpty()) {
                val wk = pwIdToKey[pr.packWordId] ?: continue
                packReviews += SyncPackReviewDto(
                    packUid = uid,
                    wordKey = wk,
                    reviewedAt = pr.reviewedAt,
                    correct = pr.correct
                )
            }
        }

        // Silinen paketler ve paketten çıkarılan kelimeler
        val livePacks = packMetas.mapTo(HashSet()) { it.uid }
        for (m in localPacks.marks.values) {
            if (m.deletedAt <= 0L || m.deletedAt < m.updatedAt) continue
            val id = m.key.substring(2)
            if (m.key.startsWith("p|") && id !in livePacks) {
                packMetas += SyncPackMeta(uid = id, name = "", updatedAt = m.updatedAt, deletedAt = m.deletedAt)
            } else if (m.key.startsWith("c|") && id !in packWords && id.substringBefore('/') in livePacks) {
                packWords[id] = SyncWordDto(key = id, deletedAt = m.deletedAt)
            }
        }

        return SyncDocument(
            format = SyncDocument.CURRENT_FORMAT,
            deviceId = deviceId,
            deviceName = deviceName,
            platform = platform,
            exportedAt = exportedAt,
            words = syncWords.values.sortedBy { it.key },
            counters = counters.entries.sortedBy { it.key }.associate { it.key to it.value },
            reviews = syncReviews,
            packs = packMetas.sortedBy { it.uid },
            packWords = packWords.values.sortedBy { it.key },
            packCounters = packCounters.entries.sortedBy { it.key }.associate { it.key to it.value },
            packReviews = packReviews.sortedWith(compareBy({ it.packUid }, { it.wordKey }, { it.reviewedAt }))
        )
    }

    fun mergeDocuments(local: SyncDocument, remotes: List<SyncDocument>): MergedSyncState {
        val allDocs = listOf(local) + remotes
        val mergedWords = SyncMerge.mergeAll(allDocs.map { doc -> doc.words.map { it.toSyncWord() } })

        val mergedCounters = HashMap<String, SyncWordCounters>()
        for (doc in allDocs) {
            for ((k, v) in doc.counters) {
                val prev = mergedCounters[k]
                mergedCounters[k] = if (prev == null) {
                    v
                } else {
                    SyncWordCounters(
                        lookupCount = maxOf(prev.lookupCount, v.lookupCount),
                        correctCount = maxOf(prev.correctCount, v.correctCount),
                        wrongCount = maxOf(prev.wrongCount, v.wrongCount)
                    )
                }
            }
        }

        val reviewMap = LinkedHashMap<Triple<String, Long, String>, SyncReviewDto>()
        for (doc in allDocs) {
            for (r in doc.reviews) {
                val key = Triple(SearchFold.normalizeKey(r.wordKey), r.reviewedAt, r.kind.ifBlank { "review" })
                val prev = reviewMap[key]
                reviewMap[key] = if (prev == null) {
                    r.copy(wordKey = key.first, kind = key.third)
                } else {
                    prev.copy(
                        undone = prev.undone || r.undone,
                        grade = prev.grade.ifBlank { r.grade },
                        prevInterval = maxOf(prev.prevInterval, r.prevInterval)
                    )
                }
            }
        }

        val packMap = LinkedHashMap<String, SyncPackMeta>()
        for (doc in allDocs) {
            for (p in doc.packs) {
                if (p.uid.isBlank()) continue
                val prev = packMap[p.uid]
                if (prev == null) {
                    packMap[p.uid] = p
                } else {
                    val winner = if (p.updatedAt > prev.updatedAt || (p.updatedAt == prev.updatedAt && p.name >= prev.name)) {
                        p
                    } else {
                        prev
                    }
                    packMap[p.uid] = winner.copy(
                        deletedAt = maxOf(prev.deletedAt, p.deletedAt),
                        createdAt = minOf(
                            prev.createdAt.takeIf { it > 0L } ?: p.createdAt,
                            p.createdAt.takeIf { it > 0L } ?: prev.createdAt
                        )
                    )
                }
            }
        }

        val mergedPackWords = SyncMerge.mergeAll(allDocs.map { doc -> doc.packWords.map { it.toSyncWord() } })

        val mergedPackCounters = HashMap<String, SyncPackWordCounters>()
        for (doc in allDocs) {
            for ((k, v) in doc.packCounters) {
                val prev = mergedPackCounters[k]
                mergedPackCounters[k] = if (prev == null) {
                    v
                } else {
                    SyncPackWordCounters(
                        correctCount = maxOf(prev.correctCount, v.correctCount),
                        wrongCount = maxOf(prev.wrongCount, v.wrongCount)
                    )
                }
            }
        }

        val packReviewMap = LinkedHashMap<Triple<String, String, Long>, SyncPackReviewDto>()
        for (doc in allDocs) {
            for (r in doc.packReviews) {
                val key = Triple(r.packUid, SearchFold.normalizeKey(r.wordKey), r.reviewedAt)
                if (key !in packReviewMap) {
                    packReviewMap[key] = r.copy(wordKey = key.second)
                }
            }
        }

        return MergedSyncState(
            words = mergedWords,
            counters = mergedCounters,
            reviews = reviewMap.values.sortedWith(compareBy({ it.wordKey }, { it.reviewedAt }, { it.kind })),
            packs = packMap.values.sortedBy { it.uid },
            packWords = mergedPackWords,
            packCounters = mergedPackCounters,
            packReviews = packReviewMap.values.sortedWith(compareBy({ it.packUid }, { it.wordKey }, { it.reviewedAt }))
        )
    }

    /**
     * Saf KMP RFC 1123 HTTP `Date` başlığı çözümleyici (ör. `"Wed, 30 Dec 2026 07:25:00 GMT"`).
     * `java.time` kullanmadığı için JVM ve iOS `commonMain` üzerinde birebir çalışır.
     */
    fun parseHttpDateMillis(header: String): Long? {
        val clean = header.trim()
        if (clean.isEmpty()) return null
        val afterComma = clean.substringAfter(',', clean).trim()
        val tokens = afterComma.split(' ').filter { it.isNotEmpty() }
        if (tokens.size < 5) return null
        val day = tokens[0].toIntOrNull() ?: return null
        val month = when (tokens[1].lowercase()) {
            "jan" -> 1
            "feb" -> 2
            "mar" -> 3
            "apr" -> 4
            "may" -> 5
            "jun" -> 6
            "jul" -> 7
            "aug" -> 8
            "sep" -> 9
            "oct" -> 10
            "nov" -> 11
            "dec" -> 12
            else -> return null
        }
        val year = tokens[2].toIntOrNull() ?: return null
        val timeParts = tokens[3].split(':')
        if (timeParts.size != 3) return null
        val hour = timeParts[0].toIntOrNull() ?: return null
        val minute = timeParts[1].toIntOrNull() ?: return null
        val second = timeParts[2].toIntOrNull() ?: return null
        val tz = tokens[4].uppercase()
        if (tz != "GMT" && tz != "UTC") return null
        if (day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..60) return null
        val epochDays = daysFromCivil(year, month, day)
        return ((epochDays * 86_400L) + hour * 3_600L + minute * 60L + second) * 1_000L
    }

    // Howard Hinnant civil-from/to-days (1970-01-01 = 0)
    private fun daysFromCivil(yRaw: Int, m: Int, d: Int): Long {
        val y = (yRaw - if (m <= 2) 1 else 0).toLong()
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val mp = m + if (m > 2) -3 else 9
        val doy = (153L * mp + 2L) / 5L + d - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146_097L + doe - 719_468L
    }
}
