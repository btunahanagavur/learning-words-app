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

            // Stage 2 v4/v5 dictionary checks
            assertEquals("2027.1.1", meta.version)
            assertTrue("Expected >= 56000 entries, got ${meta.entryCount}", meta.entryCount >= 56_000)
            assertEquals("cat", dict.lookup("cats")?.word)
            assertFalse(dict.lookup("cats")!!.turkish.contains("Airborne", ignoreCase = true))
            assertEquals("eat", dict.lookup("ate")?.word)
            val mild = dict.lookup("mild")!!
            assertTrue(mild.turkish.contains("hafif"))
            assertFalse(mild.turkish.contains("Missile", ignoreCase = true))
            val gate = dict.lookup("gate")!!
            assertTrue(gate.turkish.contains("kapı"))
            assertFalse(gate.turkish.contains("Aviation", ignoreCase = true))
            assertTrue(dict.lookup("prey")!!.turkish.contains("av"))
            assertTrue(dict.lookup("compound")!!.turkish.contains("bileşik"))

            assertEquals("cell membrane", dict.lookup("cell membranes")?.word)
            assertEquals("amino acid", dict.lookup("amino acids")?.word)
            assertEquals("black hole", dict.lookup("black holes")?.word)
            assertEquals("cell", dict.lookup("cell's")?.word)
            assertEquals("sulfate", dict.lookup("sulphate")?.word)
            assertEquals("clothe", dict.lookup("clothed")?.word)
            assertEquals("gape", dict.lookup("gaping")?.word)

            val ev = dict.turkishCandidates("ev")
            assertEquals("home", ev.first().word)
            assertTrue(ev.any { it.word == "house" })
            assertEquals("run", dict.turkishCandidates("koşmak").first().word)
            assertEquals("run", dict.turkishCandidates("kosmak").first().word)

            // Stage 3 tr_links checks
            val panic = dict.lookup("panic")!!
            assertNotNull(panic.trLink)
            assertTrue(panic.trLink!!.isSame)
            assertEquals("panik", panic.trLink!!.lookalike)

            val receipt = dict.lookup("receipt")!!
            assertNotNull(receipt.trLink)
            assertTrue(receipt.trLink!!.isTrap)
            assertEquals("reçete", receipt.trLink!!.lookalike)
            assertEquals("prescription", receipt.trLink!!.useInstead)

            val receipts = dict.lookup("receipts")!!
            assertEquals("receipt", receipts.word)
            assertNotNull(receipts.trLink)
            assertTrue(receipts.trLink!!.isTrap)
            assertEquals("reçete", receipts.trLink!!.lookalike)
            assertEquals("prescription", dict.lookupTrLink("receipts")?.useInstead)

            // v5 curated duel_words checks
            assertTrue(dict.duelWords(1).size >= 40)
            assertTrue(dict.duelWords(2).size >= 40)
            assertTrue(dict.duelWords(3).size >= 40)
            com.snapword.app.domain.duel.DuelDifficulty.entries.forEach { assertEquals(40, dict.randomDuelWords(it, 40).size) }
            assertTrue(dict.lookup("commit")!!.turkish.startsWith("işlemek"))
            assertEquals("user", dict.turkishCandidates("kullanıcı").first().word)
        } finally {
            dict.close()
        }
    }

    @Test
    fun removesStaleDictionaryFilesWhenOpeningV5() = runBlocking {
        val dir = temp.newFolder("dict-stale")
        val staleV3 = java.io.File(dir, "snapword_dict_2026_12_v3.db")
        val staleV4 = java.io.File(dir, "snapword_dict_2026_12_v4.db")
        staleV3.writeText("old-v3-content")
        staleV4.writeText("old-v4-content")
        val dict = DesktopOfflineDictionary(dir)
        try {
            dict.warmUp()
            assertTrue(java.io.File(dir, "snapword_dict_2027_01_v6.db").exists())
            assertFalse("Stale v3 dictionary file must be deleted", staleV3.exists())
            assertFalse("Stale v4 dictionary file must be deleted", staleV4.exists())
        } finally {
            dict.close()
        }
    }
}
