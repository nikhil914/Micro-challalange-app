package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Crown Rows: place one crown in every row, every column and every colour zone. No two
 * crowns may touch, not even at a corner.
 *
 * Boards are 5x5 to 8x8 with as many zones as rows. A random non-touching crown layout is
 * drawn, zones are grown outward from each crown at random, and the board is kept only when
 * a solver finds exactly one answer. Tapping a square cycles empty, dot (a note to self),
 * crown. Each crown placed is a move; par is one per row.
 */
class CrownRowsSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.CROWN_ROWS, difficulty, clock) {

    val size: Int = when {
        this.difficulty <= 3 -> 5
        this.difficulty <= 6 -> 6
        this.difficulty <= 8 -> 7
        else -> 8
    }

    val cellCount: Int get() = size * size

    /** Zone index (0 until [size]) for every square. */
    private val zones: IntArray

    /** Crown column for every row in the answer. */
    private val answer: IntArray

    private val marks = IntArray(size * size)

    init {
        var made: Pair<IntArray, IntArray>? = null
        while (made == null) {
            val cols = crownLayout(random) ?: continue
            val z = growZones(cols, random)
            if (makeUnique(z, cols, random)) made = z to cols
        }
        zones = made.first
        answer = made.second
    }

    override val par: Int get() = size

    fun zoneAt(cell: Int): Int = zones[cell]

    /** [EMPTY], [DOT] or [CROWN]. */
    fun markAt(cell: Int): Int = marks.getOrElse(cell) { EMPTY }

    fun isAnswer(cell: Int): Boolean = answer[cell / size] == cell % size

    val crownCount: Int get() = marks.count { it == CROWN }

    /** Cycles [cell] through empty, dot, crown. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount) return false
        marks[cell] = (marks[cell] + 1) % 3
        if (marks[cell] == CROWN) countMove()
        check()
        return true
    }

    /** True when the crown on [cell] shares a row, column or zone with another crown, or touches one. */
    fun hasConflict(cell: Int): Boolean {
        if (markAt(cell) != CROWN) return false
        val r = cell / size
        val c = cell % size
        for (o in 0 until cellCount) {
            if (o == cell || marks[o] != CROWN) continue
            val orow = o / size
            val ocol = o % size
            if (orow == r || ocol == c || zones[o] == zones[cell]) return true
            if (abs(orow - r) <= 1 && abs(ocol - c) <= 1) return true
        }
        return false
    }

    private fun check() {
        if ((0 until cellCount).all { (marks[it] == CROWN) == isAnswer(it) }) markSolved()
    }

    override val canHint: Boolean get() = isActive

    override fun hint(): Boolean {
        if (!canHint) return false
        val wrong = (0 until cellCount).firstOrNull { marks[it] == CROWN && !isAnswer(it) }
        if (wrong != null) {
            marks[wrong] = DOT
        } else {
            val row = (0 until size).first { marks[it * size + answer[it]] != CROWN }
            marks[row * size + answer[row]] = CROWN
        }
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"

    private fun crownLayout(random: Random): IntArray? {
        val cols = IntArray(size)
        val used = BooleanArray(size)
        fun place(r: Int): Boolean {
            if (r == size) return true
            for (c in (0 until size).shuffled(random)) {
                if (used[c] || (r > 0 && abs(cols[r - 1] - c) <= 1)) continue
                cols[r] = c; used[c] = true
                if (place(r + 1)) return true
                used[c] = false
            }
            return false
        }
        return if (place(0)) cols else null
    }

    private fun growZones(cols: IntArray, random: Random): IntArray {
        val n = size
        val z = IntArray(n * n) { -1 }
        for (r in 0 until n) z[r * n + cols[r]] = r
        var left = n * n - n
        while (left > 0) {
            val r = random.nextInt(n * n)
            if (z[r] < 0) continue
            val nb = neighbours(r).filter { z[it] < 0 }
            if (nb.isEmpty()) continue
            z[nb[random.nextInt(nb.size)]] = z[r]
            left--
        }
        return z
    }

    /**
     * Repairs [z] until [cols] is its only answer: while another answer exists, one of its
     * crowns that isn't in [cols] moves to a neighbouring zone (keeping every zone connected).
     * Returns false if that gets stuck, so the caller draws a fresh board.
     */
    private fun makeUnique(z: IntArray, cols: IntArray, random: Random): Boolean {
        val n = size
        repeat(n * n * 4) {
            val other = otherSolution(z, cols) ?: return true
            val rows = (0 until n).filter { other[it] != cols[it] }.shuffled(random)
            for (r in rows) {
                val cell = r * n + other[r]
                val options = neighbours(cell).map { z[it] }.filter { it != z[cell] }.distinct().shuffled(random)
                val old = z[cell]
                for (zone in options) {
                    z[cell] = zone
                    if (connected(z, old)) return@repeat
                }
                z[cell] = old
            }
            return false
        }
        return otherSolution(z, cols) == null
    }

    /** True when every square of [zone] is reachable from every other through the zone. */
    private fun connected(z: IntArray, zone: Int): Boolean {
        val cells = z.indices.filter { z[it] == zone }
        if (cells.isEmpty()) return false
        val seen = BooleanArray(z.size)
        val stack = ArrayDeque(listOf(cells.first()))
        seen[cells.first()] = true
        var count = 1
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            for (nb in neighbours(i)) if (!seen[nb] && z[nb] == zone) { seen[nb] = true; count++; stack.addLast(nb) }
        }
        return count == cells.size
    }

    /** Some answer for zones [z] other than [cols], or null. */
    private fun otherSolution(z: IntArray, cols: IntArray): IntArray? {
        val n = size
        val pick = IntArray(n)
        val colUsed = BooleanArray(n)
        val zoneUsed = BooleanArray(n)
        fun place(r: Int): Boolean {
            if (r == n) return !pick.contentEquals(cols)
            for (c in 0 until n) {
                if (colUsed[c] || zoneUsed[z[r * n + c]]) continue
                if (r > 0 && abs(pick[r - 1] - c) <= 1) continue
                pick[r] = c; colUsed[c] = true; zoneUsed[z[r * n + c]] = true
                if (place(r + 1)) return true
                colUsed[c] = false; zoneUsed[z[r * n + c]] = false
            }
            return false
        }
        return if (place(0)) pick.copyOf() else null
    }

    private fun neighbours(i: Int): List<Int> {
        // Read the grid size first: inside buildList, `size` would mean the list's size.
        val n = size
        val r = i / n
        val c = i % n
        return buildList {
            if (r > 0) add(i - n)
            if (r < n - 1) add(i + n)
            if (c > 0) add(i - 1)
            if (c < n - 1) add(i + 1)
        }
    }

    companion object {
        const val EMPTY = 0
        const val DOT = 1
        const val CROWN = 2
    }
}
