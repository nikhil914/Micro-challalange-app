package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Flip Runner: a runner dashes through a tunnel and never stops. Tap to flip gravity: the
 * runner falls up to the ceiling (or back down to the floor) and keeps running there. Gaps
 * in the floor or ceiling and spikes on them must be dodged by being on the other surface.
 * Grab sparks on the way. Three hits end the run; after a hit the runner is shielded for a
 * moment.
 *
 * The course is generated up front from [random]. Positions along the course are world
 * units; the runner is at course position [distance].
 */
class FlipRunnerSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.FLIP_RUNNER

    /** A hole in the floor ([onCeiling] false) or ceiling from [start] to [end]. */
    class Gap(val onCeiling: Boolean, val start: Float, val end: Float)

    class Spike(val onCeiling: Boolean, val pos: Float)

    class Spark(val pos: Float, val y: Float) {
        var taken = false
            internal set
    }

    val gaps = ArrayList<Gap>()
    val spikes = ArrayList<Spike>()
    val sparks = ArrayList<Spark>()

    var distance = 0f
        private set
    var runnerY = FLOOR_Y - RUNNER_HALF
        private set
    var vy = 0f
        private set
    /** +1 when gravity pulls to the floor, -1 to the ceiling. */
    var gravity = 1
        private set
    var grounded = true
        private set

    var lives = MAX_LIVES
        private set
    var hits = 0
        private set
    var sparksTaken = 0
        private set
    var flips = 0
        private set
    private var shieldUntil = 0
    private var falling = false

    private val baseSpeed = 360f + this.difficulty * 26f

    /** Scroll speed now, world units per second. */
    val speed: Float get() = baseSpeed * (1f + 0.4f * progress)

    val shielded: Boolean get() = ticks < shieldUntil

    init {
        generate()
    }

    override val endedEarly: Boolean get() = lives <= 0

    private fun generate() {
        val total = baseSpeed * 1.45f * (roundMs / 1000f) + 1500f
        var pos = 1100f
        var lastCeilingSafe = true
        while (pos < total) {
            val v = baseSpeed * (1f + 0.4f * (pos / total))
            val flipTravel = v * 0.62f
            when (random.nextInt(5)) {
                0, 1 -> {
                    val onCeiling = random.nextBoolean()
                    val len = 170f + random.nextFloat() * (90f + difficulty * 18f)
                    gaps += Gap(onCeiling, pos, pos + len)
                    pos += len
                    lastCeilingSafe = !onCeiling
                }
                2, 3 -> {
                    val onCeiling = random.nextFloat() < 0.5f
                    spikes += Spike(onCeiling, pos)
                    lastCeilingSafe = !onCeiling
                }
                else -> {
                    // Spike pair: one on each side, far enough apart to flip between.
                    val first = !lastCeilingSafe
                    spikes += Spike(first, pos)
                    pos += flipTravel + 160f
                    spikes += Spike(!first, pos)
                }
            }
            // Sparks sit along the safe path in between.
            val gap = flipTravel * (1.15f + random.nextFloat() * 0.8f) * (1.15f - difficulty * 0.025f) + 140f
            if (random.nextFloat() < 0.6f) {
                val y = if (random.nextBoolean()) FLOOR_Y - RUNNER_HALF else CEIL_Y + RUNNER_HALF
                sparks += Spark(pos + gap * 0.5f, y)
            }
            pos += gap
        }
    }

    fun solid(onCeiling: Boolean, pos: Float): Boolean =
        gaps.none { it.onCeiling == onCeiling && pos > it.start + 10f && pos < it.end - 10f }

    /** Flips gravity. Works on a surface (or a moment after leaving one). */
    fun flip(): Boolean {
        if (!acceptInput()) return false
        if (!grounded || falling) return false
        gravity = -gravity
        grounded = false
        vy = gravity * 220f
        flips++
        emit(FX_FLIP, RUNNER_X, runnerY, gravity.toFloat())
        return true
    }

    override fun tick(dt: Float) {
        distance += speed * dt
        val onCeiling = gravity < 0
        val surfaceY = if (onCeiling) CEIL_Y + RUNNER_HALF else FLOOR_Y - RUNNER_HALF

        if (grounded && !solid(onCeiling, distance) && !shielded) {
            grounded = false
            falling = true
        }
        if (!grounded) {
            val before = runnerY
            vy += gravity * GRAVITY * dt
            runnerY += vy * dt
            val reached = if (onCeiling) runnerY <= surfaceY else runnerY >= surfaceY
            val wasAbove = if (onCeiling) before >= surfaceY - 1f else before <= surfaceY + 1f
            if (reached && wasAbove && !falling && (solid(onCeiling, distance) || shielded)) {
                runnerY = surfaceY
                vy = 0f
                grounded = true
                emit(FX_LAND, RUNNER_X, if (onCeiling) CEIL_Y else FLOOR_Y, gravity.toFloat())
            } else if (reached && wasAbove && !solid(onCeiling, distance)) {
                falling = true
            }
            if (runnerY > FLOOR_Y + 260f || runnerY < CEIL_Y - 260f) hit(fell = true)
        }

        // Spikes.
        for (s in spikes) {
            if (abs(s.pos - distance) > SPIKE_HALF + 22f) continue
            val near = if (s.onCeiling) runnerY < CEIL_Y + RUNNER_HALF + 40f else runnerY > FLOOR_Y - RUNNER_HALF - 40f
            if (near && !shielded) {
                hit(fell = false)
                break
            }
        }
        for (k in sparks) {
            if (!k.taken && abs(k.pos - distance) < 44f && abs(k.y - runnerY) < 70f) {
                k.taken = true
                sparksTaken++
                emit(FX_SPARK, RUNNER_X, k.y, sparksTaken.toFloat())
            }
        }
    }

    private fun hit(fell: Boolean) {
        lives--
        hits++
        shieldUntil = ticks + ticksOf(1.4f)
        emit(FX_HIT, RUNNER_X, runnerY, if (fell) 1f else 0f)
        // Back on the nearest solid surface.
        falling = false
        val ceilingOk = solid(true, distance)
        val floorOk = solid(false, distance)
        gravity = if (gravity < 0 && ceilingOk) -1 else if (floorOk) 1 else -1
        runnerY = if (gravity < 0) CEIL_Y + RUNNER_HALF else FLOOR_Y - RUNNER_HALF
        vy = 0f
        grounded = true
    }

    override fun result(durationMs: Long): ChallengeResult {
        val meters = (distance / 100f).toInt()
        val survival = durationMs.toDouble() / roundMs
        val clean = (1.0 - hits / 4.0).coerceIn(0.0, 1.0)
        return scored(
            points = distance / 34.0 + sparksTaken * 30.0 - hits * 40.0,
            performance = 0.45 * survival + 0.4 * clean + 0.15 * (sparksTaken / (sparks.size * 0.6 + 1)).coerceAtMost(1.0),
            correct = meters,
            mistakes = hits,
            durationMs = durationMs,
            detail = if (lives <= 0) "Out after $meters m · $sparksTaken sparks" else "$meters m · $sparksTaken sparks · $hits hits",
        )
    }

    companion object {
        const val CEIL_Y = 420f
        const val FLOOR_Y = 1080f
        const val RUNNER_X = 260f
        const val RUNNER_HALF = 36f
        const val SPIKE_HALF = 30f
        const val GRAVITY = 3600f
        const val MAX_LIVES = 3

        const val FX_FLIP = 1
        const val FX_LAND = 2
        const val FX_HIT = 3
        const val FX_SPARK = 4
    }
}
