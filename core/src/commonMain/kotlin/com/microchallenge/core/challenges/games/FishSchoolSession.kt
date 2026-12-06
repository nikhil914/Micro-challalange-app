package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Fish School: a school of fish swims as a flock (keep apart, match heading, stay
 * together). Hold and drag to set a lure; the school chases it. Food pellets sink from the
 * surface: a fish that reaches one eats it. A shark circles and now and then charges the
 * school; fish near it scatter, and any it reaches is lost. A new fish joins now and then.
 * The run ends early if the whole school is lost.
 */
class FishSchoolSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.FISH_SCHOOL

    class Fish(var x: Float, var y: Float, var vx: Float, var vy: Float) {
        val heading: Float get() = atan2(vy, vx)
    }

    class Food(var x: Float, var y: Float, val drift: Float)

    val fish = ArrayList<Fish>()
    val food = ArrayList<Food>()

    var lureX = 500f
        private set
    var lureY = 750f
        private set
    var lureOn = false
        private set

    var sharkX = 500f
        private set
    var sharkY = 200f
        private set
    var sharkVx = 0f
        private set
    var sharkVy = 0f
        private set
    /** True while the shark is charging. */
    var sharkCharging = false
        private set
    private var orbitAngle = 0f
    private var orbitCx = 500f
    private var orbitCy = 750f
    private var nextCharge = ticksOf(7f)
    private var chargeEnd = 0
    private var chargeDx = 0f
    private var chargeDy = 0f

    var eaten = 0
        private set
    var lost = 0
        private set
    private var nextFood = ticksOf(1.2f)
    private var nextRecruit = ticksOf(RECRUIT_SECONDS)

    private val chargeEvery = (9f - this.difficulty * 0.4f).coerceAtLeast(4.5f)
    private val chargeSpeed = 520f + this.difficulty * 32f
    private val orbitSpeed = 0.42f + this.difficulty * 0.03f

    init {
        repeat(START_FISH) {
            val a = random.nextFloat() * 2f * PI.toFloat()
            val r = random.nextFloat() * 90f
            fish += Fish(500f + cos(a) * r, 1000f + sin(a) * r, cos(a) * 60f, sin(a) * 60f)
        }
        orbitAngle = random.nextFloat() * 2f * PI.toFloat()
    }

    override val endedEarly: Boolean get() = fish.isEmpty()

    fun setLure(x: Float, y: Float) {
        if (!acceptInput()) return
        lureX = x.coerceIn(0f, worldW)
        lureY = y.coerceIn(0f, worldH)
        lureOn = true
    }

    fun releaseLure() {
        advance()
        lureOn = false
    }

    /** Centre of the school, or the middle of the sea when it is empty. */
    fun schoolCenter(): Pair<Float, Float> {
        if (fish.isEmpty()) return 500f to 750f
        return fish.sumOf { it.x.toDouble() }.toFloat() / fish.size to fish.sumOf { it.y.toDouble() }.toFloat() / fish.size
    }

    override fun tick(dt: Float) {
        updateShark(dt)
        updateFood(dt)
        updateFish(dt)
        if (ticks >= nextRecruit) {
            nextRecruit = ticks + ticksOf(RECRUIT_SECONDS)
            if (fish.size < MAX_FISH) {
                val left = random.nextBoolean()
                val y = 300f + random.nextFloat() * 900f
                fish += Fish(if (left) -20f else worldW + 20f, y, if (left) 160f else -160f, 0f)
                emit(FX_JOIN, if (left) 0f else worldW, y)
            }
        }
    }

    private fun updateShark(dt: Float) {
        val (cx, cy) = schoolCenter()
        if (!sharkCharging && ticks >= nextCharge && fish.isNotEmpty()) {
            sharkCharging = true
            chargeEnd = ticks + ticksOf(1.25f)
            val d = dist(cx, cy, sharkX, sharkY).coerceAtLeast(1f)
            chargeDx = (cx - sharkX) / d
            chargeDy = (cy - sharkY) / d
            emit(FX_CHARGE, sharkX, sharkY, chargeDx, chargeDy)
        }
        if (sharkCharging) {
            sharkVx += (chargeDx * chargeSpeed - sharkVx) * (1f - kotlin.math.exp(-5f * dt))
            sharkVy += (chargeDy * chargeSpeed - sharkVy) * (1f - kotlin.math.exp(-5f * dt))
            if (ticks >= chargeEnd) {
                sharkCharging = false
                nextCharge = ticks + ticksOf(chargeEvery + random.nextFloat() * 2.5f)
                orbitAngle = atan2(sharkY - orbitCy, sharkX - orbitCx)
            }
        } else {
            // Circle a slowly drifting centre that follows the school.
            orbitCx += (cx - orbitCx) * (1f - kotlin.math.exp(-0.25f * dt))
            orbitCy += (cy - orbitCy) * (1f - kotlin.math.exp(-0.25f * dt))
            orbitAngle += orbitSpeed * dt
            val tx = (orbitCx + cos(orbitAngle) * ORBIT_R).coerceIn(60f, worldW - 60f)
            val ty = (orbitCy + sin(orbitAngle) * ORBIT_R * 0.8f).coerceIn(60f, worldH - 60f)
            sharkVx += ((tx - sharkX) * 2.2f - sharkVx) * (1f - kotlin.math.exp(-2.5f * dt))
            sharkVy += ((ty - sharkY) * 2.2f - sharkVy) * (1f - kotlin.math.exp(-2.5f * dt))
        }
        sharkX = (sharkX + sharkVx * dt).coerceIn(-80f, worldW + 80f)
        sharkY = (sharkY + sharkVy * dt).coerceIn(-80f, worldH + 80f)
    }

    private fun updateFood(dt: Float) {
        if (ticks >= nextFood && food.size < 3) {
            food += Food(120f + random.nextFloat() * 760f, -10f, random.nextFloat() * 6.28f)
            nextFood = ticks + ticksOf(1.6f + random.nextFloat() * 1.4f)
        }
        val it = food.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.y += FOOD_SINK * dt
            f.x += sin(simSeconds * 1.7f + f.drift) * 18f * dt
            if (f.y > worldH + 20f) it.remove()
        }
    }

    private fun updateFish(dt: Float) {
        val n = fish.size
        if (n == 0) return
        val (cx, cy) = schoolCenter()
        val goalX = if (lureOn) lureX else cx
        val goalY = if (lureOn) lureY else cy
        val ax = FloatArray(n)
        val ay = FloatArray(n)
        for (i in 0 until n) {
            val f = fish[i]
            var sx = 0f; var sy = 0f
            var avx = 0f; var avy = 0f; var near = 0
            for (j in 0 until n) if (j != i) {
                val o = fish[j]
                val dx = f.x - o.x
                val dy = f.y - o.y
                val d2 = dx * dx + dy * dy
                if (d2 < SEPARATION * SEPARATION && d2 > 1e-3f) {
                    val d = sqrt(d2)
                    sx += dx / d * (SEPARATION - d)
                    sy += dy / d * (SEPARATION - d)
                }
                if (d2 < 160f * 160f) { avx += o.vx; avy += o.vy; near++ }
            }
            var fx = sx * 9f
            var fy = sy * 9f
            if (near > 0) { fx += (avx / near - f.vx) * 1.1f; fy += (avy / near - f.vy) * 1.1f }
            // Seek the lure (or the school's own centre), with a little personal offset.
            val gx = goalX + cos(i * 2.4f + simSeconds) * 26f
            val gy = goalY + sin(i * 2.4f + simSeconds) * 26f
            fx += (gx - f.x) * (if (lureOn) 3.0f else 0.8f)
            fy += (gy - f.y) * (if (lureOn) 3.0f else 0.8f)
            // Nearest food within sight pulls too.
            val bite = food.minByOrNull { dist(it.x, it.y, f.x, f.y) }
            if (bite != null && dist(bite.x, bite.y, f.x, f.y) < 120f) {
                fx += (bite.x - f.x) * 3.5f
                fy += (bite.y - f.y) * 3.5f
            }
            // Flee the shark.
            val sd = dist(f.x, f.y, sharkX, sharkY)
            if (sd < FLEE_R && sd > 1f) {
                val k = (FLEE_R - sd) / FLEE_R
                fx += (f.x - sharkX) / sd * 1500f * k
                fy += (f.y - sharkY) / sd * 1500f * k
            }
            // Walls.
            if (f.x < 40f) fx += (40f - f.x) * 30f
            if (f.x > worldW - 40f) fx -= (f.x - worldW + 40f) * 30f
            if (f.y < 40f) fy += (40f - f.y) * 30f
            if (f.y > worldH - 40f) fy -= (f.y - worldH + 40f) * 30f
            ax[i] = fx
            ay[i] = fy
        }
        for (i in 0 until n) {
            val f = fish[i]
            f.vx += ax[i].coerceIn(-MAX_ACCEL, MAX_ACCEL) * dt
            f.vy += ay[i].coerceIn(-MAX_ACCEL, MAX_ACCEL) * dt
            val sp = sqrt(f.vx * f.vx + f.vy * f.vy)
            if (sp > MAX_SPEED) { f.vx *= MAX_SPEED / sp; f.vy *= MAX_SPEED / sp }
            if (sp < MIN_SPEED && sp > 1e-3f) { f.vx *= MIN_SPEED / sp; f.vy *= MIN_SPEED / sp }
            f.x += f.vx * dt
            f.y += f.vy * dt
        }
        // Eat food.
        val fi = food.iterator()
        while (fi.hasNext()) {
            val p = fi.next()
            if (fish.any { dist(it.x, it.y, p.x, p.y) < EAT_R }) {
                eaten++
                emit(FX_EAT, p.x, p.y, eaten.toFloat())
                fi.remove()
            }
        }
        // Shark bites.
        val it = fish.iterator()
        while (it.hasNext()) {
            val f = it.next()
            if (dist(f.x, f.y, sharkX, sharkY) < BITE_R) {
                lost++
                emit(FX_BITE, f.x, f.y)
                it.remove()
            }
        }
    }

    override fun result(durationMs: Long): ChallengeResult {
        val expected = 18.0 + difficulty
        val feed = (eaten / expected).coerceAtMost(1.0)
        val keep = fish.size.toDouble() / (fish.size + lost).coerceAtLeast(1)
        return scored(
            points = eaten * 55.0 + fish.size * 18.0 - lost * 20.0,
            performance = 0.6 * feed + 0.4 * keep,
            correct = eaten,
            mistakes = lost,
            durationMs = durationMs,
            detail = if (fish.isEmpty()) "School lost · $eaten food eaten" else "$eaten food eaten · ${fish.size} fish left",
        )
    }

    companion object {
        const val START_FISH = 12
        const val MAX_FISH = 16
        const val RECRUIT_SECONDS = 12f
        const val SEPARATION = 42f
        const val MAX_SPEED = 340f
        const val MIN_SPEED = 70f
        const val MAX_ACCEL = 2600f
        const val FLEE_R = 230f
        const val BITE_R = 52f
        const val EAT_R = 34f
        const val ORBIT_R = 330f
        const val FOOD_SINK = 55f

        const val FX_EAT = 1
        const val FX_BITE = 2
        const val FX_CHARGE = 3
        const val FX_JOIN = 4
    }
}
