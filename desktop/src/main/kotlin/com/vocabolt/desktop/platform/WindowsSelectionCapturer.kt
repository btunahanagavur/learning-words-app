package com.vocabolt.desktop.platform

import com.snapword.app.domain.CopiedText
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.BaseTSD
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.DWORD
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.WORD
import com.sun.jna.platform.win32.WinUser.INPUT
import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CaptureResult {
    data class SelectedText(
        val cleaned: String,
        val hyphenAlternatives: Map<String, String>
    ) : CaptureResult

    data object NoSelection : CaptureResult

    data class Failed(val reason: String) : CaptureResult
}

interface ClipboardNativeBridge {
    fun openClipboardWithRetry(retries: Int = 5, delayMs: Long = 20L): Boolean
    fun closeClipboard()
    fun backupFormats(): Map<Int, ByteArray>
    fun restoreFormats(formats: Map<Int, ByteArray>): Boolean
    fun readUnicodeText(): String?
    fun writeUnicodeText(text: String): Boolean = false
    fun getSequenceNumber(): Int
    fun foregroundWindowHandle(): Long = 0L
    fun areTriggerKeysDown(hotkeyVk: Int): Boolean
    fun releaseTriggerKeys(hotkeyVk: Int)
    fun sendCtrlC(): Boolean
    fun sendCtrlV(): Boolean = false
    fun sleepMs(ms: Long)
}

/**
 * Seçili metni pano içeriğini engellemeden güvenli sırayla alır:
 * - Mevcut pano biçimlerini (metin, resim, dosya, HTML, RTF, PNG) yalnızca bellekte yedekler.
 * - Tetikleyici tuşların bırakılmasını bekler (≤600 ms); hâlâ basılıysa yalnızca key-up gönderir.
 * - `SendInput Ctrl+C` ile iki kez dener (500 ms + 400 ms).
 * - Pano numarası değişince metin gelene kadar kısa süre bekler (≤300 ms).
 * - Kullanıcı arada başka bir şey kopyalamadıysa önceki pano biçimlerini geri yükler.
 */
