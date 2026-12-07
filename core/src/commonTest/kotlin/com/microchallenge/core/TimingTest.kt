package com.microchallenge.core

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.ChallengePicker
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Timing
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimingTest {

    /** Minimal puzzle: solved after [par] moves. */
    private class CountPuzzle(clock: FakeClock, override val par: Int = 4) :
        PuzzleSession(ChallengeType.LIGHTS_OUT, 5, clock) {
        var left = par
        fun step() {
            if (!isActive) return
            countMove()
            if (--left == 0) markSolved()
        }
        override fun hint(): Boolean {
            if (!canHint) return false
            countHint()
            if (--left == 0) markSolved()
            return true
        }
    }

    @Test fun tiersHaveTheirLengths() {
        assertEquals(10_000L, Timing.QUICK.durationMs)
        assertEquals(30_000L, Timing.THINK.durationMs)
        assertEquals(60_000L, Timing.LONG.durationMs)
        assertEquals(90_000L, Timing.EXTENDED.durationMs)
        assertTrue(Timing.UNTIMED.durationMs >= 3_600_000L)
        assertEquals("10s", ChallengeType.REACTION_TAP.timeLabel)
        assertEquals("30s", ChallengeType.LIGHTS_OUT.timeLabel)
    }

    @Test fun quickPickNeverChoosesUntimedPuzzles() {
        assertTrue(ChallengeType.timed.none { it.isUntimed })
        repeat(300) { seed ->
            assertFalse(ChallengePicker.pick(emptyList(), emptyMap(), Random(seed)).isUntimed)
        }
    }

    @Test fun dailyIncludesUntimedPuzzles() {
        val days = (20_000L until 20_400L).map { ChallengePicker.dailyType(it) }
        assertTrue(days.any { it.isUntimed })
        assertTrue(days.any { !it.isUntimed })
    }

    @Test fun perfectSolveScoresHigh() {
        val clock = FakeClock()
        val p = CountPuzzle(clock)
        repeat(4) { clock.mono += 1_000; p.step() }
        assertTrue(p.solved)
        assertTrue(p.isComplete)
        val r = p.finish()
        assertTrue(r.score > 800, "score ${r.score}")
        assertEquals(1, r.correct)
        assertTrue(r.detail.startsWith("Solved in 0:04"), r.detail)
    }

    @Test fun extraMovesHintsAndSlownessCostPoints() {
        val fast = CountPuzzle(FakeClock()).apply { repeat(4) { step() } }.finish().score
        val clock = FakeClock()
        val slow = CountPuzzle(clock)
        clock.mono = 30 * 60_000L
        repeat(4) { slow.step() }
        assertTrue(slow.finish().score < fast)
        val hinted = CountPuzzle(FakeClock()).apply { hint(); repeat(3) { step() } }
        assertEquals(1, hinted.hintsUsed)
        assertTrue(hinted.finish().score < fast)
    }

    @Test fun givingUpScoresZeroAndStopsInput() {
        val clock = FakeClock()
        val p = CountPuzzle(clock)
        p.step()
        clock.mono = 65_000
        p.giveUp()
        assertTrue(p.isComplete)
        assertFalse(p.canHint)
        p.step()
        assertEquals(1, p.moves)
        val r = p.finish()
        assertEquals(0, r.score)
        assertEquals(0.0, r.performance)
        assertEquals("Gave up after 1:05", r.detail)
    }

    @Test fun clockFormat() {
        assertEquals("0:00", PuzzleSession.formatClock(0))
        assertEquals("1:05", PuzzleSession.formatClock(65_400))
        assertEquals("12:00", PuzzleSession.formatClock(720_000))
    }
}
