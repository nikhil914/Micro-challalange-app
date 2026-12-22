package com.microchallenge.core.engine

import com.microchallenge.core.store.KeyValueStore
import com.microchallenge.core.store.ProgressRepository

/**
 * What the home-screen widget shows, read from saved progress so the platform widget can
 * render it with the app closed: the streak, and today's Daily as ready or done.
 */
object HomeWidget {
    data class Snapshot(
        val streak: Int,
        val dailyTitle: String,
        /** Today's Daily score, or null while it is still to play. */
        val dailyScore: Int?,
        /** "60s", "No limit"... */
        val dailyTime: String,
    ) {
        val dailyDone: Boolean get() = dailyScore != null

        /** Second line under the Daily's name. */
        val status: String get() = dailyScore?.let { "Done  ${stars(it)}  $it" } ?: "Ready  ·  $dailyTime"

        /** Label on the widget's button. */
        val action: String get() = if (dailyDone) "Play more" else "Play"
    }

    fun snapshot(store: KeyValueStore, today: Long): Snapshot {
        val repo = ProgressRepository(store)
        val daily = ChallengePicker.dailyType(today)
        return Snapshot(
            streak = StreakTracker.displayed(repo.streak(), today),
            dailyTitle = daily.title,
            dailyScore = repo.dailyScore(today),
            dailyTime = daily.timeLabel,
        )
    }

    /** Three stars on the result-screen tiers (300 / 600 / 850), filled or hollow. */
    fun stars(score: Int): String {
        val n = STAR_TIERS.count { score >= it }
        return "★".repeat(n) + "☆".repeat(STAR_TIERS.size - n)
    }

    private val STAR_TIERS = listOf(300, 600, 850)
}
