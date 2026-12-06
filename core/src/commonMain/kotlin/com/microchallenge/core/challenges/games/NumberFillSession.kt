package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType

/**
 * Shared base for untimed puzzles played on a square grid of numbers 1..[maxValue]:
 * select a cell, then enter a number (0 clears). Given cells are locked. Each entry or
 * clear counts as one move; par is the number of cells to fill. The puzzle is solved when
 * every cell matches the (unique) solution.
 */
abstract class NumberFillSession(
    type: ChallengeType,
    difficulty: Int,
    clock: Clock,
) : PuzzleSession(type, difficulty, clock) {

    /** Cells per side. */
    abstract val size: Int

    /** Highest number a cell can hold. */
    open val maxValue: Int get() = size

    val cellCount: Int get() = size * size

    private var solution = IntArray(0)
    private var values = IntArray(0)
    private var given = BooleanArray(0)

    /** Cell picked for the next [enter], or -1. */
    var selected: Int = -1
        private set

    /** Subclasses call this once from `init` with the solved grid and which cells are shown. */
    protected fun setup(solution: IntArray, givenMask: BooleanArray) {
        this.solution = solution.copyOf()
        this.given = givenMask.copyOf()
        values = IntArray(solution.size) { if (givenMask[it]) solution[it] else 0 }
    }

    override val par: Int get() = given.count { !it }

    /** 0 when empty. */
    fun valueAt(cell: Int): Int = values.getOrElse(cell) { 0 }

    fun isGiven(cell: Int): Boolean = given.getOrElse(cell) { false }

    /** Solution value, for tests and the hint. */
    fun solutionAt(cell: Int): Int = solution[cell]

    /** Selects [cell] (given cells can't be selected). Returns true when the selection changed. */
    fun select(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount || given[cell]) return false
        selected = cell
        return true
    }

    /** Puts [value] (1..[maxValue], or 0 to clear) into the selected cell. */
    fun enter(value: Int): Boolean {
        val cell = selected
        if (!isActive || cell < 0 || given[cell] || value !in 0..maxValue) return false
        if (values[cell] == value) return false
        values[cell] = value
        countMove()
        checkSolved()
        return true
    }

    /** True when [cell]'s number breaks a rule visible on the board (a repeat in its row, column or box). */
    fun hasConflict(cell: Int): Boolean {
        val v = valueAt(cell)
        if (v == 0) return false
        val r = cell / size
        val c = cell % size
        for (i in 0 until size) {
            if (i != c && values[r * size + i] == v) return true
            if (i != r && values[i * size + c] == v) return true
        }
        return boxConflict(cell, v)
    }

    /** Extra conflict rule (boxes in Grid Fill). */
    protected open fun boxConflict(cell: Int, value: Int): Boolean = false

    /** Cells still empty. */
    val emptyCount: Int get() = values.count { it == 0 }

    override val canHint: Boolean get() = isActive && values.indices.any { values[it] != solution[it] }

    override fun hint(): Boolean {
        if (!canHint) return false
        val target = if (selected >= 0 && values[selected] != solution[selected]) selected
        else values.indices.first { values[it] != solution[it] }
        values[target] = solution[target]
        selected = target
        countHint()
        checkSolved()
        return true
    }

    private fun checkSolved() {
        if (values.contentEquals(solution)) markSolved()
    }

    override fun detailExtra(): String = "${size}x$size"
}
