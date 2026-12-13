package com.example.biblia.domain.votd

/**
 * Deterministic daily pick: the same calendar day always maps to the same
 * index, so the page, widget and notification agree without storing state.
 */
object VerseOfDaySelector {

    fun indexFor(dayIndex: Long, size: Int): Int {
        require(size > 0) { "size must be positive" }
        return Math.floorMod(dayIndex, size.toLong()).toInt()
    }
}
