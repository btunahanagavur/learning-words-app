@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.snapword.app.data.repository

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.domain.BackupReview
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.ParsedBackup
import com.snapword.app.domain.RecallGate
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.WordForms
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.markedLearned
import com.snapword.app.domain.requeued
import com.snapword.app.domain.status
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.SessionPlanner
import com.snapword.app.domain.study.StudySource
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

object DirectTransactionRunner : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}

private data class StatsLists(
    val mostLooked: List<WordEntry>,
    val hardest: List<WordEntry>,
    val allTags: List<String>
)

private data class StatsReviews(
    val daily: List<DailyReviewStat>
)

class WordRepository(
    private val store: WordStore,
    private val txRunner: TransactionRunner = DirectTransactionRunner,
    private val onWidgetRefresh: () -> Unit = {},
    private val packDailyFlow: Flow<List<DailyReviewStat>> = flowOf(emptyList()),
    private val packReviews: suspend () -> List<com.snapword.app.domain.PackReview> = { emptyList() }
) : StudySource {
    fun observeAllWords(): Flow<List<WordEntry>> = store.observeAllWords()

    fun observeById(id: Long): Flow<WordEntry?> = store.observeById(id)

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
            store.observeFtsSearch(ftsQuery)
        } else {
            store.observeAllWords()
        }

        val foldQuery = if (!useFts) SearchFold.fold(trimmed) else ""
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = nowMillis()
            val filtered = list.filter { w ->
                val matchesQuery = useFts || trimmed.isEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val status = w.status(now)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.QUEUED -> status == WordStatus.QUEUED
                    FilterMode.LEARNING -> status == WordStatus.LEARNING
                    FilterMode.LEARNED -> status == WordStatus.LEARNED
                    FilterMode.PAUSED -> status == WordStatus.PAUSED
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
    fun observeStatusCounts(): Flow<WordStatusCounts> = minuteTicker()
        .flatMapLatest { now -> store.observeStatusCounts(now) }
        .flowOn(Dispatchers.Default)

    fun observePausedUnseenCount(): Flow<Int> =
        store.observePausedUnseenCount()

    fun observeDashboardStats(dailyGoal: Int, legacyBestStreak: Int = 0): Flow<DashboardStats> {
        val countsFlow = observeStatusCounts()

        val listsFlow = combine(
            store.observeMostLooked(),
            store.observeHardest(),
            store.observeNonEmptyTags()
        ) { mostLooked, hardest, rawTags ->
            val tags = rawTags.flatMap { WordFormat.tagList(it) }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            StatsLists(
                mostLooked = mostLooked,
                hardest = hardest,
                allTags = tags
            )
        }

        val reviewsFlow = combine(
            store.observeDailyReviewStats(),
            packDailyFlow
        ) { daily, packDaily ->
            StatsReviews(daily = mergeDailyStats(daily, packDaily))
        }

        return combine(countsFlow, listsFlow, reviewsFlow) { counts, lists, reviews ->
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            WordAnalyticsHelper.buildDashboardStats(
                counts = counts,
                mostLooked = lists.mostLooked,
                hardest = lists.hardest,
                allTags = lists.allTags,
                dailyRows = reviews.daily,
                dailyGoal = dailyGoal,
                today = today,
                legacyBestStreak = legacyBestStreak
            )
        }.flowOn(Dispatchers.Default)
    }

    suspend fun computeProgressBadges(
        fieldLookup: suspend (Collection<String>) -> Map<String, List<String>> = { emptyMap() },
        trapLookup: suspend (Collection<String>) -> Set<String> = { emptySet() },
        legacyBestStreak: Int = 0
    ): Pair<com.snapword.app.domain.LearnerFacts, List<com.snapword.app.domain.BadgeState>> = withContext(ioDispatcher) {
        val words = store.getAllWordsOnce()
        val reviews = store.getAllReviewsOnce()
        val mergedDaily = mergeDailyStats(store.observeDailyReviewStats().first(), packDailyFlow.first())
        val days = WordAnalyticsHelper.parseDayTotals(mergedDaily)
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val wordNames = words.map { it.word }
        val fields = fieldLookup(wordNames)
        val traps = trapLookup(wordNames)
        val facts = com.snapword.app.domain.ProgressAnalytics.computeFacts(
            words = words,
            reviews = reviews,
            days = days,
            today = today,
            fieldByWord = fields,
            trapWords = traps,
            legacyBestStreak = legacyBestStreak
        )
        facts to com.snapword.app.domain.Badges.evaluate(facts)
    }

    suspend fun buildWidgetSnapshot(
        dailyGoal: Int,
        sessionSize: Int,
        dailyNewLimit: Int,
        preferredWordId: Long = -1L,
        pickNew: Boolean = false
    ): com.snapword.app.domain.WidgetSnapshot = withContext(ioDispatcher) {
        val now = nowMillis()
        val stats = observeDashboardStats(dailyGoal).first()
        val session = observeSessionCounts(sessionSize, dailyNewLimit).first()
        val picked = (if (!pickNew && preferredWordId > 0L) store.getById(preferredWordId) else null)
            ?: (if (preferredWordId > 0L) store.getRandomWordExcluding(preferredWordId) else null)
            ?: store.getAnyRandomWord()
        val ex = picked?.let { WordFormat.examples(it).firstOrNull()?.en }.orEmpty()
        com.snapword.app.domain.WidgetSnapshot(
            dueCount = session.totalQueued,
            streak = stats.streak,
            todayAnswers = stats.todayCount,
            goal = dailyGoal,
            wordId = picked?.id ?: 0L,
            wordEn = picked?.word.orEmpty(),
            wordTr = picked?.turkish.orEmpty(),
            wordMeta = picked?.let { WordFormat.meta(it) }.orEmpty(),
            exampleEn = ex,
            updatedAt = now
        )
    }

    /** Bugün ilk kez çalışılan kelime sayısı; günlük yeni kelime sınırı buna göre işler. */
    override suspend fun countIntroducedToday(now: Long): Int =
        store.observeIntroducedSince(startOfDay(now)).first()

    /** Ana sayfa ve widget için oturum özeti (`dailyNewLimit == 0` sınırsız). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSessionCounts(size: Int, dailyNewLimit: Int): Flow<SessionCounts> =
        minuteTicker().flatMapLatest { now ->
            combine(
                store.observeDueReviewCount(now),
                store.observeUnseenCount(now),
                store.observeIntroducedSince(startOfDay(now))
            ) { due, unseen, introduced ->
                val newLeft = SessionPlanner.newLeftToday(dailyNewLimit, introduced)
                SessionPlanner.counts(due, unseen, newLeft, size)
            }
        }

    private fun minuteTicker(): Flow<Long> = flow {
        while (true) {
            emit(nowMillis())
            delay(60_000L)
        }
    }

    private fun startOfDay(now: Long): Long {
        val zone = TimeZone.currentSystemDefault()
        return Instant.fromEpochMilliseconds(now).toLocalDateTime(zone).date.atStartOfDayIn(zone).toEpochMilliseconds()
    }

    suspend fun findByWord(word: String): WordEntry? =
        store.findByWordLower(SearchFold.normalizeKey(word))

    /**
     * Defterde sırayla arar: tam eşleşme, sözlüğün çözdüğü kelime, yalnızca sözlük bir şey bulamazsa kök tahmini.
     * Sözlüğe sorulmazsa defterdeki "let", "letter" aramasının önüne geçer.
     */
    suspend fun findByWordOrForm(
        word: String,
        dictionaryWord: suspend (String) -> String? = { null }
    ): WordEntry? {
        findByWord(word)?.let { return it }
        dictionaryWord(word)?.let { return findByWord(it) }
        for (candidate in WordForms.candidates(word)) {
            store.findByWordLower(SearchFold.normalizeKey(candidate))?.let { return it }
        }
        return null
    }

    override suspend fun getById(id: Long): WordEntry? = store.getById(id)

    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long> =
        store.getPendingWordIds(before, limit)

    suspend fun requeueFailed() = withContext(ioDispatcher) {
        txRunner.run { store.requeueFailed() }
    }

    override suspend fun getAllWordsOnce(): List<WordEntry> =
        store.getAllWordsOnce()

    suspend fun getDueWordsOnce(now: Long = nowMillis()): List<WordEntry> =
        store.getDueWordsOnce(now)

    suspend fun getRandomWord(excludeId: Long = -1L): WordEntry? =
        (if (excludeId > 0) store.getRandomWordExcluding(excludeId) else null)
            ?: store.getAnyRandomWord()

    suspend fun upsertWord(
        entry: WordEntry,
        overwriteContent: Boolean = false,
        incrementLookup: Boolean = true
    ): UpsertResult = withContext(ioDispatcher) {
        val result = txRunner.run {
            val now = nowMillis()
            val key = SearchFold.normalizeKey(entry.word)
            val existing = store.findByWordLower(key)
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
                val finalEntry = stamp(existing, if (incrementLookup) registerLookupOn(merged, now) else merged, now)
                store.updateWord(finalEntry)
                store.clearMissingLookupWords(key)
                UpsertResult(
                    id = existing.id,
                    lookupCount = finalEntry.lookupCount,
                    wasExisting = true,
                    previous = existing
                )
            } else {
                val fresh = stamp(
                    old = null,
                    new = entry.copy(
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
                    ),
                    now = now
                )
                val id = store.insertWord(fresh)
                store.removeDeletedWord(key)
                store.clearMissingLookupWords(key)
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
    ): WordEntry? = withContext(ioDispatcher) {
        val updated = txRunner.run {
            val now = nowMillis()
            val row = store.getById(baseId) ?: return@run null
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            if (SearchFold.normalizeKey(ai.word) != SearchFold.normalizeKey(row.word)) {
                if (row.enrichState != nextState) {
                    store.updateWord(stamp(row, row.copy(enrichState = nextState), now))
                }
                return@run row.copy(enrichState = nextState)
            }
            val untouched = isNewRow && row.updatedAt == expectedUpdatedAt
            val merged = stamp(
                old = row,
                new = WordFormat.mergeWordFields(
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
                ),
                now = now
            )
            store.updateWord(merged)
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
    ): WordEntry? = withContext(ioDispatcher) {
        val updated = txRunner.run {
            val now = nowMillis()
            val row = store.getById(wordId) ?: return@run null
            if (SearchFold.normalizeKey(fresh.word) != SearchFold.normalizeKey(row.word)) {
                return@run row
            }
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            val merged = stamp(
                old = row,
                new = WordFormat.mergeWordFields(row, fresh, preferEnrichment = preferEnrichment).copy(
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
                    updatedAt = now
                ),
                now = now
            )
            store.updateWord(merged)
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    suspend fun insertManualIfAbsent(entry: WordEntry): Boolean = withContext(ioDispatcher) {
        val inserted = txRunner.run {
            val key = SearchFold.normalizeKey(entry.word)
            if (store.findByWordLower(key) != null) return@run false
            val now = nowMillis()
            val fresh = stamp(
                old = null,
                new = entry.copy(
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
                ),
                now = now
            )
            store.insertWord(fresh)
            store.removeDeletedWord(key)
            store.clearMissingLookupWords(key)
            true
        }
        if (inserted) requestWidgetRefresh()
        inserted
    }

    suspend fun markEnrichState(id: Long, state: String) = withContext(ioDispatcher) {
        txRunner.run {
            val row = store.getById(id) ?: return@run
            if (row.enrichState != state) {
                store.updateWord(stamp(row, row.copy(enrichState = state), nowMillis()))
            }
        }
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(ioDispatcher) {
        val result = txRunner.run {
            val now = nowMillis()
            val existing = store.getById(id) ?: return@run null
            val updated = stamp(existing, registerLookupOn(existing, now), now)
            store.updateWord(updated)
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

    suspend fun updateWordContent(entry: WordEntry): Boolean = withContext(ioDispatcher) {
        val ok = txRunner.run {
            val now = nowMillis()
            val key = SearchFold.normalizeKey(entry.word)
            val other = store.findByWordLower(key)
            if (other != null && other.id != entry.id) return@run false
            val current = store.getById(entry.id) ?: return@run false
            val merged = stamp(
                old = current,
                new = current.copy(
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
                    updatedAt = now
                ),
                now = now
            )
            store.updateWord(merged)
            val oldKey = SearchFold.normalizeKey(current.word)
            if (oldKey != key) {
                // Yazımı düzeltilen kelimenin eski hâli eşitlemede geri gelmesin
                store.recordDeletedWord(oldKey, now)
                store.removeDeletedWord(key)
            }
            store.clearMissingLookupWords(key)
            true
        }
        if (ok) requestWidgetRefresh()
        ok
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(ioDispatcher) {
        val changed = txRunner.run {
            val e = store.getById(id) ?: return@run false
            val now = nowMillis()
            val updated = stamp(e, if (learned) e.markedLearned(now) else e.requeued(now), now)
            store.updateWord(updated)
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun setSuspended(id: Long, suspended: Boolean) = withContext(ioDispatcher) {
        val changed = txRunner.run {
            val now = nowMillis()
            val e = store.getById(id) ?: return@run false
            store.updateWord(stamp(e, e.copy(suspended = suspended, updatedAt = now), now))
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun requeueWords(ids: Collection<Long>): List<WordEntry> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = nowMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(stamp(e, e.requeued(now), now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun markWordsLearned(ids: Collection<Long>): List<WordEntry> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = nowMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(stamp(e, e.markedLearned(now), now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun pauseWords(ids: Collection<Long>): List<WordEntry> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = nowMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(stamp(e, e.copy(suspended = true, updatedAt = now), now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun requeuePausedUnseen(): List<WordEntry> = withContext(ioDispatcher) {
        val snapshots = txRunner.run {
            val now = nowMillis()
            val targets = store.getAllWordsOnce().filter { it.suspended && it.lastReviewedAt == 0L }
            for (e in targets) {
                store.updateWord(stamp(e, e.requeued(now), now))
            }
            targets
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun addTagToWords(ids: Collection<Long>, tag: String): List<Pair<Long, String>> = withContext(ioDispatcher) {
        val cleanTag = tag.trim()
        if (ids.isEmpty() || cleanTag.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = nowMillis()
            val prev = ArrayList<Pair<Long, String>>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                val mergedTags = WordFormat.mergeTags(e.tags, cleanTag)
                if (mergedTags != e.tags) {
                    prev.add(e.id to e.tags)
                    store.updateWord(stamp(e, e.copy(tags = mergedTags, updatedAt = now), now))
                }
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun deleteWords(ids: Collection<Long>): List<WordEntry> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        val deleted = txRunner.run {
            val now = nowMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.deleteWordById(id)
                store.recordDeletedWord(SearchFold.normalizeKey(e.word), now)
            }
            prev
        }
        if (deleted.isNotEmpty()) requestWidgetRefresh()
        deleted
    }

    /** Yalnızca SRS/tekrar/durum alanlarını geri yükler; aradaki metin/not/zenginleştirme ve yeni tekrarları ezmez. */
    suspend fun restoreReviewStates(snapshots: List<WordEntry>): Int = withContext(ioDispatcher) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            val now = nowMillis()
            var count = 0
            for (prev in snapshots) {
                val row = store.getById(prev.id) ?: continue
                if (row.lastReviewedAt != prev.lastReviewedAt) continue
                store.updateWord(
                    stamp(
                        old = row,
                        new = row.copy(
                            suspended = prev.suspended,
                            learned = prev.learned,
                            srsInterval = prev.srsInterval,
                            srsEase = prev.srsEase,
                            srsReps = prev.srsReps,
                            dueAt = prev.dueAt,
                            lastReviewedAt = prev.lastReviewedAt,
                            updatedAt = prev.updatedAt
                        ),
                        now = now
                    )
                )
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    suspend fun restoreTags(snapshots: List<Pair<Long, String>>): Int = withContext(ioDispatcher) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            val now = nowMillis()
            var count = 0
            for ((id, prevTags) in snapshots) {
                val row = store.getById(id) ?: continue
                store.updateWord(stamp(row, row.copy(tags = prevTags), now))
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    suspend fun restoreDeletedWords(snapshots: List<WordEntry>): Int = withContext(ioDispatcher) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            val now = nowMillis()
            var count = 0
            for (prev in snapshots) {
                val key = SearchFold.normalizeKey(prev.word)
                if (store.findByWordLower(key) != null) continue
                store.upsertRestore(stamp(null, prev.copy(contentAt = now), now))
                store.removeDeletedWord(key)
                store.clearMissingLookupWords(key)
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    fun observeAllWordIds(): Flow<Set<Long>> =
        store.observeAllWords().map { list -> list.mapTo(HashSet()) { it.id } }

    override suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(ioDispatcher) {
        val updated = txRunner.run {
            val now = nowMillis()
            // Kelime bu arada silindiyse sahipsiz inceleme kaydı oluşturma
            val current = store.getById(entry.id) ?: return@run entry
            val r = Srs.schedule(current, grade, now)
            val correct = grade != Srs.Grade.AGAIN
            val next = stamp(
                old = current,
                new = current.copy(
                    srsInterval = r.interval,
                    srsEase = r.ease,
                    srsReps = r.reps,
                    dueAt = r.dueAt,
                    learned = r.learned,
                    lastReviewedAt = now,
                    correctCount = current.correctCount + if (correct) 1 else 0,
                    wrongCount = current.wrongCount + if (correct) 0 else 1
                ),
                now = now
            )
            store.updateWord(next)
            store.insertReview(
                ReviewRecord(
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

    suspend fun undoReview(previous: WordEntry) = withContext(ioDispatcher) {
        txRunner.run {
            // Yalnızca SRS alanlarını geri al; aradaki düzenleme ve AI içeriği korunur
            val now = nowMillis()
            val row = store.getById(previous.id) ?: return@run
            store.updateWord(
                stamp(
                    old = row,
                    new = row.copy(
                        learned = previous.learned,
                        srsInterval = previous.srsInterval,
                        srsEase = previous.srsEase,
                        srsReps = previous.srsReps,
                        dueAt = previous.dueAt,
                        lastReviewedAt = previous.lastReviewedAt,
                        correctCount = previous.correctCount,
                        wrongCount = previous.wrongCount
                    ),
                    now = now
                )
            )
            store.markLatestReviewUndone(previous.id)
        }
        requestWidgetRefresh()
    }

    suspend fun logAnswer(wordId: Long, correct: Boolean, kind: String) = withContext(ioDispatcher) {
        txRunner.run {
            if (store.getById(wordId) == null) return@run
            if (correct) store.incrementCorrect(wordId) else store.incrementWrong(wordId)
            store.insertReview(
                ReviewRecord(
                    wordId = wordId,
                    reviewedAt = nowMillis(),
                    correct = correct,
                    kind = kind
                )
            )
        }
    }

    suspend fun undoPracticeAnswer(wordId: Long, wasCorrect: Boolean) = withContext(ioDispatcher) {
        txRunner.run {
            if (wasCorrect) store.decrementCorrect(wordId) else store.decrementWrong(wordId)
            store.markLatestReviewUndone(wordId)
        }
    }

    suspend fun deleteWord(id: Long) = withContext(ioDispatcher) {
        txRunner.run {
            val existing = store.getById(id)
            store.deleteWordById(id)
            if (existing != null) {
                store.recordDeletedWord(SearchFold.normalizeKey(existing.word), nowMillis())
            }
        }
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(ioDispatcher) {
        txRunner.run {
            val now = nowMillis()
            val key = SearchFold.normalizeKey(entry.word)
            store.upsertRestore(stamp(null, entry.copy(contentAt = now), now))
            store.removeDeletedWord(key)
            store.clearMissingLookupWords(key)
        }
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(ioDispatcher) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = nowMillis()
        val existingByKey = store.getAllWordsOnce()
            .associateByTo(HashMap()) { SearchFold.normalizeKey(it.word) }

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
                        val freshEntity = stamp(
                            old = null,
                            new = incoming.copy(
                                id = 0L,
                                word = cleanWord,
                                turkish = cleanTr,
                                createdAt = incoming.createdAt.takeIf { it > 0 } ?: now,
                                updatedAt = incoming.updatedAt.takeIf { it > 0 } ?: now,
                                dueAt = incoming.dueAt.takeIf { it > 0 } ?: now,
                                contentAt = maxOf(incoming.contentAt, now)
                            ),
                            now = now
                        )
                        val id = store.insertWord(freshEntity)
                        store.removeDeletedWord(key)
                        store.clearMissingLookupWords(key)
                        existingByKey[key] = freshEntity.copy(id = id)
                        added++
                    } else {
                        val existing = existingEntity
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
                        val stamped = stamp(
                            old = existing,
                            new = if (!takeProgress) {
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
                            },
                            now = now
                        )
                        val merged = if (stamped.contentAt <= 0L) stamped.copy(contentAt = now) else stamped
                        store.updateWord(merged)
                        store.removeDeletedWord(key)
                        store.clearMissingLookupWords(key)
                        existingByKey[key] = merged
                        updated++
                    }
                }
            }
        }
        requestWidgetRefresh()
        ImportStats(added = added, updated = updated, skipped = skipped)
    }

    suspend fun getBackupReviewsOnce(): List<BackupReview> = withContext(ioDispatcher) {
        val wordById = store.getAllWordsOnce().associate { it.id to it.word }
        store.getAllReviewsOnce().mapNotNull { r ->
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

    suspend fun importBackup(backup: ParsedBackup): ImportStats = withContext(ioDispatcher) {
        val wordStats = importWords(backup.words)
        if (backup.reviews.isEmpty()) return@withContext wordStats

        val idByKey = store.getAllWordsOnce().associate { SearchFold.normalizeKey(it.word) to it.id }
        val seen = HashSet<Triple<Long, Long, String>>()
        var reviewsAdded = 0

        for (chunk in backup.reviews.chunked(200)) {
            txRunner.run {
                for (rev in chunk) {
                    val wordId = idByKey[SearchFold.normalizeKey(rev.word)] ?: continue
                    if (rev.reviewedAt <= 0L) continue
                    val kind = rev.kind.ifBlank { "review" }
                    if (!seen.add(Triple(wordId, rev.reviewedAt, kind))) continue
                    if (store.countMatchingReview(wordId, rev.reviewedAt, kind) > 0) continue
                    val ease = rev.ease.takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                    store.insertReview(
                        ReviewRecord(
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

    suspend fun getLastSeenAt(entry: WordEntry): Long = withContext(ioDispatcher) {
        val logged = store.getLastLookupEventAt(SearchFold.normalizeKey(entry.word))
        if (logged > 0L) logged else maxOf(entry.lastReviewedAt, entry.createdAt)
    }

    suspend fun recordLookupEvent(
        word: String,
        source: String = LookupEventRecord.SOURCE_POPUP,
        result: String = "",
        at: Long = nowMillis()
    ): Long = withContext(ioDispatcher) {
        val key = SearchFold.normalizeKey(word)
        if (key.isEmpty()) return@withContext 0L
        store.insertLookupEvent(
            LookupEventRecord(
                wordLower = key,
                at = at,
                source = source,
                result = result
            )
        )
    }

    /**
     * RecallGate cevabını işler:
     * - Biliyordum + dueAt > now -> aralığa dokunmaz, yalnızca `knew` kaydı yazar.
     * - Biliyordum + dueAt <= now -> GOOD ile SRS günceller + `knew` kaydı yazar.
     * - Unutmuşum -> AGAIN ile SRS günceller + `forgot` kaydı yazar (ek registerLookup cezası yok).
     */
    suspend fun resolveRecallGate(
        wordId: Long,
        remembered: Boolean,
        now: Long = nowMillis()
    ): WordEntry? = withContext(ioDispatcher) {
        var didUpdateWord = false
        val result = txRunner.run {
            val current = store.getById(wordId) ?: return@run null
            val key = SearchFold.normalizeKey(current.word)
            val grade = RecallGate.gradeFor(current, remembered, now)
            store.insertLookupEvent(
                LookupEventRecord(
                    wordLower = key,
                    at = now,
                    source = LookupEventRecord.SOURCE_POPUP,
                    result = if (remembered) LearningReport.RESULT_KNEW else LearningReport.RESULT_FORGOT
                )
            )
            if (grade == null) {
                current
            } else {
                val r = Srs.schedule(current, grade, now)
                val correct = grade != Srs.Grade.AGAIN
                val next = stamp(
                    old = current,
                    new = current.copy(
                        srsInterval = r.interval,
                        srsEase = r.ease,
                        srsReps = r.reps,
                        dueAt = r.dueAt,
                        learned = r.learned,
                        lastReviewedAt = now,
                        correctCount = current.correctCount + if (correct) 1 else 0,
                        wrongCount = current.wrongCount + if (correct) 0 else 1
                    ),
                    now = now
                )
                store.updateWord(next)
                store.insertReview(
                    ReviewRecord(
                        wordId = current.id,
                        reviewedAt = now,
                        correct = correct,
                        kind = "review",
                        grade = grade.name,
                        prevInterval = current.srsInterval,
                        ease = current.srsEase
                    )
                )
                didUpdateWord = true
                next
            }
        }
        if (didUpdateWord) requestWidgetRefresh()
        result
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeLearningReport(nowProvider: () -> Long = { nowMillis() }): Flow<LearningReport> =
        minuteTicker().flatMapLatest { _ ->
            val now = nowProvider()
            val since = (now - 365L * Srs.DAY_MS).coerceAtLeast(0L)
            combine(
                store.observeLookupEventsSince(since),
                store.observeAllWords()
            ) { events, words ->
                val byLower = words.associateBy { SearchFold.normalizeKey(it.word) }
                LearningReport.compute(events, byLower, nowProvider())
            }
        }.flowOn(Dispatchers.Default)

    fun observeMissingLookupWords(): Flow<List<String>> = store.observeMissingLookupWords()

    suspend fun clearMissingLookupWords(word: String) = withContext(ioDispatcher) {
        val key = SearchFold.normalizeKey(word)
        if (key.isNotEmpty()) store.clearMissingLookupWords(key)
    }

    suspend fun computeBestStudyHour(now: Long = nowMillis()): com.snapword.app.domain.study.BestHourReport =
        withContext(ioDispatcher) {
            val fromPacks = packReviews().map {
                ReviewRecord(wordId = it.packWordId, reviewedAt = it.reviewedAt, correct = it.correct)
            }
            com.snapword.app.domain.study.BestStudyHour.compute(store.getAllReviewsOnce() + fromPacks, now)
        }

    suspend fun exportSyncData(): com.snapword.app.domain.sync.LocalWordSyncData = withContext(ioDispatcher) {
        com.snapword.app.domain.sync.LocalWordSyncData(
            words = store.getAllWordsOnce(),
            reviews = store.getAllReviewsOnce(),
            deletedWords = store.getDeletedWordsOnce()
        )
    }

    suspend fun applySyncMerge(
        mergedWords: Map<String, com.snapword.app.domain.sync.SyncWord>,
        mergedCounters: Map<String, com.snapword.app.domain.sync.SyncWordCounters>,
        mergedReviews: List<com.snapword.app.domain.sync.SyncReviewDto>
    ): Int = withContext(ioDispatcher) {
        val applied = txRunner.run {
            val existingByKey = store.getAllWordsOnce()
                .associateByTo(HashMap()) { SearchFold.normalizeKey(it.word) }
            val idByKey = HashMap<String, Long>(existingByKey.size)
            existingByKey.forEach { (k, w) -> idByKey[k] = w.id }
            var changes = 0

            for ((rawKey, syncWord) in mergedWords) {
                val key = SearchFold.normalizeKey(rawKey)
                if (key.isEmpty()) continue
                val existing = existingByKey[key]
                if (syncWord.isDeleted) {
                    if (existing != null) {
                        store.deleteWordById(existing.id)
                        existingByKey.remove(key)
                        idByKey.remove(key)
                        changes++
                    }
                    store.recordDeletedWord(key, syncWord.deletedAt)
                    continue
                }
                val contentPart = syncWord.parts[com.snapword.app.domain.sync.SyncPayload.PART_CONTENT]
                val content = contentPart?.let { com.snapword.app.domain.sync.SyncPayload.decodeWordContent(it.json) }
                    ?: continue
                val personalPart = syncWord.parts[com.snapword.app.domain.sync.SyncPayload.PART_PERSONAL]
                val personal = personalPart?.let { com.snapword.app.domain.sync.SyncPayload.decodeWordPersonal(it.json) }
                val srsPart = syncWord.parts[com.snapword.app.domain.sync.SyncPayload.PART_SRS]
                val srs = srsPart?.let { com.snapword.app.domain.sync.SyncPayload.decodeWordSrs(it.json) }
                val ctr = mergedCounters[key]
                // Eşitleme sürerken bu cihazda yapılan daha yeni değişiklik ezilmesin
                val keepContent = existing != null && existing.contentAt > contentPart.at
                val keepPersonal = existing != null && existing.personalAt > (personalPart?.at ?: 0L)
                val keepSrs = existing != null && existing.srsAt > (srsPart?.at ?: 0L)
                val contentAt = contentPart.at
                val personalAt = personalPart?.at ?: 0L
                val srsAt = srsPart?.at ?: 0L
                val updatedAt = maxOf(contentAt, personalAt, srsAt)

                val incoming = WordEntry(
                    id = existing?.id ?: 0L,
                    word = content.word.trim().ifEmpty { existing?.word ?: rawKey },
                    phonetic = content.phonetic,
                    partOfSpeech = content.partOfSpeech,
                    turkish = content.turkish,
                    exampleEn = content.exampleEn,
                    exampleTr = content.exampleTr,
                    synonyms = content.synonyms,
                    antonyms = content.antonyms,
                    level = content.level,
                    note = personal?.note ?: existing?.note.orEmpty(),
                    tags = personal?.tags ?: existing?.tags.orEmpty(),
                    learned = srs?.learned ?: existing?.learned ?: false,
                    lookupCount = maxOf(ctr?.lookupCount ?: 0, existing?.lookupCount ?: 1),
                    createdAt = content.createdAt.takeIf { it > 0L } ?: existing?.createdAt ?: updatedAt,
                    updatedAt = maxOf(updatedAt, existing?.updatedAt ?: 0L),
                    srsInterval = srs?.srsInterval ?: existing?.srsInterval ?: 0,
                    srsEase = srs?.srsEase ?: existing?.srsEase ?: Srs.DEFAULT_EASE,
                    srsReps = srs?.srsReps ?: existing?.srsReps ?: 0,
                    dueAt = srs?.dueAt ?: existing?.dueAt ?: updatedAt,
                    lastReviewedAt = srs?.lastReviewedAt ?: existing?.lastReviewedAt ?: 0L,
                    correctCount = maxOf(ctr?.correctCount ?: 0, existing?.correctCount ?: 0),
                    wrongCount = maxOf(ctr?.wrongCount ?: 0, existing?.wrongCount ?: 0),
                    contextSentence = content.contextSentence,
                    suspended = srs?.suspended ?: existing?.suspended ?: false,
                    enrichState = content.enrichState.ifBlank { WordEntry.ENRICH_DONE },
                    contentAt = contentAt,
                    personalAt = personalAt,
                    srsAt = srsAt
                )
                val entry = if (existing == null) incoming else incoming.keepNewerParts(existing, keepContent, keepPersonal, keepSrs)
                if (entry == existing) continue // Değişmeyen satırı yeniden yazma
                if (existing == null) {
                    val newId = store.insertWord(entry)
                    existingByKey[key] = entry.copy(id = newId)
                    idByKey[key] = newId
                } else {
                    store.updateWord(entry)
                    existingByKey[key] = entry
                }
                store.removeDeletedWord(key)
                store.clearMissingLookupWords(key)
                changes++
            }

            if (mergedReviews.isNotEmpty()) {
                val existingReviews = store.getAllReviewsOnce()
                val keyById = existingByKey.entries.associate { (k, v) -> v.id to k }
                val existingByTriple = HashMap<Triple<Long, Long, String>, ReviewRecord>(existingReviews.size)
                for (r in existingReviews) {
                    if (r.wordId in keyById) {
                        existingByTriple[Triple(r.wordId, r.reviewedAt, r.kind.ifBlank { "review" })] = r
                    }
                }
                for (rev in mergedReviews) {
                    val wk = SearchFold.normalizeKey(rev.wordKey)
                    val wordId = idByKey[wk] ?: continue
                    val kind = rev.kind.ifBlank { "review" }
                    val triple = Triple(wordId, rev.reviewedAt, kind)
                    val existingRev = existingByTriple[triple]
                    if (existingRev == null) {
                        val rec = ReviewRecord(
                            wordId = wordId,
                            reviewedAt = rev.reviewedAt,
                            correct = rev.correct,
                            kind = kind,
                            grade = rev.grade,
                            prevInterval = rev.prevInterval.coerceAtLeast(0),
                            ease = rev.ease.takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE,
                            undone = rev.undone
                        )
                        store.insertReview(rec)
                        existingByTriple[triple] = rec
                        changes++
                    } else if (rev.undone && !existingRev.undone) {
                        store.markReviewUndone(wordId, rev.reviewedAt, kind)
                        existingByTriple[triple] = existingRev.copy(undone = true)
                        changes++
                    }
                }
            }
            changes
        }
        if (applied > 0) requestWidgetRefresh()
        applied
    }

    private fun requestWidgetRefresh() {
        runCatching { onWidgetRefresh() }
    }

    companion object {
        /** Defter ve paket cevaplarını gün gün toplar. */
        internal fun mergeDailyStats(a: List<DailyReviewStat>, b: List<DailyReviewStat>): List<DailyReviewStat> =
            if (b.isEmpty()) a else (a + b).groupBy { it.day }
                .map { (day, rows) -> DailyReviewStat(day, rows.sumOf { it.total }, rows.sumOf { it.correct }) }
                .sortedByDescending { it.day }

        private fun WordEntry.keepNewerParts(local: WordEntry, content: Boolean, personal: Boolean, srs: Boolean): WordEntry {
            var out = this
            if (content) out = out.copy(
                word = local.word, phonetic = local.phonetic, partOfSpeech = local.partOfSpeech, turkish = local.turkish,
                exampleEn = local.exampleEn, exampleTr = local.exampleTr, synonyms = local.synonyms, antonyms = local.antonyms,
                level = local.level, contextSentence = local.contextSentence, enrichState = local.enrichState, contentAt = local.contentAt
            )
            if (personal) out = out.copy(note = local.note, tags = local.tags, personalAt = local.personalAt)
            if (srs) out = out.copy(
                learned = local.learned, suspended = local.suspended, srsInterval = local.srsInterval, srsEase = local.srsEase,
                srsReps = local.srsReps, dueAt = local.dueAt, lastReviewedAt = local.lastReviewedAt, srsAt = local.srsAt
            )
            return out
        }

        /**
         * v5 domain bazlı zaman damgalarını tek noktadan günceller:
         * `content`: kelime/anlam/örnek/okunuş/tür/seviye/eş-zıt anlam/bağlam
         * `personal`: not/etiket
         * `srs`: aralık/kolaylık/tekrar/due_at/learned/suspended/last_reviewed_at
         */
        internal fun stamp(old: WordEntry?, new: WordEntry, now: Long): WordEntry {
            if (old == null) {
                val base = new.updatedAt.takeIf { it > 0L } ?: now
                val srsBase = maxOf(new.lastReviewedAt, new.createdAt).takeIf { it > 0L } ?: base
                return new.copy(
                    contentAt = new.contentAt.takeIf { it > 0L } ?: base,
                    personalAt = new.personalAt.takeIf { it > 0L } ?: base,
                    srsAt = new.srsAt.takeIf { it > 0L } ?: srsBase
                )
            }
            val contentChanged = new.word != old.word ||
                new.turkish != old.turkish ||
                new.exampleEn != old.exampleEn ||
                new.exampleTr != old.exampleTr ||
                new.phonetic != old.phonetic ||
                new.partOfSpeech != old.partOfSpeech ||
                new.level != old.level ||
                new.synonyms != old.synonyms ||
                new.antonyms != old.antonyms ||
                new.contextSentence != old.contextSentence
            val personalChanged = new.note != old.note || new.tags != old.tags
            val srsChanged = new.srsInterval != old.srsInterval ||
                new.srsEase != old.srsEase ||
                new.srsReps != old.srsReps ||
                new.dueAt != old.dueAt ||
                new.learned != old.learned ||
                new.suspended != old.suspended ||
                new.lastReviewedAt != old.lastReviewedAt
            return new.copy(
                contentAt = if (contentChanged) now else old.contentAt,
                personalAt = if (personalChanged) now else old.personalAt,
                srsAt = if (srsChanged) now else old.srsAt
            )
        }
    }
}
