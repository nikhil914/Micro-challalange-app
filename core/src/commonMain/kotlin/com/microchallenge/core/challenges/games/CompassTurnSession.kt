package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** A turn in [CompassTurnSession]: quarter turns clockwise (1 right, 3 left, 2 about-face). */
enum class Turn(val quarters: Int, val label: String, val spoken: String) {
    RIGHT(1, "R", "turn right"),
    LEFT(3, "L", "turn left"),
    BACK(2, "U", "turn around"),
}

/**
 * One puzzle: start facing [start] (0 = North, 1 = East, 2 = South, 3 = West), make the
 * [turns], and say where you face now. The buttons are always N, E, S, W.
 */
data class CompassPuzzle(val start: Int, val turns: List<Turn>) : QuizQuestion {
    val end: Int get() = (start + turns.sumOf { it.quarters }) % 4
    override val answerIndex: Int get() = end
    override val options: List<String> get() = DIRECTIONS

    companion object {
        val DIRECTIONS = listOf("N", "E", "S", "W")
        val NAMES = listOf("North", "East", "South", "West")
    }
}

/**
 * Compass Turns: you face a direction and follow a list of turns. Which way do you face at
 * the end?
 *
 * Difficulty: 2 turns at level 1 up to 6 at level 10; "turn around" joins from level 5.
 */
class CompassTurnSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<CompassPuzzle>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.COMPASS_TURN
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 6.0

    val turnCount: Int = 2 + (this.difficulty - 1) * 4 / 9
    private val allowed: List<Turn> = if (this.difficulty >= 5) Turn.entries else listOf(Turn.RIGHT, Turn.LEFT)

    override fun generate(): CompassPuzzle {
        var p: CompassPuzzle
        var tries = 0
        do {
            p = CompassPuzzle(random.nextInt(4), List(turnCount) { allowed[random.nextInt(allowed.size)] })
            tries++
        } while (tries < 10 && p.end == p.start) // ending where you began is too easy to guess
        return p
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct right · ${(accuracy * 100).toInt()}% accurate"
}
