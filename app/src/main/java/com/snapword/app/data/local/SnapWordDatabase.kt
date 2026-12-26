package com.snapword.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WordEntity::class, WordFtsEntity::class, ReviewLogEntity::class],
    version = 3,
    exportSchema = true
)
abstract class SnapWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        private const val DB_NAME = "snapword.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN enrich_state TEXT NOT NULL DEFAULT 'DONE'")
                db.execSQL("ALTER TABLE words ADD COLUMN suspended INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE words ADD COLUMN context_sentence TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_words_suspended_due_at ON words(suspended, due_at)")
                db.execSQL("ALTER TABLE reviews ADD COLUMN grade TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE reviews ADD COLUMN prev_interval INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reviews ADD COLUMN ease REAL NOT NULL DEFAULT 2.5")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reviews_word_id_reviewed_at ON reviews(word_id, reviewed_at)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE words SET srs_reps = 2 WHERE learned = 1 AND srs_reps < 2")
                db.execSQL(
                    """
                    UPDATE words
                    SET due_at = CAST(strftime('%s','now') AS INTEGER) * 1000 + (id % 14) * 86400000
                    WHERE learned = 1 AND due_at < CAST(strftime('%s','now') AS INTEGER) * 1000
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: SnapWordDatabase? = null

        fun getInstance(context: Context): SnapWordDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapWordDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
