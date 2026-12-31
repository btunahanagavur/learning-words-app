package com.vocabolt.desktop.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import com.snapword.app.design.BoltReveal
import com.vocabolt.desktop.platform.WindowsMotion

/** İçeriği şimşek biçiminde açar. `key` değişince yeniden oynar, hareket azaltma açıksa hiç oynamaz. */
@Composable
fun Modifier.boltReveal(key: Any?): Modifier {
    val progress = remember(key) { Animatable(if (WindowsMotion.reduced()) 1f else 0f) }
    LaunchedEffect(key) {
        if (progress.value < 1f) progress.animateTo(1f, tween(BoltReveal.DURATION_MS, easing = FastOutLinearInEasing))
    }
    return drawWithCache {
        val path = Path()
        onDrawWithContent {
            val p = progress.value
            if (p >= 1f) {
                drawContent()
            } else {
                val o = BoltReveal.outline(size.width, size.height, p)
                path.reset()
                path.moveTo(o[0], o[1])
                for (i in 2 until o.size step 2) path.lineTo(o[i], o[i + 1])
                path.close()
                clipPath(path) { this@onDrawWithContent.drawContent() }
            }
        }
    }
}
