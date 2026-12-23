package com.kelimekarti.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchFoldTest {

    @Test
    fun foldsTurkishCharactersAndDottedI() {
        assertEquals("istanbul", VocabDbHelper.foldForSearch("İstanbul"))
        assertEquals("isik", VocabDbHelper.foldForSearch("IŞIK"))
        assertEquals("isik", VocabDbHelper.foldForSearch("ışık"))
        assertEquals("cicek", VocabDbHelper.foldForSearch("ÇİÇEK"))
        assertEquals("ogrenmek", VocabDbHelper.foldForSearch("ÖĞRENMEK"))
        assertEquals("ustun", VocabDbHelper.foldForSearch("ÜSTÜN"))
        // Decomposed I + combining dot above
        assertEquals("iz", VocabDbHelper.foldForSearch("I\u0307z"))
    }
}
