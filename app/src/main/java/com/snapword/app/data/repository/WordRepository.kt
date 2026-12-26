package com.snapword.app.data.repository

import android.content.Context
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.widget.WordWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class WordRepository(
    context: Context,
    private val dao: WordDao
) {
    private val appContext = context.applicationContext

    fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    fun observeWords(
        query: String,
        filter: FilterMode,
        tag: String?,
        sort: SortMode
    ): Flow<List<WordEntry>> {
        val trimmed = query.trim()
        val ftsQuery = if (trimmed.isNotEmpty()) SearchFold.toFtsQuery(trimmed) else ""
        val sourceFlow = if (ftsQuery.isNotEmpty()) {
            dao.observeFtsSearch(ftsQuery).map { it.map { e -> e.toDomain() } }
        } else {
            dao.observeAllWords().map { it.map { e -> e.toDomain() } }
        }

        val foldQuery = SearchFold.fold(trimmed)
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = System.currentTimeMillis()
            val filtered = list.filter { w ->
                val matchesQuery = trimmed.isEmpty() || ftsQuery.isNotEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.DUE -> !w.learned && w.dueAt <= now
                    FilterMode.LEARNING -> !w.learned
                    FilterMode.LEARNED -> w.learned
                }
                val matchesTag = foldTag == null ||
                    w.tagList().any { SearchFold.fold(it) == foldTag }
                matchesQuery && matchesFilter && matchesTag
            }

            when (sort) {
                SortMode.RECENT -> filtered.sortedByDescending { it.updatedAt }
                SortMode.ALPHABETIC -> filtered.sortedBy { it.word.lowercase() }
                SortMode.MOST_LOOKED -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
                )
                SortMode.DUE_SOON -> filtered.sortedWith(
                    compareBy<WordEntry> { it.learned }.thenBy { it.dueAt }
                )
                SortMode.HARDEST -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.wrongCount }.thenByDescending { it.lookupCount }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    fun observeDashboardStats(dailyGoal: Int): Flow<DashboardStats> =
        combine(dao.observeAllWords(), dao.observeAllReviews()) { wordEntities, reviews ->
            val words = wordEntities.map { it.toDomain() }
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)

            val countsByDay = mutableMapOf<LocalDate, Int>()
            val activeDays = HashSet<LocalDate>()
            var correctReviews = 0
            for (r in reviews) {
                val day = Instant.ofEpochMilli(r.reviewedAt).atZone(zone).toLocalDate()
                countsByDay[day] = (countsByDay[day] ?: 0) + 1
                activeDays.add(day)
                if (r.correct) correctReviews++
            }
            for (w in words) {
                activeDays.add(Instant.ofEpochMilli(w.createdAt).atZone(zone).toLocalDate())
            }

            var streakDay = today
            if (!activeDays.contains(streakDay)) streakDay = streakDay.minusDays(1)
            var streak = 0
            while (activeDays.contains(streakDay)) {
                streak++
                streakDay = streakDay.minusDays(1)
            }

            val start7 = today.minusDays(6)
            val last7 = (0 until 7).map { offset ->
                val d = start7.plusDays(offset.toLong())
                DayActivity(d, countsByDay[d] ?: 0)
            }

            val allTags = words.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }

            DashboardStats(
                total = words.size,
                learned = words.count { it.learned },
                due = words.count { !it.learned && it.dueAt <= now },
                streak = streak,
                todayCount = countsByDay[today] ?: 0,
                dailyGoal = dailyGoal,
                totalReviews = reviews.size,
                correctReviews = correctReviews,
                last7Days = last7,
                mostLooked = words.sortedWith(
                    compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
                ).take(5),
                hardest = words.filter { it.wrongCount > 0 }
                    .sortedWith(compareByDescending<WordEntry> { it.wrongCount }.thenBy { it.correctCount })
                    .take(5),
                allTags = allTags
            )
        }.flowOn(Dispatchers.Default)

    suspend fun findByWord(word: String): WordEntry? =
        dao.findByWordLower(SearchFold.normalizeKey(word))?.toDomain()

    suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    suspend fun getAllWordsOnce(): List<WordEntry> =
        dao.getAllWordsOnce().map { it.toDomain() }

    suspend fun getDueWordsOnce(now: Long = System.currentTimeMillis()): List<WordEntry> =
        dao.getDueWordsOnce(now).map { it.toDomain() }

    suspend fun getRandomWord(excludeId: Long = -1L): WordEntry? =
        (if (excludeId > 0) dao.getRandomWordExcluding(excludeId) else null)?.toDomain()
            ?: dao.getAnyRandomWord()?.toDomain()

    suspend fun upsertWord(
        entry: WordEntry,
        overwriteContent: Boolean = false,
        incrementLookup: Boolean = true
    ): UpsertResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.findByWordLower(SearchFold.normalizeKey(entry.word))?.toDomain()
        val result = if (existing != null) {
            val merged = if (overwriteContent) {
                existing.copy(
                    word = entry.word.trim(),
                    phonetic = entry.phonetic.trim(),
                    partOfSpeech = entry.partOfSpeech.trim(),
                    turkish = entry.turkish.trim(),
                    exampleEn = entry.exampleEn.trim(),
                    exampleTr = entry.exampleTr.trim(),
                    synonyms = entry.synonyms.trim(),
                    antonyms = entry.antonyms.trim(),
                    level = entry.level.trim(),
                    note = entry.note.ifBlank { existing.note },
                    tags = WordFormat.mergeTags(existing.tags, entry.tags),
                    updatedAt = now
                )
            } else {
                WordFormat.mergeWordFields(existing, entry, preferEnrichment = false).copy(updatedAt = now)
            }
            val finalEntry = if (incrementLookup) registerLookupOn(merged, now) else merged
            dao.updateWord(finalEntry.toEntity())
            UpsertResult(
                id = existing.id,
                lookupCount = finalEntry.lookupCount,
                wasExisting = true,
                previous = existing
            )
        } else {
            val fresh = entry.copy(
                id = 0L,
                word = entry.word.trim(),
                learned = false,
                lookupCount = 1,
                createdAt = now,
                updatedAt = now,
                dueAt = now,
                srsInterval = 0,
                srsEase = Srs.DEFAULT_EASE,
                srsReps = 0
            )
            val id = dao.insertWord(fresh.toEntity())
            UpsertResult(id = id, lookupCount = 1, wasExisting = false, previous = null)
        }
        requestWidgetRefresh()
        result
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(Dispatchers.IO) {
        val existing = dao.getById(id)?.toDomain() ?: return@withContext null
        val updated = registerLookupOn(existing, System.currentTimeMillis())
        dao.updateWord(updated.toEntity())
        requestWidgetRefresh()
        UpsertResult(id = id, lookupCount = updated.lookupCount, wasExisting = true, previous = existing)
    }

    private fun registerLookupOn(e: WordEntry, now: Long): WordEntry =
        if (e.learned) {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                learned = false,
                srsInterval = 0,
                srsReps = 0,
                dueAt = now,
                srsEase = (e.srsEase - 0.2).coerceAtLeast(1.3)
            )
        } else {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                dueAt = minOf(e.dueAt, now)
            )
        }

    suspend fun updateWordContent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val other = dao.findByWordLower(SearchFold.normalizeKey(entry.word))
        if (other != null && other.id != entry.id) return@withContext false
        dao.updateWord(entry.copy(updatedAt = System.currentTimeMillis()).toEntity())
        requestWidgetRefresh()
        true
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(Dispatchers.IO) {
        val e = dao.getById(id)?.toDomain() ?: return@withContext
        val now = System.currentTimeMillis()
        val updated = if (learned) {
            val interval = maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
            e.copy(learned = true, srsInterval = interval, dueAt = now + interval * Srs.DAY_MS, updatedAt = now)
        } else {
            e.copy(learned = false, srsInterval = 0, srsReps = 0, dueAt = now, updatedAt = now)
        }
        dao.updateWord(updated.toEntity())
        requestWidgetRefresh()
    }

    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val current = dao.getById(entry.id)?.toDomain() ?: entry
        val r = Srs.schedule(current, grade, now)
        val correct = grade != Srs.Grade.AGAIN
        val updated = current.copy(
            srsInterval = r.interval,
            srsEase = r.ease,
            srsReps = r.reps,
            dueAt = r.dueAt,
            learned = r.learned,
            lastReviewedAt = now,
            correctCount = current.correctCount + if (correct) 1 else 0,
            wrongCount = current.wrongCount + if (correct) 0 else 1
        )
        dao.updateWord(updated.toEntity())
        dao.insertReview(ReviewLogEntity(wordId = entry.id, reviewedAt = now, correct = correct, kind = "review"))
        requestWidgetRefresh()
        updated
    }

    suspend fun undoReview(previous: WordEntry) = withContext(Dispatchers.IO) {
        dao.upsertRestore(previous.toEntity())
        dao.deleteLatestReviewForWord(previous.id)
        requestWidgetRefresh()
    }

    suspend fun logPracticeReview(wordId: Long, correct: Boolean) = withContext(Dispatchers.IO) {
        if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
        dao.insertReview(
            ReviewLogEntity(
                wordId = wordId,
                reviewedAt = System.currentTimeMillis(),
                correct = correct,
                kind = "practice"
            )
        )
    }

    suspend fun logQuizAnswer(wordId: Long, correct: Boolean) = withContext(Dispatchers.IO) {
        if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
        dao.insertReview(
            ReviewLogEntity(
                wordId = wordId,
                reviewedAt = System.currentTimeMillis(),
                correct = correct,
                kind = "quiz"
            )
        )
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteWordById(id)
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(Dispatchers.IO) {
        dao.upsertRestore(entry.toEntity())
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        for (incoming in entries) {
            val cleanWord = incoming.word.trim()
            val cleanTr = incoming.turkish.trim()
            if (cleanWord.isEmpty() || cleanTr.isEmpty()) {
                skipped++
                continue
            }
            val existing = dao.findByWordLower(SearchFold.normalizeKey(cleanWord))?.toDomain()
            if (existing == null) {
                dao.insertWord(
                    incoming.copy(
                        id = 0L,
                        word = cleanWord,
                        turkish = cleanTr,
                        createdAt = incoming.createdAt.takeIf { it > 0 } ?: now,
                        updatedAt = incoming.updatedAt.takeIf { it > 0 } ?: now,
                        dueAt = incoming.dueAt.takeIf { it > 0 } ?: now
                    ).toEntity()
                )
                added++
            } else {
                val merged = WordFormat.mergeWordFields(existing, incoming, preferEnrichment = false).copy(
                    note = existing.note.ifBlank { incoming.note },
                    updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
                )
                dao.updateWord(merged.toEntity())
                updated++
            }
        }
        requestWidgetRefresh()
        ImportStats(added = added, updated = updated, skipped = skipped)
    }

    private fun requestWidgetRefresh() {
        runCatching { WordWidgetProvider.requestUpdate(appContext) }
    }
}
