package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.GridFillSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GridFillSessionTest {
    @Test fun solutionIsAValidLatinSquareWithBoxesAndUnique() {
        for (d in 1..10) for (seed in 0L..3L) {
            val s = GridFillSession(d, Random(seed), FakeClock())
            val n = s.size
            for (i in 0 until n) {
                assertEquals((1..n).toSet(), (0 until n).map { s.solutionAt(i * n + it) }.toSet())
                assertEquals((1..n).toSet(), (0 until n).map { s.solutionAt(it * n + i) }.toSet())
            }
            for (b in 0 until n) assertEquals((1..n).toSet(), (0 until n * n).filter { s.boxOf(it) == b }.map { s.solutionAt(it) }.toSet())
            val puzzle = IntArray(n * n) { s.valueAt(it) }
            assertEquals(1, s.countSolutions(puzzle, 2))
            assertTrue(s.par > 0)
        }
    }

    @Test fun fillingTheAnswerSolvesItAtPar() {
        val s = GridFillSession(5, Random(7), FakeClock())
        for (cell in 0 until s.cellCount) if (!s.isGiven(cell)) { assertTrue(s.select(cell)); assertTrue(s.enter(s.solutionAt(cell))) }
        assertTrue(s.solved)
        assertEquals(s.par, s.moves)
        assertTrue(s.finish().score > 500)
    }

    @Test fun conflictsAndHints() {
        val s = GridFillSession(1, Random(3), FakeClock())
        val empty = (0 until s.cellCount).first { !s.isGiven(it) }
        val given = (0 until s.cellCount).first { s.isGiven(it) && it / s.size == empty / s.size }
        assertFalse(s.select(given))
        s.select(empty)
        s.enter(s.valueAt(given))
        assertTrue(s.hasConflict(empty))
        while (!s.solved) assertTrue(s.hint())
        assertEquals(s.par, s.hintsUsed)
        assertFalse(s.canHint)
    }
}
