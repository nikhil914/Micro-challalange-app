package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.KnightSwapSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KnightSwapSessionTest {
    @Test fun hintsSwapInPar() {
        for (d in 1..10) for (seed in 0L..2L) {
            val s = KnightSwapSession(d, Random(seed), FakeClock())
            var steps = 0
            while (!s.solved) { assertTrue(s.hint(), "d=$d"); steps++ }
            assertEquals(s.par, steps, "d=$d seed=$seed")
        }
    }

    @Test fun onlyKnightMovesToEmptySquares() {
        val s = KnightSwapSession(3, Random(4), FakeClock())
        val knight = (0 until s.cellCount).first { s.pieceAt(it) == KnightSwapSession.LIGHT }
        assertTrue(s.tap(knight))
        val bad = (0 until s.cellCount).first {
            s.pieceAt(it) == KnightSwapSession.EMPTY && it !in KnightSwapSession.jumps(knight, s.columns, s.rows)
        }
        assertFalse(s.tap(bad))
        val good = s.targets.firstOrNull()
        if (good != null) {
            assertTrue(s.tap(good))
            assertEquals(KnightSwapSession.LIGHT, s.pieceAt(good))
            assertEquals(1, s.moves)
        }
    }
}
