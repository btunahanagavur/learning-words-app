package com.snapword.app.study

import com.snapword.app.data.local.DailyReviewStatRow
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.WordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Oturum testleri için bellek içi DAO; yalnızca gereken sorgular uygulanır. */
class InMemoryWordDao(words: List<WordEntity>) : WordDao {
    val words = LinkedHashMap<Long, WordEntity>().apply { words.forEach { put(it.id, it) } }
    val reviews = mutableListOf<ReviewLogEntity>()
    var failWrites = false

    private fun unseen(w: WordEntity) = w.lastReviewedAt == 0L && w.srsReps == 0 && !w.learned
    private fun due(now: Long) = words.values.filter { !it.suspended && it.dueAt <= now }

    override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(due(now).count { !unseen(it) })
    override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(due(now).count { unseen(it) })
    override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(
        reviews.filter { it.kind == "review" }.groupBy { it.wordId }.count { (_, r) -> r.minOf { it.reviewedAt } >= since }
    )
    override suspend fun getById(id: Long): WordEntity? = words[id]
    override suspend fun getAllWordsOnce(): List<WordEntity> = words.values.toList()
    override suspend fun updateWord(entity: WordEntity) {
        check(!failWrites) { "disk dolu" }
        if (entity.id in words) words[entity.id] = entity
    }
    override suspend fun insertReview(review: ReviewLogEntity): Long {
        reviews += review
        return reviews.size.toLong()
    }
    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        reviews.indexOfLast { it.wordId == wordId }.takeIf { it >= 0 }?.let { reviews.removeAt(it) }
    }
    override suspend fun deleteWordById(id: Long) { words.remove(id) }

    override fun observeAllWords(): Flow<List<WordEntity>> = flowOf(words.values.toList())
    override fun observeById(id: Long): Flow<WordEntity?> = flowOf(words[id])
    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>> = TODO()
    override fun observeTotalCount(): Flow<Int> = TODO()
    override fun observeLearnedCount(): Flow<Int> = TODO()
    override fun observeDueCount(now: Long): Flow<Int> = TODO()
    override fun observeMostLooked(): Flow<List<WordEntity>> = TODO()
    override fun observeHardest(): Flow<List<WordEntity>> = TODO()
    override fun observeNonEmptyTags(): Flow<List<String>> = TODO()
    override fun observeDailyReviewStats(): Flow<List<DailyReviewStatRow>> = TODO()
    override fun observeWordCreationDays(): Flow<List<String>> = TODO()
    override suspend fun findByWordLower(wordLower: String): WordEntity? = TODO()
    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = TODO()
    override suspend fun requeueFailed() = TODO()
    override suspend fun getDueWordsOnce(now: Long): List<WordEntity> = TODO()
    override suspend fun getDueCountOnce(now: Long): Int = TODO()
    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntity? = TODO()
    override suspend fun getAnyRandomWord(): WordEntity? = TODO()
    override suspend fun insertWord(entity: WordEntity): Long = TODO()
    override suspend fun upsertRestore(entity: WordEntity): Long = TODO()
    override suspend fun getAllReviewsOnce(): List<ReviewLogEntity> = reviews.toList()
    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = TODO()
    override suspend fun incrementCorrect(wordId: Long) = TODO()
    override suspend fun incrementWrong(wordId: Long) = TODO()
    override suspend fun decrementCorrect(wordId: Long) = TODO()
    override suspend fun decrementWrong(wordId: Long) = TODO()
}
