package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.CoinCountSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class CoinCountSessionTest {

    @Test
    fun optionsAreDistinctAndContainTheTotal() {
        for (d in 1..10) {
            val s = CoinCountSession(d, Random(d * 3L), FakeClock())
            assertEquals(3 + (d - 1) * 5 / 9, s.coinCount)
            repeat(30) {
                val q = s.current
                assertEquals(s.coinCount, q.coins.size)
                assertEquals(4, q.totals.toSet().size)
                assertEquals(q.total, q.totals[q.answerIndex])
                assertTrue(q.totals.all { it > 0 })
                if (d < 4) assertTrue(q.coins.all { it <= 10 })
                if (d < 6) assertEquals(q.coins.sortedDescending(), q.coins)
                s.answer(q.answerIndex)
            }
        }
        assertEquals(8, CoinCountSession(10, Random(1), FakeClock()).coinCount)
    }

    @Test
    fun scoring() {
        val s = CoinCountSession(3, Random(2), FakeClock())
        // 30 s round: 18 right is the same pace as 6 in 10 s.
        repeat(18) { s.answer(s.current.answerIndex) }
        val r = s.finish()
        assertEquals(18, r.correct)
        assertEquals(1.0, r.performance)
    }
}
