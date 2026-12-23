package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val sample = listOf(
        WordEntry(
            word = "resilient",
            phonetic = "/rɪˈzɪliənt/",
            partOfSpeech = "sıfat",
            turkish = "dirençli, çabuk toparlanan",
            exampleEn = "She is \"remarkably\"\nresilient, even in crises.",
            exampleTr = "Krizlerde bile olağanüstü dirençlidir.",
            synonyms = "tough, adaptable",
            antonyms = "fragile",
            level = "C1",
            note = "İş görüşmesinde kullan",
            tags = "İş, YDS/IELTS",
            learned = true,
            lookupCount = 4,
            createdAt = 1000L,
            updatedAt = 2000L,
            srsInterval = 25,
            srsEase = 2.65,
            srsReps = 5,
            dueAt = 9999L,
            lastReviewedAt = 5000L,
            correctCount = 7,
            wrongCount = 1
        )
    )

    @Test
    fun jsonRoundTripPreservesAllFieldsIncludingTags() {
        val json = BackupManager.exportJson(sample, now = 1234L)
        assertTrue(json.contains("\"version\": 3"))
        val parsed = BackupManager.parseJson(json, now = 9999L)
        assertEquals(1, parsed.size)
        val p = parsed[0]
        val s = sample[0]
        assertEquals(s.word, p.word)
        assertEquals(s.phonetic, p.phonetic)
        assertEquals(s.partOfSpeech, p.partOfSpeech)
        assertEquals(s.turkish, p.turkish)
        assertEquals(s.exampleEn, p.exampleEn)
        assertEquals(s.exampleTr, p.exampleTr)
        assertEquals(s.synonyms, p.synonyms)
        assertEquals(s.antonyms, p.antonyms)
        assertEquals(s.level, p.level)
        assertEquals(s.note, p.note)
        assertEquals(s.tags, p.tags)
        assertEquals(s.learned, p.learned)
        assertEquals(s.lookupCount, p.lookupCount)
        assertEquals(s.createdAt, p.createdAt)
        assertEquals(s.updatedAt, p.updatedAt)
        assertEquals(s.srsInterval, p.srsInterval)
        assertEquals(s.srsEase, p.srsEase, 0.0001)
        assertEquals(s.srsReps, p.srsReps)
        assertEquals(s.dueAt, p.dueAt)
        assertEquals(s.lastReviewedAt, p.lastReviewedAt)
        assertEquals(s.correctCount, p.correctCount)
        assertEquals(s.wrongCount, p.wrongCount)
    }

    @Test
    fun parseJsonSupportsV2AndRawArrayWithDefaults() {
        val raw = """[{"word":"apple","turkish":"elma"},{"word":"","turkish":"boş"}]"""
        val parsed = BackupManager.parseJson(raw, now = 555L)
        assertEquals(1, parsed.size)
        assertEquals("apple", parsed[0].word)
        assertEquals("", parsed[0].tags)
        assertEquals(1, parsed[0].lookupCount)
        assertEquals(Srs.DEFAULT_EASE, parsed[0].srsEase, 0.0001)
        assertEquals(555L, parsed[0].createdAt)
    }

    @Test(expected = Exception::class)
    fun parseJsonRejectsInvalidInput() {
        BackupManager.parseJson("not valid json")
    }

    @Test
    fun csvIncludesTagsAndEscapesSpecialChars() {
        val csv = BackupManager.exportCsv(sample)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains(",Tags,"))
        assertTrue(csv.contains("\"İş, YDS/IELTS\""))
        assertTrue(csv.contains("\"dirençli, çabuk toparlanan\""))
        assertTrue(csv.contains("\"She is \"\"remarkably\"\"\nresilient, even in crises.\""))
    }

    @Test
    fun ankiTsvIncludesTagsAndEscapesNewlines() {
        val tsv = BackupManager.exportAnkiTsv(sample)
        val line = tsv.trimEnd('\n')
        val parts = line.split('\t')
        assertEquals(3, parts.size)
        assertEquals("resilient (/rɪˈzɪliənt/)", parts[0])
        assertTrue(parts[1].contains("<br>"))
        assertEquals("C1 İş YDS/IELTS learned", parts[2])
    }

    @Test
    fun plainTextRoundTripAndSimpleLinesParseCorrectly() {
        val exported = BackupManager.exportPlainText(sample)
        assertTrue(exported.contains("1. resilient (sıfat) = dirençli, çabuk toparlanan"))
        assertEquals("", BackupManager.exportPlainText(emptyList()))

        val mixed = """
            1. ubiquitous (sıfat) = her yerde bulunan, yaygın
               EN: Smartphones are ubiquitous.
               TR: Akıllı telefonlar her yerde.

            give up - vazgeçmek
            concise: özlü, kısa
            meticulous = titiz
        """.trimIndent()
        val parsed = BackupManager.parsePlainText(mixed, now = 777L)
        assertEquals(4, parsed.size)
        assertEquals("ubiquitous", parsed[0].word)
        assertEquals("sıfat", parsed[0].partOfSpeech)
        assertEquals("her yerde bulunan, yaygın", parsed[0].turkish)
        assertEquals("Smartphones are ubiquitous.", parsed[0].exampleEn)
        assertEquals("Akıllı telefonlar her yerde.", parsed[0].exampleTr)
        assertEquals("give up", parsed[1].word)
        assertEquals("vazgeçmek", parsed[1].turkish)
        assertEquals("concise", parsed[2].word)
        assertEquals("özlü, kısa", parsed[2].turkish)
        assertEquals("meticulous", parsed[3].word)
        assertEquals("titiz", parsed[3].turkish)
    }
}
