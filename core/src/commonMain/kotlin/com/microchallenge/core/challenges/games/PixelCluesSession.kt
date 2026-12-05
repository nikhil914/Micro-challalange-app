package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Pixel Clues: picture logic. The numbers beside each row and above each column give the runs of
 * filled squares in that line, in order. Fill the grid so every clue fits and a picture appears.
 *
 * Grid is 5x5 (levels 1-2), 6x6 (3-5), 7x7 (6-8) or 8x8 (9-10). Each picture is mirror-symmetric
 * so it reads like a little sprite, and is only accepted when line-by-line logic alone solves it,
 * so it has exactly one answer and never needs a guess.
 *
 * A move is a square filled or emptied; crosses are free notes. Par is the number of filled squares.
 */
class PixelCluesSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.PIXEL_CLUES, difficulty, clock) {

    /** What the player drew in a square. */
    enum class Mark { EMPTY, FILLED, CROSSED }

    /** Squares per side. */
    val size: Int = when {
        this.difficulty <= 2 -> 5
        this.difficulty <= 5 -> 6
        this.difficulty <= 8 -> 7
        else -> 8
    }

    val cellCount: Int get() = size * size

    private val solution: BooleanArray = generate(size, random)

    /** Runs of filled squares in each row, top to bottom. An empty row has the clue `[0]`. */
    val rowClues: List<List<Int>> = List(size) { r -> runsOf(List(size) { c -> solution[r * size + c] }) }

    /** Runs of filled squares in each column, left to right. */
    val columnClues: List<List<Int>> = List(size) { c -> runsOf(List(size) { r -> solution[r * size + c] }) }

    private val marks: Array<Mark> = Array(cellCount) { Mark.EMPTY }

    override val par: Int = solution.count { it }

    fun mark(cell: Int): Mark = marks[cell]

    /** True when the filled squares in row [row] match its clue exactly. */
    fun isRowDone(row: Int): Boolean = runsOf(List(size) { c -> marks[row * size + c] == Mark.FILLED }) == rowClues[row]

    /** True when the filled squares in column [column] match its clue exactly. */
    fun isColumnDone(column: Int): Boolean = runsOf(List(size) { r -> marks[r * size + column] == Mark.FILLED }) == columnClues[column]

    /**
     * Fill mode: an empty square becomes filled, a filled one empties, a crossed one clears.
     * Cross mode: an empty or filled square gets a cross, a crossed one clears.
     * Returns false when the round is over or [cell] is out of range.
     */
    fun tap(cell: Int, crossMode: Boolean = false): Boolean {
        if (!isActive || cell !in 0 until cellCount) return false
        val before = marks[cell]
        marks[cell] = if (crossMode) {
            if (before == Mark.CROSSED) Mark.EMPTY else Mark.CROSSED
        } else {
            when (before) {
                Mark.EMPTY -> Mark.FILLED
                Mark.FILLED, Mark.CROSSED -> Mark.EMPTY
            }
        }
        if ((before == Mark.FILLED) != (marks[cell] == Mark.FILLED)) countMove()
        checkSolved()
        return true
    }

    /** Fixes one square: first a wrongly filled one (crossed out), else a missing one (filled). */
    override fun hint(): Boolean {
        if (!canHint) return false
        val wrong = (0 until cellCount).firstOrNull { marks[it] == Mark.FILLED && !solution[it] }
        val cell = wrong ?: (0 until cellCount).firstOrNull { solution[it] && marks[it] != Mark.FILLED } ?: return false
        marks[cell] = if (solution[cell]) Mark.FILLED else Mark.CROSSED
        countHint()
        checkSolved()
        return true
    }

    /** True when square [cell] is part of the picture. For tests and the end-of-round reveal. */
    fun isPicture(cell: Int): Boolean = solution[cell]

    override fun detailExtra(): String = "${size}x$size"

    private fun checkSolved() {
        if ((0 until cellCount).all { (marks[it] == Mark.FILLED) == solution[it] }) markSolved()
    }

