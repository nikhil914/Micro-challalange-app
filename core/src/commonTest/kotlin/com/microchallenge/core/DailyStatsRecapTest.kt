package com.microchallenge.core

import com.microchallenge.core.engine.DailyStats
import com.microchallenge.core.engine.LocalDays
import com.microchallenge.core.engine.WeeklyRecap
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.store.InMemoryStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyStatsRecapTest {
    private val today = 20_830L

    @Test fun emptyStats() {
        val s = DailyStats.from(emptyMap(), today)
        assertEquals(0, s.played)
        assertEquals(listOf(0, 0, 0, 0), s.stars)
    }

    @Test fun statsAndStreaks() {
        val scores = mapOf(
            today - 10 to 100, today - 9 to 400, today - 8 to 700, today - 7 to 900, // 4-day run
            today - 2 to 650, today - 1 to 870, // current run (today still open)
        )
        val s = DailyStats.from(scores, today)
        assertEquals(6, s.played)
        assertEquals((100 + 400 + 700 + 900 + 650 + 870) / 6, s.average)
        assertEquals(listOf(1, 1, 2, 2), s.stars)
        assertEquals(2, s.currentStreak)
        assertEquals(4, s.bestStreak)
        assertEquals(3, DailyStats.from(scores + (today to 500), today).currentStreak)
        assertEquals(0, DailyStats.from(scores - (today - 1), today).currentStreak)
    }

    private val monday = WeeklyRecap.mondayOf(today)

    @Test fun mondayOfIsAMonday() {
        assertEquals(0, LocalDays.mondayIndex(monday))
        assertTrue(today - monday in 0..6)
    }

    @Test fun recapShowsLastWeekUntilDismissed() {
        val store = InMemoryStore()
        val w = WeeklyRecap(store)
        val lastMon = monday - 7
        w.onPlay(lastMon, ChallengeType.MATH_SPRINT, 500, previousBest = 0, xp = 50)
        w.onPlay(lastMon, ChallengeType.MATH_SPRINT, 880, previousBest = 500, xp = 90)
        w.onPlay(lastMon + 3, ChallengeType.REACTION_TAP, 700, previousBest = 900, xp = 70)
        // Nothing during the week itself.
        assertNull(w.recap(lastMon + 4))
        val r = assertNotNull(w.recap(monday))
        assertEquals(3, r.rounds)
        assertEquals(2, r.daysPlayed)
        assertEquals(ChallengeType.MATH_SPRINT, r.bestType)
        assertEquals(880, r.bestScore)
        assertEquals(1, r.newGolds)
        assertEquals(210, r.xp)
        assertTrue(r.shareText().startsWith("My MicroMind week: 3 rounds on 2 days, 1 new gold"))
        // A play this week rolls last week over and keeps the recap.
        w.onPlay(monday, ChallengeType.MATH_SPRINT, 100, previousBest = 880, xp = 10)
        assertEquals(3, assertNotNull(w.recap(monday + 1)).rounds)
        w.dismiss(monday + 1)
        assertNull(w.recap(monday + 2))
        // Gone the week after, too.
        assertNull(WeeklyRecap(InMemoryStore()).recap(monday))
    }

    @Test fun noRecapAfterAWeekAway() {
        val store = InMemoryStore()
        val w = WeeklyRecap(store)
        w.onPlay(monday - 14, ChallengeType.MATH_SPRINT, 500, 0, 50)
        assertNull(w.recap(monday))
    }
}
