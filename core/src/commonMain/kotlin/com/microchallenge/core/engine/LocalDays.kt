package com.microchallenge.core.engine

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock as TimeClock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Calendar days as epoch-day numbers (days since 1970-01-01 in the user's time zone),
 * the unit used for streaks, the daily challenge and play history.
 * Replaces java.time so it runs on every platform.
 */
@OptIn(ExperimentalTime::class)
object LocalDays {
    /** Today's epoch day in [zone]. */
    fun today(clock: TimeClock = TimeClock.System, zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        clock.todayIn(zone).toEpochDays()

    /** Day of the week for [epochDay], Monday = 0 .. Sunday = 6. */
    fun mondayIndex(epochDay: Long): Int = LocalDate.fromEpochDays(epochDay).dayOfWeek.isoDayNumber - 1

    /** "Fri 5 Dec" for [epochDay]. English only, like the rest of the app. */
    fun shortLabel(epochDay: Long): String {
        val d = LocalDate.fromEpochDays(epochDay)
        return "${WEEKDAYS[d.dayOfWeek.isoDayNumber - 1]} ${d.day} ${MONTHS[d.month.ordinal]}"
    }

    private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** Milliseconds from [now] until the next local midnight in [zone], when the daily challenge resets. */
    fun msUntilMidnight(now: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): Long {
        val tomorrow = now.toLocalDateTime(zone).date.plus(1, DateTimeUnit.DAY)
        return (tomorrow.atStartOfDayIn(zone) - now).inWholeMilliseconds
    }

    /** "Resets in 5h 12m", or "Resets in 12m" in the last hour. */
    fun resetLabel(msLeft: Long): String {
        val totalMinutes = msLeft.coerceAtLeast(0) / 60_000
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return if (h > 0) "Resets in ${h}h ${m}m" else "Resets in ${m}m"
    }
}
