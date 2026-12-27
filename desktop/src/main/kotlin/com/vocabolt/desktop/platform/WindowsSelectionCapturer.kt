package com.vocabolt.desktop.platform

import com.snapword.app.domain.CopiedText
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.BaseTSD
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.DWORD
import com.sun.jna.platform.win32.WinDef.WORD
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.platform.win32.WinUser.INPUT
import com.vocabolt.desktop.data.DesktopPaths

sealed interface CaptureResult {
    data class SelectedText(
        val cleaned: String,
        val hyphenatedFallback: String?
    ) : CaptureResult

    data object NoSelection : CaptureResult

    data class NonTextClipboardPreserved(val message: String) : CaptureResult
}

interface ClipboardNativeBridge {
    fun openClipboardWithRetry(retries: Int = 5, delayMs: Long = 20L): Boolean
    fun closeClipboard()
    fun hasNonTextPayload(): Boolean
    fun readUnicodeText(): String?
    fun writeUnicodeText(text: String?): Boolean
    fun getSequenceNumber(): Int
    fun areTriggerKeysDown(hotkeyVk: Int): Boolean
    fun sendCtrlC()
    fun sleepMs(ms: Long)
}

/**
 * Seçili metni güvenli sırayla alır (Aşama 3):
 * 1) Panoda resim/dosya varsa otomatik kopyalama yapmaz, kullanıcıya not döner.
 * 2) Mevcut pano metnini yalnızca bellekte saklar.
 * 3) Tetikleyici tuşların bırakılmasını bekler (≤500 ms).
 * 4) `GetClipboardSequenceNumber` oku → `SendInput` `Ctrl+C` gönder.
 * 5) Numara değişene kadar bekle (≤400 ms); değişmediyse eski pano metnini ASLA çevirme.
 * 6) Yeni metni oku, PDF satır sonu tire/bitişik harflerini temizle.
 * 7) Bu arada kullanıcı yeni bir şey kopyalamadıysa eski pano metnini geri koy.
 */
class WindowsSelectionCapturer(
    private val bridge: ClipboardNativeBridge = defaultBridge()
) {
    fun capture(hotkeySpec: HotkeySpec): CaptureResult {
        if (!bridge.openClipboardWithRetry(LOCK_RETRIES, LOCK_RETRY_DELAY_MS)) {
            return CaptureResult.NoSelection
        }
        val previousText: String?
        val hasNonText: Boolean
        try {
            hasNonText = bridge.hasNonTextPayload()
            previousText = if (!hasNonText) bridge.readUnicodeText() else null
        } finally {
            bridge.closeClipboard()
        }

        if (hasNonText) {
            return CaptureResult.NonTextClipboardPreserved(NON_TEXT_NOTE)
        }

        // Kullanıcı Ctrl/Shift/Space vb. tuşları bırakana kadar bekle (≤500 ms)
        var waitedRelease = 0L
        while (waitedRelease < RELEASE_TIMEOUT_MS && bridge.areTriggerKeysDown(hotkeySpec.keyCode)) {
            bridge.sleepMs(POLL_STEP_MS)
            waitedRelease += POLL_STEP_MS
        }

        val beforeSeq = bridge.getSequenceNumber()
        bridge.sendCtrlC()

        // Pano numarası değişene kadar bekle (≤400 ms)
        var waitedCopy = 0L
        var afterCopySeq = beforeSeq
        while (waitedCopy < COPY_TIMEOUT_MS) {
            afterCopySeq = bridge.getSequenceNumber()
            if (afterCopySeq != beforeSeq) break
            bridge.sleepMs(POLL_STEP_MS)
            waitedCopy += POLL_STEP_MS
        }
        if (afterCopySeq == beforeSeq) {
            return CaptureResult.NoSelection
        }

        if (!bridge.openClipboardWithRetry(LOCK_RETRIES, LOCK_RETRY_DELAY_MS)) {
            return CaptureResult.NoSelection
        }
        val rawSelected = try {
            bridge.readUnicodeText()
        } finally {
            bridge.closeClipboard()
        }

        // Kullanıcı arada yeni bir şey kopyalamadıysa eski pano metnini geri yükle
        if (bridge.getSequenceNumber() == afterCopySeq) {
            if (bridge.openClipboardWithRetry(LOCK_RETRIES, LOCK_RETRY_DELAY_MS)) {
                try {
                    bridge.writeUnicodeText(previousText)
                } finally {
                    bridge.closeClipboard()
                }
            }
        }

        val raw = rawSelected ?: return CaptureResult.NoSelection
        val cleaned = CopiedText.clean(raw).trim()
        if (cleaned.isEmpty()) return CaptureResult.NoSelection
        return CaptureResult.SelectedText(
            cleaned = cleaned,
            hyphenatedFallback = CopiedText.hyphenatedFallback(raw)?.trim()
        )
    }

    companion object {
        const val NON_TEXT_NOTE = "Panonda resim veya dosya var; bozulmaması için otomatik kopyalama yapılmadı. Metni kendin kopyalayıp yapıştır."
        const val LOCK_RETRIES = 5
        const val LOCK_RETRY_DELAY_MS = 20L
        const val POLL_STEP_MS = 10L
        const val RELEASE_TIMEOUT_MS = 500L
        const val COPY_TIMEOUT_MS = 400L

        fun defaultBridge(): ClipboardNativeBridge =
            if (DesktopPaths.isWindows()) Win32ClipboardBridge() else NoOpClipboardBridge
    }
}

