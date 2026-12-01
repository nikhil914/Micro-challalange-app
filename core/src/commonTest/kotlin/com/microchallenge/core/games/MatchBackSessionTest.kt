package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.MatchBackSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class MatchBackSessionTest {

    @Test
    fun warmUpThenCorrectMatches() {
        for (d in listOf(1, 5, 9)) {
            val s = MatchBackSession(d, Random(d.toLong()), FakeClock())
            val seen = mutableListOf<Int>()
            var matches = 0
            repeat(s.back) {
                val q = s.current
                assertFalse(q.scored)
                assertEquals(listOf("Next"), q.options)
                seen += q.symbol
                assertTrue(s.answer(0))
            }
            assertEquals(0, s.correct)
            repeat(60) {
                val q = s.current
                assertTrue(q.scored)
                assertEquals(seen[seen.size - s.back] == q.symbol, q.isMatch)
                if (q.isMatch) matches++
                seen += q.symbol
                s.answer(q.answerIndex)
            }
            assertTrue(matches in 10..35, "d=$d matches=$matches")
            assertEquals(60, s.correct)
        }
    }

    @Test
    fun backGrowsWithLevel() {
        assertEquals(1, MatchBackSession(1, Random(1), FakeClock()).back)
        assertEquals(2, MatchBackSession(5, Random(1), FakeClock()).back)
        assertEquals(3, MatchBackSession(10, Random(1), FakeClock()).back)
    }

    @Test
    fun wrongAnswersCount() {
        val s = MatchBackSession(2, Random(3), FakeClock())
        s.answer(0)
        val q = s.current
        assertFalse(s.answer(1 - q.answerIndex))
        assertEquals(1, s.finish().mistakes)
    }
}
