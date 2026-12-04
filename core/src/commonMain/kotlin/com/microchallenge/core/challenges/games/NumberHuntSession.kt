package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** One board of [NumberHuntSession]: the numbers on the grid (row-major) and the one to find. */
data class NumberHuntBoard(
    val numbers: List<Int>,
    val target: Int,
    override val answerIndex: Int,
) : QuizQuestion {
    override val options: List<String> get() = numbers.map { it.toString() }
}

/**
 * Number Hunt: a grid of numbers and one target. Find the target and tap it; a fresh
 * board appears right away. Each board is one question of a [QuizSession], with the
 * grid cells as the options.
 *
 * Difficulty: 12 cells (3 x 4) at level 1, 16 from level 3, 20 from level 5 and 24 from
 * level 8. Levels 1-3 use small numbers; from level 4 every number has two digits, and
 * from level 7 the board is seeded with look-alikes of the target (same digits swapped,
 * same tens, same units).
 */
class NumberHuntSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<NumberHuntBoard>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.NUMBER_HUNT
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 7.0
    override val pointsPerMistake: Double = 45.0

    val columns: Int = if (this.difficulty >= 3) 4 else 3
    val rows: Int = when {
        this.difficulty >= 8 -> 6
        this.difficulty >= 5 -> 5
        else -> 4
    }
    val cellCount: Int get() = columns * rows

    /** True when look-alikes of the target are planted on the board. */
    val decoys: Boolean = this.difficulty >= 7

    private val range: IntRange = if (this.difficulty >= 4) 10..99 else 1..(cellCount * 2 + 6)

    private var lastTarget = -1

    override fun generate(): NumberHuntBoard {
        var target: Int
        do { target = range.pick() } while (target == lastTarget || (decoys && target % 11 == 0))
        lastTarget = target
        val chosen = linkedSetOf(target)
        if (decoys) {
            val t = target / 10
            val u = target % 10
            val alike = buildList {
                add(u * 10 + t)
                for (k in 1..3) add(t * 10 + (u + k * 3) % 10)
                for (k in 1..3) add(((t + k * 2 - 1) % 9 + 1) * 10 + u)
            }.filter { it in range && it != target }.shuffled(random)
            for (a in alike) {
                if (chosen.size >= 1 + cellCount / 3) break
                chosen += a
            }
        }
        while (chosen.size < cellCount) chosen += range.pick()
        val numbers = chosen.toList().shuffled(random)
        return NumberHuntBoard(numbers, target, numbers.indexOf(target))
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No taps" else "$correct found · ${(accuracy * 100).toInt()}% accurate"
}
