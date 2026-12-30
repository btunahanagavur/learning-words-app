package com.vocabolt.desktop.util

import com.snapword.app.domain.ShareCardContent
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.Polygon
import java.awt.RenderingHints
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

object ShareCardRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun renderImage(content: ShareCardContent): BufferedImage {
        val img = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)

            g.color = Color(0x14, 0x14, 0x14)
            g.fillRect(0, 0, WIDTH, HEIGHT)

            g.color = Color(0x1D, 0x1D, 0x1D)
            g.fillRoundRect(64, 64, WIDTH - 128, HEIGHT - 128, 40, 40)
            g.color = Color(0x33, 0x33, 0x33)
            g.stroke = BasicStroke(3f)
            g.drawRoundRect(64, 64, WIDTH - 128, HEIGHT - 128, 40, 40)

            val accent = Color(0xFF, 0xC5, 0x31)
            g.color = accent
            val bolt = Polygon(
                intArrayOf(156, 120, 148, 140, 182, 152),
                intArrayOf(130, 180, 180, 224, 166, 166),
                6
            )
            g.fillPolygon(bolt)

            g.color = Color(0xF5, 0xF5, 0xF3)
            g.font = Font("SansSerif", Font.BOLD, 42)
            g.drawString(content.footer, 200, 192)

            val cx = WIDTH / 2
            val cy = 440
            g.color = Color(0x29, 0x29, 0x29)
            g.fillOval(cx - 128, cy - 128, 256, 256)
            g.color = accent
            g.stroke = BasicStroke(10f)
            g.drawOval(cx - 128, cy - 128, 256, 256)
            val crest = Polygon(
                intArrayOf(cx, cx + 50, cx + 34, cx - 34, cx - 50),
                intArrayOf(cy - 64, cy - 16, cy + 54, cy + 54, cy - 16),
                5
            )
            g.fillPolygon(crest)

            g.color = Color(0xA3, 0xA3, 0xA0)
            g.font = Font("SansSerif", Font.BOLD, 42)
            drawCentered(g, content.headline.uppercase(), cx, 675)

            g.color = Color(0xF5, 0xF5, 0xF3)
            g.font = Font("SansSerif", Font.BOLD, 126)
            drawCentered(g, content.metric, cx, 835)

            g.color = accent
            g.font = Font("SansSerif", Font.PLAIN, 36)
            drawWrappedCentered(g, content.subtitle, cx, 930, WIDTH - 200, 48)

            if (content.optionalWords.isNotEmpty()) {
                g.color = Color(0xD5, 0xD5, 0xD0)
                g.font = Font("SansSerif", Font.PLAIN, 32)
                drawWrappedCentered(g, content.optionalWords.joinToString(" · "), cx, 1090, WIDTH - 220, 44)
            }

            g.color = Color(0x75, 0x75, 0x70)
            g.font = Font("SansSerif", Font.PLAIN, 28)
            drawCentered(g, "vocabolt.app", cx, HEIGHT - 110)
        } finally {
            g.dispose()
        }
        return img
    }

    fun renderPng(content: ShareCardContent): ByteArray {
        val out = ByteArrayOutputStream()
        ImageIO.write(renderImage(content), "png", out)
        return out.toByteArray()
    }

    fun savePng(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    fun copyImageToClipboard(content: ShareCardContent): Boolean = runCatching {
        val image = renderImage(content)
        val transferable = object : Transferable {
            override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)
            override fun isDataFlavorSupported(flavor: DataFlavor?): Boolean = flavor == DataFlavor.imageFlavor
            override fun getTransferData(flavor: DataFlavor?): Any {
                if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
                return image
            }
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null)
        true
    }.getOrDefault(false)

    private fun drawCentered(g: Graphics2D, text: String, cx: Int, y: Int) {
        val w = g.fontMetrics.stringWidth(text)
        g.drawString(text, cx - w / 2, y)
    }

    private fun drawWrappedCentered(g: Graphics2D, text: String, cx: Int, startY: Int, maxWidth: Int, lineHeight: Int) {
        val words = text.split(' ').filter { it.isNotBlank() }
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (g.fontMetrics.stringWidth(candidate) > maxWidth && line.isNotEmpty()) {
                drawCentered(g, line, cx, y)
                y += lineHeight
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) drawCentered(g, line, cx, y)
    }
}
