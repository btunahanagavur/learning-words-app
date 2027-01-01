package com.snapword.app

import com.snapword.app.domain.DragSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DragSelectionTest {
    private val ids = listOf(10L, 20L, 30L, 40L, 50L, 60L)

    @Test
    fun dragDownFromUncheckedSelectsRange() {
        val result = DragSelection.applyRange(
            orderedIds = ids,
            baseSelection = emptySet(),
            anchorIndex = 0,
            currentIndex = 4,
            targetSelected = true
        )
        assertEquals(setOf(10L, 20L, 30L, 40L, 50L), result)
    }

    @Test
    fun reversingUpMidDragRestoresSweptRows() {
        val down = DragSelection.applyRange(ids, emptySet(), anchorIndex = 0, currentIndex = 4, targetSelected = true)
        assertEquals(setOf(10L, 20L, 30L, 40L, 50L), down)

        val reversed = DragSelection.applyRange(ids, emptySet(), anchorIndex = 0, currentIndex = 2, targetSelected = true)
        assertEquals(setOf(10L, 20L, 30L), reversed)
    }

    @Test
    fun dragUpFromCheckedUnselectsRangeAndPreservesOutside() {
        val base = setOf(10L, 20L, 30L, 40L, 50L, 60L)
        val result = DragSelection.applyRange(
            orderedIds = ids,
            baseSelection = base,
            anchorIndex = 4,
            currentIndex = 1,
            targetSelected = false
        )
        assertEquals(setOf(10L, 60L), result)
    }

    @Test
    fun singleRowToggleWorksForBothDirections() {
        assertEquals(setOf(20L, 40L), DragSelection.applyRange(ids, setOf(40L), 1, 1, targetSelected = true))
        assertEquals(emptySet(), DragSelection.applyRange(ids, setOf(40L), 3, 3, targetSelected = false))
    }

    @Test
    fun autoScrollDeltaRespondsNearTopAndBottomEdges() {
        assertTrue(DragSelection.autoScrollDeltaPx(pointerY = 10f, viewportHeight = 400f, edgePx = 40f, maxStepPx = 20f) < 0f)
        assertEquals(0f, DragSelection.autoScrollDeltaPx(pointerY = 200f, viewportHeight = 400f, edgePx = 40f, maxStepPx = 20f))
        assertTrue(DragSelection.autoScrollDeltaPx(pointerY = 390f, viewportHeight = 400f, edgePx = 40f, maxStepPx = 20f) > 0f)
    }
}
