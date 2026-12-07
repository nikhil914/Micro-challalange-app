package com.microchallenge.core

import com.microchallenge.core.engine.LocalDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class LocalDaysTest {
    @Test fun mondayIndex() {
        // 2026-12-07 is a Monday, 2026-12-13 a Sunday.
        assertEquals(0, LocalDays.mondayIndex(LocalDate(2026, 12, 7).toEpochDays()))
        assertEquals(6, LocalDays.mondayIndex(LocalDate(2026, 12, 13).toEpochDays()))
        assertEquals(3, LocalDays.mondayIndex(0)) // 1970-01-01 was a Thursday
    }

    @Test fun msUntilMidnightInUtcAndOffsetZones() {
        val now = Instant.parse("2026-12-01T21:30:00Z")
        assertEquals(150 * 60_000L, LocalDays.msUntilMidnight(now, TimeZone.UTC))
        // Tbilisi is UTC+4: local time is 01:30, so 22.5 hours remain.
        assertEquals((22 * 60 + 30) * 60_000L, LocalDays.msUntilMidnight(now, TimeZone.of("Asia/Tbilisi")))
    }

    @Test fun resetLabel() {
        assertEquals("Resets in 5h 12m", LocalDays.resetLabel((5 * 60 + 12) * 60_000L + 59_000))
        assertEquals("Resets in 12m", LocalDays.resetLabel(12 * 60_000L))
        assertEquals("Resets in 0m", LocalDays.resetLabel(-5))
    }

    @Test fun shortLabelNamesTheDay() {
        assertEquals("Mon 7 Dec", LocalDays.shortLabel(LocalDate(2026, 12, 7).toEpochDays()))
        assertEquals("Thu 1 Jan", LocalDays.shortLabel(0))
    }
}
