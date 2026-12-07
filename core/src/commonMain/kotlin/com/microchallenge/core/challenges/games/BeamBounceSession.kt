package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Beam Bounce: a light beam enters from the left edge. Tap mirrors to turn them between "/"
 * and "\" until the beam passes through every target.
 *
 * Boards are 5x5 to 7x7 with 4 to 10 mirrors. A random mirror layout is traced and targets
 * are put on squares the beam crosses. Any layout that lights every target solves it. Each
 * turn is a move; par is the fewest turns from the starting layout, found by trying every
 * layout (at most 2^10).
 */
class BeamBounceSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.BEAM_BOUNCE, difficulty, clock) {

    val size: Int = when {
        this.difficulty <= 3 -> 5
        this.difficulty <= 7 -> 6
        else -> 7
    }

    /** Row where the beam enters from the left. */
    val entryRow: Int

    /** Mirror squares; [slash] says which way each one leans. */
    val mirrors: List<Int>
    private val slash: BooleanArray
    private val targetCells: Set<Int>
    override val par: Int

    init {
        val count = minOf(3 + this.difficulty, 10)
        var made = false
        var entry = 0
        var cells = listOf<Int>()
        var start = BooleanArray(0)
        var targets = setOf<Int>()
        var best = 0
        while (!made) {
            entry = random.nextInt(size)
            cells = (0 until size * size).shuffled(random).take(count).sorted()
            val sol = BooleanArray(count) { random.nextBoolean() }
            val path = trace(entry, cells, sol)
            val open = path.filter { it !in cells }.distinct()
            // The beam has to touch at least half the mirrors to make an interesting puzzle.
            val touched = path.count { it in cells }
            if (touched < (count + 1) / 2 || open.size < 3) continue
            targets = open.shuffled(random).take(2 + this.difficulty / 3).toSet()
            start = BooleanArray(count) { random.nextBoolean() }
            if (targets.all { it in trace(entry, cells, start) }) continue
            best = minFlips(entry, cells, start, targets)
            made = best in 1..count
        }
        entryRow = entry
        mirrors = cells
        slash = start
        targetCells = targets
        par = best
    }

    fun isTarget(cell: Int): Boolean = cell in targetCells

    val targets: Set<Int> get() = targetCells

    /** True for "/", false for "\". */
    fun isSlash(mirror: Int): Boolean = slash[mirror]

    /** Squares the beam passes through right now, in order. */
    val beam: List<Int> get() = trace(entryRow, mirrors, slash)

    /** Targets the beam reaches now. */
    val litCount: Int get() = beam.toSet().count { it in targetCells }

    /** Turns the mirror on square [cell]. */
    fun tap(cell: Int): Boolean {
        val m = mirrors.indexOf(cell)
        if (!isActive || m < 0) return false
        slash[m] = !slash[m]
        countMove()
        check()
        return true
    }

    private fun check() {
        if (litCount == targetCells.size) markSolved()
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val goal = nearestSolution(entryRow, mirrors, slash, targetCells) ?: return false
        val m = mirrors.indices.first { slash[it] != goal[it] }
        slash[m] = goal[m]
        countHint()
        check()
        return true
    }

    override fun detailExtra(): String = "${mirrors.size} mirrors"

    /** Squares visited by a beam entering at the left of [row] (stops when it leaves the board). */
    fun trace(row: Int, cells: List<Int>, lean: BooleanArray): List<Int> {
        val out = ArrayList<Int>()
        var r = row
        var c = 0
        var dr = 0
        var dc = 1
        var steps = 0
        while (r in 0 until size && c in 0 until size && steps++ < size * size * 4) {
            val cell = r * size + c
            out += cell
            val m = cells.indexOf(cell)
            if (m >= 0) {
                // "/" turns right-moving beams up; "\" turns them down.
                val ndr: Int
                val ndc: Int
                if (lean[m]) { ndr = -dc; ndc = -dr } else { ndr = dc; ndc = dr }
                dr = ndr; dc = ndc
            }
            r += dr; c += dc
        }
        return out
    }

    private fun solutions(row: Int, cells: List<Int>, targets: Set<Int>): List<BooleanArray> {
        val out = ArrayList<BooleanArray>()
        for (mask in 0 until (1 shl cells.size)) {
            val lean = BooleanArray(cells.size) { (mask shr it) and 1 == 1 }
            val path = trace(row, cells, lean).toSet()
            if (targets.all { it in path }) out += lean
        }
        return out
    }

    private fun minFlips(row: Int, cells: List<Int>, from: BooleanArray, targets: Set<Int>): Int =
        solutions(row, cells, targets).minOfOrNull { s -> s.indices.count { s[it] != from[it] } } ?: -1

    private fun nearestSolution(row: Int, cells: List<Int>, from: BooleanArray, targets: Set<Int>): BooleanArray? =
        solutions(row, cells, targets).minByOrNull { s -> s.indices.count { s[it] != from[it] } }
}
