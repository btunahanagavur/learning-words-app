package com.snapword.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.PackStoreContractTest
import com.snapword.app.data.local.RoomPackStore
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SnapWordDatabase
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomPackStoreContractTest : PackStoreContractTest() {
    private var db: SnapWordDatabase? = null

    override fun createStores(): StorePair {
        val created = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SnapWordDatabase::class.java
        ).allowMainThreadQueries().build()
        db = created
        return StorePair(
            wordStore = RoomWordStore(created.wordDao()),
            packStore = RoomPackStore(created)
        )
    }

    override fun closeStores(pair: StorePair) {
        db?.close()
        db = null
    }
}
