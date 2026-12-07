package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.CubeFoldSession
import com.microchallenge.core.challenges.games.DayFinderQuestion
import com.microchallenge.core.challenges.games.DayFinderSession
import com.microchallenge.core.challenges.games.GearTurnSession
import com.microchallenge.core.challenges.games.KeepTrackSession
import com.microchallenge.core.challenges.games.LinkUpSession
import com.microchallenge.core.challenges.games.MatrixGapSession
import com.microchallenge.core.challenges.games.PaperPunchSession
import com.microchallenge.core.challenges.games.PathRecallSession
import com.microchallenge.core.challenges.games.QuizQuestion
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.SeesawSession
import com.microchallenge.core.challenges.games.ShellSwapSession
import com.microchallenge.core.challenges.games.VennSortSession
import com.microchallenge.core.challenges.games.WhichFirstSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThinkGames03Test {

    private fun <Q : QuizQuestion> sweep(make: (Int, Random) -> QuizSession<Q>, count: Int = 80, check: (Q, Int) -> Unit) {
        for (d in 1..10) {
            val s = make(d, Random(d * 13L))
            repeat(count) {
                val q = s.current
                assertTrue(q.options.size >= 2, "${s.type} d=$d")
                assertTrue(q.answerIndex in q.options.indices, "${s.type} d=$d")
                assertEquals(q.options.size, q.options.toSet().size, "${s.type} d=$d options repeat: ${q.options}")
                check(q, d)
                assertTrue(s.answer(q.answerIndex))
            }
            assertTrue(s.finish().score > 0)
        }
    }

    @Test fun cubeFoldNeverOffersTheMarkedFace() = sweep({ d, r -> CubeFoldSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(6, q.cells.toSet().size)
        assertFalse(q.colors[q.marked] in q.optionColors)
    }

    @Test fun cubeFoldRowOfFourWrapsAround() {
        // In any net, faces two apart along a straight run are opposite.
        val s = CubeFoldSession(3, Random(5), FakeClock())
        repeat(200) {
            val q = s.current
            val markedCell = q.cells[q.marked]
            val answerFace = q.colors.indexOf(q.optionColors[q.answerIndex])
            val answerCell = q.cells[answerFace]
            for (step in listOf(1, 5)) {
                if (markedCell + step in q.cells && markedCell + 2 * step in q.cells && (step == 5 || markedCell % 5 <= 2)) {
                    assertEquals(markedCell + 2 * step, answerCell)
                }
            }
            s.answer(q.answerIndex)
        }
    }

    @Test fun paperPunchHolesMirror() = sweep({ d, r -> PaperPunchSession(d, r, FakeClock()) }) { q, _ ->
        val right = q.patterns[q.answerIndex]
        assertEquals(1 shl q.folds.size, right.size)
        assertTrue(q.punch in right)
        assertTrue(q.patterns.size >= 3)
    }

    @Test fun gearTurnFollowsParity() = sweep({ d, r -> GearTurnSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(q.links.count { it != 1 } % 2, q.answerIndex)
    }

    @Test fun seesawBalances() = sweep({ d, r -> SeesawSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(q.left.sumOf { it.first * it.second }, q.weights[q.answerIndex] * q.hook)
    }

    @Test fun matrixGapFillsThePattern() = sweep({ d, r -> MatrixGapSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(q.grid[q.gap], q.choices[q.answerIndex])
        assertEquals(q.choices.size, q.choices.toSet().size)
    }

    @Test fun shellSwapTracksTheGem() = sweep({ d, r -> ShellSwapSession(d, r, FakeClock()) }) { q, _ ->
        var at = q.start
        for ((a, b) in q.swaps) at = if (at == a) b else if (at == b) a else at
        assertEquals(at, q.answerIndex)
    }

    @Test fun dayFinderCounts() = sweep({ d, r -> DayFinderSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(DayFinderQuestion.DAY_NAMES[((q.knownDay + q.asked - q.known) % 7 + 7) % 7], q.options[q.answerIndex])
        assertTrue(q.asked in 1..31)
    }

    @Test fun pathRecallByTapping() {
        val s = PathRecallSession(4, Random(3), FakeClock())
        val q = s.current
        q.path.forEach { assertTrue(s.tap(it)) }
        assertEquals(1, s.correct)
        assertEquals(q.path.toSet().size, q.path.size)
        val next = s.current
        val wrong = (0 until next.side * next.side).first { it != next.path.first() }
        assertFalse(s.tap(wrong))
        assertEquals(1, s.mistakes)
    }

    @Test fun linkUpAsksEachPair() = sweep({ d, r -> LinkUpSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(q.pairs.first { it.first == q.askIcon }.second, q.optionColors[q.answerIndex])
    }

    @Test fun whichFirstOrder() = sweep({ d, r -> WhichFirstSession(d, r, FakeClock()) }) { q, _ ->
        val first = q.pair[q.answerIndex]
        val other = q.pair[1 - q.answerIndex]
        assertTrue(q.sequence.indexOf(first) < q.sequence.indexOf(other))
    }

    @Test fun keepTrackCounts() = sweep({ d, r -> KeepTrackSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals("${q.sequence.count { it == q.asked }}", q.options[q.answerIndex])
    }

    @Test fun vennSortRegions() = sweep({ d, r -> VennSortSession(d, r, FakeClock()) }) { q, d ->
        assertEquals(if (d >= 7) 8 else 4, q.options.size)
    }
}
