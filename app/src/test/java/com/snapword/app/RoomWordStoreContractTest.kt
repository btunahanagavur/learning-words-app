package com.snapword.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomWordStoreContractTest : WordStoreContractTest() {

    private val openDbs = mutableMapOf<WordStore, SnapWordDatabase>()

    override fun createStore(): WordStore {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SnapWordDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        return RoomWordStore(db.wordDao()).also { openDbs[it] = db }
    }

    override fun closeStore(store: WordStore) {
        openDbs.remove(store)?.close()
    }
}
