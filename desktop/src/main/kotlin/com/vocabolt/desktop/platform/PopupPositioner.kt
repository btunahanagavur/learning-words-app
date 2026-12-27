package com.vocabolt.desktop.platform

import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.POINT
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.platform.win32.WinUser.MONITORINFO
import com.vocabolt.desktop.data.DesktopPaths
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import kotlin.math.roundToInt

data class WorkArea(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

object PopupPositioner {

    /**
     * İmlecin hemen yanında (tercihen sağ-alt) ama çalışma alanı (`rcWork`) dışına taşmadan konum hesaplar.
     * Tüm değerler dp / mantıksal piksel birimindedir.
     */
    fun computePopupOrigin(
        cursorX: Int,
        cursorY: Int,
        width: Int,
        height: Int,
        area: WorkArea,
        offset: Int = 14
    ): Pair<Int, Int> {
        val preferX = cursorX + offset
        val preferY = cursorY + offset
        val rawX = if (preferX + width <= area.right) preferX else cursorX - width - offset
        val rawY = if (preferY + height <= area.bottom) preferY else cursorY - height - offset
        val maxX = (area.right - width).coerceAtLeast(area.left)
        val maxY = (area.bottom - height).coerceAtLeast(area.top)
        return rawX.coerceIn(area.left, maxX) to rawY.coerceIn(area.top, maxY)
    }

    /** İmlecin bulunduğu monitörün DPI ölçeklemesi hesaba katılmış konumunu ve çalışma alanını döner. */
    fun currentOrigin(widthDp: Int, heightDp: Int): Pair<Int, Int> {
        val (cursorX, cursorY, area) = if (DesktopPaths.isWindows()) {
            queryWin32Metrics() ?: queryAwtMetrics()
        } else {
            queryAwtMetrics()
        }
        return computePopupOrigin(cursorX, cursorY, widthDp, heightDp, area)
    }

    private data class ScreenMetrics(val cursorX: Int, val cursorY: Int, val area: WorkArea)

    private fun queryWin32Metrics(): ScreenMetrics? = runCatching {
        val user32 = User32.INSTANCE
        val pt = POINT()
        if (!user32.GetCursorPos(pt)) return null
        val hMon = user32.MonitorFromPoint(POINT.ByValue(pt.x, pt.y), WinUser.MONITOR_DEFAULTTONEAREST)
        val info = MONITORINFO()
        if (!user32.GetMonitorInfo(hMon, info).booleanValue()) return null

        // AWT'nin mantıksal DP ölçeğini eşleştir (%125-%150 DPI ölçekleme için)
        val screens = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
        val scale = screens.firstOrNull { dev ->
            val b = dev.defaultConfiguration.bounds
            val t = dev.defaultConfiguration.defaultTransform
            val physLeft = (b.x * t.scaleX).roundToInt()
            val physTop = (b.y * t.scaleY).roundToInt()
            val physRight = ((b.x + b.width) * t.scaleX).roundToInt()
            val physBottom = ((b.y + b.height) * t.scaleY).roundToInt()
            pt.x in physLeft..physRight && pt.y in physTop..physBottom
        }?.defaultConfiguration?.defaultTransform?.let { it.scaleX to it.scaleY }
            ?: (1.0 to 1.0)

        val sx = scale.first.coerceAtLeast(1.0)
        val sy = scale.second.coerceAtLeast(1.0)
        ScreenMetrics(
            cursorX = (pt.x / sx).roundToInt(),
            cursorY = (pt.y / sy).roundToInt(),
            area = WorkArea(
                left = (info.rcWork.left / sx).roundToInt(),
                top = (info.rcWork.top / sy).roundToInt(),
                right = (info.rcWork.right / sx).roundToInt(),
                bottom = (info.rcWork.bottom / sy).roundToInt()
            )
        )
    }.getOrNull()

    private fun queryAwtMetrics(): ScreenMetrics = runCatching {
        val pointer = MouseInfo.getPointerInfo()?.location
        val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val dev = if (pointer != null) {
            ge.screenDevices.firstOrNull { it.defaultConfiguration.bounds.contains(pointer) }
        } else null
        val target = dev ?: ge.defaultScreenDevice
        val bounds = target.defaultConfiguration.bounds
        val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(target.defaultConfiguration)
        ScreenMetrics(
            cursorX = pointer?.x ?: (bounds.x + bounds.width / 2),
            cursorY = pointer?.y ?: (bounds.y + bounds.height / 2),
            area = WorkArea(
                left = bounds.x + insets.left,
                top = bounds.y + insets.top,
                right = bounds.x + bounds.width - insets.right,
                bottom = bounds.y + bounds.height - insets.bottom
            )
        )
    }.getOrDefault(ScreenMetrics(200, 200, WorkArea(0, 0, 1280, 720)))
}
