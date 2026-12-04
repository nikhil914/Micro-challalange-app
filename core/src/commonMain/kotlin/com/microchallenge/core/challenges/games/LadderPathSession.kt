package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * One ladder of [LadderPathSession]. [rungs] lists the rungs from top to bottom; a rung
 * value j joins rail j and rail j + 1. A token starts at the top of [start] and moves down;
 * every rung it meets carries it across to the other rail. The answer is the rail it ends on.
 */
data class Ladder(
    val rails: Int,
    val rungs: List<Int>,
    val start: Int,
) : QuizQuestion {
    /** Rail the token is on after each rung (size rungs + 1, first is [start]). */
    val path: List<Int> get() = rungs.runningFold(start) { lane, j ->
        when (j) {
            lane -> lane + 1
            lane - 1 -> lane - 1
            else -> lane
        }
    }
    val end: Int get() = path.last()
    override val answerIndex: Int get() = end
    override val options: List<String> get() = List(rails) { "${'A' + it}" }
}

/**
 * Ladder Path: vertical rails joined by rungs. Follow the marked rail down, crossing every rung
 * you meet, and tap the letter where you land.
 *
 * Difficulty: 3 rails on levels 1-3, 4 on levels 4-7, 5 from level 8; rungs grow from 3 to 10.
 */
class LadderPathSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<Ladder>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.LADDER_PATH
    override val pointsPerCorrect: Double = 120.0
    override val targetCorrect: Double = 5.0

    val rails: Int = when {
        this.difficulty >= 8 -> 5
        this.difficulty >= 4 -> 4
        else -> 3
    }
    val rungCount: Int = 3 + (this.difficulty - 1) * 7 / 9

    override fun generate(): Ladder {
        // Rungs right below each other on the same pair cancel out; avoid that.
        var ladder: Ladder
        var tries = 0
        do {
            val rungs = mutableListOf<Int>()
            while (rungs.size < rungCount) {
                val j = random.nextInt(rails - 1)
                if (rungs.lastOrNull() != j) rungs += j
            }
            ladder = Ladder(rails, rungs, random.nextInt(rails))
            tries++
            // The token should actually travel: it crosses at least two rungs.
        } while (tries < 20 && ladder.path.zipWithNext().count { (a, b) -> a != b } < 2)
        return ladder
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct ladders · ${(accuracy * 100).toInt()}% accurate"
}
