package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.FishSchoolSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FishSchoolSessionTest {

    @Test
    fun schoolFollowsTheLure() {
        val clock = FakeClock()
        val s = FishSchoolSession(1, Random(1), clock)
        val (x0, y0) = s.schoolCenter()
        repeat(150) {
            s.setLure(850f, 300f)
            clock.advance(16)
        }
        s.advance()
        val (x1, y1) = s.schoolCenter()
        assertTrue(x1 > x0 + 100f, "x $x0 -> $x1")
        assertTrue(y1 < y0 - 100f, "y $y0 -> $y1")
    }

    @Test
    fun fishEatFoodTheyReach() {
        val clock = FakeClock()
        val s = FishSchoolSession(1, Random(2), clock)
        val f = s.fish.first()
        s.food.clear()
        s.food += FishSchoolSession.Food(f.x, f.y, 0f)
        clock.advance(17)
        s.advance()
        assertTrue(s.eaten >= 1)
    }

    @Test
    fun aFullRunStaysInRange() {
        for (d in listOf(1, 10)) {
            val clock = FakeClock()
            val s = FishSchoolSession(d, Random(d.toLong()), clock)
            clock.mono = s.type.durationMs
            val r = s.finish()
            assertTrue(r.score in 0..1000)
            assertTrue(s.fish.size <= FishSchoolSession.MAX_FISH)
        }
    }
}
