package com.microchallenge.core

import com.microchallenge.core.text.formatFixed
import com.microchallenge.core.text.roundHalfUp
import kotlin.test.Test
import kotlin.test.assertEquals

class NumbersTest {
    @Test
    fun roundHalfUpMatchesJvmMathRound() {
        assertEquals(3L, roundHalfUp(2.5))
        assertEquals(2L, roundHalfUp(2.4999))
        assertEquals(-2L, roundHalfUp(-2.5))
        assertEquals(-3L, roundHalfUp(-2.51))
        assertEquals(0L, roundHalfUp(0.0))
    }

    @Test
    fun formatFixedPadsAndRounds() {
        assertEquals("3.0", formatFixed(3.0, 1))
        assertEquals("9.9", formatFixed(9.94, 1))
        assertEquals("10.0", formatFixed(9.96, 1))
        assertEquals("1.05", formatFixed(1.049, 2))
        assertEquals("0.07", formatFixed(0.07, 2))
        assertEquals("-1.5", formatFixed(-1.5, 1))
        assertEquals("0.0", formatFixed(-0.01, 1))
        assertEquals("12", formatFixed(12.4, 0))
        assertEquals("2.5", formatFixed(2.5f, 1))
    }
}
