package com.snapword.app

import com.snapword.app.design.BoltReveal
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoltRevealTest {
    private fun inside(p: FloatArray, x: Float, y: Float): Boolean {
        var hit = false
        var j = p.size - 2
        for (i in p.indices step 2) {
            if ((p[i + 1] > y) != (p[j + 1] > y) && x < (p[j] - p[i]) * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) hit = !hit
            j = i
        }
        return hit
    }

    @Test
    fun coversWholeWindowAtTheEndAndIsSmallAtTheStart() {
        for ((w, h) in listOf(460f to 420f, 1080f to 1600f, 900f to 120f)) {
            val end = BoltReveal.outline(w, h, 1f)
            for (x in listOf(1f, w / 2, w - 1)) for (y in listOf(1f, h / 2, h - 1)) assertTrue(inside(end, x, y), "$w x $h: $x,$y")
            val start = BoltReveal.outline(w, h, 0f)
            assertTrue(inside(start, w / 2, h / 2))
            assertFalse(inside(start, 1f, 1f))
        }
    }
}