private object NoOpClipboardBridge : ClipboardNativeBridge {
    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean = false
    override fun closeClipboard() = Unit
    override fun hasNonTextPayload(): Boolean = false
    override fun readUnicodeText(): String? = null
    override fun writeUnicodeText(text: String?): Boolean = false
    override fun getSequenceNumber(): Int = 0
    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean = false
    override fun sendCtrlC() = Unit
    override fun sleepMs(ms: Long) = Unit
}

private class Win32ClipboardBridge : ClipboardNativeBridge {
    private val user32Ext = ExtendedUser32.INSTANCE
    private val kernel32Ext = ExtendedKernel32.INSTANCE
    private val user32 = User32.INSTANCE

    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
        repeat(retries) { attempt ->
            if (user32Ext.OpenClipboard(null)) return true
            if (attempt < retries - 1) sleepMs(delayMs)
        }
        return false
    }

    override fun closeClipboard() {
        runCatching { user32Ext.CloseClipboard() }
    }

    override fun hasNonTextPayload(): Boolean =
        user32Ext.IsClipboardFormatAvailable(CF_BITMAP) ||
            user32Ext.IsClipboardFormatAvailable(CF_DIB) ||
            user32Ext.IsClipboardFormatAvailable(CF_HDROP) ||
            user32Ext.IsClipboardFormatAvailable(CF_DIBV5)

    override fun readUnicodeText(): String? {
        if (!user32Ext.IsClipboardFormatAvailable(CF_UNICODETEXT)) return null
        val handle = user32Ext.GetClipboardData(CF_UNICODETEXT) ?: return null
        val ptr = kernel32Ext.GlobalLock(handle) ?: return null
        return try {
            ptr.getWideString(0L)
        } finally {
            kernel32Ext.GlobalUnlock(handle)
        }
    }

    override fun writeUnicodeText(text: String?): Boolean {
        if (!user32Ext.EmptyClipboard()) return false
        if (text == null) return true
        val utf16Chars = text.toCharArray()
        val byteLen = (utf16Chars.size + 1) * 2L
        val hMem = kernel32Ext.GlobalAlloc(ExtendedKernel32.GMEM_MOVEABLE, BaseTSD.SIZE_T(byteLen))
            ?: return false
        val ptr: Pointer = kernel32Ext.GlobalLock(hMem) ?: return false
        try {
            ptr.setWideString(0L, text)
        } finally {
            kernel32Ext.GlobalUnlock(hMem)
        }
        return user32Ext.SetClipboardData(CF_UNICODETEXT, hMem) != null
    }

    override fun getSequenceNumber(): Int = user32Ext.GetClipboardSequenceNumber()

    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
        val keys = intArrayOf(VK_CONTROL, VK_SHIFT, VK_MENU, VK_LWIN, VK_RWIN, VK_SPACE, hotkeyVk)
        return keys.any { vk -> (user32Ext.GetAsyncKeyState(vk).toInt() and 0x8000) != 0 }
    }

    override fun sendCtrlC() {
        val inputs = INPUT().toArray(4) as Array<INPUT>
        setKeyInput(inputs[0], VK_CONTROL, keyUp = false)
        setKeyInput(inputs[1], 'C'.code, keyUp = false)
        setKeyInput(inputs[2], 'C'.code, keyUp = true)
        setKeyInput(inputs[3], VK_CONTROL, keyUp = true)
        user32.SendInput(DWORD(4), inputs, inputs[0].size())
    }

    private fun setKeyInput(input: INPUT, vk: Int, keyUp: Boolean) {
        input.type = DWORD(INPUT.INPUT_KEYBOARD.toLong())
        input.input.setType("ki")
        input.input.ki.wVk = WORD(vk.toLong())
        input.input.ki.wScan = WORD(0)
        input.input.ki.dwFlags = DWORD(if (keyUp) KEYEVENTF_KEYUP else 0L)
        input.input.ki.time = DWORD(0)
        input.input.ki.dwExtraInfo = BaseTSD.ULONG_PTR(0)
    }

    override fun sleepMs(ms: Long) {
        runCatching { Thread.sleep(ms) }
    }

    companion object {
        private const val KEYEVENTF_KEYUP = 0x0002L
        private const val CF_BITMAP = 2
        private const val CF_DIB = 8
        private const val CF_UNICODETEXT = 13
        private const val CF_HDROP = 15
        private const val CF_DIBV5 = 17
        private const val VK_SHIFT = 0x10
        private const val VK_CONTROL = 0x11
        private const val VK_MENU = 0x12
        private const val VK_SPACE = 0x20
        private const val VK_LWIN = 0x5B
        private const val VK_RWIN = 0x5C
    }
}
