package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.LanternDriftSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LanternDriftSessionTest {

    @Test
    fun gustPushesNearbyLanterns() {
        val clock = FakeClock()
        val s = LanternDriftSession(2, Random(1), clock)
        clock.advance(1_000)
        s.advance()
        val l = s.lanterns.first()
        val before = l.vx
        assertEquals(1, s.gust(l.x - 50f, l.y, 200f, 0f))
        assertTrue(l.vx > before + 100f)
        assertEquals(0, s.gust(l.x, l.y, 2f, 0f))
    }

    @Test
    fun lanternsRiseToSafetyWithoutBranches() {
        val clock = FakeClock()
        val s = LanternDriftSession(1, Random(2), clock)
        repeat(30 * 60) {
            s.branches.clear()
            clock.advance(17)
            s.advance()
        }
        assertTrue(s.saved > 3)
        assertEquals(0, s.burned)
        assertTrue(s.fxEvents.any { it.kind == LanternDriftSession.FX_SAVED })
    }

    @Test
    fun branchesBurnLanternsLeftAlone() {
        val clock = FakeClock()
        val s = LanternDriftSession(8, Random(3), clock)
        clock.mono = s.type.durationMs
        val r = s.finish()
        assertTrue(s.burned > 0)
        assertTrue(r.score in 0..1000)
    }
}
