package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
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

    override fun observeStatusCounts(now: Long): Flow<WordStatusCounts> =
        dao.observeStatusCounts(now).map { r ->
            WordStatusCounts(
                total = r.total,
                queued = r.queued,
                learning = r.learning,
                learned = r.learned,
                paused = r.paused
            )
        }

    override fun observePausedUnseenCount(): Flow<Int> = dao.observePausedUnseenCount()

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
                ease = r.ease,
                undone = r.undone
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
                ease = review.ease,
                undone = review.undone
            )
        )

    override suspend fun deleteLatestReviewForWord(wordId: Long) = dao.deleteLatestReviewForWord(wordId)

    override suspend fun markLatestReviewUndone(wordId: Long) = dao.markLatestReviewUndone(wordId)

    override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) =
        dao.markReviewUndone(wordId, reviewedAt, kind)

    override suspend fun insertLookupEvent(event: LookupEventRecord): Long =
        dao.insertLookupEvent(
            LookupEventEntity(
                id = event.id,
                wordLower = event.wordLower,
                at = event.at,
                source = event.source,
                result = event.result
            )
        )

    override suspend fun getLastLookupEventAt(wordLower: String): Long =
        dao.getLastLookupEventAt(wordLower)

    override suspend fun getLookupEventsSince(since: Long): List<LookupEventRecord> =
        dao.getLookupEventsSince(since).map { e ->
            LookupEventRecord(
                id = e.id,
                wordLower = e.wordLower,
                at = e.at,
                source = e.source,
                result = e.result
            )
        }

    override fun observeLookupEventsSince(since: Long): Flow<List<LookupEventRecord>> =
        dao.observeLookupEventsSince(since).map { list ->
            list.map { e ->
                LookupEventRecord(
                    id = e.id,
                    wordLower = e.wordLower,
                    at = e.at,
                    source = e.source,
                    result = e.result
                )
            }
        }

    override fun observeMissingLookupWords(): Flow<List<String>> = dao.observeMissingLookupWords()

    override suspend fun clearMissingLookupWords(wordLower: String) =
        dao.clearMissingLookupWords(wordLower)

    override suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) =
        dao.upsertDeletedWord(DeletedWordEntity(wordLower = wordLower, deletedAt = deletedAt))

    override suspend fun removeDeletedWord(wordLower: String) = dao.removeDeletedWord(wordLower)

    override suspend fun getDeletedWordsOnce(): List<DeletedWordRecord> =
        dao.getDeletedWordsOnce().map { DeletedWordRecord(wordLower = it.wordLower, deletedAt = it.deletedAt) }

    override suspend fun incrementCorrect(wordId: Long) = dao.incrementCorrect(wordId)

    override suspend fun incrementWrong(wordId: Long) = dao.incrementWrong(wordId)

    override suspend fun decrementCorrect(wordId: Long) = dao.decrementCorrect(wordId)

    override suspend fun decrementWrong(wordId: Long) = dao.decrementWrong(wordId)
}
