package com.snapword.app

import com.snapword.app.data.local.toEntity
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.EnrichStepOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrichExecutorTest {

    /** S5: A word rejected/filtered by both providers is marked FAILED and sweep advances to the next word. */
    @Test
    fun filteredWordMarksFailedAndSweepContinuesToNextWord() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        val now = 1_000_000L
        val badId = dao.insertWord(
            WordEntry(word = "filtered", turkish = "filtre", enrichState = WordEntry.ENRICH_PENDING, createdAt = now, updatedAt = now).toEntity()
        )
        val goodId = dao.insertWord(
            WordEntry(word = "resilient", turkish = "dayanıklı", enrichState = WordEntry.ENRICH_PENDING, createdAt = now + 1, updatedAt = now + 1).toEntity()
        )

        val shouldRetry = EnrichExecutor.runSweep(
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

        assertFalse("Sweep must not retry when only a single word failed permanently", shouldRetry)
        assertEquals(WordEntry.ENRICH_FAILED, repo.getById(badId)?.enrichState)
        assertEquals(WordEntry.ENRICH_DONE, repo.getById(goodId)?.enrichState)
        assertEquals("dirençli", repo.getById(goodId)?.turkish)
    }

    /** S5: Transient 5xx/timeout service error stops the sweep for retry and keeps rows PENDING. */
    @Test
    fun transientErrorStopsSweepAndLeavesRowsPending() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        val firstId = dao.insertWord(
            WordEntry(word = "first", turkish = "ilk", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        val secondId = dao.insertWord(
            WordEntry(word = "second", turkish = "ikinci", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        var visited = 0

        val shouldRetry = EnrichExecutor.runSweep(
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

        assertTrue("Sweep must request retry on transient error", shouldRetry)
        assertEquals("Sweep must stop at first transient error", 1, visited)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(firstId)?.enrichState)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(secondId)?.enrichState)
    }

    /** S5: Keyless mode marks un-translatable words FAILED (WORD_ERROR) while offline errors retry (PENDING). */
    @Test
    fun keylessNotFoundMarksFailedWhileKeylessOfflineRetries() = runTest {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        val notFoundId = dao.insertWord(
            WordEntry(word = "zxqv", turkish = "bilinmiyor", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )
        val offlineId = dao.insertWord(
            WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING).toEntity()
        )

        val notFoundOutcome = EnrichExecutor.enrichRow(
            row = repo.getById(notFoundId)!!,
            repo = repo,
            apiKey = "",
            model = "",
            freeTranslate = { throw LookupException("Çeviri bulunamadı.") }
        )
        assertEquals(EnrichStepOutcome.WORD_ERROR, notFoundOutcome)
        assertEquals(WordEntry.ENRICH_FAILED, repo.getById(notFoundId)?.enrichState)

        val offlineOutcome = EnrichExecutor.enrichRow(
            row = repo.getById(offlineId)!!,
            repo = repo,
            apiKey = "",
            model = "",
            freeTranslate = { throw LookupException("İnternet yok.", isNetworkOffline = true) }
        )
        assertEquals(EnrichStepOutcome.RETRYABLE_ERROR, offlineOutcome)
        assertEquals(WordEntry.ENRICH_PENDING, repo.getById(offlineId)?.enrichState)
    }
}
