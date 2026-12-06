package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lighthouse: a beam swings back and forth over a dark sea. Ships sail across unseen; when
 * the beam passes over one it shows for a moment and then fades back into the dark. Tap a
 * ship once it has been lit to signal it. A lit ship that sails out of view unsignalled is
 * missed; a tap on empty water is a wrong tap.
 */
class LighthouseSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.LIGHTHOUSE

    class Ship(val id: Int, var x: Float, val y: Float, val vx: Float, val size: Float) {
        /** Tick the beam last touched it, or -1 if never. */
        var litTick: Int = -1
            internal set
        var spotted: Boolean = false
            internal set
        val everLit: Boolean get() = litTick >= 0
    }

    val ships = ArrayList<Ship>()

    /** Beam angle in radians from straight up (negative = left). */
    var beamAngle: Float = 0f
        private set

    var spotted = 0
        private set
    var missed = 0
        private set
    var wrongTaps = 0
        private set

    private val sweepPeriod = (6.2f - this.difficulty * 0.25f).coerceAtLeast(3.6f)
    private val glowTicks = ticksOf((1.5f - this.difficulty * 0.07f).coerceAtLeast(0.75f))
    private val spawnEvery = ticksOf((2.3f - this.difficulty * 0.1f).coerceAtLeast(1.2f))
    private var nextSpawn = ticksOf(0.3f)
    private var shipId = 0

    /** How bright a ship is now, 0 dark .. 1 in the beam. */
    fun glowOf(s: Ship): Float {
        if (!s.everLit) return 0f
        val age = ticks - s.litTick
        return (1f - age.toFloat() / glowTicks).coerceIn(0f, 1f)
    }

    override fun tick(dt: Float) {
        beamAngle = MAX_SWEEP * sin(simSeconds * 2f * PI.toFloat() / sweepPeriod)

        if (ticks >= nextSpawn) {
            spawn()
            nextSpawn = ticks + spawnEvery + random.nextInt(ticksOf(1.0f) + 1)
        }

        val it = ships.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx * dt
            if (inBeam(s)) s.litTick = ticks
            val gone = (s.vx > 0f && s.x > worldW + s.size) || (s.vx < 0f && s.x < -s.size)
            if (gone) {
                if (s.everLit && !s.spotted) {
                    missed++
                    emit(FX_MISSED, s.x.coerceIn(0f, worldW), s.y)
                }
                it.remove()
            }
        }
    }

    private fun spawn() {
        val left = random.nextBoolean()
        val y = SEA_TOP + random.nextFloat() * (SEA_BOTTOM - SEA_TOP)
        // Nearer ships (lower) are bigger.
        val depth = (y - SEA_TOP) / (SEA_BOTTOM - SEA_TOP)
        val size = 46f + depth * 44f
        val speed = (55f + difficulty * 9f + random.nextFloat() * 60f) * (0.7f + 0.5f * depth)
        // Keep lanes from overlapping a ship already there.
        if (ships.any { abs(it.y - y) < 60f && (it.vx > 0f) == left }) return
        ships += Ship(shipId++, if (left) -size else worldW + size, y, if (left) speed else -speed, size)
    }

    private fun inBeam(s: Ship): Boolean {
        val dx = s.x - LAMP_X
        val dy = LAMP_Y - s.y
        val a = atan2(dx, dy)
        val half = BEAM_HALF + atan2(s.size * 0.5f, dist(s.x, s.y, LAMP_X, LAMP_Y))
        return abs(a - beamAngle) < half
    }

    /** Signals the lit ship at ([x], [y]). Returns true if one was signalled. */
    fun tap(x: Float, y: Float): Boolean {
        if (!acceptInput()) return false
        val target = ships
            .filter { it.everLit && !it.spotted && abs(it.x - x) < it.size + 40f && abs(it.y - y) < it.size * 0.6f + 50f }
            .minByOrNull { dist(it.x, it.y, x, y) }
        if (target == null) {
            wrongTaps++
            emit(FX_WRONG, x, y)
            return false
        }
        target.spotted = true
        spotted++
        emit(FX_SPOTTED, target.x, target.y, glowOf(target))
        return true
    }

    override fun result(durationMs: Long): ChallengeResult {
        val lit = spotted + missed
        val rate = if (lit == 0) 0.0 else spotted.toDouble() / lit
        val precision = if (spotted + wrongTaps == 0) 0.0 else spotted.toDouble() / (spotted + wrongTaps)
        return scored(
            points = spotted * 48.0 - missed * 14.0 - wrongTaps * 8.0,
            performance = 0.7 * rate + 0.3 * precision,
            correct = spotted,
            mistakes = missed + wrongTaps,
            durationMs = durationMs,
            detail = if (lit == 0) "No ships lit yet" else "$spotted signalled · $missed slipped by",
        )
    }

    companion object {
        const val LAMP_X = 500f
        const val LAMP_Y = 1210f
        const val SEA_TOP = 170f
        const val SEA_BOTTOM = 1000f
        const val MAX_SWEEP = 1.22f
        const val BEAM_HALF = 0.13f

        const val FX_SPOTTED = 1
        const val FX_MISSED = 2
        const val FX_WRONG = 3
    }
}
