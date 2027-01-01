package com.snapword.app.domain

/**
 * Pure helper for smooth checkbox drag-to-select / deselect across ordered list items
 * and edge auto-scrolling while dragging near the top or bottom of a viewport.
 */
object DragSelection {
    /**
     * Applies [targetSelected] to every item ID in the inclusive index range between
     * [anchorIndex] and [currentIndex], preserving [baseSelection] outside that range
     * so reversing drag direction cleanly restores swept rows.
     */
    fun applyRange(
        orderedIds: List<Long>,
        baseSelection: Set<Long>,
        anchorIndex: Int,
        currentIndex: Int,
        targetSelected: Boolean
    ): Set<Long> {
        if (orderedIds.isEmpty()) return baseSelection
        val start = minOf(anchorIndex, currentIndex).coerceIn(0, orderedIds.lastIndex)
        val end = maxOf(anchorIndex, currentIndex).coerceIn(0, orderedIds.lastIndex)
        val next = baseSelection.toMutableSet()
        for (i in start..end) {
            val id = orderedIds[i]
            if (targetSelected) next.add(id) else next.remove(id)
        }
        return next
    }

    /**
     * Computes vertical scroll step (px) when pointer [pointerY] is within [edgePx]
     * of the top or bottom of a viewport of height [viewportHeight].
     */
    fun autoScrollDeltaPx(
        pointerY: Float,
        viewportHeight: Float,
        edgePx: Float,
        maxStepPx: Float
    ): Float {
        if (viewportHeight <= 0f || edgePx <= 0f || maxStepPx <= 0f) return 0f
        return when {
            pointerY < edgePx -> {
                val factor = ((edgePx - pointerY) / edgePx).coerceIn(0f, 1f)
                -maxStepPx * factor
            }
            pointerY > viewportHeight - edgePx -> {
                val factor = ((pointerY - (viewportHeight - edgePx)) / edgePx).coerceIn(0f, 1f)
                maxStepPx * factor
            }
            else -> 0f
        }
    }
}
