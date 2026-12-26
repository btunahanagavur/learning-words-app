package com.snapword.app.data.repository

import com.snapword.app.data.local.DailyReviewStatRow
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.BackupReview
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.ParsedBackup
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.SessionPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

object DirectTransactionRunner : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}

private data class StatsCounts(
    val total: Int,
    val learned: Int,
    val due: Int
)

private data class StatsLists(
    val mostLooked: List<WordEntry>,
    val hardest: List<WordEntry>,
    val allTags: List<String>
)

private data class StatsReviews(
    val daily: List<DailyReviewStatRow>,
    val creationDays: List<String>
)

class WordRepository(
    private val dao: WordDao,
    private val txRunner: TransactionRunner = DirectTransactionRunner,
    private val onWidgetRefresh: () -> Unit = {}
) {
    fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<WordEntry?> =
        dao.observeById(id).map { it?.toDomain() }

    fun observeWords(
        query: String,
        filter: FilterMode,
        tag: String?,
        sort: SortMode
    ): Flow<List<WordEntry>> {
        val trimmed = query.trim()
        val ftsQuery = if (trimmed.isNotEmpty()) SearchFold.toFtsQuery(trimmed) else ""
        val useFts = ftsQuery.isNotEmpty()
        val sourceFlow = if (useFts) {
            dao.observeFtsSearch(ftsQuery).map { it.map { e -> e.toDomain() } }
        } else {
            dao.observeAllWords().map { it.map { e -> e.toDomain() } }
        }

        val foldQuery = if (!useFts) SearchFold.fold(trimmed) else ""
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = System.currentTimeMillis()
            val filtered = list.filter { w ->
                val matchesQuery = useFts || trimmed.isEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.DUE -> !w.suspended && w.dueAt <= now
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
                    compareBy<WordEntry> { it.suspended }.thenBy { it.dueAt }
                )
                SortMode.HARDEST -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.wrongCount }.thenByDescending { it.lookupCount }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDashboardStats(dailyGoal: Int): Flow<DashboardStats> {
        val minuteTicker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60_000L)
            }
        }
        val countsFlow = combine(
            dao.observeTotalCount(),
            dao.observeLearnedCount(),
            minuteTicker.flatMapLatest { now -> dao.observeDueCount(now) }
        ) { total, learned, due ->
            StatsCounts(total = total, learned = learned, due = due)
        }

        val listsFlow = combine(
            dao.observeMostLooked(),
            dao.observeHardest(),
            dao.observeNonEmptyTags()
        ) { mostLooked, hardest, rawTags ->
            val tags = rawTags.flatMap { WordFormat.tagList(it) }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            StatsLists(
                mostLooked = mostLooked.map { it.toDomain() },
                hardest = hardest.map { it.toDomain() },
                allTags = tags
            )
        }

        val reviewsFlow = combine(
            dao.observeDailyReviewStats(),
            dao.observeWordCreationDays()
        ) { daily, creationDays ->
            StatsReviews(daily = daily, creationDays = creationDays)
        }

        return combine(countsFlow, listsFlow, reviewsFlow) { counts, lists, reviews ->
            val today = LocalDate.now(ZoneId.systemDefault())
            val countsByDay = HashMap<LocalDate, Int>(reviews.daily.size)
            val activeDays = HashSet<LocalDate>()
            var totalReviews = 0
            var correctReviews = 0

            for (row in reviews.daily) {
                totalReviews += row.total
                correctReviews += row.correct
                val day = runCatching { LocalDate.parse(row.day) }.getOrNull() ?: continue
                countsByDay[day] = row.total
                activeDays.add(day)
            }
            for (dayStr in reviews.creationDays) {
                runCatching { LocalDate.parse(dayStr) }.getOrNull()?.let { activeDays.add(it) }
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

            DashboardStats(
                total = counts.total,
                learned = counts.learned,
                due = counts.due,
                streak = streak,
                todayCount = countsByDay[today] ?: 0,
                dailyGoal = dailyGoal,
                totalReviews = totalReviews,
                correctReviews = correctReviews,
                last7Days = last7,
                mostLooked = lists.mostLooked,
                hardest = lists.hardest,
                allTags = lists.allTags
            )
        }.flowOn(Dispatchers.Default)
    }

    /** Bugün ilk kez çalışılan kelime sayısı; günlük yeni kelime sınırı buna göre işler. */
    suspend fun countIntroducedToday(now: Long = System.currentTimeMillis()): Int =
        dao.observeIntroducedSince(startOfDay(now)).first()

    /** Ana sayfa ve widget için oturum özeti. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSessionCounts(size: Int, newPerDay: Int): Flow<SessionCounts> {
        val ticker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60_000L)
            }
        }
        return ticker.flatMapLatest { now ->
            combine(
                dao.observeDueReviewCount(now),
                dao.observeUnseenCount(now),
                dao.observeIntroducedSince(startOfDay(now))
            ) { due, unseen, introduced ->
                SessionPlanner.counts(due, unseen, newPerDay - introduced, size)
            }
        }
    }

    private fun startOfDay(now: Long): Long {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    }

    suspend fun findByWord(word: String): WordEntry? =
        dao.findByWordLower(SearchFold.normalizeKey(word))?.toDomain()

    suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long> =
        dao.getPendingWordIds(before, limit)

    suspend fun requeueFailed() = withContext(Dispatchers.IO) {
        txRunner.run { dao.requeueFailed() }
    }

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
        val result = txRunner.run {
            val now = System.currentTimeMillis()
            val existing = dao.findByWordLower(SearchFold.normalizeKey(entry.word))?.toDomain()
            if (existing != null) {
                val merged = if (overwriteContent) {
                    WordFormat.mergeWordFields(existing, entry, preferEnrichment = true).copy(
                        word = entry.word.trim().ifEmpty { existing.word },
                        note = entry.note.ifBlank { existing.note },
                        contextSentence = entry.contextSentence.ifBlank { existing.contextSentence },
                        enrichState = entry.enrichState,
                        updatedAt = now
                    )
                } else {
                    WordFormat.mergeWordFields(existing, entry, preferEnrichment = false).copy(
                        note = existing.note.ifBlank { entry.note },
                        contextSentence = existing.contextSentence.ifBlank { entry.contextSentence },
                        enrichState = if (existing.enrichState == WordEntry.ENRICH_DONE) existing.enrichState else entry.enrichState,
                        updatedAt = now
                    )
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
                    suspended = false,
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
        }
        requestWidgetRefresh()
        result
    }

    /**
     * ID-based enrichment write (P0-1):
     * - Returns null if the row was deleted/undone while enrichment was in-flight (never resurrects).
     * - Refuses to write if AI returned a different word than the row's word (never overwrites/deletes another entry).
     * - Only prefers AI enrichment if the row is brand-new and untouched since baseline save.
     */
    suspend fun applyEnrichment(
        baseId: Long,
        expectedUpdatedAt: Long,
        ai: WordEntry,
        isNewRow: Boolean,
        preferEnrichment: Boolean = true,
        targetEnrichState: String = WordEntry.ENRICH_DONE
    ): WordEntry? = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val row = dao.getById(baseId)?.toDomain() ?: return@run null
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            if (SearchFold.normalizeKey(ai.word) != SearchFold.normalizeKey(row.word)) {
                if (row.enrichState != nextState) {
                    dao.updateWord(row.copy(enrichState = nextState).toEntity())
                }
                return@run row.copy(enrichState = nextState)
            }
            val untouched = isNewRow && row.updatedAt == expectedUpdatedAt
            val merged = WordFormat.mergeWordFields(
                base = row,
                enrichment = ai,
                preferEnrichment = preferEnrichment && untouched
            ).copy(
                id = row.id,
                word = row.word,
                note = row.note,
                contextSentence = row.contextSentence.ifBlank { ai.contextSentence },
                updatedAt = row.updatedAt,
                enrichState = nextState
            )
            dao.updateWord(merged.toEntity())
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    /**
     * Explicit user refresh on a specific row ID (P0-2):
     * Merges non-blank fields without wiping CEFR/IPA/examples, incrementing lookupCount, or resetting SRS/learned.
     */
    suspend fun applyRefresh(
        wordId: Long,
        fresh: WordEntry,
        preferEnrichment: Boolean,
        targetEnrichState: String = WordEntry.ENRICH_DONE
    ): WordEntry? = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val row = dao.getById(wordId)?.toDomain() ?: return@run null
            if (SearchFold.normalizeKey(fresh.word) != SearchFold.normalizeKey(row.word)) {
                return@run row
            }
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            val merged = WordFormat.mergeWordFields(row, fresh, preferEnrichment = preferEnrichment).copy(
                id = row.id,
                word = row.word,
                note = row.note,
                contextSentence = row.contextSentence.ifBlank { fresh.contextSentence },
                learned = row.learned,
                suspended = row.suspended,
                lookupCount = row.lookupCount,
                srsInterval = row.srsInterval,
                srsEase = row.srsEase,
                srsReps = row.srsReps,
                dueAt = row.dueAt,
                lastReviewedAt = row.lastReviewedAt,
                correctCount = row.correctCount,
                wrongCount = row.wrongCount,
                enrichState = nextState,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateWord(merged.toEntity())
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    suspend fun insertManualIfAbsent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val inserted = txRunner.run {
            val key = SearchFold.normalizeKey(entry.word)
            if (dao.findByWordLower(key) != null) return@run false
            val now = System.currentTimeMillis()
            val fresh = entry.copy(
                id = 0L,
                word = entry.word.trim(),
                learned = false,
                suspended = false,
                lookupCount = 1,
                createdAt = now,
                updatedAt = now,
                dueAt = now,
                srsInterval = 0,
                srsEase = Srs.DEFAULT_EASE,
                srsReps = 0
            )
            dao.insertWord(fresh.toEntity())
            true
        }
        if (inserted) requestWidgetRefresh()
        inserted
    }

    suspend fun markEnrichState(id: Long, state: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            val row = dao.getById(id)?.toDomain() ?: return@run
            if (row.enrichState != state) {
                dao.updateWord(row.copy(enrichState = state).toEntity())
            }
        }
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(Dispatchers.IO) {
        val result = txRunner.run {
            val existing = dao.getById(id)?.toDomain() ?: return@run null
            val updated = registerLookupOn(existing, System.currentTimeMillis())
            dao.updateWord(updated.toEntity())
            UpsertResult(id = id, lookupCount = updated.lookupCount, wasExisting = true, previous = existing)
        }
        if (result != null) requestWidgetRefresh()
        result
    }

    private fun registerLookupOn(e: WordEntry, now: Long): WordEntry {
        val penalize = e.srsInterval > 0 && e.dueAt > now
        return if (penalize) {
            val softened = maxOf(1, e.srsInterval / 2)
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                srsInterval = softened,
                srsReps = maxOf(1, e.srsReps - 1),
                learned = softened >= Srs.LEARNED_THRESHOLD_DAYS,
                dueAt = now,
                srsEase = (e.srsEase - 0.1).coerceAtLeast(1.3)
            )
        } else {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                dueAt = minOf(e.dueAt, now)
            )
        }
    }

    suspend fun updateWordContent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val ok = txRunner.run {
            val other = dao.findByWordLower(SearchFold.normalizeKey(entry.word))
            if (other != null && other.id != entry.id) return@run false
            val current = dao.getById(entry.id)?.toDomain() ?: return@run false
            val merged = current.copy(
                word = entry.word.trim(),
                phonetic = entry.phonetic.trim(),
                partOfSpeech = entry.partOfSpeech.trim(),
                turkish = entry.turkish.trim(),
                exampleEn = entry.exampleEn.trim(),
                exampleTr = entry.exampleTr.trim(),
                synonyms = entry.synonyms.trim(),
                antonyms = entry.antonyms.trim(),
                level = entry.level.trim(),
                note = entry.note.trim(),
                tags = entry.tags.trim(),
                contextSentence = entry.contextSentence.trim(),
                updatedAt = System.currentTimeMillis()
            )
            dao.updateWord(merged.toEntity())
            true
        }
        if (ok) requestWidgetRefresh()
        ok
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = dao.getById(id)?.toDomain() ?: return@run false
            val now = System.currentTimeMillis()
            val updated = if (learned) {
                val interval = maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
                e.copy(
                    learned = true,
                    srsInterval = interval,
                    srsReps = maxOf(e.srsReps, 2),
                    dueAt = now + interval * Srs.DAY_MS,
                    updatedAt = now
                )
            } else {
                e.copy(learned = false, srsInterval = 0, srsReps = 0, dueAt = now, updatedAt = now)
            }
            dao.updateWord(updated.toEntity())
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun setSuspended(id: Long, suspended: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = dao.getById(id)?.toDomain() ?: return@run false
            dao.updateWord(e.copy(suspended = suspended, updatedAt = System.currentTimeMillis()).toEntity())
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val now = System.currentTimeMillis()
            // Kelime bu arada silindiyse sahipsiz inceleme kaydı oluşturma
            val current = dao.getById(entry.id)?.toDomain() ?: return@run entry
            val r = Srs.schedule(current, grade, now)
            val correct = grade != Srs.Grade.AGAIN
            val next = current.copy(
                srsInterval = r.interval,
                srsEase = r.ease,
                srsReps = r.reps,
                dueAt = r.dueAt,
                learned = r.learned,
                lastReviewedAt = now,
                correctCount = current.correctCount + if (correct) 1 else 0,
                wrongCount = current.wrongCount + if (correct) 0 else 1
            )
            dao.updateWord(next.toEntity())
            dao.insertReview(
                ReviewLogEntity(
                    wordId = entry.id,
                    reviewedAt = now,
                    correct = correct,
                    kind = "review",
                    grade = grade.name,
                    prevInterval = current.srsInterval,
                    ease = current.srsEase
                )
            )
            next
        }
        requestWidgetRefresh()
        updated
    }

    suspend fun undoReview(previous: WordEntry) = withContext(Dispatchers.IO) {
        txRunner.run {
            // Yalnızca SRS alanlarını geri al; aradaki düzenleme ve AI içeriği korunur
            val row = dao.getById(previous.id)?.toDomain() ?: return@run
            dao.updateWord(
                row.copy(
                    learned = previous.learned,
                    srsInterval = previous.srsInterval,
                    srsEase = previous.srsEase,
                    srsReps = previous.srsReps,
                    dueAt = previous.dueAt,
                    lastReviewedAt = previous.lastReviewedAt,
                    correctCount = previous.correctCount,
                    wrongCount = previous.wrongCount
                ).toEntity()
            )
            dao.deleteLatestReviewForWord(previous.id)
        }
        requestWidgetRefresh()
    }

    suspend fun logAnswer(wordId: Long, correct: Boolean, kind: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            if (dao.getById(wordId) == null) return@run
            if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
            dao.insertReview(
                ReviewLogEntity(
                    wordId = wordId,
                    reviewedAt = System.currentTimeMillis(),
                    correct = correct,
                    kind = kind
                )
            )
        }
    }

    suspend fun undoPracticeAnswer(wordId: Long, wasCorrect: Boolean) = withContext(Dispatchers.IO) {
        txRunner.run {
            if (wasCorrect) dao.decrementCorrect(wordId) else dao.decrementWrong(wordId)
            dao.deleteLatestReviewForWord(wordId)
        }
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        txRunner.run {
            dao.deleteWordById(id)
        }
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(Dispatchers.IO) {
        txRunner.run {
            dao.upsertRestore(entry.toEntity())
        }
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        val existingByKey = dao.getAllWordsOnce()
            .associateByTo(HashMap()) { it.wordLower }

        for (chunk in entries.chunked(200)) {
            txRunner.run {
                for (incoming in chunk) {
                    val cleanWord = incoming.word.trim()
                    val cleanTr = incoming.turkish.trim()
                    if (cleanWord.isEmpty() || cleanTr.isEmpty()) {
                        skipped++
                        continue
                    }
                    val key = SearchFold.normalizeKey(cleanWord)
                    val existingEntity = existingByKey[key]
                    if (existingEntity == null) {
                        val freshEntity = incoming.copy(
                            id = 0L,
                            word = cleanWord,
                            turkish = cleanTr,
                            createdAt = incoming.createdAt.takeIf { it > 0 } ?: now,
                            updatedAt = incoming.updatedAt.takeIf { it > 0 } ?: now,
                            dueAt = incoming.dueAt.takeIf { it > 0 } ?: now
                        ).toEntity()
                        val id = dao.insertWord(freshEntity)
                        existingByKey[key] = freshEntity.copy(id = id)
                        added++
                    } else {
                        val existing = existingEntity.toDomain()
                        val mergedEnrichState = if (
                            existing.enrichState == WordEntry.ENRICH_DONE ||
                            incoming.enrichState == WordEntry.ENRICH_DONE
                        ) {
                            WordEntry.ENRICH_DONE
                        } else {
                            existing.enrichState
                        }
                        val textMerged = WordFormat.mergeWordFields(existing, incoming, preferEnrichment = false).copy(
                            note = existing.note.ifBlank { incoming.note },
                            contextSentence = existing.contextSentence.ifBlank { incoming.contextSentence },
                            enrichState = mergedEnrichState,
                            updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
                        )
                        val takeProgress = incoming.lastReviewedAt > existing.lastReviewedAt ||
                            (incoming.lastReviewedAt == existing.lastReviewedAt && incoming.srsInterval > existing.srsInterval)
                        val merged = if (!takeProgress) {
                            textMerged
                        } else {
                            textMerged.copy(
                                learned = incoming.learned,
                                suspended = incoming.suspended,
                                srsInterval = incoming.srsInterval,
                                srsEase = incoming.srsEase,
                                srsReps = incoming.srsReps,
                                dueAt = incoming.dueAt,
                                lastReviewedAt = incoming.lastReviewedAt,
                                correctCount = maxOf(existing.correctCount, incoming.correctCount),
                                wrongCount = maxOf(existing.wrongCount, incoming.wrongCount),
                                lookupCount = maxOf(existing.lookupCount, incoming.lookupCount)
                            )
                        }
                        val mergedEntity = merged.toEntity()
                        dao.updateWord(mergedEntity)
                        existingByKey[key] = mergedEntity
                        updated++
                    }
                }
            }
        }
        requestWidgetRefresh()
        ImportStats(added = added, updated = updated, skipped = skipped)
    }

    suspend fun getBackupReviewsOnce(): List<BackupReview> = withContext(Dispatchers.IO) {
        val wordById = dao.getAllWordsOnce().associate { it.id to it.word }
        dao.getAllReviewsOnce().mapNotNull { r ->
            val word = wordById[r.wordId] ?: return@mapNotNull null
            BackupReview(
                word = word,
                reviewedAt = r.reviewedAt,
                correct = r.correct,
                kind = r.kind,
                grade = r.grade,
                prevInterval = r.prevInterval,
                ease = r.ease
            )
        }
    }

    suspend fun importBackup(backup: ParsedBackup): ImportStats = withContext(Dispatchers.IO) {
        val wordStats = importWords(backup.words)
        if (backup.reviews.isEmpty()) return@withContext wordStats

        val idByKey = dao.getAllWordsOnce().associate { it.wordLower to it.id }
        val seen = HashSet<Triple<Long, Long, String>>()
        var reviewsAdded = 0

        for (chunk in backup.reviews.chunked(200)) {
            txRunner.run {
                for (rev in chunk) {
                    val wordId = idByKey[SearchFold.normalizeKey(rev.word)] ?: continue
                    if (rev.reviewedAt <= 0L) continue
                    val kind = rev.kind.ifBlank { "review" }
                    if (!seen.add(Triple(wordId, rev.reviewedAt, kind))) continue
                    if (dao.countMatchingReview(wordId, rev.reviewedAt, kind) > 0) continue
                    val ease = rev.ease.takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                    dao.insertReview(
                        ReviewLogEntity(
                            wordId = wordId,
                            reviewedAt = rev.reviewedAt,
                            correct = rev.correct,
                            kind = kind,
                            grade = rev.grade,
                            prevInterval = rev.prevInterval.coerceAtLeast(0),
                            ease = ease
                        )
                    )
                    reviewsAdded++
                }
            }
        }
        wordStats.copy(reviewsAdded = reviewsAdded)
    }

    private fun requestWidgetRefresh() {
        runCatching { onWidgetRefresh() }
    }
}
