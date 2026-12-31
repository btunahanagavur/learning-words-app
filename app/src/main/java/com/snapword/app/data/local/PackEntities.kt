package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.Srs

@Entity(tableName = "packs")
data class PackEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "src_lang") val srcLang: String = "en",
    @ColumnInfo(name = "dst_lang") val dstLang: String = "tr",
    @ColumnInfo(name = "created_at") val createdAt: Long = 0L,
    @ColumnInfo(name = "exam_day", defaultValue = "0") val examDay: Long = 0L,
    @ColumnInfo(name = "exam_start_day", defaultValue = "0") val examStartDay: Long = 0L,
    @ColumnInfo(name = "class_id", defaultValue = "''") val classId: String = "",
    @ColumnInfo(name = "uid", defaultValue = "''") val uid: String = "",
    @ColumnInfo(name = "daily_new", defaultValue = "0") val dailyNew: Int = 0
) {
    fun toDomain(): Pack = Pack(
        id = id,
        name = name,
        srcLang = srcLang,
        dstLang = dstLang,
        createdAt = createdAt,
        examDay = examDay,
        examStartDay = examStartDay,
        classId = classId,
        uid = uid,
        dailyNew = dailyNew
    )
}

fun Pack.toEntity(): PackEntity = PackEntity(
    id = id,
    name = name,
    srcLang = srcLang,
    dstLang = dstLang,
    createdAt = createdAt,
    examDay = examDay,
    examStartDay = examStartDay,
    classId = classId,
    uid = uid,
    dailyNew = dailyNew
)

@Entity(
    tableName = "pack_words",
    indices = [
        Index(value = ["pack_id", "word_key"], unique = true)
    ]
)
data class PackWordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "pack_id") val packId: Long,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "word") val word: String,
    @ColumnInfo(name = "word_key") val wordKey: String,
    @ColumnInfo(name = "meaning") val meaning: String,
    @ColumnInfo(name = "phonetic") val phonetic: String = "",
    @ColumnInfo(name = "part_of_speech") val partOfSpeech: String = "",
    @ColumnInfo(name = "example_source") val exampleSource: String = "",
    @ColumnInfo(name = "example_target") val exampleTarget: String = "",
    @ColumnInfo(name = "srs_interval") val srsInterval: Int = 0,
    @ColumnInfo(name = "srs_ease") val srsEase: Double = Srs.DEFAULT_EASE,
    @ColumnInfo(name = "srs_reps") val srsReps: Int = 0,
    @ColumnInfo(name = "due_at") val dueAt: Long = 0L,
    @ColumnInfo(name = "last_reviewed_at") val lastReviewedAt: Long = 0L,
    @ColumnInfo(name = "learned") val learned: Boolean = false,
    @ColumnInfo(name = "correct_count") val correctCount: Int = 0,
    @ColumnInfo(name = "wrong_count") val wrongCount: Int = 0
) {
    fun toDomain(): PackWord = PackWord(
        id = id,
        packId = packId,
        position = position,
        word = word,
        wordKey = wordKey,
        meaning = meaning,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        exampleSource = exampleSource,
        exampleTarget = exampleTarget,
        srsInterval = srsInterval,
        srsEase = srsEase,
        srsReps = srsReps,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        learned = learned,
        correctCount = correctCount,
        wrongCount = wrongCount
    )
}

fun PackWord.toEntity(): PackWordEntity = PackWordEntity(
    id = id,
    packId = packId,
    position = position,
    word = word,
    wordKey = wordKey,
    meaning = meaning,
    phonetic = phonetic,
    partOfSpeech = partOfSpeech,
    exampleSource = exampleSource,
    exampleTarget = exampleTarget,
    srsInterval = srsInterval,
    srsEase = srsEase,
    srsReps = srsReps,
    dueAt = dueAt,
    lastReviewedAt = lastReviewedAt,
    learned = learned,
    correctCount = correctCount,
    wrongCount = wrongCount
)

@Entity(
    tableName = "pack_reviews",
    indices = [
        Index(value = ["reviewed_at"])
    ]
)
data class PackReviewEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "pack_word_id") val packWordId: Long,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long,
    @ColumnInfo(name = "correct") val correct: Boolean
) {
    fun toDomain(): PackReview = PackReview(id = id, packWordId = packWordId, reviewedAt = reviewedAt, correct = correct)
}

fun PackReview.toEntity(): PackReviewEntity =
    PackReviewEntity(id = id, packWordId = packWordId, reviewedAt = reviewedAt, correct = correct)
