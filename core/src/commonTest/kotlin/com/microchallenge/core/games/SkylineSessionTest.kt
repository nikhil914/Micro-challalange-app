package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.SkylineSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SkylineSessionTest {
    @Test fun cluesMatchTheAnswerAndPinItDown() {
        for (d in 1..10) for (seed in 0L..3L) {
            val s = SkylineSession(d, Random(seed), FakeClock())
            val n = s.size
            val sol = IntArray(n * n) { s.solutionAt(it) }
            for (i in 0 until n) {
                if (s.top[i] > 0) assertEquals(s.top[i], SkylineSession.visible(IntArray(n) { sol[it * n + i] }))
                if (s.left[i] > 0) assertEquals(s.left[i], SkylineSession.visible(IntArray(n) { sol[i * n + it] }))
                if (s.right[i] > 0) assertEquals(s.right[i], SkylineSession.visible(IntArray(n) { sol[i * n + n - 1 - it] }))
            }
            assertEquals(1, s.countSolutions(BooleanArray(n * n) { s.isGiven(it) }, sol, 2))
        }
        assertEquals(3, SkylineSession.visible(intArrayOf(1, 3, 2, 4)))
    }

    @Test fun solvingWorks() {
        val s = SkylineSession(8, Random(2), FakeClock())
        for (cell in 0 until s.cellCount) if (!s.isGiven(cell)) { s.select(cell); s.enter(s.solutionAt(cell)) }
        assertTrue(s.solved)
        assertTrue(s.finish().score > 0)
    }
}
