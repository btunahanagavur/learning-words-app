package com.snapword.app.domain

import com.snapword.app.platform.nowMillis
import kotlinx.datetime.LocalDate

enum class FilterMode(val label: String) {
    ALL("Tümü"),
    QUEUED("Sırada"),
    LEARNING("Öğreniliyor"),
    LEARNED("Öğrenildi"),
    PAUSED("Tekrarda yok")
}

enum class SortMode(val label: String) {
    RECENT("En yeni"),
    ALPHABETIC("Alfabetik (A-Z)"),
    MOST_LOOKED("En çok bakılan"),
    DUE_SOON("Tekrar zamanı yakın"),
    HARDEST("En çok zorlanılan")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu"),
    AMOLED("AMOLED")
}

data class WordEntry(
    val id: Long = 0L,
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
    val createdAt: Long = nowMillis(),
    val updatedAt: Long = nowMillis(),
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = nowMillis(),
    val lastReviewedAt: Long = 0L,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val contextSentence: String = "",
    val suspended: Boolean = false,
    val enrichState: String = ENRICH_DONE,
    val contentAt: Long = 0L,
    val personalAt: Long = 0L,
    val srsAt: Long = 0L
) {
    val isDue: Boolean get() = !suspended && dueAt <= nowMillis()

    fun tagList(): List<String> = WordFormat.tagList(tags)

    companion object {
        const val ENRICH_PENDING = "PENDING"
        const val ENRICH_DONE = "DONE"
        const val ENRICH_FAILED = "FAILED"
    }
}

data class UpsertResult(
    val id: Long,
    val lookupCount: Int,
    val wasExisting: Boolean,
    val previous: WordEntry? = null
)

data class ImportStats(
    val added: Int,
    val updated: Int,
    val skipped: Int,
    val reviewsAdded: Int = 0
)

data class DayActivity(
    val date: LocalDate,
    val count: Int
)

data class DashboardStats(
    val total: Int = 0,
    val learned: Int = 0,
    val due: Int = 0,
    val streak: Int = 0,
    val todayCount: Int = 0,
    val dailyGoal: Int = 10,
    val totalReviews: Int = 0,
    val correctReviews: Int = 0,
    val last7Days: List<DayActivity> = emptyList(),
    val mostLooked: List<WordEntry> = emptyList(),
    val hardest: List<WordEntry> = emptyList(),
    val allTags: List<String> = emptyList(),
    val bestStreak: Int = 0,
    val freezesLeft: Int = 0,
    val todayStreakDone: Boolean = false,
    val weekCurrent: Int = 0,
    val weekPrevious: Int = 0,
    val monthCurrent: Int = 0,
    val monthPrevious: Int = 0,
    val last30Days: List<DayActivity> = emptyList()
) {
    val accuracyPct: Int
        get() = if (totalReviews <= 0) 0 else ((correctReviews * 100.0) / totalReviews).toInt().coerceIn(0, 100)
}
