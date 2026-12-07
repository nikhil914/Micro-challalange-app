package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Island Bridges: join the islands with straight bridges along rows and columns. Each island's
 * number is how many bridges touch it; two islands can share one or two bridges; bridges never
 * cross; and every island ends up connected.
 *
 * Islands are placed by growing a random tree of bridges across a 5x5 to 8x8 sea (plus a few
 * extra links), and the layout is kept only when a solver finds exactly one answer.
 * Tap an island, then a neighbour in line with it: each pair of taps adds a bridge
 * (none, one, two, then none again). Each change is a move; par is the number of bridges.
 */
class IslandBridgesSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.ISLAND_BRIDGES, difficulty, clock) {

    /** A possible bridge between islands [a] and [b] (indexes into [islands]). */
    data class Link(val a: Int, val b: Int)

    val size: Int = when {
        this.difficulty <= 3 -> 5
        this.difficulty <= 6 -> 6
        this.difficulty <= 8 -> 7
        else -> 8
    }

    /** Island squares (row * size + column). */
    val islands: List<Int>

    /** Every pair of islands that can see each other along a row or column. */
    val links: List<Link>

    private val answer: IntArray
    private val bridges: IntArray

    /** Island picked by the first tap, or -1. */
    var picked: Int = -1
        private set

    init {
        val target = 4 + this.difficulty + size / 2
        var made: Triple<List<Int>, List<Link>, IntArray>? = null
        while (made == null) {
            val (isl, plan) = grow(random, target)
            val candidates = linksFor(isl)
            val sol = IntArray(candidates.size) { i -> plan[candidates[i].let { minOf(it.a, it.b) to maxOf(it.a, it.b) }] ?: 0 }
            val need = IntArray(isl.size)
            candidates.forEachIndexed { i, l -> need[l.a] += sol[i]; need[l.b] += sol[i] }
            if (countSolutions(isl, candidates, need, 2) == 1) made = Triple(isl, candidates, sol)
        }
        islands = made.first
        links = made.second
        answer = made.third
        bridges = IntArray(links.size)
    }

    /** Bridges each island needs. */
    val need: IntArray = IntArray(islands.size).also { n -> links.forEachIndexed { i, l -> n[l.a] += answer[i]; n[l.b] += answer[i] } }

    override val par: Int = answer.sum()

    fun bridgesOn(link: Int): Int = bridges[link]

    /** Bridges touching island [i] right now. */
    fun degree(i: Int): Int = links.indices.sumOf { if (links[it].a == i || links[it].b == i) bridges[it] else 0 }

    fun islandAt(cell: Int): Int = islands.indexOf(cell)

    /** Tap island [i]: picks it, or adds a bridge to the picked island. */
    fun tapIsland(i: Int): Boolean {
        if (!isActive || i !in islands.indices) return false
        if (picked < 0 || picked == i) { picked = if (picked == i) -1 else i; return true }
        val link = links.indexOfFirst { (it.a == picked && it.b == i) || (it.a == i && it.b == picked) }
        picked = -1
        if (link < 0) return false
        val next = (bridges[link] + 1) % 3
        if (next > 0 && crossesBuilt(link)) return false
        bridges[link] = next
        countMove()
        check()
        return true
    }

    private fun crossesBuilt(link: Int): Boolean = links.indices.any { it != link && bridges[it] > 0 && crosses(links[it], links[link]) }

    private fun check() {
        if (islands.indices.all { degree(it) == need[it] } && connected(bridges)) markSolved()
    }

    override val canHint: Boolean get() = isActive && links.indices.any { bridges[it] != answer[it] }

