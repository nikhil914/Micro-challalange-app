package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** One pile of coins and four candidate totals. */
data class CoinCountQuestion(
    /** Face values, in the order they are drawn. */
    val coins: List<Int>,
    val totals: List<Int>,
    override val answerIndex: Int,
) : QuizQuestion {
    val total: Int get() = coins.sum()
    override val options: List<String> get() = totals.map { it.toString() }
}

/**
 * Coin Count: a handful of coins is shown; tap the total. Distractors are close
 * (one coin off, or a near sum), so the count has to be right.
 *
 * Difficulty: coins per pile grows from 3 to 8; low levels use 1, 2, 5 and 10 sorted
 * biggest first, from level 4 the 20 and 50 coins join and from level 6 the pile is unsorted.
 */
class CoinCountSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<CoinCountQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.COIN_COUNT
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 6.0

    /** Coins per pile. */
    val coinCount: Int = 3 + (this.difficulty - 1) * 5 / 9

    private val faces: List<Int> = if (this.difficulty >= 4) FACES else FACES.take(4)

    override fun generate(): CoinCountQuestion {
        val raw = List(coinCount) { faces[random.nextInt(faces.size)] }
        val coins = if (difficulty >= 6) raw else raw.sortedDescending()
        val total = coins.sum()
        val distractors = mutableSetOf<Int>()
        // "One coin missed / counted twice" errors first, then small slips.
        val candidates = (coins.distinct().flatMap { listOf(total - it, total + it) } +
            listOf(total - 1, total + 1, total - 10, total + 10, total + 2, total - 2))
            .filter { it > 0 && it != total }
            .distinct()
            .shuffled(random)
        for (c in candidates) {
            if (distractors.size == 3) break
            distractors += c
        }
        var extra = 3
        while (distractors.size < 3) { distractors += total + extra; extra++ }
        val totals = (distractors.toList() + total).shuffled(random)
        return CoinCountQuestion(coins, totals, totals.indexOf(total))
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct piles · ${(accuracy * 100).toInt()}% accurate"

    companion object {
        val FACES = listOf(1, 2, 5, 10, 20, 50)
    }
}
