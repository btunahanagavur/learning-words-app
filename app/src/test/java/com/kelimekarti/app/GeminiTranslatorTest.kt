package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTranslatorTest {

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
        assertEquals("gemini-2.5-flash", GeminiTranslator.sanitizeModel("models/gemini-2.5-flash"))
        val cleaned = GeminiTranslator.sanitizeModel("gemini-2.5-pro?key=bad")
        assertFalse(cleaned.contains("?"))
        assertFalse(cleaned.contains("="))
        assertFalse(cleaned.contains("/"))
        assertEquals("gemini-2.5-prokeybad", cleaned)
        assertEquals(Prefs.DEFAULT_MODEL, GeminiTranslator.sanitizeModel("   "))
    }
}
