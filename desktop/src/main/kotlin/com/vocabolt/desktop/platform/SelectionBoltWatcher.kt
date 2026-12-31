package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/** Farenin yazı seçme hareketini tanır: sürükleme veya çift tık. Windows'tan bağımsızdır, test edilir. */
class SelectionGesture(private val minDragPx: Int = 12, private val doubleClickMs: Long = 450L) {
    private var down = false
    private var downX = 0
    private var downY = 0
    private var overText = false
    private var lastClickAt = NO_CLICK
    private var lastX = 0
    private var lastY = 0

    /** Seçim bittiyse true. `textCursor`: imleç o anda yazı imleci (I) mi. */
    fun update(pressed: Boolean, x: Int, y: Int, textCursor: Boolean, now: Long): Boolean {
        if (pressed && !down) {
            down = true; downX = x; downY = y; overText = textCursor
            return false
        }
        if (pressed || !down) return false
        down = false
        if (!overText) return false
        if (abs(x - downX) >= minDragPx || abs(y - downY) >= minDragPx) {
            lastClickAt = NO_CLICK
            return true
        }
        val double = now - lastClickAt <= doubleClickMs && abs(x - lastX) < 6 && abs(y - lastY) < 6
        lastClickAt = if (double) NO_CLICK else now
        lastX = x; lastY = y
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
    private val running = AtomicBoolean(false)

    fun start() {
        if (!DesktopPaths.isWindows() || !running.compareAndSet(false, true)) return
        Thread({ runCatching { loop() }; running.set(false) }, "vocabolt-selection").apply { isDaemon = true; start() }
    }

    fun stop() = running.set(false)

    private fun loop() {
        val api = Api.INSTANCE
        val textCursor = api.LoadCursorW(null, Pointer(IDC_IBEAM))
        val gesture = SelectionGesture()
        val info = CursorInfo()
        var wasPressed = false
        while (running.get()) {
            Thread.sleep(POLL_MS)
            info.cbSize = info.size()
            if (!api.GetCursorInfo(info)) continue
            val pressed = (api.GetAsyncKeyState(VK_LBUTTON).toInt() and 0x8000) != 0
            val x = info.ptScreenPos.x
            val y = info.ptScreenPos.y
            if (pressed && !wasPressed) onPressed(x, y)
            wasPressed = pressed
            if (gesture.update(pressed, x, y, info.hCursor == textCursor, System.currentTimeMillis())) onSelected(x, y)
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
        const val POLL_MS = 30L
        const val VK_LBUTTON = 0x01
        const val IDC_IBEAM = 32513L
    }
}
