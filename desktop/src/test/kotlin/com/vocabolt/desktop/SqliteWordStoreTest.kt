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

        // Bump user_version to 5 directly -> opening must fail and leave version as 5
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { it.execute("PRAGMA user_version = 5") }
        }
        try {
            SqliteWordStore(file).close()
            fail("Expected IllegalStateException for schema v5")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("v5"))
        }
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            val v = conn.createStatement().use { st ->
                st.executeQuery("PRAGMA user_version").use { rs -> rs.getInt(1) }
            }
            assertEquals(5, v)
        }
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
