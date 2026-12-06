package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.JugPourSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JugPourSessionTest {
    @Test fun hintsSolveInExactlyPar() {
        for (d in 1..10) for (seed in 0L..4L) {
            val s = JugPourSession(d, Random(seed), FakeClock())
            assertEquals(if (d <= 5) 2 else 3, s.jugCount)
            assertTrue(s.par >= 1)
            var steps = 0
            while (!s.solved) { assertTrue(s.hint()); steps++ }
            assertEquals(s.par, steps, "d=$d seed=$seed")
        }
    }

    @Test fun pourRules() {
        val s = JugPourSession(1, Random(1), FakeClock())
        assertFalse(s.pour(0, 1))
        assertTrue(s.fill(0))
        assertFalse(s.fill(0))
        if (!s.solved) {
            assertTrue(s.pour(0, 1))
            assertEquals(s.capacities[0], s.amount(0) + s.amount(1))
        }
    }

    @Test fun noTapOnHardLevels() {
        val s = JugPourSession(8, Random(1), FakeClock())
        assertFalse(s.fill(1))
        assertFalse(s.empty(0))
        assertEquals(s.capacities[0], s.amount(0))
    }
}
