package com.snapword.app

import com.snapword.app.domain.SpellSuggester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellSuggesterTest {

    @Test
    fun suggestsCloseMatchesForTyposAndRespectsDistanceBounds() {
        assertEquals(1, SpellSuggester.distance("quailty", "quality"))
        assertEquals(1, SpellSuggester.distance("recieve", "receive"))
        assertEquals(
            listOf("quality"),
            SpellSuggester.suggest("quailty", listOf("quality", "quantity", "quick", "quailty"))
        )
        assertEquals(
            listOf("receive", "relieve"),
            SpellSuggester.suggest("recieve", listOf("receive", "recipe", "relieve"))
        )
        assertEquals(
            listOf("environment"),
            SpellSuggester.suggest("enviroment", listOf("environment", "environmental", "enjoyment"))
        )
        // Words under 8 chars allow only distance 1
        assertTrue(SpellSuggester.suggest("qulaty", listOf("quality")).isEmpty())
        // Short queries (<3) return no suggestions
        assertTrue(SpellSuggester.suggest("ab", listOf("ac", "ad")).isEmpty())
    }
}
