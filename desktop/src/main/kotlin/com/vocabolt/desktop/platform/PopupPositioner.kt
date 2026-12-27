package com.vocabolt.desktop.platform

import java.awt.GraphicsEnvironment
import java.awt.MouseInfo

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

    /** İmlecin bulunduğu monitörün AWT koordinat sistemindeki konumunu ve çalışma alanını döner. */
    fun currentOrigin(widthDp: Int, heightDp: Int): Pair<Int, Int> {
        val (cursorX, cursorY, area) = queryAwtMetrics()
        return computePopupOrigin(cursorX, cursorY, widthDp, heightDp, area)
    }

    private data class ScreenMetrics(val cursorX: Int, val cursorY: Int, val area: WorkArea)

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