class WindowsSelectionCapturer(
    private val bridge: ClipboardNativeBridge = defaultBridge()
) {
    private val _lastDiagnostic = MutableStateFlow<String?>(null)
    val lastDiagnostic: StateFlow<String?> = _lastDiagnostic.asStateFlow()

    fun capture(spec: HotkeySpec): CaptureResult {
        val backup = withClipboard { bridge.backupFormats() }
        val backupStatus = if (backup == null) "yedek alınamadı (pano kilitli)" else "yedek ${backup.size} biçim"

        val releaseWaitMs = waitUntilMeasured(RELEASE_TIMEOUT_MS) { !bridge.areTriggerKeysDown(spec.keyCode) }
        val forcedRelease = bridge.areTriggerKeysDown(spec.keyCode)
        if (forcedRelease) {
            bridge.releaseTriggerKeys(spec.keyCode)
        }
        val releaseNote = if (forcedRelease) "tuş bırakma ${releaseWaitMs} ms (zorla bırakıldı)" else "tuş bırakma ${releaseWaitMs} ms"

        val before = bridge.getSequenceNumber()
        var copied = false
        var attempt = 0
        var totalCopyWaitMs = 0L
        for (timeout in COPY_TIMEOUTS_MS) {
            attempt++
            if (!bridge.sendCtrlC()) {
                _lastDiagnostic.value = "$releaseNote, kopyalama tuşu engellendi, deneme $attempt"
                return CaptureResult.Failed("Windows kopyalama tuşunu engelledi.")
            }
            val waited = waitUntilMeasured(timeout) { bridge.getSequenceNumber() != before }
            totalCopyWaitMs += waited
            if (bridge.getSequenceNumber() != before) {
                copied = true
                break
            }
        }
        if (!copied) {
            _lastDiagnostic.value = "$releaseNote, kopyalama yanıtı yok, deneme $attempt"
            return CaptureResult.NoSelection
        }

        // Pano numarası metinden önce değişebilir; metin gelene kadar kısa süre dene.
        var raw: String? = null
        var ownSeq: Int? = null
        val readWaitMs = waitUntilMeasured(READ_TIMEOUT_MS) {
            withClipboard {
                ownSeq = bridge.getSequenceNumber()
                raw = bridge.readUnicodeText()
            }
            !raw.isNullOrBlank()
        }

        var restored = false
        if (backup != null && ownSeq != null && bridge.getSequenceNumber() == ownSeq) {
            restored = withClipboard { bridge.restoreFormats(backup) } ?: false
        }
        val restoreNote = when {
            backup == null -> backupStatus
            ownSeq == null -> "pano okunamadı"
            bridge.getSequenceNumber() != ownSeq && !restored -> "yeni pano korundu"
            restored -> "geri yüklendi"
            else -> "geri yüklenemedi"
        }

        val text = raw
        if (text == null) {
            _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, metin yok, deneme $attempt, $restoreNote"
            return CaptureResult.Failed("Kopyalanan içerikte metin yok.")
        }
        val cleaned = CopiedText.clean(text).trim()
        if (cleaned.isEmpty()) {
            _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, boş metin, deneme $attempt, $restoreNote"
            return CaptureResult.NoSelection
        }
        // Gizlilik: seçilen metin teşhis satırına ASLA yazılmaz.
        _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, okuma ${readWaitMs} ms, deneme $attempt, $restoreNote"
        return CaptureResult.SelectedText(cleaned, CopiedText.hyphenAlternatives(text))
    }

    fun foregroundWindow(): Long = bridge.foregroundWindowHandle()

    /**
     * Panoyu yedekler, Unicode metni yazar, yalnızca Ctrl+V gönderir (Enter/Delete ASLA yok),
     * 300 ms bekler ve kullanıcı araya girmediyse panoyu geri yükler.
     */
    fun replaceSelection(text: String): Boolean {
        val backup = withClipboard { bridge.backupFormats() }
        val wrote = withClipboard { bridge.writeUnicodeText(text) } == true
        if (!wrote) return false
        val ownSeq = bridge.getSequenceNumber()
        val pasted = bridge.sendCtrlV()
        if (!pasted) {
            if (backup != null && bridge.getSequenceNumber() == ownSeq) {
                withClipboard { bridge.restoreFormats(backup) }
            }
            return false
        }
        bridge.sleepMs(RESTORE_AFTER_PASTE_MS)
        if (backup != null && bridge.getSequenceNumber() == ownSeq) {
            withClipboard { bridge.restoreFormats(backup) }
        }
        return true
    }

    private fun waitUntilMeasured(timeoutMs: Long, done: () -> Boolean): Long {
        var waited = 0L
        while (!done()) {
            if (waited >= timeoutMs) return waited
            bridge.sleepMs(POLL_STEP_MS)
            waited += POLL_STEP_MS
        }
        return waited
    }

    private fun <T> withClipboard(block: () -> T): T? {
        if (!bridge.openClipboardWithRetry()) return null
        return try {
            block()
        } finally {
            bridge.closeClipboard()
        }
    }

    companion object {
        const val POLL_STEP_MS = 10L
        const val RELEASE_TIMEOUT_MS = 600L
        const val READ_TIMEOUT_MS = 300L
        const val RESTORE_AFTER_PASTE_MS = 300L
        val COPY_TIMEOUTS_MS = longArrayOf(500L, 400L)
        const val MAX_BACKUP_BYTES = 64L * 1024 * 1024

        fun defaultBridge(ownerHwndProvider: () -> HWND? = { null }): ClipboardNativeBridge =
            if (DesktopPaths.isWindows()) Win32ClipboardBridge(ownerHwndProvider) else NoOpClipboardBridge
    }
}

private object NoOpClipboardBridge : ClipboardNativeBridge {
    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean = false
    override fun closeClipboard() = Unit
    override fun backupFormats(): Map<Int, ByteArray> = emptyMap()
    override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean = false
    override fun readUnicodeText(): String? = null
    override fun getSequenceNumber(): Int = 0
    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean = false
    override fun releaseTriggerKeys(hotkeyVk: Int) = Unit
    override fun sendCtrlC(): Boolean = false
    override fun sleepMs(ms: Long) = Unit
}

