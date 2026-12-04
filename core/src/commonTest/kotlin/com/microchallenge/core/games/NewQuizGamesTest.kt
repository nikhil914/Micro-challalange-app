package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.ArrowMazeSession
import com.microchallenge.core.challenges.games.CompassTurnSession
import com.microchallenge.core.challenges.games.CrowdCountSession
import com.microchallenge.core.challenges.games.LadderPathSession
import com.microchallenge.core.challenges.games.NumberHuntSession
import com.microchallenge.core.challenges.games.SymbolKeySession
import com.microchallenge.core.challenges.games.TimeJump
import com.microchallenge.core.challenges.games.TimeJumpSession
import com.microchallenge.core.challenges.games.Turn
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NumberHuntSessionTest {
    @Test
    fun boardHoldsTheTargetOnceAndFillsTheGrid() {
        for (d in 1..10) {
            val s = NumberHuntSession(d, Random(d.toLong()), FakeClock())
            repeat(40) {
                val q = s.current
                assertEquals(s.cellCount, q.numbers.size)
                assertEquals(q.numbers.size, q.numbers.toSet().size)
                assertEquals(q.target, q.numbers[q.answerIndex])
                if (d >= 4) assertTrue(q.numbers.all { it in 10..99 })
                s.answer(q.answerIndex)
            }
        }
        assertEquals(12, NumberHuntSession(1, Random(0), FakeClock()).cellCount)
        assertEquals(24, NumberHuntSession(10, Random(0), FakeClock()).cellCount)
    }

    @Test
    fun hardBoardsPlantLookAlikes() {
        val s = NumberHuntSession(9, Random(5), FakeClock())
        var withSwap = 0
        repeat(30) {
            val q = s.current
            val swapped = (q.target % 10) * 10 + q.target / 10
            if (swapped in q.numbers) withSwap++
            s.answer(q.answerIndex)
        }
        assertTrue(withSwap > 20, "look-alike planted only $withSwap times")
    }

    @Test
    fun wrongTapsCostAndNothingCountsAfterTenSeconds() {
        val clock = FakeClock()
        val s = NumberHuntSession(4, Random(1), clock)
        repeat(7) { s.answer(s.current.answerIndex) }
        assertEquals(1.0, s.finish().performance)
        s.answer((s.current.answerIndex + 1) % s.cellCount)
        assertEquals(1, s.mistakes)
        clock.advance(CHALLENGE_DURATION_MS)
        assertFalse(s.answer(s.current.answerIndex))
        assertEquals(7, s.finish().correct)
    }
}

class SymbolKeySessionTest {
    @Test
    fun answerIsTheDigitOfTheSymbol() {
        for (d in 1..10) {
            val s = SymbolKeySession(d, Random(d * 7L), FakeClock())
            var last = -1
            repeat(30) {
                val q = s.current
                assertEquals(s.symbolCount, q.key.size)
                assertEquals(q.key.size, q.key.toSet().size)
                assertEquals(q.symbol, q.key[q.answerIndex])
                assertTrue(q.symbol != last)
                last = q.symbol
                assertTrue(s.answer(q.answerIndex))
            }
        }
    }

    @Test
    fun keyChangesOnlyOnHardLevels() {
        val easy = SymbolKeySession(5, Random(3), FakeClock())
        val firstKey = easy.current.key
        repeat(20) { easy.answer(0); assertEquals(firstKey, easy.current.key) }
        val hard = SymbolKeySession(10, Random(3), FakeClock())
        val keys = mutableSetOf<List<Int>>()
        repeat(24) { keys += hard.current.key; hard.answer(0) }
        assertTrue(keys.size >= 3)
    }

    @Test
    fun idleRunScoresZero() {
        val r = SymbolKeySession(1, Random(1), FakeClock(CHALLENGE_DURATION_MS)).finish()
        assertEquals(0, r.score)
        assertEquals(0.0, r.performance)
    }
}

class LadderPathSessionTest {
    @Test
    fun pathFollowsRungs() {
        for (d in 1..10) {
            val s = LadderPathSession(d, Random(d.toLong()), FakeClock())
            repeat(30) {
                val q = s.current
                assertEquals(s.rungCount, q.rungs.size)
                assertTrue(q.rungs.all { it in 0 until q.rails - 1 })
                assertTrue(q.rungs.zipWithNext().none { (a, b) -> a == b })
                var lane = q.start
                for (j in q.rungs) { if (j == lane) lane++ else if (j == lane - 1) lane-- }
                assertEquals(lane, q.answerIndex)
                assertEquals(q.rails, q.options.size)
                s.answer(q.answerIndex)
            }
        }
    }

