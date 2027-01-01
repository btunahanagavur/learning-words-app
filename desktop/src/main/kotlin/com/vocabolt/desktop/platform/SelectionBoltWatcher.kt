package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinNT
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/** Farenin yazı seçme hareketini tanır: sürükleme veya çift tık. Windows'tan bağımsızdır, test edilir. */
class SelectionGesture(
    private val minDragPx: Int = 8,
    private val doubleClickMs: Long = 500L,
    private val doubleClickSlopPx: Int = 12
) {
    private var down = false
    private var downX = 0
    private var downY = 0
    private var overText = false
    private var overLink = false
    private var lastClickAt = NO_CLICK
    private var lastX = 0
    private var lastY = 0

    /** Seçim bittiyse true. `textCursor`: I-beam mi; `linkCursor`: el (bağlantı) imleci mi. */
    fun update(
        pressed: Boolean,
        x: Int,
        y: Int,
        textCursor: Boolean,
        now: Long,
        linkCursor: Boolean = false
    ): Boolean {
        if (pressed && !down) {
            down = true
            downX = x
            downY = y
            overText = textCursor
            overLink = linkCursor
            return false
        }
        if (pressed && down) {
            if (textCursor) overText = true
            if (linkCursor) overLink = true
            return false
        }
        if (!down) return false
        down = false
        if (textCursor) overText = true
        if (linkCursor) overLink = true
        if (!overText && !overLink) return false
        if (abs(x - downX) >= minDragPx || abs(y - downY) >= minDragPx) {
            lastClickAt = NO_CLICK
            return true
        }
        val double = now - lastClickAt <= doubleClickMs &&
            abs(x - lastX) < doubleClickSlopPx &&
            abs(y - lastY) < doubleClickSlopPx
        lastClickAt = if (double) NO_CLICK else now
        lastX = x
        lastY = y
        return double
    }

    private companion object {
        const val NO_CLICK = -1_000_000L
    }
}

/**
 * Yazı seçilince imlecin yanında şimşek göstermek için fareyi izler.
 * Kanca kurmaz, klavyeyi izlemez ve seçilen metni okumaz. Metin yalnızca kullanıcı şimşeğe tıklarsa alınır.
 */
class SelectionBoltWatcher(
    private val onSelected: (x: Int, y: Int) -> Unit,
    private val onPressed: (x: Int, y: Int) -> Unit
) {
    /** Her açılış kendi bayrağını taşır; hızlı kapat-aç iki izleyici bırakmaz. */
    private var running: AtomicBoolean? = null

    @Synchronized
    fun start() {
        if (!DesktopPaths.isWindows() || running?.get() == true) return
        val flag = AtomicBoolean(true)
        running = flag
        Thread({ runCatching { loop(flag) }; flag.set(false) }, "vocabolt-selection").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        running?.set(false)
        running = null
    }

    private fun loop(running: AtomicBoolean) {
        val api = Api.INSTANCE
        val textCursor = api.LoadCursorW(null, Pointer(IDC_IBEAM))
        val handCursor = api.LoadCursorW(null, Pointer(IDC_HAND))
        val nonSelectableCursors = setOfNotNull(
            api.LoadCursorW(null, Pointer(IDC_ARROW)),
            api.LoadCursorW(null, Pointer(IDC_WAIT)),
            api.LoadCursorW(null, Pointer(IDC_SIZENWSE)),
            api.LoadCursorW(null, Pointer(IDC_SIZENESW)),
            api.LoadCursorW(null, Pointer(IDC_SIZEWE)),
            api.LoadCursorW(null, Pointer(IDC_SIZENS)),
            api.LoadCursorW(null, Pointer(IDC_SIZEALL)),
            api.LoadCursorW(null, Pointer(IDC_NO)),
            api.LoadCursorW(null, Pointer(IDC_APPSTARTING))
        )
        val gesture = SelectionGesture()
        val info = CursorInfo()
        var wasPressed = false
        var lastX = 0
        var lastY = 0
        var movedAt = System.currentTimeMillis()
        // Döngü öncesi eski 0x0001 bitini temizle.
        api.GetAsyncKeyState(VK_LBUTTON)
        while (running.get()) {
            // Fare 2 saniyedir kıpırdamadıysa seyrek bak, pil ve işlemci harcanmasın
            Thread.sleep(if (wasPressed || System.currentTimeMillis() - movedAt < IDLE_AFTER_MS) POLL_MS else IDLE_POLL_MS)
            info.cbSize = info.size()
            if (!api.GetCursorInfo(info)) continue
            val keyState = api.GetAsyncKeyState(VK_LBUTTON).toInt()
            val pressed = (keyState and 0x8000) != 0
            val clickedSinceLastPoll = (keyState and 0x0001) != 0
            val x = info.ptScreenPos.x
            val y = info.ptScreenPos.y
            if (x != lastX || y != lastY) {
                lastX = x
                lastY = y
                movedAt = System.currentTimeMillis()
            }
            val h = info.hCursor
            val isLink = h != null && h == handCursor
            val isText = h != null && !isLink && (h == textCursor || h !in nonSelectableCursors)
            val now = System.currentTimeMillis()
            if (!pressed && !wasPressed && clickedSinceLastPoll) {
                onPressed(x, y)
                gesture.update(true, x, y, isText, now, linkCursor = isLink)
                if (gesture.update(false, x, y, isText, now, linkCursor = isLink)) {
                    onSelected(x, y)
                }
            } else {
                if (pressed && !wasPressed) onPressed(x, y)
                if (gesture.update(pressed, x, y, isText, now, linkCursor = isLink)) {
                    onSelected(x, y)
                }
            }
            wasPressed = pressed
        }
    }

    @Structure.FieldOrder("cbSize", "flags", "hCursor", "ptScreenPos")
    class CursorInfo : Structure() {
        @JvmField var cbSize: Int = 0
        @JvmField var flags: Int = 0
        @JvmField var hCursor: Pointer? = null
        @JvmField var ptScreenPos: WinDef.POINT = WinDef.POINT()
    }

    private interface Api : StdCallLibrary {
        fun GetAsyncKeyState(vKey: Int): Short
        fun GetCursorInfo(info: CursorInfo): Boolean
        fun LoadCursorW(instance: Pointer?, name: Pointer): Pointer?

        companion object {
            val INSTANCE: Api by lazy { Native.load("user32", Api::class.java, W32APIOptions.DEFAULT_OPTIONS) }
        }
    }

    private companion object {
        const val POLL_MS = 15L
        const val IDLE_POLL_MS = 60L
        const val IDLE_AFTER_MS = 2_000L
        const val VK_LBUTTON = 0x01
        const val IDC_ARROW = 32512L
        const val IDC_IBEAM = 32513L
        const val IDC_WAIT = 32514L
        const val IDC_SIZENWSE = 32642L
        const val IDC_SIZENESW = 32643L
        const val IDC_SIZEWE = 32644L
        const val IDC_SIZENS = 32645L
        const val IDC_SIZEALL = 32646L
        const val IDC_NO = 32648L
        const val IDC_HAND = 32649L
        const val IDC_APPSTARTING = 32650L
    }
}

