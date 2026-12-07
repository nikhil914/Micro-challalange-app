package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Shape Fit: fill the frame with every piece from the tray. Pick a piece, turn it if needed,
 * and tap where its marked square should go. Tap a placed piece to lift it back out. Any full
 * fit wins; par is one placement per piece.
 */
class ShapeFitSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.SHAPE_FIT, difficulty, clock) {

    /** A piece: its squares as (row, column) pairs, top-left first, and where it sits (-1 in the tray). */
    class Piece(var shape: List<Pair<Int, Int>>, var at: Int = -1)

    val size: Int = B6Grid.side(this.difficulty, 4, 6, 4)
    val cellCount: Int get() = size * size
    private val frame = BooleanArray(size * size)
    private val refCells: List<List<Int>>
    val pieces: List<Piece>
    override val par: Int

    /** Piece picked in the tray, or -1. */
    var picked: Int = -1
        private set

    init {
        val n = size
        var made: List<List<Int>>? = null
        while (made == null) made = cut(random)
        refCells = made
        refCells.forEach { cells -> cells.forEach { frame[it] = true } }
        pieces = refCells.map { cells ->
            var shape = normalise(cells.map { it / n to it % n })
            repeat(random.nextInt(4)) { shape = turn(shape) }
            Piece(shape)
        }.shuffled(random)
        par = pieces.size
    }

    fun inFrame(cell: Int): Boolean = frame[cell]

    /** Index of the placed piece covering [cell], or -1. */
    fun pieceAt(cell: Int): Int = pieces.indexOfFirst { it.at >= 0 && cellsOf(it.shape, it.at)?.contains(cell) == true }

    /** Board squares [shape] would cover with its first square on [at], or null if off the board. */
    fun cellsOf(shape: List<Pair<Int, Int>>, at: Int): List<Int>? {
        val (r0, c0) = shape[0]
        return shape.map { (r, c) ->
            val rr = at / size + r - r0
            val cc = at % size + c - c0
            if (rr !in 0 until size || cc !in 0 until size) return null
            rr * size + cc
        }
    }

    fun pick(i: Int) { if (isActive && i in pieces.indices && pieces[i].at < 0) picked = if (picked == i) -1 else i }

    /** Turns the picked piece a quarter turn clockwise. */
    fun turnPicked(): Boolean {
        if (!isActive || picked < 0) return false
        pieces[picked].shape = turn(pieces[picked].shape)
        return true
    }

    /** Places the picked piece on [cell], or lifts out the piece already covering it. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in 0 until cellCount) return false
        val there = pieceAt(cell)
        if (there >= 0) { pieces[there].at = -1; picked = there; return true }
        if (picked < 0) return false
        val p = pieces[picked]
        val cells = cellsOf(p.shape, cell) ?: return false
        if (cells.any { !frame[it] || pieceAt(it) >= 0 }) return false
        p.at = cell
        picked = -1
        countMove()
        if (pieces.all { it.at >= 0 }) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        // Put one piece where the reference has it, lifting out anything in the way.
        val target = refCells.firstOrNull { cells -> pieceAt(cells[0]).let { it < 0 || placedCells(it) != cells.sorted() } } ?: return false
        val shape = normalise(target.map { it / size to it % size })
        val piece = pieces.indices.filter { pieces[it].at < 0 || placedCells(it) !in refCells.map { c -> c.sorted() } }
            .firstOrNull { sameShape(pieces[it].shape, shape) } ?: return false
        pieces[piece].at = -1
        for (cell in target) pieceAt(cell).let { if (it >= 0) pieces[it].at = -1 }
        pieces[piece].shape = shape
        // Squares sort by row, then column, so the smallest is the shape's first square.
        pieces[piece].at = target.min()
        picked = -1
        countHint()
        if (pieces.all { it.at >= 0 }) markSolved()
        return true
    }

    override fun detailExtra(): String = "${pieces.size} pieces"

    private fun placedCells(i: Int): List<Int> = cellsOf(pieces[i].shape, pieces[i].at)!!.sorted()

    /** Cuts a frame into joined pieces of 3 to 5 squares; null if the cut went badly. */
    private fun cut(random: Random): List<List<Int>>? {
        val n = size
        val owner = IntArray(n * n) { -1 }
        // Knock out a few corner squares on bigger boards so the frame isn't always a square.
        val holes = if (this.difficulty >= 5) listOf(0, n - 1, n * n - n, n * n - 1).shuffled(random).take(random.nextInt(3)) else emptyList()
        holes.forEach { owner[it] = -2 }
        val out = ArrayList<List<Int>>()
        while (true) {
            val start = (0 until n * n).firstOrNull { owner[it] == -1 } ?: break
            val piece = mutableListOf(start)
            owner[start] = out.size
            val want = 3 + random.nextInt(if (this.difficulty <= 3) 2 else 3)
            while (piece.size < want) {
                val options = piece.flatMap { B6Grid.around(it, n) }.filter { owner[it] == -1 }.distinct()
                if (options.isEmpty()) break
                val pick = options.random(random)
                owner[pick] = out.size
                piece += pick
            }
            out += piece
        }
        // A lone leftover square can't be a piece: try again.
        if (out.any { it.size < 2 }) return null
        return out
    }

    companion object {
        /** Shifts [shape] so its top row and left column are 0, sorted top-left first. */
        fun normalise(shape: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
            val r0 = shape.minOf { it.first }
            val c0 = shape.minOf { it.second }
            return shape.map { (r, c) -> r - r0 to c - c0 }.sortedWith(compareBy({ it.first }, { it.second }))
        }

        fun turn(shape: List<Pair<Int, Int>>): List<Pair<Int, Int>> = normalise(shape.map { (r, c) -> c to -r })

        private fun sameShape(a: List<Pair<Int, Int>>, b: List<Pair<Int, Int>>): Boolean {
            var s = a
            repeat(4) { if (s == b) return true; s = turn(s) }
            return false
        }
    }
}
