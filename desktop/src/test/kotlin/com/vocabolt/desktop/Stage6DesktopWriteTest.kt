package com.vocabolt.desktop

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.remote.HttpRequest
import com.snapword.app.data.remote.HttpResponse
import com.snapword.app.data.remote.HttpTransport
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.platform.ClipboardNativeBridge
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import com.vocabolt.desktop.ui.MixedWriteOutcome
import com.vocabolt.desktop.ui.runMixedWriteFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage6DesktopWriteTest {

    @Test
    fun defaultWriteHotkeyIsCtrlShiftYAndNotCtrlShiftE() {
        assertEquals("Ctrl+Shift+Y", HotkeySpec.DEFAULT_WRITE)
        assertFalse(HotkeySpec.WRITE_PRESETS.contains("Ctrl+Shift+E"))
    }

    @Test
    fun replaceSelectionBacksUpPastesSleeps300MsAndRestoresOnlyIfUnchanged() {
        val bridge = FakeBridge(initialClipboard = "orig")
        val capturer = WindowsSelectionCapturer(bridge)

        assertTrue(capturer.replaceSelection("I applied today."))
        assertEquals(listOf("backup", "write:I applied today.", "ctrl+v", "sleep:300", "restore"), bridge.ops)

        // If clipboard sequence changed while waiting, do NOT overwrite user's new clipboard
        val changed = FakeBridge(initialClipboard = "orig", bumpSeqDuringSleep = true)
        val capturer2 = WindowsSelectionCapturer(changed)
        assertTrue(capturer2.replaceSelection("New text"))
        assertFalse(changed.ops.contains("restore"))
    }

    @Test
    fun runMixedWriteFlowFallsBackToPopupWhenWindowOrSelectionChanges() = runBlocking {
        val spec = HotkeySpec.parse(HotkeySpec.DEFAULT_WRITE)!!
        val repo = WordRepository(DummyStore())
        val writer = MixedWriter(
            repository = repo,
            offlineLookup = { null },
            turkishCandidates = { emptyList() },
            apiKeyProvider = { "key" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { true },
            transportProvider = {
                object : HttpTransport {
                    override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
                        return HttpResponse(
                            200,
                            """{"candidates":[{"content":{"parts":[{"text":"{\"text\":\"I want to apply.\",\"words\":[{\"tr\":\"başvurmak\",\"en\":\"apply\"}]}"}]}}]}"""
                        )
                    }
                }
            }
        )

        // 1) Normal same-window, same-selection replaces in place
        val sameBridge = FakeBridge(selectedText = "I want to başvurmak.", hwndSequence = listOf(100L, 100L))
        val ok = runMixedWriteFlow(spec, WindowsSelectionCapturer(sameBridge), writer)
        assertTrue(ok is MixedWriteOutcome.Replaced)
        assertTrue(sameBridge.ops.contains("ctrl+v"))

        // 2) Window changed during request -> fallback popup, NO paste
        val movedBridge = FakeBridge(selectedText = "I want to başvurmak.", hwndSequence = listOf(100L, 200L))
        val moved = runMixedWriteFlow(spec, WindowsSelectionCapturer(movedBridge), writer)
        assertTrue(moved is MixedWriteOutcome.ShowPopup)
        assertFalse(movedBridge.ops.contains("ctrl+v"))

        // 3) Selection changed during request -> fallback popup, NO paste
        val editedBridge = FakeBridge(
            selectedTexts = listOf("I want to başvurmak.", "Different selection"),
            hwndSequence = listOf(100L, 100L)
        )
        val edited = runMixedWriteFlow(spec, WindowsSelectionCapturer(editedBridge), writer)
        assertTrue(edited is MixedWriteOutcome.ShowPopup)
        assertFalse(editedBridge.ops.contains("ctrl+v"))
    }

    private class FakeBridge(
        initialClipboard: String = "keep",
        private val selectedText: String = "hello",
        private val selectedTexts: List<String>? = null,
        private val hwndSequence: List<Long> = listOf(1L),
        private val bumpSeqDuringSleep: Boolean = false
    ) : ClipboardNativeBridge {
        val ops = mutableListOf<String>()
        private var seq = 1
        private var clipboard: String? = initialClipboard
        private var copyIdx = 0
        private var hwndIdx = 0

        override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean = true
        override fun closeClipboard() = Unit
        override fun backupFormats(): Map<Int, ByteArray> {
            ops.add("backup")
            return mapOf(13 to (clipboard.orEmpty().toByteArray(Charsets.UTF_16LE)))
        }
        override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean {
            ops.add("restore")
            seq++
            return true
        }
        override fun readUnicodeText(): String? = clipboard
        override fun writeUnicodeText(text: String): Boolean {
            ops.add("write:$text")
            clipboard = text
            seq++
            return true
        }
        override fun getSequenceNumber(): Int = seq
        override fun foregroundWindowHandle(): Long {
            val v = hwndSequence.getOrElse(hwndIdx) { hwndSequence.last() }
            hwndIdx++
            return v
        }
        override fun areTriggerKeysDown(hotkeyVk: Int): Boolean = false
        override fun releaseTriggerKeys(hotkeyVk: Int) = Unit
        override fun sendCtrlC(): Boolean {
            clipboard = selectedTexts?.getOrElse(copyIdx) { selectedTexts.last() } ?: selectedText
            copyIdx++
            seq++
            return true
        }
        override fun sendCtrlV(): Boolean {
            ops.add("ctrl+v")
            return true
        }
        override fun sleepMs(ms: Long) {
            if (ms >= 100L) ops.add("sleep:$ms")
            if (bumpSeqDuringSleep && ms == WindowsSelectionCapturer.RESTORE_AFTER_PASTE_MS) {
                seq++
            }
        }
    }

    private class DummyStore : WordStore {
        private val words = MutableStateFlow<List<WordEntry>>(emptyList())
        private var id = 1L
        override fun observeAllWords(): Flow<List<WordEntry>> = words
        override fun observeById(id: Long): Flow<WordEntry?> = words.map { l -> l.find { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = words
        override fun observeTotalCount(): Flow<Int> = flowOf(0)
        override fun observeLearnedCount(): Flow<Int> = flowOf(0)
        override fun observeDueCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeHardest(): Flow<List<WordEntry>> = flowOf(emptyList())
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? =
            words.value.find { SearchFold.normalizeKey(it.word) == wordLower }
        override suspend fun getById(id: Long): WordEntry? = words.value.find { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = words.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = emptyList()
        override suspend fun getDueCountOnce(now: Long): Int = 0
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
        override suspend fun getAnyRandomWord(): WordEntry? = null
        override suspend fun insertWord(entry: WordEntry): Long {
            val assigned = id++
            words.value = words.value + entry.copy(id = assigned)
            return assigned
        }
        override suspend fun upsertRestore(entry: WordEntry): Long = insertWord(entry)
        override suspend fun updateWord(entry: WordEntry) = Unit
        override suspend fun deleteWordById(id: Long) {
            words.value = words.value.filterNot { it.id == id }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = emptyList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long = 0L
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
