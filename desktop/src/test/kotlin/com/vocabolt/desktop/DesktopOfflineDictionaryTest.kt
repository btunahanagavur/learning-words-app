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
    fun extractsBundledDictionaryAndRunsEnglishTurkishHyphenAndSpellLookups() = runBlocking {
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
            val cleaned = CopiedText.clean(rawWrapped)
            val alts = CopiedText.hyphenAlternatives(rawWrapped)
            val hit = dict.lookupWithHyphenFallback(
                cleanedQuery = cleaned,
                hyphenatedFallback = alts[cleaned.lowercase()]
            )
            assertNotNull("Expected hyphen fallback to resolve 'well-being'", hit)
            assertEquals("well-being", hit!!.word)

            val quailtySuggestions = dict.spellSuggestions("quailty")
            assertTrue(
                "Expected 'quality' in suggestions for 'quailty', got ${quailtySuggestions.map { it.word }}",
                quailtySuggestions.any { it.word == "quality" }
            )
            val recieveSuggestions = dict.spellSuggestions("recieve")
            assertTrue(
                "Expected 'receive' in suggestions for 'recieve', got ${recieveSuggestions.map { it.word }}",
                recieveSuggestions.any { it.word == "receive" }
            )

            listOf("involve", "involves", "require", "provide", "although").forEach { probe ->
                val hitProbe = dict.lookup(probe)
                assertNotNull("Expected offline hit for '$probe'", hitProbe)
                assertTrue("Expected Turkish meaning for '$probe'", hitProbe!!.turkish.isNotBlank())
            }
        } finally {
            dict.close()
        }
    }
}
