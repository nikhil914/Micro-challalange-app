package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

/**
 * Snowball: a snowball rolls down a slope seen from above, with trees and rocks rushing up
 * toward it. Drag to steer: the ball heads for the finger's side position. It grows as it
 * rolls; a bigger ball is worth more points every second and goes faster, but it turns
 * slower. Hitting a tree or rock knocks off a big chunk of snow.
 */
class SnowballSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.SNOWBALL

    enum class Kind { TREE, ROCK, FLAKE }

    /** An obstacle or snow patch; [y] moves up the screen as the ball rolls on. */
    class Thing(val kind: Kind, val x: Float, var y: Float, val r: Float) {
        var hit = false
            internal set
    }

    val things = ArrayList<Thing>()

    var ballX = 500f
        private set
    var ballVx = 0f
        private set
    var radius = MIN_R
        private set
    /** Downhill distance rolled, world units. */
    var rolled = 0f
        private set
    var points = 0.0
        private set
    var crashes = 0
        private set
    var flakes = 0
        private set
    var biggest = MIN_R
        private set

    private var targetX = 500f
    private var steering = false
    private var shieldUntil = 0
    private var nextRow = 0f

    private val density = 0.55f + this.difficulty * 0.06f

    val shielded: Boolean get() = ticks < shieldUntil

    /** Downhill speed, world units per second: bigger is faster. */
    val speed: Float get() = 330f + radius * 2.6f + difficulty * 16f

    /** Highest sideways speed the ball can reach at its size: big balls turn slowly. */
    val turnSpeed: Float get() = 1150f * (MIN_R / radius).pow(0.75f)

    init {
        nextRow = 400f
    }

    fun steer(x: Float) {
        if (!acceptInput()) return
        targetX = x.coerceIn(EDGE, worldW - EDGE)
        steering = true
    }

    fun release() {
        advance()
        steering = false
    }

    override fun tick(dt: Float) {
        val dy = speed * dt
        rolled += dy
        for (t in things) t.y -= dy
        things.removeAll { it.y < -200f }

        nextRow -= dy
        while (nextRow < 0f) {
            spawnRow(worldH + 160f + nextRow)
            nextRow += 230f / density + random.nextFloat() * 120f
        }

        // Steering: chase the target x with a top sideways speed set by size.
        val want = if (steering) ((targetX - ballX) * 6f).coerceIn(-turnSpeed, turnSpeed) else 0f
        val grip = 1f - exp(-(9f * MIN_R / radius) * dt)
        ballVx += (want - ballVx) * grip
        ballX = (ballX + ballVx * dt).coerceIn(EDGE, worldW - EDGE)

        // Grow, faster when big (more surface picks up more snow).
        radius = (radius + (GROW + radius * 0.025f) * dt).coerceAtMost(MAX_R)
        if (radius > biggest) biggest = radius
        points += radius / MIN_R * dt * 12.0

        for (t in things) {
            if (t.hit) continue
            if (dist(ballX, BALL_Y, t.x, t.y) > radius + t.r) continue
            when (t.kind) {
                Kind.FLAKE -> {
                    t.hit = true
                    flakes++
                    radius = (radius + 9f).coerceAtMost(MAX_R)
                    points += 10.0
                    emit(FX_FLAKE, t.x, t.y)
                }
                else -> if (!shielded) {
                    t.hit = true
                    crashes++
                    val lost = radius * 0.42f
                    radius = (radius - lost).coerceAtLeast(MIN_R)
                    shieldUntil = ticks + ticksOf(0.7f)
                    ballVx = if (ballX < t.x) -260f else 260f
                    emit(FX_CRASH, ballX, BALL_Y, lost, if (t.kind == Kind.TREE) 1f else 0f)
                }
            }
        }
    }

    private fun spawnRow(y: Float) {
        val count = 1 + (random.nextFloat() * (1f + density)).toInt()
        val used = ArrayList<Float>()
        repeat(count) {
            var x: Float
            var tries = 0
            do {
                x = 70f + random.nextFloat() * (worldW - 140f)
                tries++
            } while (used.any { kotlin.math.abs(it - x) < 220f } && tries < 10)
            used += x
            val kind = if (random.nextFloat() < 0.62f) Kind.TREE else Kind.ROCK
            things += Thing(kind, x, y + random.nextFloat() * 80f, if (kind == Kind.TREE) 42f else 34f)
        }
        if (random.nextFloat() < 0.35f) {
            things += Thing(Kind.FLAKE, 90f + random.nextFloat() * (worldW - 180f), y + 120f, 26f)
        }
    }

    override fun result(durationMs: Long): ChallengeResult {
        val seconds = durationMs.coerceAtLeast(1) / 1000.0
        // A well-steered ball averages about 2.5x its starting size: 30 points a second.
        val volume = (points / (seconds * 30.0)).coerceIn(0.0, 1.0)
        val clean = (1.0 - crashes / 8.0).coerceIn(0.0, 1.0)
        return scored(
            points = (points - crashes * 25.0) * 1.25,
            performance = if (points < 1.0) 0.0 else 0.6 * volume + 0.4 * clean,
            correct = (points / 10).toInt(),
            mistakes = crashes,
            durationMs = durationMs,
            detail = "Biggest ${(biggest / MIN_R * 10).toInt() / 10.0}x · $crashes crashes · $flakes snow piles",
        )
    }

    companion object {
        const val BALL_Y = 430f
        const val MIN_R = 30f
        const val MAX_R = 120f
        const val GROW = 2.2f
        const val EDGE = 50f

        const val FX_CRASH = 1
        const val FX_FLAKE = 2
    }
}
