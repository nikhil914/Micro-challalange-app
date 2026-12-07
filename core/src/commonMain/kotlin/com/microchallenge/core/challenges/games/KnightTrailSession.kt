package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Knight Trail: starting from the marked square, hop like a chess knight (two one way, one
 * across) onto every open square exactly once. Tap the last square to step back. Any full
 * trail wins; par is one hop per open square.
 */
class KnightTrailSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.KNIGHT_TRAIL, difficulty, clock) {

    val size: Int = B6Grid.side(this.difficulty, 5, 7, 4)
    private val open = BooleanArray(size * size)
    private val reference: List<Int>
    private val path = ArrayList<Int>()
    override val par: Int

    init {
        val want = (6 + this.difficulty * 3).coerceAtMost(size * size - 2)
        var best = emptyList<Int>()
        repeat(40) {
            if (best.size >= want) return@repeat
            val walk = randomWalk(random, want)
            if (walk.size > best.size) best = walk
        }
        reference = best
        reference.forEach { open[it] = true }
        path += reference[0]
        par = reference.size - 1
    }

    val openCount: Int get() = reference.size
    val trail: List<Int> get() = path
    fun isOpen(cell: Int): Boolean = open[cell]
    fun isVisited(cell: Int): Boolean = cell in path

    /** Squares the knight can hop to now. */
    fun targets(): List<Int> = hops(path.last()).filter { open[it] && it !in path }

    /** Hops to [cell], or steps back when [cell] is the knight's square. */
    fun tap(cell: Int): Boolean {
        if (!isActive) return false
        if (cell == path.last()) return undo()
        if (cell !in targets()) return false
        path += cell
        countMove()
        if (path.size == reference.size) markSolved()
        return true
    }

    fun undo(): Boolean {
        if (!isActive || path.size < 2) return false
        path.removeAt(path.size - 1)
        countMove()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val onPlan = path.indices.all { path[it] == reference[it] }
        val next = if (onPlan) reference[path.size] else completeTrail(path.toMutableList())
        if (next == null) {
            if (path.size < 2) return false
            path.removeAt(path.size - 1)
        } else {
            path += next
        }
        countHint()
        if (path.size == reference.size) markSolved()
        return true
    }

    override fun detailExtra(): String = "${reference.size} squares"

    private fun hops(cell: Int): List<Int> {
        val r = cell / size
        val c = cell % size
        val out = ArrayList<Int>(8)
        for ((dr, dc) in JUMPS) {
            val nr = r + dr
            val nc = c + dc
            if (nr in 0 until size && nc in 0 until size) out += nr * size + nc
        }
        return out
    }

    /** A random knight walk that prefers squares with few exits, so it runs long. */
    private fun randomWalk(random: Random, want: Int): List<Int> {
        val walk = mutableListOf(random.nextInt(size * size))
        val used = BooleanArray(size * size).also { it[walk[0]] = true }
        while (walk.size < want) {
            val options = hops(walk.last()).filter { !used[it] }
            if (options.isEmpty()) break
            val fewest = options.minOf { o -> hops(o).count { !used[it] } }
            val pick = options.filter { o -> hops(o).count { !used[it] } <= fewest + 1 }.random(random)
            walk += pick
            used[pick] = true
        }
        return walk
    }

    /** Next hop of some full trail that extends [trail], or null when there is none (search capped). */
    private fun completeTrail(trail: MutableList<Int>): Int? {
        val used = BooleanArray(size * size).also { u -> trail.forEach { u[it] = true } }
        var budget = 200_000
        val firstHop = trail.size
        fun go(): Boolean {
            if (trail.size == reference.size) return true
            if (budget-- <= 0) return false
            val options = hops(trail.last()).filter { open[it] && !used[it] }
                .sortedBy { o -> hops(o).count { open[it] && !used[it] } }
            for (o in options) {
                trail += o; used[o] = true
                if (go()) return true
                trail.removeAt(trail.size - 1); used[o] = false
            }
            return false
        }
        return if (go() && trail.size > firstHop) trail[firstHop] else null
    }

    companion object {
        private val JUMPS = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
    }
}
