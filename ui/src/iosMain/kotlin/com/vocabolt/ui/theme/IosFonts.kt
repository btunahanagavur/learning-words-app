@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.vocabolt.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

private val cachedFigtreeFamily: FontFamily by lazy {
    runCatching {
        val specs = listOf(
            "figtree_regular" to FontWeight.Normal,
            "figtree_medium" to FontWeight.Medium,
            "figtree_semibold" to FontWeight.SemiBold,
            "figtree_bold" to FontWeight.Bold,
            "figtree_extrabold" to FontWeight.ExtraBold
        )
        val fonts = specs.map { (name, weight) ->
            val path = NSBundle.mainBundle.pathForResource(name, ofType = "ttf")
                ?: error("Font bulunamadı: $name.ttf")
            val data = NSData.dataWithContentsOfFile(path)
                ?: error("Font okunamadı: $path")
            val len = data.length.toInt()
            val bytes = ByteArray(len)
            if (len > 0) {
                val src = data.bytes ?: error("Font verisi boş: $path")
                bytes.usePinned { pinned ->
                    memcpy(pinned.addressOf(0), src, data.length)
                }
            }
            Font(identity = name, data = bytes, weight = weight)
        }
        println("VOCABOLT_IOS_FONTS_LOADED count=${fonts.size}")
        FontFamily(fonts)
    }.getOrElse { err ->
        println("VOCABOLT_IOS_FONT_FALLBACK: ${err.message}")
        FontFamily.SansSerif
    }
}

actual fun loadBundledFigtreeFontFamily(): FontFamily = cachedFigtreeFamily
