package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Hide and Seek: a few icons sit on a grid for a moment, then hide. One icon is named at a
 * time; tap the square where it was. After a few questions a new layout appears.
 * Icons are ids 0..7 that the UI draws.
 *
 * Difficulty: 3 icons on a 3 x 3 grid at level 1, up to 7 icons on a 4 x 4 grid at level 10
 * (4 x 4 from level 4). Each layout asks about at most [asksPerLayout] of its icons.
 */
class HideSeekSession(
    difficulty: Int,
    private val random: Random,
    private val clock: Clock,
) : ChallengeSession {

    enum class Phase { STUDY, SEEK }

    /** Outcome of a [tap]. */
    enum class TapResult { CORRECT, WRONG, IGNORED }

    override val type: ChallengeType = ChallengeType.HIDE_SEEK

    private val roundMs: Long get() = ChallengeType.HIDE_SEEK.durationMs
    override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    val gridSize: Int = if (this.difficulty >= 4) 4 else 3
    val cellCount: Int get() = gridSize * gridSize
    val itemCount: Int = 3 + (this.difficulty - 1) * 4 / 9
    val asksPerLayout: Int = minOf(itemCount, 4)

    /** How long each new layout stays visible. */
    val studyMs: Long = 1500L + itemCount * 250L - (this.difficulty - 1) * 60L

    /** Icon on each cell (row-major), or null when empty. */
    var layout: List<Int?> = emptyList()
        private set
    private var askOrder: List<Int> = emptyList()
    private var askIndex = 0
    private var layoutStartMs = 0L

    /** Layouts shown so far (starts at 1). */
    var layoutNumber: Int = 0
        private set

    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set

    /** Cell of the last tap and whether it was right, for a short reveal. */
    var lastTapCell: Int = -1
        private set
    var lastTapCorrect: Boolean? = null
        private set

    /** Cell where the icon of the last question really was. */
    var lastAnswerCell: Int = -1
        private set

    override val isComplete: Boolean get() = false

    init { newLayout() }

    private fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    private fun newLayout() {
        val icons = (0 until ICONS).shuffled(random).take(itemCount)
        val cells = (0 until cellCount).shuffled(random).take(itemCount)
        val grid = arrayOfNulls<Int>(cellCount)
        cells.forEachIndexed { i, c -> grid[c] = icons[i] }
        layout = grid.toList()
        askOrder = icons.shuffled(random).take(asksPerLayout)
        askIndex = 0
        layoutStartMs = elapsed()
        layoutNumber++
    }

    fun phase(): Phase = if (elapsed() - layoutStartMs < studyMs) Phase.STUDY else Phase.SEEK

    /** The icon to find now (only meaningful in [Phase.SEEK]). */
    val seeking: Int get() = askOrder[askIndex]

    /** Questions answered on this layout. */
    val askedOnLayout: Int get() = askIndex

    fun tap(cell: Int): TapResult {
        if (elapsed() >= roundMs || phase() != Phase.SEEK || cell !in 0 until cellCount) return TapResult.IGNORED
        val target = seeking
        val ok = layout[cell] == target
        if (ok) correct++ else mistakes++
        lastTapCell = cell
        lastTapCorrect = ok
        lastAnswerCell = layout.indexOf(target)
        askIndex++
        if (askIndex >= askOrder.size) newLayout()
        return if (ok) TapResult.CORRECT else TapResult.WRONG
    }

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = (correct * 80.0 - mistakes * 40.0) * pace * Scoring.difficultyBonus(difficulty)
        val accuracy = Scoring.accuracy(correct, mistakes)
        val performance = ((correct * pace / 7.0) * accuracy * accuracy).coerceIn(0.0, 1.0)
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = performance,
            difficulty = difficulty,
            correct = correct,
            mistakes = mistakes,
            durationMs = elapsed(),
            detail = if (correct + mistakes == 0) "No taps" else "$correct found · ${(accuracy * 100).toInt()}% accurate",
            timestampMs = clock.wallMs(),
        )
    }

    companion object {
        /** Distinct icons the UI can draw. */
        const val ICONS = 8
    }
}
