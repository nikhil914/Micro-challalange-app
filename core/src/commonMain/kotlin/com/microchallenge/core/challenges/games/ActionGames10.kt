package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.games.Batch09Sim.Companion.dist
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Batch 10: the last ten motion games, on the batch 09 fixed-step base ([Batch09Sim], 60 Hz,
// world 1000 x 1500 units, y down). Scrolling games keep absolute coordinates and expose a
// camera offset.

/** Shared counters and scoring for the batch 10 games. */
abstract class Action10Sim(difficulty: Int, protected val random: Random, clock: Clock) : Batch09Sim(difficulty, clock) {
    var good: Int = 0
        protected set
    var bad: Int = 0
        protected set

    protected open val pointsPerGood: Double = 30.0
    protected open val pointsPerBad: Double = 12.0
    /** Good events per 10 s for a full-performance run. */
    protected open val targetGood: Double = 2.0

    protected fun hit(x: Float, y: Float) { good++; emit(FX_GOOD, x, y) }
    protected fun miss(x: Float, y: Float) { bad++; emit(FX_BAD, x, y) }

    protected open fun detail(): String = "$good scored · $bad missed"

    override fun result(durationMs: Long): ChallengeResult {
        val pace = 10_000.0 / type.durationMs
        val acc = good.toDouble() / (good + bad).coerceAtLeast(1)
        return scored(good * pointsPerGood - bad * pointsPerBad, good * pace / targetGood * (0.5 + acc / 2), good, bad, durationMs, detail())
    }

    companion object {
        const val FX_GOOD = 1
        const val FX_BAD = 2
    }
}

/** An item on (or dropping onto) the Balance Beam: [pos] is its place along the beam, -1..1. */
class A10Item(val weight: Int, val pos: Float) {
    /** Height above the beam while dropping (world units), 0 once landed. */
    var drop: Float = 900f
        internal set
    /** Seconds on the beam. */
    var age: Float = 0f
        internal set
}

/** Balance Beam: tap where to drop each weight. Keep the beam from tipping too far; each weight floats away after a while. */
class BalanceBeamSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.BALANCE_BEAM
    override val pointsPerGood: Double = 26.0
    override val pointsPerBad: Double = 30.0
    override val targetGood: Double = 1.4

    val pivotX = 500f
    val pivotY = 1050f
    val half = 420f
    /** Beam tilt in radians (positive = right side down). */
    var angle: Float = 0f
        private set
    private var spin = 0f
    val items: MutableList<A10Item> = mutableListOf()
    /** Weight waiting to be dropped. */
    var next: Int = 1
        private set
    private var cooldown = 0f
    val limit = 0.42f
    val stay = 14f - difficulty * 0.5f

    init { next = newWeight() }

    private fun newWeight() = 1 + random.nextInt(if (difficulty >= 4) 3 else 2)

    /** Net turning effect of the landed weights. */
    fun torque(): Float = items.filter { it.drop <= 0f }.sumOf { (it.weight * it.pos).toDouble() }.toFloat()

    fun drop(x: Float) {
        if (!acceptInput() || cooldown > 0f) return
        val pos = ((x - pivotX) / half).coerceIn(-1f, 1f)
        items += A10Item(next, pos)
        next = newWeight()
        cooldown = 0.5f
    }

    override fun tick(dt: Float) {
        if (cooldown > 0f) cooldown -= dt
        for (it in items) {
            if (it.drop > 0f) it.drop = (it.drop - 1800f * dt).coerceAtLeast(0f) else it.age += dt
        }
        // Slightly bottom-heavy beam: it settles at a tilt set by the torque, and wobbles on the way.
        val gain = 0.9f + difficulty * 0.06f
        spin += (gain * torque() * 0.25f - 1.0f * angle - 1.6f * spin) * dt * 4f
        angle += spin * dt
        if (abs(angle) > limit) {
            miss(pivotX + half * angle.sign, pivotY)
            items.clear()
            angle = 0f; spin = 0f
            return
        }
        val gone = items.filter { it.age >= stay }
        for (g in gone) {
            hit(pivotX + g.pos * half * cos(angle), pivotY + g.pos * half * sin(angle) - 60f)
            items.remove(g)
        }
    }

    override fun detail(): String = "$good weights held · $bad tips"
}

