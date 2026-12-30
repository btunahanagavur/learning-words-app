package com.snapword.app.data.local

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.BeforeTest
import kotlin.test.Test

abstract class WordStoreContractTest {

    protected lateinit var store: WordStore

    protected abstract fun createStore(): WordStore
    protected open fun closeStore(store: WordStore) = Unit

    @BeforeTest
    fun setUpContract() {
        store = createStore()
    }

    @AfterTest
    fun tearDownContract() {
        closeStore(store)
    }

    @Test
    fun crudAndWordLowerNormalizationMatch() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "  Resilient  ",
                turkish = "  dayanıklı, esnek  ",
                phonetic = "/rɪˈzɪl.jənt/",
                partOfSpeech = "sıfat",
                level = "B2",
                tags = "Kitap, B2",
                note = "Önemli kelime",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        assertTrue(id > 0L)

        val byId = store.getById(id)
        assertNotNull(byId)
        assertEquals("Resilient", byId!!.word)
        assertEquals("dayanıklı, esnek", byId.turkish)

        val byLower = store.findByWordLower(SearchFold.normalizeKey("resilient"))
        assertNotNull(byLower)
        assertEquals(id, byLower!!.id)

        store.updateWord(byId.copy(turkish = "dirençli", learned = true, srsInterval = 21, srsReps = 2))
        val updated = store.getById(id)!!
        assertEquals("dirençli", updated.turkish)
        assertTrue(updated.learned)
        assertEquals(1, store.observeLearnedCount().first())
        assertEquals(1, store.observeTotalCount().first())

