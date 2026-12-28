package com.snapword.app

import com.snapword.app.data.local.DictHit
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordListSplitter
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

class PackTextParserTest {

    @Test
    fun mixedPlainLinesAndEqualsPreserveReadyMeaningOnlyForGate() {
        val raw = "resistor\ngate = geçit\ndiode"
        val parsed = PackTextParser.parse(raw)
        assertEquals(3, parsed.size)
        assertEquals(PackLine("resistor", ""), parsed[0])
        assertEquals(PackLine("gate", "geçit"), parsed[1])
        assertEquals(PackLine("diode", ""), parsed[2])
    }

    @Test
    fun equalsPreservesCommasInsideMeaning() {
        val parsed = PackTextParser.parse("run = koşmak, çalıştırmak")
        assertEquals(1, parsed.size)
        assertEquals("run", parsed[0].word)
        assertEquals("koşmak, çalıştırmak", parsed[0].meaning)
    }

    @Test
    fun commaListWithoutHeaderKeepsFullMeaningAfterFirstComma() {
        val parsed = PackTextParser.parse("gate, kapı, geçit\nbook, kitap, defter")
        assertEquals(2, parsed.size)
        assertEquals(PackLine("gate", "kapı, geçit"), parsed[0])
        assertEquals(PackLine("book", "kitap, defter"), parsed[1])
    }

    @Test
    fun semicolonColumnsDoNotSplitOnEqualsInsideExample() {
        val parsed = PackTextParser.parse("ohm;direnç birimi;V = I * R")
        assertEquals(1, parsed.size)
        assertEquals("ohm", parsed[0].word)
        assertEquals("direnç birimi", parsed[0].meaning)
        assertEquals("V = I * R", parsed[0].example)
    }

    @Test
    fun vocaboltCsvHeaderMapsColumnsByName() {
        val csv = BackupManager.exportCsv(
            listOf(
                WordEntry(
                    word = "capacitor",
                    turkish = "kondansatör, sığaç",
                    exampleEn = "Charge the capacitor.",
                    exampleTr = "Kondansatörü şarj et."
                )
            )
        )
        val parsed = PackTextParser.parse(csv)
        assertEquals(1, parsed.size)
        assertEquals("capacitor", parsed[0].word)
        assertEquals("kondansatör, sığaç", parsed[0].meaning)
        assertEquals("Charge the capacitor.", parsed[0].example)
        assertEquals("Kondansatörü şarj et.", parsed[0].exampleMeaning)
    }

    @Test
    fun wordListSplitterSuggestsForHorizontalListsAndSkipsPairs() {
        assertEquals(listOf("apple", "book", "pen", "water"), WordListSplitter.suggest("apple, book, pen, water"))
        assertEquals(listOf("apple", "book", "pen", "water"), WordListSplitter.suggest("apple book pen water"))
        assertNull(WordListSplitter.suggest("power supply"))
        assertNull(WordListSplitter.suggest("gate = geçit\ndiode = diyot"))
        assertNull(WordListSplitter.suggest("ohm;direnç;V = IR"))
        assertNull(WordListSplitter.suggest("\"quoted, value\", next"))
    }

    @Test
    fun decodePackBytesSupportsUtf8AndWindows1254FallbackAndSizeLimit() {
        val trText = "şeker = tatlı\nöğrenci = talebe\nçığlık = feryat"
        val utf8 = trText.encodeToByteArray()
        assertEquals(trText, PackTextParser.decodePackBytes(utf8))

        val cp1254 = encodeWindows1254(trText)
        assertEquals(trText, PackTextParser.decodePackBytes(cp1254))

        val oversized = ByteArray(PackTextParser.MAX_FILE_BYTES + 1)
        val threw = runCatching { PackTextParser.decodePackBytes(oversized) }.isFailure
        assertTrue(threw)
    }

    private fun encodeWindows1254(text: String): ByteArray = ByteArray(text.length) { i ->
        when (val ch = text[i]) {
            'ş' -> 0xFE.toByte()
            'ö' -> 0xF6.toByte()
            'ğ' -> 0xF0.toByte()
            'ç' -> 0xE7.toByte()
            'ı' -> 0xFD.toByte()
            else -> ch.code.toByte()
        }
    }

    @Test
    fun buildPreviewNeverOverwritesUserMeaningAndFlagsJoinedWord() {
        val lines = listOf(
            PackLine("resistor", "özel direnç"),
            PackLine("capacitor", ""),
            PackLine("RESISTOR", "tekrar"),
            PackLine("applebookpenwaterorangetable", "")
        )
        val preview = kotlinx.coroutines.runBlocking {
            PackTextParser.buildPreview(lines) { q ->
                when (q.lowercase()) {
                    "resistor" -> DictHit(word = "resistor", turkish = "sözlük direnç", pos = "isim")
                    "capacitor" -> DictHit(word = "capacitor", turkish = "kondansatör", exampleEn = "A capacitor stores charge.")
                    else -> null
                }
            }
        }
        assertEquals(3, preview.items.size)
        assertEquals(1, preview.duplicateCount)
        assertEquals(2, preview.readyCount)
        assertEquals(1, preview.missingCount)
        assertEquals("özel direnç", preview.items[0].meaning)
        assertEquals("kondansatör", preview.items[1].meaning)
        assertEquals("A capacitor stores charge.", preview.items[1].exampleSource)
        assertTrue(preview.items[2].suspectJoined)
        assertNotNull(preview.items.firstOrNull { it.wordKey == "capacitor" })
    }

    @Test
    fun twoHundredWordListMatchesAcrossTxtCsvAndExcelPaste() {
        val expected = (1..200).map { i ->
            PackLine("term$i", "anlam$i", "Example sentence $i.", "Örnek cümle $i.")
        }
        val txt = expected.joinToString("\n") { "${it.word}\t${it.meaning}\t${it.example}\t${it.exampleMeaning}" }
        val csv = "Word,Turkish,ExampleEN,ExampleTR\n" +
            expected.joinToString("\n") { "${it.word},${it.meaning},${it.example},${it.exampleMeaning}" }
        val excelPaste = "Kelime\tAnlam\tÖrnek\tÖrnek Anlamı\r\n" +
            expected.joinToString("\r\n") { "${it.word}\t${it.meaning}\t${it.example}\t${it.exampleMeaning}" }

        assertEquals(expected, PackTextParser.parse(txt))
        assertEquals(expected, PackTextParser.parse(csv))
        assertEquals(expected, PackTextParser.parse(excelPaste))
    }
}