/** Planet Sling: tap to aim the probe; planets' gravity bends its path to the target ring. */
class PlanetSlingSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PLANET_SLING
    override val pointsPerGood: Double = 40.0
    override val pointsPerBad: Double = 8.0
    override val targetGood: Double = 0.9

    val launchX = 500f
    val launchY = 1380f
    val speed = 820f
    /** Planets: x, y, radius. */
    val planets: MutableList<Triple<Float, Float, Float>> = mutableListOf()
    var targetX: Float = 500f
        private set
    var targetY: Float = 200f
        private set
    val targetR = 70f - difficulty * 2.5f
    var flying: Boolean = false
        private set
    var px: Float = 0f
        private set
    var py: Float = 0f
        private set
    private var vx = 0f
    private var vy = 0f
    private var flight = 0f
    val trail: ArrayDeque<Pair<Float, Float>> = ArrayDeque()
    /** Shots taken at the current layout. */
    var tries: Int = 0
        private set

    init { layout() }

    private fun layout() {
        planets.clear()
        val n = when { difficulty >= 7 -> 3; difficulty >= 3 -> 2; else -> 1 }
        while (planets.size < n) {
            val p = Triple(180f + random.nextFloat() * 640f, 450f + random.nextFloat() * 600f, 60f + random.nextFloat() * 40f)
            if (planets.all { dist(it.first, it.second, p.first, p.second) > 260f }) planets += p
        }
        // The target hides behind a planet often enough that a straight shot rarely works.
        val p = planets.random(random)
        targetX = (p.first + (if (p.first < 500f) 1 else -1) * (180f + random.nextFloat() * 120f)).coerceIn(120f, 880f)
        targetY = (p.second - 260f - random.nextFloat() * 160f).coerceIn(140f, 600f)
        tries = 0
        px = launchX; py = launchY
    }

    private fun accel(x: Float, y: Float): Pair<Float, Float> {
        var ax = 0f
        var ay = 0f
        for ((qx, qy, r) in planets) {
            val dx = qx - x
            val dy = qy - y
            val d2 = dx * dx + dy * dy + 6000f
            val d = sqrt(d2)
            val g = 1.1e6f * r / d2
            ax += dx / d * g
            ay += dy / d * g
        }
        return ax to ay
    }

    fun aim(x: Float, y: Float) {
        if (!acceptInput() || flying) return
        val dx = x - launchX
        val dy = y - launchY
        val d = sqrt(dx * dx + dy * dy)
        if (d < 20f || dy > -10f) return
        vx = dx / d * speed; vy = dy / d * speed
        px = launchX; py = launchY
        flying = true; flight = 0f
        trail.clear()
        tries++
    }

    /** The first stretch of the path for an aim at (x, y), for the aiming guide. */
    fun preview(x: Float, y: Float, seconds: Float, every: Int = 4): List<Pair<Float, Float>> {
        val dx = x - launchX
        val dy = y - launchY
        val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        var qx = launchX; var qy = launchY
        var ux = dx / d * speed; var uy = dy / d * speed
        val out = mutableListOf<Pair<Float, Float>>()
        var t = 0f
        while (t < seconds) {
            val (ax, ay) = accel(qx, qy)
            ux += ax * DT; uy += ay * DT; qx += ux * DT; qy += uy * DT
            if (out.size * every <= (t * TICK_HZ).toInt()) out += qx to qy
            t += DT
        }
        return out
    }

    override fun tick(dt: Float) {
        if (!flying) return
        flight += dt
        val (ax, ay) = accel(px, py)
        vx += ax * dt; vy += ay * dt
        px += vx * dt; py += vy * dt
        trail.addLast(px to py)
        if (trail.size > 90) trail.removeFirst()
        if (dist(px, py, targetX, targetY) < targetR) {
            hit(targetX, targetY); flying = false; layout(); return
        }
        val crashed = planets.any { dist(px, py, it.first, it.second) < it.third }
        if (crashed || flight > 4.5f || px < -100f || px > 1100f || py < -150f || py > 1600f) {
            miss(px.coerceIn(0f, 1000f), py.coerceIn(0f, 1500f))
            flying = false
            px = launchX; py = launchY
            if (tries >= 4) layout()
        }
    }

    override fun detail(): String = "$good targets · $bad missed shots"
}

