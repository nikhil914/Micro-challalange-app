package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.HoopTossSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HoopTossSessionTest {

    @Test
    fun weakFlicksAreIgnored() {
        val s = HoopTossSession(1, Random(1), FakeClock())
        assertFalse(s.flick(0f, -100f))
        assertFalse(s.flick(0f, 500f))
        assertTrue(s.ready)
        assertTrue(s.flick(100f, -2000f))
        assertFalse(s.ready)
        assertFalse(s.flick(100f, -2000f))
        assertEquals(1, s.throwsMade)
    }

    @Test
    fun someFlickScoresABasket() {
        var found = false
        var vx = -1400f
        while (vx <= 1400f && !found) {
            for (vy in listOf(-2000f, -2300f, -2600f, -2900f)) {
                val clock = FakeClock()
                val s = HoopTossSession(1, Random(4), clock)
                s.flick(vx, vy)
                clock.advance(2_500)
                s.advance()
                if (s.baskets == 1) { found = true; break }
            }
            vx += 25f
        }
        assertTrue(found)
    }

    @Test
    fun ballComesBackAfterAMiss() {
        val clock = FakeClock()
        val s = HoopTossSession(1, Random(2), clock)
        s.flick(1400f, -600f)
        clock.advance(4_000)
        s.advance()
        assertTrue(s.ready)
        assertEquals(0, s.streak)
    }
}
