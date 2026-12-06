package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Firefly Jar: fireflies wander the night garden. Hold and drag a light: fireflies close
 * to it are drawn in and circle it, lagging behind if it moves fast (move too fast and they
 * drift off). Lead them down into the mouth of the jar, which slides slowly along the
 * ground. Bats swoop across now and then and snap up any firefly they touch.
 */
class FireflyJarSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.FIREFLY_JAR

    class Firefly(var x: Float, var y: Float, var heading: Float, val phase: Float) {
        var vx = 0f
        var vy = 0f
        /** True while the light holds it. */
        var held = false
            internal set
    }

    /** A bat crossing on a wavy path. */
    class Bat(var x: Float, val baseY: Float, val vx: Float, val phase: Float) {
        var y: Float = baseY
            internal set
    }

    val fireflies = ArrayList<Firefly>()
    val bats = ArrayList<Bat>()

    var lightX = 500f
        private set
    var lightY = 700f
        private set
    var lightOn = false
        private set

    var jarX = 500f
        private set

    var jarred = 0
        private set
    var eaten = 0
        private set

    val jarHalfMouth: Float = (110f - this.difficulty * 4f).coerceAtLeast(70f)
    private val jarPeriod = (16f - this.difficulty * 0.6f).coerceAtLeast(9f)
    private val batEvery = (8.5f - this.difficulty * 0.45f).coerceAtLeast(3.8f)
    private val batSpeed = 230f + this.difficulty * 20f
    private var nextBat = ticksOf(5f)
    private var nextFly = 0

    init {
        repeat(START_FLIES) { addFly(random.nextFloat() * worldW, 150f + random.nextFloat() * 850f) }
    }

    private fun addFly(x: Float, y: Float) {
        fireflies += Firefly(x, y, random.nextFloat() * 2f * PI.toFloat(), random.nextFloat() * 6.28f)
    }

    fun setLight(x: Float, y: Float) {
        if (!acceptInput()) return
        lightX = x.coerceIn(0f, worldW)
        lightY = y.coerceIn(0f, worldH)
        lightOn = true
    }

    fun releaseLight() {
        advance()
        lightOn = false
    }

    /** True if the firefly at index is glowing now (they blink). */
    fun isBright(f: Firefly): Boolean = sin(simSeconds * 3.1f + f.phase * 3f) > -0.35f

    override fun tick(dt: Float) {
        jarX = 500f + 270f * sin(simSeconds * 2f * PI.toFloat() / jarPeriod)

        if (ticks >= nextFly && fireflies.size < MAX_FLIES) {
            val side = random.nextInt(3)
            when (side) {
                0 -> addFly(-10f, 200f + random.nextFloat() * 700f)
                1 -> addFly(worldW + 10f, 200f + random.nextFloat() * 700f)
                else -> addFly(random.nextFloat() * worldW, -10f)
            }
            nextFly = ticks + ticksOf(1.3f)
        }

        if (ticks >= nextBat) {
            val left = random.nextBoolean()
            bats += Bat(if (left) -80f else worldW + 80f, 250f + random.nextFloat() * 800f,
                if (left) batSpeed else -batSpeed, random.nextFloat() * 6.28f)
            emit(FX_BAT, if (left) 0f else worldW, 0f)
            nextBat = ticks + ticksOf(batEvery + random.nextFloat() * 2f)
        }
        for (b in bats) {
            b.x += b.vx * dt
            b.y = b.baseY + sin(simSeconds * 3f + b.phase) * 90f
        }
        bats.removeAll { it.x < -120f || it.x > worldW + 120f }

        val damp = exp(-2.2f * dt)
        val it = fireflies.iterator()
        while (it.hasNext()) {
            val f = it.next()
            val ld = dist(f.x, f.y, lightX, lightY)
            f.held = lightOn && ld < ATTRACT_R
            if (f.held) {
                // Orbit a point near the light, each at its own angle.
                val a = simSeconds * 2.4f + f.phase
                val tx = lightX + cos(a) * 46f
                val ty = lightY + sin(a) * 46f
                f.vx += ((tx - f.x) * 7f - f.vx) * (1f - exp(-4f * dt))
                f.vy += ((ty - f.y) * 7f - f.vy) * (1f - exp(-4f * dt))
                val sp = sqrt(f.vx * f.vx + f.vy * f.vy)
                if (sp > FOLLOW_SPEED) { f.vx *= FOLLOW_SPEED / sp; f.vy *= FOLLOW_SPEED / sp }
            } else {
                // Wander: smooth random turning.
                f.heading += (random.nextFloat() - 0.5f) * 5f * dt
                f.vx = f.vx * damp + cos(f.heading) * WANDER_SPEED * (1f - damp)
                f.vy = f.vy * damp + sin(f.heading) * WANDER_SPEED * (1f - damp)
                // Stay in the garden, above the ground.
                if (f.x < 30f) f.heading = 0f
                if (f.x > worldW - 30f) f.heading = PI.toFloat()
                if (f.y < 60f) f.heading = (PI / 2).toFloat()
                if (f.y > GROUND_Y - 80f) f.heading = (-PI / 2).toFloat()
            }
            f.x += f.vx * dt
            f.y += f.vy * dt

            val inJar = f.held && abs(f.x - jarX) < jarHalfMouth && f.y > JAR_MOUTH_Y - 10f && f.y < JAR_MOUTH_Y + 60f
            val bitten = bats.any { dist(it.x, it.y, f.x, f.y) < BAT_R }
            when {
                inJar -> {
                    jarred++
                    emit(FX_JAR, f.x, JAR_MOUTH_Y, jarred.toFloat())
                    it.remove()
                }
                bitten -> {
                    eaten++
                    emit(FX_EATEN, f.x, f.y)
                    it.remove()
                }
                f.y > GROUND_Y -> { f.y = GROUND_Y; f.vy = -abs(f.vy) }
            }
        }
    }

    override fun result(durationMs: Long): ChallengeResult {
        val expected = 16.0 + difficulty
        val volume = (jarred / expected).coerceAtMost(1.0)
        val safe = if (jarred + eaten == 0) 0.0 else jarred.toDouble() / (jarred + eaten)
        return scored(
            points = jarred * 42.0 - eaten * 15.0,
            performance = 0.65 * volume + 0.35 * safe,
            correct = jarred,
            mistakes = eaten,
            durationMs = durationMs,
            detail = "$jarred in the jar · $eaten lost to bats",
        )
    }

    companion object {
        const val START_FLIES = 8
        const val MAX_FLIES = 12
        const val ATTRACT_R = 230f
        const val FOLLOW_SPEED = 520f
        const val WANDER_SPEED = 85f
        const val BAT_R = 58f
        const val GROUND_Y = 1420f
        const val JAR_MOUTH_Y = 1180f

        const val FX_JAR = 1
        const val FX_EATEN = 2
        const val FX_BAT = 3
    }
}
