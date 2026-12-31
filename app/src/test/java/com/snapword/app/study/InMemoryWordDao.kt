package com.snapword.app.study

import com.snapword.app.data.local.DailyReviewStatRow
import com.snapword.app.data.local.DeletedWordEntity
import com.snapword.app.data.local.LookupEventEntity
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.WordEntity
import com.snapword.app.data.local.WordStatusCountsRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Oturum testleri için bellek içi DAO; yalnızca gereken sorgular uygulanır. */
class InMemoryWordDao(words: List<WordEntity>) : WordDao {
    val words = LinkedHashMap<Long, WordEntity>().apply { words.forEach { put(it.id, it) } }
    val reviews = mutableListOf<ReviewLogEntity>()
    val lookupEvents = mutableListOf<LookupEventEntity>()
    val deletedWords = linkedMapOf<String, DeletedWordEntity>()
    var failWrites = false

    private fun unseen(w: WordEntity) = w.lastReviewedAt == 0L && w.srsReps == 0 && !w.learned
    private fun due(now: Long) = words.values.filter { !it.suspended && it.dueAt <= now }

    override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(due(now).count { !unseen(it) })
    override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(due(now).count { unseen(it) })
    override fun observeStatusCounts(now: Long): Flow<WordStatusCountsRow> = flowOf(
        WordStatusCountsRow(
            total = words.size,
            queued = words.values.count { !it.suspended && it.dueAt <= now },
            learning = words.values.count { !it.suspended && it.dueAt > now && !it.learned },
            learned = words.values.count { !it.suspended && it.dueAt > now && it.learned },
            paused = words.values.count { it.suspended }
        )
    )
    override fun observePausedUnseenCount(): Flow<Int> = flowOf(words.values.count { it.suspended && it.lastReviewedAt == 0L })
    override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(
        reviews.filter { it.kind == "review" && !it.undone }.groupBy { it.wordId }.count { (_, r) -> r.minOf { it.reviewedAt } >= since }
    )
    override suspend fun getById(id: Long): WordEntity? = words[id]
    override suspend fun getAllWordsOnce(): List<WordEntity> = words.values.toList()
    override suspend fun updateWord(entity: WordEntity) {
        check(!failWrites) { "disk dolu" }
        if (entity.id in words) words[entity.id] = entity
    }
    override suspend fun insertReview(review: ReviewLogEntity): Long {
        reviews += review
        return reviews.size.toLong()
    }
    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        reviews.indexOfLast { it.wordId == wordId }.takeIf { it >= 0 }?.let { reviews.removeAt(it) }
    }
    override suspend fun markLatestReviewUndone(wordId: Long) {
        val idx = reviews.indexOfLast { it.wordId == wordId && !it.undone }
        if (idx >= 0) {
            reviews[idx] = reviews[idx].copy(undone = true)
        }
    }
    override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {
        for (i in reviews.indices) {
            val r = reviews[i]
            if (r.wordId == wordId && r.reviewedAt == reviewedAt && r.kind == kind) {
                reviews[i] = r.copy(undone = true)
            }
        }
    }
    override suspend fun deleteWordById(id: Long) { words.remove(id) }

    override suspend fun insertLookupEvent(event: LookupEventEntity): Long {
        val id = lookupEvents.size + 1L
        lookupEvents += event.copy(id = id)
        return id
    }
    override suspend fun getLastLookupEventAt(wordLower: String): Long =
        lookupEvents.filter { it.wordLower == wordLower && it.result != "missing" }.maxOfOrNull { it.at } ?: 0L
    override suspend fun getLookupEventsSince(since: Long): List<LookupEventEntity> =
        lookupEvents.filter { it.at >= since }
    override fun observeLookupEventsSince(since: Long): Flow<List<LookupEventEntity>> =
        flowOf(lookupEvents.filter { it.at >= since })
    override fun observeMissingLookupWords(): Flow<List<String>> = flowOf(
        lookupEvents.filter { it.result == "missing" }.groupBy { it.wordLower }
            .entries.sortedByDescending { e -> e.value.maxOf { it.at } }.map { it.key }
    )
    override suspend fun clearMissingLookupWords(wordLower: String) {
        lookupEvents.removeAll { it.wordLower == wordLower && it.result == "missing" }
    }
    override suspend fun upsertDeletedWord(entity: DeletedWordEntity) {
        deletedWords[entity.wordLower] = entity
    }
    override suspend fun removeDeletedWord(wordLower: String) {
        deletedWords.remove(wordLower)
    }
    override suspend fun getDeletedWordsOnce(): List<DeletedWordEntity> = deletedWords.values.toList()

    override fun observeAllWords(): Flow<List<WordEntity>> = flowOf(words.values.toList())
    override fun observeById(id: Long): Flow<WordEntity?> = flowOf(words[id])
    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>> {
        val q = ftsQuery.trim().trimEnd('*').lowercase()
        return flowOf(words.values.filter { q.isEmpty() || it.word.lowercase().contains(q) || it.turkish.lowercase().contains(q) })
    }
    override fun observeTotalCount(): Flow<Int> = flowOf(words.size)
    override fun observeLearnedCount(): Flow<Int> = flowOf(words.values.count { it.learned })
    override fun observeDueCount(now: Long): Flow<Int> = flowOf(due(now).size)
    override fun observeMostLooked(): Flow<List<WordEntity>> = flowOf(words.values.sortedByDescending { it.lookupCount })
    override fun observeHardest(): Flow<List<WordEntity>> = flowOf(words.values.sortedByDescending { it.wrongCount })
    override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(words.values.map { it.tags }.filter { it.isNotBlank() }.distinct())
    override fun observeDailyReviewStats(): Flow<List<DailyReviewStatRow>> = flowOf(emptyList())
    override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())
    override suspend fun findByWordLower(wordLower: String): WordEntity? =
        words.values.firstOrNull { it.wordLower == wordLower }
    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> =
        words.values.filter { it.enrichState == com.snapword.app.domain.WordEntry.ENRICH_PENDING && it.updatedAt < before }.take(limit).map { it.id }
    override suspend fun requeueFailed() {
        words.entries.forEach { (id, w) ->
            if (w.enrichState == com.snapword.app.domain.WordEntry.ENRICH_FAILED) {
                words[id] = w.copy(enrichState = com.snapword.app.domain.WordEntry.ENRICH_PENDING)
            }
        }
    }
    override suspend fun getDueWordsOnce(now: Long): List<WordEntity> = due(now)
    override suspend fun getDueCountOnce(now: Long): Int = due(now).size
    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntity? =
        words.values.firstOrNull { it.id != excludeId }
    override suspend fun getAnyRandomWord(): WordEntity? = words.values.firstOrNull()
    override suspend fun insertWord(entity: WordEntity): Long {
        val nextId = if (entity.id > 0L) entity.id else (words.keys.maxOrNull() ?: 0L) + 1L
        words[nextId] = entity.copy(id = nextId)
        return nextId
    }
    override suspend fun upsertRestore(entity: WordEntity): Long = insertWord(entity)
    override suspend fun getAllReviewsOnce(): List<ReviewLogEntity> = reviews.toList()
    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int =
        reviews.count { it.wordId == wordId && it.reviewedAt == reviewedAt && it.kind == kind }
    override suspend fun incrementCorrect(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(correctCount = it.correctCount + 1) }
    }
    override suspend fun incrementWrong(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(wrongCount = it.wrongCount + 1) }
    }
    override suspend fun decrementCorrect(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(correctCount = (it.correctCount - 1).coerceAtLeast(0)) }
    }
    override suspend fun decrementWrong(wordId: Long) {
        words[wordId]?.let { words[wordId] = it.copy(wrongCount = (it.wrongCount - 1).coerceAtLeast(0)) }
    }
}
