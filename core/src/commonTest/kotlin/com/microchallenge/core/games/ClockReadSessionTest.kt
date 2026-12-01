package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.ClockReadSession
import com.microchallenge.core.challenges.games.FaceTime
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class ClockReadSessionTest {

    @Test
    fun minutesFollowTheLevelStep() {
        val steps = mapOf(1 to 30, 3 to 15, 5 to 5)
        for ((d, step) in steps) {
            val s = ClockReadSession(d, Random(d.toLong()), FakeClock())
            repeat(40) {
                assertEquals(0, s.current.time.minute % step)
                s.answer(0)
            }
        }
        val hard = ClockReadSession(10, Random(4), FakeClock())
        assertFalse(hard.current.showNumbers)
        val anyOdd = (1..60).any { val m = hard.current.time.minute; hard.answer(0); m % 5 != 0 }
        assertTrue(anyOdd)
    }

    @Test
    fun choicesAreDistinctAndValid() {
        for (d in 1..10) {
            val s = ClockReadSession(d, Random(d * 11L), FakeClock())
            repeat(40) {
                val q = s.current
                assertEquals(4, q.choices.toSet().size)
                assertEquals(q.time, q.choices[q.answerIndex])
                s.answer(q.answerIndex)
            }
            assertEquals(40, s.correct)
        }
    }

    @Test
    fun faceTimeWraps() {
        assertEquals(FaceTime(12, 30), FaceTime.ofMinutes(30))
        assertEquals(FaceTime(11, 0), FaceTime.ofMinutes(-60))
        assertEquals("3:05", FaceTime(3, 5).label)
    }
}
