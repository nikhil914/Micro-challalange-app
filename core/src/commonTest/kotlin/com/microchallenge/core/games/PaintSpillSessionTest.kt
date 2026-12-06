package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.PaintSpillSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaintSpillSessionTest {
    @Test fun hintsFloodTheBoardAtPar() {
        for (d in listOf(1, 5, 10)) {
            val s = PaintSpillSession(d, Random(d.toLong()), FakeClock())
            var steps = 0
            while (!s.solved) { assertTrue(s.hint()); steps++ }
            assertEquals(s.par, steps)
            assertEquals(s.cellCount, s.patchSize)
        }
    }

    @Test fun spillGrowsThePatch() {
        val s = PaintSpillSession(3, Random(2), FakeClock())
        assertFalse(s.spill(s.current))
        val before = s.patchSize
        s.spill((s.current + 1) % s.colorCount)
        assertTrue(s.patchSize >= before)
        assertEquals(1, s.moves)
    }
}
