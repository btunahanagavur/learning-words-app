package com.snapword.app

import com.snapword.app.domain.CopiedText
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.platform.lowercaseTr
import com.snapword.app.platform.toNfkc
import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformParityTest {

    @Test
    fun turkishLowercaseAndSearchFoldHandleDottedAndDotlessI() {
        assertEquals("istanbul", "İSTANBUL".lowercaseTr())
        assertEquals("ışık", "IŞIK".lowercaseTr())
        assertEquals("istanbul isik", SearchFold.fold("İSTANBUL IŞIK"))
        assertEquals("guc", SearchFold.fold("GÜÇ"))
        assertEquals("cicek", SearchFold.fold("ÇİÇEK"))
    }

    @Test
    fun nfkcNormalizesPdfLigatures() {
        assertEquals("fi", "ﬁ".toNfkc())
        assertEquals("fl", "ﬂ".toNfkc())
        assertEquals("efficient flow", CopiedText.clean("efﬁcient ﬂow"))
    }

    @Test
    fun windows1254DecodesTurkishBytesWhenNotValidUtf8() {
        // "direnç = ĞİİŞğışçöü" in Windows-1254
        val bytes = byteArrayOf(
            'd'.code.toByte(), 'i'.code.toByte(), 'r'.code.toByte(), 'e'.code.toByte(),
            'n'.code.toByte(), 0xE7.toByte(), ' '.code.toByte(), '='.code.toByte(), ' '.code.toByte(),
            0xD0.toByte(), 0xDD.toByte(), 0xDE.toByte(), 0xF0.toByte(), 0xFD.toByte(),
            0xFE.toByte(), 0xF6.toByte(), 0xFC.toByte()
        )
        assertEquals("direnç = ĞİŞğışöü", PackTextParser.decodePackBytes(bytes))
    }

    @Test
    fun srsYearIntervalFormatsWithoutJvmStringFormat() {
        assertEquals("1.0 yıl", Srs.formatInterval(365))
        assertEquals("1.5 yıl", Srs.formatInterval(548))
    }
}