/** A row of spikes in Bubble Rise: wall at absolute [y] with a gap at [gapX]. */
class A10Row(val y: Float, val gapX: Float, val gapW: Float) {
    var done: Boolean = false
        internal set
}

/** Bubble Rise: the bubble floats up. Tap beside it to puff it the other way through the gaps. */
class BubbleRiseSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.BUBBLE_RISE
    override val pointsPerGood: Double = 22.0
    override val pointsPerBad: Double = 20.0
    override val targetGood: Double = 2.4

    var x: Float = 500f
        private set
    var y: Float = 1200f
        private set
    var vx: Float = 0f
        private set
    val radius = 42f
    val rows: MutableList<A10Row> = mutableListOf()
    val camY: Float get() = y - 1150f
    private val rise = 280f + difficulty * 22f
    private var nextRow = 850f
    /** Seconds the bubble shows as popped. */
    var popped: Float = 0f
        private set

    init { fill() }

    private fun fill() {
        var last = rows.lastOrNull()?.gapX ?: 500f
        while (nextRow > y - 1700f) {
            val w = 260f - difficulty * 9f
            val gx = (last + (random.nextFloat() - 0.5f) * 560f).coerceIn(w / 2 + 30f, 970f - w / 2)
            rows += A10Row(nextRow, gx, w)
            last = gx
            nextRow -= 400f - difficulty * 10f
        }
        rows.removeAll { it.y > y + 400f }
    }

    fun puff(tapX: Float) {
        if (!acceptInput() || popped > 0f) return
        vx += if (tapX < x) 330f else -330f
    }

    override fun tick(dt: Float) {
        if (popped > 0f) { popped -= dt; if (popped <= 0f) { vx = 0f }; return }
        y -= rise * dt
        x += vx * dt
        vx *= 1f - 1.8f * dt
        x += sin(y * 0.01f) * 20f * dt
        if (x < radius) { x = radius; vx = abs(vx) * 0.5f }
        if (x > 1000f - radius) { x = 1000f - radius; vx = -abs(vx) * 0.5f }
        for (r in rows) {
            if (r.done || abs(r.y - y) > radius) continue
            if (abs(x - r.gapX) > r.gapW / 2 - radius * 0.6f) {
                r.done = true; miss(x, y); popped = 0.6f
                x = r.gapX
                return
            }
            if (y < r.y) { r.done = true; hit(x, r.y) }
        }
        fill()
    }

    override fun detail(): String = "$good gaps · $bad pops"
}

/** Kite Flyer: hold to pull the line (more lift, more strain), let go to slack it. Keep the kite high without snapping the line. */
class KiteFlyerSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.KITE_FLYER
    override val pointsPerGood: Double = 8.0
    override val pointsPerBad: Double = 30.0
    override val targetGood: Double = 6.0

    /** Kite height 0 (ground) .. 1 (top). */
    var height: Float = 0.5f
        private set
    var climb: Float = 0f
        private set
    /** Line strain 0..1; at 1 the line snaps. */
    var strain: Float = 0f
        private set
    var wind: Float = 0.5f
        private set
    var pulling: Boolean = false
        private set
    /** Seconds until the kite is back after a crash or snap. */
    var down: Float = 0f
        private set
    val highZone = 0.6f
    private var zoneTime = 0f
    private var gust = 0f
    private var gustTimer = 1f
    private val phase = random.nextFloat() * 10f

    fun press() { if (acceptInput()) pulling = true }
    fun release() { advance(); pulling = false }

    override fun tick(dt: Float) {
        val t = simSeconds + phase
        gustTimer -= dt
        if (gustTimer <= 0f) { gust = (random.nextFloat() - 0.35f) * (0.5f + difficulty * 0.05f); gustTimer = 1.2f + random.nextFloat() * 2f }
        wind = (0.5f + 0.22f * sin(t * 0.7f) + 0.12f * sin(t * 1.9f) + gust).coerceIn(0.05f, 1.2f)
        if (down > 0f) {
            down -= dt
            if (down <= 0f) { height = 0.35f; climb = 0f; strain = 0f }
            return
        }
        val lift = wind * (if (pulling) 1.5f else 0.75f) - 0.55f
        climb += (lift * 1.2f - climb * 1.5f) * dt
        height += climb * dt
        val target = wind * (if (pulling) 1.25f else 0.35f)
        strain += (target - strain) * dt * 2.2f
        if (height > 1f) { height = 1f; climb = 0f }
        if (strain >= 1f) { miss(500f, (1f - height) * 1200f + 100f); down = 1.2f; return }
        if (height <= 0f) { miss(500f, 1300f); down = 1.2f; return }
        if (height >= highZone) {
            zoneTime += dt
            if (zoneTime >= 1f) { zoneTime -= 1f; hit(500f + sin(t) * 200f, (1f - height) * 1200f + 100f) }
        }
    }

    override fun detail(): String = "$good seconds up high · $bad crashes"
}