/**
 * Köprü açıkken Chromium tabanlı tarayıcıların web sayfalarında çift şimşeği önlemek için
 * ön plan penceresinin süreç adını ve başlığını denetler. PDF sekmeleri hariç tutulur.
 */
object ForegroundWindowInfo {
    private const val PROCESS_QUERY_LIMITED_INFORMATION = 0x1000

    val CHROMIUM_BROWSERS: Set<String> = setOf(
        "chrome.exe",
        "msedge.exe",
        "brave.exe",
        "vivaldi.exe",
        "opera.exe",
        "chromium.exe"
    )

    fun shouldSuppressSelectionBolt(processName: String?, windowTitle: String?): Boolean {
        val proc = processName?.trim()?.lowercase()?.substringAfterLast('\\')?.substringAfterLast('/') ?: return false
        if (proc !in CHROMIUM_BROWSERS) return false
        val title = windowTitle?.lowercase().orEmpty()
        if (title.contains(".pdf")) return false
        return true
    }

    fun isForegroundSuppressedBrowser(): Boolean {
        if (!DesktopPaths.isWindows()) return false
        return runCatching {
            val hwnd = User32Ext.INSTANCE.GetForegroundWindow() ?: return false
            val titleBuf = CharArray(512)
            val titleLen = User32Ext.INSTANCE.GetWindowTextW(hwnd, titleBuf, titleBuf.size)
            val title = if (titleLen > 0) String(titleBuf, 0, titleLen) else ""

            val pidRef = IntByReference(0)
            User32Ext.INSTANCE.GetWindowThreadProcessId(hwnd, pidRef)
            val pid = pidRef.value
            if (pid == 0) return false

            val handle = Kernel32Ext.INSTANCE.OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, false, pid) ?: return false
            val path = try {
                val pathBuf = CharArray(1024)
                val sizeRef = IntByReference(pathBuf.size)
                if (Kernel32Ext.INSTANCE.QueryFullProcessImageNameW(handle, 0, pathBuf, sizeRef) && sizeRef.value > 0) {
                    String(pathBuf, 0, sizeRef.value)
                } else {
                    null
                }
            } finally {
                Kernel32Ext.INSTANCE.CloseHandle(handle)
            }
            shouldSuppressSelectionBolt(path, title)
        }.getOrDefault(false)
    }

    private interface User32Ext : StdCallLibrary {
        fun GetForegroundWindow(): WinDef.HWND?
        fun GetWindowTextW(hwnd: WinDef.HWND, text: CharArray, maxCount: Int): Int
        fun GetWindowThreadProcessId(hwnd: WinDef.HWND, processId: IntByReference): Int

        companion object {
            val INSTANCE: User32Ext by lazy { Native.load("user32", User32Ext::class.java, W32APIOptions.DEFAULT_OPTIONS) }
        }
    }

    private interface Kernel32Ext : StdCallLibrary {
        fun OpenProcess(desiredAccess: Int, inheritHandle: Boolean, processId: Int): WinNT.HANDLE?
        fun QueryFullProcessImageNameW(process: WinNT.HANDLE, flags: Int, exeName: CharArray, size: IntByReference): Boolean
        fun CloseHandle(objectHandle: WinNT.HANDLE): Boolean

        companion object {
            val INSTANCE: Kernel32Ext by lazy { Native.load("kernel32", Kernel32Ext::class.java, W32APIOptions.DEFAULT_OPTIONS) }
        }
    }
}
