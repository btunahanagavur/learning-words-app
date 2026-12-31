package com.snapword.app.design

import kotlin.math.hypot
import kotlin.math.sqrt

/** Şimşek biçimli açılış ve düello afişi için ortak geometri. Compose'a bağlı değildir. */
object BoltReveal {
    /** İçerik ilk kareden itibaren görünür, hareket veriyi bekletmez. */
    const val DURATION_MS = 160

    private const val CENTER = 12f

    /** 24x24 alanda, merkezi (12,12) olan dolgun şimşek. */
    private val points = floatArrayOf(14.5f, 1f, 4f, 13.5f, 9.5f, 14.5f, 8.5f, 23f, 20f, 10.5f, 14f, 9.5f)

    /** Şimşeğin içine sığan, merkezdeki en büyük dairenin yarıçapı. */
    val innerRadius: Float = run {
        var best = Float.MAX_VALUE
        for (i in points.indices step 2) {
            val ax = points[i] - CENTER; val ay = points[i + 1] - CENTER
            val bx = points[(i + 2) % points.size] - CENTER; val by = points[(i + 3) % points.size] - CENTER
            val dx = bx - ax; val dy = by - ay
            val t = ((-ax * dx - ay * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
            val px = ax + t * dx; val py = ay + t * dy
            best = minOf(best, sqrt(px * px + py * py))
        }
        best
    }

    /** `progress` 0..1 için köşeler (x, y, x, y...). 1'de dikdörtgenin tamamını kaplar. */
    fun outline(width: Float, height: Float, progress: Float): FloatArray {
        val p = progress.coerceIn(0f, 1f)
        val full = hypot(width, height) / 2f / innerRadius
        val scale = full * (0.12f + 0.88f * p * p)
        return FloatArray(points.size) { i ->
            val half = if (i % 2 == 0) width / 2f else height / 2f
            half + (points[i] - CENTER) * scale
        }
    }
}