/** A grain of Particle Sort: colour index, position, and whether the diverter has sent it ([lane] >= 0). */
class A10Grain(val color: Int, var x: Float, var y: Float) {
    var lane: Int = -1
        internal set
}

/** Particle Sort: coloured sand pours; move the chute left or right so each colour lands in its own jar. */
class ParticleSortSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PARTICLE_SORT
    override val pointsPerGood: Double = 1.6
    override val pointsPerBad: Double = 2.0
    override val targetGood: Double = 25.0

    val jars: Int = if (difficulty >= 5) 3 else 2
    /** Jar colour per lane, left to right. */
    val jarColors: List<Int> = (0 until 3).shuffled(random).take(jars)
    /** Lane the chute points at. */
    var chute: Int = 0
        private set
    val grains: MutableList<A10Grain> = mutableListOf()
    val chuteY = 700f
    val jarY = 1300f
    private var spawn = 0f
    private var run = 0
    private var runColor = 0

    fun laneX(i: Int): Float = 1000f * (i + 0.5f) / jars

    /** Moves the chute one lane toward the tapped side. */
    fun tap(x: Float) {
        if (!acceptInput()) return
        chute = (chute + if (x < laneX(chute)) -1 else 1).coerceIn(0, jars - 1)
    }

    override fun tick(dt: Float) {
        spawn -= dt
        if (spawn <= 0f) {
            if (run <= 0) { runColor = jarColors.random(random); run = 6 + random.nextInt(14 - difficulty) }
            grains += A10Grain(runColor, 500f + (random.nextFloat() - 0.5f) * 30f, 60f)
            run--
            spawn = 0.13f - difficulty * 0.005f
        }
        val fall = 520f + difficulty * 30f
        val it = grains.iterator()
        while (it.hasNext()) {
            val g = it.next()
            g.y += fall * dt
            if (g.lane < 0 && g.y >= chuteY) g.lane = chute
            if (g.lane >= 0) g.x += (laneX(g.lane) - g.x) * (1f - kotlin.math.exp(-6f * dt))
            if (g.y >= jarY) {
                if (jarColors[g.lane] == g.color) hit(g.x, jarY) else miss(g.x, jarY)
                it.remove()
            }
        }
    }

    override fun detail(): String = "$good grains sorted · $bad spilled"
}

