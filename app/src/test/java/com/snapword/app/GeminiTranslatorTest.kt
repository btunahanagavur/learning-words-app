package com.snapword.app

import com.snapword.app.data.remote.GeminiTranslator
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
    fun parseResultExtractsMarkdownWrappedJson() {
        val wrapped = """
            ```json
            <thought>plan</thought>
            {
              "word": "ephemeral",
              "phonetic": "/ɪˈfɛm.ər.əl/",
              "partOfSpeech": "sıfat",
              "turkish": "geçici, kısa ömürlü",
              "exampleEn": "Fame can be ephemeral.",
              "exampleTr": "Şöhret geçici olabilir.",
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
        assertFalse(entry.exampleEn.isBlank())
    }
}
