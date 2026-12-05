package com.microchallenge.core.model

/** Length of a quick round (speed and reflex games), in milliseconds. */
const val CHALLENGE_DURATION_MS: Long = 10_000L

/** Length of a long round (puzzle, memory and thinking games), in milliseconds. */
const val LONG_CHALLENGE_DURATION_MS: Long = 30_000L

/** Length of a one-minute round (long, multi-step games), in milliseconds. */
const val MINUTE_CHALLENGE_DURATION_MS: Long = 60_000L

/** Length of a 90-second round (the longest timed games), in milliseconds. */
const val EXTENDED_CHALLENGE_DURATION_MS: Long = 90_000L

/**
 * Safety cap for untimed puzzles. The player sees no countdown; a round left open this
 * long (an hour of play time, pauses excluded) simply ends unsolved.
 */
const val UNTIMED_CAP_MS: Long = 3_600_000L

/**
 * Outcome of one play. [score] is normalised to 0..1000 so different
 * challenges can share streak, rating and daily-total logic.
 *
 * @param performance 0.0..1.0 quality of the run, fed to the difficulty rating.
 */
data class ChallengeResult(
    val type: ChallengeType,
    val score: Int,
    val performance: Double,
    val difficulty: Int,
    val correct: Int,
    val mistakes: Int,
    val durationMs: Long,
    val detail: String = "",
    val timestampMs: Long = 0L,
) {
    init {
        require(score in 0..1000) { "score must be 0..1000, was $score" }
        require(performance in 0.0..1.0) { "performance must be 0..1, was $performance" }
    }
}
