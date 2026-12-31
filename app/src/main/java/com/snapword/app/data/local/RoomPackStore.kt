package com.snapword.app.data.local

import androidx.room.withTransaction
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackSyncMark
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.classroom.ClassResultRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomPackStore(
    private val db: SnapWordDatabase,
    private val dao: PackDao = db.packDao()
) : PackStore {
    override fun observePacks(): Flow<List<Pack>> = dao.observePacks().map { list -> list.map { it.toDomain() } }

    override fun observePackWords(packId: Long): Flow<List<PackWord>> =
        dao.observePackWords(packId).map { list -> list.map { it.toDomain() } }

    override fun observeAllPackWords(): Flow<List<PackWord>> =
        dao.observeAllPackWords().map { list -> list.map { it.toDomain() } }

    override fun observePackReviewDays(): Flow<List<String>> = dao.observePackReviewDays()

    override fun observePackDailyStats(): Flow<List<DailyReviewStat>> =
        dao.observePackDailyStats().map { list -> list.map { DailyReviewStat(it.day, it.total, it.correct) } }

    override suspend fun getSyncMarksOnce(): List<PackSyncMark> =
        dao.getSyncMarksOnce().map { PackSyncMark(it.itemKey, it.updatedAt, it.deletedAt) }

    override suspend fun putSyncMarks(marks: List<PackSyncMark>) =
        dao.putSyncMarks(marks.map { PackSyncMarkEntity(it.key, it.updatedAt, it.deletedAt) })

    override suspend fun deletePackReviewsForWord(packWordId: Long) = dao.deletePackReviewsForWord(packWordId)

    override suspend fun updatePackDailyNew(packId: Long, dailyNew: Int) = dao.updatePackDailyNew(packId, dailyNew)

    override suspend fun getPacksOnce(): List<Pack> = dao.getPacksOnce().map { it.toDomain() }

    override suspend fun getPackById(id: Long): Pack? = dao.getPackById(id)?.toDomain()

    override suspend fun findPackByName(name: String): Pack? = dao.findPackByName(name)?.toDomain()

    override suspend fun insertPack(pack: Pack): Long = dao.insertPack(pack.toEntity())

    override suspend fun updatePackName(packId: Long, name: String) = dao.updatePackName(packId, name)

    override suspend fun deletePackCascade(packId: Long) {
        db.withTransaction {
            val classId = dao.getPackById(packId)?.classId.orEmpty()
            if (classId.isNotBlank()) {
                dao.deleteClassResults(classId)
            }
            dao.deletePackReviewsByPackId(packId)
            dao.deletePackWordsByPackId(packId)
            dao.deletePackById(packId)
        }
    }

    override suspend fun getPackWordsOnce(packId: Long): List<PackWord> =
        dao.getPackWordsOnce(packId).map { it.toDomain() }

    override suspend fun getPackWordById(id: Long): PackWord? = dao.getPackWordById(id)?.toDomain()

    override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? =
        dao.findPackWordByKey(packId, wordKey)?.toDomain()

    override suspend fun insertPackWord(word: PackWord): Long = dao.insertPackWord(word.toEntity())

    override suspend fun insertPackWords(words: List<PackWord>) = dao.insertPackWords(words.map { it.toEntity() })

    override suspend fun updatePackWord(word: PackWord) = dao.updatePackWord(word.toEntity())

    override suspend fun deletePackWordById(id: Long) = dao.deletePackWordById(id)

    override suspend fun resetPackProgress(packId: Long, now: Long) {
        db.withTransaction {
            dao.deletePackReviewsByPackId(packId)
            dao.resetPackWordsProgress(packId)
        }
    }

    override suspend fun insertPackReview(review: PackReview): Long = dao.insertPackReview(review.toEntity())

    override suspend fun getAllPackReviewsOnce(): List<PackReview> = dao.getAllPackReviewsOnce().map { it.toDomain() }

    override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> =
        dao.getPackReviewsForPackOnce(packId).map { it.toDomain() }

    override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int =
        dao.countMatchingPackReview(packWordId, reviewedAt)

    override suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) =
        dao.updatePackExam(packId, examDay, examStartDay)

    override suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int =
        dao.countPackWordsIntroducedSince(packId, since)

    override fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> =
        dao.observeClassResults(classId).map { list ->
            list.map { ClassResultRecord(it.classId, it.number, it.payload, it.scannedAt) }
        }

    override suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> =
        dao.getClassResultsOnce(classId).map { ClassResultRecord(it.classId, it.number, it.payload, it.scannedAt) }

    override suspend fun upsertClassResult(record: ClassResultRecord) =
        dao.upsertClassResult(ClassResultEntity(record.classId, record.number, record.payload, record.scannedAt))

    override suspend fun deleteClassResults(classId: String) =
        dao.deleteClassResults(classId)

    override suspend fun updatePackClassId(packId: Long, classId: String) =
        dao.updatePackClassId(packId, classId)
}
