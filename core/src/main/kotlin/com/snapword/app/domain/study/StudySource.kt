package com.snapword.app.domain.study

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

/**
 * Günlük çalışma ve paket çalışmasının aynı oturum denetleyicisini paylaşması için ortak kaynak arayüzü.
 */
interface StudySource {
    suspend fun getAllWordsOnce(): List<WordEntry>
    suspend fun countIntroducedToday(now: Long): Int
    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry
    suspend fun getById(id: Long): WordEntry?
}
