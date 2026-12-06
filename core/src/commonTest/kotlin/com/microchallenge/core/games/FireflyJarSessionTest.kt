package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.FireflyJarSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FireflyJarSessionTest {

    @Test
    fun leadingAFireflyIntoTheJarCounts() {
        val clock = FakeClock()
        val s = FireflyJarSession(1, Random(1), clock)
        val f = s.fireflies.first()
        var lx = f.x
        var ly = f.y
        repeat(400) {
            val tx = s.jarX
            val ty = FireflyJarSession.JAR_MOUTH_Y + 30f
            lx += (tx - lx).coerceIn(-5f, 5f)
            ly += (ty - ly).coerceIn(-5f, 5f)
            s.setLight(lx, ly)
            clock.advance(16)
            s.advance()
        }
        assertTrue(s.jarred >= 1, "jarred ${s.jarred}")
    }

    @Test
    fun wanderingFirefliesNeverFallInByThemselves() {
        val clock = FakeClock()
        val s = FireflyJarSession(10, Random(2), clock)
        clock.mono = s.type.durationMs
        val r = s.finish()
        assertEquals(0, s.jarred)
        assertEquals(0, r.score)
    }
}