private class Win32ClipboardBridge(
    private val ownerHwndProvider: () -> HWND?
) : ClipboardNativeBridge {
    private val user32Ext = ExtendedUser32.INSTANCE
    private val kernel32Ext = ExtendedKernel32.INSTANCE
    private val user32 = User32.INSTANCE

    private val keepFormats: List<Int> by lazy {
        listOf(CF_UNICODETEXT, CF_DIB, CF_HDROP) +
            listOf("HTML Format", "Rich Text Format", "PNG")
                .map { user32Ext.RegisterClipboardFormat(it) }
                .filter { it != 0 }
    }

    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
        val owner = ownerHwndProvider()
        repeat(retries) { attempt ->
            if (user32Ext.OpenClipboard(owner)) return true
            if (attempt < retries - 1) sleepMs(delayMs)
        }
        return false
    }

    override fun closeClipboard() {
        runCatching { user32Ext.CloseClipboard() }
    }

    override fun backupFormats(): Map<Int, ByteArray> = keepFormats
        .filter { user32Ext.IsClipboardFormatAvailable(it) }
        .mapNotNull { format ->
            val handle = user32Ext.GetClipboardData(format) ?: return@mapNotNull null
            val size = kernel32Ext.GlobalSize(handle).toLong()
            if (size !in 1..WindowsSelectionCapturer.MAX_BACKUP_BYTES) return@mapNotNull null
            val ptr = kernel32Ext.GlobalLock(handle) ?: return@mapNotNull null
            try {
                format to ptr.getByteArray(0L, size.toInt())
            } finally {
                kernel32Ext.GlobalUnlock(handle)
            }
        }.toMap()

    override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean {
        if (formats.isEmpty()) return true
        if (!user32Ext.EmptyClipboard()) return false
        var restoredAny = false
        for ((format, bytes) in formats) {
            if (bytes.isEmpty()) continue
            val hMem = kernel32Ext.GlobalAlloc(ExtendedKernel32.GMEM_MOVEABLE, BaseTSD.SIZE_T(bytes.size.toLong()))
                ?: continue
            val ptr: Pointer? = kernel32Ext.GlobalLock(hMem)
            if (ptr == null) {
                kernel32Ext.GlobalFree(hMem)
                continue
            }
            try {
                ptr.write(0L, bytes, 0, bytes.size)
            } finally {
                kernel32Ext.GlobalUnlock(hMem)
            }
            if (user32Ext.SetClipboardData(format, hMem) != null) {
                restoredAny = true
            } else {
                kernel32Ext.GlobalFree(hMem)
            }
        }
        return restoredAny
    }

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

    override fun writeUnicodeText(text: String): Boolean {
        if (!user32Ext.EmptyClipboard()) return false
        val bytes = (text + "\u0000").toByteArray(Charsets.UTF_16LE)
        val hMem = kernel32Ext.GlobalAlloc(ExtendedKernel32.GMEM_MOVEABLE, BaseTSD.SIZE_T(bytes.size.toLong()))
            ?: return false
        val ptr: Pointer? = kernel32Ext.GlobalLock(hMem)
        if (ptr == null) {
            kernel32Ext.GlobalFree(hMem)
            return false
        }
        try {
            ptr.write(0L, bytes, 0, bytes.size)
        } finally {
            kernel32Ext.GlobalUnlock(hMem)
        }
        return if (user32Ext.SetClipboardData(CF_UNICODETEXT, hMem) != null) {
            true
        } else {
            kernel32Ext.GlobalFree(hMem)
            false
        }
    }

    override fun getSequenceNumber(): Int = user32Ext.GetClipboardSequenceNumber()

    override fun foregroundWindowHandle(): Long =
        user32.GetForegroundWindow()?.pointer?.let { Pointer.nativeValue(it) } ?: 0L

    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
        val keys = intArrayOf(
            VK_LCONTROL, VK_RCONTROL, VK_CONTROL,
            VK_LSHIFT, VK_RSHIFT, VK_SHIFT,
            VK_LMENU, VK_RMENU, VK_MENU,
            VK_LWIN, VK_RWIN,
            hotkeyVk
        )
        return keys.any { vk -> isKeyDown(vk) }
    }

    override fun releaseTriggerKeys(hotkeyVk: Int) {
        val candidates = buildList {
            add(hotkeyVk)
            add(VK_LSHIFT); add(VK_RSHIFT)
            add(VK_LCONTROL); add(VK_RCONTROL)
            add(VK_LMENU); add(VK_RMENU)
            add(VK_LWIN); add(VK_RWIN)
            if (isKeyDown(VK_SHIFT) && !isKeyDown(VK_LSHIFT) && !isKeyDown(VK_RSHIFT)) add(VK_SHIFT)
            if (isKeyDown(VK_CONTROL) && !isKeyDown(VK_LCONTROL) && !isKeyDown(VK_RCONTROL)) add(VK_CONTROL)
            if (isKeyDown(VK_MENU) && !isKeyDown(VK_LMENU) && !isKeyDown(VK_RMENU)) add(VK_MENU)
        }.distinct().filter { isKeyDown(it) }

        if (candidates.isEmpty()) return
        @Suppress("UNCHECKED_CAST")
        val inputs = INPUT().toArray(candidates.size) as Array<INPUT>
        candidates.forEachIndexed { idx, vk ->
            val extended = vk == VK_RCONTROL || vk == VK_RMENU || vk == VK_LWIN || vk == VK_RWIN
            setKeyInput(inputs[idx], vk, keyUp = true, extended = extended)
        }
        user32.SendInput(DWORD(candidates.size.toLong()), inputs, inputs[0].size())
    }

    override fun sendCtrlC(): Boolean {
        @Suppress("UNCHECKED_CAST")
        val inputs = INPUT().toArray(4) as Array<INPUT>
        setKeyInput(inputs[0], VK_CONTROL, keyUp = false)
        setKeyInput(inputs[1], 'C'.code, keyUp = false)
        setKeyInput(inputs[2], 'C'.code, keyUp = true)
        setKeyInput(inputs[3], VK_CONTROL, keyUp = true)
        return user32.SendInput(DWORD(4), inputs, inputs[0].size()).toInt() == 4
    }

    override fun sendCtrlV(): Boolean {
        @Suppress("UNCHECKED_CAST")
        val inputs = INPUT().toArray(4) as Array<INPUT>
        setKeyInput(inputs[0], VK_CONTROL, keyUp = false)
        setKeyInput(inputs[1], 'V'.code, keyUp = false)
        setKeyInput(inputs[2], 'V'.code, keyUp = true)
        setKeyInput(inputs[3], VK_CONTROL, keyUp = true)
        return user32.SendInput(DWORD(4), inputs, inputs[0].size()).toInt() == 4
    }

    private fun isKeyDown(vk: Int): Boolean =
        (user32Ext.GetAsyncKeyState(vk).toInt() and 0x8000) != 0

    private fun setKeyInput(input: INPUT, vk: Int, keyUp: Boolean, extended: Boolean = false) {
        input.type = DWORD(INPUT.INPUT_KEYBOARD.toLong())
        input.input.setType("ki")
        input.input.ki.wVk = WORD(vk.toLong())
        input.input.ki.wScan = WORD(0)
        val flags = (if (keyUp) KEYEVENTF_KEYUP else 0L) or (if (extended) KEYEVENTF_EXTENDEDKEY else 0L)
        input.input.ki.dwFlags = DWORD(flags)
        input.input.ki.time = DWORD(0)
        input.input.ki.dwExtraInfo = BaseTSD.ULONG_PTR(0)
    }

    override fun sleepMs(ms: Long) {
        runCatching { Thread.sleep(ms) }
    }

    companion object {
        private const val KEYEVENTF_EXTENDEDKEY = 0x0001L
        private const val KEYEVENTF_KEYUP = 0x0002L
        private const val CF_DIB = 8
        private const val CF_UNICODETEXT = 13
        private const val CF_HDROP = 15
        private const val VK_SHIFT = 0x10
        private const val VK_CONTROL = 0x11
        private const val VK_MENU = 0x12
        private const val VK_LWIN = 0x5B
        private const val VK_RWIN = 0x5C
        private const val VK_LSHIFT = 0xA0
        private const val VK_RSHIFT = 0xA1
        private const val VK_LCONTROL = 0xA2
        private const val VK_RCONTROL = 0xA3
        private const val VK_LMENU = 0xA4
        private const val VK_RMENU = 0xA5
    }
}
