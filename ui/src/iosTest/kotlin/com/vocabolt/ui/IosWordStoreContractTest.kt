@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.vocabolt.ui

import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.data.IosDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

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

    @Test
    fun repositoryDatetimeFlowsEmitWithoutLinkageError() = runBlocking {
        val db = createStore() as IosDatabase
        try {
            val repo = WordRepository(store = db, txRunner = db)
            val counts = repo.observeSessionCounts(size = 12, dailyNewLimit = 0).first()
            val stats = repo.observeDashboardStats(dailyGoal = 10).first()
            assertEquals(0, counts.total)
            assertEquals(10, stats.dailyGoal)
            assertEquals(7, stats.last7Days.size)
        } finally {
            closeStore(db)
        }
    }
}
