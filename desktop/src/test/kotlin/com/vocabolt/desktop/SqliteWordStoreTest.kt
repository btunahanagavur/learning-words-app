package com.vocabolt.desktop

import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.SqliteWordStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.sql.DriverManager

class SqliteWordStoreTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun transactionRollsBackOnException() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        try {
            try {
                db.run {
                    db.insertWord(WordEntry(word = "rollbackme", turkish = "geri al"))
                    throw IllegalStateException("simulated failure")
                }
                fail("Expected exception")
            } catch (_: IllegalStateException) {
            }
            assertTrue(db.getAllWordsOnce().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun concurrentHundredWritesAllPersistWithoutError() = runBlocking {
        val file = File(temp.root, "concurrent.db")
        val db = SqliteWordStore(file)
        try {
            (1..100).map { i ->
                async(Dispatchers.IO) {
                    db.insertWord(WordEntry(word = "word$i", turkish = "anlam $i"))
                }
            }.awaitAll()
            assertEquals(100, db.getAllWordsOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun reopenPreservesDataFtsAndSchemaVersionAndRejectsNewerSchema() = runBlocking {
        val file = File(temp.root, "persist.db")
        SqliteWordStore(file).use { db ->
            db.insertWord(WordEntry(word = "resilient", turkish = "dayanıklı"))
        }
        SqliteWordStore(file).use { reopened ->
            assertEquals(1, reopened.getAllWordsOnce().size)
            val hits = reopened.observeFtsSearch("resil*").first()
            assertEquals(1, hits.size)
            assertEquals("resilient", hits.single().word)
        }

        // Bump user_version to 7 directly -> opening must fail and leave version as 7
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { it.execute("PRAGMA user_version = 7") }
        }
        try {
            SqliteWordStore(file).close()
            fail("Expected IllegalStateException for schema v7")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("v7"))
        }
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            val v = conn.createStatement().use { st ->
                st.executeQuery("PRAGMA user_version").use { rs -> rs.getInt(1) }
            }
            assertEquals(7, v)
        }
    }

    @Test
    fun v4ToV5MigrationCreatesBackupBackfillsAndSupportsV5Queries() = runBlocking {
        val file = File(temp.root, "v4.db")
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '')")
                st.execute("CREATE UNIQUE INDEX `index_words_word_lower` ON `words` (`word_lower`)")
                st.execute("CREATE VIRTUAL TABLE `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)")
                st.execute("CREATE TABLE `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5)")
                st.execute("CREATE TABLE packs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL)")
                st.execute("INSERT INTO words (word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr, synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count, created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at, last_reviewed_at, correct_count, wrong_count) VALUES ('focus','focus','','','odak','','','','','','','','focus',1,1,1000,2000,21,2.5,3,9000000,1500,3,0)")
                st.execute("INSERT INTO packs (name, src_lang, dst_lang, created_at) VALUES ('YDS','en','tr',1000)")
                st.execute("PRAGMA user_version = 4")
            }
        }

        SqliteWordStore(file).use { db ->
            assertTrue("Expected .v4.bak safety copy", File("${file.absolutePath}.v4.bak").exists())
            val w = db.findByWordLower("focus")!!
            assertEquals(2000L, w.contentAt)
            assertEquals(2000L, w.personalAt)
            assertEquals(1500L, w.srsAt)

            val pack = db.findPackByName("YDS")!!
            assertEquals(16, pack.uid.length)
            assertEquals(0, pack.dailyNew)

            val now = 5000L
            db.insertWord(WordEntry(word = "queued1", turkish = "sırada", dueAt = 4000L, lastReviewedAt = 0L, suspended = false, learned = false))
            db.insertWord(WordEntry(word = "learning1", turkish = "öğreniliyor", dueAt = 9000L, lastReviewedAt = 1000L, suspended = false, learned = false))
            db.insertWord(WordEntry(word = "paused1", turkish = "duraklatıldı", dueAt = 1000L, lastReviewedAt = 0L, suspended = true, learned = false))
            val counts = db.observeStatusCounts(now).first()
            assertEquals(4, counts.total)
            assertEquals(1, counts.queued)
            assertEquals(1, counts.learning)
            assertEquals(1, counts.learned)
            assertEquals(1, counts.paused)
            assertEquals(1, db.observePausedUnseenCount().first())

            db.insertLookupEvent(com.snapword.app.data.local.LookupEventRecord(wordLower = "missingword", at = 1000L, source = "popup", result = "missing"))
            db.insertLookupEvent(com.snapword.app.data.local.LookupEventRecord(wordLower = "newerword", at = 2000L, source = "popup", result = "missing"))
            assertEquals(listOf("newerword", "missingword"), db.observeMissingLookupWords().first())
            db.clearMissingLookupWords("missingword")
            assertEquals(listOf("newerword"), db.observeMissingLookupWords().first())
        }
    }

    @Test
    fun v5ToV6MigrationAddsDailyNewAndPackSyncMarks() = runBlocking {
        val file = File(temp.root, "v5.db")
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '', `content_at` INTEGER NOT NULL DEFAULT 0, `personal_at` INTEGER NOT NULL DEFAULT 0, `srs_at` INTEGER NOT NULL DEFAULT 0)")
                st.execute("CREATE UNIQUE INDEX `index_words_word_lower` ON `words` (`word_lower`)")
                st.execute("CREATE VIRTUAL TABLE `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)")
                st.execute("CREATE TABLE `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5)")
                st.execute("CREATE TABLE packs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL, uid TEXT NOT NULL DEFAULT '', exam_day INTEGER NOT NULL DEFAULT 0, exam_start_day INTEGER NOT NULL DEFAULT 0, class_id TEXT NOT NULL DEFAULT '')")
                st.execute("INSERT INTO packs (name, src_lang, dst_lang, created_at, uid) VALUES ('YDS5','en','tr',1000,'0123456789abcdef')")
                st.execute("PRAGMA user_version = 5")
            }
        }

        SqliteWordStore(file).use { db ->
            assertTrue("Expected .v5.bak safety copy", File("${file.absolutePath}.v5.bak").exists())
            val pack = db.findPackByName("YDS5")!!
            assertEquals(0, pack.dailyNew)
            db.updatePackDailyNew(pack.id, 15)
            assertEquals(15, db.getPackById(pack.id)!!.dailyNew)
            val mark = com.snapword.app.domain.PackSyncMark(key = "p|0123456789abcdef", updatedAt = 12345L, deletedAt = 0L)
            db.putSyncMarks(listOf(mark))
            assertEquals(listOf(mark), db.getSyncMarksOnce())
        }
    }

    @Test
    fun wipeRemovesOnlyOwnFilesInBothFoldersOnNextStart() {
        val legacy = temp.newFolder("LegacyWipe"); val root = temp.newFolder("RootWipe")
        val paths = DesktopPaths(root); paths.ensureDirectories()
        for (d in listOf(legacy, root)) { File(d, "vocabolt.db").writeText("x"); File(d, "secret.bin").writeText("k"); File(d, "vocabolt.db.v5.bak").writeText("b") }
        File(paths.safetyBackupDir, "a.json").writeText("{}"); File(root, "kullanici.txt").writeText("kalsin")
        assertEquals(false, paths.applyPendingWipe(legacy)); assertTrue(paths.dbFile.exists())
        paths.requestWipe()
        assertTrue(paths.applyPendingWipe(legacy))
        for (n in listOf("vocabolt.db", "secret.bin", "vocabolt.db.v5.bak")) { assertEquals(false, File(root, n).exists()); assertEquals(false, File(legacy, n).exists()) }
        assertEquals(0, paths.safetyBackupDir.listFiles()!!.size); assertTrue(File(root, "kullanici.txt").exists())
        paths.migrateLegacyData(legacy); assertEquals(false, paths.dbFile.exists())
        assertEquals(false, paths.applyPendingWipe(legacy))
    }

    @Test
    fun migrateLegacyDataCopiesDbSettingsSecretWalAndSafetyBackupsOnce() {
        val legacy = temp.newFolder("VocaBolt")
        val target = temp.newFolder("VocaBoltData")
        File(legacy, "vocabolt.db").writeText("db-v1", Charsets.UTF_8)
        File(legacy, "vocabolt.db-wal").writeText("wal-v1", Charsets.UTF_8)
        File(legacy, "settings.json").writeText("{\"dailyGoal\":15}", Charsets.UTF_8)
        File(legacy, "secret.bin").writeBytes(byteArrayOf(1, 2, 3))
        File(legacy, "safety-backups").apply {
            mkdirs()
            File(this, "vocabolt-onceki-2026-12-01-120000.json").writeText("{}", Charsets.UTF_8)
        }

        val paths = DesktopPaths(target)
        paths.migrateLegacyData(legacy)

        assertEquals("db-v1", paths.dbFile.readText(Charsets.UTF_8))
        assertEquals("wal-v1", File(target, "vocabolt.db-wal").readText(Charsets.UTF_8))
        assertEquals("{\"dailyGoal\":15}", paths.settingsFile.readText(Charsets.UTF_8))
        assertEquals(3, paths.secretFile.readBytes().size)
        assertTrue(File(paths.safetyBackupDir, "vocabolt-onceki-2026-12-01-120000.json").exists())

        // Must NOT overwrite existing destination DB
        File(legacy, "vocabolt.db").writeText("db-old-changed", Charsets.UTF_8)
        paths.migrateLegacyData(legacy)
        assertEquals("db-v1", paths.dbFile.readText(Charsets.UTF_8))
    }
}
