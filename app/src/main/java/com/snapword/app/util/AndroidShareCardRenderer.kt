package com.snapword.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.snapword.app.domain.ShareCardContent
import java.io.File
import java.io.FileOutputStream

object AndroidShareCardRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun renderPngFile(context: Context, content: ShareCardContent): File {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Charcoal background (#141414) + subtle outer panel
        canvas.drawColor(Color.parseColor("#141414"))
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D1D1D")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#333333")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val panel = RectF(64f, 64f, WIDTH - 64f, HEIGHT - 64f)
        canvas.drawRoundRect(panel, 40f, 40f, panelPaint)
        canvas.drawRoundRect(panel, 40f, 40f, borderPaint)

        // Top accent lightning mark
        val accent = Color.parseColor("#FFC531")
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val bolt = Path().apply {
            moveTo(156f, 130f)
            lineTo(120f, 180f)
            lineTo(148f, 180f)
            lineTo(140f, 224f)
            lineTo(182f, 166f)
            lineTo(152f, 166f)
            close()
        }
        canvas.drawPath(bolt, accentPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F5F3")
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(content.footer, 200f, 192f, brandPaint)

        // Geometric badge emblem
        val cx = WIDTH / 2f
        val cy = 440f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#292929")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, 128f, fillPaint)
        canvas.drawCircle(cx, cy, 128f, ringPaint)
        val star = Path().apply {
            moveTo(cx, cy - 64f)
            lineTo(cx + 50f, cy - 16f)
            lineTo(cx + 34f, cy + 54f)
            lineTo(cx - 34f, cy + 54f)
            lineTo(cx - 50f, cy - 16f)
            close()
        }
        canvas.drawPath(star, accentPaint)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A3A3A0")
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(content.headline.uppercase(), cx, 675f, headlinePaint)

        val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F5F3")
            textSize = 132f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(content.metric, cx, 835f, metricPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 38f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        drawWrappedCentered(canvas, content.subtitle, cx, 930f, WIDTH - 200f, 52f, subPaint)

        if (content.optionalWords.isNotEmpty()) {
            val wordsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D5D5D0")
                textSize = 34f
                textAlign = Paint.Align.CENTER
            }
            val line = content.optionalWords.joinToString(" · ")
            drawWrappedCentered(canvas, line, cx, 1090f, WIDTH - 220f, 46f, wordsPaint)
        }

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#757570")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("vocabolt.app", cx, HEIGHT - 110f, footPaint)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "vocabolt_share.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    fun sharePng(context: Context, content: ShareCardContent) {
        val file = renderPngFile(context, content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, content.headline))
    }

    private fun drawWrappedCentered(
        canvas: Canvas,
        text: String,
        cx: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(' ').filter { it.isNotBlank() }
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, cx, y, paint)
                y += lineHeight
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, cx, y, paint)
    }
}
