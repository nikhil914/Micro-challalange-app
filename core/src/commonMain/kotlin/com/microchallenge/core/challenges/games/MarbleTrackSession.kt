package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Marble Track: a grid of track tiles (straights, curves, crossings). A marble keeps
 * rolling along the track; tapping a tile turns it a quarter turn. When the marble reaches
 * a tile edge with no matching track beyond, it bounces back the way it came (and the run
 * of gems resets). Gems sit on tiles; roll over them to collect. Turn the pieces ahead to
 * steer the marble from gem to gem.
 *
 * Sides are numbered 0 = top, 1 = right, 2 = bottom, 3 = left.
 */
class MarbleTrackSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.MARBLE_TRACK

    enum class Piece { STRAIGHT, CURVE, CROSS }

    override val worldW: Float get() = COLS * TILE
    override val worldH: Float get() = ROWS * TILE

    val pieces: Array<Piece> = Array(COLS * ROWS) { pickPiece() }
    /** Quarter turns of each tile, 0..3. Animated by the screen. */
    val rotations: IntArray = IntArray(COLS * ROWS) { random.nextInt(4) }

    /** Marble: tile, the side it came in by, the side it leaves by, progress 0..1 along. */
    var col = COLS / 2
        private set
    var row = ROWS / 2
        private set
    var entrySide = 2
        private set
    var exitSide = 0
        private set
    var t = 0f
        private set

    /** Distance rolled, in world units (the screen spins the marble by it). */
    var rolled = 0f
        private set

    /** Tiles holding a gem. */
    val gems = ArrayList<Int>()

    var collected = 0
        private set
    var bounces = 0
        private set
    var streak = 0
        private set
    var bestStreak = 0
        private set
    var turns = 0
        private set

    private val baseSpeed = 1.05f + this.difficulty * 0.09f // tiles per second

    init {
        // Start on a vertical straight so the first second is calm.
        val start = idx(col, row)
        pieces[start] = Piece.STRAIGHT
        rotations[start] = 0
        repeat(GEM_COUNT) { spawnGem() }
    }

    private fun pickPiece(): Piece {
        val r = random.nextFloat()
        return when {
            r < 0.42f -> Piece.STRAIGHT
            r < 0.92f -> Piece.CURVE
            else -> Piece.CROSS
        }
    }

    fun idx(c: Int, r: Int) = r * COLS + c

    /** Speed in tiles per second, ramping up as gems are collected. */
    val speed: Float get() = (baseSpeed + collected * 0.035f).coerceAtMost(baseSpeed + 0.9f)

    /** True if [piece] at [rot] quarter turns has track touching [side]. */
    fun opens(piece: Piece, rot: Int, side: Int): Boolean = when (piece) {
        Piece.CROSS -> true
        Piece.STRAIGHT -> ((side - rot) % 2 + 2) % 2 == 0
        // Curve at rot 0 joins top and right; each turn moves it one side clockwise.
        Piece.CURVE -> {
            val s = ((side - rot) % 4 + 4) % 4
            s == 0 || s == 1
        }
    }

    /** The side the marble leaves by after coming in through [entry]. */
    private fun exitFor(piece: Piece, rot: Int, entry: Int): Int = when (piece) {
        Piece.STRAIGHT, Piece.CROSS -> (entry + 2) % 4
        Piece.CURVE -> (0 until 4).first { it != entry && opens(piece, rot, it) }
    }

    fun isMarbleTile(c: Int, r: Int) = c == col && r == row

    /** Turns the tile a quarter turn clockwise. The tile under the marble is locked. */
    fun rotate(c: Int, r: Int): Boolean {
        if (!acceptInput()) return false
        if (c !in 0 until COLS || r !in 0 until ROWS) return false
        if (isMarbleTile(c, r)) {
            emit(FX_LOCKED, (c + 0.5f) * TILE, (r + 0.5f) * TILE)
            return false
        }
        val i = idx(c, r)
        rotations[i] = (rotations[i] + 1) % 4
        turns++
        return true
    }

    private fun spawnGem() {
        val free = (0 until COLS * ROWS).filter { it != idx(col, row) && it !in gems }
        if (free.isNotEmpty()) gems += free[random.nextInt(free.size)]
    }

    /** Path length of the current piece in tiles (a quarter circle for a curve). */
    private fun pathLength(): Float = if (exitSide == (entrySide + 2) % 4) 1f else (PI.toFloat() / 4f)

    override fun tick(dt: Float) {
        var move = speed * dt
        while (move > 0f) {
            val len = pathLength()
            val left = (1f - t) * len
            val before = t
            if (move < left) {
                t += move / len
                rolled += move * TILE
                move = 0f
            } else {
                rolled += left * TILE
                move -= left
                t = 1f
            }
            if (before < 0.5f && t >= 0.5f) collectHere()
            if (t >= 1f) crossEdge()
        }
    }

    private fun collectHere() {
        val i = idx(col, row)
        if (i in gems) {
            gems.remove(i)
            collected++
            streak++
            if (streak > bestStreak) bestStreak = streak
            emit(FX_GEM, (col + 0.5f) * TILE, (row + 0.5f) * TILE, streak.toFloat())
            spawnGem()
        }
    }

    private fun crossEdge() {
        val (dc, dr) = when (exitSide) { 0 -> 0 to -1; 1 -> 1 to 0; 2 -> 0 to 1; else -> -1 to 0 }
        val nc = col + dc
        val nr = row + dr
        val inSide = (exitSide + 2) % 4
        val fits = nc in 0 until COLS && nr in 0 until ROWS && opens(pieces[idx(nc, nr)], rotations[idx(nc, nr)], inSide)
        if (fits) {
            col = nc
            row = nr
            entrySide = inSide
            exitSide = exitFor(pieces[idx(nc, nr)], rotations[idx(nc, nr)], inSide)
        } else {
            // Dead end: bounce back along the same piece.
            val x = (col + 0.5f + dc * 0.5f) * TILE
            val y = (row + 0.5f + dr * 0.5f) * TILE
            emit(FX_BOUNCE, x, y)
            bounces++
            streak = 0
            val e = entrySide
            entrySide = exitSide
            exitSide = e
        }
        t = 0f
    }

    /** Marble position in world units. */
    fun marbleX(): Float = position().first
    fun marbleY(): Float = position().second

    fun position(): Pair<Float, Float> {
        val ox = col * TILE
        val oy = row * TILE
        val (ex, ey) = sideMid(entrySide)
        val (xx, xy) = sideMid(exitSide)
        if (exitSide == (entrySide + 2) % 4) {
            return Pair(ox + (ex + (xx - ex) * t) * TILE, oy + (ey + (xy - ey) * t) * TILE)
        }
        // Quarter arc around the corner shared by the two sides.
        val cx = if (entrySide == 1 || exitSide == 1) 1f else 0f
        val cy = if (entrySide == 2 || exitSide == 2) 1f else 0f
        val a0 = atan2(ey - cy, ex - cx)
        var a1 = atan2(xy - cy, xx - cx)
        var da = a1 - a0
        while (da > PI) da -= (2 * PI).toFloat()
        while (da < -PI) da += (2 * PI).toFloat()
        a1 = a0 + da
        val a = a0 + (a1 - a0) * t
        return Pair(ox + (cx + 0.5f * cos(a)) * TILE, oy + (cy + 0.5f * sin(a)) * TILE)
    }

    private fun sideMid(side: Int): Pair<Float, Float> = when (side) {
        0 -> 0.5f to 0f
        1 -> 1f to 0.5f
        2 -> 0.5f to 1f
        else -> 0f to 0.5f
    }

    override fun result(durationMs: Long): ChallengeResult {
        val expected = 10.0 + difficulty * 1.2
        val volume = (collected / expected).coerceAtMost(1.0)
        val clean = if (collected + bounces == 0) 0.0 else collected.toDouble() / (collected + bounces)
        return scored(
            points = collected * 78.0 + bestStreak * 14.0 - bounces * 12.0,
            performance = 0.65 * volume + 0.35 * clean,
            correct = collected,
            mistakes = bounces,
            durationMs = durationMs,
            detail = "$collected gems · $bounces bounces · best run $bestStreak",
        )
    }

    companion object {
        const val COLS = 5
        const val ROWS = 7
        const val TILE = 200f
        const val GEM_COUNT = 3

        const val FX_GEM = 1
        const val FX_BOUNCE = 2
        const val FX_LOCKED = 3
    }
}