        store.deleteWordById(id)
        assertNull(store.getById(id))
        assertEquals(0, store.observeTotalCount().first())
    }

    @Test
    fun fts4SearchAndTriggersStayInSyncOnInsertUpdateDelete() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "ephemeral",
                turkish = "geçici, kısa ömürlü",
                note = "Şiirsel kullanım",
                tags = "Edebiyat",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        // Prefix English match
        assertEquals(listOf(id), store.observeFtsSearch("ephem*").first().map { it.id })
        // Turkish folded match
        assertEquals(listOf(id), store.observeFtsSearch("gecici*").first().map { it.id })
        // Update replaces FTS index entry
        val cur = store.getById(id)!!
        store.updateWord(cur.copy(turkish = "kalıcı olmayan"))
        assertTrue(store.observeFtsSearch("gecici*").first().isEmpty())
        assertEquals(listOf(id), store.observeFtsSearch("kalici*").first().map { it.id })
        // Delete clears FTS index entry
        store.deleteWordById(id)
        assertTrue(store.observeFtsSearch("ephem*").first().isEmpty())
        assertTrue(store.observeFtsSearch("kalici*").first().isEmpty())
    }

    @Test
    fun dueUnseenIntroducedPendingAndRequeueWorkIdentically() = runBlocking {
        val now = 1_700_000_000_000L
        val failedId = store.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                enrichState = WordEntry.ENRICH_FAILED,
                createdAt = now - 300_000L,
                updatedAt = now - 300_000L,
                dueAt = now
            )
        )
        val recentPendingId = store.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "canlı",
                enrichState = WordEntry.ENRICH_PENDING,
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        val oldPendingId = store.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                enrichState = WordEntry.ENRICH_PENDING,
                createdAt = now - 240_000L,
                updatedAt = now - 240_000L,
                dueAt = now
            )
        )
        val reviewedDueId = store.insertWord(
            WordEntry(
                word = "calm",
                turkish = "sakin",
                srsReps = 1,
                srsInterval = 1,
                lastReviewedAt = now - Srs.DAY_MS,
                createdAt = now - Srs.DAY_MS,
                updatedAt = now - Srs.DAY_MS,
                dueAt = now - 1_000L
            )
        )
        store.insertWord(
            WordEntry(
                word = "suspendedword",
                turkish = "askıda",
                suspended = true,
                createdAt = now,
                updatedAt = now,
                dueAt = now - 1_000L
            )
        )

        val graceCutoff = now - 120_000L
        assertEquals(listOf(oldPendingId), store.getPendingWordIds(graceCutoff, 10))
        store.requeueFailed()
        assertEquals(listOf(failedId, oldPendingId), store.getPendingWordIds(graceCutoff, 10))
        assertTrue(store.getPendingWordIds(Long.MAX_VALUE, 10).contains(recentPendingId))

        assertEquals(4, store.observeDueCount(now).first())
        assertEquals(4, store.getDueCountOnce(now))
        assertEquals(4, store.getDueWordsOnce(now).size)
        assertEquals(1, store.observeDueReviewCount(now).first())
        assertEquals(3, store.observeUnseenCount(now).first())

        store.insertReview(
            ReviewRecord(
                wordId = reviewedDueId,
                reviewedAt = now,
                correct = true,
                kind = "review",
                grade = "GOOD",
                prevInterval = 1,
                ease = 2.5
            )
        )
        assertEquals(1, store.observeIntroducedSince(now - 60_000L).first())
        assertEquals(0, store.observeIntroducedSince(now + 60_000L).first())
        assertEquals(1, store.countMatchingReview(reviewedDueId, now, "review"))
        assertEquals(0, store.countMatchingReview(reviewedDueId, now + 1, "review"))

        val daily = store.observeDailyReviewStats().first()
        assertEquals(1, daily.size)
        assertEquals(1, daily[0].total)
        assertEquals(1, daily[0].correct)
    }

    @Test
    fun upsertRestoreCountersAndLatestReviewDeleteWork() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "canlı",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        store.upsertRestore(
            WordEntry(
                id = id,
                word = "vivid",
                turkish = "çok canlı",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        assertEquals("çok canlı", store.getById(id)?.turkish)

        // Delete then restore with explicit id
        val snapshot = store.getById(id)!!
        store.deleteWordById(id)
        assertNull(store.getById(id))
        store.upsertRestore(snapshot)
        assertEquals("çok canlı", store.getById(id)?.turkish)

        // Correct / wrong counters clamp at 0
        store.incrementCorrect(id)
        store.incrementCorrect(id)
        store.decrementCorrect(id)
        assertEquals(1, store.getById(id)?.correctCount)
        store.decrementCorrect(id)
        store.decrementCorrect(id)
        assertEquals(0, store.getById(id)?.correctCount)

        store.incrementWrong(id)
        assertEquals(1, store.getById(id)?.wrongCount)
        store.decrementWrong(id)
        store.decrementWrong(id)
        assertEquals(0, store.getById(id)?.wrongCount)

        // Delete latest review
        store.insertReview(ReviewRecord(wordId = id, reviewedAt = now, correct = true, grade = "GOOD"))
        store.insertReview(ReviewRecord(wordId = id, reviewedAt = now + 1000, correct = false, grade = "AGAIN"))
        assertEquals(2, store.getAllReviewsOnce().size)
        store.deleteLatestReviewForWord(id)
        val remaining = store.getAllReviewsOnce()
        assertEquals(1, remaining.size)
        assertEquals("GOOD", remaining.single().grade)

        // Mark latest review undone (tombstone stays in DB, excluded from daily stats)
        store.insertReview(ReviewRecord(wordId = id, reviewedAt = now + 2000, correct = true, kind = "review", grade = "EASY"))
        assertEquals(2, store.observeDailyReviewStats().first().sumOf { it.total })
        store.markLatestReviewUndone(id)
        val afterUndo = store.getAllReviewsOnce()
        assertEquals(2, afterUndo.size)
        assertTrue(afterUndo.first { it.reviewedAt == now + 2000 }.undone)
        assertEquals(1, store.observeDailyReviewStats().first().sumOf { it.total })

        // Mark specific review undone
        store.markReviewUndone(id, now, "review")
        assertTrue(store.getAllReviewsOnce().all { it.undone })
        assertEquals(0, store.observeDailyReviewStats().first().sumOf { it.total })
    }

    @Test
    fun listsTagsRandomAndBackupRoundTripAreIdempotent() = runBlocking {
        val now = 1_700_000_000_000L
        val repo = WordRepository(store)
        val w1 = store.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                tags = "work, daily",
                lookupCount = 5,
                wrongCount = 3,
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        val w2 = store.insertWord(
            WordEntry(
                word = "beacon",
                turkish = "fener",
                tags = "travel",
                lookupCount = 2,
                wrongCount = 1,
                createdAt = now,
                updatedAt = now + 1,
                dueAt = now
            )
        )
        store.insertReview(ReviewRecord(wordId = w1, reviewedAt = now - 10_000, correct = true, grade = "GOOD"))
        store.insertReview(ReviewRecord(wordId = w2, reviewedAt = now, correct = false, grade = "AGAIN"))

        assertEquals(w1, store.observeMostLooked().first().first().id)
        assertEquals(w1, store.observeHardest().first().first().id)
        assertEquals(2, store.observeNonEmptyTags().first().size)
        assertEquals(w2, store.getRandomWordExcluding(w1)?.id)
        assertNotNull(store.getAnyRandomWord())
        assertTrue(store.observeWordCreationDays().first().isNotEmpty())

        val json = BackupManager.exportJson(repo.getAllWordsOnce(), repo.getBackupReviewsOnce(), now)
        val parsed = BackupManager.parseBackup(json, now)
        val firstImport = repo.importBackup(parsed)
        assertEquals(0, firstImport.added)
        assertEquals(0, firstImport.reviewsAdded)
        assertEquals(2, store.getAllWordsOnce().size)
        assertEquals(2, store.getAllReviewsOnce().size)

        // Importing into a fresh store restores words & reviews cleanly, repeating doesn't duplicate
        val secondStore = createStore()
        try {
            val secondRepo = WordRepository(secondStore)
            val imported = secondRepo.importBackup(parsed)
            assertEquals(2, imported.added)
            assertEquals(2, imported.reviewsAdded)
            val reimport = secondRepo.importBackup(parsed)
            assertEquals(0, reimport.added)
            assertEquals(0, reimport.reviewsAdded)
            assertEquals(2, secondStore.getAllWordsOnce().size)
            assertEquals(2, secondStore.getAllReviewsOnce().size)
        } finally {
            closeStore(secondStore)
        }
    }
}
