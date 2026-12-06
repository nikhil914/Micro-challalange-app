package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.CrownRowsSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrownRowsSessionTest {
    @Test fun answerFollowsTheRules() {
        for (d in 1..10) for (seed in 0L..2L) {
            val s = CrownRowsSession(d, Random(seed), FakeClock())
            val crowns = (0 until s.cellCount).filter { s.isAnswer(it) }
            assertEquals(s.size, crowns.size)
            assertEquals(s.size, crowns.map { it % s.size }.toSet().size)
            assertEquals(s.size, crowns.map { s.zoneAt(it) }.toSet().size)
        }
    }

    @Test fun placingCrownsSolvesAtPar() {
        val s = CrownRowsSession(6, Random(5), FakeClock())
        val wrong = (0 until s.cellCount).first { !s.isAnswer(it) }
        repeat(3) { s.tap(wrong) } // dot, crown, empty: one crown move
        for (c in 0 until s.cellCount) if (s.isAnswer(c)) { s.tap(c); s.tap(c) }
        assertTrue(s.solved)
        assertEquals(s.par + 1, s.moves)
    }

    @Test fun conflictsAndHints() {
        val s = CrownRowsSession(1, Random(2), FakeClock())
        s.tap(0); s.tap(0)
        s.tap(1); s.tap(1)
        assertTrue(s.hasConflict(0))
        while (!s.solved) s.hint()
        assertTrue(s.finish().score > 0)
    }
}