/** Eclipse: three moons orbit the sun. Tap the moment they all line up on one side. */
class EclipseSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ECLIPSE
    override val pointsPerGood: Double = 40.0
    override val pointsPerBad: Double = 16.0
    override val targetGood: Double = 1.0

    val radii = floatArrayOf(170f, 270f, 370f)
    val speeds = FloatArray(3)
    val angles = FloatArray(3)
    /** Sim time of the next line-up. */
    var alignAt: Float = 0f
        private set
    val tolerance = 0.30f - difficulty * 0.015f
    private var flash = 0f

    init { plan() }

    private fun plan() {
        val lead = 3f + random.nextFloat() * 3f
        alignAt = simSeconds + lead
        val meet = random.nextFloat() * 2f * PI.toFloat()
        for (i in 0..2) {
            speeds[i] = (0.6f + i * 0.35f + difficulty * 0.05f + random.nextFloat() * 0.3f) * (if (i == 1 && difficulty >= 5) -1f else 1f)
            angles[i] = meet - speeds[i] * lead
        }
    }

    /** Largest gap between the moons' angles, radians. */
    fun spread(): Float {
        var worst = 0f
        for (i in 0..2) for (j in i + 1..2) {
            var d = (angles[i] - angles[j]) % (2f * PI.toFloat())
            if (d > PI) d -= 2f * PI.toFloat()
            if (d < -PI) d += 2f * PI.toFloat()
            worst = maxOf(worst, abs(d))
        }
        return worst
    }

    fun tap() {
        if (!acceptInput()) return
        if (spread() <= tolerance) { hit(500f, 750f); plan() } else miss(500f, 750f)
    }

    override fun tick(dt: Float) {
        for (i in 0..2) angles[i] += speeds[i] * dt
        if (simSeconds > alignAt + 0.8f) { miss(500f, 750f); plan() }
        if (flash > 0f) flash -= dt
    }

    override fun detail(): String = "$good eclipses caught · $bad off"
}

/** Wave Rider: hold to dip down slopes for speed, let go over crests to fly. Land along the slope. */
class WaveRiderSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.WAVE_RIDER
    override val pointsPerGood: Double = 26.0
    override val pointsPerBad: Double = 14.0
    override val targetGood: Double = 1.6

    var x: Float = 0f
        private set
    var y: Float = 0f
        private set
    var speed: Float = 420f
        private set
    var vy: Float = 0f
        private set
    var airborne: Boolean = false
        private set
    var holding: Boolean = false
        private set
    private var air = 0f
    val camX: Float get() = x - 300f
    private val a1 = 150f + difficulty * 8f
    private val k1 = 0.0042f + random.nextFloat() * 0.001f
    private val k2 = 0.0021f + random.nextFloat() * 0.0006f

    init { y = ground(0f) }

    /** Wave surface height at world x (y down). */
    fun ground(wx: Float): Float = 1000f + a1 * sin(wx * k1) + 90f * sin(wx * k2 + 1.3f)

    private fun slope(wx: Float): Float = a1 * k1 * cos(wx * k1) + 90f * k2 * cos(wx * k2 + 1.3f)

    fun press() { if (acceptInput()) holding = true }
    fun release() { advance(); holding = false }

    override fun tick(dt: Float) {
        val g = if (holding) 2600f else 900f
        if (!airborne) {
            val s = slope(x)
            val ang = atan(s)
            // Along the slope: downhill (s > 0, y down) speeds up.
            speed += g * sin(ang) * dt - 30f * dt
            speed = speed.coerceIn(250f, 1500f)
            val nx = x + speed * cos(ang) * dt
            val wantVy = speed * sin(ang)
            // Take off when a free flight would stay above the surface (the wave drops away over a crest).
            val ballVy = wantVy + g * dt
            if (y + ballVy * dt < ground(nx) - 0.1f) {
                airborne = true; vy = wantVy; air = 0f
            }
            x = nx
            if (!airborne) y = ground(x)
        } else {
            air += dt
            vy += g * dt
            x += speed * dt
            y += vy * dt
            val gy = ground(x)
            if (y >= gy) {
                y = gy
                airborne = false
                // Landing on a down-slope keeps the speed; slamming into a rising wave costs it.
                val diff = abs(atan(vy / speed) - atan(slope(x)))
                if (slope(x) < -0.12f && diff > 0.6f) { miss(x, y); speed *= 0.55f }
                else if (air > 0.35f) hit(x, y)
            }
        }
    }

    override fun detail(): String = "$good clean jumps · $bad wipeouts"
}

