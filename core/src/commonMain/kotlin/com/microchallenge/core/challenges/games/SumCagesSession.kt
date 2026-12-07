package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Sum Cages: fill the grid so each row and column holds 1..N once, and the numbers inside
 * each outlined cage add up to its sum (no number repeats inside a cage).
 *
 * Grids are 4x4, 5x5 or 6x6. A shuffled Latin square is cut into random cages of 1 to 4
 * squares (bigger cages on higher levels). When the cages alone allow more than one answer,
 * single squares are revealed until only one is left.
 */
class SumCagesSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : NumberFillSession(ChallengeType.SUM_CAGES, difficulty, clock) {

    override val size: Int = when {
        this.difficulty <= 4 -> 4
        this.difficulty <= 7 -> 5
        else -> 6
    }

    /** Cage number for every square. */
    val cageOf: IntArray

    /** Sum for every cage. */
    val cageSums: List<Int>

    init {
        val n = size
        val digits = (1..n).shuffled(random)
        val rows = (0 until n).shuffled(random)
        val cols = (0 until n).shuffled(random)
        val shift = if (n % 2 == 1) 2 else 1
        // Rows of a cyclic square, shifted by a step co-prime with n where possible, then shuffled.
        val solution = IntArray(n * n) { digits[(rows[it / n] * shift + cols[it % n]) % n] }
        val maxCage = if (this.difficulty <= 3) 2 else if (this.difficulty <= 7) 3 else 4
        val cage = IntArray(n * n) { -1 }
        var next = 0
        for (cell in (0 until n * n).shuffled(random)) {
            if (cage[cell] >= 0) continue
            val id = next++
            cage[cell] = id
            val members = mutableListOf(cell)
            val want = 1 + random.nextInt(maxCage)
            while (members.size < want) {
                val options = members.flatMap { neighboursOf(it) }.filter { cage[it] < 0 && members.none { m -> solution[m] == solution[it] } }
                if (options.isEmpty()) break
                val pick = options[random.nextInt(options.size)]
                cage[pick] = id
                members += pick
            }
        }
        cageOf = cage
        cageSums = List(next) { id -> (0 until n * n).filter { cage[it] == id }.sumOf { solution[it] } }
        val given = BooleanArray(n * n)
        val order = (0 until n * n).shuffled(random)
        var k = 0
        while (countSolutions(given, solution, 2) > 1) given[order[k++]] = true
        setup(solution, given)
    }

    /** Cage sum to show on [cell], or 0 when [cell] isn't the cage's top-left square. */
    fun sumLabelAt(cell: Int): Int {
        val id = cageOf[cell]
        val first = (0 until cellCount).first { cageOf[it] == id }
        return if (first == cell) cageSums[id] else 0
    }

    override fun boxConflict(cell: Int, value: Int): Boolean {
        val id = cageOf[cell]
        val members = (0 until cellCount).filter { cageOf[it] == id }
        if (members.any { it != cell && valueAt(it) == value }) return true
        return members.all { valueAt(it) > 0 } && members.sumOf { valueAt(it) } != cageSums[id]
    }

    private fun neighboursOf(i: Int): List<Int> {
        val n = size
        val r = i / n
        val c = i % n
        val out = ArrayList<Int>(4)
        if (r > 0) out += i - n
        if (r < n - 1) out += i + n
        if (c > 0) out += i - 1
        if (c < n - 1) out += i + 1
        return out
    }

    /** Counts answers fitting the cages and the revealed squares, stopping at [limit]. */
    private fun countSolutions(given: BooleanArray, solution: IntArray, limit: Int): Int {
        val n = size
        val grid = IntArray(n * n)
        val cageCells = cageSums.indices.map { id -> (0 until n * n).filter { cageOf[it] == id } }
        var count = 0
        fun cageOk(cell: Int): Boolean {
            val members = cageCells[cageOf[cell]]
            var sum = 0
            var empty = 0
            for (m in members) {
                if (grid[m] == 0) empty++ else sum += grid[m]
                if (m != cell && grid[m] != 0 && grid[m] == grid[cell]) return false
            }
            val target = cageSums[cageOf[cell]]
            return if (empty == 0) sum == target else sum + empty <= target && sum + empty * n >= target
        }
        fun place(i: Int) {
            if (count >= limit) return
            if (i == n * n) { count++; return }
            val r = i / n
            val c = i % n
            for (v in 1..n) {
                if (given[i] && v != solution[i]) continue
                var clash = false
                for (k in 0 until c) if (grid[r * n + k] == v) { clash = true; break }
                if (!clash) for (k in 0 until r) if (grid[k * n + c] == v) { clash = true; break }
                if (clash) continue
                grid[i] = v
                if (cageOk(i)) place(i + 1)
                grid[i] = 0
                if (count >= limit) return
            }
        }
        place(0)
        return count
    }
}
