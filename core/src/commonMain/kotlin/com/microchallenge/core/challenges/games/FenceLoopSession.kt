package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Fence Loop: tap squares to put them inside one fenced field. The fence is the edge of the
 * field, one closed loop. A number says how many of that square's four sides have fence on
 * them. The field is one piece with no holes, and the fence never touches itself at a corner.
 */
class FenceLoopSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : MarkPuzzleSession(ChallengeType.FENCE_LOOP, difficulty, clock) {

    override val size: Int = B6Grid.side(this.difficulty, 5, 7, 4)
    private val clues = IntArray(size * size) { -1 }

    init {
        val n = size
        val field = BooleanArray(n * n)
        val target = (n * n * (0.4 + 0.015 * this.difficulty)).toInt()
        field[(n / 2) * n + n / 2] = true
        var count = 1
        var tries = 0
        while (count < target && tries++ < 2_000) {
            val edge = (0 until n * n).filter { c -> !field[c] && B6Grid.around(c, n).any { field[it] } }
            if (edge.isEmpty()) break
            val cell = edge.random(random)
            field[cell] = true
            if (shapeOk(field)) count++ else field[cell] = false
        }
        val show = 0.85 - 0.04 * this.difficulty
        for (cell in 0 until n * n) if (random.nextDouble() < show) clues[cell] = sides(field, cell)
        ready(field)
    }

    /** The clue on [cell], or -1. */
    fun clueAt(cell: Int): Int = clues[cell]

    /** Fence sides of [cell] as the player has it now. */
    fun fenceAround(cell: Int): Int = sides(marks, cell)

    /** True when [cell] is inside and its neighbour on [side] (0 up, 1 right, 2 down, 3 left) is not, or the reverse. */
    fun fenceOn(cell: Int, side: Int): Boolean {
        val n = size
        val r = cell / n + listOf(-1, 0, 1, 0)[side]
        val c = cell % n + listOf(0, 1, 0, -1)[side]
        val other = if (r in 0 until n && c in 0 until n) marks[r * n + c] else false
        return marks[cell] != other
    }

    override fun rulesMet(): Boolean =
        marks.any { it } && (0 until cellCount).all { clues[it] < 0 || sides(marks, it) == clues[it] } && shapeOk(marks)

    private fun sides(field: BooleanArray, cell: Int): Int {
        val n = size
        val r = cell / n
        val c = cell % n
        var out = 0
        for ((dr, dc) in listOf(-1 to 0, 0 to 1, 1 to 0, 0 to -1)) {
            val nr = r + dr
            val nc = c + dc
            val other = if (nr in 0 until n && nc in 0 until n) field[nr * n + nc] else false
            if (other != field[cell]) out++
        }
        return out
    }

    /** One piece, no holes (every outside square reaches the edge), no corner-touching. */
    private fun shapeOk(field: BooleanArray): Boolean {
        val n = size
        if (!B6Grid.joined(field, n)) return false
        val reach = BooleanArray(n * n)
        val stack = ArrayDeque<Int>()
        for (c in 0 until n * n) {
            val r = c / n
            val col = c % n
            if (!field[c] && (r == 0 || col == 0 || r == n - 1 || col == n - 1)) { reach[c] = true; stack.addLast(c) }
        }
        while (stack.isNotEmpty()) {
            val x = stack.removeLast()
            for (y in B6Grid.around(x, n)) if (!field[y] && !reach[y]) { reach[y] = true; stack.addLast(y) }
        }
        if ((0 until n * n).any { !field[it] && !reach[it] }) return false
        for (r in 0 until n - 1) for (c in 0 until n - 1) {
            val a = field[r * n + c]
            val b = field[r * n + c + 1]
            val d = field[(r + 1) * n + c]
            val e = field[(r + 1) * n + c + 1]
            if (a == e && b == d && a != b) return false
        }
        return true
    }
}
