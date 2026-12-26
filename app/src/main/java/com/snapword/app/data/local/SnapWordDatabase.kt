package com.snapword.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WordEntity::class, WordFtsEntity::class, ReviewLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SnapWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        private const val DB_NAME = "snapword.db"

        @Volatile
        private var instance: SnapWordDatabase? = null

        fun getInstance(context: Context): SnapWordDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapWordDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
    }
}
