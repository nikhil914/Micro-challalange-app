package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.BeamBounceSession
import com.microchallenge.core.challenges.games.GridlockExitSession
import com.microchallenge.core.challenges.games.IslandBridgesSession
import com.microchallenge.core.challenges.games.PixelCluesSession
import com.microchallenge.core.challenges.games.SumCagesSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Batch05PuzzlesTest {
    @Test fun pixelCluesSolveByFillingThePicture() {
        for (d in listOf(1, 5, 10)) {
            val s = PixelCluesSession(d, Random(d.toLong()), FakeClock())
            for (c in 0 until s.cellCount) if (s.isPicture(c)) s.tap(c)
            assertTrue(s.solved)
            assertEquals(s.par, s.moves)
            assertTrue((0 until s.size).all { s.isRowDone(it) && s.isColumnDone(it) })
        }
        assertEquals(listOf(2, 1), PixelCluesSession.runsOf(listOf(true, true, false, true)))
    }

    @Test fun islandBridgesHintsSolveAndNeedsAddUp() {
        for (d in 1..10) for (seed in 0L..1L) {
            val s = IslandBridgesSession(d, Random(seed), FakeClock())
            assertTrue(s.islands.size >= 3)
            while (!s.solved) assertTrue(s.hint(), "d=$d")
            for (i in s.islands.indices) assertEquals(s.need[i], s.degree(i))
        }
    }

    @Test fun islandBridgesTapsCycleBridges() {
        val s = IslandBridgesSession(2, Random(3), FakeClock())
        val l = s.links.first()
        s.tapIsland(l.a); s.tapIsland(l.b)
        assertEquals(1, s.bridgesOn(0))
        s.tapIsland(l.b); s.tapIsland(l.a)
        assertEquals(2, s.bridgesOn(0))
        assertEquals(2, s.moves)
    }

    @Test fun beamBounceHintsReachEveryTarget() {
        for (d in 1..10) {
            val s = BeamBounceSession(d, Random(d * 7L), FakeClock())
            assertTrue(s.litCount < s.targets.size)
            var steps = 0
            while (!s.solved) { assertTrue(s.hint()); steps++ }
            assertEquals(s.par, steps)
        }
    }

    @Test fun beamTurnsAtMirrors() {
        val s = BeamBounceSession(1, Random(1), FakeClock())
        val m = s.mirrors.first()
        s.tap(m)
        assertEquals(1, s.moves)
        assertFalse(s.tap((0 until s.size * s.size).first { it !in s.mirrors }))
    }

    @Test fun sumCagesAreUniqueAndSolvable() {
        for (d in 1..10) {
            val s = SumCagesSession(d, Random(d.toLong()), FakeClock())
            for (id in s.cageSums.indices) {
                assertEquals(s.cageSums[id], (0 until s.cellCount).filter { s.cageOf[it] == id }.sumOf { s.solutionAt(it) })
            }
            for (c in 0 until s.cellCount) if (!s.isGiven(c)) { s.select(c); s.enter(s.solutionAt(c)) }
            assertTrue(s.solved)
        }
    }

    @Test fun gridlockHintsExitInPar() {
        for (d in 1..10) for (seed in 0L..1L) {
            val s = GridlockExitSession(d, Random(seed + d), FakeClock())
            assertFalse(GridlockExitSession.isFree(s.blocks))
            var steps = 0
            while (!s.solved) { assertTrue(s.hint()); steps++ }
            assertEquals(s.par, steps, "d=$d seed=$seed")
        }
    }

    @Test fun gridlockSlidesClamp() {
        val s = GridlockExitSession(3, Random(2), FakeClock())
        val b = s.blocks.indices.first { s.slideRange(it).let { r -> r.first < 0 || r.last > 0 } }
        val r = s.slideRange(b)
        assertTrue(s.slide(b, if (r.last > 0) 99 else -99))
        assertEquals(1, s.moves)
    }
}
