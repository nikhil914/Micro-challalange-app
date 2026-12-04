package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.HideSeekSession
import com.microchallenge.core.challenges.games.NewcomerSession
import com.microchallenge.core.challenges.games.RunningTotalSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RunningTotalSessionTest {
    @Test
    fun itemsFlashThenChoicesAppear() {
        val clock = FakeClock()
        val s = RunningTotalSession(1, Random(4), clock)
        assertEquals(RunningTotalSession.Phase.SHOW, s.phase())
        assertEquals(0, s.visibleItem())
        assertFalse(s.answer(s.round.answerIndex), "no answers while numbers show")
        clock.advance(s.stepMs * 4 / 5 + 1)
        assertEquals(-1, s.visibleItem(), "blank between items")
        clock.advance(s.stepMs / 5)
        assertEquals(1, s.visibleItem())
        clock.advance(s.stepMs * s.round.itemCount)
        assertEquals(RunningTotalSession.Phase.ANSWER, s.phase())
        assertTrue(s.answer(s.round.answerIndex))
        assertEquals(RunningTotalSession.Phase.GAP, s.phase())
        clock.advance(RunningTotalSession.GAP_MS)
        assertEquals(RunningTotalSession.Phase.SHOW, s.phase())
    }

    @Test
    fun roundsAreConsistent() {
        for (d in 1..10) {
            repeat(30) { seed ->
                val s = RunningTotalSession(d, Random(d * 100L + seed), FakeClock())
                val r = s.round
                assertEquals(s.stepCount, r.steps.size)
                assertEquals(4, r.choices.toSet().size)
                assertEquals(r.total, r.choices[r.answerIndex])
                assertTrue(r.choices.all { it >= 0 })
                var sum = r.start
                r.steps.forEach { sum += it; assertTrue(sum >= 0) }
                if (d < 4) assertTrue(r.steps.all { it > 0 })
            }
        }
    }

    @Test
    fun scoring() {
        val clock = FakeClock()
        val s = RunningTotalSession(1, Random(2), clock)
        clock.advance(s.stepMs * s.round.itemCount)
        s.answer(s.round.answerIndex)
        // 30 s round: 6 right is the same pace as 2 in 10 s.
        repeat(5) {
            clock.advance(RunningTotalSession.GAP_MS + s.stepMs * s.round.itemCount)
            s.answer(s.round.answerIndex)
        }
        val r = s.finish()
        assertEquals(6, r.correct)
        assertEquals(1.0, r.performance)
        assertEquals(0, RunningTotalSession(1, Random(1), FakeClock()).finish().score)
    }
}

class HideSeekSessionTest {
    @Test
    fun studyThenSeek() {
        val clock = FakeClock()
        val s = HideSeekSession(1, Random(3), clock)
        assertEquals(3, s.gridSize)
        assertEquals(s.itemCount, s.layout.count { it != null })
        assertEquals(HideSeekSession.TapResult.IGNORED, s.tap(0), "no taps while studying")
        clock.advance(s.studyMs)
        assertEquals(HideSeekSession.Phase.SEEK, s.phase())
        repeat(s.asksPerLayout) {
            val cell = s.layout.indexOf(s.seeking)
            assertEquals(HideSeekSession.TapResult.CORRECT, s.tap(cell))
        }
        assertEquals(2, s.layoutNumber)
        assertEquals(HideSeekSession.Phase.STUDY, s.phase())
        clock.advance(s.studyMs)
        val wrongCell = s.layout.indexOfFirst { it != s.seeking }
        assertEquals(HideSeekSession.TapResult.WRONG, s.tap(wrongCell))
        val r = s.finish()
        assertEquals(s.asksPerLayout, r.correct)
        assertEquals(1, r.mistakes)
    }

    @Test
    fun difficultyScales() {
        for (d in 1..10) {
            val s = HideSeekSession(d, Random(d.toLong()), FakeClock())
            assertEquals(s.cellCount, s.layout.size)
            assertEquals(s.itemCount, s.layout.filterNotNull().toSet().size)
        }
        assertEquals(7, HideSeekSession(10, Random(1), FakeClock()).itemCount)
        assertEquals(4, HideSeekSession(10, Random(1), FakeClock()).gridSize)
        assertEquals(0, HideSeekSession(5, Random(1), FakeClock(CHALLENGE_DURATION_MS)).finish().score)
    }
}

class NewcomerSessionTest {
    @Test
    fun newcomerIsTheOnlyUnseenCard() {
        for (d in 1..10) {
            val clock = FakeClock()
            val s = NewcomerSession(d, Random(d.toLong()), clock)
            assertEquals(s.studySize, s.currentBoard().size)
            assertEquals(NewcomerSession.TapResult.IGNORED, s.tap(0))
            clock.advance(s.studyMs)
            var seen = s.board.toSet() // study set, before the first newcomer joins
            repeat(20) { round ->
                val board = s.currentBoard()
                assertEquals(board.size, board.toSet().size)
                val fresh = board.filter { it !in seen }
                assertEquals(listOf(board[s.newIndex]), fresh, "level $d round $round")
                assertTrue(board.size <= s.maxBoard)
                seen = seen + board[s.newIndex]
                assertEquals(NewcomerSession.TapResult.CORRECT, s.tap(s.newIndex))
            }
            assertEquals(20, s.correct)
        }
    }

    @Test
    fun wrongTapStillMovesOn() {
        val clock = FakeClock()
        val s = NewcomerSession(3, Random(9), clock)
        clock.advance(s.studyMs)
        val before = s.currentBoard().size
        val wrong = (s.newIndex + 1) % before
        assertEquals(NewcomerSession.TapResult.WRONG, s.tap(wrong))
        assertEquals(before + 1, s.currentBoard().size)
        assertEquals(1, s.finish().mistakes)
    }

    @Test
    fun cardsDifferByShapeOrNumber() {
        val all = (0 until NewcomerSession.CARDS).map { NewcomerSession.icon(it) to NewcomerSession.number(it) }
        assertEquals(NewcomerSession.CARDS, all.toSet().size)
        assertTrue(all.all { it.second in 1..6 })
    }
}
