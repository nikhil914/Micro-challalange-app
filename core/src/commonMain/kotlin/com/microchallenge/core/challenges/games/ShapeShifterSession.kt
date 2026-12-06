package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Shape Shifter: shapes are thrown in arcs from the sides and dropped from the top, all
 * landing on the catcher at the bottom. Switch the catcher to the same shape before each
 * one lands. A match is caught; a mismatch bounces off and flies away.
 *
 * Every flight is planned up front from [random] (landing times are spaced so each landing
 * can be matched), and positions are exact ballistic curves, so the run is deterministic.
 */
class ShapeShifterSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.SHAPE_SHIFTER

    enum class Shape(val label: String) { CIRCLE("Circle"), SQUARE("Square"), TRIANGLE("Triangle"), STAR("Star") }

    enum class State { WAITING, FLYING, CAUGHT, BOUNCED }

    /** One thrown shape. Times are in ticks; velocities in world units per second. */
    class Throw(
        val id: Int,
        val shape: Shape,
        val launchTick: Int,
        val landTick: Int,
        val x0: Float,
        val y0: Float,
        val vx: Float,
        val vy: Float,
        val spin: Float,
    ) {
        var state: State = State.WAITING
            internal set
        internal var bounceVx = 0f
        internal var bounceVy = 0f
    }

    val throws: List<Throw>

    var selected: Shape = Shape.CIRCLE
        private set
    var caught = 0
        private set
    var dropped = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    var switches = 0
        private set
    private var next = 0

    init {
        val list = ArrayList<Throw>()
        val d = this.difficulty
        var land = 2.0f
        val roundS = roundMs / 1000f
        var id = 0
        var last = Shape.CIRCLE
        while (land < roundS - 0.2f) {
            val ramp = land / roundS
            val flight = ((2.0f - d * 0.08f) * (1f - 0.25f * ramp)).coerceAtLeast(0.95f)
            val launch = land - flight
            // Change shape most of the time so every catch needs a switch.
            var shape = Shape.entries[random.nextInt(Shape.entries.size)]
            if (shape == last && random.nextFloat() < 0.7f) shape = Shape.entries[(shape.ordinal + 1 + random.nextInt(3)) % 4]
            last = shape
            val from = random.nextInt(3) // 0 left, 1 top, 2 right
            val (x0, y0) = when (from) {
                0 -> -40f to 700f + random.nextFloat() * 400f
                2 -> worldW + 40f to 700f + random.nextFloat() * 400f
                else -> 150f + random.nextFloat() * 700f to -60f
            }
            val vx = (CATCH_X - x0) / flight
            val vy = (CATCH_Y - y0 - 0.5f * GRAVITY * flight * flight) / flight
            if (launch >= 0f) {
                list += Throw(id++, shape, ticksOf(launch), ticksOf(land), x0, y0, vx, vy,
                    (if (random.nextBoolean()) 1f else -1f) * (90f + random.nextFloat() * 200f))
            }
            val gap = ((1.35f - d * 0.06f) * (1f - 0.2f * ramp)).coerceAtLeast(0.55f) + random.nextFloat() * 0.45f
            land += gap
        }
        throws = list
    }

    /** The shapes in the air now (and just bounced ones still visible). */
    fun visible(): List<Throw> = throws.filter { it.state == State.FLYING || (it.state == State.BOUNCED && ticks - it.landTick < ticksOf(1.6f)) }

    /** The next shape to land, or null when none is left. */
    fun nextToLand(): Throw? = throws.firstOrNull { it.state == State.FLYING || it.state == State.WAITING }

    /** Position of [t] now: on its arc while flying, flying off after a bounce. */
    fun positionOf(t: Throw): Pair<Float, Float> {
        if (t.state == State.BOUNCED) {
            val s = (ticks - t.landTick) * DT
            return Pair(CATCH_X + t.bounceVx * s, CATCH_Y + t.bounceVy * s + 0.5f * GRAVITY * s * s)
        }
        val s = ((ticks.coerceAtMost(t.landTick) - t.launchTick) * DT).coerceAtLeast(0f)
        return Pair(t.x0 + t.vx * s, t.y0 + t.vy * s + 0.5f * GRAVITY * s * s)
    }

    /** Spin angle of [t] in degrees. */
    fun angleOf(t: Throw): Float = (ticks - t.launchTick) * DT * t.spin

    fun select(shape: Shape): Boolean {
        if (!acceptInput()) return false
        if (shape == selected) return false
        selected = shape
        switches++
        return true
    }

    override fun tick(dt: Float) {
        while (next < throws.size && throws[next].landTick <= ticks) {
            val t = throws[next++]
            if (t.shape == selected) {
                t.state = State.CAUGHT
                caught++
                combo++
                if (combo > bestCombo) bestCombo = combo
                emit(FX_CATCH, CATCH_X, CATCH_Y, combo.toFloat(), t.shape.ordinal.toFloat())
            } else {
                t.state = State.BOUNCED
                // Bounce up and away from the side it came from.
                val dir = if (t.vx >= 0f) 1f else -1f
                t.bounceVx = dir * 380f
                t.bounceVy = -900f
                dropped++
                combo = 0
                emit(FX_BOUNCE, CATCH_X, CATCH_Y, t.shape.ordinal.toFloat())
            }
        }
        for (t in throws) if (t.state == State.WAITING && t.launchTick <= ticks) t.state = State.FLYING
    }

    override fun result(durationMs: Long): ChallengeResult {
        val landed = caught + dropped
        val acc = if (landed == 0) 0.0 else caught.toDouble() / landed
        return scored(
            points = caught * 34.0 + bestCombo * 8.0 - dropped * 10.0,
            performance = acc,
            correct = caught,
            mistakes = dropped,
            durationMs = durationMs,
            detail = if (landed == 0) "No shapes landed" else "$caught of $landed caught · best run $bestCombo",
        )
    }

    companion object {
        const val CATCH_X = 500f
        const val CATCH_Y = 1260f
        const val GRAVITY = 900f

        const val FX_CATCH = 1
        const val FX_BOUNCE = 2
    }
}
