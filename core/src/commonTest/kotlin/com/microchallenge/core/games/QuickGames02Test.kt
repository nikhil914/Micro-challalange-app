package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.AngleEyeSession
import com.microchallenge.core.challenges.games.BigOrBoldSession
import com.microchallenge.core.challenges.games.BiggerSliceSession
import com.microchallenge.core.challenges.games.EdgeWatchSession
import com.microchallenge.core.challenges.games.MidpointSession
import com.microchallenge.core.challenges.games.QuizQuestion
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.ShadowMatchSession
import com.microchallenge.core.challenges.games.SwipeSortSession
import com.microchallenge.core.challenges.games.TargetSeekSession
import com.microchallenge.core.challenges.games.TrueLengthSession
import com.microchallenge.core.challenges.games.TwinFlashSession
import com.microchallenge.core.engine.FakeClock
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuickGames02Test {

    /** Answers [count] questions right at every level, checking each with [check]. */
    private fun <Q : QuizQuestion> sweep(make: (Int, Random) -> QuizSession<Q>, count: Int = 120, check: (Q, Int) -> Unit) {
        for (d in 1..10) {
            val s = make(d, Random(d * 7L))
            repeat(count) {
                val q = s.current
                assertTrue(q.answerIndex in q.options.indices, "${s.type} d=$d")
                check(q, d)
                assertTrue(s.answer(q.answerIndex))
            }
            assertEquals(count, s.correct)
            assertTrue(s.finish().score > 0)
        }
    }

    @Test fun twinFlash() = sweep({ d, r -> TwinFlashSession(d, r, FakeClock()) }) { q, d ->
        val same = q.leftIcon == q.rightIcon && q.leftTurn == q.rightTurn
        assertEquals(if (same) 0 else 1, q.answerIndex)
        if (d < 5) assertEquals(0L, q.hideAfterMs)
    }

    @Test fun swipeSortLabelsMatchTheCard() = sweep({ d, r -> SwipeSortSession(d, r, FakeClock()) }) { q, _ ->
        val right = q.options[q.answerIndex]
        val n = q.card.toIntOrNull()
        when (right) {
            "Even" -> assertEquals(0, n!! % 2)
            "Odd" -> assertEquals(1, n!! % 2)
            "Under 5" -> assertTrue(n!! < 5)
            "Over 5" -> assertTrue(n!! > 5)
            "Vowel" -> assertTrue(q.card in "AEIOU")
            "Consonant" -> assertTrue(q.card !in "AEIOU")
            "Living" -> assertTrue(q.card in SwipeSortSession.LIVING)
            "Object" -> assertTrue(q.card in SwipeSortSession.THINGS)
        }
    }

    @Test fun targetSeekHasOneMatch() = sweep({ d, r -> TargetSeekSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(1, q.grid.count { it == q.target })
        assertEquals(q.target, q.grid[q.answerIndex])
    }

    @Test fun edgeWatchOptionsCoverEveryPair() = sweep({ d, r -> EdgeWatchSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(2 * q.spots, q.options.size)
        assertTrue(q.spot !in q.decoys)
    }

    @Test fun shadowMatchHasOneTrueShadow() = sweep({ d, r -> ShadowMatchSession(d, r, FakeClock()) }) { q, _ ->
        val real = ShadowMatchSession.norm(q.shape)
        assertEquals(1, q.shadows.count { it == real })
        assertEquals(real, q.shadows[q.answerIndex])
    }

    @Test fun bigOrBoldPicksTheValue() = sweep({ d, r -> BigOrBoldSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(q.values.max(), q.values[q.answerIndex])
        assertTrue(q.values[0] != q.values[1])
    }

    @Test fun trueLengthPicksTheLonger() = sweep({ d, r -> TrueLengthSession(d, r, FakeClock()) }) { q, _ ->
        assertTrue(q.lengths[q.answerIndex] > q.lengths[1 - q.answerIndex])
    }

    @Test fun midpointIsHalfway() {
        val seen = mutableSetOf<Int>()
        sweep({ d, r -> MidpointSession(d, r, FakeClock()) }) { q, _ ->
            assertEquals(0.5f, q.marks[q.answerIndex])
            assertEquals(3, q.marks.toSet().size)
            seen += q.answerIndex
        }
        assertEquals(setOf(0, 1, 2), seen)
    }

    @Test fun angleEyePicksRightly() = sweep({ d, r -> AngleEyeSession(d, r, FakeClock()) }) { q, _ ->
        val a = q.angles[q.answerIndex]
        val b = q.angles[1 - q.answerIndex]
        if (q.nearRight) assertTrue(abs(a - 90f) < abs(b - 90f)) else assertTrue(a > b)
        assertTrue(q.angles.all { it in 10f..170f })
    }

    @Test fun biggerSlicePicksTheBigger() = sweep({ d, r -> BiggerSliceSession(d, r, FakeClock()) }) { q, _ ->
        val v = q.tops.indices.map { q.tops[it].toDouble() / q.bottoms[it] }
        assertTrue(v[q.answerIndex] > v[1 - q.answerIndex])
    }
}
