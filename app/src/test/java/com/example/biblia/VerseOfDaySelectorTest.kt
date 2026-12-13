package com.example.biblia

import com.example.biblia.domain.votd.VerseOfDaySelector
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseOfDaySelectorTest {

    @Test
    fun sameDayAlwaysGivesTheSameIndex() {
        assertEquals(
            VerseOfDaySelector.indexFor(20_261_213L, 486),
            VerseOfDaySelector.indexFor(20_261_213L, 486),
        )
    }

    @Test
    fun consecutiveDaysAdvanceByOne() {
        val size = 7
        val first = VerseOfDaySelector.indexFor(100L, size)
        val next = VerseOfDaySelector.indexFor(101L, size)
        assertEquals((first + 1) % size, next)
    }

    @Test
    fun indexWrapsAroundTheRotation() {
        assertEquals(0, VerseOfDaySelector.indexFor(7L, 7))
        assertEquals(1, VerseOfDaySelector.indexFor(8L, 7))
    }

    @Test
    fun singleEntryAlwaysZero() {
        assertEquals(0, VerseOfDaySelector.indexFor(123_456L, 1))
    }

    @Test
    fun negativeDaysStillMapInsideTheList() {
        val index = VerseOfDaySelector.indexFor(-1L, 5)
        assertEquals(4, index)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyRotationIsRejected() {
        VerseOfDaySelector.indexFor(1L, 0)
    }
}
