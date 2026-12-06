package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.SnowballSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SnowballSessionTest {

    @Test
    fun ballGrowsAndSpeedsUpAndTurnsSlower() {
        val clock = FakeClock()
        val s = SnowballSession(1, Random(1), clock)
        val speed0 = s.speed
        val turn0 = s.turnSpeed
        s.things.clear()
        repeat(240) {
            s.things.clear()
            clock.advance(17)
            s.advance()
        }
        assertTrue(s.radius > SnowballSession.MIN_R + 5f)
        assertTrue(s.speed > speed0)
        assertTrue(s.turnSpeed < turn0)
        assertTrue(s.points > 0.0)
    }

    @Test
    fun crashingKnocksSnowOff() {
        val clock = FakeClock()
        val s = SnowballSession(1, Random(2), clock)
        repeat(300) { s.things.clear(); clock.advance(17); s.advance() }
        val r0 = s.radius
        s.things += SnowballSession.Thing(SnowballSession.Kind.TREE, s.ballX, SnowballSession.BALL_Y, 42f)
        clock.advance(17)
        s.advance()
        assertEquals(1, s.crashes)
        assertTrue(s.radius < r0 * 0.7f)
    }

    @Test
    fun steeringMovesTheBall() {
        val clock = FakeClock()
        val s = SnowballSession(1, Random(3), clock)
        repeat(60) { s.things.clear(); s.steer(900f); clock.advance(17) }
        s.advance()
        assertTrue(s.ballX > 700f)
    }
}
