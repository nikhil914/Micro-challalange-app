package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Fair Split: paint every square in one of the team colours. Each team's squares join up
 * side to side and all teams add up to the same total. One square of each team is painted
 * already. Painting a square is a move; par is one move per unpainted square.
 */
class FairSplitSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.FAIR_SPLIT, difficulty, clock) {

    val size: Int = B6Grid.side(this.difficulty, 4, 6, 4)
    val teams: Int = if (this.difficulty <= 3) 2 else if (this.difficulty <= 7) 3 else 4
    val cellCount: Int get() = size * size
    private val values = IntArray(size * size)
    private val reference = IntArray(size * size)
    private val paint = IntArray(size * size) { -1 }
    private val anchor = BooleanArray(size * size)
    override val par: Int get() = cellCount - teams

    /** Team picked for painting. */
    var brush: Int = 0
        private set

    /** Equal total every team must reach. */
    val target: Int

    init {
        val n = size
        var made = false
        var total = 0
        while (!made) made = build(random).also { if (it) total = (0 until n * n).filter { c -> reference[c] == 0 }.sumOf { c -> values[c] } }
        target = total
        for (t in 0 until teams) {
            val pick = (0 until n * n).filter { reference[it] == t }.random(random)
            anchor[pick] = true
            paint[pick] = t
        }
    }

    fun valueAt(cell: Int): Int = values[cell]
    fun teamAt(cell: Int): Int = paint[cell]
    fun isAnchor(cell: Int): Boolean = anchor[cell]
    fun teamSum(team: Int): Int = (0 until cellCount).filter { paint[it] == team }.sumOf { values[it] }
    fun teamJoined(team: Int): Boolean = B6Grid.joined(BooleanArray(cellCount) { paint[it] == team }, size)

    /** For tests: the reference team of [cell]. */
    fun answerAt(cell: Int): Int = reference[cell]

    fun pickBrush(team: Int) { if (team in 0 until teams) brush = team }

    /** Paints [cell] with the picked team, or clears it when it already has that team. */
    fun paintCell(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount || anchor[cell]) return false
        paint[cell] = if (paint[cell] == brush) -1 else brush
        countMove()
        check()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val cell = (0 until cellCount).firstOrNull { paint[it] != reference[it] } ?: return false
        paint[cell] = reference[cell]
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "$teams teams"

    private fun check() {
        if (paint.all { it >= 0 } && (0 until teams).all { teamSum(it) == target && teamJoined(it) }) markSolved()
    }

    /** Splits the board into joined teams of near-equal size, then evens out their totals. */
    private fun build(random: Random): Boolean {
        val n = size
        reference.fill(-1)
        val seeds = (0 until n * n).shuffled(random).take(teams)
        seeds.forEachIndexed { t, c -> reference[c] = t }
        val sizes = IntArray(teams) { 1 }
        var left = n * n - teams
        var guard = 0
        while (left > 0 && guard++ < 10_000) {
            val t = (0 until teams).minByOrNull { sizes[it] + random.nextInt(2) }!!
            val options = (0 until n * n).filter { c -> reference[c] < 0 && B6Grid.around(c, n).any { reference[it] == t } }
            if (options.isEmpty()) { sizes[t] = Int.MAX_VALUE / 2; continue }
            reference[options.random(random)] = t
            sizes[t]++
            left--
        }
        if (left > 0) return false
        for (c in 0 until n * n) values[c] = 1 + random.nextInt(6)
        val sums = IntArray(teams) { t -> (0 until n * n).filter { reference[it] == t }.sumOf { values[it] } }
        val goal = sums.max()
        for (t in 0 until teams) {
            var need = goal - sums[t]
            val cells = (0 until n * n).filter { reference[it] == t }
            var spins = 0
            while (need > 0 && spins++ < 1_000) {
                val c = cells.random(random)
                if (values[c] < 9) { values[c]++; need-- }
            }
            if (need > 0) return false
        }
        return true
    }
}
