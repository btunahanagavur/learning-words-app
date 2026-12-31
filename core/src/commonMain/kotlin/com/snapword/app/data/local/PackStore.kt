package com.snapword.app.data.local

import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackSyncMark
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.classroom.ClassResultRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface PackStore {
    fun observePacks(): Flow<List<Pack>>
    fun observePackWords(packId: Long): Flow<List<PackWord>>
    fun observeAllPackWords(): Flow<List<PackWord>>
    fun observePackReviewDays(): Flow<List<String>>
    fun observePackDailyStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())

    suspend fun getPacksOnce(): List<Pack>
    suspend fun getPackById(id: Long): Pack?
    suspend fun findPackByName(name: String): Pack?
    suspend fun insertPack(pack: Pack): Long
    suspend fun updatePackName(packId: Long, name: String)
    suspend fun deletePackCascade(packId: Long)

    suspend fun getPackWordsOnce(packId: Long): List<PackWord>
    suspend fun getPackWordById(id: Long): PackWord?
    suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord?
    suspend fun insertPackWord(word: PackWord): Long
    suspend fun insertPackWords(words: List<PackWord>)
    suspend fun updatePackWord(word: PackWord)
    suspend fun deletePackWordById(id: Long)
    suspend fun resetPackProgress(packId: Long, now: Long)

    suspend fun insertPackReview(review: PackReview): Long
    suspend fun getAllPackReviewsOnce(): List<PackReview>
    suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview>
    suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int

    /** Eşitleme damgaları (v6). Desteklemeyen depo boş döner, eski davranış sürer. */
    suspend fun getSyncMarksOnce(): List<PackSyncMark> = emptyList()
    suspend fun putSyncMarks(marks: List<PackSyncMark>) = Unit

    suspend fun deletePackReviewsForWord(packWordId: Long) = Unit
    suspend fun updatePackDailyNew(packId: Long, dailyNew: Int) = Unit
    suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) = Unit
    suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int = 0

    fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> = flowOf(emptyList())
    suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> = emptyList()
    suspend fun upsertClassResult(record: ClassResultRecord) = Unit
    suspend fun deleteClassResults(classId: String) = Unit
    suspend fun updatePackClassId(packId: Long, classId: String) = Unit
}
