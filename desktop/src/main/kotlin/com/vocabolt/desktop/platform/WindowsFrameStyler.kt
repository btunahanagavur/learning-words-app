package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.platform.win32.BaseTSD.LONG_PTR
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.LPARAM
import com.sun.jna.platform.win32.WinDef.LRESULT
import com.sun.jna.platform.win32.WinDef.RECT
import com.sun.jna.platform.win32.WinDef.WPARAM
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import java.awt.Frame
import java.awt.Window
import java.util.concurrent.ConcurrentHashMap

/**
 * Windows 10/11 üzerinde Logi Options+ tarzı birleşik çerçevesiz pencere kurulumu:
 * - Compose `undecorated = true` ile başlar (OpenJDK insets=0 olduğu için fare kayması olmaz).
 * - `WS_THICKFRAME | WS_CAPTION | WS_MAXIMIZEBOX | WS_MINIMIZEBOX | WS_SYSMENU` eklenir:
 *   Aero Snap, Win+Ok kısayolları, görev çubuğu önizlemesi ve doğal 8 yönlü boyutlandırma korunur.
 * - `WM_NCCALCSIZE` içinde tam ekranda (`IsZoomed`) çalışma alanı (`rcWork`) görev çubuğu üstünde tutulur.
 * - Child SkiaLayer pencereleri `WM_NCHITTEST`te `HTTRANSPARENT (-1)` döndürerek parent'a geçirir.
 * - `DwmExtendFrameIntoClientArea` + `DwmSetWindowAttribute` ile gölge, yuvarlak köşe ve canlı koyu/açık tema rengi verilir.
 */
object WindowsFrameStyler {

    private const val GWLP_WNDPROC = -4
    private const val WM_SIZE = 0x0005
    private const val WM_NCCALCSIZE = 0x0083
    private const val WM_NCHITTEST = 0x0084

    private const val WS_POPUP = 0x80000000.toInt()
    private const val WS_CAPTION = 0x00C00000
    private const val WS_THICKFRAME = 0x00040000
    private const val WS_SYSMENU = 0x00080000
    private const val WS_MINIMIZEBOX = 0x00020000
    private const val WS_MAXIMIZEBOX = 0x00010000

    private const val SWP_NOSIZE = 0x0001
    private const val SWP_NOMOVE = 0x0002
    private const val SWP_NOZORDER = 0x0004
    private const val SWP_NOACTIVATE = 0x0010
    private const val SWP_FRAMECHANGED = 0x0020

    private const val SW_MINIMIZE = 6
    private const val SW_MAXIMIZE = 3
    private const val SW_RESTORE = 9

    private const val MONITOR_DEFAULTTONEAREST = 2

    private const val DWMWA_USE_IMMERSIVE_DARK_MODE_OLD = 19
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
    private const val DWMWA_BORDER_COLOR = 34
    private const val DWMWA_CAPTION_COLOR = 35
    private const val DWMWCP_ROUND = 2

    private const val SM_CXSIZEFRAME = 32
    private const val SM_CYSIZEFRAME = 33
    private const val SM_CXPADDEDBORDER = 92

    private interface WindowProcCallback : StdCallLibrary.StdCallCallback {
        fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT
    }

    private interface FrameUser32 : StdCallLibrary {
        fun GetWindowLongPtrW(hWnd: HWND, nIndex: Int): LONG_PTR
        fun SetWindowLongPtrW(hWnd: HWND, nIndex: Int, dwNewLong: WindowProcCallback): LONG_PTR
        fun SetWindowLongPtrW(hWnd: HWND, nIndex: Int, dwNewLong: LONG_PTR): LONG_PTR
        fun GetWindowLongW(hWnd: HWND, nIndex: Int): Int
        fun SetWindowLongW(hWnd: HWND, nIndex: Int, dwNewLong: Int): Int
        fun CallWindowProcW(lpPrevWndFunc: Pointer, hWnd: HWND, msg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT
        fun SetWindowPos(hWnd: HWND, hWndInsertAfter: HWND?, x: Int, y: Int, cx: Int, cy: Int, uFlags: Int): Boolean
        fun GetWindowRect(hWnd: HWND, rect: RECT): Boolean
        fun IsZoomed(hWnd: HWND): Boolean
        fun ShowWindow(hWnd: HWND, nCmdShow: Int): Boolean
        fun EnumChildWindows(hWndParent: HWND, lpEnumFunc: WinUser.WNDENUMPROC, data: Pointer?): Boolean
        fun GetDpiForWindow(hWnd: HWND): Int
        fun MonitorFromWindow(hWnd: HWND, dwFlags: Int): Pointer?
        fun GetMonitorInfoW(hMonitor: Pointer, lpmi: MonitorInfo): Boolean
        fun GetSystemMetrics(nIndex: Int): Int
    }

