package com.snapword.app

import com.snapword.app.domain.SearchFold
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchFoldTest {

    @Test
    fun foldsTurkishCharactersAndDottedI() {
        assertEquals("istanbul", SearchFold.fold("İstanbul"))
        assertEquals("isik", SearchFold.fold("IŞIK"))
        assertEquals("isik", SearchFold.fold("ışık"))
        assertEquals("cicek", SearchFold.fold("ÇİÇEK"))
        assertEquals("ogrenmek", SearchFold.fold("ÖĞRENMEK"))
        assertEquals("ustun", SearchFold.fold("ÜSTÜN"))
        assertEquals("iz", SearchFold.fold("I\u0307z"))
    }

    @Test
    fun toFtsQuerySanitizesSpecialOperators() {
        assertEquals("resilient*", SearchFold.toFtsQuery("resilient"))
        assertEquals("gunes* isigi*", SearchFold.toFtsQuery("Güneş-ışığı!"))
        assertEquals("", SearchFold.toFtsQuery("   ---   "))
        assertEquals("give* up*", SearchFold.toFtsQuery("\"give\" (up)*"))
    }
}
