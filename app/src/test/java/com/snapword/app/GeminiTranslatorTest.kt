package com.snapword.app

import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.WordFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTranslatorTest {

    @Test
    fun sanitizeInputCleansWhitespaceAndQuotes() {
        assertEquals("resilient", GeminiTranslator.sanitizeInput("  “Resilient”!!  ".lowercase()))
        assertEquals("give up", GeminiTranslator.sanitizeInput("  give   up... "))
    }

    @Test
    fun sanitizeModelStripsPrefixAndBadChars() {
        assertEquals("gemini-3.5-flash-lite", GeminiTranslator.sanitizeModel("models/gemini-3.5-flash-lite"))
        assertEquals("gemma-4-31b-it", GeminiTranslator.sanitizeModel("  gemma-4-31b-it?!  "))
    }

    @Test
    fun stripThoughtTagsRemovesThinkingBlocks() {
        val raw = "<thought>internal reasoning here</thought>\n{\"word\":\"book\",\"turkish\":\"kitap\"}"
        assertEquals("{\"word\":\"book\",\"turkish\":\"kitap\"}", GeminiTranslator.stripThoughtTags(raw))
    }

    @Test
    fun parseResultExtractsExamplesArray() {
        val wrapped = """
            ```json
            <thought>plan</thought>
            {
              "word": "ephemeral",
              "phonetic": "/ɪˈfɛm.ər.əl/",
              "partOfSpeech": "sıfat",
              "turkish": "geçici, kısa ömürlü",
              "examples": [
                { "en": "Fame can be ephemeral.", "tr": "Şöhret geçici olabilir." },
                { "en": "Trends on social media are often ephemeral.", "tr": "Sosyal medyadaki akımlar çoğu zaman kısa ömürlüdür." }
              ],
              "synonyms": "transient, brief",
              "antonyms": "permanent",
              "level": "c1"
            }
            ```
        """.trimIndent()
        val entry = GeminiTranslator.parseResult(wrapped, "ephemeral")
        assertEquals("ephemeral", entry.word)
        assertEquals("sıfat", entry.partOfSpeech)
        assertEquals("C1", entry.level)
        assertEquals("geçici, kısa ömürlü", entry.turkish)
        val pairs = WordFormat.examples(entry)
        assertEquals(2, pairs.size)
        assertEquals("Fame can be ephemeral.", pairs[0].en)
        assertEquals("Sosyal medyadaki akımlar çoğu zaman kısa ömürlüdür.", pairs[1].tr)
    }

    @Test
    fun parseResultFallsBackToLegacySingleExample() {
        val legacy = """
            {
              "word": "resilient",
              "turkish": "dayanıklı",
              "exampleEn": "She stayed resilient.",
              "exampleTr": "Dayanıklı kaldı.",
              "level": "B2"
            }
        """.trimIndent()
        val entry = GeminiTranslator.parseResult(legacy, "resilient")
        assertFalse(entry.exampleEn.isBlank())
        assertEquals(1, WordFormat.examples(entry).size)
    }

    @Test
    fun parseSentenceResultExtractsTranslationAndKeyWords() {
        val raw = """
            ```json
            {
              "translation": "Baskı altında oldukça dayanıklı kaldı.",
              "keyWords": [
                { "word": "resilient", "turkish": "dayanıklı" },
                { "word": "pressure", "turkish": "baskı" }
              ]
            }
            ```
        """.trimIndent()
        val parsed = GeminiTranslator.parseSentenceResult(raw, "She stayed quite resilient under pressure.")
        assertEquals("Baskı altında oldukça dayanıklı kaldı.", parsed.translation)
        assertEquals(2, parsed.keyWords.size)
        assertEquals("resilient", parsed.keyWords[0].word)
        assertEquals("dayanıklı", parsed.keyWords[0].turkish)
    }

    @Test
    fun buildPromptSwitchesRulesWhenLockWordIsTrue() {
        val locked = GeminiTranslator.buildPrompt("bin", "", lockWord = true)
        assertTrue(locked.contains("English dictionary entry"))
        assertTrue(locked.contains("Return it unchanged in \"word\""))
        assertFalse(locked.contains("If the text is Turkish"))

        val unlocked = GeminiTranslator.buildPrompt("kalem", "", lockWord = false)
        assertTrue(unlocked.contains("If the text is Turkish"))
    }

    @Test
    fun parseSentenceResultPreservesWasTruncatedFlag() {
        val raw = """{ "translation": "Merhaba dünya.", "keyWords": [] }"""
        val parsed = GeminiTranslator.parseSentenceResult(raw, "Hello world", wasTruncated = true)
        assertTrue(parsed.wasTruncated)
    }
}
