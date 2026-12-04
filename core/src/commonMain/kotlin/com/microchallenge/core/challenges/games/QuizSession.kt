package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** One question of a [QuizSession]: the labels of the buttons and which one is right. */
interface QuizQuestion {
    val options: List<String>
    val answerIndex: Int

    /** False for warm-up items that only need acknowledging (they never count as right or wrong). */
    val scored: Boolean get() = true
}

/**
 * Shared engine for "answer as many as you can before time runs out" games: one question at a time,
 * a fixed set of buttons, a new question right after every answer.
 *
 * Subclasses only generate questions and pick the scoring constants. The first question is
 * generated lazily so subclass fields are ready when [generate] runs.
 */
abstract class QuizSession<Q : QuizQuestion>(
    difficulty: Int,
    protected val random: Random,
    protected val clock: Clock,
) : ChallengeSession {

    final override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    /** Points per right answer before the difficulty bonus. */
    protected abstract val pointsPerCorrect: Double

    /** Right answers per 10 s that count as a full-performance run (scores are paced to 10 s, see [ChallengeType.paceFactor]). */
    protected abstract val targetCorrect: Double

    /** Points taken off per wrong answer before the difficulty bonus. */
    protected open val pointsPerMistake: Double get() = pointsPerCorrect

    protected abstract fun generate(): Q

    private var _current: Q? = null

    /** The question on screen now. */
    val current: Q get() = _current ?: generate().also { _current = it }

    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set
    var streak: Int = 0
        private set
    var bestStreak: Int = 0
        private set

    /** Result of the last scored answer, null before the first one. */
    var lastAnswerCorrect: Boolean? = null
        private set

    /** The question the last answer was given to, for showing the right answer briefly. */
    var lastQuestion: Q? = null
        private set

    /** Increments on every accepted answer (scored or not); handy for de-duplicating taps. */
    var answeredCount: Int = 0
        private set

    override val isComplete: Boolean get() = false

    /** Length of this game's round (10 s or 30 s, see [ChallengeType.durationMs]). */
    protected val roundMs: Long get() = type.durationMs

    protected fun elapsedMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    /**
     * Pick option [index] of [current]. Returns true when right (warm-up items are always "right").
     * Ignored (returns false) after the round ends or for an index out of range.
     */
    fun answer(index: Int): Boolean {
        val q = current
        if (elapsedMs() >= roundMs || index !in q.options.indices) return false
        val ok = index == q.answerIndex
        if (q.scored) {
            if (ok) {
                correct++
                streak++
                bestStreak = maxOf(bestStreak, streak)
            } else {
                mistakes++
                streak = 0
            }
            lastAnswerCorrect = ok
        }
        lastQuestion = q
        answeredCount++
        _current = generate()
        return ok || !q.scored
    }

    protected open fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct right · ${(accuracy * 100).toInt()}% accurate"

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = (correct * pointsPerCorrect - mistakes * pointsPerMistake) * pace * Scoring.difficultyBonus(difficulty)
        val accuracy = Scoring.accuracy(correct, mistakes)
        val performance = ((correct * pace / targetCorrect) * accuracy * accuracy).coerceIn(0.0, 1.0)
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = performance,
            difficulty = difficulty,
            correct = correct,
            mistakes = mistakes,
            durationMs = elapsedMs(),
            detail = detail(accuracy),
            timestampMs = clock.wallMs(),
        )
    }

    protected fun IntRange.pick(): Int = random.nextInt(first, last + 1)
}
