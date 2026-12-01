package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** The four signs, in the order the buttons show them. */
enum class MathSign(val symbol: String) {
    PLUS("+"), MINUS("−"), TIMES("×"), DIVIDE("÷");

    /** Exact result, or null when it would not be a whole number. */
    fun apply(a: Int, b: Int): Int? = when (this) {
        PLUS -> a + b
        MINUS -> a - b
        TIMES -> a * b
        DIVIDE -> if (b != 0 && a % b == 0) a / b else null
    }
}

/**
 * One puzzle: `numbers[0] ? numbers[1] (? numbers[2]) = result`. With three numbers the
 * normal order of operations applies (× and ÷ before + and −).
 */
data class MissingSignQuestion(
    val numbers: List<Int>,
    val result: Int,
    /** The right signs, one per gap. */
    val signs: List<MathSign>,
    /** Candidate sign sets, one per button. */
    val choices: List<List<MathSign>>,
    override val answerIndex: Int,
) : QuizQuestion {
    override val options: List<String> get() = choices.map { c -> c.joinToString(" ") { it.symbol } }
}

/**
 * Missing Sign: a sum with its operator blanked out. Tap the sign that makes it true.
 *
 * Difficulty: 1-2 only + and − with small numbers, 3-4 adds ×, 5-7 adds ÷ and larger
 * numbers, 8-10 two gaps (four candidate sign pairs). The right answer is always unique.
 */
class MissingSignSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<MissingSignQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.MISSING_SIGN
    override val pointsPerCorrect: Double = 75.0
    override val targetCorrect: Double = if (this.difficulty >= 8) 6.0 else 10.0

    private val allowed: List<MathSign> = when {
        this.difficulty <= 2 -> listOf(MathSign.PLUS, MathSign.MINUS)
        this.difficulty <= 4 -> listOf(MathSign.PLUS, MathSign.MINUS, MathSign.TIMES)
        else -> MathSign.entries
    }

    override fun generate(): MissingSignQuestion =
        if (difficulty >= 8) twoGaps() else oneGap()

    private fun maxOperand(): Int = when {
        difficulty <= 2 -> 9
        difficulty <= 4 -> 12
        difficulty <= 6 -> 20
        else -> 30
    }

    private fun oneGap(): MissingSignQuestion {
        while (true) {
            val sign = allowed[random.nextInt(allowed.size)]
            val (a, b) = operands(sign)
            val r = sign.apply(a, b) ?: continue
            // Unique: no other sign may give the same result.
            if (MathSign.entries.count { it.apply(a, b) == r } != 1) continue
            val choices = MathSign.entries.map { listOf(it) }
            return MissingSignQuestion(listOf(a, b), r, listOf(sign), choices, sign.ordinal)
        }
    }

    private fun operands(sign: MathSign): Pair<Int, Int> {
        val max = maxOperand()
        return when (sign) {
            MathSign.PLUS -> (1..max).pick() to (1..max).pick()
            MathSign.MINUS -> { val b = (1..max).pick(); (b + (0..max).pick()) to b }
            MathSign.TIMES -> (2..minOf(12, max)).pick() to (2..minOf(12, max)).pick()
            MathSign.DIVIDE -> { val b = (2..minOf(12, max)).pick(); (b * (2..minOf(12, max)).pick()) to b }
        }
    }

    private fun twoGaps(): MissingSignQuestion {
        while (true) {
            val nums = List(3) { (2..12).pick() }
            val signs = List(2) { MathSign.entries[random.nextInt(4)] }
            val r = evaluate(nums, signs) ?: continue
            if (r < 0) continue
            val all = MathSign.entries.flatMap { x -> MathSign.entries.map { y -> listOf(x, y) } }
            val matching = all.count { evaluate(nums, it) == r }
            if (matching != 1) continue
            // Distractors: other pairs that give a different (or no) whole result.
            val wrong = all.filter { it != signs }.shuffled(random).take(3)
            val choices = (wrong + listOf(signs)).shuffled(random)
            return MissingSignQuestion(nums, r, signs, choices, choices.indexOf(signs))
        }
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct solved · ${(accuracy * 100).toInt()}% accurate"

    companion object {
        /** `a s1 b s2 c` with × and ÷ first; null when a division is not exact. */
        fun evaluate(nums: List<Int>, signs: List<MathSign>): Int? {
            if (signs.size == 1) return signs[0].apply(nums[0], nums[1])
            val (a, b, c) = nums
            val (s1, s2) = signs
            val s2First = (s2 == MathSign.TIMES || s2 == MathSign.DIVIDE) &&
                (s1 == MathSign.PLUS || s1 == MathSign.MINUS)
            return if (s2First) {
                val bc = s2.apply(b, c) ?: return null
                s1.apply(a, bc)
            } else {
                val ab = s1.apply(a, b) ?: return null
                s2.apply(ab, c)
            }
        }
    }
}
