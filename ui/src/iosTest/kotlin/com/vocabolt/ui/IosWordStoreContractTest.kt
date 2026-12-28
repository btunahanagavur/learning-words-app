@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.vocabolt.ui

import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.data.IosDatabase
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

class IosWordStoreContractTest : WordStoreContractTest() {
    private var seq = 0
    private var lastPath: String? = null

    override fun createStore(): WordStore {
        val path = "${NSTemporaryDirectory()}vb_word_contract_${nowMillis()}_${++seq}.db"
        lastPath = path
        return IosDatabase(path)
    }

    override fun closeStore(store: WordStore) {
        (store as? IosDatabase)?.close()
        lastPath?.let { p ->
            NSFileManager.defaultManager.removeItemAtPath(p, error = null)
            NSFileManager.defaultManager.removeItemAtPath("$p-wal", error = null)
            NSFileManager.defaultManager.removeItemAtPath("$p-shm", error = null)
        }
        lastPath = null
    }
}
