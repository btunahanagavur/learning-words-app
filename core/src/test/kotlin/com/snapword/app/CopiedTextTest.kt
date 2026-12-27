package com.snapword.app

import com.snapword.app.domain.CopiedText
import com.snapword.app.domain.TextTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopiedTextTest {

    @Test
    fun cleanFixesPdfLineBreakHyphensSoftLinesAndLigatures() {
        assertEquals("resilient", CopiedText.clean("resil-\nient"))
        assertEquals("resilient", CopiedText.clean("resil-\r\nient"))
        assertEquals("resilient", CopiedText.clean("resil\u2010\nient"))
        assertEquals("efficient", CopiedText.clean("e\uFB03cient"))
        assertEquals("fluent", CopiedText.clean("\uFB02uent"))
        assertEquals("softword", CopiedText.clean("soft\u00AD word"))
        assertEquals("well-known", CopiedText.clean("well-known"))
        assertEquals("Pages 10- 12", CopiedText.clean("Pages 10-\n12"))
        assertEquals("Smith- Jones", CopiedText.clean("Smith-\nJones"))
    }

    @Test
    fun hyphenAlternativesMapsOnlyBrokenWordsInSelection() {
        assertEquals("wellknown", CopiedText.clean("well-\nknown"))
        val alts = CopiedText.hyphenAlternatives("This is a well-\nknown fact.")
        assertEquals(mapOf("wellknown" to "well-known"), alts)
        assertNull(alts["otherword"])
        assertTrue(CopiedText.hyphenAlternatives("well-known").isEmpty())
        assertTrue(CopiedText.hyphenAlternatives("Pages 10-\n12").isEmpty())
    }

    @Test
    fun softLineJoinPreservesFullPdfSentenceAndParagraphBreaks() {
        val pdfText = """
            Although the experiment was carefully designed, the results were
            inconclusive because the sample
            size was small.

            Next paragraph starts here.
        """.trimIndent()
        val cleaned = CopiedText.clean(pdfText)
        assertTrue(cleaned.contains("\n\nNext paragraph starts here."))
        assertEquals(
            "Although the experiment was carefully designed, the results were inconclusive because the sample size was small.",
            TextTokenizer.sentenceContaining(cleaned, "inconclusive")
        )
    }
}
