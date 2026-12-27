package com.vocabolt.desktop

import com.snapword.app.data.local.PackStoreContractTest
import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.data.SqliteWordStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.sql.DriverManager

class SqlitePackStoreContractTest : PackStoreContractTest() {
    override fun createStores(): StorePair {
        val store = SqliteWordStore(dbFile = null)
        return StorePair(wordStore = store, packStore = store)
    }

    override fun closeStores(pair: StorePair) {
        (pair.wordStore as? SqliteWordStore)?.close()
    }

    @Test
    fun v3DatabaseCreatesBackupAndMigratesToV4WithoutLosingWords() = runBlocking {
        val tmpDir = Files.createTempDirectory("vb-v3-mig-").toFile()
        val dbFile = File(tmpDir, "vocabolt.db")
        try {
            Class.forName("org.sqlite.JDBC")
            DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { conn ->
                conn.createStatement().use { st ->
                    st.execute(
                        "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '')"
                    )
                    st.execute("CREATE UNIQUE INDEX IF NOT EXISTS `index_words_word_lower` ON `words` (`word_lower`)")
                    st.execute("CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)")
                    st.execute("CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5)")
                    st.execute(
                        "INSERT INTO words (word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr, synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count, created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at, last_reviewed_at, correct_count, wrong_count) VALUES ('resilient','resilient','','sıfat','dayanıklı','','','','','B2','','','resilient dayanikli',0,1,1000,1000,0,2.5,0,1000,0,0,0)"
                    )
                    st.execute("PRAGMA user_version = 3")
                }
            }

            SqliteWordStore(dbFile).use { store ->
                assertEquals(1, store.getAllWordsOnce().size)
                assertEquals("resilient", store.getAllWordsOnce().single().word)
                assertTrue(store.getPacksOnce().isEmpty())
                store.insertWord(WordEntry(word = "anchor", turkish = "çapa", createdAt = 2000L, updatedAt = 2000L, dueAt = 2000L))
                assertEquals(2, store.getAllWordsOnce().size)
            }
            val bakFile = File("${dbFile.absolutePath}.v3.bak")
            assertTrue("Expected .v3.bak safety copy to exist", bakFile.exists() && bakFile.length() > 0L)
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
