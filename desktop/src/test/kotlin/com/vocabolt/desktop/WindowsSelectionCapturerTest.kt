package com.vocabolt.desktop

import com.vocabolt.desktop.platform.CaptureResult
import com.vocabolt.desktop.platform.ClipboardNativeBridge
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowsSelectionCapturerTest {

    private class FakeClipboardBridge(
        initialFormats: Map<Int, ByteArray> = emptyMap(),
        var initialOpenFailures: Int = 0,
        var readOpenFailures: Int = 0,
        var triggerDownPolls: Int = 0,
        var sendCtrlCResults: List<Boolean> = listOf(true),
        var copySeqDelayPollsByAttempt: List<Int> = listOf(0),
        var lateTextPolls: Int = 0,
        var copiedTextByAttempt: List<String?> = emptyList(),
        var simulateUserCopyBeforeRestore: String? = null
    ) : ClipboardNativeBridge {
        var formats: Map<Int, ByteArray> = initialFormats
        var unicodeText: String? = initialFormats[CF_UNICODETEXT]?.toString(Charsets.UTF_16LE)?.trimEnd('\u0000')
        var sequence: Int = 10
        var ctrlCAttempts: Int = 0
        var forcedReleaseCalled: Boolean = false
        var restoreCalls: Int = 0
        var sleptTotalMs: Long = 0L

        private var openCalls = 0
        private var pendingSeqPolls = -1
        private var pendingText: String? = null
        private var pendingSeqBump = false
        private var remainingLateTextPolls = 0
        private var readCalls = 0

        override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
            openCalls++
            if (openCalls == 1 && initialOpenFailures >= retries) {
                sleptTotalMs += (retries - 1) * delayMs
                return false
            }
            if (openCalls == 1 && initialOpenFailures > 0) {
                sleptTotalMs += initialOpenFailures * delayMs
                return true
            }
            if (openCalls == 2 && readOpenFailures >= retries) {
                sleptTotalMs += (retries - 1) * delayMs
                return false
            }
            return true
        }

        override fun closeClipboard() = Unit

        override fun backupFormats(): Map<Int, ByteArray> = formats.mapValues { it.value.copyOf() }

        override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean {
            restoreCalls++
            this.formats = formats.mapValues { it.value.copyOf() }
            this.unicodeText = formats[CF_UNICODETEXT]?.toString(Charsets.UTF_16LE)?.trimEnd('\u0000')
            sequence++
            return true
        }

        override fun readUnicodeText(): String? {
            readCalls++
            if (remainingLateTextPolls > 0) {
                remainingLateTextPolls--
                if (remainingLateTextPolls == 0 && pendingText != null) {
                    unicodeText = pendingText
                }
                return null
            }
            val result = unicodeText
            if (simulateUserCopyBeforeRestore != null) {
                val userCopy = simulateUserCopyBeforeRestore!!
                simulateUserCopyBeforeRestore = null
                unicodeText = userCopy
                formats = mapOf(CF_UNICODETEXT to (userCopy + "\u0000").toByteArray(Charsets.UTF_16LE))
                sequence++
            }
            return result
        }

        override fun getSequenceNumber(): Int {
            if (pendingSeqBump) {
                if (pendingSeqPolls <= 0) {
                    pendingSeqBump = false
                    sequence++
                    if (pendingText != null) {
                        if (lateTextPolls > 0) {
                            unicodeText = null
                            remainingLateTextPolls = lateTextPolls
                        } else {
                            unicodeText = pendingText
                        }
                        formats = mapOf(CF_UNICODETEXT to ((pendingText ?: "") + "\u0000").toByteArray(Charsets.UTF_16LE))
                    }
                } else {
                    pendingSeqPolls--
                }
            }
            return sequence
        }

        override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
            if (triggerDownPolls > 0) {
                triggerDownPolls--
                return true
            }
            return false
        }

        override fun releaseTriggerKeys(hotkeyVk: Int) {
            forcedReleaseCalled = true
            triggerDownPolls = 0
        }

        override fun sendCtrlC(): Boolean {
            val attemptIdx = ctrlCAttempts++
            val allowed = sendCtrlCResults.getOrElse(attemptIdx) { sendCtrlCResults.lastOrNull() ?: true }
            if (!allowed) return false
            val text = copiedTextByAttempt.getOrNull(attemptIdx)
            if (text != null) {
                pendingText = text
                pendingSeqPolls = copySeqDelayPollsByAttempt.getOrElse(attemptIdx) { 0 }
                pendingSeqBump = true
            }
            return true
        }

        override fun sleepMs(ms: Long) {
            sleptTotalMs += ms
            if (pendingSeqBump && pendingSeqPolls > 0) pendingSeqPolls--
        }
    }

    private val defaultSpec = HotkeySpec.parse(HotkeySpec.DEFAULT)!!

    @Test
    fun imageHtmlRtfInClipboardStillCopiesAndRestoresAllFormats() {
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3)
        val htmlBytes = "<b>hello</b>".toByteArray(Charsets.UTF_8)
        val rtfBytes = "{\\rtf1 hello}".toByteArray(Charsets.UTF_8)
        val bridge = FakeClipboardBridge(
            initialFormats = mapOf(CF_DIB to pngBytes, CF_HTML to htmlBytes, CF_RTF to rtfBytes),
            copiedTextByAttempt = listOf("e\uFB03cient well-\nknown")
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)

        assertTrue(result is CaptureResult.SelectedText)
        result as CaptureResult.SelectedText
        assertEquals("efficient wellknown", result.cleaned)
        assertEquals(mapOf("wellknown" to "well-known"), result.hyphenAlternatives)
        assertEquals(1, bridge.ctrlCAttempts)
        assertEquals(1, bridge.restoreCalls)
        assertArrayEquals(pngBytes, bridge.formats[CF_DIB])
        assertArrayEquals(htmlBytes, bridge.formats[CF_HTML])
        assertArrayEquals(rtfBytes, bridge.formats[CF_RTF])
        val diag = capturer.lastDiagnostic.value
        assertNotNull(diag)
        assertFalse("Diagnostic must never leak selected text", diag!!.contains("efficient"))
    }

    @Test
    fun triggerKeysStillDownForcesReleaseAndSucceeds() {
        val bridge = FakeClipboardBridge(
            triggerDownPolls = 100,
            copiedTextByAttempt = listOf("anchor")
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)

        assertTrue(bridge.forcedReleaseCalled)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("anchor", (result as CaptureResult.SelectedText).cleaned)
        assertTrue(capturer.lastDiagnostic.value!!.contains("zorla"))
    }

    @Test
    fun slowAppAndMissedFirstCopyRetrySucceed() {
        val slowBridge = FakeClipboardBridge(
            copySeqDelayPollsByAttempt = listOf(10),
            copiedTextByAttempt = listOf("resilient")
        )
        val slowRes = WindowsSelectionCapturer(slowBridge).capture(defaultSpec)
        assertTrue(slowRes is CaptureResult.SelectedText)
        assertEquals("resilient", (slowRes as CaptureResult.SelectedText).cleaned)
        assertEquals(1, slowBridge.ctrlCAttempts)

        val retryBridge = FakeClipboardBridge(
            copiedTextByAttempt = listOf(null, "persist")
        )
        val capturer = WindowsSelectionCapturer(retryBridge)
        val retryRes = capturer.capture(defaultSpec)
        assertTrue(retryRes is CaptureResult.SelectedText)
        assertEquals("persist", (retryRes as CaptureResult.SelectedText).cleaned)
        assertEquals(2, retryBridge.ctrlCAttempts)
        assertTrue(capturer.lastDiagnostic.value!!.contains("deneme 2"))
    }

    @Test
    fun lateUnicodeTextAfterSequenceBumpSucceeds() {
        val bridge = FakeClipboardBridge(
            lateTextPolls = 3,
            copiedTextByAttempt = listOf("clarity")
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("clarity", (result as CaptureResult.SelectedText).cleaned)
    }

    @Test
    fun noSelectionReturnsNoSelectionAndPreservesClipboard() {
        val oldText = "eski pano"
        val bridge = FakeClipboardBridge(
            initialFormats = mapOf(CF_UNICODETEXT to (oldText + "\u0000").toByteArray(Charsets.UTF_16LE)),
            copiedTextByAttempt = listOf(null, null)
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)
        assertEquals(CaptureResult.NoSelection, result)
        assertEquals(2, bridge.ctrlCAttempts)
        assertEquals(0, bridge.restoreCalls)
        assertEquals(oldText, bridge.unicodeText)
        assertTrue(capturer.lastDiagnostic.value!!.contains("kopyalama yanıtı yok"))
    }

    @Test
    fun lockedClipboardAtInitialBackupStillCapturesSelection() {
        val bridge = FakeClipboardBridge(
            initialOpenFailures = 5,
            copiedTextByAttempt = listOf("resil-\nient")
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("resilient", (result as CaptureResult.SelectedText).cleaned)
        assertEquals(0, bridge.restoreCalls)
    }

    @Test
    fun blockedSendInputReturnsFailedAndUserCopyPreventsOverwrite() {
        val blocked = FakeClipboardBridge(sendCtrlCResults = listOf(false))
        val failed = WindowsSelectionCapturer(blocked).capture(defaultSpec)
        assertTrue(failed is CaptureResult.Failed)

        val midCopy = FakeClipboardBridge(
            initialFormats = mapOf(CF_UNICODETEXT to "old\u0000".toByteArray(Charsets.UTF_16LE)),
            copiedTextByAttempt = listOf("sample"),
            simulateUserCopyBeforeRestore = "user-new-copy"
        )
        val res = WindowsSelectionCapturer(midCopy).capture(defaultSpec)
        assertTrue(res is CaptureResult.SelectedText)
        assertEquals("user-new-copy", midCopy.unicodeText)
        assertEquals(0, midCopy.restoreCalls)
    }

    companion object {
        private const val CF_DIB = 8
        private const val CF_UNICODETEXT = 13
        private const val CF_HTML = 49312
        private const val CF_RTF = 49313
    }
}
