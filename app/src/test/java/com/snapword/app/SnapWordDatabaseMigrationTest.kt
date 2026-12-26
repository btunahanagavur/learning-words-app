package com.snapword.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SnapWordDatabaseMigrationTest {

    private val schemaDir = File("schemas/com.snapword.app.data.local.SnapWordDatabase")

    /**
     * Builds a real SQLite file from Room's exported `<version>.json` schema (`createSql`, indices,
     * FTS sync triggers, and `room_master_table` setupQueries), runs the given seed block, then
     * closes the handle so Room can migrate & validate it via generated `onValidateSchema()`.
     */
    private fun createDatabaseFromExportedSchema(
        dbName: String,
        version: Int,
        seed: (SupportSQLiteDatabase) -> Unit
    ) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val schemaFile = File(schemaDir, "$version.json")
        assertTrue("Missing exported schema file: ${schemaFile.absolutePath}", schemaFile.exists())
        val dbJson = Json.parseToJsonElement(schemaFile.readText()).jsonObject["database"]!!.jsonObject
        val entities = dbJson["entities"]!!.jsonArray
        val setupQueries = dbJson["setupQueries"]!!.jsonArray

        val config = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    for (el in entities) {
                        val ent = el.jsonObject
                        val tableName = ent["tableName"]!!.jsonPrimitive.content
                        val createSql = ent["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", tableName)
                        db.execSQL(createSql)
                        ent["indices"]?.jsonArray?.forEach { idxEl ->
                            val idxSql = idxEl.jsonObject["createSql"]!!.jsonPrimitive.content
                                .replace("\${TABLE_NAME}", tableName)
                            db.execSQL(idxSql)
                        }
                        ent["contentSyncTriggers"]?.jsonArray?.forEach { trigEl ->
                            db.execSQL(trigEl.jsonPrimitive.content)
                        }
                    }
                    for (q in setupQueries) {
                        db.execSQL(q.jsonPrimitive.content)
                    }
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            val db = helper.writableDatabase
            seed(db)
        }
    }

    @Test
    fun migrate1To2To3PreservesDataAndFixesLearnedSrs() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-1-to-3-${UUID.randomUUID()}.db"
        val now = System.currentTimeMillis()
        val pastDue = now - 30 * Srs.DAY_MS

        createDatabaseFromExportedSchema(dbName, 1) { db ->
            db.insert(
                "words",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 1L)
                    put("word", "resilient")
                    put("word_lower", "resilient")
                    put("phonetic", "/rɪˈzɪl.jənt/")
                    put("part_of_speech", "sıfat")
                    put("turkish", "dayanıklı")
                    put("example_en", "Children are resilient.")
                    put("example_tr", "Çocuklar dayanıklıdır.")
                    put("synonyms", "")
                    put("antonyms", "")
                    put("level", "B2")
                    put("note", "benim notum")
                    put("tags", "genel")
                    put("search_norm", "resilient dayanikli benim notum genel")
                    put("learned", 1)
                    put("lookup_count", 2)
                    put("created_at", pastDue)
                    put("updated_at", pastDue)
                    put("srs_interval", 21)
                    put("srs_ease", 2.5)
                    put("srs_reps", 0)
                    put("due_at", pastDue)
                    put("last_reviewed_at", pastDue)
                    put("correct_count", 1)
                    put("wrong_count", 0)
                }
            )
            db.insert(
                "words",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 2L)
                    put("word", "vivid")
                    put("word_lower", "vivid")
                    put("phonetic", "")
                    put("part_of_speech", "sıfat")
                    put("turkish", "canlı")
                    put("example_en", "")
                    put("example_tr", "")
                    put("synonyms", "")
                    put("antonyms", "")
                    put("level", "B2")
                    put("note", "")
                    put("tags", "")
                    put("search_norm", "vivid canli")
                    put("learned", 0)
                    put("lookup_count", 1)
                    put("created_at", now)
                    put("updated_at", now)
                    put("srs_interval", 0)
                    put("srs_ease", 2.5)
                    put("srs_reps", 0)
                    put("due_at", now)
                    put("last_reviewed_at", 0L)
                    put("correct_count", 0)
                    put("wrong_count", 0)
                }
            )
            db.insert(
                "reviews",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("word_id", 1L)
                    put("reviewed_at", pastDue)
                    put("correct", 1)
                    put("kind", "review")
                }
            )
        }

        // Opening via Room executes MIGRATION_1_2 -> MIGRATION_2_3 AND Room's strict onValidateSchema()!
        val migratedDb = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(SnapWordDatabase.MIGRATION_1_2, SnapWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlDb = migratedDb.openHelper.writableDatabase
            sqlDb.query("SELECT word, srs_reps, due_at, enrich_state, suspended, context_sentence, note FROM words WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("resilient", c.getString(0))
                assertEquals(2, c.getInt(1))
                assertTrue("Overdue learned word must be pushed forward by MIGRATION_2_3", c.getLong(2) >= now)
                assertEquals("DONE", c.getString(3))
                assertEquals(0, c.getInt(4))
                assertEquals("", c.getString(5))
                assertEquals("benim notum", c.getString(6))
            }

            sqlDb.query("SELECT word_id, kind, grade, prev_interval, ease FROM reviews").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1L, c.getLong(0))
                assertEquals("review", c.getString(1))
                assertEquals("", c.getString(2))
                assertEquals(0, c.getInt(3))
                assertEquals(2.5, c.getDouble(4), 0.001)
            }
        } finally {
            migratedDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrate2To3SpreadsOverdueLearnedWords() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-2-to-3-${UUID.randomUUID()}.db"
        val now = System.currentTimeMillis()
        val pastDue = now - 10 * Srs.DAY_MS

        createDatabaseFromExportedSchema(dbName, 2) { db ->
            for (id in listOf(1L, 5L, 10L)) {
                db.insert(
                    "words",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("id", id)
                        put("word", "word$id")
                        put("word_lower", "word$id")
                        put("phonetic", "")
                        put("part_of_speech", "")
                        put("turkish", "anlam$id")
                        put("example_en", "")
                        put("example_tr", "")
                        put("synonyms", "")
                        put("antonyms", "")
                        put("level", "")
                        put("note", "")
                        put("tags", "")
                        put("search_norm", "word$id anlam$id")
                        put("learned", 1)
                        put("lookup_count", 1)
                        put("created_at", pastDue)
                        put("updated_at", pastDue)
                        put("srs_interval", 21)
                        put("srs_ease", 2.5)
                        put("srs_reps", 0)
                        put("due_at", pastDue)
                        put("last_reviewed_at", pastDue)
                        put("correct_count", 1)
                        put("wrong_count", 0)
                        put("enrich_state", "DONE")
                        put("suspended", 0)
                        put("context_sentence", "")
                    }
                )
            }
        }

        val migratedDb = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(SnapWordDatabase.MIGRATION_1_2, SnapWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlDb = migratedDb.openHelper.writableDatabase
            val dues = mutableListOf<Long>()
            sqlDb.query("SELECT id, srs_reps, due_at FROM words ORDER BY id ASC").use { c ->
                while (c.moveToNext()) {
                    assertEquals(2, c.getInt(1))
                    val due = c.getLong(2)
                    assertTrue(due >= now)
                    dues.add(due)
                }
            }
            assertEquals(3, dues.size)
            assertEquals("Distinct ids modulo 14 must produce staggered due dates", 3, dues.toSet().size)
        } finally {
            migratedDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun realRoomFtsUpsertRestoreAndDailyStatsSqlWork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SnapWordDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.wordDao()
            val now = System.currentTimeMillis()
            val id = dao.insertWord(
                WordEntry(
                    word = "resilient",
                    turkish = "dayanıklı",
                    enrichState = WordEntry.ENRICH_FAILED,
                    createdAt = now - 300_000L,
                    updatedAt = now - 300_000L,
                    dueAt = now
                ).toEntity()
            )
            val recentPendingId = dao.insertWord(
                WordEntry(
                    word = "vivid",
                    turkish = "canlı",
                    enrichState = WordEntry.ENRICH_PENDING,
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now
                ).toEntity()
            )
            val oldPendingId = dao.insertWord(
                WordEntry(
                    word = "anchor",
                    turkish = "çapa",
                    enrichState = WordEntry.ENRICH_PENDING,
                    createdAt = now - 240_000L,
                    updatedAt = now - 240_000L,
                    dueAt = now
                ).toEntity()
            )
            val hits = dao.observeFtsSearch("resilien*").first()
            assertEquals(1, hits.size)
            assertEquals("resilient", hits[0].word)

            val graceCutoff = now - 120_000L
            // Must skip recent PENDING ("vivid") and FAILED ("resilient")
            assertEquals(listOf(oldPendingId), dao.getPendingWordIds(graceCutoff, 10))
            // After requeueFailed(), FAILED becomes PENDING and returns oldest-first
            dao.requeueFailed()
            assertEquals(listOf(id, oldPendingId), dao.getPendingWordIds(graceCutoff, 10))
            assertTrue(dao.getPendingWordIds(Long.MAX_VALUE, 10).contains(recentPendingId))

            dao.insertReview(
                ReviewLogEntity(
                    wordId = id,
                    reviewedAt = now,
                    correct = true,
                    kind = "review",
                    grade = "GOOD",
                    prevInterval = 1,
                    ease = 2.5
                )
            )
            dao.upsertRestore(hits[0].copy(turkish = "dirençli"))
            assertEquals("dirençli", dao.getById(id)?.turkish)

            val daily = dao.observeDailyReviewStats().first()
            assertEquals(1, daily.size)
            assertEquals(1, daily[0].total)
            assertEquals(1, daily[0].correct)

            val allReviews = dao.getAllReviewsOnce()
            assertEquals(1, allReviews.size)
            assertEquals("GOOD", allReviews[0].grade)
            assertEquals(1, dao.countMatchingReview(id, now, "review"))
            assertEquals(0, dao.countMatchingReview(id, now + 1, "review"))
        } finally {
            db.close()
        }
    }
}
