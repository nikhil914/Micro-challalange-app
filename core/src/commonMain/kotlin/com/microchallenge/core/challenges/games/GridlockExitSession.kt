package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Gridlock Exit: blocks on a 6x6 board slide only along their own length. Clear the way so the
 * gold block (row 3, lying flat) can slide out of the gap on the right edge.
 *
 * A random set of blocks is dropped on the board, every reachable layout is explored, and the
 * starting layout is the one whose shortest solution best fits the level (a solved layout is
 * any where nothing blocks the gold block's path to the exit). One slide of one block, any
 * distance, is a move; par is the shortest solution.
 */
class GridlockExitSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.GRIDLOCK_EXIT, difficulty, clock) {

    /** A block: top-left square, length, and whether it lies flat (moves left/right). */
    data class Block(val row: Int, val col: Int, val length: Int, val flat: Boolean) {
        fun cells(): List<Int> = List(length) { if (flat) row * SIDE + col + it else (row + it) * SIDE + col }
    }

    /** Blocks; index 0 is the gold block. */
    val blocks: MutableList<Block>
    override val par: Int

    init {
        val window = when (this.difficulty) {
            1 -> 2..3; 2 -> 3..4; 3 -> 4..5; 4 -> 5..6; 5 -> 6..8
            6 -> 7..9; 7 -> 8..11; 8 -> 9..13; 9 -> 10..15; else -> 12..30
        }
        var chosen: List<Block>? = null
        var chosenPar = 0
        var attempt = 0
        while (chosen == null) {
            attempt++
            val start = randomBoard(random, 6 + random.nextInt(4 + this.difficulty / 2))
            val (layout, dist) = distances(start)
            val best = dist.indices.filter { dist[it] in window }
            val pick = if (best.isNotEmpty()) best[random.nextInt(best.size)]
            else if (attempt > 40) dist.indices.maxByOrNull { dist[it] } ?: 0 else -1
            if (pick >= 0 && dist[pick] >= 1) {
                // A capped search can overstate the distance; the exact search sets par.
                val layoutPicked = layout(pick)
                val exact = (pathToExit(layoutPicked)?.size ?: 0) - 1
                if (exact >= 1) { chosen = layoutPicked; chosenPar = exact }
            }
        }
        blocks = chosen.toMutableList()
        par = chosenPar
    }

    /** Block covering [cell], or -1. */
    fun blockAt(cell: Int): Int = blocks.indexOfFirst { cell in it.cells() }

    /** How far block [b] can slide: negative = left/up, positive = right/down. */
    fun slideRange(b: Int): IntRange = rangeFor(blocks, b)

    /** Slides block [b] by [delta] squares (clamped to free space). */
    fun slide(b: Int, delta: Int): Boolean {
        if (!isActive || b !in blocks.indices || delta == 0) return false
        val d = delta.coerceIn(slideRange(b))
        if (d == 0) return false
        val x = blocks[b]
        blocks[b] = if (x.flat) x.copy(col = x.col + d) else x.copy(row = x.row + d)
        countMove()
        if (isFree(blocks)) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val path = pathToExit(blocks) ?: return false
        if (path.size < 2) return false
        blocks.clear()
        blocks.addAll(path[1])
        countHint()
        if (isFree(blocks)) markSolved()
        return true
    }

