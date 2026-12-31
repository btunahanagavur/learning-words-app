package com.snapword.app.domain

import com.snapword.app.platform.nowMillis

/**
 * Günlük kelime defterinden tamamen ayrı saklanan kullanıcı kelime paketi modelleri.
 */
data class Pack(
    val id: Long = 0L,
    val name: String,
    val srcLang: String = "en",
    val dstLang: String = "tr",
    val createdAt: Long = nowMillis(),
    val examDay: Long = 0L,
    val examStartDay: Long = 0L,
    val classId: String = "",
    val uid: String = "",
    /** Kullanıcının seçtiği günlük yeni kelime sayısı. 0: otomatik. */
    val dailyNew: Int = 0
)

/**
 * Bir paketin ya da paket kelimesinin son değişiklik ve silinme zamanı.
 * Anahtarlar: `p|uid` paket bilgisi, `c|uid/kelime` içerik, `s|uid/kelime` tekrar durumu.
 */
data class PackSyncMark(val key: String, val updatedAt: Long = 0L, val deletedAt: Long = 0L) {
    companion object {
        fun pack(uid: String) = "p|$uid"
        fun content(uid: String, wordKey: String) = "c|$uid/$wordKey"
        fun srs(uid: String, wordKey: String) = "s|$uid/$wordKey"
    }
}

data class PackWord(
    val id: Long = 0L,
    val packId: Long,
    val position: Int,
    val word: String,
    val wordKey: String = SearchFold.normalizeKey(word),
    val meaning: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val exampleSource: String = "",
    val exampleTarget: String = "",
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val learned: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
) {
    val isUnseen: Boolean
        get() = lastReviewedAt == 0L && srsReps == 0 && !learned

    fun toWordEntry(): WordEntry = WordEntry(
        id = id,
        word = word,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        turkish = meaning,
        exampleEn = exampleSource,
        exampleTr = exampleTarget,
        learned = learned,
        createdAt = 0L,
        updatedAt = 0L,
        srsInterval = srsInterval,
        srsEase = srsEase,
        srsReps = srsReps,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        correctCount = correctCount,
        wrongCount = wrongCount
    )

    fun status(now: Long = nowMillis()): WordStatus = toWordEntry().status(now)
}

data class PackReview(
    val id: Long = 0L,
    val packWordId: Long,
    val reviewedAt: Long,
    val correct: Boolean
)

data class PackSummary(
    val pack: Pack,
    val totalCount: Int,
    val studiedCount: Int,
    val learnedCount: Int,
    val dueCount: Int,
    val unseenCount: Int,
    val examPlan: com.snapword.app.domain.study.ExamPlan? = null,
    val dueReviewsCount: Int = 0,
    val newTodayCount: Int = unseenCount,
    val introducedTodayCount: Int = 0
)
