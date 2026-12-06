package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.BoxSplitSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoxSplitSessionTest {
    @Test fun hintsTileTheBoard() {
        for (d in 1..10) for (seed in 0L..2L) {
            val s = BoxSplitSession(d, Random(seed), FakeClock())
            assertEquals(s.par, (0 until s.cellCount).count { s.clueAt(it) > 0 })
            while (!s.solved) assertTrue(s.hint())
            assertEquals(s.par, s.boxes.size)
            assertTrue(s.boxes.all { s.isValid(it) })
        }
    }

    @Test fun drawingReplacesOverlapsAndEraseRemoves() {
        val s = BoxSplitSession(4, Random(1), FakeClock())
        s.draw(0, 1)
        s.draw(1, s.size + 1)
        assertEquals(1, s.boxes.size)
        s.erase(1)
        assertNull(s.boxAt(1))
        assertEquals(3, s.moves)
    }
}
