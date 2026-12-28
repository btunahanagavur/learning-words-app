package com.vocabolt.ui

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

object IosDeepLinkBridge {
    private var controller: IosAppController? = null
    private val pendingLookups = mutableListOf<String>()
    private val pendingFiles = mutableListOf<String>()

    internal fun attach(target: IosAppController) {
        controller = target
        if (pendingLookups.isNotEmpty()) {
            val copy = pendingLookups.toList()
            pendingLookups.clear()
            copy.forEach { target.handleLookupUrl(it) }
        }
        if (pendingFiles.isNotEmpty()) {
            val copy = pendingFiles.toList()
            pendingFiles.clear()
            copy.forEach { target.handleIncomingFile(it) }
        }
    }

    fun onLookupUrl(text: String) {
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return
        val target = controller
        if (target != null) {
            target.handleLookupUrl(clean)
        } else {
            pendingLookups.add(clean)
        }
    }

    fun onFileUrl(path: String) {
        if (path.isBlank()) return
        val target = controller
        if (target != null) {
            target.handleIncomingFile(path)
        } else {
            pendingFiles.add(path)
        }
    }
}

private val sharedAppController: IosAppController by lazy {
    IosAppController().also { IosDeepLinkBridge.attach(it) }
}

fun MainViewController(): UIViewController = ComposeUIViewController {
    VocaBoltIosApp(sharedAppController)
}
