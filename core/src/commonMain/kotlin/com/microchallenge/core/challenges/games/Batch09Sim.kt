package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import kotlin.math.sqrt

/**
 * One visual event for the screen to turn into particles or a flash (a catch, a splash, a
 * crash). [kind] is game specific; [x], [y] are world units; [a], [b] carry extra data such
 * as a direction. [tick] is the simulation tick it happened on.
 */
data class Batch09Fx(val kind: Int, val x: Float, val y: Float, val a: Float = 0f, val b: Float = 0f, val tick: Int = 0)

/**
 * Shared base for the motion games of batch 09 (Ink Flow, Marble Track, Lantern Drift,
 * Fish School, Shape Shifter, Lighthouse, Firefly Jar, Flip Runner, Snowball, Hoop Toss).
 *
 * The world runs as a fixed-step simulation at [TICK_HZ] ticks per second, driven only by
 * [clock]. [advance] catches the simulation up to the clock, so the same seed and the same
 * input times always give the same run, whatever the frame rate. The screen calls
 * [advance] every frame and draws the state; input methods call it first too.
 *
 * Coordinates are world units in a [worldW] x [worldH] box (x right, y down). The screen
 * scales the box uniformly to fit.
 */
abstract class Batch09Sim(difficulty: Int, private val clock: Clock) : ChallengeSession {

    final override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    /** World box size in world units. */
    open val worldW: Float get() = 1000f
    open val worldH: Float get() = 1500f

    /** Ticks simulated so far. */
    var ticks: Int = 0
        private set

    /** Simulated time in seconds. */
    val simSeconds: Float get() = ticks * DT

    /** Events for the screen, oldest first. The screen remembers how many it has handled. */
    val fxEvents: List<Batch09Fx> get() = fx
    private val fx = ArrayList<Batch09Fx>()

    private var ended = false

    protected val roundMs: Long get() = type.durationMs

    /** Share of the round that has passed, 0..1. */
    val progress: Float get() = (ticks * 1000f / TICK_HZ / roundMs).coerceIn(0f, 1f)

    /** Session-relative time, capped at the round length. */
    fun nowMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    /** Catches the simulation up to the clock. Safe to call any number of times. */
    fun advance() {
        if (ended) return
        val target = (nowMs() * TICK_HZ / 1000L).toInt()
        while (ticks < target && !endedEarly) {
            ticks++
            tick(DT)
        }
    }

    /** True while input still counts. */
    protected val live: Boolean get() = !ended && !endedEarly && nowMs() < roundMs

    /** Advances to now and reports whether input still counts. Input methods start with this. */
    protected fun acceptInput(): Boolean {
        advance()
        return live
    }

    /** One fixed simulation step of [dt] seconds. */
    protected abstract fun tick(dt: Float)

    /** Override to end the run before time runs out (no lives left, no fish left). */
    protected open val endedEarly: Boolean get() = false

    override val isComplete: Boolean get() = ended || endedEarly

    protected fun emit(kind: Int, x: Float, y: Float, a: Float = 0f, b: Float = 0f) {
        if (fx.size < MAX_FX) fx += Batch09Fx(kind, x, y, a, b, ticks)
    }

    final override fun finish(): ChallengeResult {
        advance()
        val early = endedEarly
        ended = true
        // A run that ended early (no lives left) lasted until its last simulated tick.
        val duration = if (early) minOf(nowMs(), ticks * 1000L / TICK_HZ) else nowMs()
        return result(duration)
    }

    /** Builds the result; [durationMs] is the elapsed round time. */
    protected abstract fun result(durationMs: Long): ChallengeResult

    /**
     * Result helper. [points] is the raw total for the whole round; it is paced to points per
     * 10 s and scaled by difficulty. [performance] is clamped to 0..1.
     */
    protected fun scored(
        points: Double,
        performance: Double,
        correct: Int,
        mistakes: Int,
        durationMs: Long,
        detail: String,
    ): ChallengeResult = ChallengeResult(
        type = type,
        score = Scoring.clampScore(points.coerceAtLeast(0.0) * type.paceFactor * Scoring.difficultyBonus(difficulty)),
        performance = if (correct == 0) 0.0 else performance.coerceIn(0.0, 1.0),
        difficulty = difficulty,
        correct = correct,
        mistakes = mistakes,
        durationMs = durationMs,
        detail = detail,
    )

    companion object {
        const val TICK_HZ = 60
        const val DT = 1f / TICK_HZ
        private const val MAX_FX = 4000

        /** Seconds to whole ticks. */
        fun ticksOf(seconds: Float): Int = (seconds * TICK_HZ).toInt()

        fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = ax - bx
            val dy = ay - by
            return sqrt(dx * dx + dy * dy)
        }

        /**
         * Closest point on segment (ax,ay)-(bx,by) to (px,py), as the parameter 0..1 along it.
         */
        fun segmentT(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            if (len2 < 1e-6f) return 0f
            return (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
        }

        /** Distance from (px,py) to the segment (ax,ay)-(bx,by). */
        fun segmentDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val t = segmentT(px, py, ax, ay, bx, by)
            return dist(px, py, ax + (bx - ax) * t, ay + (by - ay) * t)
        }
    }
}