    companion object {
        /** Lengths of the filled runs in [line]; `[0]` for an empty line. */
        fun runsOf(line: List<Boolean>): List<Int> {
            val runs = ArrayList<Int>()
            var run = 0
            for (on in line) {
                if (on) run++ else if (run > 0) { runs += run; run = 0 }
            }
            if (run > 0) runs += run
            return if (runs.isEmpty()) listOf(0) else runs
        }

        private fun generate(size: Int, random: Random): BooleanArray {
            val density = when (size) { 5 -> 0.55; 6 -> 0.56; 7 -> 0.58; else -> 0.6 }
            repeat(600) {
                val grid = BooleanArray(size * size)
                val half = (size + 1) / 2
                for (r in 0 until size) for (c in 0 until half) {
                    val on = random.nextDouble() < density
                    grid[r * size + c] = on
                    grid[r * size + (size - 1 - c)] = on
                }
                val filled = grid.count { it }
                if (filled < size * size / 3) return@repeat
                // Every row and column should have something in it, so every clue is useful.
                val linesUsed = (0 until size).all { r -> (0 until size).any { c -> grid[r * size + c] } } &&
                    (0 until size).all { c -> (0 until size).any { r -> grid[r * size + c] } }
                if (!linesUsed) return@repeat
                if (LineSolver.solves(size, grid)) return grid
            }
            // A full picture is always uniquely solvable.
            return BooleanArray(size * size) { true }
        }
    }

    /** Solves a picture with line-by-line logic only; succeeds only when the answer is unique and guess-free. */
    internal object LineSolver {
        fun solves(size: Int, picture: BooleanArray): Boolean {
            val rows = List(size) { r -> runsOf(List(size) { c -> picture[r * size + c] }) }
            val cols = List(size) { c -> runsOf(List(size) { r -> picture[r * size + c] }) }
            val result = solve(size, rows, cols) ?: return false
            return result.indices.all { result[it] == picture[it] }
        }

        /** Returns the picture, or null when line logic gets stuck. */
        fun solve(size: Int, rows: List<List<Int>>, cols: List<List<Int>>): BooleanArray? {
            // -1 unknown, 0 empty, 1 filled.
            val grid = IntArray(size * size) { -1 }
            val rowPatterns = rows.map { patterns(size, it) }
            val colPatterns = cols.map { patterns(size, it) }
            var changed = true
            while (changed) {
                changed = false
                for (r in 0 until size) {
                    if (narrow(rowPatterns[r], IntArray(size) { grid[r * size + it] }) { i, v -> grid[r * size + i] = v; changed = true } == null) return null
                }
                for (c in 0 until size) {
                    if (narrow(colPatterns[c], IntArray(size) { grid[it * size + c] }) { i, v -> grid[i * size + c] = v; changed = true } == null) return null
                }
            }
            if (grid.any { it < 0 }) return null
            return BooleanArray(size * size) { grid[it] == 1 }
        }

        /** Fixes every square that all patterns still fitting [line] agree on. Null on contradiction. */
        private fun narrow(options: List<BooleanArray>, line: IntArray, set: (Int, Int) -> Unit): Unit? {
            val fitting = options.filter { p -> line.indices.all { line[it] < 0 || (line[it] == 1) == p[it] } }
            if (fitting.isEmpty()) return null
            for (i in line.indices) {
                if (line[i] >= 0) continue
                val first = fitting[0][i]
                if (fitting.all { it[i] == first }) set(i, if (first) 1 else 0)
            }
            return Unit
        }

        /** Every way to lay the runs of [clue] into a line of [size] squares. */
        private fun patterns(size: Int, clue: List<Int>): List<BooleanArray> {
            val runs = clue.filter { it > 0 }
            val out = ArrayList<BooleanArray>()
            fun place(index: Int, start: Int, acc: BooleanArray) {
                if (index == runs.size) { out += acc.copyOf(); return }
                val rest = runs.drop(index + 1).sum() + (runs.size - index - 1)
                for (s in start..(size - rest - runs[index])) {
                    for (k in 0 until runs[index]) acc[s + k] = true
                    place(index + 1, s + runs[index] + 1, acc)
                    for (k in 0 until runs[index]) acc[s + k] = false
                }
            }
            place(0, 0, BooleanArray(size))
            return out
        }
    }
}
