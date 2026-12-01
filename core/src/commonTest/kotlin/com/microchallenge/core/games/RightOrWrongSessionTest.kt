package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.RightOrWrongSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class RightOrWrongSessionTest {

    @Test
    fun falseClaimsAreNearMissesAndBothKindsAppear() {
        for (d in 1..10) {
            val s = RightOrWrongSession(d, Random(d.toLong()), FakeClock())
            var trues = 0
            repeat(80) {
                val q = s.current
                if (q.isTrue) trues++ else assertTrue(kotlin.math.abs(q.shown - q.actual) in 1..10, "$q")
                assertTrue(q.shown >= 0)
                s.answer(q.answerIndex)
            }
            assertTrue(trues in 20..60, "d=$d trues=$trues")
        }
    }

    @Test
    fun expressionsMatchTheirValue() {
        val s = RightOrWrongSession(10, Random(5), FakeClock())
        repeat(50) {
            val q = s.current
            val e = q.expression.replace("×", "*").replace("−", "-").replace("÷", "/").split(" ")
            // Evaluate left to right with * and / first (at most three terms).
            fun op(a: Int, o: String, b: Int) = when (o) { "+" -> a + b; "-" -> a - b; "*" -> a * b; else -> a / b }
            val v = if (e.size == 3) op(e[0].toInt(), e[1], e[2].toInt())
            else op(op(e[0].toInt(), e[1], e[2].toInt()), e[3], e[4].toInt())
            assertEquals(q.actual, v, q.expression)
            s.answer(0)
        }
    }

    @Test
    fun deterministicAndScored() {
        val a = RightOrWrongSession(4, Random(9), FakeClock())
        val b = RightOrWrongSession(4, Random(9), FakeClock())
        repeat(10) { assertEquals(a.current, b.current); a.answer(a.current.answerIndex); b.answer(1) }
        assertEquals(10, a.finish().correct)
        assertEquals(0, RightOrWrongSession(4, Random(9), FakeClock()).finish().score)
    }
}
