package com.vocabolt.desktop

import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.service.DesktopBackupService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopBackupServiceTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun importCreatesSafetyBackupIsIdempotentAndRotatesAutoBackupsToLast4() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        val repo = WordRepository(db, db)
        val prefs = DesktopPrefsStore(
            File(temp.root, "settings.json"),
            DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        )
        val safetyDir = temp.newFolder("safety")
        val autoDir = temp.newFolder("auto")
        var clockNow = 1_700_000_000_000L
        val service = DesktopBackupService(repo, prefs, safetyDir, clock = { clockNow })

        try {
            // Seed existing PC word
            val existingId = db.insertWord(WordEntry(word = "anchor", turkish = "çapa", createdAt = clockNow, updatedAt = clockNow, dueAt = clockNow))
            db.insertReview(ReviewRecord(wordId = existingId, reviewedAt = clockNow, correct = true, grade = "GOOD"))

            // Phone JSON backup v4
            val phoneBackupFile = File(temp.root, "phone_backup.json")
            phoneBackupFile.writeText(
                BackupManager.exportJson(
                    words = listOf(WordEntry(word = "resilient", turkish = "dayanıklı", srsInterval = 7, srsReps = 2, lastReviewedAt = clockNow)),
                    reviews = listOf(com.snapword.app.domain.BackupReview(word = "resilient", reviewedAt = clockNow - 5000, correct = true, grade = "GOOD")),
                    now = clockNow
                ),
                Charsets.UTF_8
            )

            // Import creates safety backup and merges phone word + review
            val (stats1, safetyFile) = service.importBackupFromFile(phoneBackupFile)
            assertNotNull(safetyFile)
            assertTrue(safetyFile!!.exists())
            assertEquals(1, stats1.added)
            assertEquals(1, stats1.reviewsAdded)
            assertEquals(2, repo.getAllWordsOnce().size)
            assertEquals(2, repo.getBackupReviewsOnce().size)

            // Re-import is completely idempotent (no duplicate reviews)
            val (stats2, _) = service.importBackupFromFile(phoneBackupFile)
            assertEquals(0, stats2.added)
            assertEquals(0, stats2.reviewsAdded)
            assertEquals(2, repo.getBackupReviewsOnce().size)

            // Export back to file (PC -> Phone) preserves everything
            val pcExport = File(temp.root, "pc_export.json")
            assertEquals(2, service.exportJsonToFile(pcExport))
            val reparsed = BackupManager.parseBackup(pcExport.readText(Charsets.UTF_8))
            assertEquals(2, reparsed.words.size)
            assertEquals(2, reparsed.reviews.size)

            // Seed phone auto-backups in the same folder -> PC rotation must NOT touch them
            val phoneBackup1 = File(autoDir, "vocabolt-otomatik-2026-12-01-120000.json").apply { writeText("{}", Charsets.UTF_8) }
            val phoneBackup2 = File(autoDir, "snapword-otomatik-2026-11-01-120000.json").apply { writeText("{}", Charsets.UTF_8) }

            // Weekly auto-backup rotation keeps only last 4 PC backups
            prefs.setBackupFolder(autoDir.absolutePath)
            repeat(6) {
                clockNow += 8L * 24 * 60 * 60 * 1000
                assertTrue(service.runAutoBackupNow())
            }
            val files = autoDir.listFiles { f -> f.name.startsWith(DesktopBackupService.AUTO_PREFIX) }?.sortedBy { it.name }.orEmpty()
            assertEquals("Expected only last 4 PC auto backups to remain, got ${files.map { it.name }}", 4, files.size)
            assertTrue(files.all { it.name.startsWith("vocabolt-pc-otomatik-") })
            assertTrue("Phone vocabolt backup must never be deleted by PC rotation", phoneBackup1.exists())
            assertTrue("Phone snapword backup must never be deleted by PC rotation", phoneBackup2.exists())
            files.forEach { f ->
                assertEquals(2, BackupManager.parseBackup(f.readText(Charsets.UTF_8)).words.size)
            }
        } finally {
            db.close()
        }
    }
}