    private interface FrameDwmapi : StdCallLibrary {
        fun DwmExtendFrameIntoClientArea(hWnd: HWND, pMarInset: Margins): Int
        fun DwmSetWindowAttribute(hWnd: HWND, dwAttribute: Int, pvAttribute: IntByReference, cbAttribute: Int): Int
    }

    @Structure.FieldOrder("cxLeftWidth", "cxRightWidth", "cyTopHeight", "cyBottomHeight")
    class Margins(
        @JvmField var cxLeftWidth: Int = 0,
        @JvmField var cxRightWidth: Int = 0,
        @JvmField var cyTopHeight: Int = 0,
        @JvmField var cyBottomHeight: Int = 0
    ) : Structure()

    @Structure.FieldOrder("cbSize", "rcMonitor", "rcWork", "dwFlags")
    class MonitorInfo : Structure() {
        @JvmField var cbSize: Int = 0
        @JvmField var rcMonitor: RECT = RECT()
        @JvmField var rcWork: RECT = RECT()
        @JvmField var dwFlags: Int = 0

        init {
            cbSize = size()
        }
    }

    private class SubclassEntry(
        val hwnd: HWND,
        val originalProc: LONG_PTR,
        val callback: WindowProcCallback
    )

    private class InstalledFrame(
        val parentHwnd: HWND,
        val titleBarHeightDp: Int,
        val controlsWidthDp: Int
    ) {
        val entries = ConcurrentHashMap<Long, SubclassEntry>()
        @Volatile var closed = false
    }

    private val user32: FrameUser32? by lazy {
        if (!DesktopPaths.isWindows()) null
        else runCatching { Native.load("user32", FrameUser32::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    private val dwmapi: FrameDwmapi? by lazy {
        if (!DesktopPaths.isWindows()) null
        else runCatching { Native.load("dwmapi", FrameDwmapi::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    private val activeFrames = ConcurrentHashMap<Long, InstalledFrame>()

    fun installMainFrame(
        window: Window,
        isDark: Boolean,
        bgArgb: Long,
        borderArgb: Long,
        controlsWidthDp: Int = 138,
        titleBarHeightDp: Int = 36
    ): AutoCloseable? {
        if (!DesktopPaths.isWindows()) return null
        val u32 = user32 ?: return null
        val hwnd = resolveHwnd(window) ?: return null
        val key = Pointer.nativeValue(hwnd.pointer)

        activeFrames[key]?.let { restoreFrame(u32, it) }

        val styled = runCatching {
            val oldStyle = u32.GetWindowLongW(hwnd, WinUser.GWL_STYLE)
            val newStyle = (oldStyle and WS_POPUP.inv()) or
                WS_THICKFRAME or WS_CAPTION or WS_MAXIMIZEBOX or WS_MINIMIZEBOX or WS_SYSMENU
            u32.SetWindowLongW(hwnd, WinUser.GWL_STYLE, newStyle)
            u32.SetWindowPos(
                hwnd,
                null,
                0,
                0,
                0,
                0,
                SWP_FRAMECHANGED or SWP_NOMOVE or SWP_NOSIZE or SWP_NOZORDER or SWP_NOACTIVATE
            )
        }.isSuccess
        if (!styled) return null

        val frame = InstalledFrame(hwnd, titleBarHeightDp, controlsWidthDp)
        activeFrames[key] = frame

        if (!attachParentProc(u32, frame)) {
            activeFrames.remove(key, frame)
            return null
        }
        attachChildHitTestPassThrough(u32, frame)
        applyTheme(window, isDark, bgArgb, borderArgb)

        return AutoCloseable {
            frame.closed = true
            activeFrames.remove(key, frame)
            restoreFrame(u32, frame)
        }
    }

    fun isInstalled(window: Window): Boolean {
        if (!DesktopPaths.isWindows()) return false
        val hwnd = resolveHwnd(window) ?: return false
        return activeFrames.containsKey(Pointer.nativeValue(hwnd.pointer))
    }

    fun refreshChildren(window: Window) {
        if (!DesktopPaths.isWindows()) return
        val u32 = user32 ?: return
        val hwnd = resolveHwnd(window) ?: return
        val frame = activeFrames[Pointer.nativeValue(hwnd.pointer)] ?: return
        attachChildHitTestPassThrough(u32, frame)
    }

    fun applyTheme(window: Window, isDark: Boolean, bgArgb: Long, borderArgb: Long) {
        if (!DesktopPaths.isWindows()) return
        val dwm = dwmapi ?: return
        val hwnd = resolveHwnd(window) ?: return

        runCatching {
            dwm.DwmExtendFrameIntoClientArea(hwnd, Margins(0, 0, 0, 1))
        }
        runCatching {
            val darkRef = IntByReference(if (isDark) 1 else 0)
            val hr = dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkRef, 4)
            if (hr != 0) {
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_OLD, darkRef, 4)
            }
        }
        runCatching {
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, IntByReference(DWMWCP_ROUND), 4)
        }
        runCatching {
            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_CAPTION_COLOR,
                IntByReference(FrameHitTest.toColorRef(bgArgb)),
                4
            )
        }
        runCatching {
            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_BORDER_COLOR,
                IntByReference(FrameHitTest.toColorRef(borderArgb)),
                4
            )
        }
    }

    fun stylePopupWindow(window: Window, isDark: Boolean, bgArgb: Long, borderArgb: Long) {
        applyTheme(window, isDark, bgArgb, borderArgb)
    }

    fun minimize(window: Window) {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            runCatching {
                u32.ShowWindow(hwnd, SW_MINIMIZE)
                return
            }
        }
        if (window is Frame) {
            window.extendedState = window.extendedState or Frame.ICONIFIED
        }
    }

