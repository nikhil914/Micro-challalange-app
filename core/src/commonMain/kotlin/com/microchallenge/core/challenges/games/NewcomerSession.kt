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
 * Newcomer: study a few cards. Then the cards are shuffled and one new card joins them;
 * tap the newcomer. Every round adds another new card, so the set you must remember grows.
 *
 * A card is an id 0..47: icon `id % 8` with the number `id / 8 + 1` (1..6) on it, so cards
 * differ by shape and number, never by color alone. A card is not reused while fresh ones are left.
 *
 * Difficulty: you study 2 cards on levels 1-3, 3 on levels 4-7 and 4 from level 8. The board
 * holds up to 9 cards (12 from level 5); once full, an old card leaves for each new one.
 * Up to level 5 a newcomer has an icon not on the board yet when possible; from level 6 it
 * shares an icon with a card already there, so the number matters.
 */
class NewcomerSession(
    difficulty: Int,
    private val random: Random,
    private val clock: Clock,
) : ChallengeSession {

    enum class Phase { STUDY, PICK }

    /** Outcome of a [tap]. */
    enum class TapResult { CORRECT, WRONG, IGNORED }

    override val type: ChallengeType = ChallengeType.NEWCOMER

    private val roundMs: Long get() = ChallengeType.NEWCOMER.durationMs
    override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    val studySize: Int = when {
        this.difficulty >= 8 -> 4
        this.difficulty >= 4 -> 3
        else -> 2
    }
    val maxBoard: Int = if (this.difficulty >= 5) 12 else 9
    val studyMs: Long = 1200L + studySize * 350L

    private val unused: MutableList<Int> = (0 until CARDS).shuffled(random).toMutableList()
    private val seen: MutableList<Int> = MutableList(studySize) { unused.removeAt(0) }

    /** Cards on the board now. During study this is the study set. */
    var board: List<Int> = seen.toList()
        private set

    /** Index of the newcomer on [board], or -1 during study. */
    var newIndex: Int = -1
        private set

    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set

    /** The previous newcomer and whether it was found, for a short reveal. */
    var lastNewcomer: Int = -1
        private set
    var lastTapCorrect: Boolean? = null
        private set

    /** Increments on every accepted tap. */
    var roundCount: Int = 0
        private set

    override val isComplete: Boolean get() = false

    private fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    fun phase(): Phase = if (elapsed() < studyMs) Phase.STUDY else Phase.PICK

    private fun ensureRound() {
        if (newIndex >= 0 || phase() != Phase.PICK) return
        nextRound()
    }

    private fun nextRound() {
        val icons = seen.map { it % ICONS }.toSet()
        val wantShared = difficulty >= 6
        val pickAt = unused.indexOfFirst { (it % ICONS in icons) == wantShared }.takeIf { it >= 0 } ?: 0
        val newcomer = unused.removeAt(pickAt)
        val cards = (seen + newcomer).shuffled(random)
        board = cards
        newIndex = cards.indexOf(newcomer)
    }

    /** Board to draw now; starts the first round as soon as study time is over. */
    fun currentBoard(): List<Int> {
        ensureRound()
        return board
    }

    fun tap(index: Int): TapResult {
        if (elapsed() >= roundMs || phase() != Phase.PICK) return TapResult.IGNORED
        ensureRound()
        if (index !in board.indices) return TapResult.IGNORED
        val newcomer = board[newIndex]
        val ok = index == newIndex
        if (ok) correct++ else mistakes++
        lastNewcomer = newcomer
        lastTapCorrect = ok
        roundCount++
        seen += newcomer
        if (seen.size >= maxBoard) seen.removeAt(random.nextInt(seen.size - 1))
        if (unused.isEmpty()) unused += (0 until CARDS).filter { it !in seen }.shuffled(random)
        nextRound()
        return if (ok) TapResult.CORRECT else TapResult.WRONG
    }

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = (correct * 85.0 - mistakes * 40.0) * pace * Scoring.difficultyBonus(difficulty)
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
            detail = if (correct + mistakes == 0) "No taps" else "$correct spotted · ${(accuracy * 100).toInt()}% accurate",
            timestampMs = clock.wallMs(),
        )
    }

    companion object {
        const val ICONS = 8
        const val CARDS = 48

        fun icon(card: Int): Int = card % ICONS
        fun number(card: Int): Int = card / ICONS + 1
    }
}
