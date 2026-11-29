package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** One claim, e.g. "7 × 8 = 54". Options are always ["Wrong", "Right"]. */
data class RightOrWrongQuestion(
    val expression: String,
    val shown: Int,
    val actual: Int,
) : QuizQuestion {
    val isTrue: Boolean get() = shown == actual
    override val options: List<String> get() = OPTIONS
    override val answerIndex: Int get() = if (isTrue) 1 else 0

    companion object {
        val OPTIONS = listOf("Wrong", "Right")
    }
}

/**
 * Right or Wrong: a fast true/false spin on Math Sprint. A finished sum is shown; say
 * whether it is right. False sums are only a little off, so they must really be checked.
 *
 * Difficulty: 1-2 small + and −, 3-5 adds × tables, 6-8 two-digit sums and ÷,
 * 9-10 three-term sums. Higher levels also use nastier near-misses (off by 1 or by 10).
 */
class RightOrWrongSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<RightOrWrongQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.RIGHT_OR_WRONG
    override val pointsPerCorrect: Double = 55.0
    override val pointsPerMistake: Double = 70.0
    override val targetCorrect: Double = 14.0

    override fun generate(): RightOrWrongQuestion {
        val (expr, actual) = expression()
        val showTrue = random.nextBoolean()
        val shown = if (showTrue) actual else nearMiss(actual)
        return RightOrWrongQuestion(expr, shown, actual)
    }

    private fun expression(): Pair<String, Int> {
        val d = difficulty
        val kinds = when {
            d <= 2 -> 2
            d <= 5 -> 3
            d <= 8 -> 4
            else -> 5
        }
        return when (random.nextInt(kinds)) {
            0 -> { val a = num(); val b = num(); "$a + $b" to a + b }
            1 -> { val b = num(); val a = b + num(); "$a − $b" to a - b }
            2 -> { val a = (2..if (d >= 6) 12 else 9).pick(); val b = (2..if (d >= 6) 12 else 9).pick(); "$a × $b" to a * b }
            3 -> { val b = (2..9).pick(); val q = (2..12).pick(); "${b * q} ÷ $b" to q }
            else -> {
                val a = (2..9).pick(); val b = (2..9).pick(); val c = (2..minOf(20, a * b)).pick()
                if (random.nextBoolean()) "$a × $b + $c" to a * b + c else "$a × $b − $c" to a * b - c
            }
        }
    }

    private fun num(): Int = when {
        difficulty <= 2 -> (1..9).pick()
        difficulty <= 5 -> (2..20).pick()
        else -> (10..60).pick()
    }

    private fun nearMiss(actual: Int): Int {
        val offsets = when {
            difficulty <= 3 -> listOf(-3, -2, 2, 3, 4)
            difficulty <= 6 -> listOf(-2, -1, 1, 2, 10)
            else -> listOf(-1, 1, -10, 10, 2)
        }
        val v = actual + offsets[random.nextInt(offsets.size)]
        return if (v < 0) actual + 1 else v
    }
}
