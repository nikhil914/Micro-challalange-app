package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.BalloonBankSession
import com.microchallenge.core.challenges.games.DoubleBackSession
import com.microchallenge.core.challenges.games.ExactChangeSession
import com.microchallenge.core.challenges.games.LogicGatesSession
import com.microchallenge.core.challenges.games.NumberForgeSession
import com.microchallenge.core.challenges.games.OrderUpSession
import com.microchallenge.core.challenges.games.PegPlanSession
import com.microchallenge.core.challenges.games.RebuildSession
import com.microchallenge.core.challenges.games.RoomRecallSession
import com.microchallenge.core.challenges.games.ShortRouteSession
import com.microchallenge.core.challenges.games.TruthTellersSession
import com.microchallenge.core.challenges.games.ValueLineSession
import com.microchallenge.core.challenges.games.WhoHasWhatSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LongGames04Test {

    @Test fun numberForgeHandsCanBeSolved() {
        for (d in 1..10) {
            val s = NumberForgeSession(d, Random(d.toLong()), FakeClock())
            repeat(10) {
                val q = s.current
                assertTrue(q.target in NumberForgeSession.reachable(q.numbers))
                s.skip()
            }
        }
    }

    @Test fun numberForgeCombines() {
        val s = NumberForgeSession(1, Random(4), FakeClock())
        val q = s.current
        assertTrue(s.tapCard(0)); s.tapOp(0); assertTrue(s.tapCard(1))
        assertEquals(q.numbers[0] + q.numbers[1], s.cards[1])
        assertEquals(null, s.cards[0])
    }

    @Test fun exactChangeGreedyIsRight() {
        for (d in 1..10) {
            val s = ExactChangeSession(d, Random(d.toLong()), FakeClock())
            repeat(20) {
                val q = s.current
                var left = q.change
                for (c in q.coins.reversed()) while (left >= c) { s.addCoin(c); left -= c }
                assertTrue(s.give())
            }
            assertEquals(20, s.correct)
        }
    }

    @Test fun valueLineInOrder() {
        for (d in 1..10) {
            val s = ValueLineSession(d, Random(d.toLong()), FakeClock())
            repeat(10) {
                val q = s.current
                q.values.indices.sortedBy { q.values[it] }.forEach { assertTrue(s.tap(it)) }
            }
            assertEquals(10, s.correct)
        }
    }

    @Test fun shortRouteBestOrderWins() {
        val s = ShortRouteSession(6, Random(2), FakeClock())
        val q = s.current
        val best = permutations(q.stops.indices.toList()).minBy { s.length(it, q) }
        best.forEach { s.tap(it) }
        assertEquals(1, s.correct)
    }

    private fun permutations(xs: List<Int>): List<List<Int>> =
        if (xs.size <= 1) listOf(xs) else xs.flatMap { x -> permutations(xs - x).map { listOf(x) + it } }

    @Test fun doubleBackMatches() {
        for (d in listOf(1, 5, 9)) {
            val s = DoubleBackSession(d, Random(d.toLong()), FakeClock())
            val places = mutableListOf<Int>(); val letters = mutableListOf<Char>()
            repeat(60) {
                val q = s.current
                places += q.place; letters += q.letter
                if (q.scored) {
                    val p = places[q.step] == places[q.step - q.n]
                    val l = letters[q.step] == letters[q.step - q.n]
                    assertEquals((if (p) 1 else 0) + (if (l) 2 else 0), q.answerIndex)
                }
                s.answer(q.answerIndex)
            }
            assertTrue(s.mistakes == 0 && s.correct > 40)
        }
    }

    @Test fun roomRecallAnswers() {
        val s = RoomRecallSession(5, Random(3), FakeClock())
        repeat(20) {
            val q = s.current
            assertEquals(q.placements.first { it.first == q.asked }.second, q.answerIndex)
            s.answer(q.answerIndex)
        }
    }

    @Test fun orderUpServesFromMemory() {
        val s = OrderUpSession(6, Random(5), FakeClock())
        repeat(10) {
            val q = s.current
            q.orders[q.customer].forEach { s.toggle(it) }
            assertTrue(s.serve())
        }
    }

    @Test fun rebuildPaintsBack() {
        val s = RebuildSession(8, Random(6), FakeClock())
        repeat(5) {
            val q = s.current
            q.pattern.forEachIndexed { cell, c -> if (c > 0) { s.pickBrush(c); s.paint(cell) } }
            assertTrue(s.check())
        }
    }

    @Test fun balloonBankScores() {
        val s = BalloonBankSession(5, Random(7), FakeClock())
        repeat(50) { if (s.pumps < 2) s.pump() else s.bank() }
        assertTrue(s.banked > 0)
        assertTrue(s.finish().score > 0)
    }

    @Test fun pegPlanParIsReachable() {
        for (d in 1..10) {
            val s = PegPlanSession(d, Random(d.toLong()), FakeClock())
            val q = s.current
            assertTrue(q.par >= 1)
            assertEquals(PegPlanSession.CAPACITY.indices.toList(), q.goal.indices.toList())
            assertTrue(q.goal.indices.all { q.goal[it].size <= PegPlanSession.CAPACITY[it] })
        }
    }

    @Test fun truthTellersUnique() {
        for (d in 1..10) {
            val s = TruthTellersSession(d, Random(d.toLong()), FakeClock())
            repeat(5) {
                val q = s.current
                q.honest.forEachIndexed { i, h -> if (s.marks[i] != h) s.toggle(i) }
                assertTrue(s.check())
            }
        }
    }

    @Test fun whoHasWhatSolves() {
        for (d in 1..10) {
            val s = WhoHasWhatSession(d, Random(d.toLong()), FakeClock())
            val q = s.current
            for (f in 0..2) {
                while (s.petPick[f] != q.pets[f]) s.cyclePet(f)
                while (s.colorPick[f] != q.colors[f]) s.cycleColor(f)
            }
            assertTrue(s.check())
        }
    }

    @Test fun logicGatesStartDarkAndCanLight() {
        for (d in 1..10) {
            val s = LogicGatesSession(d, Random(d.toLong()), FakeClock())
            repeat(5) {
                val q = s.current
                assertFalse(s.lit)
                val n = q.inputs
                val target = (0 until (1 shl n)).map { m -> List(n) { (m shr it) and 1 == 1 } }.first { LogicGatesSession.eval(q.gates, it) }
                val before = s.correct
                for (i in 0 until n) if (s.switches[i] != target[i] && s.correct == before) s.flip(i)
                assertEquals(before + 1, s.correct)
            }
        }
    }
}
