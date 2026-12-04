package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * One trial of [SymbolKeySession]. [key] holds the symbol for each digit (key[0] is the symbol
 * of digit 1), [symbol] is the one to decode, and the right answer is its digit.
 * Symbols are ids 0..7 that the UI draws as icons.
 */
data class SymbolKeyTrial(
    val key: List<Int>,
    val symbol: Int,
) : QuizQuestion {
    override val answerIndex: Int get() = key.indexOf(symbol)
    override val options: List<String> get() = List(key.size) { "${it + 1}" }
}

/**
 * Symbol Key: a key pairs each symbol with a digit. One symbol shows at a time; tap its digit.
 *
 * Difficulty: 4 symbols on levels 1-3, 6 on levels 4-6, 8 from level 7. From level 8 the key
 * is dealt again every [reshuffleEvery] answers, so it cannot be learned once and forgotten.
 */
class SymbolKeySession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<SymbolKeyTrial>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.SYMBOL_KEY
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 10.0

    val symbolCount: Int = when {
        this.difficulty >= 7 -> 8
        this.difficulty >= 4 -> 6
        else -> 4
    }

    /** Answers between new keys, or 0 when the key never changes. */
    val reshuffleEvery: Int = if (this.difficulty >= 8) 6 else 0

    private var key: List<Int> = dealKey()
    private var generated = 0
    private var lastSymbol = -1

    private fun dealKey(): List<Int> = (0 until SYMBOLS).shuffled(random).take(symbolCount)

    override fun generate(): SymbolKeyTrial {
        if (reshuffleEvery > 0 && generated > 0 && generated % reshuffleEvery == 0) key = dealKey()
        generated++
        var s: Int
        do { s = key[random.nextInt(key.size)] } while (s == lastSymbol)
        lastSymbol = s
        return SymbolKeyTrial(key, s)
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct decoded · ${(accuracy * 100).toInt()}% accurate"

    companion object {
        /** Distinct symbols the UI can draw. */
        const val SYMBOLS = 8
    }
}
