package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Grid Fill: a Latin square with boxes. Every row, column and box holds 1..N once.
 *
 * Levels 1-3 use 4x4 with 2x2 boxes, levels 4-10 use 6x6 with 2-row by 3-column boxes.
 * A full grid is made from a shifted base pattern shuffled by digit, row, band, column and
 * stack, then clues are removed in random order while the solution stays unique, down to a
 * level-based target.
 */
class GridFillSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : NumberFillSession(ChallengeType.GRID_FILL, difficulty, clock) {

    override val size: Int = if (this.difficulty <= 3) 4 else 6

    /** Rows per box. */
    val boxRows: Int = 2

    /** Columns per box. */
    val boxCols: Int = size / 2

    /** Clues left on the board after removal (may end a little higher if uniqueness needs it). */
    val targetGivens: Int = if (size == 4) 11 - this.difficulty else 30 - 2 * this.difficulty

    init {
        val solution = fullGrid(random)
        val given = BooleanArray(size * size) { true }
        var givens = size * size
        for (cell in (0 until size * size).shuffled(random)) {
            if (givens <= targetGivens) break
            given[cell] = false
            val puzzle = IntArray(size * size) { if (given[it]) solution[it] else 0 }
            if (countSolutions(puzzle, 2) == 1) givens-- else given[cell] = true
        }
        setup(solution, given)
    }

    fun boxOf(cell: Int): Int {
        val r = cell / size
        val c = cell % size
        return (r / boxRows) * (size / boxCols) + c / boxCols
    }

    override fun boxConflict(cell: Int, value: Int): Boolean {
        val box = boxOf(cell)
        return (0 until cellCount).any { it != cell && boxOf(it) == box && valueAt(it) == value }
    }

    private fun fullGrid(random: Random): IntArray {
        val n = size
        val digits = (1..n).shuffled(random)
        val bands = (0 until n / boxRows).shuffled(random)
        val rows = bands.flatMap { b -> (0 until boxRows).shuffled(random).map { b * boxRows + it } }
        val stacks = (0 until n / boxCols).shuffled(random)
        val cols = stacks.flatMap { s -> (0 until boxCols).shuffled(random).map { s * boxCols + it } }
        return IntArray(n * n) { i ->
            val r = rows[i / n]
            val c = cols[i % n]
            digits[(boxCols * (r % boxRows) + r / boxRows + c) % n]
        }
    }

    /** Counts solutions of [puzzle] (0 = empty), stopping at [limit]. */
    fun countSolutions(puzzle: IntArray, limit: Int): Int {
        val grid = puzzle.copyOf()
        val n = size
        val full = (1 shl (n + 1)) - 2
        fun candidates(cell: Int): Int {
            var used = 0
            val r = cell / n
            val c = cell % n
            val box = boxOf(cell)
            for (i in 0 until n * n) {
                if (grid[i] == 0) continue
                if (i / n == r || i % n == c || boxOf(i) == box) used = used or (1 shl grid[i])
            }
            return full and used.inv()
        }
        var count = 0
        fun solve() {
            if (count >= limit) return
            var best = -1
            var bestMask = 0
            var bestBits = Int.MAX_VALUE
            for (i in grid.indices) {
                if (grid[i] != 0) continue
                val m = candidates(i)
                val bits = m.countOneBits()
                if (bits < bestBits) { best = i; bestMask = m; bestBits = bits }
                if (bits == 0) return
            }
            if (best < 0) { count++; return }
            for (v in 1..n) {
                if (bestMask and (1 shl v) == 0) continue
                grid[best] = v
                solve()
                grid[best] = 0
                if (count >= limit) return
            }
        }
        solve()
        return count
    }
}
