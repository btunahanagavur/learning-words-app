package com.snapword.app

import com.snapword.app.data.repository.LookupSource
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.WordStatus
import com.snapword.app.i18n.EnglishStrings
import com.snapword.app.i18n.GermanStrings
import com.snapword.app.i18n.TurkishStrings
import com.snapword.app.i18n.UiMessage
import com.snapword.app.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nCatalogTest {

    @Test
    fun allLanguagesHaveNonBlankEnumLabelsAndMessages() {
        val catalogs = listOf(TurkishStrings, EnglishStrings, GermanStrings)
        for (s in catalogs) {
            WordStatus.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            FilterMode.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            SortMode.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            ThemeMode.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            AppLanguage.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            Srs.Grade.entries.forEach { assertTrue(s.label(it).isNotBlank()) }
            LookupSource.entries.forEach { assertTrue(s.badge(it).isNotBlank()) }
            UiMessage.entries.forEach { assertTrue(s.resolve(it).isNotBlank()) }
        }
    }

    @Test
    fun pluralFormattingWorksInTurkishEnglishAndGerman() {
        assertEquals("1 kelime", TurkishStrings.wordsCount.format(1))
        assertEquals("2 kelime", TurkishStrings.wordsCount.format(2))
        assertEquals("1 word", EnglishStrings.wordsCount.format(1))
        assertEquals("2 words", EnglishStrings.wordsCount.format(2))
        assertEquals("1 Wort", GermanStrings.wordsCount.format(1))
        assertEquals("2 Wörter", GermanStrings.wordsCount.format(2))
    }

    @Test
    fun translationsActuallyDifferAndSystemLocaleResolves() {
        assertNotEquals(TurkishStrings.tabSettings, EnglishStrings.tabSettings)
        assertNotEquals(EnglishStrings.tabSettings, GermanStrings.tabSettings)
        assertEquals(AppLanguage.DE, AppLanguage.resolve(AppLanguage.SYSTEM, "de-DE"))
        assertEquals(AppLanguage.TR, AppLanguage.resolve(AppLanguage.SYSTEM, "tr-TR"))
        assertEquals(AppLanguage.EN, AppLanguage.resolve(AppLanguage.SYSTEM, "en-US"))
        assertEquals(AppLanguage.EN, AppLanguage.resolve(AppLanguage.SYSTEM, "fr-FR"))
        assertEquals("AMOLED", EnglishStrings.label(ThemeMode.AMOLED))
        assertEquals("AMOLED", TurkishStrings.label(ThemeMode.AMOLED))
        assertEquals("AMOLED", GermanStrings.label(ThemeMode.AMOLED))
        assertEquals(GermanStrings, stringsFor(AppLanguage.DE))
        assertEquals(EnglishStrings, stringsFor(AppLanguage.EN))
        assertEquals(TurkishStrings, stringsFor(AppLanguage.TR))
    }
}