    companion object {
        const val SIDE = 6
        const val EXIT_ROW = 2

        private fun rangeFor(bs: List<Block>, b: Int): IntRange {
            val taken = BooleanArray(SIDE * SIDE)
            bs.forEachIndexed { i, x -> if (i != b) x.cells().forEach { taken[it] = true } }
            val x = bs[b]
            var lo = 0
            var hi = 0
            if (x.flat) {
                while (x.col + lo - 1 >= 0 && !taken[x.row * SIDE + x.col + lo - 1]) lo--
                while (x.col + x.length + hi < SIDE && !taken[x.row * SIDE + x.col + x.length + hi]) hi++
            } else {
                while (x.row + lo - 1 >= 0 && !taken[(x.row + lo - 1) * SIDE + x.col]) lo--
                while (x.row + x.length + hi < SIDE && !taken[(x.row + x.length + hi) * SIDE + x.col]) hi++
            }
            return lo..hi
        }

        /** Nothing stands between the gold block and the exit. */
        fun isFree(bs: List<Block>): Boolean {
            val g = bs[0]
            return rangeFor(bs, 0).last == SIDE - g.col - g.length
        }

        private fun key(bs: List<Block>): Long = bs.fold(0L) { acc, b -> acc * 8 + if (b.flat) b.col else b.row }

        private fun next(bs: List<Block>): List<List<Block>> {
            val out = ArrayList<List<Block>>()
            for (b in bs.indices) for (d in rangeFor(bs, b)) {
                if (d == 0) continue
                val x = bs[b]
                out += bs.toMutableList().also { it[b] = if (x.flat) x.copy(col = x.col + d) else x.copy(row = x.row + d) }
            }
            return out
        }

        /**
         * Every layout reachable from [start] (at most [cap]), and each one's fewest moves to a
         * free layout. Layouts are packed into Longs (3 bits of position per block) and the
         * board into a 36-bit mask, so the search makes no per-layout objects. Slides can be
         * undone, so the second search walks the same moves backwards from the free layouts.
         */
        private fun distances(start: List<Block>, cap: Int = 6_000): Pair<(Int) -> List<Block>, IntArray> {
            val n = start.size
            val flat = BooleanArray(n) { start[it].flat }
            val len = IntArray(n) { start[it].length }
            val fixed = IntArray(n) { if (flat[it]) start[it].row else start[it].col }
            val shift = IntArray(n) { (n - 1 - it) * 3 }
            fun pos(k: Long, i: Int) = ((k ushr shift[i]) and 7L).toInt()
            fun cell(i: Int, p: Int, j: Int) = if (flat[i]) fixed[i] * SIDE + p + j else (p + j) * SIDE + fixed[i]
            fun mask(k: Long): Long {
                var m = 0L
                for (i in 0 until n) { val p = pos(k, i); for (j in 0 until len[i]) m = m or (1L shl cell(i, p, j)) }
                return m
            }
            fun free(k: Long, m: Long): Boolean {
                var c = pos(k, 0) + len[0]
                while (c < SIDE) { if (m and (1L shl (fixed[0] * SIDE + c)) != 0L) return false; c++ }
                return true
            }
            fun forEachNext(k: Long, action: (Long) -> Unit) {
                val m = mask(k)
                for (i in 0 until n) {
                    val p = pos(k, i)
                    var q = p - 1
                    while (q >= 0 && m and (1L shl cell(i, q, 0)) == 0L) { action((k and (7L shl shift[i]).inv()) or (q.toLong() shl shift[i])); q-- }
                    q = p + 1
                    while (q + len[i] <= SIDE && m and (1L shl cell(i, q, len[i] - 1)) == 0L) { action((k and (7L shl shift[i]).inv()) or (q.toLong() shl shift[i])); q++ }
                }
            }
            val keys = LongArray(cap)
            val index = HashMap<Long, Int>(cap * 2)
            keys[0] = key(start); index[keys[0]] = 0
            var size = 1
            var i = 0
            while (i < size && size < cap) {
                forEachNext(keys[i]) { t -> if (size < cap && index[t] == null) { index[t] = size; keys[size++] = t } }
                i++
            }
            val dist = IntArray(size) { -1 }
            val queue = IntArray(size)
            var head = 0
            var tail = 0
            for (s in 0 until size) if (free(keys[s], mask(keys[s]))) { dist[s] = 0; queue[tail++] = s }
            while (head < tail) {
                val s = queue[head++]
                forEachNext(keys[s]) { t -> val ti = index[t]; if (ti != null && dist[ti] < 0) { dist[ti] = dist[s] + 1; queue[tail++] = ti } }
            }
            val layout = { s: Int -> List(n) { b -> val p = pos(keys[s], b); if (flat[b]) start[b].copy(col = p) else start[b].copy(row = p) } }
            return layout to dist
        }

        /** Layouts on a shortest path from [start] to a free layout. */
        fun pathToExit(start: List<Block>): List<List<Block>>? {
            val parent = HashMap<Long, List<Block>?>()
            parent[key(start)] = null
            val queue = ArrayDeque(listOf(start))
            while (queue.isNotEmpty()) {
                val s = queue.removeFirst()
                if (isFree(s)) {
                    val out = mutableListOf(s)
                    var cur = parent[key(s)]
                    while (cur != null) { out += cur; cur = parent[key(cur)] }
                    return out.asReversed()
                }
                for (t in next(s)) if (key(t) !in parent) { parent[key(t)] = s; queue.addLast(t) }
            }
            return null
        }

        private fun randomBoard(random: Random, count: Int): List<Block> {
            val taken = BooleanArray(SIDE * SIDE)
            val gold = Block(EXIT_ROW, random.nextInt(3), 2, true)
            gold.cells().forEach { taken[it] = true }
            val out = mutableListOf(gold)
            var tries = 0
            while (out.size < count && tries++ < 200) {
                val flat = random.nextBoolean()
                val len = if (random.nextInt(3) == 0) 3 else 2
                // No other flat block on the exit row: it could never get out of the way.
                val row = random.nextInt(if (flat) SIDE else SIDE - len + 1)
                val col = random.nextInt(if (flat) SIDE - len + 1 else SIDE)
                if (flat && row == EXIT_ROW) continue
                val b = Block(row, col, len, flat)
                if (b.cells().any { taken[it] }) continue
                b.cells().forEach { taken[it] = true }
                out += b
            }
            return out
        }
    }
}
