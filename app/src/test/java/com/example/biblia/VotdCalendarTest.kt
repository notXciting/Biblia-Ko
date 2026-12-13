package com.example.biblia

import com.example.biblia.domain.votd.VotdCalendar
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VotdCalendarTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int, zone: TimeZone = utc): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis

    @Test
    fun sameLocalDateHasOneDayIndex() {
        val morning = VotdCalendar.dayIndex(millis(2026, Calendar.DECEMBER, 13, 0, 1), utc)
        val night = VotdCalendar.dayIndex(millis(2026, Calendar.DECEMBER, 13, 23, 59), utc)
        assertEquals(morning, night)
    }

    @Test
    fun consecutiveLocalDatesAdvanceByOne() {
        val first = VotdCalendar.dayIndex(millis(2026, Calendar.DECEMBER, 13, 12, 0), utc)
        val second = VotdCalendar.dayIndex(millis(2026, Calendar.DECEMBER, 14, 12, 0), utc)
        assertEquals(1L, second - first)
    }

    @Test
    fun dayIndexFollowsTheLocalDateAcrossTimeZones() {
        // 20:00 UTC is already the next day in Manila.
        val instant = millis(2026, Calendar.DECEMBER, 13, 20, 0)
        val utcIndex = VotdCalendar.dayIndex(instant, utc)
        val manilaIndex = VotdCalendar.dayIndex(instant, TimeZone.getTimeZone("Asia/Manila"))
        assertEquals(1L, manilaIndex - utcIndex)
    }

    @Test
    fun nextDelayTargetsTodayWhenTheTimeIsStillAhead() {
        val now = millis(2026, Calendar.DECEMBER, 13, 6, 0)
        assertEquals(60 * 60 * 1000L, VotdCalendar.nextDelayMillis(7, 0, now, utc))
    }

    @Test
    fun nextDelayTargetsTomorrowWhenTheTimeHasPassed() {
        val now = millis(2026, Calendar.DECEMBER, 13, 8, 0)
        assertEquals(23 * 60 * 60 * 1000L, VotdCalendar.nextDelayMillis(7, 0, now, utc))
    }

    @Test
    fun dateForDayIndexRoundTrips() {
        val day = VotdCalendar.dayIndex(millis(2026, Calendar.DECEMBER, 13, 12, 0), utc)
        val date = VotdCalendar.dateForDayIndex(day, utc)
        assertEquals(day, VotdCalendar.dayIndex(date.time, utc))
    }

    @Test
    fun nextDelayIsAlwaysPositiveAtTheExactTime() {
        val now = millis(2026, Calendar.DECEMBER, 13, 7, 0)
        assertTrue(VotdCalendar.nextDelayMillis(7, 0, now, utc) > 0)
    }
}
