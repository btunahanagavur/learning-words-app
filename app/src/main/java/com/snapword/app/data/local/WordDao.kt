package com.snapword.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class DailyReviewStatRow(
    val day: String,
    val total: Int,
    val correct: Int
)

data class WordStatusCountsRow(
    val total: Int,
    val queued: Int,
    val learning: Int,
    val learned: Int,
    val paused: Int
)

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    fun observeAllWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<WordEntity?>

    @Query(
        """
        SELECT words.* FROM words
        JOIN words_fts ON words.id = words_fts.rowid
        WHERE words_fts MATCH :ftsQuery
        ORDER BY words.updated_at DESC
        """
    )
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>>

    @Query("SELECT COUNT(*) FROM words")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE learned = 1")
    fun observeLearnedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    @Query(
        """
        SELECT
            COUNT(*) AS total,
            COALESCE(SUM(CASE WHEN suspended = 0 AND due_at <= :now THEN 1 ELSE 0 END), 0) AS queued,
            COALESCE(SUM(CASE WHEN suspended = 0 AND due_at > :now AND learned = 0 THEN 1 ELSE 0 END), 0) AS learning,
            COALESCE(SUM(CASE WHEN suspended = 0 AND due_at > :now AND learned = 1 THEN 1 ELSE 0 END), 0) AS learned,
            COALESCE(SUM(CASE WHEN suspended = 1 THEN 1 ELSE 0 END), 0) AS paused
        FROM words
        """
    )
    fun observeStatusCounts(now: Long): Flow<WordStatusCountsRow>

    @Query("SELECT COUNT(*) FROM words WHERE suspended = 1 AND last_reviewed_at = 0")
    fun observePausedUnseenCount(): Flow<Int>

    // Yeni kelime: hiç tekrar edilmemiş ve elle "öğrenildi" yapılmamış (bkz. WordEntry.isUnseen)
    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE suspended = 0 AND due_at <= :now
          AND NOT (last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0)
        """
    )
    fun observeDueReviewCount(now: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE suspended = 0 AND due_at <= :now
          AND last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0
        """
    )
    fun observeUnseenCount(now: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' AND undone = 0 GROUP BY word_id
        ) WHERE first_at >= :since
        """
    )
    fun observeIntroducedSince(since: Long): Flow<Int>

    @Query("SELECT * FROM words ORDER BY lookup_count DESC, updated_at DESC LIMIT 5")
    fun observeMostLooked(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE wrong_count > 0 ORDER BY wrong_count DESC, correct_count ASC LIMIT 5")
    fun observeHardest(): Flow<List<WordEntity>>

    @Query("SELECT tags FROM words WHERE tags != ''")
    fun observeNonEmptyTags(): Flow<List<String>>

    @Query(
        """
        SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day,
               COUNT(*) AS total,
               SUM(CASE WHEN correct = 1 THEN 1 ELSE 0 END) AS correct
        FROM reviews
        WHERE undone = 0
        GROUP BY day
        ORDER BY day DESC
        """
    )
    fun observeDailyReviewStats(): Flow<List<DailyReviewStatRow>>

    @Query("SELECT DISTINCT date(created_at / 1000, 'unixepoch', 'localtime') FROM words ORDER BY 1 DESC")
    fun observeWordCreationDays(): Flow<List<String>>

    @Query("SELECT * FROM words WHERE word_lower = :wordLower LIMIT 1")
    suspend fun findByWordLower(wordLower: String): WordEntity?

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntity?

    @Query(
        """
        SELECT id FROM words
        WHERE enrich_state = 'PENDING' AND updated_at < :before
        ORDER BY updated_at ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long>

    @Query("UPDATE words SET enrich_state = 'PENDING' WHERE enrich_state = 'FAILED'")
    suspend fun requeueFailed()

    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    suspend fun getAllWordsOnce(): List<WordEntity>

    @Query("SELECT * FROM words WHERE suspended = 0 AND due_at <= :now ORDER BY due_at ASC")
    suspend fun getDueWordsOnce(now: Long): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= :now")
    suspend fun getDueCountOnce(now: Long): Int

    @Query("SELECT * FROM words WHERE id != :excludeId ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT 1")
    suspend fun getAnyRandomWord(): WordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWord(entity: WordEntity): Long

    @Upsert
    suspend fun upsertRestore(entity: WordEntity): Long

    @Update
    suspend fun updateWord(entity: WordEntity)

    @Query("DELETE FROM words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Query("SELECT * FROM reviews ORDER BY reviewed_at ASC")
    suspend fun getAllReviewsOnce(): List<ReviewLogEntity>

    @Query("SELECT COUNT(*) FROM reviews WHERE word_id = :wordId AND reviewed_at = :reviewedAt AND kind = :kind")
    suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int

    @Insert
    suspend fun insertReview(review: ReviewLogEntity): Long

    @Query(
        """
        DELETE FROM reviews WHERE id = (
            SELECT id FROM reviews WHERE word_id = :wordId ORDER BY reviewed_at DESC, id DESC LIMIT 1
        )
        """
    )
    suspend fun deleteLatestReviewForWord(wordId: Long)

    @Query(
        """
        UPDATE reviews SET undone = 1 WHERE id = (
            SELECT id FROM reviews WHERE word_id = :wordId AND undone = 0 ORDER BY reviewed_at DESC, id DESC LIMIT 1
        )
        """
    )
    suspend fun markLatestReviewUndone(wordId: Long)

    @Query("UPDATE reviews SET undone = 1 WHERE word_id = :wordId AND reviewed_at = :reviewedAt AND kind = :kind")
    suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String)

    @Insert
    suspend fun insertLookupEvent(event: LookupEventEntity): Long

    @Query("SELECT COALESCE(MAX(at), 0) FROM lookup_events WHERE word_lower = :wordLower AND result != 'missing'")
    suspend fun getLastLookupEventAt(wordLower: String): Long

    @Query("SELECT * FROM lookup_events WHERE at >= :since ORDER BY at ASC, id ASC")
    suspend fun getLookupEventsSince(since: Long): List<LookupEventEntity>

    @Query("SELECT * FROM lookup_events WHERE at >= :since ORDER BY at ASC, id ASC")
    fun observeLookupEventsSince(since: Long): Flow<List<LookupEventEntity>>

    @Query("SELECT word_lower FROM lookup_events WHERE result = 'missing' GROUP BY word_lower ORDER BY MAX(at) DESC")
    fun observeMissingLookupWords(): Flow<List<String>>

    @Query("DELETE FROM lookup_events WHERE word_lower = :wordLower AND result = 'missing'")
    suspend fun clearMissingLookupWords(wordLower: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeletedWord(entity: DeletedWordEntity)

    @Query("DELETE FROM deleted_words WHERE word_lower = :wordLower")
    suspend fun removeDeletedWord(wordLower: String)

    @Query("SELECT * FROM deleted_words ORDER BY deleted_at DESC")
    suspend fun getDeletedWordsOnce(): List<DeletedWordEntity>

    @Query("UPDATE words SET correct_count = correct_count + 1 WHERE id = :wordId")
    suspend fun incrementCorrect(wordId: Long)

    @Query("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = :wordId")
    suspend fun incrementWrong(wordId: Long)

    @Query("UPDATE words SET correct_count = CASE WHEN correct_count > 0 THEN correct_count - 1 ELSE 0 END WHERE id = :wordId")
    suspend fun decrementCorrect(wordId: Long)

    @Query("UPDATE words SET wrong_count = CASE WHEN wrong_count > 0 THEN wrong_count - 1 ELSE 0 END WHERE id = :wordId")
    suspend fun decrementWrong(wordId: Long)
}
