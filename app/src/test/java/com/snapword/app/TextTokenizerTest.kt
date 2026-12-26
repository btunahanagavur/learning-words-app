package com.snapword.app

import com.snapword.app.domain.TextTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextTokenizerTest {

    @Test
    fun extractsUniqueCleanTokensForWordPicker() {
        val msg = "Wait, this resilient team never gives up! Team resilient."
        assertTrue(TextTokenizer.shouldOfferWordPicker(msg))
        assertEquals(
            listOf("Wait", "this", "resilient", "team", "never", "gives", "up"),
            TextTokenizer.extractPickableWords(msg)
        )
    }

    @Test
    fun shortPhraseDoesNotTriggerWordPicker() {
        assertFalse(TextTokenizer.shouldOfferWordPicker("give up"))
        assertFalse(TextTokenizer.shouldOfferWordPicker("resilient"))
    }

    @Test
    fun filtersOutNoiseFromClipboardSuggestions() {
        assertTrue(TextTokenizer.isUsefulClipboardText("resilient"))
        assertTrue(TextTokenizer.isUsefulClipboardText("I will handle the consequences tomorrow."))
        assertFalse(TextTokenizer.isUsefulClipboardText("https://example.com/some/page"))
        assertFalse(TextTokenizer.isUsefulClipboardText("user@example.com"))
        assertFalse(TextTokenizer.isUsefulClipboardText("TR120006200012345678901234"))
        assertFalse(TextTokenizer.isUsefulClipboardText("123456"))
        assertFalse(TextTokenizer.isUsefulClipboardText("a"))
        assertFalse(TextTokenizer.isUsefulClipboardText("   "))
    }

    @Test
    fun stripsUrlsAndNormalizesCurlyApostrophes() {
        val msg = "I don’t think https://example.com/path?a=1 is right, check www.test.org or hi@test.com"
        val tokens = TextTokenizer.extractPickableWords(msg)
        assertTrue(tokens.contains("don't"))
        assertFalse(tokens.any { it.equals("https", ignoreCase = true) })
        assertFalse(tokens.any { it.equals("www", ignoreCase = true) })
        assertFalse(tokens.any { it.equals("com", ignoreCase = true) })
        assertFalse(tokens.any { it.equals("org", ignoreCase = true) })
        assertFalse(tokens.any { it.equals("hi", ignoreCase = true) })
    }

    @Test
    fun sentenceContainingExtractsSingleMaskedSentence() {
        val msg = "Private intro with +90 555 123 4567 and secret@mail.com. " +
            "This resilient team checked https://secret.example/abc before shipping! " +
            "Follow up tomorrow."
        val ctx = TextTokenizer.sentenceContaining(msg, "resilient")
        assertTrue(ctx.contains("resilient"))
        assertFalse("Must exclude unrelated first sentence", ctx.contains("Private intro"))
        assertFalse("Must exclude unrelated third sentence", ctx.contains("Follow up"))
        assertFalse("Must mask URLs", ctx.contains("secret.example"))
        assertTrue(ctx.contains("[…]"))

        assertEquals("", TextTokenizer.sentenceContaining(msg, "nonexistent"))
    }
}
