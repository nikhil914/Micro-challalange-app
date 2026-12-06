package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Box Split: cut the grid into rectangles so each rectangle holds exactly one number, equal
 * to its number of squares.
 *
 * Grids are 5x5, 6x6 or 7x7. A random tiling into rectangles of 2 or more squares is made,
 * one square in each gets its area as a clue, and the layout is kept only when a solver
 * finds exactly one answer. Drag from corner to corner to draw a rectangle (it replaces any
 * it overlaps); tap a rectangle to remove it. Each drawn or removed rectangle is a move;
 * par is the number of rectangles.
 */
class BoxSplitSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.BOX_SPLIT, difficulty, clock) {

    /** A rectangle of squares, inclusive bounds. */
    data class Box(val top: Int, val left: Int, val bottom: Int, val right: Int) {
        val area: Int get() = (bottom - top + 1) * (right - left + 1)
        fun contains(r: Int, c: Int) = r in top..bottom && c in left..right
        fun overlaps(o: Box) = top <= o.bottom && o.top <= bottom && left <= o.right && o.left <= right
    }

    val size: Int = when {
        this.difficulty <= 3 -> 5
        this.difficulty <= 7 -> 6
        else -> 7
    }

    private val maxArea: Int = 4 + this.difficulty / 2

    /** Clue value per square, 0 for none. */
    private val clues: IntArray
    private val solution: List<Box>
    private val drawn = mutableListOf<Box>()

    init {
        var made: Pair<List<Box>, IntArray>? = null
        while (made == null) {
            val tiles = tile(random) ?: continue
            val clue = IntArray(size * size)
            for (b in tiles) {
                val r = b.top + random.nextInt(b.bottom - b.top + 1)
                val c = b.left + random.nextInt(b.right - b.left + 1)
                clue[r * size + c] = b.area
            }
            if (countSolutions(clue, 2) == 1) made = tiles to clue
        }
        solution = made.first
        clues = made.second
    }

    override val par: Int get() = solution.size

    val cellCount: Int get() = size * size

    fun clueAt(cell: Int): Int = clues[cell]

    val boxes: List<Box> get() = drawn

    /** Rectangle covering [cell], or null. */
    fun boxAt(cell: Int): Box? = drawn.firstOrNull { it.contains(cell / size, cell % size) }

    /** True when [box] holds exactly one clue and that clue equals its area. */
    fun isValid(box: Box): Boolean {
        var found = 0
        var value = 0
        for (r in box.top..box.bottom) for (c in box.left..box.right) {
            val v = clues[r * size + c]
            if (v > 0) { found++; value = v }
        }
        return found == 1 && value == box.area
    }

    /** Draws the rectangle spanned by squares [a] and [b], replacing any it overlaps. */
    fun draw(a: Int, b: Int): Boolean {
        if (!isActive || a !in 0 until cellCount || b !in 0 until cellCount) return false
        val box = Box(minOf(a / size, b / size), minOf(a % size, b % size), maxOf(a / size, b / size), maxOf(a % size, b % size))
        if (drawn.contains(box)) return false
        drawn.removeAll { it.overlaps(box) }
        drawn.add(box)
        countMove()
        check()
        return true
    }

    /** Removes the rectangle covering [cell]. */
    fun erase(cell: Int): Boolean {
        if (!isActive) return false
        val box = boxAt(cell) ?: return false
        drawn.remove(box)
        countMove()
        return true
    }

    private fun check() {
        if (drawn.sumOf { it.area } == cellCount && drawn.all { isValid(it) }) markSolved()
    }

    override val canHint: Boolean get() = isActive && solution.any { it !in drawn }

    override fun hint(): Boolean {
        if (!canHint) return false
        val box = solution.first { it !in drawn }
        drawn.removeAll { it.overlaps(box) }
        drawn.add(box)
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"

    /** Random tiling into rectangles of area 2..[maxArea], or null if it painted itself into a corner. */
    private fun tile(random: Random): List<Box>? {
        val n = size
        val covered = BooleanArray(n * n)
        val out = mutableListOf<Box>()
        while (true) {
            val first = covered.indexOfFirst { !it }
            if (first < 0) return out
            val r = first / n
            val c = first % n
            var maxW = 0
            while (c + maxW < n && !covered[r * n + c + maxW]) maxW++
            val options = mutableListOf<Box>()
            for (h in 1..n - r) for (w in 1..maxW) {
                val area = w * h
                if (area < 2 || area > maxArea) continue
                var free = true
                for (rr in r until r + h) for (cc in c until c + w) if (covered[rr * n + cc]) free = false
                if (free) options.add(Box(r, c, r + h - 1, c + w - 1))
            }
            if (options.isEmpty()) return null
            val b = options[random.nextInt(options.size)]
            for (rr in b.top..b.bottom) for (cc in b.left..b.right) covered[rr * n + cc] = true
            out.add(b)
        }
    }

    /** Counts tilings that fit [clue], stopping at [limit]. */
    private fun countSolutions(clue: IntArray, limit: Int): Int {
        val n = size
        val clueCells = (0 until n * n).filter { clue[it] > 0 }
        val options = clueCells.map { cell ->
            val r0 = cell / n
            val c0 = cell % n
            val a = clue[cell]
            buildList {
                for (h in 1..a) {
                    if (a % h != 0) continue
                    val w = a / h
                    for (top in r0 - h + 1..r0) for (left in c0 - w + 1..c0) {
                        if (top < 0 || left < 0 || top + h > n || left + w > n) continue
                        val b = Box(top, left, top + h - 1, left + w - 1)
                        val others = clueCells.count { it != cell && b.contains(it / n, it % n) }
                        if (others == 0) add(b)
                    }
                }
            }
        }.sortedBy { it.size }
        val used = BooleanArray(n * n)
        var count = 0
        fun place(i: Int) {
            if (count >= limit) return
            if (i == options.size) { count++; return }
            for (b in options[i]) {
                var free = true
                for (r in b.top..b.bottom) for (c in b.left..b.right) if (used[r * n + c]) free = false
                if (!free) continue
                for (r in b.top..b.bottom) for (c in b.left..b.right) used[r * n + c] = true
                place(i + 1)
                for (r in b.top..b.bottom) for (c in b.left..b.right) used[r * n + c] = false
                if (count >= limit) return
            }
        }
        place(0)
        return count
    }
}
