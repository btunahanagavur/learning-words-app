package com.snapword.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PackDao {
    @Query("SELECT * FROM packs ORDER BY created_at DESC, id DESC")
    fun observePacks(): Flow<List<PackEntity>>

    @Query("SELECT * FROM pack_words WHERE pack_id = :packId ORDER BY position ASC, id ASC")
    fun observePackWords(packId: Long): Flow<List<PackWordEntity>>

    @Query("SELECT * FROM pack_words ORDER BY pack_id ASC, position ASC, id ASC")
    fun observeAllPackWords(): Flow<List<PackWordEntity>>

    @Query("SELECT DISTINCT date(reviewed_at / 1000, 'unixepoch', 'localtime') FROM pack_reviews ORDER BY 1 DESC")
    fun observePackReviewDays(): Flow<List<String>>

    @Query(
        """
        SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day, COUNT(*) AS total,
               COALESCE(SUM(CASE WHEN correct THEN 1 ELSE 0 END), 0) AS correct
        FROM pack_reviews GROUP BY day
        """
    )
    fun observePackDailyStats(): Flow<List<DailyReviewStatRow>>

    @Query("SELECT * FROM pack_sync_marks")
    suspend fun getSyncMarksOnce(): List<PackSyncMarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSyncMarks(marks: List<PackSyncMarkEntity>)

    @Query("DELETE FROM pack_reviews WHERE pack_word_id = :packWordId")
    suspend fun deletePackReviewsForWord(packWordId: Long)

    @Query("UPDATE packs SET daily_new = :dailyNew WHERE id = :packId")
    suspend fun updatePackDailyNew(packId: Long, dailyNew: Int)

    @Query("SELECT * FROM packs ORDER BY created_at DESC, id DESC")
    suspend fun getPacksOnce(): List<PackEntity>

    @Query("SELECT * FROM packs WHERE id = :id LIMIT 1")
    suspend fun getPackById(id: Long): PackEntity?

    @Query("SELECT * FROM packs WHERE name = :name LIMIT 1")
    suspend fun findPackByName(name: String): PackEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPack(pack: PackEntity): Long

    @Query("UPDATE packs SET name = :name WHERE id = :packId")
    suspend fun updatePackName(packId: Long, name: String)

    @Query("DELETE FROM pack_reviews WHERE pack_word_id IN (SELECT id FROM pack_words WHERE pack_id = :packId)")
    suspend fun deletePackReviewsByPackId(packId: Long)

    @Query("DELETE FROM pack_words WHERE pack_id = :packId")
    suspend fun deletePackWordsByPackId(packId: Long)

    @Query("DELETE FROM packs WHERE id = :packId")
    suspend fun deletePackById(packId: Long)

    @Query("SELECT * FROM pack_words WHERE pack_id = :packId ORDER BY position ASC, id ASC")
    suspend fun getPackWordsOnce(packId: Long): List<PackWordEntity>

    @Query("SELECT * FROM pack_words WHERE id = :id LIMIT 1")
    suspend fun getPackWordById(id: Long): PackWordEntity?

    @Query("SELECT * FROM pack_words WHERE pack_id = :packId AND word_key = :wordKey LIMIT 1")
    suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPackWord(word: PackWordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPackWords(words: List<PackWordEntity>)

    @Update
    suspend fun updatePackWord(word: PackWordEntity)

    @Query("DELETE FROM pack_words WHERE id = :id")
    suspend fun deletePackWordById(id: Long)

    @Query(
        """
        UPDATE pack_words
        SET srs_interval = 0, srs_ease = 2.5, srs_reps = 0, due_at = 0,
            last_reviewed_at = 0, learned = 0, correct_count = 0, wrong_count = 0
        WHERE pack_id = :packId
        """
    )
    suspend fun resetPackWordsProgress(packId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPackReview(review: PackReviewEntity): Long

    @Query("SELECT * FROM pack_reviews ORDER BY reviewed_at DESC")
    suspend fun getAllPackReviewsOnce(): List<PackReviewEntity>

    @Query(
        """
        SELECT pack_reviews.* FROM pack_reviews
        JOIN pack_words ON pack_words.id = pack_reviews.pack_word_id
        WHERE pack_words.pack_id = :packId
        ORDER BY pack_reviews.reviewed_at ASC
        """
    )
    suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReviewEntity>

    @Query("SELECT COUNT(*) FROM pack_reviews WHERE pack_word_id = :packWordId AND reviewed_at = :reviewedAt")
    suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int

    @Query("UPDATE packs SET exam_day = :examDay, exam_start_day = :examStartDay WHERE id = :packId")
    suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long)

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT pr.pack_word_id FROM pack_reviews pr
            JOIN pack_words pw ON pw.id = pr.pack_word_id
            WHERE pw.pack_id = :packId
            GROUP BY pr.pack_word_id
            HAVING MIN(pr.reviewed_at) >= :since
        )
        """
    )
    suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int

    @Query("SELECT * FROM class_results WHERE class_id = :classId ORDER BY scanned_at DESC")
    fun observeClassResults(classId: String): Flow<List<ClassResultEntity>>

    @Query("SELECT * FROM class_results WHERE class_id = :classId ORDER BY scanned_at DESC")
    suspend fun getClassResultsOnce(classId: String): List<ClassResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassResult(entity: ClassResultEntity)

    @Query("DELETE FROM class_results WHERE class_id = :classId")
    suspend fun deleteClassResults(classId: String)

    @Query("UPDATE packs SET class_id = :classId WHERE id = :packId")
    suspend fun updatePackClassId(packId: Long, classId: String)
}
