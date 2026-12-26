package com.snapword.app

import com.snapword.app.data.remote.FreeTranslator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTranslatorTest {

    @Test
    fun looksTurkishDetectsDiacritics() {
        assertTrue(FreeTranslator.looksTurkish("güneş"))
        assertTrue(FreeTranslator.looksTurkish("ışık"))
        assertFalse(FreeTranslator.looksTurkish("resilient"))
    }

    @Test
    fun mapPartOfSpeechTranslatesLabels() {
        assertEquals("isim", FreeTranslator.mapPartOfSpeech("noun"))
        assertEquals("fiil", FreeTranslator.mapPartOfSpeech("Verb"))
        assertEquals("sıfat", FreeTranslator.mapPartOfSpeech("adjective"))
    }

    @Test
    fun parseMyMemoryFiltersWarningsAndDeduplicates() {
        val sample = """
            {
              "responseData": { "translatedText": "MYMEMORY WARNING: quota exceeded" },
              "matches": [
                { "segment": "book", "translation": "kitap", "quality": 85 },
                { "segment": "book", "translation": "Kitap", "quality": 70 },
                { "segment": "book", "translation": "rezervasyon yapmak", "quality": 65 },
                { "segment": "book", "translation": "bad match", "quality": 20 }
              ]
            }
        """.trimIndent()
        assertEquals("kitap, rezervasyon yapmak", FreeTranslator.parseMyMemoryJson(sample, "book"))
    }

    @Test
    fun parseMyMemoryFiltersEchoAndNormalizesCase() {
        val echoSample = """
            {
              "responseData": { "translatedText": "Intercontinental" },
              "matches": [
                { "segment": "intercontinental", "translation": "Kıtalar arası", "quality": 80 }
              ]
            }
        """.trimIndent()
        assertEquals("kıtalar arası", FreeTranslator.parseMyMemoryJson(echoSample, "intercontinental"))

        val capSample = """
            {
              "responseData": { "translatedText": "esnek" },
              "matches": [
                { "segment": "resilient", "translation": "Dayanıklı", "quality": 90 }
              ]
            }
        """.trimIndent()
        assertEquals("esnek, dayanıklı", FreeTranslator.parseMyMemoryJson(capSample, "resilient"))
    }

    @Test
    fun parseDictionaryJsonExtractsPhoneticExampleAndSynonyms() {
        val sample = """
            [
              {
                "word": "resilient",
                "phonetics": [{ "text": "" }, { "text": "/ɹɪˈzɪl.jənt/" }],
                "meanings": [
                  {
                    "partOfSpeech": "adjective",
                    "synonyms": ["strong", "tough"],
                    "antonyms": ["fragile"],
                    "definitions": [
                      { "definition": "able to recover quickly", "example": "She is remarkably resilient." }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()
        val info = FreeTranslator.parseDictionaryJson(sample, "fallback")
        assertEquals("resilient", info.word)
        assertEquals("/ɹɪˈzɪl.jənt/", info.phonetic)
        assertEquals("sıfat", info.partOfSpeech)
        assertEquals("She is remarkably resilient.", info.exampleEn)
        assertEquals("strong, tough", info.synonyms)
        assertEquals("fragile", info.antonyms)
    }
}
