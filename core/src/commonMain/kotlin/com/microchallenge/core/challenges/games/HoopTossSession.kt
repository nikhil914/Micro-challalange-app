package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Hoop Toss: flick the ball upward; it flies in an arc under gravity. Hoops slide side to
 * side and bob up and down. A ball that drops down through a hoop scores (more for a clean
 * swish); the rims and side walls bounce it. After each throw a new ball rolls in.
 */
class HoopTossSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.HOOP_TOSS

    class Hoop(val baseX: Float, val baseY: Float, val swing: Float, val period: Float, val phase: Float, val halfWidth: Float) {
        var x: Float = baseX
            internal set
        var y: Float = baseY
            internal set
    }

    val hoops: List<Hoop>

    var ballX = REST_X
        private set
    var ballY = REST_Y
        private set
    var ballVx = 0f
        private set
    var ballVy = 0f
        private set
    var spin = 0f
        private set
    /** True while the ball sits ready for a flick. */
    var ready = true
        private set
    private var scoredThisThrow = false
    private var touchedRim = false
    private var respawnAt = -1

    var throwsMade = 0
        private set
    var baskets = 0
        private set
    var swishes = 0
        private set
    var streak = 0
        private set
    var bestStreak = 0
        private set

    init {
        val d = this.difficulty
        val count = if (d >= 6) 3 else 2
        val half = (96f - d * 3f).coerceAtLeast(70f)
        hoops = List(count) { i ->
            val baseY = 300f + i * (520f / count) + random.nextFloat() * 60f
            Hoop(
                baseX = 500f,
                baseY = baseY,
                swing = 160f + d * 18f + random.nextFloat() * 60f,
                period = (7.5f - d * 0.35f).coerceAtLeast(3.2f) + random.nextFloat() * 1.5f,
                phase = random.nextFloat() * 2f * PI.toFloat(),
                halfWidth = half,
            )
        }
        moveHoops()
    }

    private fun moveHoops() {
        val t = simSeconds
        for (h in hoops) {
            h.x = (h.baseX + h.swing * sin(t * 2f * PI.toFloat() / h.period + h.phase)).coerceIn(h.halfWidth + 30f, worldW - h.halfWidth - 30f)
            h.y = h.baseY + 34f * sin(t * 2.3f + h.phase * 2f)
        }
    }

    /**
     * Throws the ball with velocity ([vx], [vy]) in world units per second (negative vy is
     * up). Weak or downward flicks are ignored.
     */
    fun flick(vx: Float, vy: Float): Boolean {
        if (!acceptInput()) return false
        if (!ready || vy > -400f) return false
        var fx = vx
        var fy = vy
        val sp = sqrt(fx * fx + fy * fy)
        if (sp > MAX_THROW) { fx *= MAX_THROW / sp; fy *= MAX_THROW / sp }
        ballVx = fx
        ballVy = fy
        spin = fx * 0.6f
        ready = false
        scoredThisThrow = false
        touchedRim = false
        throwsMade++
        emit(FX_THROW, ballX, ballY)
        return true
    }

    override fun tick(dt: Float) {
        moveHoops()
        if (ready) return
        if (respawnAt >= 0) {
            if (ticks >= respawnAt) {
                respawnAt = -1
                ready = true
                ballX = REST_X
                ballY = REST_Y
                ballVx = 0f
                ballVy = 0f
            }
            return
        }
        val prevY = ballY
        ballVy += GRAVITY * dt
        ballX += ballVx * dt
        ballY += ballVy * dt
        if (ballX < BALL_R) { ballX = BALL_R; ballVx = abs(ballVx) * 0.7f }
        if (ballX > worldW - BALL_R) { ballX = worldW - BALL_R; ballVx = -abs(ballVx) * 0.7f }

        for (h in hoops) {
            // Rims are two small posts at each end of the hoop line.
            for (side in listOf(-1f, 1f)) bounceOffRim(h.x + side * h.halfWidth, h.y)
            if (!scoredThisThrow && ballVy > 0f && prevY < h.y && ballY >= h.y && abs(ballX - h.x) < h.halfWidth - BALL_R * 0.55f) {
                scoredThisThrow = true
                baskets++
                streak++
                if (streak > bestStreak) bestStreak = streak
                val swish = !touchedRim
                if (swish) swishes++
                emit(FX_BASKET, h.x, h.y, if (swish) 1f else 0f, streak.toFloat())
            }
        }

        if (ballY > worldH + 120f) {
            if (!scoredThisThrow) {
                streak = 0
                emit(FX_MISS, ballX.coerceIn(0f, worldW), worldH)
            }
            respawnAt = ticks + ticksOf(0.35f)
        }
    }

    private fun bounceOffRim(rx: Float, ry: Float) {
        val dx = ballX - rx
        val dy = ballY - ry
        val d = sqrt(dx * dx + dy * dy)
        val reach = BALL_R + RIM_R
        if (d >= reach || d < 1e-3f) return
        val nx = dx / d
        val ny = dy / d
        ballX = rx + nx * reach
        ballY = ry + ny * reach
        val vn = ballVx * nx + ballVy * ny
        if (vn < 0f) {
            ballVx -= 1.65f * vn * nx
            ballVy -= 1.65f * vn * ny
            spin += vn * 0.4f
            touchedRim = true
            emit(FX_RIM, rx, ry)
        }
    }

    override fun result(durationMs: Long): ChallengeResult {
        val acc = if (throwsMade == 0) 0.0 else baskets.toDouble() / throwsMade
        val volume = (baskets / (10.0 + difficulty)).coerceAtMost(1.0)
        return scored(
            points = baskets * 62.0 + swishes * 18.0 + bestStreak * 10.0,
            performance = 0.6 * acc + 0.4 * volume,
            correct = baskets,
            mistakes = throwsMade - baskets,
            durationMs = durationMs,
            detail = if (throwsMade == 0) "No throws" else "$baskets of $throwsMade in · $swishes swishes",
        )
    }

    companion object {
        const val REST_X = 500f
        const val REST_Y = 1330f
        const val BALL_R = 40f
        const val RIM_R = 9f
        const val GRAVITY = 2300f
        const val MAX_THROW = 3300f

        const val FX_THROW = 1
        const val FX_BASKET = 2
        const val FX_RIM = 3
        const val FX_MISS = 4
    }
}
