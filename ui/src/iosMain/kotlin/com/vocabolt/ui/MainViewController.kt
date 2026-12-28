package com.vocabolt.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

object IosDeepLinkBridge {
    internal val lastEvent = mutableStateOf<String?>(null)

    fun onLookupUrl(text: String) {
        val clean = text.trim().take(500)
        if (clean.isNotEmpty()) {
            lastEvent.value = clean
        }
    }

    fun onFileUrl(path: String) {
        if (path.isNotBlank()) {
            lastEvent.value = path
        }
    }
}

fun MainViewController(): UIViewController = ComposeUIViewController {
    VocaBoltIosPlaceholder(lastDeepLink = IosDeepLinkBridge.lastEvent.value)
}
