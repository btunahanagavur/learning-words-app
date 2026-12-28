package com.vocabolt.ui.platform

import platform.UIKit.UIPasteboard

/**
 * iOS panosu YALNIZCA kullanıcı "Yapıştır ve çevir" düğmesine bastığında okunur.
 */
object IosClipboard {
    fun readTextOnUserTap(): String =
        UIPasteboard.generalPasteboard.string?.trim().orEmpty()

    fun copyText(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }
}
