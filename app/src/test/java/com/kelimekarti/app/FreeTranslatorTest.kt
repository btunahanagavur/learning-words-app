package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTranslatorTest {

    @Test
    fun looksTurkishDetectsTurkishLetters() {
        assertTrue(FreeTranslator.looksTurkish("güneş"))
        assertTrue(FreeTranslator.looksTurkish("İstanbul"))
        assertTrue(FreeTranslator.looksTurkish("çiçek"))
        assertTrue(FreeTranslator.looksTurkish("ağaç"))
        assertTrue(FreeTranslator.looksTurkish("ışık"))
        assertFalse(FreeTranslator.looksTurkish("ubiquitous"))
        assertFalse(FreeTranslator.looksTurkish("give up"))
    }

    @Test
    fun mapPartOfSpeechTranslatesCommonLabels() {
        assertEquals("isim", FreeTranslator.mapPartOfSpeech("noun"))
        assertEquals("fiil", FreeTranslator.mapPartOfSpeech("Verb"))
        assertEquals("sıfat", FreeTranslator.mapPartOfSpeech("adjective"))
        assertEquals("zarf", FreeTranslator.mapPartOfSpeech("adverb"))
        assertEquals("edat", FreeTranslator.mapPartOfSpeech("preposition"))
    }

    @Test
    fun parseDictionaryJsonExtractsPhoneticPosExampleSynAnt() {
        val json = """
            [
              {
                "word": "resilient",
                "phonetics": [
                  { "text": "" },
                  { "text": "/rɪˈzɪljənt/" }
                ],
                "meanings": [
                  {
                    "partOfSpeech": "adjective",
                    "synonyms": ["tough", "flexible"],
                    "antonyms": ["fragile"],
                    "definitions": [
                      {
                        "definition": "Able to recover quickly.",
                        "example": "She is remarkably resilient.",
                        "synonyms": ["hardy", "adaptable"],
                        "antonyms": ["weak"]
                      }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()

        val info = FreeTranslator.parseDictionaryJson(json, "resilient")
        assertEquals("resilient", info.word)
        assertEquals("/rɪˈzɪljənt/", info.phonetic)
        assertEquals("sıfat", info.partOfSpeech)
        assertEquals("She is remarkably resilient.", info.exampleEn)
        assertEquals("tough, flexible, hardy", info.synonyms)
        assertEquals("fragile, weak", info.antonyms)
    }

    @Test
    fun parseMyMemoryJsonCombinesPrimaryAndHighQualityMatches() {
        val json = """
            {
              "responseData": { "translatedText": "dirençli." },
              "matches": [
                { "segment": "resilient", "translation": "dirençli", "quality": 90 },
                { "segment": "resilient", "translation": "esnek", "quality": 74 },
                { "segment": "resilient", "translation": "dayanıklı", "quality": 65 },
                { "segment": "resilient", "translation": "düşük kalite", "quality": 20 },
                { "segment": "resilient", "translation": "resilient", "quality": 99 }
              ]
            }
        """.trimIndent()

        val result = FreeTranslator.parseMyMemoryJson(json, "resilient")
        assertEquals("dirençli, esnek, dayanıklı", result)
    }
}
