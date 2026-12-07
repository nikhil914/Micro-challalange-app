package com.microchallenge.core.engine

/**
 * The text a player shares after the Daily challenge. Everyone gets the same Daily, so it
 * shows only the number, stars, a score bar and the streak: never the game or its content,
 * so a friend who has not played yet sees no spoiler.
 */
object DailyShare {
    /** Epoch day of Daily #1: 1 December 2026. */
    const val FIRST_DAY = 20_788L

    const val STORE_URL = "https://play.google.com/store/apps/details?id=com.microchallenge.app"

    const val MAX_STARS = 3

    fun number(epochDay: Long): Long = (epochDay - FIRST_DAY + 1).coerceAtLeast(1)

    /**
     * @param score 0..1000.
     * @param stars 0..[MAX_STARS], from the same tiers as the result screen.
     * @param streak current day streak; left out below 2 days.
     */
    fun text(epochDay: Long, score: Int, stars: Int, streak: Int): String {
        val s = score.coerceIn(0, 1000)
        val filled = s / 100
        return buildString {
            appendLine("MicroMind Daily #${number(epochDay)}")
            appendLine("⭐".repeat(stars.coerceIn(0, MAX_STARS)) + "☆".repeat(MAX_STARS - stars.coerceIn(0, MAX_STARS)) + " $s/1000")
            appendLine("🟩".repeat(filled) + "⬛".repeat(10 - filled))
            if (streak >= 2) appendLine("🔥 $streak-day streak")
            append(STORE_URL)
        }
    }
}
