package com.snapword.app

import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BackupReview
import com.snapword.app.domain.Srs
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
            dueAt = 300L,
            lastReviewedAt = 250L,
            correctCount = 7,
            wrongCount = 2,
            contextSentence = "The team stayed resilient under pressure.",
            suspended = true,
            enrichState = WordEntry.ENRICH_PENDING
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
        assertEquals(25, p.srsInterval)
        assertEquals(4, p.srsReps)
        assertEquals(2.65, p.srsEase, 0.001)
        assertEquals(300L, p.dueAt)
        assertEquals(250L, p.lastReviewedAt)
        assertEquals(7, p.correctCount)
        assertEquals(2, p.wrongCount)
        assertEquals("The team stayed resilient under pressure.", p.contextSentence)
        assertTrue(p.suspended)
        assertEquals(WordEntry.ENRICH_PENDING, p.enrichState)
    }

    @Test
    fun parseJsonSupportsLegacyArrayFormat() {
        val legacy = """[{"word":"book","turkish":"kitap"}]"""
        val parsed = BackupManager.parseJson(legacy)
        assertEquals(1, parsed.size)
        assertEquals("book", parsed[0].word)
        assertEquals("kitap", parsed[0].turkish)
        assertEquals(WordEntry.ENRICH_DONE, parsed[0].enrichState)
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
        val parsed = BackupManager.parsePlainText(raw, now = 5_000L)
        assertEquals(3, parsed.size)
        assertEquals("ubiquitous", parsed[0].word)
        assertEquals("sıfat", parsed[0].partOfSpeech)
        assertEquals("Phones are ubiquitous.", parsed[0].exampleEn)
        assertEquals(WordEntry.ENRICH_PENDING, parsed[0].enrichState)
        assertEquals(5_000L, parsed[0].createdAt)
        assertTrue("T1: updatedAt must exceed createdAt so AI does not overwrite user text", parsed[0].updatedAt > parsed[0].createdAt)
        assertEquals("ephemeral", parsed[1].word)
        assertEquals(WordEntry.ENRICH_PENDING, parsed[1].enrichState)
        assertTrue(parsed[1].updatedAt > parsed[1].createdAt)
        assertEquals("give up", parsed[2].word)
    }

    /** T3: Legacy v1/v2 backups upgrade learned srsReps to >= 2 and stagger overdue dueAt across 14 days. */
    @Test
    fun parseLegacyBackupNormalizesLearnedRepsAndSpreadsOverdueDates() {
        val now = 100 * Srs.DAY_MS
        val pastDue = now - 10 * Srs.DAY_MS
        val legacyJson = """
            {
              "version": 2,
              "exportedAt": $now,
              "words": [
                {"word": "one", "turkish": "bir", "learned": true, "srsReps": 0, "dueAt": $pastDue},
                {"word": "two", "turkish": "iki", "learned": true, "srsReps": 1, "dueAt": $pastDue},
                {"word": "three", "turkish": "üç", "learned": true, "srsReps": 0, "dueAt": $pastDue}
              ]
            }
        """.trimIndent()

        val parsed = BackupManager.parseJson(legacyJson, now = now)
        assertEquals(3, parsed.size)
        assertEquals(2, parsed[0].srsReps)
        assertEquals(2, parsed[1].srsReps)
        assertEquals(2, parsed[2].srsReps)
        assertEquals(now, parsed[0].dueAt)
        assertEquals(now + 1 * Srs.DAY_MS, parsed[1].dueAt)
        assertEquals(now + 2 * Srs.DAY_MS, parsed[2].dueAt)

        // Raw array format is also treated as legacy (< 3).
        val rawArr = """[{"word": "alpha", "turkish": "alfa", "learned": true, "srsReps": 0, "dueAt": $pastDue}]"""
        val rawParsed = BackupManager.parseJson(rawArr, now = now)
        assertEquals(2, rawParsed[0].srsReps)
        assertEquals(now, rawParsed[0].dueAt)
    }

    /** T4: v4 JSON round-trip preserves review history including grade, prevInterval, and ease. */
    @Test
    fun v4JsonRoundTripPreservesReviewsWithFsrsFields() {
        val reviews = listOf(
            BackupReview(
                word = "resilient",
                reviewedAt = 12_345L,
                correct = true,
                kind = "review",
                grade = "GOOD",
                prevInterval = 4,
                ease = 2.6
            ),
            BackupReview(
                word = "resilient",
                reviewedAt = 23_456L,
                correct = false,
                kind = "quiz",
                grade = "",
                prevInterval = 0,
                ease = 2.5
            )
        )
        val json = BackupManager.exportJson(sampleWords, reviews = reviews, now = 999L)
        assertTrue(json.contains("\"version\": 5"))
        assertTrue(json.contains("\"type\": \"notebook\""))
        val parsed = BackupManager.parseBackup(json, now = 999L)
        assertEquals(1, parsed.words.size)
        assertEquals(2, parsed.reviews.size)
        assertEquals(reviews[0], parsed.reviews[0])
        assertEquals(reviews[1], parsed.reviews[1])
    }

    /** P2: Literal English word "null" survives JSON export/import while JSON null stays empty string. */
    @Test
    fun parseBackupPreservesEnglishWordNull() {
        val words = listOf(WordEntry(word = "null", turkish = "geçersiz, boş"))
        val exported = BackupManager.exportJson(words, now = 100L)
        val parsed = BackupManager.parseBackup(exported, now = 100L)
        assertEquals(1, parsed.words.size)
        assertEquals("null", parsed.words[0].word)
        assertEquals("geçersiz, boş", parsed.words[0].turkish)

        val jsonWithRealNull = """
            {"version": 4, "exportedAt": 100, "words": [{"word": "null", "turkish": "boş", "phonetic": null}]}
        """.trimIndent()
        val parsedNullField = BackupManager.parseBackup(jsonWithRealNull, now = 100L)
        assertEquals(1, parsedNullField.words.size)
        assertEquals("null", parsedNullField.words[0].word)
        assertEquals("", parsedNullField.words[0].phonetic)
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
