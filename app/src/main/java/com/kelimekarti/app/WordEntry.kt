package com.kelimekarti.app

data class WordEntry(
    val id: Long = 0L,
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val turkish: String,
    val exampleEn: String,
    val exampleTr: String,
    val synonyms: String = "",
    val antonyms: String = "",
    val level: String = "",
    val note: String = "",
    val tags: String = "",
    val learned: Boolean = false,
    val lookupCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Spaced repetition (SM-2 benzeri) alanları
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = 0L,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
) {
    val isDue: Boolean get() = !learned && dueAt <= System.currentTimeMillis()

    fun tagList(): List<String> =
        tags.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
}
