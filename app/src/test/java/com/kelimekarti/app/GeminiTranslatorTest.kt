package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTranslatorTest {

    @Test
    fun defaultModelUsesCurrentFreeTierModel() {
        assertEquals("gemini-3.5-flash-lite", Prefs.DEFAULT_MODEL)
        assertTrue(Prefs.SUGGESTED_MODELS.contains("gemini-3.5-flash-lite"))
        assertTrue(Prefs.FALLBACK_MODELS.size >= 2)
    }

    @Test
    fun sanitizeInputStripsPunctuationAndCollapsesSpaces() {
        assertEquals("hello world", GeminiTranslator.sanitizeInput("  \"hello   \n world!\"... "))
        assertEquals("give up", GeminiTranslator.sanitizeInput("(give up?)"))
        assertEquals("resilient", GeminiTranslator.sanitizeInput("«resilient»"))
    }

    @Test
    fun sanitizeInputTruncatesOnWordBoundaryAt120Chars() {
        val longText = List(25) { "vocabulary" }.joinToString(" ")
        val result = GeminiTranslator.sanitizeInput(longText)
        assertTrue(result.length <= 120)
        assertFalse(result.endsWith("vocabul"))
        assertTrue(result.split(" ").all { it == "vocabulary" })
    }

    @Test
    fun sanitizeModelStripsPrefixAndUnsafeChars() {
        assertEquals("gemini-3.5-flash-lite", GeminiTranslator.sanitizeModel("models/gemini-3.5-flash-lite"))
        val cleaned = GeminiTranslator.sanitizeModel("gemini-3.6-flash?key=bad")
        assertFalse(cleaned.contains("?"))
        assertFalse(cleaned.contains("="))
        assertFalse(cleaned.contains("/"))
        assertEquals("gemini-3.6-flashkeybad", cleaned)
        assertEquals(Prefs.DEFAULT_MODEL, GeminiTranslator.sanitizeModel("   "))
    }

    @Test
    fun stripThoughtTagsRemovesReasoningBlocks() {
        val raw = "<thought>internal reasoning\nline2</thought>{\"word\":\"hello\"}"
        assertEquals("{\"word\":\"hello\"}", GeminiTranslator.stripThoughtTags(raw))
        val alt = "<|thought|>thinking<|/thought|>  {\"turkish\":\"merhaba\"} "
        assertEquals("{\"turkish\":\"merhaba\"}", GeminiTranslator.stripThoughtTags(alt))
    }
}
