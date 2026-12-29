package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

@Entity(
    tableName = "words",
    indices = [
        Index(value = ["word_lower"], unique = true),
        Index(value = ["due_at"]),
        Index(value = ["search_norm"]),
        Index(value = ["suspended", "due_at"])
    ]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "word") val word: String,
    @ColumnInfo(name = "word_lower") val wordLower: String,
    @ColumnInfo(name = "phonetic") val phonetic: String = "",
    @ColumnInfo(name = "part_of_speech") val partOfSpeech: String = "",
    @ColumnInfo(name = "turkish") val turkish: String,
    @ColumnInfo(name = "example_en") val exampleEn: String = "",
    @ColumnInfo(name = "example_tr") val exampleTr: String = "",
    @ColumnInfo(name = "synonyms") val synonyms: String = "",
    @ColumnInfo(name = "antonyms") val antonyms: String = "",
    @ColumnInfo(name = "level") val level: String = "",
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "tags") val tags: String = "",
    @ColumnInfo(name = "search_norm") val searchNorm: String = "",
    @ColumnInfo(name = "learned") val learned: Boolean = false,
    @ColumnInfo(name = "lookup_count") val lookupCount: Int = 1,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "srs_interval") val srsInterval: Int = 0,
    @ColumnInfo(name = "srs_ease") val srsEase: Double = Srs.DEFAULT_EASE,
    @ColumnInfo(name = "srs_reps") val srsReps: Int = 0,
    @ColumnInfo(name = "due_at") val dueAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_reviewed_at") val lastReviewedAt: Long = 0L,
    @ColumnInfo(name = "correct_count") val correctCount: Int = 0,
    @ColumnInfo(name = "wrong_count") val wrongCount: Int = 0,
    @ColumnInfo(name = "enrich_state", defaultValue = "'DONE'") val enrichState: String = WordEntry.ENRICH_DONE,
    @ColumnInfo(name = "suspended", defaultValue = "0") val suspended: Boolean = false,
    @ColumnInfo(name = "context_sentence", defaultValue = "''") val contextSentence: String = "",
    @ColumnInfo(name = "content_at", defaultValue = "0") val contentAt: Long = 0L,
    @ColumnInfo(name = "personal_at", defaultValue = "0") val personalAt: Long = 0L,
    @ColumnInfo(name = "srs_at", defaultValue = "0") val srsAt: Long = 0L
) {
    fun toDomain(): WordEntry = WordEntry(
        id = id,
        word = word,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        turkish = turkish,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms,
        level = level,
        note = note,
        tags = tags,
        learned = learned,
        lookupCount = lookupCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        srsInterval = srsInterval,
        srsEase = srsEase,
        srsReps = srsReps,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        correctCount = correctCount,
        wrongCount = wrongCount,
        contextSentence = contextSentence,
        suspended = suspended,
        enrichState = enrichState,
        contentAt = contentAt,
        personalAt = personalAt,
        srsAt = srsAt
    )
}

fun WordEntry.toEntity(): WordEntity = WordEntity(
    id = id,
    word = word.trim(),
    wordLower = SearchFold.normalizeKey(word),
    phonetic = phonetic.trim(),
    partOfSpeech = partOfSpeech.trim(),
    turkish = turkish.trim(),
    exampleEn = exampleEn.trim(),
    exampleTr = exampleTr.trim(),
    synonyms = synonyms.trim(),
    antonyms = antonyms.trim(),
    level = level.trim(),
    note = note.trim(),
    tags = tags.trim(),
    searchNorm = SearchFold.buildSearchNorm(word, turkish, note, tags, synonyms),
    learned = learned,
    lookupCount = lookupCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    srsInterval = srsInterval,
    srsEase = srsEase,
    srsReps = srsReps,
    dueAt = dueAt,
    lastReviewedAt = lastReviewedAt,
    correctCount = correctCount,
    wrongCount = wrongCount,
    enrichState = enrichState,
    suspended = suspended,
    contextSentence = contextSentence.trim(),
    contentAt = contentAt,
    personalAt = personalAt,
    srsAt = srsAt
)
