package com.snapword.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    fun observeAllWords(): Flow<List<WordEntity>>

    @Query(
        """
        SELECT words.* FROM words
        JOIN words_fts ON words.id = words_fts.rowid
        WHERE words_fts MATCH :ftsQuery
        ORDER BY words.updated_at DESC
        """
    )
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM reviews ORDER BY reviewed_at DESC")
    fun observeAllReviews(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM words WHERE word_lower = :wordLower LIMIT 1")
    suspend fun findByWordLower(wordLower: String): WordEntity?

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    suspend fun getAllWordsOnce(): List<WordEntity>

    @Query("SELECT * FROM words WHERE learned = 0 AND due_at <= :now ORDER BY due_at ASC")
    suspend fun getDueWordsOnce(now: Long): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE learned = 0 AND due_at <= :now")
    suspend fun getDueCountOnce(now: Long): Int

    @Query("SELECT * FROM words WHERE id != :excludeId ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT 1")
    suspend fun getAnyRandomWord(): WordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWord(entity: WordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRestore(entity: WordEntity): Long

    @Update
    suspend fun updateWord(entity: WordEntity)

    @Query("DELETE FROM words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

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

    @Query("UPDATE words SET correct_count = correct_count + 1 WHERE id = :wordId")
    suspend fun incrementCorrect(wordId: Long)

    @Query("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = :wordId")
    suspend fun incrementWrong(wordId: Long)
}
