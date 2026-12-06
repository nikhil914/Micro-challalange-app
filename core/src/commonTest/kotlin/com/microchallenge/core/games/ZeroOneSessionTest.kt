package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.ZeroOneSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZeroOneSessionTest {
    @Test fun answersFollowTheRules() {
        for (d in 1..10) for (seed in 0L..3L) {
            val s = ZeroOneSession(d, Random(seed), FakeClock())
            val n = s.size
            for (i in 0 until n) {
                assertEquals(n / 2, (0 until n).count { s.solutionAt(i * n + it) == ZeroOneSession.SUN })
                assertEquals(n / 2, (0 until n).count { s.solutionAt(it * n + i) == ZeroOneSession.SUN })
                for (j in 0..n - 3) {
                    assertFalse((0..2).map { s.solutionAt(i * n + j + it) }.toSet().size == 1)
                    assertFalse((0..2).map { s.solutionAt((j + it) * n + i) }.toSet().size == 1)
                }
            }
        }
    }

    @Test fun tappingInTheAnswerSolvesAtPar() {
        val s = ZeroOneSession(6, Random(4), FakeClock())
        for (cell in 0 until s.cellCount) if (!s.isGiven(cell)) repeat(s.solutionAt(cell)) { s.tap(cell) }
        assertTrue(s.solved)
        assertEquals(s.par, s.moves)
    }

    @Test fun hintsFinishIt() {
        val s = ZeroOneSession(2, Random(1), FakeClock())
        while (!s.solved) assertTrue(s.hint())
        assertTrue(s.finish().score > 0)
    }
}
