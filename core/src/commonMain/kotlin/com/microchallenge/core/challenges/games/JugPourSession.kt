package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Jug Pour: measure exactly [target] litres in any one jug.
 *
 * Levels 1-5: two empty jugs and a tap; fill a jug, empty it, or pour one into another.
 * Levels 6-10: three jugs, the biggest one full, no tap: pouring only.
 * A pour stops when the source is empty or the destination is full. Capacities and the
 * target are drawn at random; a breadth-first search over all jug states keeps a target
 * whose shortest solution has a level-based length, which is the par.
 */
class JugPourSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.JUG_POUR, difficulty, clock) {

    /** True when jugs can be filled from the tap and emptied (levels 1-5). */
    val hasTap: Boolean = this.difficulty <= 5

    val capacities: IntArray
    val target: Int
    private val amounts: IntArray

    override val par: Int

    init {
        val (lo, hi) = when (this.difficulty) {
            1 -> 2 to 3
            2 -> 3 to 4
            3 -> 4 to 5
            4 -> 5 to 6
            5 -> 6 to 8
            6 -> 3 to 4
            7 -> 4 to 6
            8 -> 5 to 7
            9 -> 6 to 9
            else -> 7 to 12
        }
        var chosen: Triple<IntArray, Int, Int>? = null
        var attempt = 0
        while (chosen == null) {
            attempt++
            val caps = if (hasTap) {
                val a = 2 + random.nextInt(6)
                val b = a + 1 + random.nextInt(6)
                intArrayOf(a, b)
            } else {
                val big = 8 + random.nextInt(7)
                val mid = 3 + random.nextInt(big - 4)
                val small = 2 + random.nextInt(mid - 2)
                intArrayOf(big, mid, small)
            }
            val start = startState(caps)
            val dist = distancesFrom(start, caps)
            // Shortest solution for every amount that can show up in a jug.
            val best = HashMap<Int, Int>()
            for ((state, d) in dist) for (v in decode(state, caps.size)) {
                if (v == 0 || start.contains(v)) continue
                if (d < (best[v] ?: Int.MAX_VALUE)) best[v] = d
            }
            // Relax the step window if a long search finds nothing.
            val slack = attempt / 40
            val fits = best.filter { (_, d) -> d in (lo - slack)..(hi + slack) }.keys.sorted()
            if (fits.isNotEmpty()) {
                val t = fits[random.nextInt(fits.size)]
                chosen = Triple(caps, t, best.getValue(t))
            }
        }
        capacities = chosen.first
        target = chosen.second
        par = chosen.third
        amounts = startState(capacities)
    }

    val jugCount: Int get() = capacities.size

    fun amount(jug: Int): Int = amounts[jug]

    /** Fills [jug] from the tap (levels 1-5 only). */
    fun fill(jug: Int): Boolean = act { if (hasTap && jug in amounts.indices && amounts[jug] < capacities[jug]) { amounts[jug] = capacities[jug]; true } else false }

    /** Empties [jug] down the drain (levels 1-5 only). */
    fun empty(jug: Int): Boolean = act { if (hasTap && jug in amounts.indices && amounts[jug] > 0) { amounts[jug] = 0; true } else false }

    /** Pours [from] into [to] until [from] is empty or [to] is full. */
    fun pour(from: Int, to: Int): Boolean = act {
        if (from !in amounts.indices || to !in amounts.indices || from == to) return@act false
        val n = minOf(amounts[from], capacities[to] - amounts[to])
        if (n <= 0) return@act false
        amounts[from] -= n
        amounts[to] += n
        true
    }

    private inline fun act(change: () -> Boolean): Boolean {
        if (!isActive || !change()) return false
        countMove()
        if (amounts.any { it == target }) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val next = nextStepToGoal() ?: return false
        next.indices.forEach { amounts[it] = next[it] }
        countHint()
        if (amounts.any { it == target }) markSolved()
        return true
    }

    /** First state on a shortest path from now to a solved state. */
    private fun nextStepToGoal(): IntArray? {
        val start = encode(amounts)
        val parent = HashMap<Int, Int>()
        parent[start] = start
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            val vals = decode(s, capacities.size)
            if (s != start && vals.any { it == target }) {
                var cur = s
                while (parent.getValue(cur) != start) cur = parent.getValue(cur)
                return decode(cur, capacities.size)
            }
            for (n in neighbours(vals, capacities, hasTap)) {
                val e = encode(n)
                if (e !in parent) { parent[e] = s; queue.addLast(e) }
            }
        }
        return null
    }

    override fun detailExtra(): String = "${target} L"

    private fun startState(caps: IntArray): IntArray =
        if (caps.size == 2) IntArray(2) else intArrayOf(caps[0], 0, 0)

    private fun distancesFrom(start: IntArray, caps: IntArray): Map<Int, Int> {
        val dist = HashMap<Int, Int>()
        val s0 = encode(start)
        dist[s0] = 0
        val queue = ArrayDeque(listOf(s0))
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            val d = dist.getValue(s)
            for (n in neighbours(decode(s, caps.size), caps, caps.size == 2)) {
                val e = encode(n)
                if (e !in dist) { dist[e] = d + 1; queue.addLast(e) }
            }
        }
        return dist
    }

    companion object {
        fun encode(a: IntArray): Int = a.fold(0) { acc, v -> acc * 16 + v }

        fun decode(s: Int, n: Int): IntArray {
            val out = IntArray(n)
            var x = s
            for (i in n - 1 downTo 0) { out[i] = x % 16; x /= 16 }
            return out
        }

        fun neighbours(a: IntArray, caps: IntArray, tap: Boolean): List<IntArray> {
            val out = mutableListOf<IntArray>()
            for (i in a.indices) {
                if (tap && a[i] < caps[i]) out.add(a.copyOf().also { it[i] = caps[i] })
                if (tap && a[i] > 0) out.add(a.copyOf().also { it[i] = 0 })
                for (j in a.indices) {
                    if (i == j) continue
                    val n = minOf(a[i], caps[j] - a[j])
                    if (n > 0) out.add(a.copyOf().also { it[i] -= n; it[j] += n })
                }
            }
            return out
        }
    }
}
