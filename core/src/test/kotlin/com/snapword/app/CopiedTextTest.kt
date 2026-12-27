package com.snapword.app

import com.snapword.app.domain.CopiedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CopiedTextTest {

    @Test
    fun cleanFixesPdfLineBreakHyphensAndLigatures() {
        assertEquals("resilient", CopiedText.clean("resil-\nient"))
        assertEquals("resilient", CopiedText.clean("resil-\r\nient"))
        assertEquals("resilient", CopiedText.clean("resil\u2010\nient"))
        assertEquals("efficient", CopiedText.clean("e\uFB03cient"))
        assertEquals("fluent", CopiedText.clean("\uFB02uent"))
        assertEquals("softword", CopiedText.clean("soft\u00AD word"))
        assertEquals("well-known", CopiedText.clean("well-known"))
        assertEquals("Pages 10-\n12", CopiedText.clean("Pages 10-\n12"))
    }

    @Test
    fun hyphenatedFallbackProducesWellKnownWhenWrappedAcrossLines() {
        assertEquals("wellknown", CopiedText.clean("well-\nknown"))
        assertEquals("well-known", CopiedText.hyphenatedFallback("well-\nknown"))
        assertNull(CopiedText.hyphenatedFallback("well-known"))
        assertNull(CopiedText.hyphenatedFallback("Pages 10-\n12"))
    }
}
