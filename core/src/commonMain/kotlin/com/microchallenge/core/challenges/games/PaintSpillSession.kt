package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Paint Spill: the paint patch starts in the top-left corner. Each spill recolours the whole
 * patch, and it soaks up every touching square of the new colour. Fill the board in as few
 * spills as you can.
 *
 * The board grows from 6x6 (level 1) to 10x10 (level 10) with 4 to 6 colours. Par is the
 * spill count of a two-step look-ahead player, which is hard to beat but not optimal.
 */
class PaintSpillSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.PAINT_SPILL, difficulty, clock) {

    val size: Int = 6 + (this.difficulty - 1) / 2

    val colorCount: Int = when {
        this.difficulty <= 3 -> 4
        this.difficulty <= 7 -> 5
        else -> 6
    }

    private val cells: IntArray = IntArray(size * size) { random.nextInt(colorCount) }

    override val par: Int = planLength(cells.copyOf())

    val cellCount: Int get() = size * size

    fun colorAt(cell: Int): Int = cells[cell]

    /** Colour of the patch (the top-left square). */
    val current: Int get() = cells[0]

    /** Squares in the patch. */
    val patchSize: Int get() = patchCount(cells)

    /** Squares in the patch (worked out on each call; read once per frame). */
    val patchCells: Set<Int> get() = patch(cells)

    /** Spills [color] over the patch. */
    fun spill(color: Int): Boolean {
        if (!isActive || color !in 0 until colorCount || color == current) return false
        recolor(cells, color)
        countMove()
        if (cells.all { it == color }) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val c = bestColor(cells)
        recolor(cells, c)
        countHint()
        if (cells.all { it == c }) markSolved()
        return true
    }

    override fun detailExtra(): String = "par $par"

    private fun patch(grid: IntArray): Set<Int> {
        val mask = patchMask(grid)
        return grid.indices.filterTo(HashSet()) { mask[it] }
    }

    private fun patchMask(grid: IntArray): BooleanArray {
        val color = grid[0]
        val seen = BooleanArray(grid.size)
        seen[0] = true
        val stack = IntArray(grid.size)
        var top = 0
        stack[top++] = 0
        while (top > 0) {
            val i = stack[--top]
            val r = i / size
            val c = i % size
            if (r > 0 && !seen[i - size] && grid[i - size] == color) { seen[i - size] = true; stack[top++] = i - size }
            if (r < size - 1 && !seen[i + size] && grid[i + size] == color) { seen[i + size] = true; stack[top++] = i + size }
            if (c > 0 && !seen[i - 1] && grid[i - 1] == color) { seen[i - 1] = true; stack[top++] = i - 1 }
            if (c < size - 1 && !seen[i + 1] && grid[i + 1] == color) { seen[i + 1] = true; stack[top++] = i + 1 }
        }
        return seen
    }

    private fun patchCount(grid: IntArray): Int = patchMask(grid).count { it }

    private fun recolor(grid: IntArray, color: Int) {
        val mask = patchMask(grid)
        for (i in grid.indices) if (mask[i]) grid[i] = color
    }

    /** Colour that grows the patch most, looking two spills ahead. Only colours that grow it now count. */
    private fun bestColor(grid: IntArray): Int {
        var best = -1
        var bestScore = -1
        val now = patchCount(grid)
        for (c in 0 until colorCount) {
            if (c == grid[0]) continue
            val g1 = grid.copyOf().also { recolor(it, c) }
            if (g1.all { it == c }) return c
            val s1 = patchCount(g1)
            if (s1 == now) continue
            var s2 = s1
            for (c2 in 0 until colorCount) {
                if (c2 == c) continue
                val g2 = g1.copyOf().also { recolor(it, c2) }
                s2 = maxOf(s2, patchCount(g2))
            }
            val score = s2 * 1000 + s1
            if (score > bestScore) { bestScore = score; best = c }
        }
        return best
    }

    private fun planLength(grid: IntArray): Int {
        var steps = 0
        while (!grid.all { it == grid[0] }) {
            recolor(grid, bestColor(grid))
            steps++
        }
        return steps
    }
}
