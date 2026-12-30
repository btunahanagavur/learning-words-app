package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.LPARAM
import com.sun.jna.platform.win32.WinDef.LRESULT
import com.sun.jna.platform.win32.WinDef.WPARAM
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.platform.win32.WinUser.MSG
import com.sun.jna.platform.win32.WinUser.WNDCLASSEX
import com.sun.jna.platform.win32.WinUser.WindowProc
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class HotkeyRegistrationState(
    val activeSpec: String = HotkeySpec.DEFAULT,
    val registered: Boolean = false,
    val errorMessage: String? = null
)

/**
 * JNA `RegisterHotKey` tabanlı global kısayol yöneticisi.
 * Global klavye kancası (`SetWindowsHookEx`) KULLANMAZ.
 * `WM_POWERBROADCAST` ile uyku/uyanma sonrası kısayolu otomatik yeniden kaydeder.
 */
class WindowsHotkeyManager(
    initialSpec: HotkeySpec,
    private val onHotkeyPressed: () -> Unit,
    initialWriteSpec: HotkeySpec? = null,
    private val onWriteHotkeyPressed: () -> Unit = {}
) {
    private val _state = MutableStateFlow(HotkeyRegistrationState(activeSpec = initialSpec.format()))
    val state: StateFlow<HotkeyRegistrationState> = _state.asStateFlow()

    private val _writeState = MutableStateFlow(
        HotkeyRegistrationState(activeSpec = (initialWriteSpec ?: HotkeySpec.parse(HotkeySpec.DEFAULT_WRITE)!!).format())
    )
    val writeState: StateFlow<HotkeyRegistrationState> = _writeState.asStateFlow()

    private val running = AtomicBoolean(false)
    private val currentSpec = AtomicReference(initialSpec)
    private val currentWriteSpec = AtomicReference(initialWriteSpec)
    private val readyLatch = CountDownLatch(1)

    @Volatile
    private var hwnd: HWND? = null

    @Volatile
    private var thread: Thread? = null

    @Volatile
    private var windowProcRef: WindowProc? = null // GC'ye karşı referansı canlı tut

    fun start() {
        if (!DesktopPaths.isWindows()) {
            _state.value = HotkeyRegistrationState(
                activeSpec = currentSpec.get().format(),
                registered = false,
                errorMessage = "Global kısayol yalnızca Windows'ta etkinleşir."
            )
            currentWriteSpec.get()?.let { ws ->
                _writeState.value = HotkeyRegistrationState(
                    activeSpec = ws.format(),
                    registered = false,
                    errorMessage = "Global kısayol yalnızca Windows'ta etkinleşir."
                )
            }
            return
        }
        if (!running.compareAndSet(false, true)) return
        thread = Thread({ runMessageLoop() }, "vocabolt-hotkey").apply {
            isDaemon = true
            start()
        }
        readyLatch.await(3, TimeUnit.SECONDS)
    }

    fun updateHotkey(spec: HotkeySpec): Boolean {
        currentSpec.set(spec)
        if (!DesktopPaths.isWindows()) {
            _state.value = HotkeyRegistrationState(spec.format(), false, "Global kısayol yalnızca Windows'ta etkinleşir.")
            return false
        }
        val window = hwnd ?: return false
        User32.INSTANCE.PostMessage(window, WM_REBIND_HOTKEY, WPARAM(0), LPARAM(0))
        return true
    }

    fun updateWriteHotkey(spec: HotkeySpec): Boolean {
        currentWriteSpec.set(spec)
        if (!DesktopPaths.isWindows()) {
            _writeState.value = HotkeyRegistrationState(spec.format(), false, "Global kısayol yalnızca Windows'ta etkinleşir.")
            return false
        }
        val window = hwnd ?: return false
        User32.INSTANCE.PostMessage(window, WM_REBIND_HOTKEY, WPARAM(0), LPARAM(0))
        return true
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        val window = hwnd
        if (window != null && DesktopPaths.isWindows()) {
            runCatching { User32.INSTANCE.PostMessage(window, WinUser.WM_CLOSE, WPARAM(0), LPARAM(0)) }
        }
        runCatching { thread?.join(1_500) }
        thread = null
        hwnd = null
        windowProcRef = null
    }

    private fun runMessageLoop() {
        val user32 = User32.INSTANCE
        val hInst = Kernel32.INSTANCE.GetModuleHandle(null)
        val className = "VocaBoltHotkeyWindow_${System.nanoTime()}"

        val proc = WindowProc { window, uMsg, wParam, lParam ->
            when (uMsg) {
                WinUser.WM_HOTKEY -> {
                    when (wParam.toInt()) {
                        HOTKEY_ID -> onHotkeyPressed()
                        HOTKEY_WRITE_ID -> onWriteHotkeyPressed()
                    }
                    LRESULT(0)
                }
                WM_POWERBROADCAST -> {
                    val event = wParam.toInt()
                    if (event == PBT_APMRESUMEAUTOMATIC || event == PBT_APMRESUMESUSPEND) {
                        registerAll(window)
                    }
                    LRESULT(1)
                }
                WM_REBIND_HOTKEY -> {
                    registerAll(window)
                    LRESULT(0)
                }
                WinUser.WM_CLOSE -> {
                    runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_ID) }
                    runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_WRITE_ID) }
                    user32.DestroyWindow(window)
                    LRESULT(0)
                }
                WinUser.WM_DESTROY -> {
                    user32.PostQuitMessage(0)
                    LRESULT(0)
                }
                else -> user32.DefWindowProc(window, uMsg, wParam, lParam)
            }
        }
        windowProcRef = proc

        val wc = WNDCLASSEX().apply {
            cbSize = size()
            lpfnWndProc = proc
            hInstance = hInst
            lpszClassName = className
        }
        user32.RegisterClassEx(wc)

        // HWND_MESSAGE değil gerçek gizli üst pencere: WM_POWERBROADCAST mesajlarını alabilmesi için gerekir.
        val window = user32.CreateWindowEx(
            0,
            className,
            "VocaBoltHotkeySink",
            0,
            0, 0, 0, 0,
            null,
            null,
            hInst,
            null
        )
        if (window == null) {
            _state.value = HotkeyRegistrationState(
                activeSpec = currentSpec.get().format(),
                registered = false,
                errorMessage = "Kısayol penceresi oluşturulamadı."
            )
            readyLatch.countDown()
            return
        }
        hwnd = window
        registerAll(window)
        readyLatch.countDown()

        val msg = MSG()
        while (running.get() && user32.GetMessage(msg, null, 0, 0) != 0) {
            user32.TranslateMessage(msg)
            user32.DispatchMessage(msg)
        }
        runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_ID) }
        runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_WRITE_ID) }
        runCatching { user32.UnregisterClass(className, hInst) }
    }

    private fun registerAll(window: HWND) {
        registerOne(window, HOTKEY_ID, currentSpec.get(), _state)
        currentWriteSpec.get()?.let { ws ->
            registerOne(window, HOTKEY_WRITE_ID, ws, _writeState)
        }
    }

    private fun registerOne(
        window: HWND,
        id: Int,
        spec: HotkeySpec,
        target: MutableStateFlow<HotkeyRegistrationState>
    ) {
        val user32 = User32.INSTANCE
        runCatching { user32.UnregisterHotKey(window.pointer, id) }
        if (spec.isBlocked()) {
            target.value = HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = false,
                errorMessage = spec.validationWarning() ?: "Geçersiz kısayol."
            )
            return
        }
        val ok = user32.RegisterHotKey(window, id, spec.winModifiers(), spec.keyCode)
        target.value = if (ok) {
            HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = true,
                errorMessage = spec.validationWarning()
            )
        } else {
            val err = Kernel32.INSTANCE.GetLastError()
            HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = false,
                errorMessage = "${spec.format()} başka bir uygulama tarafından kullanılıyor (kod $err). Ayarlar'dan farklı bir kısayol seç."
            )
        }
    }

    fun windowHandle(): HWND? = hwnd

    companion object {
        private const val HOTKEY_ID = 0x5642
        private const val HOTKEY_WRITE_ID = 0x5643
        private const val WM_POWERBROADCAST = 0x0218
        private const val PBT_APMRESUMESUSPEND = 0x0007
        private const val PBT_APMRESUMEAUTOMATIC = 0x0012
        private const val WM_REBIND_HOTKEY = WinUser.WM_USER + 42
    }
}

