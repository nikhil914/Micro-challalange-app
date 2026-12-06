package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Knight Swap: light knights and dark knights trade places on a small board with a few
 * blocked squares. Knights move in an L and only onto empty open squares; any knight may move
 * at any time.
 *
 * The board size, the number of knights per side and the shortest solution length grow with
 * the level. Boards are drawn at random and kept when a breadth-first search finds the swap
 * within the level's move window; that shortest length is the par.
 */
class KnightSwapSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.KNIGHT_SWAP, difficulty, clock) {

    val columns: Int
    val rows: Int
    private val open: BooleanArray
    private val board: IntArray
    private val lightHome: Set<Int>
    private val darkHome: Set<Int>
    override val par: Int

    /** Selected knight's cell, or -1. */
    var selected: Int = -1
        private set

    init {
        val (w, h, k) = when (this.difficulty) {
            1, 2 -> Triple(3, 3, 1)
            3, 4 -> Triple(4, 3, 2)
            5, 6 -> Triple(4, 4, 2)
            7, 8 -> Triple(4, 3, 3)
            else -> Triple(4, 4, 3)
        }
        val window = when (this.difficulty) {
            1 -> 2..5
            2 -> 4..8
            3 -> 5..9
            4 -> 8..13
            5 -> 8..12
            6 -> 11..16
            7 -> 10..16
            8 -> 14..22
            9 -> 12..18
            else -> 16..26
        }
        columns = w
        rows = h
        val cells = w * h
        var found: Pair<BooleanArray, IntArray>? = null
        var foundPar = 0
        var attempt = 0
        while (found == null) {
            attempt++
            val relax = attempt / 20
            val holes = random.nextInt(if (cells <= 9) 1 else 3)
            val order = (0 until cells).shuffled(random)
            val openMask = BooleanArray(cells) { true }
            order.take(holes).forEach { openMask[it] = false }
            val free = order.drop(holes)
            val start = IntArray(cells) { if (openMask[it]) EMPTY else BLOCKED }
            free.take(k).forEach { start[it] = LIGHT }
            free.drop(k).take(k).forEach { start[it] = DARK }
            val goal = swapped(start)
            val d = shortest(start, goal, openMask, w, h, window.last + relax) ?: continue
            if (d >= window.first - relax && d <= window.last + relax) {
                found = openMask to start
                foundPar = d
            }
        }
        open = found.first
        board = found.second.copyOf()
        lightHome = board.indices.filter { board[it] == DARK }.toSet()
        darkHome = board.indices.filter { board[it] == LIGHT }.toSet()
        par = foundPar
    }

    val cellCount: Int get() = columns * rows

    fun isOpen(cell: Int): Boolean = open.getOrElse(cell) { false }

    /** [EMPTY], [LIGHT], [DARK] or [BLOCKED]. */
    fun pieceAt(cell: Int): Int = board.getOrElse(cell) { BLOCKED }

    /** Where light knights must end (the dark knights' starting squares). */
    fun isLightGoal(cell: Int): Boolean = cell in lightHome

    fun isDarkGoal(cell: Int): Boolean = cell in darkHome

    /** Empty squares the selected knight can jump to. */
    val targets: Set<Int> get() = if (selected < 0) emptySet() else jumps(selected, columns, rows).filter { board[it] == EMPTY }.toSet()

    /** Tap on a square: selects a knight, or moves the selected knight there. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount) return false
        val piece = board[cell]
        if (piece == LIGHT || piece == DARK) {
            selected = if (selected == cell) -1 else cell
            return true
        }
        if (selected >= 0 && piece == EMPTY && cell in jumps(selected, columns, rows)) {
            board[cell] = board[selected]
            board[selected] = EMPTY
            selected = -1
            countMove()
            checkSolved()
            return true
        }
        return false
    }

    private fun checkSolved() {
        if (lightHome.all { board[it] == LIGHT } && darkHome.all { board[it] == DARK }) markSolved()
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val path = path(board, goalBoard(), open, columns, rows) ?: return false
        if (path.size < 2) return false
        val next = path[1]
        for (i in board.indices) board[i] = next[i]
        selected = -1
        countHint()
        checkSolved()
        return true
    }

    private fun goalBoard(): IntArray = IntArray(cellCount) {
        when {
            !open[it] -> BLOCKED
            it in lightHome -> LIGHT
            it in darkHome -> DARK
            else -> EMPTY
        }
    }

    override fun detailExtra(): String = "${columns}x$rows board"

    companion object {
        const val EMPTY = 0
        const val LIGHT = 1
        const val DARK = 2
        const val BLOCKED = 3

        private val DELTAS = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

        fun jumps(cell: Int, w: Int, h: Int): List<Int> {
            val x = cell % w
            val y = cell / w
            return DELTAS.mapNotNull { (dx, dy) ->
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until w && ny in 0 until h) ny * w + nx else null
            }
        }

        private fun swapped(b: IntArray) = IntArray(b.size) {
            when (b[it]) { LIGHT -> DARK; DARK -> LIGHT; else -> b[it] }
        }

        /** Board packed 2 bits per square (square 0 in the lowest bits). */
        private fun pack(b: IntArray): Long {
            var k = 0L
            for (i in b.indices.reversed()) k = (k shl 2) or b[i].toLong()
            return k
        }

