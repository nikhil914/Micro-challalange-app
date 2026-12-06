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

        private fun key(b: IntArray): Long = b.fold(0L) { acc, v -> acc * 4 + v }

        private fun nextBoards(b: IntArray, w: Int, h: Int): List<IntArray> {
            val out = mutableListOf<IntArray>()
            for (i in b.indices) {
                if (b[i] != LIGHT && b[i] != DARK) continue
                for (j in jumps(i, w, h)) if (b[j] == EMPTY) {
                    out.add(b.copyOf().also { it[j] = b[i]; it[i] = EMPTY })
                }
            }
            return out
        }

        /** Shortest number of moves from [start] to [goal], or null if more than [limit] or impossible. */
        fun shortest(start: IntArray, goal: IntArray, open: BooleanArray, w: Int, h: Int, limit: Int): Int? {
            val target = key(goal)
            var frontier = listOf(start)
            val seen = HashSet<Long>().apply { add(key(start)) }
            if (key(start) == target) return 0
            for (depth in 1..limit) {
                val next = mutableListOf<IntArray>()
                for (b in frontier) for (n in nextBoards(b, w, h)) {
                    val k = key(n)
                    if (k == target) return depth
                    if (seen.add(k)) next.add(n)
                }
                if (next.isEmpty()) return null
                frontier = next
            }
            return null
        }

        /** Boards on a shortest path from [start] to [goal] (both included), or null. */
        fun path(start: IntArray, goal: IntArray, open: BooleanArray, w: Int, h: Int): List<IntArray>? {
            val target = key(goal)
            val parent = HashMap<Long, IntArray?>()
            parent[key(start)] = null
            val boards = HashMap<Long, IntArray>()
            boards[key(start)] = start
            val queue = ArrayDeque(listOf(start))
            while (queue.isNotEmpty()) {
                val b = queue.removeFirst()
                if (key(b) == target) {
                    val out = mutableListOf(b)
                    var cur: IntArray? = parent[key(b)]
                    while (cur != null) { out.add(cur); cur = parent[key(cur)] }
                    return out.asReversed()
                }
                for (n in nextBoards(b, w, h)) {
                    val k = key(n)
                    if (k !in parent) { parent[k] = b; boards[k] = n; queue.addLast(n) }
                }
            }
            return null
        }
    }
}
