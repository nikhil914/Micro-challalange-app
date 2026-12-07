package com.microchallenge.core.engine

/**
 * When to ask the OS for its store review card: once per install, right after a good
 * win, and only once the player has seen enough of the game to judge it. Never on a
 * result that already has its own celebration (rank up, streak milestone).
 */
object ReviewGate {
    /** Plays before the card may be asked for. */
    const val MIN_PLAYS = 10

    /** A "Clutch" result or better counts as a good win. */
    const val MIN_SCORE = 700

    fun shouldAsk(
        alreadyAsked: Boolean,
        totalPlays: Int,
        score: Int,
        isBest: Boolean,
        previousBest: Int,
        rankedUp: Boolean,
        streakMilestone: Int,
    ): Boolean {
        if (alreadyAsked || totalPlays < MIN_PLAYS || rankedUp || streakMilestone > 0) return false
        return score >= MIN_SCORE || (isBest && previousBest > 0)
    }
}
