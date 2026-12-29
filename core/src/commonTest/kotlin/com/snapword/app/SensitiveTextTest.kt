package com.snapword.app

import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.csvCell
import com.snapword.app.domain.escapeHtml
import com.snapword.app.domain.unescapeCsvCell
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SensitiveTextTest {

    @Test
    fun detectsSensitivePatternsAndIgnoresNormalWords() {
        assertEquals(SensitiveText.Kind.CARD, SensitiveText.find("4111 1111 1111 1111"))
        assertEquals(SensitiveText.Kind.IBAN, SensitiveText.find("TR33 0006 1005 1978 6457 8413 26"))
        assertEquals(SensitiveText.Kind.NATIONAL_ID, SensitiveText.find("10000000146"))
        assertEquals(SensitiveText.Kind.EMAIL, SensitiveText.find("user@example.com"))
        assertEquals(SensitiveText.Kind.SECRET, SensitiveText.find("AIza" + "A".repeat(32)))
        assertEquals(SensitiveText.Kind.SECRET, SensitiveText.find("şifre: 123456"))
        assertEquals(SensitiveText.Kind.SECRET, SensitiveText.find("ŞİFRE: 123456"))
        assertEquals(SensitiveText.Kind.SECRET, SensitiveText.find("Passw0rd!"))
        assertEquals(SensitiveText.Kind.PHONE, SensitiveText.find("+90 532 123 45 67"))

        assertNull(SensitiveText.find("photosynthesis"))
        assertNull(SensitiveText.find("dayanıklı"))
        assertNull(SensitiveText.find("resilient systems adapt quickly"))
    }

    @Test
    fun redactsSecretsAndPersonalDataForLogs() {
        val fakeKey = "AIza" + "Xy1234567890abcdefghijklmnopqrst"
        val raw = """
            Failed call with $fakeKey
            -----BEGIN PRIVATE KEY-----
            MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBK
            -----END PRIVATE KEY-----
            şifre: gizli123
            ŞİFRE: GIZLI456
            email=alice@example.com
            iban TR33 0006 1005 1978 6457 8413 26
            card 4111 1111 1111 1111
        """.trimIndent()
        val out = SensitiveText.redactForLogs(raw)
        assertFalse(out.contains(fakeKey))
        assertFalse(out.contains("MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBK"))
        assertFalse(out.contains("gizli123"))
        assertFalse(out.contains("GIZLI456"))
        assertFalse(out.contains("alice@example.com"))
        assertFalse(out.contains("TR33 0006 1005 1978 6457 8413 26"))
        assertFalse(out.contains("4111 1111 1111 1111"))
        assertTrue(out.contains("[REDACTED]"))
    }

    @Test
    fun csvFormulaProtectionAndHtmlEscapeWork() {
        assertEquals("'=1+1", csvCell("=1+1"))
        assertEquals("'+SUM(A1)", csvCell("+SUM(A1)"))
        assertEquals("'-2", csvCell("-2"))
        assertEquals("'@cmd", csvCell("@cmd"))
        assertEquals("=1+1", unescapeCsvCell(csvCell("=1+1")))
        assertEquals("normal, \"text\"", unescapeCsvCell("normal, \"text\""))
        assertEquals("\"=1+1\"", "\"=1+1\"")
        assertEquals("&lt;b&gt;a &amp; b&lt;/b&gt;", escapeHtml("<b>a & b</b>"))
    }
}
