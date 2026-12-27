package com.vocabolt.desktop

import com.vocabolt.desktop.platform.CaptureResult
import com.vocabolt.desktop.platform.ClipboardNativeBridge
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowsSelectionCapturerTest {

    private class FakeClipboardBridge(
        initialText: String? = null,
        var nonText: Boolean = false,
        var openFailuresBeforeSuccess: Int = 0,
        var triggerDownPolls: Int = 0,
        var copyResultText: String? = null,
        var simulateUserCopyBeforeRestore: String? = null
    ) : ClipboardNativeBridge {
        var clipboardText: String? = initialText
        var sequence: Int = 10
        var ctrlCSent: Boolean = false
        var writeCalls: Int = 0
        var openAttempts: Int = 0
        var sleptTotalMs: Long = 0L

        override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
            repeat(retries) {
                openAttempts++
                if (openFailuresBeforeSuccess <= 0) return true
                openFailuresBeforeSuccess--
                sleepMs(delayMs)
            }
            return false
        }

        override fun closeClipboard() = Unit
        override fun hasNonTextPayload(): Boolean = nonText
        var readCalls: Int = 0

        override fun readUnicodeText(): String? {
            readCalls++
            val current = clipboardText
            if (readCalls == 2) {
                simulateUserCopyBeforeRestore?.let { userCopy ->
                    clipboardText = userCopy
                    sequence++
                }
            }
            return current
        }

        override fun writeUnicodeText(text: String?): Boolean {
            writeCalls++
            clipboardText = text
            sequence++
            return true
        }

        override fun getSequenceNumber(): Int = sequence

        override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
            if (triggerDownPolls > 0) {
                triggerDownPolls--
                return true
            }
            return false
        }

        override fun sendCtrlC() {
            ctrlCSent = true
            val incoming = copyResultText
            if (incoming != null) {
                clipboardText = incoming
                sequence++
            }
        }

        override fun sleepMs(ms: Long) {
            sleptTotalMs += ms
        }
    }

    private val defaultSpec = HotkeySpec.parse(HotkeySpec.DEFAULT)!!

    @Test
    fun happyPathCleansPdfTextAndRestoresPreviousClipboard() {
        val bridge = FakeClipboardBridge(
            initialText = "eski pano metni",
            openFailuresBeforeSuccess = 2,
            triggerDownPolls = 3,
            copyResultText = "e\uFB03cient well-\nknown"
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        result as CaptureResult.SelectedText
        assertEquals("efficient wellknown", result.cleaned)
        assertEquals("efficient well-known", result.hyphenatedFallback)
        assertTrue(bridge.ctrlCSent)
        assertEquals("eski pano metni", bridge.clipboardText)
        assertEquals(1, bridge.writeCalls)
        assertTrue(bridge.sleptTotalMs >= 40L) // 2x20ms lock retry + 3x10ms key release
    }

    @Test
    fun nonTextClipboardDoesNotSendCtrlCAndReturnsPreservedNote() {
        val bridge = FakeClipboardBridge(nonText = true, copyResultText = "should-not-copy")
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.NonTextClipboardPreserved)
        assertFalse(bridge.ctrlCSent)
        assertEquals(0, bridge.writeCalls)
    }

    @Test
    fun unchangedSequenceNumberReturnsNoSelectionAndNeverTranslatesOldClipboard() {
        val bridge = FakeClipboardBridge(initialText = "eski metin", copyResultText = null)
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.NoSelection)
        assertTrue(bridge.ctrlCSent)
        assertEquals("eski metin", bridge.clipboardText)
        assertEquals(0, bridge.writeCalls)
    }

    @Test
    fun userCopyingMidCapturePreventsRestoreOverwrite() {
        val bridge = FakeClipboardBridge(
            initialText = "old",
            copyResultText = "resil-\nient",
            simulateUserCopyBeforeRestore = "user-new-copy"
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("resilient", (result as CaptureResult.SelectedText).cleaned)
        assertEquals("resil-ient", result.hyphenatedFallback)
        // Because sequence changed again, restore must NOT overwrite user-new-copy
        assertEquals("user-new-copy", bridge.clipboardText)
        assertEquals(0, bridge.writeCalls)
    }
}
