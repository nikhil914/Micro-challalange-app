package com.microchallenge.core.engine

/**
 * Daily challenge stats, like a daily word game's stats screen: how many Dailies were
 * played, the average, how the stars spread, and the Daily streak. Past Dailies played
 * from the archive count as played, so a gap filled later joins the streak back up.
 */
data class DailyStats(
    val played: Int,
    val average: Int,
    /** Plays with 0, 1, 2 and 3 stars. */
    val stars: List<Int>,
    /** Consecutive days with a Daily, ending today (or yesterday while today's is still open). */
    val currentStreak: Int,
    val bestStreak: Int,
) {
    companion object {
        private val STAR_TIERS = listOf(300, 600, 850)

        fun from(scores: Map<Long, Int>, today: Long): DailyStats {
            if (scores.isEmpty()) return DailyStats(0, 0, listOf(0, 0, 0, 0), 0, 0)
            val stars = MutableList(4) { 0 }
            scores.values.forEach { s -> stars[STAR_TIERS.count { s >= it }]++ }
            val days = scores.keys.sorted()
            var best = 1
            var run = 1
            for (i in 1 until days.size) {
                run = if (days[i] == days[i - 1] + 1) run + 1 else 1
                best = maxOf(best, run)
            }
            var end = if (today in scores) today else today - 1
            var current = 0
            while (end in scores) { current++; end-- }
            return DailyStats(
                played = scores.size,
                average = scores.values.sum() / scores.size,
                stars = stars,
                currentStreak = current,
                bestStreak = best,
            )
        }
    }
}
