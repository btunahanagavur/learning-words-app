package com.snapword.app

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.popup.LookupViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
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
class LookupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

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

    @Test
    fun refreshAfterUndoIsIgnoredAndKeepsUndoneState() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        var aiCalls = 0
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _ ->
                aiCalls++
                WordEntry(word = "resilient", turkish = "dirençli")
            }
        )
        val vm = LookupViewModel(repo, pipeline, autoSaveProvider = { true })

        vm.startWithText("resilient")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching && vm.state.value.lastUpsert != null
        }
        val callsBeforeUndo = aiCalls

        vm.undo()
        awaitUntil { vm.state.value.undone && repo.getAllWordsOnce().isEmpty() }
        assertTrue(vm.state.value.undone)

        vm.refreshCurrent()
        delay(50L)
        assertTrue("Refresh must not clear undone state", vm.state.value.undone)
        assertEquals("Refresh after Undo must not hit AI", callsBeforeUndo, aiCalls)
    }

    @Test
    fun offlineErrorDuringRefreshPreservesExistingReadyCard() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        var failOnline = false
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "vivid", turkish = "canlı", ipa = "/ˈvɪv.ɪd/") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _ ->
                if (failOnline) throw LookupException("İnternet bağlantısı yok.", isNetworkOffline = true)
                WordEntry(word = "vivid", turkish = "canlı, parlak", level = "B2")
            }
        )
        val vm = LookupViewModel(repo, pipeline, autoSaveProvider = { true })

        vm.startWithText("vivid")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        val before = vm.state.value.event as LookupEvent.Ready
        assertEquals("canlı, parlak", before.entry.turkish)

        failOnline = true
        vm.refreshCurrent()
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching && !ev.enrichmentNote.isNullOrBlank()
        }

        val after = vm.state.value.event
        assertTrue("Existing Ready card must stay visible on offline refresh", after is LookupEvent.Ready)
        after as LookupEvent.Ready
        assertEquals("canlı, parlak", after.entry.turkish)
        assertFalse(after.isEnriching)
        assertTrue(after.enrichmentNote.orEmpty().isNotBlank())
    }

    @Test
    fun switchingWordChipsDefersUnfinishedEnrichmentForPreviousWord() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        val deferredIds = mutableListOf<Long>()
        val releaseAi = CompletableDeferred<Unit>()
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "anlam-$q") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { w, _, _, _ ->
                releaseAi.await()
                WordEntry(word = w, turkish = "ai-$w")
            }
        )
        val vm = LookupViewModel(
            repository = repo,
            pipeline = pipeline,
            autoSaveProvider = { true },
            onScheduleDeferredEnrich = { id -> deferredIds.add(id) }
        )

        vm.startWithText("Wait this resilient team never gives up")
        vm.selectWordFromMessage("resilient")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.isEnriching && vm.state.value.lastUpsert != null
        }

        val firstId = vm.state.value.lastUpsert!!.id
        // Switch from A ("resilient") to B ("team") while A is still enriching
        vm.selectWordFromMessage("team")
        awaitUntil { firstId in deferredIds }

        assertTrue("Switching chips must defer enrichment for previous word id=$firstId", firstId in deferredIds)
        releaseAi.complete(Unit)
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
    }

    @Test
    fun waitingForClipboardSurvivesInViewModelStateAndResolves() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(dao)
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "esnek") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" }
        )
        val vm = LookupViewModel(repo, pipeline, autoSaveProvider = { true })

        vm.startWaitingForClipboard()
        assertTrue(vm.state.value.waitingForClipboard)

        vm.onClipboardResolved("resilient")
        awaitUntil {
            !vm.state.value.waitingForClipboard &&
                vm.state.value.activeQuery == "resilient" &&
                vm.state.value.event is LookupEvent.Ready
        }
        assertFalse(vm.state.value.waitingForClipboard)
        assertEquals("resilient", vm.state.value.activeQuery)
    }
}