    @Test
    fun handBuiltLadder() {
        val l = com.microchallenge.core.challenges.games.Ladder(rails = 3, rungs = listOf(0, 1, 0), start = 0)
        assertEquals(listOf(0, 1, 2, 2), l.path)
        assertEquals("C", l.options[l.answerIndex])
    }
}

class CrowdCountSessionTest {
    @Test
    fun oneGroupIsAlwaysBigger() {
        for (d in 1..10) {
            val s = CrowdCountSession(d, Random(d.toLong()), FakeClock())
            repeat(20) {
                val q = s.current
                assertTrue(q.circles != q.squares)
                assertTrue(q.circles > 0 && q.squares > 0)
                assertTrue(q.dots.all { it.x in 0f..1f && it.y in 0f..1f })
                assertEquals(if (q.circles > q.squares) 0 else 1, q.answerIndex)
                s.answer(q.answerIndex)
            }
        }
    }

    @Test
    fun groupsGetCloserWithDifficulty() {
        assertTrue(CrowdCountSession(1, Random(1), FakeClock()).ratio < CrowdCountSession(10, Random(1), FakeClock()).ratio)
    }
}

class CompassTurnSessionTest {
    @Test
    fun endDirectionAddsUpTurns() {
        for (d in 1..10) {
            val s = CompassTurnSession(d, Random(d.toLong()), FakeClock())
            repeat(30) {
                val q = s.current
                assertEquals(s.turnCount, q.turns.size)
                if (d < 5) assertTrue(Turn.BACK !in q.turns)
                assertEquals((q.start + q.turns.sumOf { it.quarters }) % 4, q.answerIndex)
                s.answer(q.answerIndex)
            }
        }
    }

    @Test
    fun handBuiltPuzzle() {
        val p = com.microchallenge.core.challenges.games.CompassPuzzle(0, listOf(Turn.RIGHT, Turn.RIGHT, Turn.LEFT, Turn.BACK))
        assertEquals("W", p.options[p.answerIndex])
    }
}

class TimeJumpSessionTest {
    @Test
    fun choicesAreDistinctAndHoldTheAnswer() {
        for (d in 1..10) {
            val s = TimeJumpSession(d, Random(d.toLong()), FakeClock())
            repeat(40) {
                val q = s.current
                assertEquals(4, q.choices.toSet().size)
                assertEquals(q.endMinutes, q.choices[q.answerIndex])
                assertTrue(q.choices.all { it in 0 until TimeJump.MINUTES_12H })
                if (d < 8) assertTrue(q.deltaMinutes > 0)
                s.answer(q.answerIndex)
            }
        }
    }

    @Test
    fun formatting() {
        assertEquals("12:05", TimeJump.format(5))
        assertEquals("1:00", TimeJump.format(60))
        assertEquals("11:55", TimeJump.format(-5))
        val q = TimeJump(startMinutes = 11 * 60 + 50, deltaMinutes = 85, choices = listOf(75))
        assertEquals("1:15", q.options[q.answerIndex])
        assertEquals("+ 1 h 25 min", q.deltaLabel)
        assertEquals("- 40 min", TimeJump(0, -40, listOf(680)).deltaLabel)
    }
}

class ArrowMazeSessionTest {
    @Test
    fun arrowsStayOnGridAndAnswerIsWhereTheHopsLand() {
        for (d in 1..10) {
            val s = ArrowMazeSession(d, Random(d.toLong()), FakeClock())
            repeat(30) {
                val q = s.current
                val n = q.size
                q.arrows.forEachIndexed { cell, dir ->
                    val r = cell / n
                    val c = cell % n
                    when (dir) {
                        0 -> assertTrue(r > 0)
                        1 -> assertTrue(c < n - 1)
                        2 -> assertTrue(r < n - 1)
                        else -> assertTrue(c > 0)
                    }
                }
                assertEquals(s.steps + 1, q.path.size)
                assertEquals(q.path.last(), q.answerIndex)
                assertEquals(n * n, q.options.size)
                s.answer(q.answerIndex)
            }
        }
    }
}
