package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * One card in the stream. [symbol] indexes the UI's symbol set. Warm-up cards (the first
 * [MatchBackSession.back] ones) have a single "Next" option; the rest offer ["New", "Match"].
 */
data class MatchBackQuestion(
    val position: Int,
    val symbol: Int,
    val isMatch: Boolean,
    override val scored: Boolean,
) : QuizQuestion {
    override val options: List<String> get() = if (scored) OPTIONS else WARMUP
    override val answerIndex: Int get() = if (!scored || !isMatch) 0 else 1

    companion object {
        val OPTIONS = listOf("New", "Match")
        val WARMUP = listOf("Next")
    }
}

/**
 * Match Back (n-back): symbols arrive one at a time. Say whether each one matches the
 * symbol [back] steps earlier.
 *
 * Difficulty: 1-back at levels 1-3, 2-back at 4-7, 3-back at 8-10. More symbols at higher
 * levels and, from level 5, "lures" that match a different step back.
 */
class MatchBackSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<MatchBackQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.MATCH_BACK
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 10.0

    /** How many steps back to compare with. */
    val back: Int = when {
        this.difficulty <= 3 -> 1
        this.difficulty <= 7 -> 2
        else -> 3
    }

    /** Distinct symbols in play. */
    val symbolCount: Int = 5 + this.difficulty / 3

    private val history = mutableListOf<Int>()

    override fun generate(): MatchBackQuestion {
        val pos = history.size
        if (pos < back) {
            val s = freshSymbol()
            history += s
            return MatchBackQuestion(pos, s, isMatch = false, scored = false)
        }
        val target = history[pos - back]
        val match = random.nextInt(100) < MATCH_PERCENT
        val symbol = when {
            match -> target
            difficulty >= 5 && random.nextInt(100) < LURE_PERCENT -> lure(target) ?: other(target)
            else -> other(target)
        }
        history += symbol
        return MatchBackQuestion(pos, symbol, symbol == target, scored = true)
    }

    private fun freshSymbol(): Int {
        var s: Int
        do { s = random.nextInt(symbolCount) } while (s == history.lastOrNull())
        return s
    }

    /** A symbol that matches one step closer or further back, but not [back] itself. */
    private fun lure(target: Int): Int? {
        val pos = history.size
        val options = listOf(back - 1, back + 1).filter { it >= 1 && pos - it >= 0 }
            .map { history[pos - it] }.filter { it != target }
        return options.randomOrNull(random)
    }

    private fun other(target: Int): Int {
        var s: Int
        do { s = random.nextInt(symbolCount) } while (s == target)
        return s
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$back-back · $correct right · ${(accuracy * 100).toInt()}%"

    companion object {
        const val MATCH_PERCENT = 35
        const val LURE_PERCENT = 40
    }
}
