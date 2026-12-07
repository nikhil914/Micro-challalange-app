package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType

/**
 * Base for the batch 06 puzzles played by marking squares on a square board (a lamp, a tent,
 * a shaded square...). Subclasses build a [reference] answer in their init and call [ready];
 * any marking that passes [rulesMet] wins, not only the reference. Par is the number of marks
 * in the reference. A hint fixes one square: first a mark the reference doesn't have, then a
 * missing one, so hints alone reach the reference in par steps.
 */
abstract class MarkPuzzleSession(
    type: ChallengeType,
    difficulty: Int,
    clock: Clock,
) : PuzzleSession(type, difficulty, clock) {

    abstract val size: Int
    val cellCount: Int get() = size * size
    protected lateinit var marks: BooleanArray
    protected lateinit var reference: BooleanArray

    final override val par: Int get() = reference.count { it }

    protected fun ready(answer: BooleanArray) {
        reference = answer
        marks = BooleanArray(answer.size)
    }

    fun isMarked(cell: Int): Boolean = marks[cell]

    /** Squares the player can't mark (walls, trees, numbers). */
    open fun isFixed(cell: Int): Boolean = false

    /** True when the current marks solve the puzzle. */
    protected abstract fun rulesMet(): Boolean

    /** For tests: the reference answer. */
    fun answerAt(cell: Int): Boolean = reference[cell]

    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount || isFixed(cell)) return false
        marks[cell] = !marks[cell]
        countMove()
        if (rulesMet()) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val cell = (0 until cellCount).firstOrNull { marks[it] && !reference[it] }
            ?: (0 until cellCount).firstOrNull { !marks[it] && reference[it] } ?: return false
        marks[cell] = reference[cell]
        countHint()
        if (rulesMet()) markSolved()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"
}
