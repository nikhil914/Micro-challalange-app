package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.LighthouseSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LighthouseSessionTest {

    @Test
    fun tappingEmptyWaterIsWrong() {
        val clock = FakeClock()
        val s = LighthouseSession(3, Random(1), clock)
        assertFalse(s.tap(500f, 600f))
        assertEquals(1, s.wrongTaps)
    }

    @Test
    fun litShipsCanBeSignalledAndUnsignalledOnesAreMissed() {
        val clock = FakeClock()
        val s = LighthouseSession(3, Random(2), clock)
        var signalled = 0
        repeat(60 * 60) {
            clock.advance(16)
            s.advance()
            val lit = s.ships.firstOrNull { it.everLit && !it.spotted && it.x in 0f..1000f }
            if (lit != null && signalled < 3 && s.tap(lit.x, lit.y)) signalled++
        }
        assertEquals(3, s.spotted)
        assertTrue(s.missed > 0)
        assertTrue(s.ships.all { s.glowOf(it) in 0f..1f })
        val r = s.finish()
        assertTrue(r.score in 0..1000)
    }

    @Test
    fun beamSweepsBothWays() {
        val clock = FakeClock()
        val s = LighthouseSession(1, Random(3), clock)
        var minA = 0f
        var maxA = 0f
        repeat(600) {
            clock.advance(16)
            s.advance()
            minA = minOf(minA, s.beamAngle)
            maxA = maxOf(maxA, s.beamAngle)
        }
        assertTrue(minA < -1f && maxA > 1f)
    }
}
