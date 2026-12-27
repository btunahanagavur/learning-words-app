package com.snapword.app

import com.snapword.app.data.local.toEntity
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.EnrichStepOutcome
import com.snapword.app.worker.SweepOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EnrichExecutorTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(TestCoroutineScheduler()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** S5: A word rejected/filtered by both providers is marked FAILED and sweep advances to the next word. */
    @Test
    fun filteredWordMarksFailedAndSweepContinuesToNextWord() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val now = 1_000_000L
        val badId = dao.insertWord(
            WordEntry(word = "filtered", turkish = "filtre", enrichState = WordEntry.ENRICH_PENDING, createdAt = now, updatedAt = now).toEntity()
        )
        val goodId = dao.insertWord(
            WordEntry(word = "resilient", turkish = "dayanıklı", enrichState = WordEntry.ENRICH_PENDING, createdAt = now + 1, updatedAt = now + 1).toEntity()
        )

        val outcome = EnrichExecutor.runSweep(
            ids = listOf(badId, goodId),
            repo = repo,
            delayBetweenMs = 0L
        ) { row ->
            EnrichExecutor.enrichRow(
                row = row,
                repo = repo,
                apiKey = "key",
                model = "gemini-3.5-flash-lite",
                aiTranslate = { w, _, _, _, _ ->
                    if (w == "filtered") throw LookupException("İçerik filtrelendi (SAFETY).")
                    WordEntry(word = w, turkish = "dirençli", level = "B2")
                },
                freeTranslate = {
                    throw LookupException("Ücretsiz sözlükten çeviri alınamadı.")
                }
            )
        }

        assertEquals("Sweep must complete cleanly when only a single word failed permanently", SweepOutcome.DONE, outcome)
        assertEquals(WordEntry.ENRICH_FAILED, repo.getById(badId)?.enrichState)
        assertEquals(WordEntry.ENRICH_DONE, repo.getById(goodId)?.enrichState)
        assertEquals("dirençli", repo.getById(goodId)?.turkish)
    }

    /** S5: Transient 5xx/timeout service error stops the sweep for retry and keeps rows PENDING. */
    @Test
    fun transientErrorStopsSweepAndLeavesRowsPending() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val firstId = dao.insertWord(
            WordEntry(word = "first", turkish = "ilk", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        val secondId = dao.insertWord(
            WordEntry(word = "second", turkish = "ikinci", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        var visited = 0

        val outcome = EnrichExecutor.runSweep(
            ids = listOf(firstId, secondId),
            repo = repo,
            delayBetweenMs = 0L
        ) { row ->
            visited++
            EnrichExecutor.enrichRow(
                row = row,
                repo = repo,
                apiKey = "key",
                model = "gemini-3.5-flash-lite",
                aiTranslate = { _, _, _, _, _ ->
                    throw LookupException("Gemini sunucusu yanıt veremiyor (HTTP 503).", isTransient = true)
                },
                freeTranslate = {
                    throw LookupException("Timeout", isTransient = true)
                }
            )
        }

        assertEquals("Sweep must request retry on transient error", SweepOutcome.RETRY, outcome)
        assertEquals("Sweep must stop at first transient error", 1, visited)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(firstId)?.enrichState)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(secondId)?.enrichState)
    }

    /** Stage 2.2: Keyless background enrichment never calls FreeTranslator and marks rows with meaning DONE. */
    @Test
    fun keylessEnrichSkipsFreeServerAndMarksExistingMeaningDone() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val idWithMeaning = dao.insertWord(
            WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        val idBlank = dao.insertWord(
            WordEntry(word = "zxqv", turkish = "", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        var freeCalls = 0

        val out1 = EnrichExecutor.enrichRow(
            row = repo.getById(idWithMeaning)!!,
            repo = repo,
            apiKey = "",
            model = "",
            freeTranslate = {
                freeCalls++
                throw AssertionError("Must not call FreeTranslator without Gemini key")
            }
        )
        assertEquals(EnrichStepOutcome.DONE, out1)
        assertEquals(WordEntry.ENRICH_DONE, repo.getById(idWithMeaning)?.enrichState)

        val out2 = EnrichExecutor.enrichRow(
            row = repo.getById(idBlank)!!,
            repo = repo,
            apiKey = "",
            model = "",
            freeTranslate = {
                freeCalls++
                throw AssertionError("Must not call FreeTranslator without Gemini key")
            }
        )
        assertEquals(EnrichStepOutcome.DONE, out2)
        assertEquals(0, freeCalls)
    }

    /** T1: Plain-text imported meaning stays intact while AI fills only blank fields. */
    @Test
    fun plainTextImportedMeaningIsNotOverwrittenByAi() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val parsed = BackupManager.parsePlainText("resilient = dayanıklı", now = 1_000L)
        repo.importWords(parsed)
        val row = repo.getAllWordsOnce().single()

        val outcome = EnrichExecutor.enrichRow(
            row = row,
            repo = repo,
            apiKey = "key",
            model = "gemini-3.5-flash-lite",
            aiTranslate = { w, _, _, _, _ ->
                WordEntry(
                    word = w,
                    turkish = "dirençli",
                    level = "B2",
                    phonetic = "/rɪˈzɪl.jənt/",
                    exampleEn = "She is resilient.",
                    exampleTr = "O dayanıklıdır."
                )
            }
        )

        assertEquals(EnrichStepOutcome.DONE, outcome)
        val updated = repo.getById(row.id)!!
        assertEquals("dayanıklı", updated.turkish)
        assertEquals("B2", updated.level)
        assertEquals("/rɪˈzɪl.jənt/", updated.phonetic)
        assertEquals("She is resilient.", updated.exampleEn)
        assertEquals("O dayanıklıdır.", updated.exampleTr)
        assertEquals(WordEntry.ENRICH_DONE, updated.enrichState)
    }

    /** T5: CONFIG_ERROR returns SweepOutcome.STOP so worker does not chain subsequent batches. */
    @Test
    fun runSweepReturnsStopOnConfigError() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val id1 = dao.insertWord(WordEntry(word = "first", turkish = "ilk", enrichState = WordEntry.ENRICH_PENDING).toEntity())
        val id2 = dao.insertWord(WordEntry(word = "second", turkish = "ikinci", enrichState = WordEntry.ENRICH_PENDING).toEntity())
        var visited = 0

        val outcome = EnrichExecutor.runSweep(
            ids = listOf(id1, id2),
            repo = repo,
            delayBetweenMs = 0L
        ) {
            visited++
            EnrichStepOutcome.CONFIG_ERROR
        }

        assertEquals(SweepOutcome.STOP, outcome)
        assertEquals(1, visited)
    }

    /** P1-11: HTTP 429 returns EnrichStepOutcome.RATE_LIMITED and SweepOutcome.RATE_LIMITED. */
    @Test
    fun rateLimitReturnsRateLimitedOutcome() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val id = dao.insertWord(WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING).toEntity())
        val row = repo.getById(id)!!

        val step = EnrichExecutor.enrichRow(
            row = row,
            repo = repo,
            apiKey = "key",
            model = "gemini-3.5-flash-lite",
            aiTranslate = { _, _, _, _, _ -> throw LookupException("HTTP 429", isRateLimit = true) },
            freeTranslate = { throw LookupException("HTTP 429", isRateLimit = true) }
        )
        assertEquals(EnrichStepOutcome.RATE_LIMITED, step)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(id)?.enrichState)

        val sweep = EnrichExecutor.runSweep(
            ids = listOf(id),
            repo = repo,
            delayBetweenMs = 0L
        ) { EnrichStepOutcome.RATE_LIMITED }
        assertEquals(SweepOutcome.RATE_LIMITED, sweep)
    }
}
