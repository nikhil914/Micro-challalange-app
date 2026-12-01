package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.ArrowSwipeSession
import com.microchallenge.core.challenges.games.SwipeDir
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class ArrowSwipeSessionTest {

    @Test
    fun flipsAppearOnlyFromLevelThree() {
        val easy = ArrowSwipeSession(1, Random(1), FakeClock())
        repeat(50) { assertFalse(easy.current.reversed); easy.swipe(easy.current.arrow) }
        val hard = ArrowSwipeSession(10, Random(1), FakeClock())
        var flips = 0
        repeat(100) {
            val q = hard.current
            if (q.reversed) { flips++; assertEquals(q.arrow.opposite, q.expected) }
            assertTrue(hard.swipe(q.expected))
        }
        assertTrue(flips in 30..70, "flips=$flips")
        assertEquals(100, hard.correct)
    }

    @Test
    fun consecutiveArrowsLookDifferent() {
        val s = ArrowSwipeSession(6, Random(8), FakeClock())
        var prev = s.current
        repeat(50) {
            s.swipe(SwipeDir.UP)
            val q = s.current
            assertFalse(q.arrow == prev.arrow && q.reversed == prev.reversed)
            prev = q
        }
    }

    @Test
    fun wrongSwipeIsAMistake() {
        val s = ArrowSwipeSession(1, Random(2), FakeClock())
        assertFalse(s.swipe(s.current.expected.opposite))
        assertEquals(0, s.streak)
        assertEquals(1, s.finish().mistakes)
    }
}
