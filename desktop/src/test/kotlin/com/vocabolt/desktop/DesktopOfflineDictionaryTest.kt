package com.vocabolt.desktop

import com.snapword.app.domain.CopiedText
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DesktopOfflineDictionaryTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun extractsBundledDictionaryAndRunsEnglishTurkishAndHyphenFallbackLookups() = runBlocking {
        val dict = DesktopOfflineDictionary(temp.newFolder("dict"))
        try {
            dict.warmUp()
            val meta = dict.getMeta()
            assertTrue("Expected non-zero entries in dictionary, got ${meta.entryCount}", meta.entryCount > 10_000)

            val pen = dict.lookup("pen")
            assertNotNull(pen)
            assertEquals("pen", pen!!.word)
            assertFalse(pen.viaTurkish)

            val running = dict.lookup("running")
            assertNotNull(running)
            assertEquals("running", running!!.word)
            assertTrue(running.turkish.isNotBlank())

            val kalem = dict.turkishCandidates("kalem")
            assertTrue(kalem.size >= 2)
            assertEquals("pen", kalem.first().word)
            assertTrue(kalem.any { it.word == "pencil" })

            val yuz = dict.turkishCandidates("yüz")
            assertEquals("face", yuz.first().word)
            assertTrue(yuz.any { it.word == "hundred" })

            val cay = dict.turkishCandidates("çay")
            assertEquals("tea", cay.first().word)
            assertTrue(cay.any { it.word == "creek" })

            val rawWrapped = "well-\nbeing"
            val hit = dict.lookupWithHyphenFallback(
                cleanedQuery = CopiedText.clean(rawWrapped),
                hyphenatedFallback = CopiedText.hyphenatedFallback(rawWrapped)
            )
            assertNotNull("Expected hyphen fallback to resolve 'well-being'", hit)
            assertEquals("well-being", hit!!.word)
        } finally {
            dict.close()
        }
    }
}
