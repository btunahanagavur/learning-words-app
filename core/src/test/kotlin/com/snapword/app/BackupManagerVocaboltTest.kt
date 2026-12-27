package com.snapword.app

import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BackupPack
import com.snapword.app.domain.BackupPackReview
import com.snapword.app.domain.BackupPackWord
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerVocaboltTest {

    @Test
    fun packExportStripsProgressReviewsNotesAndContextSentence() {
        val pack = Pack(id = 7, name = "Elektronik", srcLang = "en", dstLang = "tr", createdAt = 100L)
        val word = PackWord(
            id = 1,
            packId = 7,
            position = 0,
            word = "resistor",
            meaning = "direnç",
            exampleSource = "Add a resistor.",
            exampleTarget = "Bir direnç ekle.",
            srsInterval = 14,
            srsReps = 3,
            dueAt = 999_999L,
            lastReviewedAt = 500_000L,
            learned = true,
            correctCount = 9,
            wrongCount = 1
        )
        val json = BackupManager.exportPackVocabolt(pack, listOf(word))
        assertTrue(json.contains("\"type\": \"pack\""))
        assertTrue(json.contains("\"version\": 1"))
        assertFalse(json.contains("srsInterval"))
        assertFalse(json.contains("lastReviewedAt"))
        assertFalse(json.contains("correctCount"))
        assertFalse(json.contains("learned"))
        assertFalse(json.contains("note"))
        assertFalse(json.contains("contextSentence"))
        assertFalse(json.contains("reviews"))

        val parsed = BackupManager.parseVocaboltFile(json)
        assertTrue(parsed is VocaboltFile.PackFile)
        val pf = parsed as VocaboltFile.PackFile
        assertEquals("Elektronik", pf.name)
        assertEquals(1, pf.words.size)
        assertEquals("resistor", pf.words[0].word)
        assertEquals("direnç", pf.words[0].meaning)
    }

    @Test
    fun notebookV5RoundTripsPacksWithProgressAndReadsLegacyV4() {
        val words = listOf(WordEntry(word = "anchor", turkish = "çapa", note = "kişisel not", contextSentence = "Drop anchor."))
        val packs = listOf(
            BackupPack(
                name = "Elektronik",
                createdAt = 1_000L,
                words = listOf(
                    BackupPackWord(
                        word = "resistor",
                        meaning = "direnç",
                        srsInterval = 12,
                        srsReps = 3,
                        dueAt = 55_000L,
                        lastReviewedAt = 22_000L,
                        learned = true,
                        correctCount = 4,
                        wrongCount = 1
                    )
                ),
                reviews = listOf(BackupPackReview(wordKey = "resistor", reviewedAt = 22_000L, correct = true))
            )
        )
        val exported = BackupManager.exportJson(words = words, packs = packs, now = 10_000L)
        assertTrue(exported.contains("\"type\": \"notebook\""))
        assertTrue(exported.contains("\"version\": 5"))

        val parsed = BackupManager.parseVocaboltFile(exported) as VocaboltFile.NotebookFile
        assertEquals(1, parsed.backup.words.size)
        assertEquals("kişisel not", parsed.backup.words[0].note)
        assertEquals(1, parsed.backup.packs.size)
        assertEquals(12, parsed.backup.packs[0].words[0].srsInterval)
        assertEquals(1, parsed.backup.packs[0].reviews.size)

        val v4 = """{"version":4,"exportedAt":100,"words":[{"word":"calm","turkish":"sakin"}],"reviews":[]}"""
        val parsedV4 = BackupManager.parseVocaboltFile(v4) as VocaboltFile.NotebookFile
        assertEquals("calm", parsedV4.backup.words.single().word)
        assertTrue(parsedV4.backup.packs.isEmpty())
    }

    @Test
    fun unknownFutureVersionReturnsFriendlyMessage() {
        val futurePack = """{"type":"pack","version":9,"name":"X","words":[]}"""
        val futureNotebook = """{"type":"notebook","version":9,"words":[]}"""
        val unknownType = """{"type":"future","version":1,"words":[]}"""

        for (raw in listOf(futurePack, futureNotebook, unknownType)) {
            val err = runCatching { BackupManager.parseVocaboltFile(raw) }.exceptionOrNull()
            assertEquals(BackupManager.NEWER_VERSION_ERROR, err?.message)
        }
    }
}
