package com.microchallenge.app.ui.design

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EncouragementTest {
    @Test fun neverShowsTheSameLineTwiceInARow() {
        val random = Random(7)
        var previous = Encouragement.next(random)
        repeat(500) {
            val line = Encouragement.next(random)
            assertNotEquals(previous, line)
            previous = line
        }
    }

    @Test fun usesEveryLineBeforeRepeatingAny() {
        val random = Random(11)
        // Finish whatever round earlier calls left open, then check one full round.
        val n = Encouragement.lines.size
        repeat(n * 2) { Encouragement.next(random) }
        val round = List(n) { Encouragement.next(random) }
        assertEquals(n, round.toSet().size)
    }
}
