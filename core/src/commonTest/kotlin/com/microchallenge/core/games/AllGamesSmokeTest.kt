package com.microchallenge.core.games

import com.microchallenge.core.challenges.ChallengeRegistry
import com.microchallenge.core.challenges.UntimedPuzzle
import com.microchallenge.core.challenges.games.WeighInSession
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import com.microchallenge.core.model.LONG_CHALLENGE_DURATION_MS
import com.microchallenge.core.model.UNTIMED_CAP_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class AllGamesSmokeTest {

    @Test
    fun everyGameFinishesSafelyWithNoInput() {
        for (type in ChallengeType.entries) for (d in listOf(1, 5, 10)) {
            val clock = FakeClock()
            val s = ChallengeRegistry.create(type, d, Random(d.toLong()), clock)
            assertEquals(type, s.type)
            clock.mono = type.durationMs
            val r = s.finish()
            assertTrue(r.score in 0..1000)
            if (type.isUntimed) assertEquals(0, r.score, type.name)
        }
    }

    @Test
    fun everyGameHasAKnownRoundLength() {
        for (type in ChallengeType.entries) {
            assertEquals(type.timing.durationMs, type.durationMs, type.name)
            if (type.isUntimed) {
                assertEquals(UNTIMED_CAP_MS, type.durationMs, type.name)
                assertEquals(1.0, type.paceFactor, 1e-9)
                assertTrue(ChallengeRegistry.create(type, 1, Random(1), FakeClock()) is UntimedPuzzle, type.name)
            } else {
                assertEquals(CHALLENGE_DURATION_MS.toDouble() / type.durationMs, type.paceFactor, 1e-9)
            }
        }
        assertEquals(ChallengeType.entries.size, ChallengeType.timed.size + ChallengeType.untimed.size)
        assertEquals(30, ChallengeType.LIGHTS_OUT.durationSeconds)
        assertEquals(30, ChallengeType.BACKWARD_DIGITS.durationSeconds)
        assertEquals(10, ChallengeType.REACTION_TAP.durationSeconds)
        assertEquals(10, ChallengeType.MATH_SPRINT.durationSeconds)
    }

    @Test
    fun inputStillCountsAfterTenSecondsInALongRound() {
        val clock = FakeClock()
        val s = WeighInSession(1, Random(1), clock)
        clock.mono = CHALLENGE_DURATION_MS + 5_000
        assertTrue(s.choose(s.answer))
        clock.mono = LONG_CHALLENGE_DURATION_MS
        assertFalse(s.choose(s.answer))
        assertEquals(1, s.finish().correct)
    }
}
