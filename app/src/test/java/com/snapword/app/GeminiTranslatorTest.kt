package com.snapword.app

import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.WordFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