    override fun hint(): Boolean {
        if (!canHint) return false
        // Remove a wrong bridge first, so the right one never has to cross it.
        val wrong = links.indices.firstOrNull { bridges[it] > answer[it] }
            ?: links.indices.first { bridges[it] != answer[it] }
        bridges[wrong] = answer[wrong]
        for (i in links.indices) if (i != wrong && bridges[i] > 0 && crosses(links[i], links[wrong]) && answer[wrong] > 0) bridges[i] = 0
        picked = -1
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "${islands.size} islands"

    private fun connected(b: IntArray): Boolean {
        val seen = BooleanArray(islands.size)
        val stack = ArrayDeque(listOf(0))
        seen[0] = true
        while (stack.isNotEmpty()) {
            val x = stack.removeLast()
            links.forEachIndexed { i, l ->
                if (b[i] == 0) return@forEachIndexed
                val y = if (l.a == x) l.b else if (l.b == x) l.a else -1
                if (y >= 0 && !seen[y]) { seen[y] = true; stack.addLast(y) }
            }
        }
        return seen.all { it }
    }

    private fun crosses(p: Link, q: Link): Boolean = crossesWith(islands, p, q)

    /** Random tree of bridges (plus a few extra links). Returns island squares and bridges per island pair. */
    private fun grow(random: Random, target: Int): Pair<List<Int>, Map<Pair<Int, Int>, Int>> {
        val n = size
        val isl = mutableListOf(random.nextInt(n * n))
        val used = BooleanArray(n * n).also { it[isl[0]] = true } // islands and bridge squares
        val plan = HashMap<Pair<Int, Int>, Int>()
        var tries = 0
        while (isl.size < target && tries++ < 400) {
            val from = random.nextInt(isl.size)
            val (dr, dc) = listOf(0 to 1, 0 to -1, 1 to 0, -1 to 0)[random.nextInt(4)]
            val len = 2 + random.nextInt(3)
            var r = isl[from] / n; var c = isl[from] % n
            val path = mutableListOf<Int>()
            var ok = true
            repeat(len) {
                r += dr; c += dc
                if (r !in 0 until n || c !in 0 until n || used[r * n + c]) ok = false else path += r * n + c
            }
            if (!ok) continue
            val end = path.last()
            // No island right next to the new one along the same line, so links stay clear.
            path.dropLast(1).forEach { used[it] = true }
            used[end] = true
            isl += end
            plan[minOf(from, isl.size - 1) to maxOf(from, isl.size - 1)] = 1 + random.nextInt(2)
        }
        // Extra links where two islands already see each other with nothing between.
        val extra = linksFor(isl).filter { (minOf(it.a, it.b) to maxOf(it.a, it.b)) !in plan }.shuffled(random)
        for (l in extra.take(isl.size / 4)) {
            val key = minOf(l.a, l.b) to maxOf(l.a, l.b)
            val trial = plan + (key to 1)
            if (!crossesAny(isl, trial, key)) plan[key] = 1
        }
        return isl to plan
    }

    private fun crossesAny(isl: List<Int>, plan: Map<Pair<Int, Int>, Int>, key: Pair<Int, Int>): Boolean {
        val k = Link(key.first, key.second)
        return plan.keys.any { it != key && crossesWith(isl, Link(it.first, it.second), k) }
    }

    private fun crossesWith(isl: List<Int>, p: Link, q: Link): Boolean {
        val n = size
        val pa = isl[p.a]; val pb = isl[p.b]; val qa = isl[q.a]; val qb = isl[q.b]
        val pH = pa / n == pb / n
        val qH = qa / n == qb / n
        if (pH == qH) return false
        val (h1, h2, v1, v2) = if (pH) listOf(pa, pb, qa, qb) else listOf(qa, qb, pa, pb)
        val row = h1 / n
        val col = v1 % n
        val c1 = minOf(h1 % n, h2 % n); val c2 = maxOf(h1 % n, h2 % n)
        val r1 = minOf(v1 / n, v2 / n); val r2 = maxOf(v1 / n, v2 / n)
        return col in (c1 + 1) until c2 && row in (r1 + 1) until r2
    }

    /** Island pairs that see each other along a row or column with no island between. */
    private fun linksFor(isl: List<Int>): List<Link> {
        val n = size
        val at = HashMap<Int, Int>().apply { isl.forEachIndexed { i, cell -> put(cell, i) } }
        val out = mutableListOf<Link>()
        isl.forEachIndexed { i, cell ->
            val r = cell / n; val c = cell % n
            for (cc in c + 1 until n) { val j = at[r * n + cc]; if (j != null) { out += Link(i, j); break } }
            for (rr in r + 1 until n) { val j = at[rr * n + c]; if (j != null) { out += Link(i, j); break } }
        }
        return out
    }

    /** Counts bridge layouts meeting [need], with no crossings and all islands joined. Stops at [limit] or a work budget. */
    private fun countSolutions(isl: List<Int>, cand: List<Link>, need: IntArray, limit: Int): Int {
        val left = need.copyOf()
        val pick = IntArray(cand.size)
        val cross = Array(cand.size) { i -> BooleanArray(cand.size) { j -> i != j && crossesWith(isl, cand[i], cand[j]) } }
        // Links still open after index i, per island, to prune islands that can't be satisfied.
        val openAfter = Array(cand.size + 1) { IntArray(isl.size) }
        for (i in cand.indices.reversed()) {
            for (k in isl.indices) openAfter[i][k] = openAfter[i + 1][k]
            openAfter[i][cand[i].a]++; openAfter[i][cand[i].b]++
        }
        var count = 0
        var budget = 300_000
        fun joined(): Boolean {
            val seen = BooleanArray(isl.size); seen[0] = true
            val stack = ArrayDeque(listOf(0))
            while (stack.isNotEmpty()) {
                val x = stack.removeLast()
                cand.forEachIndexed { i, l ->
                    if (pick[i] == 0) return@forEachIndexed
                    val y = if (l.a == x) l.b else if (l.b == x) l.a else -1
                    if (y >= 0 && !seen[y]) { seen[y] = true; stack.addLast(y) }
                }
            }
            return seen.all { it }
        }
        fun go(i: Int) {
            if (count >= limit || --budget < 0) return
            if (i == cand.size) { if (left.all { it == 0 } && joined()) count++; return }
            for (k in isl.indices) if (left[k] > 2 * openAfter[i][k]) return
            val l = cand[i]
            for (v in 0..2) {
                if (v > left[l.a] || v > left[l.b]) break
                if (v > 0 && (0 until i).any { pick[it] > 0 && cross[i][it] }) break
                pick[i] = v; left[l.a] -= v; left[l.b] -= v
                go(i + 1)
                pick[i] = 0; left[l.a] += v; left[l.b] += v
                if (count >= limit || budget < 0) return
            }
        }
        go(0)
        return if (budget < 0) limit else count
    }
}
