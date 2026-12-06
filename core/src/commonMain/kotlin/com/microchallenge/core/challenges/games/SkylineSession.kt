package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Skyline: fill an N x N grid with towers of height 1..N, each once per row and column.
 * A clue on an edge says how many towers can be seen from there, looking along the line:
 * taller towers hide shorter ones behind them.
 *
 * Levels 1-5 use 4x4, levels 6-10 use 5x5. The solution is a shuffled cyclic Latin square.
 * All 4N clues are computed; if they don't pin down one answer, solution cells are revealed
 * until they do. Then clues are removed in random order while the answer stays unique,
 * up to a level-based count.
 */
class SkylineSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : NumberFillSession(ChallengeType.SKYLINE, difficulty, clock) {

    override val size: Int = if (this.difficulty <= 5) 4 else 5

    /** Clues per side, read left to right (top, bottom) or top to bottom (left, right); 0 = no clue. */
    val top: IntArray = IntArray(size)
    val bottom: IntArray = IntArray(size)
    val left: IntArray = IntArray(size)
    val right: IntArray = IntArray(size)

    /** How many clues the generator tries to remove. */
    private val removeTarget: Int = if (size == 4) (this.difficulty - 1) * 2 else (this.difficulty - 5) * 2

    init {
        val n = size
        val digits = (1..n).shuffled(random)
        val rows = (0 until n).shuffled(random)
        val cols = (0 until n).shuffled(random)
        val solution = IntArray(n * n) { digits[(rows[it / n] + cols[it % n]) % n] }
        for (i in 0 until n) {
            top[i] = visible(IntArray(n) { solution[it * n + i] })
            bottom[i] = visible(IntArray(n) { solution[(n - 1 - it) * n + i] })
            left[i] = visible(IntArray(n) { solution[i * n + it] })
            right[i] = visible(IntArray(n) { solution[i * n + n - 1 - it] })
        }
        val given = BooleanArray(n * n)
        val order = (0 until n * n).shuffled(random)
        var next = 0
        while (countSolutions(given, solution, 2) > 1) given[order[next++]] = true
        var removed = 0
        for (k in (0 until 4 * n).shuffled(random)) {
            if (removed >= removeTarget) break
            val side = sides[k / n]
            val saved = side[k % n]
            side[k % n] = 0
            if (countSolutions(given, solution, 2) == 1) removed++ else side[k % n] = saved
        }
        setup(solution, given)
    }

    private val sides: List<IntArray> get() = listOf(top, bottom, left, right)

    /** Number of clues still shown around the board. */
    val clueCount: Int get() = sides.sumOf { s -> s.count { it > 0 } }

    /** Counts solutions consistent with the clues and the given cells, stopping at [limit]. */
    fun countSolutions(given: BooleanArray, solution: IntArray, limit: Int): Int {
        val n = size
        val grid = IntArray(n * n)
        var count = 0
        fun lineOk(clue: Int, line: IntArray) = clue == 0 || visible(line) == clue
        fun place(i: Int) {
            if (count >= limit) return
            if (i == n * n) {
                for (c in 0 until n) {
                    val col = IntArray(n) { grid[it * n + c] }
                    if (!lineOk(top[c], col) || !lineOk(bottom[c], col.reversedArray())) return
                }
                count++
                return
            }
            val r = i / n
            val c = i % n
            for (v in 1..n) {
                if (given[i] && v != solution[i]) continue
                var clash = false
                for (k in 0 until c) if (grid[r * n + k] == v) { clash = true; break }
                if (!clash) for (k in 0 until r) if (grid[k * n + c] == v) { clash = true; break }
                if (clash) continue
                grid[i] = v
                if (c == n - 1) {
                    val row = IntArray(n) { grid[r * n + it] }
                    if (!lineOk(left[r], row) || !lineOk(right[r], row.reversedArray())) { grid[i] = 0; continue }
                }
                place(i + 1)
                grid[i] = 0
                if (count >= limit) return
            }
        }
        place(0)
        return count
    }

    companion object {
        /** Towers visible looking along [line] from its first cell. */
        fun visible(line: IntArray): Int {
            var tallest = 0
            var seen = 0
            for (h in line) if (h > tallest) { tallest = h; seen++ }
            return seen
        }
    }
}
