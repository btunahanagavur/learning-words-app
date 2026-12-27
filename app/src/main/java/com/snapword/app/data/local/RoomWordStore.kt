package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomWordStore(private val dao: WordDao) : WordStore {

    override fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<WordEntry?> =
        dao.observeById(id).map { it?.toDomain() }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> =
        dao.observeFtsSearch(ftsQuery).map { list -> list.map { it.toDomain() } }

    override fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()

    override fun observeLearnedCount(): Flow<Int> = dao.observeLearnedCount()

    override fun observeDueCount(now: Long): Flow<Int> = dao.observeDueCount(now)

    override fun observeDueReviewCount(now: Long): Flow<Int> = dao.observeDueReviewCount(now)

    override fun observeUnseenCount(now: Long): Flow<Int> = dao.observeUnseenCount(now)

    override fun observeIntroducedSince(since: Long): Flow<Int> = dao.observeIntroducedSince(since)

    override fun observeMostLooked(): Flow<List<WordEntry>> =
        dao.observeMostLooked().map { list -> list.map { it.toDomain() } }

    override fun observeHardest(): Flow<List<WordEntry>> =
        dao.observeHardest().map { list -> list.map { it.toDomain() } }

    override fun observeNonEmptyTags(): Flow<List<String>> = dao.observeNonEmptyTags()

    override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> =
        dao.observeDailyReviewStats().map { list ->
            list.map { DailyReviewStat(day = it.day, total = it.total, correct = it.correct) }
        }

    override fun observeWordCreationDays(): Flow<List<String>> = dao.observeWordCreationDays()

    override suspend fun findByWordLower(wordLower: String): WordEntry? =
        dao.findByWordLower(wordLower)?.toDomain()

    override suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> =
        dao.getPendingWordIds(before, limit)

    override suspend fun requeueFailed() = dao.requeueFailed()

    override suspend fun getAllWordsOnce(): List<WordEntry> =
        dao.getAllWordsOnce().map { it.toDomain() }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntry> =
        dao.getDueWordsOnce(now).map { it.toDomain() }

    override suspend fun getDueCountOnce(now: Long): Int = dao.getDueCountOnce(now)

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? =
        dao.getRandomWordExcluding(excludeId)?.toDomain()

    override suspend fun getAnyRandomWord(): WordEntry? = dao.getAnyRandomWord()?.toDomain()

    override suspend fun insertWord(entry: WordEntry): Long = dao.insertWord(entry.toEntity())

    override suspend fun upsertRestore(entry: WordEntry): Long = dao.upsertRestore(entry.toEntity())

    override suspend fun updateWord(entry: WordEntry) = dao.updateWord(entry.toEntity())

    override suspend fun deleteWordById(id: Long) = dao.deleteWordById(id)

    override suspend fun getAllReviewsOnce(): List<ReviewRecord> =
        dao.getAllReviewsOnce().map { r ->
            ReviewRecord(
                id = r.id,
                wordId = r.wordId,
                reviewedAt = r.reviewedAt,
                correct = r.correct,
                kind = r.kind,
                grade = r.grade,
                prevInterval = r.prevInterval,
                ease = r.ease
            )
        }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int =
        dao.countMatchingReview(wordId, reviewedAt, kind)

    override suspend fun insertReview(review: ReviewRecord): Long =
        dao.insertReview(
            ReviewLogEntity(
                id = review.id,
                wordId = review.wordId,
                reviewedAt = review.reviewedAt,
                correct = review.correct,
                kind = review.kind,
                grade = review.grade,
                prevInterval = review.prevInterval,
                ease = review.ease
            )
        )

    override suspend fun deleteLatestReviewForWord(wordId: Long) = dao.deleteLatestReviewForWord(wordId)

    override suspend fun incrementCorrect(wordId: Long) = dao.incrementCorrect(wordId)

    override suspend fun incrementWrong(wordId: Long) = dao.incrementWrong(wordId)

    override suspend fun decrementCorrect(wordId: Long) = dao.decrementCorrect(wordId)

    override suspend fun decrementWrong(wordId: Long) = dao.decrementWrong(wordId)
}
