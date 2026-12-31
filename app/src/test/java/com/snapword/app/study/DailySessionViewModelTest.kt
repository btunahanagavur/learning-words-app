package com.snapword.app.study

import com.snapword.app.data.local.toEntity
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.screens.DailySessionUiState
import com.snapword.app.ui.screens.DailySessionViewModel
import com.snapword.app.ui.screens.SessionConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executors
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class DailySessionViewModelTest {
    private lateinit var main: ExecutorCoroutineDispatcher
    private val now = System.currentTimeMillis()

    @Before fun setUp() {
        main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        Dispatchers.setMain(main)
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
        main.close()
    }

    private fun fresh(id: Long) = WordEntry(
        id = id, word = "word$id", turkish = "anlam$id", dueAt = now - 1000, createdAt = now - id, updatedAt = now
    )

    private fun mature(id: Long, word: String) = fresh(id).copy(
        word = word, srsInterval = 30, srsReps = 5, lastReviewedAt = now - 30 * Srs.DAY_MS, dueAt = now - Srs.DAY_MS
    )

    private suspend fun <T> ui(block: () -> T): T = withContext(Dispatchers.Main) { block() }

    private suspend fun DailySessionViewModel.await(what: (DailySessionUiState) -> Boolean): DailySessionUiState =
        withTimeout(5_000) { state.first(what) }.also { ui { } }

    private suspend fun start(dao: InMemoryWordDao, cfg: SessionConfig = SessionConfig(dailyNewLimit = 5)): DailySessionViewModel {
        val vm = ui { DailySessionViewModel(WordRepository(RoomWordStore(dao)), { cfg }, random = Random(3)) }
        vm.await { !it.loading }
        return vm
    }

    private suspend fun DailySessionViewModel.advance() {
        val seq = state.value.questionSeq
        ui { next() }
        await { it.finished || it.questionSeq > seq || it.error != null }
    }

    @Test fun allCorrectSessionSavesEveryWordOnce() = runBlocking {
        val dao = InMemoryWordDao((1L..9L).map { fresh(it).toEntity() })
        val vm = start(dao)
        assertEquals(5, vm.state.value.planned) // günlük yeni kelime sınırı
        while (!vm.state.value.finished) {
            val q = vm.state.value.question!!
            ui { vm.choose(q.correctOption) }
            vm.advance()
        }
        assertEquals(5, vm.state.value.completed)
        assertEquals(5, vm.state.value.firstTryCorrect)
        assertEquals(5, vm.state.value.newWords)
        assertEquals(5, dao.reviews.size)
        assertEquals(5, dao.words.values.count { it.srsInterval == 1 })

        // Aynı gün ikinci tur: yeni kelime hakkı bitti
        ui { vm.start() }
        vm.await { it.finished }
        assertEquals(0, vm.state.value.planned)
    }

    @Test fun wrongWordComesBackAndIsReportedOnce() = runBlocking {
        val dao = InMemoryWordDao((1L..9L).map { fresh(it).toEntity() })
        val vm = start(dao)
        val missed = vm.state.value.question!!.entry.id
        ui { vm.dontKnow() }
        vm.advance()
        assertEquals(0, vm.state.value.completed)
        var seenAgain = false
        while (!vm.state.value.finished) {
            val q = vm.state.value.question!!
            if (q.entry.id == missed) seenAgain = true
            ui { vm.choose(q.correctOption) }
            vm.advance()
        }
        assertTrue(seenAgain)
        assertEquals(5, vm.state.value.completed)
        assertEquals(4, vm.state.value.firstTryCorrect)
        assertEquals(listOf(missed), vm.state.value.struggled.map { it.id })
        assertEquals(1, dao.words[missed]!!.srsInterval)
        assertEquals(1, dao.words[missed]!!.wrongCount)
    }

    @Test fun sameWordIsAskedAtMostThreeTimes() = runBlocking {
        val dao = InMemoryWordDao(listOf(mature(1, "resilient").toEntity()))
        val vm = start(dao)
        while (!vm.state.value.finished) {
            ui { if (vm.state.value.question!!.kind == QuestionKind.SELF) vm.reveal() }
            ui { vm.dontKnow() }
            vm.advance()
        }
        assertEquals(3, dao.reviews.size)
        assertEquals(1, vm.state.value.completed)
    }

    @Test fun acceptAnywayTurnsWrongTypedAnswerIntoGood() = runBlocking {
        val dao = InMemoryWordDao(listOf(mature(1, "resilient").toEntity()))
        val vm = start(dao)
        assertEquals(QuestionKind.TYPE_WORD, vm.state.value.question!!.kind)
        ui { vm.submitTyped("hardy") }
        assertEquals(Verdict.WRONG, vm.state.value.verdict)
        assertEquals("Karar kesinleşmeden kayıt yapılmamalı", 0, dao.reviews.size)
        ui { vm.acceptAnyway() }
        vm.advance()
        assertEquals("GOOD", dao.reviews.single().grade)
        assertEquals(65, dao.words[1]!!.srsInterval)
    }

    @Test fun hintLowersGradeAndDoubleTapSavesOnce() = runBlocking {
        val dao = InMemoryWordDao(listOf(mature(1, "resilient").toEntity()))
        val vm = start(dao)
        ui { vm.showHint(); vm.submitTyped("resilient"); vm.next(); vm.next(); vm.next() }
        vm.await { it.finished }
        assertEquals(1, dao.reviews.size)
        assertEquals("HARD", dao.reviews.single().grade)
    }

    @Test fun alreadyKnownNewWordSkipsAhead() = runBlocking {
        val dao = InMemoryWordDao((1L..9L).map { fresh(it).toEntity() })
        val vm = start(dao, SessionConfig(dailyNewLimit = 1))
        val id = vm.state.value.question!!.entry.id
        ui { vm.alreadyKnowIt() }
        vm.await { it.finished }
        assertEquals("EASY", dao.reviews.single().grade)
        assertEquals(4, dao.words[id]!!.srsInterval)
    }

    @Test fun wordDeletedDuringSessionIsSkipped() = runBlocking {
        val dao = InMemoryWordDao((1L..9L).map { fresh(it).toEntity() })
        val vm = start(dao, SessionConfig(dailyNewLimit = 2))
        val first = vm.state.value.question!!
        dao.words.keys.filter { it != first.entry.id }.toList().forEach { dao.deleteWordById(it) }
        ui { vm.dontKnow() }
        vm.advance()
        assertEquals(1, vm.state.value.planned)
        assertEquals("Şık kalmasa da oturum sürmeli", first.entry.id, vm.state.value.question!!.entry.id)
    }

    @Test fun failedSaveKeepsAnswerAndCanBeRetried() = runBlocking {
        val dao = InMemoryWordDao(listOf(mature(1, "resilient").toEntity()))
        val vm = start(dao)
        ui { vm.submitTyped("resilient") }
        dao.failWrites = true
        vm.advance()
        assertNotNull(vm.state.value.error)
        assertEquals(Verdict.CORRECT, vm.state.value.verdict)
        dao.failWrites = false
        ui { vm.next() }
        vm.await { it.finished }
        assertEquals(1, dao.reviews.size)
    }

    @Test fun undoReviewKeepsEditsMadeInBetween() = runBlocking {
        val before = mature(1, "resilient")
        val dao = InMemoryWordDao(listOf(before.toEntity()))
        val repo = WordRepository(RoomWordStore(dao))
        repo.applyReview(before, Srs.Grade.AGAIN)
        dao.words[1] = dao.words[1]!!.copy(turkish = "dirençli", level = "B2")
        repo.undoReview(before)
        val row = dao.words[1]!!
        assertEquals(30, row.srsInterval)
        assertEquals("dirençli", row.turkish)
        assertEquals("B2", row.level)
        assertEquals(1, dao.reviews.size)
        assertTrue(dao.reviews.single().undone)
    }

    @Test fun reviewOfDeletedWordLeavesNoOrphanRecord() = runBlocking {
        val dao = InMemoryWordDao(emptyList())
        WordRepository(RoomWordStore(dao)).applyReview(mature(1, "resilient"), Srs.Grade.GOOD)
        assertEquals(0, dao.reviews.size)
    }
}
