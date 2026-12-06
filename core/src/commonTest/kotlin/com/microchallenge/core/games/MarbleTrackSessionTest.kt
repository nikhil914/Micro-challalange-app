package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.MarbleTrackSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MarbleTrackSessionTest {

    private fun allStraight(s: MarbleTrackSession) {
        for (i in s.pieces.indices) {
            s.pieces[i] = MarbleTrackSession.Piece.STRAIGHT
            s.rotations[i] = 0
        }
    }

    @Test
    fun trackOpeningsTurnWithThePiece() {
        val s = MarbleTrackSession(1, Random(1), FakeClock())
        val straight = MarbleTrackSession.Piece.STRAIGHT
        val curve = MarbleTrackSession.Piece.CURVE
        assertTrue(s.opens(straight, 0, 0) && s.opens(straight, 0, 2))
        assertFalse(s.opens(straight, 0, 1))
        assertTrue(s.opens(straight, 1, 1) && s.opens(straight, 1, 3))
        assertTrue(s.opens(curve, 0, 0) && s.opens(curve, 0, 1))
        assertTrue(s.opens(curve, 1, 1) && s.opens(curve, 1, 2))
        assertFalse(s.opens(curve, 1, 0))
    }

    @Test
    fun marbleBouncesAtTheEdgeAndCollectsGems() {
        val clock = FakeClock()
        val s = MarbleTrackSession(1, Random(2), clock)
        allStraight(s)
        s.gems.clear()
        s.gems += s.idx(s.col, 1)
        clock.advance(6_000)
        s.advance()
        assertEquals(MarbleTrackSession.COLS / 2, s.col)
        assertTrue(s.bounces >= 1)
        assertTrue(s.collected >= 1)
        assertTrue(s.rolled > 0f)
    }

    @Test
    fun tileUnderTheMarbleIsLocked() {
        val clock = FakeClock()
        val s = MarbleTrackSession(3, Random(3), clock)
        assertFalse(s.rotate(s.col, s.row))
        val c = (s.col + 1) % MarbleTrackSession.COLS
        val before = s.rotations[s.idx(c, s.row)]
        assertTrue(s.rotate(c, s.row))
        assertEquals((before + 1) % 4, s.rotations[s.idx(c, s.row)])
    }

    @Test
    fun marbleFollowsACurve() {
        val clock = FakeClock()
        val s = MarbleTrackSession(1, Random(4), clock)
        allStraight(s)
        // Tile above the start turns right: curve joining bottom and right.
        val above = s.idx(s.col, s.row - 1)
        s.pieces[above] = MarbleTrackSession.Piece.CURVE
        s.rotations[above] = 1
        val right = s.idx(s.col + 1, s.row - 1)
        s.rotations[right] = 1
        clock.advance(1_400)
        s.advance()
        assertEquals(s.row, MarbleTrackSession.ROWS / 2 - 1)
        assertTrue(s.col >= MarbleTrackSession.COLS / 2)
        val (x, y) = s.position()
        assertTrue(x in 0f..s.worldW && y in 0f..s.worldH)
    }
}
