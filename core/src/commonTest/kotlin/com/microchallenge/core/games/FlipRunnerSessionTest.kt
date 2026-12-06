package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.FlipRunnerSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FlipRunnerSessionTest {

    @Test
    fun flipOnlyFromASurface() {
        val clock = FakeClock()
        val s = FlipRunnerSession(1, Random(1), clock)
        assertTrue(s.flip())
        assertFalse(s.flip())
        clock.advance(800)
        s.advance()
        assertEquals(-1, s.gravity)
        assertTrue(s.grounded)
        assertEquals(FlipRunnerSession.CEIL_Y + FlipRunnerSession.RUNNER_HALF, s.runnerY)
    }

    @Test
    fun idleRunnerRunsOutOfLives() {
        val clock = FakeClock()
        val s = FlipRunnerSession(5, Random(2), clock)
        clock.mono = s.type.durationMs
        val r = s.finish()
        assertEquals(0, s.lives)
        assertTrue(s.isComplete)
        assertTrue(r.durationMs < s.type.durationMs)
    }

    @Test
    fun courseIsSeededAndGapsNeverFaceEachOther() {
        val a = FlipRunnerSession(4, Random(7), FakeClock())
        val b = FlipRunnerSession(4, Random(7), FakeClock())
        assertEquals(a.gaps.map { it.start }, b.gaps.map { it.start })
        for (g in a.gaps) {
            val mid = (g.start + g.end) / 2
            assertTrue(a.solid(!g.onCeiling, mid))
        }
    }

    @Test
    fun autopilotSurvivesLongerThanIdle() {
        fun run(auto: Boolean): Float {
            val clock = FakeClock()
            val s = FlipRunnerSession(3, Random(3), clock)
            repeat(60 * 60) {
                clock.advance(16)
                s.advance()
                if (auto && s.grounded) {
                    val onCeiling = s.gravity < 0
                    val ahead = s.distance + s.speed * 0.25f
                    val danger = !s.solid(onCeiling, ahead) ||
                        s.spikes.any { it.onCeiling == onCeiling && it.pos - s.distance in 0f..s.speed * 0.3f }
                    if (danger) s.flip()
                }
            }
            return s.distance
        }
        assertTrue(run(true) > run(false))
    }
}