        private fun unpack(k: Long, cells: Int): IntArray = IntArray(cells) { ((k ushr (2 * it)) and 3L).toInt() }

        /** Every board one knight move away from [k]. */
        private inline fun forEachNext(k: Long, jumpTable: Array<IntArray>, action: (Long) -> Unit) {
            for (i in jumpTable.indices) {
                val piece = (k ushr (2 * i)) and 3L
                if (piece != LIGHT.toLong() && piece != DARK.toLong()) continue
                for (j in jumpTable[i]) {
                    if ((k ushr (2 * j)) and 3L != EMPTY.toLong()) continue
                    action((k and (3L shl (2 * i)).inv()) or (piece shl (2 * j)))
                }
            }
        }

        private fun jumpTable(w: Int, h: Int) = Array(w * h) { jumps(it, w, h).toIntArray() }

        /** Shortest number of moves from [start] to [goal], or null if more than [limit] or impossible. */
        fun shortest(start: IntArray, goal: IntArray, open: BooleanArray, w: Int, h: Int, limit: Int): Int? {
            val table = jumpTable(w, h)
            val target = pack(goal)
            var frontier = LongArray(1).also { it[0] = pack(start) }
            if (frontier[0] == target) return 0
            val seen = LongSet()
            seen.add(frontier[0])
            for (depth in 1..limit) {
                var next = LongArray(64)
                var count = 0
                for (b in frontier) forEachNext(b, table) { n ->
                    if (n == target) return depth
                    if (seen.add(n)) {
                        if (count == next.size) next = next.copyOf(count * 2)
                        next[count++] = n
                    }
                }
                if (count == 0) return null
                frontier = next.copyOf(count)
            }
            return null
        }

        /** Boards on a shortest path from [start] to [goal] (both included), or null. */
        fun path(start: IntArray, goal: IntArray, open: BooleanArray, w: Int, h: Int): List<IntArray>? {
            val table = jumpTable(w, h)
            val target = pack(goal)
            val first = pack(start)
            val parent = HashMap<Long, Long>()
            parent[first] = first
            val queue = ArrayDeque(listOf(first))
            while (queue.isNotEmpty()) {
                val b = queue.removeFirst()
                if (b == target) {
                    val out = mutableListOf(b)
                    var cur = b
                    while (cur != first) { cur = parent.getValue(cur); out.add(cur) }
                    return out.asReversed().map { unpack(it, start.size) }
                }
                forEachNext(b, table) { n -> if (n !in parent) { parent[n] = b; queue.addLast(n) } }
            }
            return null
        }
    }

    /** Small open-addressing hash set of non-negative longs (board keys), to keep searches fast. */
    private class LongSet {
        private var keys = LongArray(1024) { -1L }
        private var count = 0

        fun add(k: Long): Boolean {
            if (count * 2 >= keys.size) grow()
            var i = slot(k, keys.size)
            while (true) {
                val cur = keys[i]
                if (cur == -1L) { keys[i] = k; count++; return true }
                if (cur == k) return false
                i = (i + 1) and (keys.size - 1)
            }
        }

        private fun slot(k: Long, n: Int): Int {
            var x = k * -0x61c8864680b583ebL
            x = x xor (x ushr 29)
            return (x.toInt()) and (n - 1)
        }

        private fun grow() {
            val old = keys
            keys = LongArray(old.size * 2) { -1L }
            count = 0
            for (k in old) if (k != -1L) add(k)
        }
    }
}
