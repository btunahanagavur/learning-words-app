package com.snapword.app

import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val sampleWords = listOf(
        WordEntry(
            id = 1L,
            word = "resilient",
            phonetic = "/ɹɪˈzɪl.jənt/",
            partOfSpeech = "sıfat",
            turkish = "dayanıklı, esnek",
            exampleEn = "Children are often \"very\" resilient, aren't they?",
            exampleTr = "Çocuklar genellikle çok dayanıklıdır.",
            synonyms = "tough, adaptable",
            antonyms = "fragile",
            level = "B2",
            note = "important",
            tags = "YDS, iş",
            learned = true,
            lookupCount = 3,
            srsInterval = 25,
            srsEase = 2.65,
            srsReps = 4,
            createdAt = 100L,
            updatedAt = 200L,
            dueAt = 300L
        )
    )

    @Test
    fun jsonRoundTripPreservesFields() {
        val json = BackupManager.exportJson(sampleWords, now = 999L)
        val parsed = BackupManager.parseJson(json)
        assertEquals(1, parsed.size)
        val p = parsed[0]
        assertEquals("resilient", p.word)
        assertEquals("dayanıklı, esnek", p.turkish)
        assertEquals("B2", p.level)
        assertEquals("YDS, iş", p.tags)
        assertTrue(p.learned)
        assertEquals(3, p.lookupCount)
        assertEquals(2.65, p.srsEase, 0.001)
    }

    @Test
    fun parseJsonSupportsLegacyArrayFormat() {
        val legacy = """[{"word":"book","turkish":"kitap"}]"""
        val parsed = BackupManager.parseJson(legacy)
        assertEquals(1, parsed.size)
        assertEquals("book", parsed[0].word)
        assertEquals("kitap", parsed[0].turkish)
    }

    @Test
    fun parsePlainTextSupportsNumberedAndSimpleLines() {
        val raw = """
            1. ubiquitous (sıfat) = her yerde bulunan
               EN: Phones are ubiquitous.
               TR: Telefonlar her yerde.
            ephemeral: geçici
            give up - vazgeçmek
        """.trimIndent()
        val parsed = BackupManager.parsePlainText(raw)
        assertEquals(3, parsed.size)
        assertEquals("ubiquitous", parsed[0].word)
        assertEquals("sıfat", parsed[0].partOfSpeech)
        assertEquals("Phones are ubiquitous.", parsed[0].exampleEn)
        assertEquals("ephemeral", parsed[1].word)
        assertEquals("give up", parsed[2].word)
    }

    @Test
    fun csvAndAnkiExportFormatCorrectly() {
        val csv = BackupManager.exportCsv(sampleWords)
        assertTrue(csv.startsWith("\uFEFFWord,Turkish,"))
        assertTrue(csv.contains("\"dayanıklı, esnek\""))
        assertTrue(csv.contains("\"Children are often \"\"very\"\" resilient, aren't they?\""))

        val tsv = BackupManager.exportAnkiTsv(sampleWords)
        val cols = tsv.trimEnd('\n').split('\t')
        assertEquals(3, cols.size)
        assertTrue(cols[0].contains("resilient"))
        assertTrue(cols[2].contains("B2"))
        assertTrue(cols[2].contains("learned"))
    }
}
