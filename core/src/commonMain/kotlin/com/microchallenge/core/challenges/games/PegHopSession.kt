package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Peg Hop: a peg jumps over a neighbouring peg (up, down, left or right) into the empty hole
 * behind it, and the jumped peg comes off. Leave just one peg. Every win takes the same number
 * of jumps (par); undoing a jump costs a move.
 */
class PegHopSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.PEG_HOP, difficulty, clock) {

    /** One jump: the peg on [from] lands on [to], removing the peg between. */
    data class Jump(val from: Int, val to: Int) {
        fun over(side: Int): Int = (from / side + to / side) / 2 * side + (from % side + to % side) / 2
    }

    val size: Int = B6Grid.side(this.difficulty, 5, 6, 5)
    private val pegs = BooleanArray(size * size)
    private val reference: List<Jump>
    private val history = ArrayList<Jump>()
    override val par: Int

    /** The peg picked to jump, or -1. */
    var picked: Int = -1
        private set

    init {
        val want = 3 + this.difficulty
        var best: Pair<BooleanArray, List<Jump>>? = null
        repeat(60) {
            if (best != null && best!!.second.size >= want - 1) return@repeat
            val made = unjump(random, want)
            if (best == null || made.second.size > best!!.second.size) best = made
        }
        best!!.first.copyInto(pegs)
        reference = best!!.second
        par = reference.size
    }

    val pegCount: Int get() = pegs.count { it }
    fun hasPeg(cell: Int): Boolean = pegs[cell]

    /** Jumps open to the peg on [cell]. */
    fun jumpsFrom(cell: Int): List<Jump> = if (!pegs[cell]) emptyList() else STEPS.mapNotNull { (dr, dc) ->
        val r = cell / size + 2 * dr
        val c = cell % size + 2 * dc
        val to = r * size + c
        if (r in 0 until size && c in 0 until size && !pegs[to] && pegs[cell + dr * size + dc]) Jump(cell, to) else null
    }

    val stuck: Boolean get() = pegCount > 1 && pegs.indices.all { jumpsFrom(it).isEmpty() }

    /** Tap a peg to pick it, then an empty hole two squares away to jump there. */
    fun tap(cell: Int): Boolean {
        if (!isActive || cell !in pegs.indices) return false
        if (pegs[cell]) { picked = if (picked == cell) -1 else cell; return true }
        val jump = if (picked >= 0) jumpsFrom(picked).firstOrNull { it.to == cell } else null
        picked = -1
        if (jump == null) return false
        apply(jump)
        history += jump
        countMove()
        if (pegCount == 1) markSolved()
        return true
    }

    fun undo(): Boolean {
        if (!isActive || history.isEmpty()) return false
        revert(history.removeAt(history.size - 1))
        picked = -1
        countMove()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        picked = -1
        val onPlan = history.indices.all { history[it] == reference[it] }
        val next = if (onPlan) reference.getOrNull(history.size) else solveFrom()
        if (next == null) {
            if (history.isEmpty()) return false
            revert(history.removeAt(history.size - 1))
        } else {
            apply(next)
            history += next
        }
        countHint()
        if (pegCount == 1) markSolved()
        return true
    }

    override fun detailExtra(): String = "${reference.size + 1} pegs"

    private fun apply(j: Jump) { pegs[j.from] = false; pegs[j.over(size)] = false; pegs[j.to] = true }
    private fun revert(j: Jump) { pegs[j.to] = false; pegs[j.over(size)] = true; pegs[j.from] = true }

    /** First jump of a win from here, or null when there is none. Dead layouts are remembered. */
    private fun solveFrom(): Jump? {
        val dead = HashSet<Long>()
        fun key(): Long = pegs.foldIndexed(0L) { i, acc, p -> if (p) acc or (1L shl i) else acc }
        fun go(): Boolean {
            if (pegCount == 1) return true
            if (!dead.add(key())) return false
            for (cell in pegs.indices) for (j in jumpsFrom(cell)) {
                apply(j)
                val ok = go()
                revert(j)
                if (ok) return true
            }
            return false
        }
        for (cell in pegs.indices) for (j in jumpsFrom(cell)) {
            apply(j)
            val ok = go()
            revert(j)
            if (ok) return j
        }
        return null
    }

    /** Builds a start layout backwards from one peg; returns it and the jumps that clear it. */
    private fun unjump(random: Random, want: Int): Pair<BooleanArray, List<Jump>> {
        val board = BooleanArray(size * size)
        board[random.nextInt(board.size)] = true
        val backwards = ArrayList<Jump>()
        var tries = 0
        while (board.count { it } < want && tries++ < 400) {
            val cell = board.indices.filter { board[it] }.random(random)
            val (dr, dc) = STEPS.random(random)
            val r = cell / size + 2 * dr
            val c = cell % size + 2 * dc
            if (r !in 0 until size || c !in 0 until size) continue
            val mid = cell + dr * size + dc
            val from = r * size + c
            if (board[mid] || board[from]) continue
            // Reverse of jumping from [from] over [mid] onto [cell].
            board[cell] = false; board[mid] = true; board[from] = true
            backwards += Jump(from, cell)
        }
        return board to backwards.asReversed().toList()
    }

    companion object {
        private val STEPS = listOf(-1 to 0, 0 to 1, 1 to 0, 0 to -1)
    }
}
