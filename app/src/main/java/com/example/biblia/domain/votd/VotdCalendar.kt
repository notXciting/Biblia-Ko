package com.example.biblia.domain.votd

import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Calendar helpers for the daily verse. Uses [Calendar] instead of java.time
 * because the app supports API 24/25 without core library desugaring.
 */
object VotdCalendar {

    private const val DAY_MS = 86_400_000L

    /** Continuous local-date index (the same local date gives the same value everywhere). */
    fun dayIndex(
        nowMillis: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val local = Calendar.getInstance(zone).apply { timeInMillis = nowMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
            )
        }
        return utc.timeInMillis / DAY_MS
    }

    /** Local midnight for a [dayIndex] (for the page's date label). */
    fun dateForDayIndex(dayIndex: Long, zone: TimeZone = TimeZone.getDefault()): Date {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = dayIndex * DAY_MS
        }
        val local = Calendar.getInstance(zone).apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
            )
        }
        return local.time
    }

    /** Delay until the next [hour]:[minute] in [zone]; always positive. */
    fun nextDelayMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val target = Calendar.getInstance(zone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= nowMillis) target.add(Calendar.DAY_OF_MONTH, 1)
        return (target.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }
}
