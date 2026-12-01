package com.microchallenge.core.games

import com.microchallenge.core.challenges.ChallengeRegistry
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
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
            clock.mono = CHALLENGE_DURATION_MS
            val r = s.finish()
            assertTrue(r.score in 0..1000)
        }
    }
}
