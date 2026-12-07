package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Lamp Light: place lamps on white squares. A lamp lights its row and column until a wall.
 * Light every white square, never let two lamps shine on each other, and give each numbered
 * wall exactly that many lamps beside it.
 */
class LampLightSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : MarkPuzzleSession(ChallengeType.LAMP_LIGHT, difficulty, clock) {

    override val size: Int = B6Grid.side(this.difficulty, 5, 8, 3)
    private val walls = BooleanArray(size * size)
    private val numbers = IntArray(size * size) { -1 }

    init {
        val n = size
        for (i in walls.indices) walls[i] = random.nextDouble() < 0.2
        // Greedy lamps on unlit squares light everything and never see each other.
        val lamps = BooleanArray(n * n)
        for (cell in (0 until n * n).shuffled(random)) {
            if (!walls[cell] && !litBy(lamps, cell)) lamps[cell] = true
        }
        val showShare = 1.0 - 0.05 * this.difficulty
        for (cell in 0 until n * n) {
            if (walls[cell] && random.nextDouble() < showShare) numbers[cell] = B6Grid.around(cell, n).count { lamps[it] }
        }
        ready(lamps)
    }

    fun isWall(cell: Int): Boolean = walls[cell]

    /** The number on a wall, or -1. */
    fun numberAt(cell: Int): Int = numbers[cell]

    override fun isFixed(cell: Int): Boolean = walls[cell]

    fun isLit(cell: Int): Boolean = !walls[cell] && (marks[cell] || litBy(marks, cell))

    /** True when the lamp on [cell] shines on another lamp. */
    fun clashes(cell: Int): Boolean = marks[cell] && litBy(marks, cell)

    /** True when the wall on [cell] has more lamps beside it than its number. */
    fun wallOver(cell: Int): Boolean = numbers[cell] >= 0 && B6Grid.around(cell, size).count { marks[it] } > numbers[cell]

    override fun rulesMet(): Boolean = (0 until cellCount).all { c ->
        if (walls[c]) numbers[c] < 0 || B6Grid.around(c, size).count { marks[it] } == numbers[c]
        else isLit(c) && !clashes(c)
    }

    /** True when a lamp in [lamps] (other than on [cell]) shines on [cell]. */
    private fun litBy(lamps: BooleanArray, cell: Int): Boolean {
        val n = size
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            var r = cell / n + dr
            var c = cell % n + dc
            while (r in 0 until n && c in 0 until n && !walls[r * n + c]) {
                if (lamps[r * n + c]) return true
                r += dr; c += dc
            }
        }
        return false
    }
}
