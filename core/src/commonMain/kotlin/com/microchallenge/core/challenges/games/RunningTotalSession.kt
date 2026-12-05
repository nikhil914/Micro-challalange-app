package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

/** One round of [RunningTotalSession]: a start number, the steps that follow, and four totals. */
data class RunningRound(
    val start: Int,
    val steps: List<Int>,
    val choices: List<Int>,
) {
    val total: Int get() = start + steps.sum()
    val answerIndex: Int get() = choices.indexOf(total)

    /** What flashes on screen for item [i]: the start number, then "+3", "-2"... */
    fun itemLabel(i: Int): String = if (i == 0) "$start" else steps[i - 1].let { if (it < 0) "- ${-it}" else "+ $it" }
    val itemCount: Int get() = steps.size + 1
}

/**
 * Running Total: a number flashes, then a few "+n" / "-n" steps, one at a time. Keep the sum
 * in your head and tap the total when the choices appear. Then the next round starts.
 *
 * Difficulty: 2 steps at level 1 up to 5 at level 10, each shown for [stepMs] (800 ms down to
 * 530 ms). Levels 1-3 only add 1..5; levels 4-6 add or take away up to 9; from level 7 steps
 * go up to 15 and the start number is bigger.
 */
class RunningTotalSession(
    difficulty: Int,
    private val random: Random,
    private val clock: Clock,
) : ChallengeSession {

    enum class Phase { SHOW, ANSWER, GAP }

    override val type: ChallengeType = ChallengeType.RUNNING_TOTAL

    private val roundMs: Long get() = ChallengeType.RUNNING_TOTAL.durationMs
    override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    val stepCount: Int = 2 + (this.difficulty - 1) * 3 / 9
    val stepMs: Long = 800L - (this.difficulty - 1) * 30L

    /** Share of [stepMs] an item stays visible; the rest is blank so repeats are noticed. */
    private val visibleMs: Long = stepMs * 4 / 5

    var round: RunningRound = newRound()
        private set
    private var roundStartMs: Long = 0L

    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set

    /** Result of the last answer, null before the first one. */
    var lastCorrect: Boolean? = null
        private set

    /** The round that was last answered, to show its total during the gap. */
    var lastRound: RunningRound? = null
        private set

    /** Increments on every accepted answer. */
    var answeredCount: Int = 0
        private set

    override val isComplete: Boolean get() = false

    private fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    private fun newRound(): RunningRound {
        val (startRange, stepRange) = when {
            difficulty >= 7 -> 10..30 to 2..15
            difficulty >= 4 -> 5..20 to 1..9
            else -> 1..9 to 1..5
        }
        val start = random.nextInt(startRange.first, startRange.last + 1)
        var sum = start
        val steps = List(stepCount) {
            var s = random.nextInt(stepRange.first, stepRange.last + 1)
            if (difficulty >= 4 && random.nextBoolean() && sum - s >= 0) s = -s
            sum += s
            s
        }
        val total = sum
        val near = listOf(1, -1, 2, -2, 10, -10, 3, -3)
            .shuffled(random)
            .map { total + it }
            .filter { it >= 0 }
            .take(3)
        return RunningRound(start, steps, (near + total).shuffled(random))
    }

    private fun sinceRound(): Long = elapsed() - roundStartMs

    fun phase(): Phase {
        val t = sinceRound()
        return when {
            t < 0 -> Phase.GAP
            t < round.itemCount * stepMs -> Phase.SHOW
            else -> Phase.ANSWER
        }
    }

    /** Index of the item on screen now, or -1 when none is (gap, blank or answering). */
    fun visibleItem(): Int {
        if (phase() != Phase.SHOW) return -1
        val t = sinceRound()
        val i = (t / stepMs).toInt()
        return if (t - i * stepMs < visibleMs) i else -1
    }

    /** Items already shown (or showing) in this round; for progress dots. */
    fun itemsShown(): Int = when (phase()) {
        Phase.GAP -> 0
        Phase.ANSWER -> round.itemCount
        Phase.SHOW -> (sinceRound() / stepMs).toInt() + 1
    }

    /** Tap choice [index]. Only accepted while the choices are up. Returns true when right. */
    fun answer(index: Int): Boolean {
        if (elapsed() >= roundMs || phase() != Phase.ANSWER || index !in round.choices.indices) return false
        val ok = index == round.answerIndex
        if (ok) correct++ else mistakes++
        lastCorrect = ok
        lastRound = round
        answeredCount++
        round = newRound()
        roundStartMs = elapsed() + GAP_MS
        return ok
    }

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = (correct * 380.0 - mistakes * 120.0) * pace * Scoring.difficultyBonus(difficulty)
        val accuracy = Scoring.accuracy(correct, mistakes)
        val performance = ((correct * pace / 2.0) * accuracy).coerceIn(0.0, 1.0)
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = performance,
            difficulty = difficulty,
            correct = correct,
            mistakes = mistakes,
            durationMs = elapsed(),
            detail = if (correct + mistakes == 0) "No answers" else "$correct of ${correct + mistakes} totals right",
            timestampMs = clock.wallMs(),
        )
    }

    companion object {
        /** Pause after an answer before the next round's first number. */
        const val GAP_MS = 500L
    }
}
