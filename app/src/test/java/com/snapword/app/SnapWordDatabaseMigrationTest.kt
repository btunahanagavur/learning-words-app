package com.snapword.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.OfflineDictionary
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
import org.junit.Assert.assertFalse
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

        // Opening via Room executes MIGRATION_1_2 -> MIGRATION_2_3 -> MIGRATION_3_4 -> MIGRATION_4_5 AND Room's strict onValidateSchema()!
        val migratedDb = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(
                SnapWordDatabase.MIGRATION_1_2,
                SnapWordDatabase.MIGRATION_2_3,
                SnapWordDatabase.MIGRATION_3_4,
                SnapWordDatabase.MIGRATION_4_5,
                SnapWordDatabase.MIGRATION_5_6
            )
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
            .addMigrations(
                SnapWordDatabase.MIGRATION_1_2,
                SnapWordDatabase.MIGRATION_2_3,
                SnapWordDatabase.MIGRATION_3_4,
                SnapWordDatabase.MIGRATION_4_5,
                SnapWordDatabase.MIGRATION_5_6
            )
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

            // v5 session count SQL queries on real SQLite:
            // id (FAILED, has review? wait: lastReviewedAt=0, srsReps=0, learned=false -> unseen!)
            // recentPendingId (unseen), oldPendingId (unseen) -> 3 unseen, 0 seen reviews due
            assertEquals(0, dao.observeDueReviewCount(now).first())
            assertEquals(3, dao.observeUnseenCount(now).first())
            assertEquals(1, dao.observeIntroducedSince(now - 60_000L).first())
            assertEquals(0, dao.observeIntroducedSince(now + 60_000L).first())
        } finally {
            db.close()
        }
    }

    /** Stage 3: Verify turkishCandidates against the real bundled snapword_dict.db.bin asset. */
    @Test
    fun realBundledDictionaryTurkishCandidatesRankCommonWordsFirst() = runBlocking {
        val dict = OfflineDictionary(ApplicationProvider.getApplicationContext())
        dict.warmUp()

        val kalem = dict.turkishCandidates("kalem")
        assertTrue("Expected multiple candidates for 'kalem', got ${kalem.map { it.word }}", kalem.size >= 2)
        assertEquals("pen", kalem.first().word)
        assertTrue(kalem.any { it.word == "pencil" })

        val yuz = dict.turkishCandidates("yüz")
        assertTrue("Expected multiple candidates for 'yüz', got ${yuz.map { it.word }}", yuz.size >= 2)
        assertEquals("face", yuz.first().word)
        assertTrue(yuz.any { it.word == "hundred" })

        val cay = dict.turkishCandidates("çay")
        assertTrue("Expected multiple candidates for 'çay', got ${cay.map { it.word }}", cay.size >= 2)
        assertEquals("tea", cay.first().word)
        assertTrue(cay.any { it.word == "creek" })

        val cayAscii = dict.turkishCandidates("cay")
        assertTrue("Expected multiple candidates for 'cay', got ${cayAscii.map { it.word }}", cayAscii.size >= 2)
        assertEquals("tea", cayAscii.first().word)
        assertTrue(cayAscii.any { it.word == "creek" })

        val ev = dict.turkishCandidates("ev")
        assertTrue("Expected multiple candidates for 'ev', got ${ev.map { it.word }}", ev.size >= 2)
        assertEquals("home", ev.first().word)
        assertTrue(ev.any { it.word == "house" })
        assertTrue(ev.any { it.word == "dwelling" })

        val kosmak = dict.turkishCandidates("koşmak")
        assertTrue("Expected multiple candidates for 'koşmak', got ${kosmak.map { it.word }}", kosmak.size >= 2)
        assertEquals("run", kosmak.first().word)

        val guzel = dict.turkishCandidates("güzel")
        assertTrue("Expected multiple candidates for 'güzel', got ${guzel.map { it.word }}", guzel.size >= 2)
        val guzelWords = guzel.map { it.word }.toSet()
        assertTrue("Expected pretty/beautiful/nice in $guzelWords", guzelWords.containsAll(listOf("pretty", "beautiful", "nice")))

        // English lookup must NOT mark viaTurkish and stays untouched.
        val penHit = dict.lookup("pen")
        assertEquals("pen", penHit?.word)
        assertFalse(penHit!!.viaTurkish)

        // Stage 2.1 required probes against v4 dictionary
        listOf("involve", "involves", "require", "provide", "although").forEach { probe ->
            val hit = dict.lookup(probe)
            assertTrue("Expected offline hit for '$probe'", hit != null && hit.turkish.isNotBlank())
        }
        assertEquals("2026.12.5", dict.getMeta().version)
        assertEquals("cat", dict.lookup("cats")?.word)
        assertEquals("eat", dict.lookup("ate")?.word)
        assertTrue(dict.lookup("mild")!!.turkish.contains("hafif"))
        assertTrue(dict.lookup("prey")!!.turkish.contains("av"))
        assertTrue(dict.lookup("compound")!!.turkish.contains("bileşik"))
        assertEquals("cell membrane", dict.lookup("cell membranes")?.word)
        assertEquals("clothe", dict.lookup("clothed")?.word)
        assertEquals("gape", dict.lookup("gaping")?.word)
        assertEquals("run", dict.turkishCandidates("kosmak").first().word)
    }

    @Test
    fun migration3To4CreatesPackTablesAndPreservesWords() {
        val dbName = "mig3to4.db"
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(dbName)
        val helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '')"
                        )
                        db.execSQL("INSERT INTO words (word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr, synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count, created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at, last_reviewed_at, correct_count, wrong_count) VALUES ('anchor','anchor','','isim','çapa','','','','','B1','','','anchor capa',0,1,1000,1000,0,2.5,0,1000,0,0,0)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        SnapWordDatabase.MIGRATION_3_4.migrate(rawDb)
        rawDb.execSQL("INSERT INTO packs (name, src_lang, dst_lang, created_at) VALUES ('Elektronik', 'en', 'tr', 1000)")
        rawDb.query("SELECT word FROM words").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("anchor", c.getString(0))
        }
        rawDb.query("SELECT name FROM packs").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Elektronik", c.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration4To5AddsV5TablesAndBackfillsTimestampsAndPackUid() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-4-to-5-${UUID.randomUUID()}.db"
        createDatabaseFromExportedSchema(dbName, 4) { db ->
            db.insert(
                "words",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 1L)
                    put("word", "focus")
                    put("word_lower", "focus")
                    put("phonetic", "")
                    put("part_of_speech", "isim")
                    put("turkish", "odak")
                    put("example_en", "")
                    put("example_tr", "")
                    put("synonyms", "")
                    put("antonyms", "")
                    put("level", "B1")
                    put("note", "")
                    put("tags", "")
                    put("search_norm", "focus odak")
                    put("learned", 1)
                    put("lookup_count", 2)
                    put("created_at", 1000L)
                    put("updated_at", 2500L)
                    put("srs_interval", 21)
                    put("srs_ease", 2.5)
                    put("srs_reps", 3)
                    put("due_at", 9_000_000L)
                    put("last_reviewed_at", 1800L)
                    put("correct_count", 3)
                    put("wrong_count", 0)
                    put("enrich_state", "DONE")
                    put("suspended", 0)
                    put("context_sentence", "")
                }
            )
            db.insert(
                "reviews",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("word_id", 1L)
                    put("reviewed_at", 1800L)
                    put("correct", 1)
                    put("kind", "review")
                    put("grade", "GOOD")
                    put("prev_interval", 6)
                    put("ease", 2.5)
                }
            )
            db.insert(
                "packs",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 1L)
                    put("name", "YDS")
                    put("src_lang", "en")
                    put("dst_lang", "tr")
                    put("created_at", 1000L)
                }
            )
        }

        val migrated = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(
                SnapWordDatabase.MIGRATION_1_2,
                SnapWordDatabase.MIGRATION_2_3,
                SnapWordDatabase.MIGRATION_3_4,
                SnapWordDatabase.MIGRATION_4_5,
                SnapWordDatabase.MIGRATION_5_6
            )
            .allowMainThreadQueries()
            .build()
        try {
            val w = migrated.wordDao().findByWordLower("focus")!!
            assertEquals(2500L, w.contentAt)
            assertEquals(2500L, w.personalAt)
            assertEquals(1800L, w.srsAt)

            val pack = migrated.packDao().getPackById(1L)!!
            assertEquals(16, pack.uid.length)
            assertEquals(0L, pack.examDay)
            assertEquals("", pack.classId)

            val counts = migrated.wordDao().observeStatusCounts(5000L).first()
            assertEquals(1, counts.total)
            assertEquals(1, counts.learned)
            assertEquals(0, counts.queued)
            assertEquals(0, counts.learning)
            assertEquals(0, counts.paused)
            assertEquals(0, migrated.wordDao().observePausedUnseenCount().first())

            val rev = migrated.wordDao().getAllReviewsOnce().single()
            assertFalse(rev.undone)

            // Verify new v5 tables exist and accept writes
            val sqlDb = migrated.openHelper.writableDatabase
            sqlDb.execSQL("INSERT INTO deleted_words (word_lower, deleted_at) VALUES ('old', 1234)")
            sqlDb.execSQL("INSERT INTO lookup_events (word_lower, at, source, result) VALUES ('missingword', 2000, 'popup', 'missing')")
            sqlDb.execSQL("INSERT INTO class_results (class_id, number, payload, scanned_at) VALUES ('10A', '42', '{}', 3000)")
            assertEquals(listOf("missingword"), migrated.wordDao().observeMissingLookupWords().first())
            migrated.wordDao().clearMissingLookupWords("missingword")
            assertTrue(migrated.wordDao().observeMissingLookupWords().first().isEmpty())
        } finally {
            migrated.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration5To6AddsDailyNewAndPackSyncMarks() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-5-to-6-${UUID.randomUUID()}.db"
        createDatabaseFromExportedSchema(dbName, 5) { db ->
            db.insert(
                "packs",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 1L)
                    put("name", "YDS")
                    put("src_lang", "en")
                    put("dst_lang", "tr")
                    put("created_at", 1000L)
                    put("exam_day", 0L)
                    put("exam_start_day", 0L)
                    put("class_id", "")
                    put("uid", "abc123def4567890")
                }
            )
        }
        val migrated = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(SnapWordDatabase.MIGRATION_5_6)
            .allowMainThreadQueries()
            .build()
        try {
            val pack = migrated.packDao().getPackById(1L)!!
            assertEquals(0, pack.dailyNew)
            migrated.packDao().updatePackDailyNew(1L, 15)
            assertEquals(15, migrated.packDao().getPackById(1L)!!.dailyNew)
            val mark = com.snapword.app.data.local.PackSyncMarkEntity("p|abc123def4567890", 2000L, 0L)
            migrated.packDao().putSyncMarks(listOf(mark))
            assertEquals(listOf(mark), migrated.packDao().getSyncMarksOnce())
        } finally {
            migrated.close()
            ctx.deleteDatabase(dbName)
        }
    }
}