    fun toggleMaximize(window: Window) {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            runCatching {
                val cmd = if (u32.IsZoomed(hwnd)) SW_RESTORE else SW_MAXIMIZE
                u32.ShowWindow(hwnd, cmd)
                return
            }
        }
        if (window is Frame) {
            window.extendedState = if ((window.extendedState and Frame.MAXIMIZED_BOTH) != 0) {
                Frame.NORMAL
            } else {
                Frame.MAXIMIZED_BOTH
            }
        }
    }

    fun isMaximized(window: Window): Boolean {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            return runCatching { u32.IsZoomed(hwnd) }.getOrDefault(false)
        }
        return window is Frame && (window.extendedState and Frame.MAXIMIZED_BOTH) != 0
    }

    private fun attachParentProc(u32: FrameUser32, frame: InstalledFrame): Boolean {
        val key = Pointer.nativeValue(frame.parentHwnd.pointer)
        if (frame.entries.containsKey(key)) return true
        val origProc = runCatching { u32.GetWindowLongPtrW(frame.parentHwnd, GWLP_WNDPROC) }.getOrNull() ?: return false
        if (origProc.toLong() == 0L) return false
        val origPtr = Pointer.createConstant(origProc.toLong())

        val proc = object : WindowProcCallback {
            override fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT {
                if (!frame.closed) {
                    when (uMsg) {
                        WM_NCCALCSIZE -> {
                            if (wParam.toLong() != 0L) {
                                runCatching {
                                    if (u32.IsZoomed(hwnd)) {
                                        adjustMaximizedRect(u32, hwnd, Pointer.createConstant(lParam.toLong()))
                                    }
                                }
                                return LRESULT(0)
                            }
                        }
                        WM_NCHITTEST -> {
                            val hit = computeHitTest(u32, frame, lParam.toLong())
                            if (hit != null) return LRESULT(hit.toLong())
                        }
                        WM_SIZE -> {
                            attachChildHitTestPassThrough(u32, frame)
                        }
                    }
                }
                return u32.CallWindowProcW(origPtr, hwnd, uMsg, wParam, lParam)
            }
        }

        val entry = SubclassEntry(frame.parentHwnd, origProc, proc)
        frame.entries[key] = entry
        val ok = runCatching { u32.SetWindowLongPtrW(frame.parentHwnd, GWLP_WNDPROC, proc) }
            .onFailure { frame.entries.remove(key, entry) }
            .isSuccess
        return ok
    }

    private fun attachChildHitTestPassThrough(u32: FrameUser32, frame: InstalledFrame) {
        if (frame.closed) return
        runCatching {
            val enumProc = WinUser.WNDENUMPROC { childHwnd, _ ->
                val childKey = Pointer.nativeValue(childHwnd.pointer)
                if (!frame.entries.containsKey(childKey)) {
                    val origProc = runCatching { u32.GetWindowLongPtrW(childHwnd, GWLP_WNDPROC) }.getOrNull()
                    if (origProc != null && origProc.toLong() != 0L) {
                        val origPtr = Pointer.createConstant(origProc.toLong())
                        val proc = object : WindowProcCallback {
                            override fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT {
                                if (!frame.closed && uMsg == WM_NCHITTEST) {
                                    val hit = computeHitTest(u32, frame, lParam.toLong())
                                    if (hit != null && hit != FrameHitTest.HTCLIENT) {
                                        return LRESULT(FrameHitTest.HTTRANSPARENT.toLong())
                                    }
                                }
                                return u32.CallWindowProcW(origPtr, hwnd, uMsg, wParam, lParam)
                            }
                        }
                        val entry = SubclassEntry(childHwnd, origProc, proc)
                        frame.entries[childKey] = entry
                        runCatching { u32.SetWindowLongPtrW(childHwnd, GWLP_WNDPROC, proc) }
                            .onFailure { frame.entries.remove(childKey, entry) }
                    }
                }
                true
            }
            u32.EnumChildWindows(frame.parentHwnd, enumProc, null)
        }
    }

    private fun adjustMaximizedRect(u32: FrameUser32, hwnd: HWND, paramsPtr: Pointer) {
        val monitor = u32.MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST)
        if (monitor != null) {
            val info = MonitorInfo()
            if (u32.GetMonitorInfoW(monitor, info)) {
                paramsPtr.setInt(0L, info.rcWork.left)
                paramsPtr.setInt(4L, info.rcWork.top)
                paramsPtr.setInt(8L, info.rcWork.right)
                paramsPtr.setInt(12L, info.rcWork.bottom)
                return
            }
        }
        val pad = u32.GetSystemMetrics(SM_CXPADDEDBORDER)
        val fx = u32.GetSystemMetrics(SM_CXSIZEFRAME) + pad
        val fy = u32.GetSystemMetrics(SM_CYSIZEFRAME) + pad
        paramsPtr.setInt(0L, paramsPtr.getInt(0L) + fx)
        paramsPtr.setInt(4L, paramsPtr.getInt(4L) + fy)
        paramsPtr.setInt(8L, paramsPtr.getInt(8L) - fx)
        paramsPtr.setInt(12L, paramsPtr.getInt(12L) - fy)
    }

    private fun computeHitTest(u32: FrameUser32, frame: InstalledFrame, lParam: Long): Int? {
        return runCatching {
            val rect = RECT()
            if (!u32.GetWindowRect(frame.parentHwnd, rect)) return null
            val (x, y) = FrameHitTest.decodeScreenCoords(lParam)
            val dpi = runCatching { u32.GetDpiForWindow(frame.parentHwnd) }.getOrDefault(96)
            val scale = if (dpi > 0) dpi / 96.0 else 1.0
            val zoomed = runCatching { u32.IsZoomed(frame.parentHwnd) }.getOrDefault(false)
            FrameHitTest.classify(
                x = x,
                y = y,
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                isMaximized = zoomed,
                dpiScale = scale,
                titleBarHeightDp = frame.titleBarHeightDp,
                controlsWidthDp = frame.controlsWidthDp
            )
        }.getOrNull()
    }

    private fun restoreFrame(u32: FrameUser32, frame: InstalledFrame) {
        frame.entries.values.forEach { entry ->
            runCatching { u32.SetWindowLongPtrW(entry.hwnd, GWLP_WNDPROC, entry.originalProc) }
        }
        frame.entries.clear()
    }

    private fun resolveHwnd(window: Window): HWND? = runCatching {
        val ptr = Native.getWindowPointer(window) ?: return null
        if (Pointer.nativeValue(ptr) == 0L) null else HWND(ptr)
    }.getOrNull()
}
