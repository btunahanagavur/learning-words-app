package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths

/** Windows'ta "Animasyon efektleri" kapalıysa true. */
object WindowsMotion {
    private const val SPI_GETCLIENTAREAANIMATION = 0x1042

    private interface Api : StdCallLibrary {
        fun SystemParametersInfo(action: Int, param: Int, value: IntByReference, flags: Int): Boolean
    }

    private val api: Api? by lazy {
        if (!DesktopPaths.isWindows()) null
        else runCatching { Native.load("user32", Api::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    fun reduced(): Boolean = runCatching {
        val on = IntByReference(1)
        api?.SystemParametersInfo(SPI_GETCLIENTAREAANIMATION, 0, on, 0) == true && on.value == 0
    }.getOrDefault(false)
}
