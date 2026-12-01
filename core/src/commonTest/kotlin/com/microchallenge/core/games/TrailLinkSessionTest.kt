package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.TrailLinkSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class TrailLinkSessionTest {

    private fun cellOf(s: TrailLinkSession, label: String) = s.cells.indexOf(label)

    @Test
    fun orderAlternatesFromLevelFour() {
        assertEquals(listOf("1", "2", "3", "4", "5", "6"), TrailLinkSession(1, Random(1), FakeClock()).order)
        val alt = TrailLinkSession(4, Random(1), FakeClock()).order
        assertEquals(listOf("1", "A", "2", "B"), alt.take(4))
        assertEquals(14, TrailLinkSession(10, Random(1), FakeClock()).order.size)
        for (d in 1..10) {
            val s = TrailLinkSession(d, Random(d.toLong()), FakeClock())
            assertEquals(s.order.toSet(), s.cells.filterNotNull().toSet())
            assertEquals(s.columns * s.rows, s.cells.size)
        }
    }

    @Test
    fun completeRunScoresHigh() {
        val clock = FakeClock()
        val s = TrailLinkSession(5, Random(3), clock)
        for (label in s.order) {
            clock.advance(300)
            s.tap(cellOf(s, label))
        }
        assertTrue(s.isComplete)
        val r = s.finish()
        assertEquals(s.order.size, r.correct)
        assertTrue(r.score > 800, "score ${r.score}")
        assertTrue(r.performance > 0.8)
    }

    @Test
    fun wrongTapsAndEmptyCells() {
        val s = TrailLinkSession(4, Random(4), FakeClock())
        val empty = s.cells.indexOfFirst { it == null }
        assertEquals(TrailLinkSession.TapResult.IGNORED, s.tap(empty))
        assertEquals(TrailLinkSession.TapResult.WRONG, s.tap(cellOf(s, "A")))
        assertEquals(TrailLinkSession.TapResult.CORRECT, s.tap(cellOf(s, "1")))
        assertEquals(TrailLinkSession.TapResult.IGNORED, s.tap(cellOf(s, "1")))
        assertTrue(s.isDone(cellOf(s, "1")))
        assertEquals("A", s.next)
        val r = s.finish()
        assertEquals(1, r.correct); assertEquals(1, r.mistakes)
        assertEquals(0, TrailLinkSession(4, Random(4), FakeClock()).finish().score)
    }

    @Test
    fun noTapsAfterTime() {
        val clock = FakeClock()
        val s = TrailLinkSession(1, Random(1), clock)
        clock.mono = CHALLENGE_DURATION_MS
        assertEquals(TrailLinkSession.TapResult.IGNORED, s.tap(cellOf(s, "1")))
    }
}