/** Echo Bat: drag to fly. The cave shows only for a moment after each sonar pulse; fly from memory in between. */
class EchoBatSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ECHO_BAT
    override val pointsPerGood: Double = 18.0
    override val pointsPerBad: Double = 20.0
    override val targetGood: Double = 2.0

    var x: Float = 0f
        private set
    var y: Float = 750f
        private set
    private var aimY = 750f
    val camX: Float get() = x - 250f
    private val speed = 300f + difficulty * 18f
    /** Seconds since the last pulse. */
    var sincePulse: Float = 0f
        private set
    val pulseEvery = 1.8f + difficulty * 0.12f
    val showFor = 0.7f
    private val seed = random.nextFloat() * 100f
    private var nextMark = 600f
    private var stun = 0f

    /** Cave ceiling and floor at world x. */
    fun ceiling(wx: Float): Float = 380f + 220f * sin(wx * 0.0031f + seed) + 120f * sin(wx * 0.0077f + seed * 2f)
    fun floor(wx: Float): Float = ceiling(wx) + gap(wx)
    private fun gap(wx: Float): Float = (720f - difficulty * 25f) + 90f * sin(wx * 0.0023f + seed * 3f)

    /** 0..1 visibility of the walls. */
    val visibility: Float get() = (1f - sincePulse / showFor).coerceIn(0f, 1f)

    fun steer(wy: Float) { if (acceptInput()) aimY = wy.coerceIn(40f, 1460f) }

    override fun tick(dt: Float) {
        x += speed * dt
        y += (aimY - y) * (1f - kotlin.math.exp(-5f * dt))
        sincePulse += dt
        if (sincePulse >= pulseEvery) sincePulse = 0f
        if (stun > 0f) { stun -= dt; return }
        val top = ceiling(x)
        val bottom = floor(x)
        if (y < top + 30f || y > bottom - 30f) {
            miss(x, y.coerceIn(top, bottom)); stun = 0.8f
            y = (top + bottom) / 2; aimY = y; sincePulse = 0f
        }
        if (x >= nextMark) { hit(x, y); nextMark += 600f }
    }

    override fun detail(): String = "$good stretches flown · $bad bumps"
}

/** Soft Landing: hold to fire the engine (it also steers toward your finger). Touch down gently on the moving pad. */
class SoftLandingSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SOFT_LANDING
    override val pointsPerGood: Double = 40.0
    override val pointsPerBad: Double = 14.0
    override val targetGood: Double = 0.9

    var x: Float = 500f
        private set
    var y: Float = 150f
        private set
    var vx: Float = 0f
        private set
    var vy: Float = 0f
        private set
    var fuel: Float = 1f
        private set
    var thrusting: Boolean = false
        private set
    private var aimX = 500f
    var padX: Float = 500f
        private set
    private var padV = 0f
    val padW = 220f - difficulty * 8f
    val groundY = 1380f
    val safeSpeed = 240f - difficulty * 6f
    private val g = 320f + difficulty * 15f
    /** Seconds the result of the last landing shows. */
    var resting: Float = 0f
        private set

    init { reset() }

    private fun reset() {
        x = 150f + random.nextFloat() * 700f; y = 150f; vx = (random.nextFloat() - 0.5f) * 120f; vy = 0f
        fuel = 1f
        padX = 200f + random.nextFloat() * 600f
        padV = (30f + difficulty * 10f) * if (random.nextBoolean()) 1f else -1f
    }

    fun press(wx: Float) { if (acceptInput()) { thrusting = true; aimX = wx } }
    fun move(wx: Float) { aimX = wx }
    fun release() { advance(); thrusting = false }

    override fun tick(dt: Float) {
        padX += padV * dt
        if (padX < padW / 2 + 20f || padX > 980f - padW / 2) padV = -padV
        if (resting > 0f) { resting -= dt; if (resting <= 0f) reset(); return }
        vy += g * dt
        if (thrusting && fuel > 0f) {
            vy -= g * 2.3f * dt
            vx = (vx + ((aimX - x) * 5f - vx * 2.5f) * dt).coerceIn(-320f, 320f)
            fuel = (fuel - dt / (4.5f - difficulty * 0.15f)).coerceAtLeast(0f)
        }
        x = (x + vx * dt).coerceIn(30f, 970f)
        y += vy * dt
        if (y < 60f) { y = 60f; vy = 0f }
        if (y >= groundY) {
            y = groundY
            val onPad = abs(x - padX) <= padW / 2
            if (onPad && vy <= safeSpeed && abs(vx) < 160f) {
                hit(x, groundY)
                if (fuel > 0.5f) hit(x, groundY - 60f)
            } else miss(x, groundY)
            resting = 0.8f
            vx = 0f; vy = 0f
        }
    }

    override fun detail(): String = "$good points from landings · $bad crashes"
}

