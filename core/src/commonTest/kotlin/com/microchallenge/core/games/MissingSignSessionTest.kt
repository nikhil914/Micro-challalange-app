package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.MathSign
import com.microchallenge.core.challenges.games.MissingSignSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class MissingSignSessionTest {

    @Test
    fun everyQuestionHasExactlyOneRightAnswer() {
        for (d in 1..10) {
            val s = MissingSignSession(d, Random(d * 7L), FakeClock())
            repeat(40) {
                val q = s.current
                assertEquals(q.result, MissingSignSession.evaluate(q.numbers, q.signs), "d=$d")
                val hits = q.choices.count { MissingSignSession.evaluate(q.numbers, it) == q.result }
                assertEquals(1, hits, "d=$d $q")
                assertEquals(q.signs, q.choices[q.answerIndex])
                assertTrue(q.result >= 0)
                s.answer(q.answerIndex)
            }
        }
    }

    @Test
    fun difficultyShapesTheSigns() {
        val easy = MissingSignSession(1, Random(3), FakeClock())
        val easySigns = (1..60).flatMap { val q = easy.current; easy.answer(0); q.signs }
        assertTrue(easySigns.all { it == MathSign.PLUS || it == MathSign.MINUS })
        val hard = MissingSignSession(9, Random(3), FakeClock())
        assertEquals(2, hard.current.signs.size)
        assertEquals(4, hard.current.options.size)
    }

    @Test
    fun orderOfOperations() {
        assertEquals(14, MissingSignSession.evaluate(listOf(2, 3, 4), listOf(MathSign.PLUS, MathSign.TIMES)))
        assertEquals(24, MissingSignSession.evaluate(listOf(2, 3, 4), listOf(MathSign.TIMES, MathSign.TIMES)))
        assertEquals(2, MissingSignSession.evaluate(listOf(8, 2, 2), listOf(MathSign.DIVIDE, MathSign.DIVIDE)))
        assertEquals(6, MissingSignSession.evaluate(listOf(10, 8, 2), listOf(MathSign.MINUS, MathSign.DIVIDE)))
        assertEquals(null, MissingSignSession.evaluate(listOf(7, 2), listOf(MathSign.DIVIDE)))
    }

    @Test
    fun scoringAndTimeout() {
        val clock = FakeClock()
        val s = MissingSignSession(5, Random(1), clock)
        repeat(8) { s.answer(s.current.answerIndex) }
        s.answer((s.current.answerIndex + 1) % 4)
        val r = s.finish()
        assertEquals(8, r.correct); assertEquals(1, r.mistakes)
        assertTrue(r.score > 0)
        clock.mono = CHALLENGE_DURATION_MS
        assertFalse(s.answer(s.current.answerIndex))
        val empty = MissingSignSession(5, Random(1), FakeClock()).finish()
        assertEquals(0, empty.score); assertEquals(0.0, empty.performance)
    }
}
