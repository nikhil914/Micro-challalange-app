package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.ShapeShifterSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShapeShifterSessionTest {

    @Test
    fun matchingShapeIsCaught() {
        val clock = FakeClock()
        val s = ShapeShifterSession(4, Random(1), clock)
        val first = s.throws.first()
        s.select(first.shape)
        clock.mono = first.landTick * 1000L / 60 + 20
        s.advance()
        assertEquals(ShapeShifterSession.State.CAUGHT, first.state)
        assertEquals(1, s.caught)
    }

    @Test
    fun wrongShapeBouncesOff() {
        val clock = FakeClock()
        val s = ShapeShifterSession(4, Random(1), clock)
        val first = s.throws.first()
        val other = ShapeShifterSession.Shape.entries.first { it != first.shape }
        s.select(other)
        clock.mono = first.landTick * 1000L / 60 + 20
        s.advance()
        assertEquals(ShapeShifterSession.State.BOUNCED, first.state)
        assertEquals(1, s.dropped)
        assertEquals(0, s.combo)
    }

    @Test
    fun everyLandingIsReachableAndArcsEndOnTheCatcher() {
        val s = ShapeShifterSession(10, Random(5), FakeClock())
        assertTrue(s.throws.size > 20)
        s.throws.zipWithNext().forEach { (a, b) -> assertTrue(b.landTick - a.landTick >= 30) }
        val t = s.throws.first()
        val flight = (t.landTick - t.launchTick) / 60f
        val endX = t.x0 + t.vx * flight
        assertTrue(kotlin.math.abs(endX - ShapeShifterSession.CATCH_X) < 30f)
    }

    @Test
    fun perfectPlayScoresWell() {
        val clock = FakeClock()
        val s = ShapeShifterSession(5, Random(9), clock)
        for (t in s.throws) {
            clock.mono = t.landTick * 1000L / 60 - 100
            s.select(t.shape)
        }
        clock.mono = s.type.durationMs
        val r = s.finish()
        assertEquals(s.throws.size, s.caught)
        assertTrue(r.performance > 0.9)
        assertTrue(r.score > 300)
    }
}
