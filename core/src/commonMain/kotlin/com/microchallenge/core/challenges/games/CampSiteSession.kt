package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Camp Site: pitch one tent beside (not diagonal to) each tree. Tents never touch each other,
 * not even at corners, and the numbers on the edges say how many tents each row and column holds.
 */
class CampSiteSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : MarkPuzzleSession(ChallengeType.CAMP_SITE, difficulty, clock) {

    override val size: Int = B6Grid.side(this.difficulty, 5, 8, 3)
    private val trees = BooleanArray(size * size)
    val rowCounts: IntArray
    val columnCounts: IntArray

    init {
        val n = size
        val tents = BooleanArray(n * n)
        val want = n * n / 5 + this.difficulty / 3
        var placed = 0
        for (cell in (0 until n * n).shuffled(random)) {
            if (placed >= want) break
            if (trees[cell] || tents[cell] || touchesTent(tents, cell)) continue
            val spots = B6Grid.around(cell, n).filter { !trees[it] && !tents[it] }
            if (spots.isEmpty()) continue
            tents[cell] = true
            trees[spots.random(random)] = true
            placed++
        }
        rowCounts = IntArray(n) { r -> (0 until n).count { tents[r * n + it] } }
        columnCounts = IntArray(n) { c -> (0 until n).count { tents[it * n + c] } }
        ready(tents)
    }

    fun isTree(cell: Int): Boolean = trees[cell]
    override fun isFixed(cell: Int): Boolean = trees[cell]

    /** True when the tent on [cell] touches another tent. */
    fun crowded(cell: Int): Boolean = marks[cell] && touchesTent(marks, cell)

    fun tentsInRow(r: Int): Int = (0 until size).count { marks[r * size + it] }
    fun tentsInColumn(c: Int): Int = (0 until size).count { marks[it * size + c] }

    override fun rulesMet(): Boolean {
        val n = size
        if ((0 until n).any { tentsInRow(it) != rowCounts[it] || tentsInColumn(it) != columnCounts[it] }) return false
        if ((0 until n * n).any { crowded(it) }) return false
        // Every tree needs its own tent beside it: a matching between trees and tents.
        val treeCells = (0 until n * n).filter { trees[it] }
        if (treeCells.size != marks.count { it }) return false
        val owner = HashMap<Int, Int>()
        fun claim(tree: Int, seen: HashSet<Int>): Boolean {
            for (t in B6Grid.around(tree, n)) {
                if (!marks[t] || !seen.add(t)) continue
                val other = owner[t]
                if (other == null || claim(other, seen)) { owner[t] = tree; return true }
            }
            return false
        }
        return treeCells.all { claim(it, HashSet()) }
    }

    /** True when a tent in [tents] sits in one of the 8 squares around [cell] (not counting [except]). */
    private fun touchesTent(tents: BooleanArray, cell: Int, except: Int = -1): Boolean {
        val n = size
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val r = cell / n + dr
            val c = cell % n + dc
            if (r in 0 until n && c in 0 until n && r * n + c != except && tents[r * n + c]) return true
        }
        return false
    }
}