/** A target of Color Mix Shot. */
class A10Target(var x: Float, val y: Float, val speed: Float, val color: Int)

/** A flying paint blob. */
class A10Blob(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int)

/**
 * Color Mix Shot: load two primaries (red, yellow, blue), then tap where to fire. The blob's colour is
 * their mix (red + blue = purple, and so on). Hit a target of the same colour.
 */
class ColorMixShotSession(difficulty: Int, random: Random, clock: Clock) : Action10Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.COLOR_MIX_SHOT
    override val pointsPerGood: Double = 34.0
    override val pointsPerBad: Double = 14.0
    override val targetGood: Double = 1.4

    /** Loaded primaries (0 red, 1 yellow, 2 blue), up to two. */
    val loaded: MutableList<Int> = mutableListOf()
    val targets: MutableList<A10Target> = mutableListOf()
    val blobs: MutableList<A10Blob> = mutableListOf()
    val cannonX = 500f
    val cannonY = 1260f
    val buttonY = 1420f
    val targetR = 62f - difficulty * 2f
    private var nextTarget = 0f
    private val g = 1400f

    fun buttonX(i: Int): Float = 220f + i * 280f

    fun tap(x: Float, y: Float) {
        if (!acceptInput()) return
        if (y > buttonY - 90f) {
            val i = (0..2).minBy { abs(buttonX(it) - x) }
            if (abs(buttonX(i) - x) < 120f) { if (loaded.size >= 2) loaded.clear(); loaded += i }
            return
        }
        if (loaded.size < 2 || y > cannonY - 60f) return
        val t = 0.7f
        val vx = (x - cannonX) / t
        val vy = (y - cannonY) / t - 0.5f * g * t
        blobs += A10Blob(cannonX, cannonY, vx, vy, mix(loaded[0], loaded[1]))
        loaded.clear()
    }

    override fun tick(dt: Float) {
        nextTarget -= dt
        if (nextTarget <= 0f && targets.size < 3 + difficulty / 4) {
            val right = random.nextBoolean()
            val color = if (random.nextInt(3) == 0) PRIMARY_MIX[random.nextInt(3)] else 3 + random.nextInt(3)
            targets += A10Target(if (right) -60f else 1060f, 220f + random.nextInt(4) * 170f, (90f + difficulty * 18f) * if (right) 1f else -1f, color)
            nextTarget = 2.2f - difficulty * 0.1f
        }
        targets.forEach { it.x += it.speed * dt }
        targets.removeAll { it.x < -100f || it.x > 1100f }
        val it = blobs.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.vy += g * dt
            b.x += b.vx * dt; b.y += b.vy * dt
            val t = targets.firstOrNull { dist(it.x, it.y, b.x, b.y) < targetR + 24f }
            if (t != null) {
                if (t.color == b.color) { hit(t.x, t.y); targets.remove(t) } else miss(b.x, b.y)
                it.remove()
                continue
            }
            if (b.y > 1500f || b.x < -50f || b.x > 1050f) { miss(b.x.coerceIn(0f, 1000f), 1450f); it.remove() }
        }
    }

    override fun detail(): String = "$good matches · $bad misses"

    companion object {
        /** Colours: 0 red, 1 yellow, 2 blue, 3 orange, 4 green, 5 purple. */
        val PRIMARY_MIX = intArrayOf(0, 1, 2)

        fun mix(a: Int, b: Int): Int = when {
            a == b -> a
            setOf(a, b) == setOf(0, 1) -> 3
            setOf(a, b) == setOf(1, 2) -> 4
            else -> 5
        }
    }
}
