package com.snapword.app

import com.snapword.app.data.local.toEntity
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.screens.FlashcardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher(TestCoroutineScheduler())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun awaitUntil(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!predicate()) {
                delay(10L)
            }
        }
    }

    /** S1: AGAIN must re-insert the UPDATED entry so a later GOOD+Undo preserves the lapse. */
    @Test
    fun againReinsertsUpdatedEntrySoSubsequentGoodUndoPreservesLapse() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pastDue = System.currentTimeMillis() - 5 * Srs.DAY_MS

        val id1 = dao.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                srsInterval = 30,
                srsReps = 4,
                srsEase = 2.5,
                dueAt = pastDue
            ).toEntity()
        )
        dao.insertWord(WordEntry(word = "vivid", turkish = "canlı", dueAt = pastDue + 1_000L).toEntity())

        val vm = FlashcardViewModel(repo, initialReverse = false)
        awaitUntil { !vm.state.value.loading && vm.state.value.deck.size == 2 }
        assertEquals(id1, vm.state.value.current?.id)

        // Grade AGAIN on "resilient" -> interval drops to 0 (10 dk), reps to 0, re-inserted at end of deck
        vm.grade(Srs.Grade.AGAIN)
        awaitUntil { vm.state.value.index == 1 }
        val afterAgain = repo.getById(id1)!!
        assertEquals(0, afterAgain.srsInterval)
        assertEquals(0, afterAgain.srsReps)
        assertEquals(1, afterAgain.wrongCount)

        // Re-inserted copy in deck must reflect the post-AGAIN state, NOT original 30-day entry
        val reinserted = vm.state.value.deck.last()
        assertEquals(id1, reinserted.id)
        assertEquals(0, reinserted.srsInterval)
        assertEquals(0, reinserted.srsReps)
        assertEquals(1, reinserted.wrongCount)

        // Grade GOOD on "vivid", then GOOD on re-inserted "resilient"
        vm.grade(Srs.Grade.GOOD)
        awaitUntil { vm.state.value.index == 2 }
        assertEquals(id1, vm.state.value.current?.id)

        vm.grade(Srs.Grade.GOOD)
        awaitUntil { vm.state.value.index == 3 }
        val afterSecondGood = repo.getById(id1)!!
        assertEquals(1, afterSecondGood.correctCount)
        assertEquals(1, afterSecondGood.srsInterval)

        // Undo that second GOOD -> must restore post-AGAIN lapse (interval 0, reps 0, wrongCount 1), NOT pre-AGAIN 30 days
        vm.undo()
        awaitUntil { vm.state.value.index == 2 }
        val afterUndo = repo.getById(id1)!!
        assertEquals(0, afterUndo.srsInterval)
        assertEquals(0, afterUndo.srsReps)
        assertEquals(1, afterUndo.wrongCount)
        assertEquals(0, afterUndo.correctCount)
    }

    /** S2: Selecting a tag with no due words auto-enters practice, clearing the tag restores SRS mode. */
    @Test
    fun selectingTagWithNoDueWordsReturnsToSrsModeAfterClearingTag() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val now = System.currentTimeMillis()
        dao.insertWord(WordEntry(word = "dueword", turkish = "vadesi geldi", tags = "work", dueAt = now - 1_000L).toEntity())
        dao.insertWord(WordEntry(word = "future", turkish = "ileride", tags = "travel", dueAt = now + 10 * Srs.DAY_MS).toEntity())

        val vm = FlashcardViewModel(repo, initialReverse = false)
        awaitUntil { !vm.state.value.loading }
        assertFalse(vm.state.value.practiceMode)
        assertFalse(vm.state.value.requestedPractice)
        assertEquals(1, vm.state.value.deck.size)

        vm.selectTag("travel")
        awaitUntil { !vm.state.value.loading && vm.state.value.selectedTag == "travel" }
        assertTrue("Tag with no due words should auto-switch to practice", vm.state.value.practiceMode)
        assertFalse("Auto practice must not mutate requestedPractice", vm.state.value.requestedPractice)

        vm.selectTag(null)
        awaitUntil { !vm.state.value.loading && vm.state.value.selectedTag == null }
        assertFalse("Clearing tag must return to SRS mode", vm.state.value.practiceMode)
        assertEquals(1, vm.state.value.deck.size)
        assertEquals("dueword", vm.state.value.deck[0].word)
    }

    /** P2-Practice: Suspended words excluded from practice deck; practice Undo reverts counts. */
    @Test
    fun practiceDeckExcludesSuspendedWordsAndPracticeUndoRevertsCounts() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val futureDue = System.currentTimeMillis() + 10 * Srs.DAY_MS
        val activeId = dao.insertWord(
            WordEntry(word = "anchor", turkish = "çapa", dueAt = futureDue, suspended = false).toEntity()
        )
        dao.insertWord(
            WordEntry(word = "paused", turkish = "askıda", dueAt = futureDue, suspended = true).toEntity()
        )

        val vm = FlashcardViewModel(repo, initialReverse = false)
        awaitUntil { !vm.state.value.loading }
        assertTrue(vm.state.value.practiceMode)
        assertEquals(listOf(activeId), vm.state.value.deck.map { it.id })

        vm.grade(Srs.Grade.GOOD)
        awaitUntil { vm.state.value.index == 1 }
        assertEquals(1, repo.getById(activeId)?.correctCount)

        vm.undo()
        awaitUntil { vm.state.value.index == 0 }
        assertEquals(0, repo.getById(activeId)?.correctCount)
    }
}
