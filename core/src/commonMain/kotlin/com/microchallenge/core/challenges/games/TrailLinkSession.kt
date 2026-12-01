package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.text.formatFixed
import kotlin.random.Random

/**
 * Trail Link: labels are scattered over a grid. Tap them in order: 1, 2, 3... on easy
 * levels, then alternating numbers and letters (1, A, 2, B, 3, C...) from level 4.
 * A wrong tap costs points but the run goes on.
 *
 * Difficulty: 6 labels at level 1 up to 14 at level 10, on a 4x5 grid (4x6 from level 7).
 */
class TrailLinkSession(
    difficulty: Int,
    random: Random,
    private val clock: Clock,
) : ChallengeSession {

    /** Outcome of a [tap]. */
    enum class TapResult { CORRECT, COMPLETED, WRONG, IGNORED }

    override val type: ChallengeType = ChallengeType.TRAIL_LINK
    override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    val columns: Int = 4
    val rows: Int = if (this.difficulty >= 7) 6 else 5
    val cellCount: Int get() = columns * rows

    /** True when numbers and letters alternate. */
    val alternating: Boolean = this.difficulty >= 4

    /** The labels in the order they must be tapped. */
    val order: List<String> = buildList {
        val n = 6 + (this@TrailLinkSession.difficulty - 1) * 8 / 9
        for (i in 0 until n) {
            if (!alternating) add("${i + 1}")
            else add(if (i % 2 == 0) "${i / 2 + 1}" else "${'A' + i / 2}")
        }
    }

    /** Label on each grid cell (row-major), or null for an empty cell. */
    val cells: List<String?> = run {
        val spots = (0 until columns * rows).shuffled(random).take(order.size)
        val grid = arrayOfNulls<String>(columns * rows)
        spots.forEachIndexed { i, cell -> grid[cell] = order[i] }
        grid.toList()
    }

    /** Labels tapped correctly so far. */
    var progress: Int = 0
        private set
    var mistakes: Int = 0
        private set

    /** Cell of the last wrong tap, or -1. */
    var lastWrongCell: Int = -1
        private set

    private var completedAt: Long = -1L

    /** The label to tap next, or null when done. */
    val next: String? get() = order.getOrNull(progress)

    override val isComplete: Boolean get() = completedAt >= 0

    private fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, CHALLENGE_DURATION_MS)

    /** True when the label on [cell] was already linked. */
    fun isDone(cell: Int): Boolean {
        val label = cells.getOrNull(cell) ?: return false
        return order.indexOf(label) < progress
    }

    fun tap(cell: Int): TapResult {
        if (isComplete || elapsed() >= CHALLENGE_DURATION_MS || cell !in 0 until cellCount) return TapResult.IGNORED
        val label = cells[cell] ?: return TapResult.IGNORED // empty cells are not mistakes
        if (isDone(cell)) return TapResult.IGNORED
        if (label != next) {
            mistakes++
            lastWrongCell = cell
            return TapResult.WRONG
        }
        progress++
        lastWrongCell = -1
        if (progress == order.size) {
            completedAt = elapsed()
            return TapResult.COMPLETED
        }
        return TapResult.CORRECT
    }

    override fun finish(): ChallengeResult {
        val duration = if (completedAt >= 0) completedAt else elapsed()
        val frac = progress.toDouble() / order.size
        val done = completedAt >= 0
        val speed = if (done) ((CHALLENGE_DURATION_MS - completedAt).toDouble() / CHALLENGE_DURATION_MS) else 0.0
        val raw = (650.0 * frac + (if (done) 150.0 + 200.0 * speed else 0.0) - mistakes * 40.0) *
            Scoring.difficultyBonus(difficulty)
        val accuracy = Scoring.accuracy(progress, mistakes)
        val performance = ((0.75 * frac + if (done) 0.1 + 0.3 * speed else 0.0) * accuracy).coerceIn(0.0, 1.0)
        val detail = when {
            progress == 0 && mistakes == 0 -> "No taps"
            done -> "Linked all ${order.size} in ${formatFixed(completedAt / 1000.0, 1)} s"
            else -> "$progress/${order.size} linked"
        } + if (mistakes > 0) " · $mistakes slips" else ""
        return ChallengeResult(
            type = type,
            score = if (progress == 0) 0 else Scoring.clampScore(raw),
            performance = if (progress == 0) 0.0 else performance,
            difficulty = difficulty,
            correct = progress,
            mistakes = mistakes,
            durationMs = duration,
            detail = detail,
            timestampMs = clock.wallMs(),
        )
    }
}
