@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.vocabolt.ui

import com.snapword.app.data.local.PackStoreContractTest
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.data.IosDatabase
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

class IosPackStoreContractTest : PackStoreContractTest() {
    private var seq = 0
    private var lastPath: String? = null

    override fun createStores(): StorePair {
        val path = "${NSTemporaryDirectory()}vb_pack_contract_${nowMillis()}_${++seq}.db"
        lastPath = path
        val db = IosDatabase(path)
        return StorePair(wordStore = db, packStore = db)
    }

    override fun closeStores(pair: StorePair) {
        (pair.wordStore as? IosDatabase)?.close()
        lastPath?.let { p ->
            NSFileManager.defaultManager.removeItemAtPath(p, error = null)
            NSFileManager.defaultManager.removeItemAtPath("$p-wal", error = null)
            NSFileManager.defaultManager.removeItemAtPath("$p-shm", error = null)
        }
        lastPath = null
    }
}
