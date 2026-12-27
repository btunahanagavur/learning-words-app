package com.snapword.app.domain

/**
 * Kelimenin tek doğru durum kaynağı. Filtreler, sayaçlar, Bugün ekranı,
 * liste satırları ve widget aynı [WordEntry.status] kuralını kullanır.
 */
enum class WordStatus(val label: String) {
    QUEUED("Sırada"),
    LEARNING("Öğreniliyor"),
    LEARNED("Öğrenildi"),
    PAUSED("Tekrarda yok")
}

data class WordStatusCounts(
    val total: Int = 0,
    val queued: Int = 0,
    val learning: Int = 0,
    val learned: Int = 0,
    val paused: Int = 0
)

fun WordEntry.status(now: Long = System.currentTimeMillis()): WordStatus = when {
    suspended -> WordStatus.PAUSED
    learned && dueAt > now -> WordStatus.LEARNED
    dueAt <= now -> WordStatus.QUEUED
    else -> WordStatus.LEARNING
}

fun WordEntry.requeued(now: Long = System.currentTimeMillis()): WordEntry {
    if (status(now) == WordStatus.QUEUED) return this
    val fresh = lastReviewedAt == 0L
    return copy(
        suspended = false,
        learned = false,
        dueAt = now,
        srsInterval = if (fresh) 0 else (srsInterval / 2).coerceIn(1, Srs.LEARNED_THRESHOLD_DAYS / 3),
        srsReps = if (fresh) 0 else (srsReps - 1).coerceAtLeast(1),
        updatedAt = now
    )
}

fun WordEntry.markedLearned(now: Long = System.currentTimeMillis()): WordEntry {
    val interval = maxOf(srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
    return copy(
        suspended = false,
        learned = true,
        srsInterval = interval,
        srsReps = maxOf(srsReps, 2),
        dueAt = now + interval * Srs.DAY_MS,
        updatedAt = now
    )
}

fun List<WordEntry>.statusCounts(now: Long = System.currentTimeMillis()): WordStatusCounts {
    var queued = 0
    var learning = 0
    var learned = 0
    var paused = 0
    for (word in this) {
        when (word.status(now)) {
            WordStatus.QUEUED -> queued++
            WordStatus.LEARNING -> learning++
            WordStatus.LEARNED -> learned++
            WordStatus.PAUSED -> paused++
        }
    }
    return WordStatusCounts(
        total = size,
        queued = queued,
        learning = learning,
        learned = learned,
        paused = paused
    )
}