internal interface ExtendedUser32 : StdCallLibrary {
    fun GetClipboardSequenceNumber(): Int
    fun OpenClipboard(hWndNewOwner: HWND?): Boolean
    fun CloseClipboard(): Boolean
    fun EmptyClipboard(): Boolean
    fun IsClipboardFormatAvailable(format: Int): Boolean
    fun GetClipboardData(uFormat: Int): Pointer?
    fun SetClipboardData(uFormat: Int, hMem: Pointer?): Pointer?
    fun RegisterClipboardFormat(lpszFormat: String): Int
    fun GetAsyncKeyState(vKey: Int): Short

    companion object {
        val INSTANCE: ExtendedUser32 by lazy {
            Native.load("user32", ExtendedUser32::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}

internal interface ExtendedKernel32 : StdCallLibrary {
    fun GlobalLock(hMem: Pointer): Pointer?
    fun GlobalUnlock(hMem: Pointer): Boolean
    fun GlobalSize(hMem: Pointer): com.sun.jna.platform.win32.BaseTSD.SIZE_T
    fun GlobalAlloc(uFlags: Int, dwBytes: com.sun.jna.platform.win32.BaseTSD.SIZE_T): Pointer?
    fun GlobalFree(hMem: Pointer): Pointer?

    companion object {
        const val GMEM_MOVEABLE = 0x0002
        val INSTANCE: ExtendedKernel32 by lazy {
            Native.load("kernel32", ExtendedKernel32::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}
