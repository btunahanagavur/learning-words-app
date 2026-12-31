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
    private val running = AtomicBoolean(false)

    fun start() {
        if (!DesktopPaths.isWindows() || !running.compareAndSet(false, true)) return
        Thread({ runCatching { loop() }; running.set(false) }, "vocabolt-selection").apply { isDaemon = true; start() }
    }

    fun stop() = running.set(false)

    private fun loop() {
        val api = Api.INSTANCE
        val textCursor = api.LoadCursorW(null, Pointer(IDC_IBEAM))
        val handCursor = api.LoadCursorW(null, Pointer(IDC_HAND))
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
            val isText = info.hCursor == textCursor
            val isLink = info.hCursor == handCursor
            if (gesture.update(pressed, x, y, isText, System.currentTimeMillis(), linkCursor = isLink)) {
                onSelected(x, y)
            }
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
        const val VK_LBUTTON = 0x01
        const val IDC_IBEAM = 32513L
        const val IDC_HAND = 32649L
    }
}
