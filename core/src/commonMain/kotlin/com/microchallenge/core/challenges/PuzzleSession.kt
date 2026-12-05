package com.microchallenge.core.challenges

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.UNTIMED_CAP_MS

/**
 * A puzzle with no countdown. The host shows a count-up clock plus Hint and Give up
 * buttons, and ends the round when [isComplete] turns true (solved or given up).
 */
interface UntimedPuzzle {
    /** True once the puzzle is solved. */
    val solved: Boolean

    /** True once the player gave up. */
    val gaveUp: Boolean

    /** Moves made so far (what counts as a move is defined by each game). */
    val moves: Int

    /** Moves an expert needs. Scores compare [moves] against this. */
    val par: Int

    /** Hints taken so far. */
    val hintsUsed: Int

    /** True when [hint] can help right now. */
    val canHint: Boolean

    /** Applies one helpful step (fills a cell, makes the best move). Returns false when it could not. */
    fun hint(): Boolean

    /** Ends the round unsolved. */
    fun giveUp()
}

/**
 * Shared bookkeeping and scoring for [UntimedPuzzle] games.
 *
 * Score: a solved puzzle earns up to 690 points times the difficulty bonus (so 1000 at level 10).
 * That is scaled by move efficiency (par / moves, never below [MIN_EFFICIENCY]), by hints
 * (each costs [HINT_COST] of the score, never below [MIN_HINT_FACTOR]) and, only a little, by
 * pace: finishing within [calmMs] keeps the full score, slower solves lose at most 15 %.
 * Unsolved or given-up puzzles score 0.
 */
abstract class PuzzleSession(
    final override val type: ChallengeType,
    difficulty: Int,
    private val clock: Clock,
) : ChallengeSession, UntimedPuzzle {

    final override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()
    private var endMs: Long = -1L

    final override var solved: Boolean = false
        private set

    final override var gaveUp: Boolean = false
        private set

    final override var moves: Int = 0
        private set

    final override var hintsUsed: Int = 0
        private set

    final override val isComplete: Boolean get() = solved || gaveUp

    /** False once the round is over: inputs should be ignored. */
    val isActive: Boolean get() = !isComplete && elapsedMs() < UNTIMED_CAP_MS

    override val canHint: Boolean get() = isActive

    /** Play time so far (frozen once the puzzle ends). */
    fun elapsedMs(): Long = (if (endMs >= 0) endMs else clock.monotonicMs()) - startMs

    /** A solve within this time keeps the full pace factor. */
    protected open val calmMs: Long get() = 60_000L + par * 6_000L

    /** Call after every player move. */
    protected fun countMove() {
        moves++
    }

    /** Call when a hint was applied. */
    protected fun countHint() {
        hintsUsed++
    }

    /** Call when the board is solved. */
    protected fun markSolved() {
        if (isComplete) return
        solved = true
        endMs = clock.monotonicMs()
    }

    override fun giveUp() {
        if (isComplete) return
        gaveUp = true
        endMs = clock.monotonicMs()
    }

    /** Extra words for the result line, e.g. "6x6". */
    protected open fun detailExtra(): String = ""

    override fun finish(): ChallengeResult {
        val duration = elapsedMs().coerceIn(0L, UNTIMED_CAP_MS)
        if (!solved) {
            return ChallengeResult(
                type = type, score = 0, performance = 0.0, difficulty = difficulty,
                correct = 0, mistakes = if (gaveUp) 1 else 0, durationMs = duration,
                detail = if (gaveUp) "Gave up after ${formatClock(duration)}" else "Not solved",
            )
        }
        val efficiency = if (moves == 0) 1.0 else (par.toDouble() / moves).coerceIn(MIN_EFFICIENCY, 1.0)
        val hintFactor = (1.0 - HINT_COST * hintsUsed).coerceAtLeast(MIN_HINT_FACTOR)
        val pace = 1.0 - PACE_SHARE * (1.0 - (calmMs.toDouble() / duration.coerceAtLeast(1L)).coerceAtMost(1.0))
        val quality = efficiency * hintFactor
        val raw = MAX_BASE * quality * pace * Scoring.difficultyBonus(difficulty)
        val detail = buildString {
            append("Solved in ").append(formatClock(duration))
            append(" · ").append(moves).append(if (moves == 1) " move" else " moves")
            if (hintsUsed > 0) append(" · ").append(hintsUsed).append(if (hintsUsed == 1) " hint" else " hints")
            val extra = detailExtra()
            if (extra.isNotEmpty()) append(" · ").append(extra)
        }
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = (quality * pace).coerceIn(0.0, 1.0),
            difficulty = difficulty,
            correct = 1,
            mistakes = (moves - par).coerceAtLeast(0) + hintsUsed,
            durationMs = duration,
            detail = detail,
        )
    }

    companion object {
        /** Best possible score before the difficulty bonus (x1.45 at level 10 gives 1000). */
        const val MAX_BASE = 690.0
        const val MIN_EFFICIENCY = 0.35
        const val HINT_COST = 0.2
        const val MIN_HINT_FACTOR = 0.3
        const val PACE_SHARE = 0.15

        /** "1:05" style play time. */
        fun formatClock(ms: Long): String {
            val total = (ms / 1000).coerceAtLeast(0)
            val m = total / 60
            val s = total % 60
            return "$m:${s.toString().padStart(2, '0')}"
        }
    }
}
