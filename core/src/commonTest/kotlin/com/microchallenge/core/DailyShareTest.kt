package com.microchallenge.core

import com.microchallenge.core.engine.DailyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyShareTest {
    @Test fun numbersDaysFromTheFirstDaily() {
        assertEquals(1, DailyShare.number(DailyShare.FIRST_DAY))
        assertEquals(7, DailyShare.number(DailyShare.FIRST_DAY + 6))
        assertEquals(1, DailyShare.number(DailyShare.FIRST_DAY - 30))
    }

    @Test fun cardShowsResultWithoutTheGame() {
        val text = DailyShare.text(DailyShare.FIRST_DAY + 6, score = 812, stars = 2, streak = 12)
        assertEquals(
            """
            MicroMind Daily #7
            ⭐⭐☆ 812/1000
            🟩🟩🟩🟩🟩🟩🟩🟩⬛⬛
            🔥 12-day streak
            ${DailyShare.STORE_URL}
            """.trimIndent(),
            text,
        )
    }

    @Test fun shortStreakIsLeftOutAndValuesAreClamped() {
        val text = DailyShare.text(DailyShare.FIRST_DAY, score = 1_200, stars = 5, streak = 1)
        assertFalse("streak" in text)
        assertTrue("⭐⭐⭐ 1000/1000" in text)
        assertTrue("🟩".repeat(10) in text)
    }
}
