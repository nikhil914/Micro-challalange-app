package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Number Snake: every square gets a number from 1 to N, and each number sits right next to
 * (above, below, left or right of) the one before it, so 1..N runs as one snake.
 *
 * Grids are 4x4, 5x5 or 6x6. The snake is a random path through every square (a serpentine
 * path shuffled by "backbite" moves). 1 and N are always shown; other numbers are hidden in
 * random order while a solver still finds exactly one answer, down to a level target.
 *
 * Play: tap a number to pick it, then tap an empty square next to it to write the next
 * number (or the previous one when counting down). Each written or erased number is a move;
 * par is the number of squares to fill.
 */
class NumberSnakeSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.NUMBER_SNAKE, difficulty, clock) {

    val size: Int = when {
        this.difficulty <= 3 -> 4
        this.difficulty <= 7 -> 5
        else -> 6
    }

    val cellCount: Int get() = size * size

    /** Highest number (the snake's length). */
    val last: Int get() = cellCount

    private val solution: IntArray
    private val given: BooleanArray
    private val values: IntArray

    /** Square holding the number that the next tap continues from, or -1. */
    var selected: Int = -1
        private set

    /** True to write the next higher number, false to write the next lower one. */
    var countingUp: Boolean = true
        private set

    init {
        val n = size
        val path = randomPath(random)
        solution = IntArray(n * n)
        path.forEachIndexed { i, cell -> solution[cell] = i + 1 }
        val target = when (this.difficulty) {
            1 -> 8; 2 -> 6; 3 -> 5
            4 -> 11; 5 -> 10; 6 -> 9; 7 -> 8
            8 -> 14; 9 -> 12; else -> 11
        }
        given = BooleanArray(n * n) { true }
        var givens = n * n
        for (cell in (0 until n * n).shuffled(random)) {
            if (givens <= target) break
            if (solution[cell] == 1 || solution[cell] == last) continue
            given[cell] = false
            if (countSolutions(given, 2) == 1) givens-- else given[cell] = true
        }
        values = IntArray(n * n) { if (given[it]) solution[it] else 0 }
    }

    override val par: Int = given.count { !it }

    fun valueAt(cell: Int): Int = values.getOrElse(cell) { 0 }

    fun isGiven(cell: Int): Boolean = given.getOrElse(cell) { false }

    fun solutionAt(cell: Int): Int = solution[cell]

    /** True when [a] and [b] share a side. */
    fun adjacent(a: Int, b: Int): Boolean =
        abs(a / size - b / size) + abs(a % size - b % size) == 1

    fun setCountingUp(up: Boolean) {
        countingUp = up
    }

    /** Number the next tap on an empty neighbour would write, or 0 if none. */
    val nextNumber: Int
        get() {
            if (selected < 0) return 0
            val k = values[selected] + if (countingUp) 1 else -1
            return if (k in 1..last && values.none { it == k }) k else 0
        }

    /** Tap a numbered square to pick it; tap an empty neighbour of the picked square to write [nextNumber]. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount) return false
        if (values[cell] != 0) {
            selected = cell
            return true
        }
        val k = nextNumber
        if (k == 0 || !adjacent(selected, cell)) return false
        values[cell] = k
        selected = cell
        countMove()
        check()
        return true
    }

    /** Erases the picked square (not a given one). */
    fun erase(): Boolean {
        val cell = selected
        if (!isActive || cell < 0 || given[cell] || values[cell] == 0) return false
        values[cell] = 0
        selected = -1
        countMove()
        return true
    }

    private fun check() {
        if (values.contentEquals(solution)) markSolved()
    }

    override val canHint: Boolean get() = isActive && values.indices.any { values[it] != solution[it] }

    override fun hint(): Boolean {
        if (!canHint) return false
        // Prefer extending from the picked number; otherwise the lowest missing number.
        val wanted = nextNumber.takeIf { it > 0 } ?: (1..last).first { k -> values.indices.none { values[it] == k && solution[it] == k } }
        val cell = solution.indexOf(wanted)
        for (i in values.indices) if (values[i] == wanted && !given[i]) values[i] = 0
        values[cell] = wanted
        selected = cell
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"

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

    private fun randomPath(random: Random): List<Int> {
        val n = size
        var path = (0 until n).flatMap { r -> (0 until n).map { c -> r * n + if (r % 2 == 0) c else n - 1 - c } }
        repeat(n * n * 12) {
            if (random.nextBoolean()) path = path.asReversed().toList()
            val end = path.last()
            val options = neighbours(end).filter { it != path[path.size - 2] }
            if (options.isEmpty()) return@repeat
            val nb = options[random.nextInt(options.size)]
            val k = path.indexOf(nb)
            path = path.subList(0, k + 1) + path.subList(k + 1, path.size).asReversed()
        }
        return if (random.nextBoolean()) path else path.asReversed()
    }

    /** Counts snakes matching the shown numbers, stopping at [limit]. Gives up (returns [limit]) past a work budget. */
    private fun countSolutions(shown: BooleanArray, limit: Int): Int {
        val n = size
        val pos = IntArray(last + 1) { -1 }
        val reserved = BooleanArray(n * n)
        for (i in 0 until n * n) if (shown[i]) { pos[solution[i]] = i; reserved[i] = true }
        val givenAfter = IntArray(last + 2) { -1 }
        var nextGiven = -1
        for (k in last downTo 1) { givenAfter[k] = nextGiven; if (pos[k] >= 0) nextGiven = k }
        val used = BooleanArray(n * n)
        var count = 0
        var budget = 200_000
        val fixed = IntArray(last + 1) { pos[it] }
        fun dist(a: Int, b: Int) = abs(a / n - b / n) + abs(a % n - b % n)
        fun place(k: Int, at: Int) {
            if (count >= limit || --budget < 0) return
            if (k == last) { count++; return }
            val nk = k + 1
            val g = givenAfter[k]
            val candidates = if (fixed[nk] >= 0) listOf(fixed[nk]) else neighbours(at)
            for (c in candidates) {
                if (fixed[nk] >= 0) { if (dist(c, at) != 1) continue } else if (used[c] || reserved[c]) continue
                if (g > nk) {
                    val d = dist(c, fixed[g])
                    if (d > g - nk || (g - nk - d) % 2 != 0) continue
                }
                used[c] = true
                place(nk, c)
                used[c] = false
                if (count >= limit || budget < 0) return
            }
        }
        val one = fixed[1]
        used[one] = true
        place(1, one)
        return if (budget < 0) limit else count
    }
}
