package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Zero One: fill the grid with suns and moons. No three of a kind side by side in a row or
 * column, and every row and column holds as many suns as moons.
 *
 * Levels 1-3 use 4x4, levels 4-10 use 6x6. A full grid is built by random backtracking, then
 * cells are emptied in random order while the answer stays unique, down to a level target.
 * Tapping a cell cycles empty, sun, moon, empty. Each tap is a move; par is one tap per
 * missing sun and two per missing moon.
 */
class ZeroOneSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.ZERO_ONE, difficulty, clock) {

    val size: Int = if (this.difficulty <= 3) 4 else 6

    val cellCount: Int get() = size * size

    private val solution: IntArray
    private val given: BooleanArray
    private val values: IntArray

    init {
        val n = size
        var full: IntArray? = null
        while (full == null) full = fill(IntArray(n * n), 0, random)
        solution = full
        val target = if (n == 4) 11 - this.difficulty else 30 - 2 * this.difficulty
        given = BooleanArray(n * n) { true }
        var givens = n * n
        for (cell in (0 until n * n).shuffled(random)) {
            if (givens <= target) break
            given[cell] = false
            val puzzle = IntArray(n * n) { if (given[it]) solution[it] else 0 }
            if (count(puzzle, 0, 2) == 1) givens-- else given[cell] = true
        }
        values = IntArray(n * n) { if (given[it]) solution[it] else 0 }
    }

    override val par: Int = (0 until size * size).filter { !given[it] }.sumOf { solution[it] }

    /** 0 empty, [SUN] or [MOON]. */
    fun valueAt(cell: Int): Int = values.getOrElse(cell) { 0 }

    fun isGiven(cell: Int): Boolean = given.getOrElse(cell) { false }

    fun solutionAt(cell: Int): Int = solution[cell]

    /** Cycles [cell] through empty, sun, moon. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount || given[cell]) return false
        values[cell] = (values[cell] + 1) % 3
        countMove()
        if (values.contentEquals(solution)) markSolved()
        return true
    }

    /** True when [cell] is part of three alike in a line, or its row or column has too many of its symbol. */
    fun hasConflict(cell: Int): Boolean {
        val v = valueAt(cell)
        if (v == 0) return false
        val n = size
        val r = cell / n
        val c = cell % n
        if ((0 until n).count { values[r * n + it] == v } > n / 2) return true
        if ((0 until n).count { values[it * n + c] == v } > n / 2) return true
        for (start in c - 2..c) {
            if (start < 0 || start + 2 >= n) continue
            if ((start..start + 2).all { values[r * n + it] == v }) return true
        }
        for (start in r - 2..r) {
            if (start < 0 || start + 2 >= n) continue
            if ((start..start + 2).all { values[it * n + c] == v }) return true
        }
        return false
    }

    override val canHint: Boolean get() = isActive && values.indices.any { values[it] != solution[it] }

    override fun hint(): Boolean {
        if (!canHint) return false
        val cell = values.indices.first { values[it] != solution[it] }
        values[cell] = solution[cell]
        countHint()
        if (values.contentEquals(solution)) markSolved()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"

    /** True when placing [v] at [i] (cells before [i] filled row by row) keeps every rule. */
    private fun fits(grid: IntArray, i: Int, v: Int): Boolean {
        val n = size
        val r = i / n
        val c = i % n
        if (c >= 2 && grid[i - 1] == v && grid[i - 2] == v) return false
        if (r >= 2 && grid[i - n] == v && grid[i - 2 * n] == v) return false
        if ((0 until c).count { grid[r * n + it] == v } + 1 > n / 2) return false
        if ((0 until r).count { grid[it * n + c] == v } + 1 > n / 2) return false
        return true
    }

    private fun fill(grid: IntArray, i: Int, random: Random): IntArray? {
        if (i == grid.size) return grid.copyOf()
        for (v in listOf(SUN, MOON).shuffled(random)) {
            if (!fits(grid, i, v)) continue
            grid[i] = v
            fill(grid, i + 1, random)?.let { return it }
            grid[i] = 0
        }
        return null
    }

    /** Counts completions of [puzzle] (0 = empty), stopping at [limit]. */
    private fun count(puzzle: IntArray, i: Int, limit: Int): Int {
        if (i == puzzle.size) return 1
        val fixed = puzzle[i]
        var total = 0
        for (v in listOf(SUN, MOON)) {
            if (fixed != 0 && fixed != v) continue
            if (!fits(puzzle, i, v)) continue
            puzzle[i] = v
            total += count(puzzle, i + 1, limit - total)
            puzzle[i] = fixed
            if (total >= limit) break
        }
        return total
    }

    companion object {
        const val SUN = 1
        const val MOON = 2
    }
}
