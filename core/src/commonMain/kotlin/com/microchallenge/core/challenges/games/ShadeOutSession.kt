package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Shade Out: shade squares so no number repeats in any row or column among the unshaded ones.
 * Shaded squares never sit side by side, and all unshaded squares stay joined.
 */
class ShadeOutSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : MarkPuzzleSession(ChallengeType.SHADE_OUT, difficulty, clock) {

    override val size: Int = B6Grid.side(this.difficulty, 5, 8, 3)
    private val values = IntArray(size * size)

    init {
        val n = size
        val digits = (1..n).shuffled(random)
        val rows = (0 until n).shuffled(random)
        val cols = (0 until n).shuffled(random)
        for (i in 0 until n * n) values[i] = digits[(rows[i / n] + cols[i % n]) % n]
        val shade = BooleanArray(n * n)
        val want = n * n * (14 + this.difficulty) / 100
        var count = 0
        for (cell in (0 until n * n).shuffled(random)) {
            if (count >= want) break
            if (B6Grid.around(cell, n).any { shade[it] }) continue
            shade[cell] = true
            if (B6Grid.joined(BooleanArray(n * n) { !shade[it] }, n)) count++ else shade[cell] = false
        }
        // Each shaded square copies a number from an unshaded square in its row or column.
        for (cell in 0 until n * n) if (shade[cell]) {
            val r = cell / n
            val c = cell % n
            val pool = (0 until n).map { r * n + it } + (0 until n).map { it * n + c }
            values[cell] = values[pool.filter { !shade[it] }.random(random)]
        }
        ready(shade)
    }

    fun valueAt(cell: Int): Int = values[cell]

    /** True when [cell] is unshaded and its number shows again unshaded in its row or column. */
    fun repeats(cell: Int): Boolean {
        if (marks[cell]) return false
        val n = size
        val r = cell / n
        val c = cell % n
        return (0 until n).any { k ->
            (k != c && !marks[r * n + k] && values[r * n + k] == values[cell]) ||
                (k != r && !marks[k * n + c] && values[k * n + c] == values[cell])
        }
    }

    /** True when shaded [cell] touches another shaded square. */
    fun touching(cell: Int): Boolean = marks[cell] && B6Grid.around(cell, size).any { marks[it] }

    override fun rulesMet(): Boolean =
        (0 until cellCount).none { repeats(it) || touching(it) } && B6Grid.joined(BooleanArray(cellCount) { !marks[it] }, size)
}
