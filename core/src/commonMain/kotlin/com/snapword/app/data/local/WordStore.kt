package com.snapword.app.data.local

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.statusCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class ReviewRecord(
    val id: Long = 0L,
    val wordId: Long,
    val reviewedAt: Long,
    val correct: Boolean,
    val kind: String = "review",
    val grade: String = "",
    val prevInterval: Int = 0,
    val ease: Double = Srs.DEFAULT_EASE,
    val undone: Boolean = false
)

data class LookupEventRecord(
    val id: Long = 0L,
    val wordLower: String,
    val at: Long,
    val source: String,
    val result: String = ""
) {
    companion object {
        const val SOURCE_POPUP = "popup"
        const val SOURCE_SEARCH = "search"
        const val SOURCE_WRITE = "write"
    }
}

data class DeletedWordRecord(
    val wordLower: String,
    val deletedAt: Long
)

data class DailyReviewStat(
    val day: String,
    val total: Int,
    val correct: Int
)

interface WordStore {
    fun observeAllWords(): Flow<List<WordEntry>>
    fun observeById(id: Long): Flow<WordEntry?>
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>>
    fun observeTotalCount(): Flow<Int>
    fun observeLearnedCount(): Flow<Int>
    fun observeDueCount(now: Long): Flow<Int>
    fun observeDueReviewCount(now: Long): Flow<Int>
    fun observeUnseenCount(now: Long): Flow<Int>
    fun observeStatusCounts(now: Long): Flow<WordStatusCounts> =
        observeAllWords().map { words -> words.statusCounts(now) }
    fun observePausedUnseenCount(): Flow<Int> =
        observeAllWords().map { words -> words.count { it.suspended && it.lastReviewedAt == 0L } }
    fun observeIntroducedSince(since: Long): Flow<Int>
    fun observeMostLooked(): Flow<List<WordEntry>>
    fun observeHardest(): Flow<List<WordEntry>>
    fun observeNonEmptyTags(): Flow<List<String>>
    fun observeDailyReviewStats(): Flow<List<DailyReviewStat>>
    fun observeWordCreationDays(): Flow<List<String>>

    suspend fun findByWordLower(wordLower: String): WordEntry?
    suspend fun getById(id: Long): WordEntry?
    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long>
    suspend fun requeueFailed()
    suspend fun getAllWordsOnce(): List<WordEntry>
    suspend fun getDueWordsOnce(now: Long): List<WordEntry>
    suspend fun getDueCountOnce(now: Long): Int
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntry?
    suspend fun getAnyRandomWord(): WordEntry?

    suspend fun insertWord(entry: WordEntry): Long
    suspend fun upsertRestore(entry: WordEntry): Long
    suspend fun updateWord(entry: WordEntry)
    suspend fun deleteWordById(id: Long)

    suspend fun getAllReviewsOnce(): List<ReviewRecord>
    suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int
    suspend fun insertReview(review: ReviewRecord): Long
    suspend fun deleteLatestReviewForWord(wordId: Long)
    suspend fun markLatestReviewUndone(wordId: Long) {
        deleteLatestReviewForWord(wordId)
    }
    suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {}

    suspend fun insertLookupEvent(event: LookupEventRecord): Long = 0L
    suspend fun getLastLookupEventAt(wordLower: String): Long = 0L
    suspend fun getLookupEventsSince(since: Long): List<LookupEventRecord> = emptyList()
    fun observeLookupEventsSince(since: Long): Flow<List<LookupEventRecord>> = flowOf(emptyList())
    fun observeMissingLookupWords(): Flow<List<String>> = flowOf(emptyList())
    suspend fun clearMissingLookupWords(wordLower: String) {}

    suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) {}
    suspend fun removeDeletedWord(wordLower: String) {}
    suspend fun getDeletedWordsOnce(): List<DeletedWordRecord> = emptyList()

    suspend fun incrementCorrect(wordId: Long)
    suspend fun incrementWrong(wordId: Long)
    suspend fun decrementCorrect(wordId: Long)
    suspend fun decrementWrong(wordId: Long)
}
