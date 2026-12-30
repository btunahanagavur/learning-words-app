package com.vocabolt.desktop.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.snapword.app.domain.classroom.QrImageDecoder
import com.snapword.app.domain.classroom.QrMatrix
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

@Composable
fun QrCodeBox(
    matrix: QrMatrix,
    modifier: Modifier = Modifier
) {
    // Always pure white background + 4-module quiet zone even in Dark/AMOLED mode.
    val quiet = 4
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color.White)
    ) {
        val total = matrix.size + quiet * 2
        val cell = size.width / total.toFloat()
        drawRect(Color.White)
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.get(x, y)) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                        size = Size(cell + 0.35f, cell + 0.35f)
                    )
                }
            }
        }
    }
}

fun qrMatrixToPng(matrix: QrMatrix, modulePx: Int = 8, quietModules: Int = 4): ByteArray {
    val total = (matrix.size + quietModules * 2) * modulePx
    val img = BufferedImage(total, total, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.color = java.awt.Color.WHITE
    g.fillRect(0, 0, total, total)
    g.color = java.awt.Color.BLACK
    for (y in 0 until matrix.size) {
        for (x in 0 until matrix.size) {
            if (matrix.get(x, y)) {
                g.fillRect((x + quietModules) * modulePx, (y + quietModules) * modulePx, modulePx, modulePx)
            }
        }
    }
    g.dispose()
    return ByteArrayOutputStream().use { out ->
        ImageIO.write(img, "png", out)
        out.toByteArray()
    }
}

fun decodeQrFromFile(file: File): String? = runCatching {
    val img = ImageIO.read(file) ?: return null
    decodeQrFromAwtImage(img)
}.getOrNull()

fun decodeQrFromClipboard(): String? = runCatching {
    val cb = Toolkit.getDefaultToolkit().systemClipboard
    if (cb.isDataFlavorAvailable(DataFlavor.imageFlavor)) {
        val rawImg = cb.getData(DataFlavor.imageFlavor) as? java.awt.Image
        if (rawImg != null) {
            val w = rawImg.getWidth(null)
            val h = rawImg.getHeight(null)
            if (w > 0 && h > 0) {
                val buf = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
                val g = buf.createGraphics()
                g.drawImage(rawImg, 0, 0, null)
                g.dispose()
                decodeQrFromAwtImage(buf)?.let { return it }
            }
        }
    }
    if (cb.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
        val text = (cb.getData(DataFlavor.stringFlavor) as? String)?.trim().orEmpty()
        if (text.startsWith("VBP1|") || text.startsWith("VBR1|") || text.startsWith("VBD1|") || text.startsWith("VBDR1|")) {
            return text
        }
    }
    null
}.getOrNull()

private fun decodeQrFromAwtImage(img: BufferedImage): String? {
    val w = img.width
    val h = img.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    img.getRGB(0, 0, w, h, pixels, 0, w)
    return QrImageDecoder.decodeRgb(w, h, pixels)
}
