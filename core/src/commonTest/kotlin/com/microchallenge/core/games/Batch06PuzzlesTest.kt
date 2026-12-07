package com.microchallenge.core.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.challenges.games.CampSiteSession
import com.microchallenge.core.challenges.games.FairSplitSession
import com.microchallenge.core.challenges.games.FenceLoopSession
import com.microchallenge.core.challenges.games.IceSlideSession
import com.microchallenge.core.challenges.games.KnightTrailSession
import com.microchallenge.core.challenges.games.LampLightSession
import com.microchallenge.core.challenges.games.MarkPuzzleSession
import com.microchallenge.core.challenges.games.PegHopSession
import com.microchallenge.core.challenges.games.SeaIslesSession
import com.microchallenge.core.challenges.games.ShadeOutSession
import com.microchallenge.core.challenges.games.ShapeFitSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Batch06PuzzlesTest {

    private fun hintsSolveInPar(make: (Int, Random) -> PuzzleSession) {
        for (d in 1..10) for (seed in 0L..1L) {
            val s = make(d, Random(seed * 31 + d))
            assertFalse(s.solved, "d=$d seed=$seed starts solved")
            assertTrue(s.par >= 1, "d=$d seed=$seed par ${s.par}")
            var steps = 0
            while (!s.solved && steps < 500) { assertTrue(s.hint(), "d=$d seed=$seed step $steps"); steps++ }
            assertTrue(s.solved, "d=$d seed=$seed")
            assertEquals(s.par, steps, "${s.type} d=$d seed=$seed")
            assertTrue(s.finish().score > 0)
        }
    }

    @Test fun lampLight() = hintsSolveInPar { d, r -> LampLightSession(d, r, FakeClock()) }
    @Test fun campSite() = hintsSolveInPar { d, r -> CampSiteSession(d, r, FakeClock()) }
    @Test fun fenceLoop() = hintsSolveInPar { d, r -> FenceLoopSession(d, r, FakeClock()) }
    @Test fun knightTrail() = hintsSolveInPar { d, r -> KnightTrailSession(d, r, FakeClock()) }
    @Test fun pegHop() = hintsSolveInPar { d, r -> PegHopSession(d, r, FakeClock()) }
    @Test fun shapeFit() = hintsSolveInPar { d, r -> ShapeFitSession(d, r, FakeClock()) }
    @Test fun seaAndIsles() = hintsSolveInPar { d, r -> SeaIslesSession(d, r, FakeClock()) }
    @Test fun shadeOut() = hintsSolveInPar { d, r -> ShadeOutSession(d, r, FakeClock()) }
    @Test fun iceSlide() = hintsSolveInPar { d, r -> IceSlideSession(d, r, FakeClock()) }
    @Test fun fairSplit() = hintsSolveInPar { d, r -> FairSplitSession(d, r, FakeClock()) }

    @Test fun markingTheAnswerByHandWins() {
        val made: List<MarkPuzzleSession> = listOf(
            LampLightSession(4, Random(1), FakeClock()), CampSiteSession(4, Random(2), FakeClock()),
            FenceLoopSession(4, Random(3), FakeClock()), SeaIslesSession(4, Random(4), FakeClock()),
            ShadeOutSession(4, Random(5), FakeClock()),
        )
        for (s in made) {
            for (c in 0 until s.cellCount) if (s.answerAt(c)) assertTrue(s.tap(c))
            assertTrue(s.solved, "${s.type}")
            assertEquals(s.par, s.moves)
        }
    }

    @Test fun knightStepsBackOnItsOwnSquare() {
        val s = KnightTrailSession(3, Random(7), FakeClock())
        val next = s.targets().first()
        assertTrue(s.tap(next))
        assertTrue(s.tap(next))
        assertEquals(1, s.trail.size)
        assertEquals(2, s.moves)
    }

    @Test fun pegJumpRemovesThePegBetween() {
        val s = PegHopSession(3, Random(8), FakeClock())
        val before = s.pegCount
        val jump = (0 until s.size * s.size).flatMap { s.jumpsFrom(it) }.first()
        assertTrue(s.tap(jump.from))
        assertTrue(s.tap(jump.to))
        assertEquals(before - 1, s.pegCount)
        assertTrue(s.undo())
        assertEquals(before, s.pegCount)
    }

    @Test fun shapeFitLiftsAPlacedPiece() {
        val s = ShapeFitSession(2, Random(9), FakeClock())
        assertTrue(s.hint())
        val cell = (0 until s.cellCount).first { s.pieceAt(it) >= 0 }
        assertTrue(s.tap(cell))
        assertEquals(-1, s.pieceAt(cell))
    }

    @Test fun iceSlideStopsAtRocksAndEdges() {
        val s = IceSlideSession(3, Random(10), FakeClock())
        val moved = (0..3).firstOrNull { s.slide(it) }
        assertTrue(moved != null)
        val end = s.position
        assertEquals(end, s.slidePath(end, moved!!).last())
    }

    @Test fun fairSplitAnchorsStay() {
        val s = FairSplitSession(5, Random(11), FakeClock())
        val a = (0 until s.cellCount).first { s.isAnchor(it) }
        assertFalse(s.paintCell(a))
    }
}
