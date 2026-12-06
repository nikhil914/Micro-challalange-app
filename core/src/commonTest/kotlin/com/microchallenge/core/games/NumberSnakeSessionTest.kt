package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.NumberSnakeSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NumberSnakeSessionTest {
    @Test fun answerIsOneSnake() {
        for (d in 1..10) for (seed in 0L..3L) {
            val s = NumberSnakeSession(d, Random(seed), FakeClock())
            val at = IntArray(s.last + 1)
            for (c in 0 until s.cellCount) at[s.solutionAt(c)] = c
            for (k in 1 until s.last) assertTrue(s.adjacent(at[k], at[k + 1]))
            assertTrue(s.isGiven(at[1]) && s.isGiven(at[s.last]))
        }
    }

    @Test fun walkingTheSnakeSolvesAtPar() {
        val s = NumberSnakeSession(5, Random(3), FakeClock())
        val at = IntArray(s.last + 1)
        for (c in 0 until s.cellCount) at[s.solutionAt(c)] = c
        for (k in 2..s.last) {
            if (s.isGiven(at[k])) continue
            assertTrue(s.tap(at[k - 1]))
            assertEquals(k, s.nextNumber)
            assertTrue(s.tap(at[k]))
        }
        assertTrue(s.solved)
        assertEquals(s.par, s.moves)
    }

    @Test fun eraseAndHint() {
        val s = NumberSnakeSession(2, Random(8), FakeClock())
        val one = (0 until s.cellCount).first { s.valueAt(it) == 1 }
        s.tap(one)
        assertFalse(s.erase())
        while (!s.solved) assertTrue(s.hint())
        assertTrue(s.finish().score > 0)
    }
}
