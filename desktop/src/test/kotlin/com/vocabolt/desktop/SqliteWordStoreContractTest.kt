package com.vocabolt.desktop

import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import com.vocabolt.desktop.data.SqliteWordStore
import java.io.Closeable

class SqliteWordStoreContractTest : WordStoreContractTest() {
    override fun createStore(): WordStore = SqliteWordStore(dbFile = null)

    override fun closeStore(store: WordStore) {
        (store as? Closeable)?.close()
    }
}
