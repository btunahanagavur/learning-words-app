package com.snapword.app

import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordFormatTest {

    @Test
    fun examplesPairsMultipleLinesSafely() {
        val w = WordEntry(
            word = "resilient",
            turkish = "dayanıklı",
            exampleEn = "Children are resilient.\nThe team stayed resilient under pressure.",
            exampleTr = "Çocuklar dayanıklıdır.\nEkip baskı altında dayanıklı kaldı."
        )
        val pairs = WordFormat.examples(w)
        assertEquals(2, pairs.size)
        assertEquals("Children are resilient.", pairs[0].en)
        assertEquals("Çocuklar dayanıklıdır.", pairs[0].tr)
        assertEquals("The team stayed resilient under pressure.", pairs[1].en)
        assertEquals("Ekip baskı altında dayanıklı kaldı.", pairs[1].tr)
    }

    @Test
    fun examplesHandlesMissingTurkishOrEmptyExamples() {
        val empty = WordEntry(word = "soccer", turkish = "futbol")
        assertTrue(WordFormat.examples(empty).isEmpty())

        val enOnly = WordEntry(word = "book", turkish = "kitap", exampleEn = "Read a book.")
        val pairs = WordFormat.examples(enOnly)
        assertEquals(1, pairs.size)
        assertEquals("Read a book.", pairs[0].en)
        assertEquals("", pairs[0].tr)
    }
}
