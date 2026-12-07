package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Sea and Isles: shade squares as sea. Each island (a group of unshaded squares) holds exactly
 * one number, equal to its size. All sea joins up, and no 2x2 block is all sea.
 */
class SeaIslesSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : MarkPuzzleSession(ChallengeType.SEA_AND_ISLES, difficulty, clock) {

    override val size: Int = B6Grid.side(this.difficulty, 5, 7, 4)
    private val numbers = IntArray(size * size)

    init {
        var sea: BooleanArray? = null
        while (sea == null) sea = build(random)
        for (group in B6Grid.groups(BooleanArray(sea.size) { !sea[it] }, size)) numbers[group.random(random)] = group.size
        ready(sea)
    }

    /** The island size shown on [cell], or 0. */
    fun numberAt(cell: Int): Int = numbers[cell]

    override fun isFixed(cell: Int): Boolean = numbers[cell] > 0

    /** True when [cell] is sea and part of an all-sea 2x2 block. */
    fun inPool(cell: Int): Boolean {
        if (!marks[cell]) return false
        val n = size
        val r = cell / n
        val c = cell % n
        for (r0 in (r - 1)..r) for (c0 in (c - 1)..c) if (pool(marks, r0, c0)) return true
        return false
    }

    override fun rulesMet(): Boolean {
        val n = size
        if (!B6Grid.joined(marks, n)) return false
        for (r in 0 until n - 1) for (c in 0 until n - 1) if (pool(marks, r, c)) return false
        return B6Grid.groups(BooleanArray(marks.size) { !marks[it] }, n).all { g ->
            val shown = g.filter { numbers[it] > 0 }
            shown.size == 1 && numbers[shown[0]] == g.size
        }
    }

    private fun pool(sea: BooleanArray, r: Int, c: Int): Boolean {
        val n = size
        if (r !in 0 until n - 1 || c !in 0 until n - 1) return false
        return sea[r * n + c] && sea[r * n + c + 1] && sea[(r + 1) * n + c] && sea[(r + 1) * n + c + 1]
    }

    /** Islands grown one by one until no 2x2 sea is left; null if it got stuck. */
    private fun build(random: Random): BooleanArray? {
        val n = size
        val island = IntArray(n * n) { -1 }
        val sea = BooleanArray(n * n) { true }
        val maxSize = 2 + this.difficulty / 2
        var next = 0
        fun free(cell: Int, id: Int) = sea[cell] && B6Grid.around(cell, n).all { island[it] < 0 || island[it] == id }
        fun take(cell: Int, id: Int): Boolean {
            sea[cell] = false
            if (B6Grid.joined(sea, n)) { island[cell] = id; return true }
            sea[cell] = true
            return false
        }
        var tries = 0
        while (tries++ < 300) {
            val pools = (0 until n * n).filter { c -> c / n < n - 1 && c % n < n - 1 && pool(sea, c / n, c % n) }
            if (pools.isEmpty()) return sea
            val corner = pools.random(random)
            val cells = listOf(corner, corner + 1, corner + n, corner + n + 1).shuffled(random)
            // Grow a neighbouring island into the pool, or start a new island there.
            val grown = cells.any { cell ->
                val ids = B6Grid.around(cell, n).map { island[it] }.filter { it >= 0 }.distinct()
                ids.size == 1 && (0 until n * n).count { island[it] == ids[0] } < maxSize && free(cell, ids[0]) && take(cell, ids[0])
            }
            if (grown) continue
            val seed = cells.firstOrNull { free(it, next) } ?: continue
            if (!take(seed, next)) continue
            val id = next++
            val want = 1 + random.nextInt(maxSize)
            var islandCells = 1
            var guard = 0
            while (islandCells < want && guard++ < 20) {
                val options = (0 until n * n).filter { c -> sea[c] && B6Grid.around(c, n).any { island[it] == id } && free(c, id) }
                if (options.isEmpty()) break
                if (take(options.random(random), id)) islandCells++
            }
        }
        return null
    }
}
