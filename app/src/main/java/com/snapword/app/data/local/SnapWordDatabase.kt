package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        WordEntity::class,
        WordFtsEntity::class,
        ReviewLogEntity::class,
        PackEntity::class,
        PackWordEntity::class,
        PackReviewEntity::class,
        DeletedWordEntity::class,
        LookupEventEntity::class,
        ClassResultEntity::class,
        PackSyncMarkEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class SnapWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun packDao(): PackDao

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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS packs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                        src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pack_words (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pack_id INTEGER NOT NULL, position INTEGER NOT NULL,
                        word TEXT NOT NULL, word_key TEXT NOT NULL, meaning TEXT NOT NULL,
                        phonetic TEXT NOT NULL, part_of_speech TEXT NOT NULL,
                        example_source TEXT NOT NULL, example_target TEXT NOT NULL,
                        srs_interval INTEGER NOT NULL, srs_ease REAL NOT NULL, srs_reps INTEGER NOT NULL,
                        due_at INTEGER NOT NULL, last_reviewed_at INTEGER NOT NULL, learned INTEGER NOT NULL,
                        correct_count INTEGER NOT NULL, wrong_count INTEGER NOT NULL)
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_pack_words_pack_id_word_key ON pack_words (pack_id, word_key)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pack_reviews (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pack_word_id INTEGER NOT NULL,
                        reviewed_at INTEGER NOT NULL, correct INTEGER NOT NULL)
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pack_reviews_reviewed_at ON pack_reviews (reviewed_at)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN content_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE words ADD COLUMN personal_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE words ADD COLUMN srs_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE words SET content_at = updated_at, personal_at = updated_at, srs_at = MAX(last_reviewed_at, created_at)")
                db.execSQL("ALTER TABLE reviews ADD COLUMN undone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE packs ADD COLUMN exam_day INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE packs ADD COLUMN exam_start_day INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE packs ADD COLUMN class_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE packs ADD COLUMN uid TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE packs SET uid = lower(hex(randomblob(8))) WHERE uid = ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS deleted_words (word_lower TEXT NOT NULL PRIMARY KEY, deleted_at INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS lookup_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, word_lower TEXT NOT NULL, at INTEGER NOT NULL, source TEXT NOT NULL, result TEXT NOT NULL DEFAULT '')")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_lookup_events_word_lower_at ON lookup_events (word_lower, at)")
                db.execSQL("CREATE TABLE IF NOT EXISTS class_results (class_id TEXT NOT NULL, number TEXT NOT NULL, payload TEXT NOT NULL, scanned_at INTEGER NOT NULL, PRIMARY KEY (class_id, number))")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE packs ADD COLUMN daily_new INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS pack_sync_marks (item_key TEXT NOT NULL PRIMARY KEY, updated_at INTEGER NOT NULL, deleted_at INTEGER NOT NULL)")
            }
        }

        private fun backupBeforeUpgrade(context: Context) {
            runCatching {
                val dbFile = context.getDatabasePath(DB_NAME)
                if (!dbFile.exists()) return
                val version = SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).use { db ->
                    db.rawQuery("PRAGMA user_version", null).use { c ->
                        if (c.moveToFirst()) c.getInt(0) else 0
                    }
                }
                if (version == 4 || version == 5) {
                    val backupFile = File("${dbFile.absolutePath}.v$version.bak")
                    dbFile.copyTo(backupFile, overwrite = true)
                    for (suffix in listOf("-wal", "-shm")) {
                        val sidecar = File("${dbFile.absolutePath}$suffix")
                        if (sidecar.exists()) {
                            sidecar.copyTo(File("${backupFile.absolutePath}$suffix"), overwrite = true)
                        }
                    }
                }
            }
        }

        @Volatile
        private var instance: SnapWordDatabase? = null

        fun getInstance(context: Context): SnapWordDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    val appContext = context.applicationContext
                    backupBeforeUpgrade(appContext)
                    Room.databaseBuilder(
                        appContext,
                        SnapWordDatabase::class.java,
                        DB_NAME
                    )
                        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                        .build()
                        .also { instance = it }
                }
            }
    }
}
