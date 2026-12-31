package com.snapword.app

import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.popup.LookupViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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
class LookupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher(TestCoroutineScheduler())
    private val createdVms = mutableListOf<LookupViewModel>()

    private fun createVm(
        repository: WordRepository,
        pipeline: TranslationPipeline,
        autoSaveProvider: () -> Boolean,
        onScheduleDeferredEnrich: (Long) -> Unit = {},
        onScheduleDelayedSweep: () -> Unit = {}
    ): LookupViewModel = LookupViewModel(
        repository = repository,
        pipeline = pipeline,
        autoSaveProvider = autoSaveProvider,
        onScheduleDeferredEnrich = onScheduleDeferredEnrich,
        onScheduleDelayedSweep = onScheduleDelayedSweep
    ).also { createdVms += it }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        runBlocking {
            createdVms.forEach { it.viewModelScope.coroutineContext[Job]?.cancelAndJoin() }
            createdVms.clear()
        }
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
        val repo = WordRepository(RoomWordStore(dao))
        var aiCalls = 0
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                aiCalls++
                WordEntry(word = "resilient", turkish = "dirençli")
            }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { true })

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
        val repo = WordRepository(RoomWordStore(dao))
        var failOnline = false
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "vivid", turkish = "canlı", ipa = "/ˈvɪv.ɪd/") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                if (failOnline) throw LookupException("İnternet bağlantısı yok.", isNetworkOffline = true)
                WordEntry(word = "vivid", turkish = "canlı, parlak", level = "B2")
            }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { true })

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
        val repo = WordRepository(RoomWordStore(dao))
        val deferredIds = mutableListOf<Long>()
        val releaseAi = CompletableDeferred<Unit>()
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "anlam-$q") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { w, _, _, _, _ ->
                releaseAi.await()
                WordEntry(word = w, turkish = "ai-$w")
            }
        )
        val vm = createVm(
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
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "esnek") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { true })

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

    /** R1: autoSave=false -> manual save -> refresh persists refreshed content into DB. */
    @Test
    fun autoSaveFalseManualSaveThenRefreshPersistsToDatabase() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        var refreshCall = 0
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "vivid", turkish = "canlı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                refreshCall++
                if (refreshCall == 1) {
                    WordEntry(word = "vivid", turkish = "canlı, parlak", level = "B2")
                } else {
                    WordEntry(word = "vivid", turkish = "çok canlı, göz alıcı", level = "B2")
                }
            }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { false })

        vm.startWithText("vivid")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        vm.saveManual()
        awaitUntil { vm.state.value.savedManually && repo.findByWord("vivid") != null }

        val savedId = repo.findByWord("vivid")!!.id
        vm.refreshCurrent()
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching && ev.entry.turkish.contains("göz alıcı")
        }

        val updated = repo.getById(savedId)!!
        assertEquals("çok canlı, göz alıcı", updated.turkish)
        assertEquals(WordEntry.ENRICH_DONE, updated.enrichState)
    }

    /** R1: autoSave=false -> refresh WITHOUT saving must NOT create a DB row. */
    @Test
    fun autoSaveFalseRefreshWithoutSavingDoesNotWriteToDatabase() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "vivid", turkish = "canlı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(word = "vivid", turkish = "canlı, parlak", level = "B2")
            }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { false })

        vm.startWithText("vivid")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        vm.refreshCurrent()
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        assertTrue("Refresh without saving must not write to DB", repo.getAllWordsOnce().isEmpty())
    }

    /** R2-A: autoSave=false -> save while enriching -> network error keeps PENDING and defers. */
    @Test
    fun autoSaveFalseSaveWhileEnrichingThenNetworkFailureKeepsPendingAndDefers() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val deferredIds = mutableListOf<Long>()
        val releaseAi = CompletableDeferred<Unit>()
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                releaseAi.await()
                throw LookupException("İnternet bağlantısı yok.", isNetworkOffline = true)
            }
        )
        val vm = createVm(
            repository = repo,
            pipeline = pipeline,
            autoSaveProvider = { false },
            onScheduleDeferredEnrich = { id -> deferredIds.add(id) }
        )

        vm.startWithText("resilient")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.isEnriching
        }

        vm.saveManual()
        awaitUntil { vm.state.value.savedManually && repo.findByWord("resilient") != null }
        val savedId = repo.findByWord("resilient")!!.id

        releaseAi.complete(Unit)
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        awaitUntil { savedId in deferredIds }

        val stored = repo.getById(savedId)!!
        assertEquals("Network failure must keep row PENDING", WordEntry.ENRICH_PENDING, stored.enrichState)
        assertTrue("Network failure must defer worker for id=$savedId", savedId in deferredIds)
    }

    /** R2-B: autoSave=false -> AI finishes -> manual save marks DONE and does NOT defer worker. */
    @Test
    fun autoSaveFalseSaveAfterAiFinishesMarksDoneWithoutDeferring() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val deferredIds = mutableListOf<Long>()
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { DictHit(word = "resilient", turkish = "dayanıklı") },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(word = "resilient", turkish = "dirençli, esnek", level = "B2")
            }
        )
        val vm = createVm(
            repository = repo,
            pipeline = pipeline,
            autoSaveProvider = { false },
            onScheduleDeferredEnrich = { id -> deferredIds.add(id) }
        )

        vm.startWithText("resilient")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching
        }
        val ready = vm.state.value.event as LookupEvent.Ready
        assertEquals(WordEntry.ENRICH_DONE, ready.entry.enrichState)

        vm.saveManual()
        awaitUntil { vm.state.value.savedManually && repo.findByWord("resilient") != null }
        delay(50L)

        val stored = repo.findByWord("resilient")!!
        assertEquals(WordEntry.ENRICH_DONE, stored.enrichState)
        assertTrue("Saving completed AI result must not schedule worker", deferredIds.isEmpty())
    }

    /** S8: autoSave=false -> refresh existing DB word (unsaved in session) -> manual save overwrites & syncs UI. */
    @Test
    fun autoSaveFalseRefreshExistingWordThenManualSaveOverwritesDbAndSyncsUi() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        dao.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "eski anlam",
                level = "B1",
                lookupCount = 2,
                enrichState = WordEntry.ENRICH_DONE
            ).let { com.snapword.app.data.local.WordEntity(
                word = it.word,
                wordLower = it.word,
                turkish = it.turkish,
                level = it.level,
                lookupCount = it.lookupCount,
                enrichState = it.enrichState
            ) }
        )
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { null },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-3.5-flash-lite" },
            aiTranslate = { _, _, _, _, _ ->
                WordEntry(word = "vivid", turkish = "yeni AI anlamı", level = "B2")
            }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { false })

        vm.startWithText("vivid")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching && ev.entry.turkish == "eski anlam"
        }

        vm.refreshCurrent()
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && !ev.isEnriching && ev.entry.turkish == "yeni AI anlamı"
        }

        vm.saveManual()
        awaitUntil { vm.state.value.savedManually }

        val stored = repo.findByWord("vivid")!!
        assertEquals("yeni AI anlamı", stored.turkish)
        assertEquals("B2", stored.level)
        assertEquals(2, stored.lookupCount)

        val shown = (vm.state.value.event as LookupEvent.Ready).entry
        assertEquals(stored.turkish, shown.turkish)
        assertEquals(stored.id, shown.id)
    }

    /** Stage 3: Picking a candidate from LookupEvent.Choices saves only the chosen English word. */
    @Test
    fun selectCandidateFromChoicesLooksUpAndSavesChosenWord() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pen = DictHit(word = "pen", turkish = "kalem", pos = "isim", viaTurkish = true)
        val pencil = DictHit(word = "pencil", turkish = "kurşun kalem, kalem", pos = "isim")
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q ->
                when (q) {
                    "kalem" -> pen
                    "pencil" -> pencil
                    else -> null
                }
            },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            turkishCandidates = { q -> if (q == "kalem") listOf(pen, pencil) else emptyList() }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { true })

        vm.startWithText("kalem")
        awaitUntil { vm.state.value.event is LookupEvent.Choices }
        assertTrue("DB must stay empty before selection", repo.getAllWordsOnce().isEmpty())

        vm.selectCandidate("pencil")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.entry.word == "pencil"
        }

        val all = repo.getAllWordsOnce()
        assertEquals(1, all.size)
        assertEquals("pencil", all.single().word)
    }

    @Test
    fun processTextAllowedAutoSavePersistsSingleChipAndTurkishCandidate() = runBlocking {
        val dao = FakeWordDao()
        val repo = WordRepository(RoomWordStore(dao))
        val pen = DictHit(word = "pen", turkish = "kalem", pos = "isim", viaTurkish = true)
        val pencil = DictHit(word = "pencil", turkish = "kurşun kalem, kalem", pos = "isim")
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q ->
                when (q) {
                    "resilient" -> DictHit(word = "resilient", turkish = "dayanıklı")
                    "anchor" -> DictHit(word = "anchor", turkish = "çapa")
                    "kalem" -> pen
                    "pencil" -> pencil
                    else -> null
                }
            },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-3.5-flash-lite" },
            turkishCandidates = { q -> if (q == "kalem") listOf(pen, pencil) else emptyList() }
        )
        val vm = createVm(repo, pipeline, autoSaveProvider = { true })

        // 1. Single word from resolved PROCESS_TEXT
        vm.startWithText("resilient", allowAutoSave = true)
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.entry.word == "resilient" && vm.state.value.lastUpsert != null
        }
        assertTrue(repo.getAllWordsOnce().any { it.word == "resilient" })

        // 2. Multi-word chip pick
        vm.startWithText("This anchor holds steady under strong pressure", allowAutoSave = true)
        vm.selectWordFromMessage("anchor")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.entry.word == "anchor" && vm.state.value.lastUpsert != null
        }
        assertTrue(repo.getAllWordsOnce().any { it.word == "anchor" })

        // 3. Turkish candidate pick
        vm.startWithText("kalem", allowAutoSave = true)
        awaitUntil { vm.state.value.event is LookupEvent.Choices }
        vm.selectCandidate("pencil")
        awaitUntil {
            val ev = vm.state.value.event
            ev is LookupEvent.Ready && ev.entry.word == "pencil" && vm.state.value.lastUpsert != null
        }
        assertEquals(setOf("resilient", "anchor", "pencil"), repo.getAllWordsOnce().map { it.word }.toSet())
    }
}
