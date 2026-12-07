package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.BusyDaySession
import com.microchallenge.core.challenges.games.CipherShiftSession
import com.microchallenge.core.challenges.games.CityMapSession
import com.microchallenge.core.challenges.games.DominoChainSession
import com.microchallenge.core.challenges.games.PriceMemorySession
import com.microchallenge.core.challenges.games.QuizQuestion
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.RecipeScaleSession
import com.microchallenge.core.challenges.games.SkyControlSession
import com.microchallenge.core.challenges.games.StudyAskSession
import com.microchallenge.core.challenges.games.SumPyramidSession
import com.microchallenge.core.challenges.games.SuspectLineupSession
import com.microchallenge.core.challenges.games.TrainSwitchSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LongGames07Test {

    private fun <Q : QuizQuestion> sweep(make: (Int, Random) -> QuizSession<Q>, count: Int = 60, check: (Q, Int) -> Unit) {
        for (d in 1..10) {
            val s = make(d, Random(d * 31L))
            repeat(count) {
                val q = s.current
                assertTrue(q.answerIndex in q.options.indices, "${s.type} d=$d")
                assertEquals(q.options.size, q.options.toSet().size, "${s.type} d=$d options repeat: ${q.options}")
                check(q, d)
                assertTrue(s.answer(q.answerIndex))
            }
            assertTrue(s.finish().score > 0)
        }
    }

    private fun <S, Q : QuizQuestion> study(make: (Int, Random, FakeClock) -> StudyAskSession<S, Q>, check: (S, Q) -> Unit) {
        for (d in 1..10) {
            val clock = FakeClock()
            val s = make(d, Random(d * 7L), clock)
            repeat(12) {
                assertEquals(StudyAskSession.Phase.STUDY, s.phase)
                assertFalse(s.answer(s.current.answerIndex), "no answers while studying")
                s.ready()
                val scene = s.scene
                val n = s.questions.size
                repeat(n) {
                    val q = s.current
                    assertEquals(q.options.size, q.options.toSet().size)
                    check(scene, q)
                    assertTrue(s.answer(q.answerIndex))
                }
            }
            assertTrue(s.finish().score > 0)
        }
    }

    @Test fun cipherDecodesWithTheExampleKey() = sweep({ d, r -> CipherShiftSession(d, r, FakeClock()) }) { q, _ ->
        // Find the key from the example, then decode.
        val keys = (1..25).map { k -> { w: String -> CipherShiftSession.encode(w, k, false) } } + { w: String -> CipherShiftSession.encode(w, 0, true) }
        val key = keys.first { it(q.example) == q.exampleCode }
        assertEquals(q.code, key(q.options[q.answerIndex]))
    }

    @Test fun recipeScalesExactly() = sweep({ d, r -> RecipeScaleSession(d, r, FakeClock()) }) { q, _ ->
        assertEquals(0, q.amount * q.people % q.serves)
        assertEquals((q.amount * q.people / q.serves).toString(), q.options[q.answerIndex])
    }

    @Test fun pyramidBlocksAreSums() = sweep({ d, r -> SumPyramidSession(d, r, FakeClock()) }) { q, _ ->
        for (i in 0 until q.rows.size - 1) for (j in q.rows[i].indices) assertEquals(q.rows[i][j], q.rows[i + 1][j] + q.rows[i + 1][j + 1])
        assertEquals(q.rows[q.hidden.first][q.hidden.second].toString(), q.options[q.answerIndex])
    }

    @Test fun priceBasketsAddUp() = study({ d, r, c -> PriceMemorySession(d, r, c) }) { items, q ->
        assertEquals(q.basket.sumOf { (i, n) -> items[i].price * n }.toString(), q.options[q.answerIndex])
    }

    @Test fun cityRoutesEndOnTheAnswer() = study({ d, r, c -> CityMapSession(d, r, c) }) { map, q ->
        val start = map.landmarks.first { it.name == q.start }
        var c = start.col; var r = start.row; var dir = 0
        for (s in q.steps) {
            when {
                s == "turn right" -> dir = (dir + 1) % 4
                s == "turn left" -> dir = (dir + 3) % 4
                else -> {
                    val n = s.removePrefix("go ").toInt()
                    c += intArrayOf(0, 1, 0, -1)[dir] * n; r += intArrayOf(-1, 0, 1, 0)[dir] * n
                    assertTrue(c in 0 until map.size && r in 0 until map.size)
                }
            }
        }
        assertEquals(map.landmarks.first { it.col == c && it.row == r }.name, q.options[q.answerIndex])
    }

    @Test fun lineupHasOneMatchingFace() = study({ d, r, c -> SuspectLineupSession(d, r, c) }) { scene, q ->
        val matches = q.faces.indices.filter { i -> scene.described.all { q.faces[i].feature(it) == scene.suspect.feature(it) } }
        assertEquals(listOf(q.answerIndex), matches)
    }

    private fun solve(s: DominoChainSession, total: Int, before: Int): Boolean {
        for (i in 0 until total) {
            if (s.chain.any { it.first == i }) continue
            if (!s.place(i)) continue
            if (s.correct > before) return true
            if (solve(s, total, before)) return true
            s.takeBack(s.chain.first().first == i)
        }
        return false
    }

    @Test fun dominoesAlwaysChain() {
        for (d in 1..10) {
            val s = DominoChainSession(d, Random(d.toLong()), FakeClock())
            repeat(20) {
                val q = s.current
                val keys = q.dominoes.map { minOf(it.first, it.second) to maxOf(it.first, it.second) }
                assertEquals(keys.size, keys.toSet().size)
                val before = s.correct
                assertTrue(solve(s, q.dominoes.size, before), "d=$d ${q.dominoes}")
                assertEquals(before + 1, s.correct)
            }
        }
    }

    @Test fun busyDayHasOneAnswer() {
        for (d in 1..10) {
            val s = BusyDaySession(d, Random(d * 3L), FakeClock())
            repeat(15) {
                val q = s.current
                val fits = BusyDaySession.permutations(q.slots.size).filter { o -> q.rules.all { BusyDaySession.holds(it, o, q.morning) } }
                assertEquals(1, fits.size, "d=$d")
                val before = s.correct
                fits[0].forEachIndexed { slot, e -> s.pick(e); s.tapSlot(slot) }
                assertTrue(s.check())
                assertEquals(before + 1, s.correct)
            }
        }
    }

    @Test fun busyDayWrongPlanShowsBrokenRulesThenMisses() {
        val s = BusyDaySession(5, Random(9), FakeClock())
        val q = s.current
        val wrong = BusyDaySession.permutations(q.slots.size).first { o -> !q.rules.all { BusyDaySession.holds(it, o, q.morning) } }
        wrong.forEachIndexed { slot, e -> s.pick(e); s.tapSlot(slot) }
        assertFalse(s.check())
        assertTrue(s.broken.isNotEmpty())
        assertEquals(0, s.mistakes)
        assertFalse(s.check())
        assertEquals(1, s.mistakes)
    }

    @Test fun trainsGoHomeWhenSwitchedWell() {
        for (d in listOf(1, 5, 10)) {
            val clock = FakeClock()
            val s = TrainSwitchSession(d, Random(d.toLong()), clock)
            while (clock.mono < s.type.durationMs) {
                val lead = s.trains.filter { it.station < 0 }.maxByOrNull { it.y }
                if (lead != null) {
                    val target = s.stations.indexOf(lead.color)
                    for (i in s.switches.indices) if (s.switches[i] != (i == target)) s.toggle(i)
                }
                clock.advance(16)
                s.update()
            }
            assertTrue(s.correct >= 8, "d=$d correct=${s.correct}")
            assertTrue(s.correct > s.mistakes * 3, "d=$d ${s.correct} vs ${s.mistakes}")
        }
    }

    @Test fun trainsWithNoSwitchesReachTheLastStation() {
        val clock = FakeClock()
        val s = TrainSwitchSession(3, Random(2), clock)
        clock.advance(s.type.durationMs)
        s.update()
        assertTrue(s.correct + s.mistakes > 5)
    }

    @Test fun heldPlanesWaitUntilFuelRunsOut() {
        val clock = FakeClock()
        val s = SkyControlSession(4, Random(3), clock)
        clock.advance(1000); s.update()
        val p = s.planes.first()
        s.tap(p.id)
        val flown = p.flown
        clock.advance(s.fuelMs / 2); s.update()
        assertEquals(flown, p.flown)
        assertTrue(p.held)
        clock.advance(s.fuelMs); s.update()
        assertFalse(p.held)
        s.tap(p.id)
        assertFalse(p.held, "no fuel left to hold again")
        clock.advance(s.type.durationMs); s.update()
        assertTrue(s.correct + s.mistakes > 3)
        s.finish()
    }
}
