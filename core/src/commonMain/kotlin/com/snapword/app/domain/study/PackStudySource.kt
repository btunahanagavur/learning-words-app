package com.snapword.app.domain.study

import com.snapword.app.data.repository.PackRepository
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.platform.nowMillis

/**
 * Günlük oturum denetleyicisinin (DailySessionController) bir kelime paketini çalıştırması için StudySource adaptörü.
 */
class PackStudySource(
    private val packRepository: PackRepository,
    val packId: Long,
    val practiceMode: Boolean = false,
    private val clock: () -> Long = { nowMillis() }
) : StudySource {

    override suspend fun getAllWordsOnce(): List<WordEntry> =
        packRepository.getPackWordsOnce(packId).map { it.toWordEntry() }

    override suspend fun countIntroducedToday(now: Long): Int =
        packRepository.countPackWordsIntroducedToday(packId, now)

    override suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry =
        packRepository.applyPackReview(
            packId = packId,
            wordId = entry.id,
            grade = grade,
            practiceMode = practiceMode,
            now = clock()
        )

    override suspend fun getById(id: Long): WordEntry? =
        packRepository.getPackWordById(id)?.takeIf { it.packId == packId }?.toWordEntry()
}
