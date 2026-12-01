package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.StopSignalSession
import com.microchallenge.core.challenges.games.StopTapOutcome
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class StopSignalSessionTest {

    @Test
    fun trialsAreWellFormed() {
        for (d in 1..10) {
            val s = StopSignalSession(d, Random(d.toLong()), FakeClock())
            assertTrue(s.trials.size >= 8)
            assertFalse(s.trials[0].isStop); assertFalse(s.trials[1].isStop)
            assertTrue(s.stopCount.toDouble() / s.trials.size in 0.15..0.35)
            s.trials.forEach {
                if (it.isStop) assertTrue(it.stopAtMs < it.hideMs)
                assertTrue(it.hideMs <= it.responseEndMs)
            }
            s.trials.zipWithNext().forEach { (a, b) -> assertEquals(a.responseEndMs, b.onsetMs) }
        }
        assertEquals(StopSignalSession(3, Random(5), FakeClock()).trials, StopSignalSession(3, Random(5), FakeClock()).trials)
    }

    @Test
    fun perfectRunBeatsTapEverything() {
        fun run(tapStops: Boolean): Int {
            val clock = FakeClock()
            val s = StopSignalSession(5, Random(2), clock)
            for (t in s.trials) {
                if (!t.isStop || tapStops) {
                    clock.mono = t.onsetMs + 280
                    val o = s.tap()
                    assertEquals(if (t.isStop) StopTapOutcome.FAILED_STOP else StopTapOutcome.HIT, o)
                }
            }
            clock.mono = CHALLENGE_DURATION_MS
            assertTrue(s.isComplete)
            return s.finish().score
        }
        val good = run(false)
        val bad = run(true)
        assertTrue(good > bad, "good=$good bad=$bad")
        assertTrue(good > 700)
    }

    @Test
    fun stopSignShowsAfterDelay() {
        val clock = FakeClock()
        val s = StopSignalSession(4, Random(6), clock)
        val stop = s.trials.first { it.isStop }
        clock.mono = stop.onsetMs + 10
        assertFalse(s.isStopShowing(s.visible()!!))
        clock.mono = stop.stopAtMs
        assertTrue(s.isStopShowing(s.visible()!!))
        clock.mono = stop.responseEndMs
        assertTrue(s.successfulStops >= 1)
    }

    @Test
    fun strayAndEmpty() {
        val clock = FakeClock()
        val s = StopSignalSession(1, Random(1), clock)
        assertEquals(StopTapOutcome.STRAY, s.tap())
        assertEquals(0, s.finish().score)
    }
}
