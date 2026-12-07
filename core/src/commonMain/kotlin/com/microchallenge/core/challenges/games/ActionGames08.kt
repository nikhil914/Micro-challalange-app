package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.games.Batch09Sim.Companion.dist
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Batch 08: ten motion games on the batch 09 fixed-step base ([Batch09Sim], 60 Hz, world
// 1000 x 1500 units, y down). Games that scroll keep absolute world coordinates and expose a
// camera offset (camX / camY) that the screen subtracts.

/** Shared counters and scoring for the batch 08 games. */
abstract class Action08Sim(difficulty: Int, protected val random: Random, clock: Clock) : Batch09Sim(difficulty, clock) {
    var good: Int = 0
        protected set
    var bad: Int = 0
        protected set

    /** Points for one good event, before pacing. */
    protected open val pointsPerGood: Double = 30.0
    protected open val pointsPerBad: Double = 12.0
    /** Good events per 10 s for a full-performance run. */
    protected open val targetGood: Double = 2.0

    protected fun hit(x: Float, y: Float) { good++; emit(FX_GOOD, x, y) }
    protected fun miss(x: Float, y: Float) { bad++; emit(FX_BAD, x, y) }

    protected open fun detail(): String = "$good scored · $bad missed"

    override fun result(durationMs: Long): ChallengeResult {
        val pace = 10_000.0 / type.durationMs
        val perf = good * pace / targetGood * (good.toDouble() / (good + bad).coerceAtLeast(1)).let { 0.5 + it / 2 }
        return scored(good * pointsPerGood - bad * pointsPerBad, perf, good, bad, durationMs, detail())
    }

    companion object {
        const val FX_GOOD = 1
        const val FX_BAD = 2
        const val FX_PULSE = 3
    }
}

/** A planet of Orbit Hop: absolute world position, radius, spin in rad/s and the current spin angle. */
class A8Planet(val x: Float, val y: Float, val r: Float, val spin: Float) {
    var angle: Float = 0f
        internal set
}

/** Orbit Hop: tap to leap off your spinning planet along its surface normal and land on the next one up. */
class OrbitHopSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ORBIT_HOP
    override val pointsPerGood: Double = 34.0
    override val targetGood: Double = 1.6

    val planets: MutableList<A8Planet> = mutableListOf()
    /** Planet the ship stands on, or -1 while flying. */
    var on: Int = 0
        private set
    /** Ship angle on its planet (relative to the planet's spin). */
    private var seat = -PI.toFloat() / 2
    var shipX: Float = 0f
        private set
    var shipY: Float = 0f
        private set
    var shipVx: Float = 0f
        private set
    var shipVy: Float = 0f
        private set
    private var flight = 0f
    private var from = 0
    var camY: Float = 0f
        private set
    private val launch = 900f + difficulty * 20f

    init {
        planets += A8Planet(500f, 1200f, 90f, 1.2f)
        while (planets.size < 6) addPlanet()
        placeShip()
        camY = 0f
    }

    private fun addPlanet() {
        val last = planets.last()
        val r = 62f + random.nextFloat() * 30f - difficulty * 1.5f
        val x = (last.x + (if (random.nextBoolean()) 1 else -1) * (180f + random.nextFloat() * 220f)).coerceIn(140f, 860f)
        val spin = (1.1f + random.nextFloat() * 0.8f + difficulty * 0.12f) * if (random.nextBoolean()) 1f else -1f
        planets += A8Planet(x, last.y - 330f - random.nextFloat() * 90f - difficulty * 6f, r, spin)
    }

    /** Ship position angle on the current planet. */
    fun shipAngle(): Float = if (on < 0) atan2(shipVy, shipVx) else planets[on].angle + seat

    private fun placeShip() {
        val p = planets[on]
        val a = p.angle + seat
        shipX = p.x + cos(a) * (p.r + 14f)
        shipY = p.y + sin(a) * (p.r + 14f)
    }

    fun tap() {
        if (!acceptInput() || on < 0) return
        val a = planets[on].angle + seat
        shipVx = cos(a) * launch
        shipVy = sin(a) * launch
        from = on
        on = -1
        flight = 0f
    }

    override fun tick(dt: Float) {
        for (p in planets) p.angle += p.spin * dt
        if (on >= 0) {
            placeShip()
        } else {
            flight += dt
            // Soft pull of every planet nearby.
            for (p in planets) {
                val dx = p.x - shipX
                val dy = p.y - shipY
                val d2 = dx * dx + dy * dy + 9000f
                val pull = 2.6e7f * p.r / 80f / d2
                val d = sqrt(d2)
                shipVx += dx / d * pull * dt
                shipVy += dy / d * pull * dt
            }
            shipX += shipVx * dt
            shipY += shipVy * dt
            for ((i, p) in planets.withIndex()) {
                if (dist(shipX, shipY, p.x, p.y) <= p.r + 14f) {
                    if (i == from && flight < 0.25f) continue
                    on = i
                    seat = atan2(shipY - p.y, shipX - p.x) - p.angle
                    if (i != from) {
                        if (p.y < planets[from].y) hit(shipX, shipY)
                        while (planets.size < i + 6) addPlanet()
                    }
                    placeShip()
                    return
                }
            }
            val lost = flight > 2.4f || shipX < -150f || shipX > 1150f || shipY > camY + 1700f || shipY < camY - 400f
            if (lost) {
                miss(shipX.coerceIn(0f, 1000f), shipY)
                on = from
                seat = -PI.toFloat() / 2 - planets[from].angle
                placeShip()
            }
        }
        // Camera eases so the current (or last) planet sits low on screen.
        val anchor = planets[if (on >= 0) on else from]
        camY += ((anchor.y - 1150f) - camY) * (1f - kotlin.math.exp(-3f * dt))
    }

    override fun detail(): String = "$good hops · $bad lost in space"
}

/** A gravity well (or stardust when [dust]) of Comet Weave, absolute world coordinates. */
class A8Spot(val x: Float, val y: Float, val dust: Boolean) {
    var taken: Boolean = false
        internal set
}

/** Comet Weave: the comet flies up; hold to be pulled toward the nearest well, let go to fly straight. Grab stardust, dodge the wells' cores. */
class CometWeaveSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.COMET_WEAVE
    override val pointsPerGood: Double = 14.0
    override val pointsPerBad: Double = 20.0
    override val targetGood: Double = 5.0

    var x: Float = 500f
        private set
    var y: Float = 1200f
        private set
    var vx: Float = 0f
        private set
    var holding: Boolean = false
        private set
    val spots: MutableList<A8Spot> = mutableListOf()
    val trail: ArrayDeque<Pair<Float, Float>> = ArrayDeque()
    val camY: Float get() = y - 1150f
    private val climb = 320f + difficulty * 22f
    private var nextRow = 900f
    private var stun = 0f

    /** The well the comet is pulled to while holding, or null. */
    var target: A8Spot? = null
        private set

    init { fill() }

    private fun fill() {
        while (nextRow > y - 1700f) {
            val wx = 150f + random.nextFloat() * 700f
            spots += A8Spot(wx, nextRow, false)
            repeat(3) {
                val a = random.nextFloat() * 2f * PI.toFloat()
                val r = 150f + random.nextFloat() * 90f
                spots += A8Spot((wx + cos(a) * r).coerceIn(40f, 960f), nextRow + sin(a) * r, true)
            }
            nextRow -= 430f - difficulty * 10f + random.nextFloat() * 120f
        }
        spots.removeAll { it.y > y + 500f }
    }

    fun press() { if (acceptInput()) holding = true }
    fun release() { advance(); holding = false }

    override fun tick(dt: Float) {
        y -= climb * dt
        target = if (holding) spots.filter { !it.dust }.minByOrNull { dist(x, y, it.x, it.y) } else null
        target?.let { w ->
            val dx = w.x - x
            val dy = w.y - y
            val d = dist(x, y, w.x, w.y).coerceAtLeast(40f)
            vx += dx / d * 2600f * dt
            // Bending also slows or speeds the climb a little toward the well.
            y += dy / d * 120f * dt
        }
        vx *= 1f - 0.9f * dt
        x += vx * dt
        if (x < 20f) { x = 20f; vx = abs(vx) * 0.6f }
        if (x > 980f) { x = 980f; vx = -abs(vx) * 0.6f }
        if (stun > 0f) stun -= dt
        for (s in spots) {
            if (s.taken) continue
            val d = dist(x, y, s.x, s.y)
            if (s.dust && d < 46f) { s.taken = true; hit(s.x, s.y) }
            if (!s.dust && d < 42f && stun <= 0f) {
                miss(x, y); stun = 0.8f
                vx = if (x < s.x) -700f else 700f
            }
        }
        trail.addLast(x to y)
        if (trail.size > 26) trail.removeFirst()
        fill()
    }

    override fun detail(): String = "$good stardust · $bad crashes"
}

/** A boat of Pendulum Drop. */
class A8Boat(var x: Float, val speed: Float, val width: Float)

/** Pendulum Drop: cargo swings from a crane; tap to let go and land it on a passing boat. */
class PendulumDropSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PENDULUM_DROP
    override val pointsPerGood: Double = 32.0
    override val targetGood: Double = 1.6

    val pivotX = 500f
    val pivotY = 140f
    val length = 430f
    var theta: Float = 0.9f
        private set
    private var omega = 0f
    /** Cargo in free fall (null while hanging or waiting). */
    var fallX: Float = 0f
        private set
    var fallY: Float = 0f
        private set
    var falling: Boolean = false
        private set
    private var fvx = 0f
    private var fvy = 0f
    private var wait = 0f
    val boats: MutableList<A8Boat> = mutableListOf()
    val waterY = 1340f
    private var nextBoat = 0f
    private val g = 1800f

    val hanging: Boolean get() = !falling && wait <= 0f
    val cargoX: Float get() = if (falling) fallX else pivotX + sin(theta) * length
    val cargoY: Float get() = if (falling) fallY else pivotY + cos(theta) * length

    /** Where (x) and after how many seconds cargo let go now would hit the water line. */
    fun preview(): Pair<Float, Float> {
        val vx = cos(theta) * omega * length
        val vy = -sin(theta) * omega * length
        val drop = waterY - 20f - cargoY
        val t = (-vy + sqrt(vy * vy + 2f * g * drop)) / g
        return (cargoX + vx * t) to t
    }

    fun tap() {
        if (!acceptInput() || !hanging) return
        fallX = cargoX; fallY = cargoY
        falling = true
        fvx = cos(theta) * omega * length
        fvy = -sin(theta) * omega * length
    }

    override fun tick(dt: Float) {
        // Undamped pendulum, gently pumped to keep its swing.
        omega += -(g / length) * sin(theta) * dt
        val energy = 0.5f * omega * omega * length - g * cos(theta)
        val goal = -g * cos(0.85f + difficulty * 0.02f)
        omega *= 1f + (goal - energy).coerceIn(-200f, 200f) * 0.00002f
        theta += omega * dt
        if (falling) {
            fvy += g * dt
            fallX += fvx * dt
            fallY += fvy * dt
            if (fallY >= waterY - 20f) {
                val boat = boats.firstOrNull { abs(it.x - fallX) <= it.width / 2 }
                if (boat != null) hit(fallX, waterY - 20f) else miss(fallX, waterY)
                falling = false
                wait = 0.5f
            }
        } else if (wait > 0f) wait -= dt
        nextBoat -= dt
        if (nextBoat <= 0f) {
            val right = random.nextBoolean()
            val speed = (110f + difficulty * 22f + random.nextFloat() * 80f) * if (right) 1f else -1f
            boats += A8Boat(if (right) -120f else 1120f, speed, 190f - difficulty * 6f)
            nextBoat = 2.2f - difficulty * 0.08f + random.nextFloat() * 1.2f
        }
        boats.forEach { it.x += it.speed * dt }
        boats.removeAll { it.x < -200f || it.x > 1200f }
    }

    override fun detail(): String = "$good landed · $bad splashed"
}

/** A ball of Keep Up. */
class A8Ball(var x: Float, var y: Float, var vx: Float, var vy: Float) {
    /** Seconds until a dropped ball comes back. */
    var away: Float = 0f
        internal set
}

/** Keep Up: tap balls to bounce them back up. More balls join over time. */
class KeepUpSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.KEEP_UP
    override val pointsPerGood: Double = 8.0
    override val pointsPerBad: Double = 30.0
    override val targetGood: Double = 6.0

    val radius = 70f
    val balls: MutableList<A8Ball> = mutableListOf()
    private val gravity = 700f + difficulty * 55f
    private val most = (2 + difficulty / 3).coerceAtMost(4)
    private var nextBall = 0f

    fun tap(x: Float, y: Float) {
        if (!acceptInput()) return
        val b = balls.filter { it.away <= 0f }.minByOrNull { dist(x, y, it.x, it.y) } ?: return
        if (dist(x, y, b.x, b.y) > radius * 1.7f) return
        b.vy = -(1050f + difficulty * 25f)
        b.vx = ((b.x - x) * 6f + (random.nextFloat() - 0.5f) * 200f).coerceIn(-420f, 420f)
        hit(b.x, b.y)
    }

    override fun tick(dt: Float) {
        nextBall -= dt
        if (nextBall <= 0f && balls.size < most) {
            balls += A8Ball(200f + random.nextFloat() * 600f, 200f, (random.nextFloat() - 0.5f) * 200f, 0f)
            nextBall = 12f - difficulty * 0.4f
        }
        for (b in balls) {
            if (b.away > 0f) {
                b.away -= dt
                if (b.away <= 0f) { b.x = 200f + random.nextFloat() * 600f; b.y = 160f; b.vx = 0f; b.vy = 0f }
                continue
            }
            b.vy += gravity * dt
            b.x += b.vx * dt
            b.y += b.vy * dt
            if (b.x < radius) { b.x = radius; b.vx = abs(b.vx) }
            if (b.x > 1000f - radius) { b.x = 1000f - radius; b.vx = -abs(b.vx) }
            if (b.y < radius) { b.y = radius; b.vy = abs(b.vy) * 0.5f }
            if (b.y > 1500f - radius) { miss(b.x, 1500f - radius); b.away = 1.2f }
        }
    }

    override fun detail(): String = "$good bounces · $bad drops"
}

/** A leaf on Ripple Pond. */
class A8Leaf(var x: Float, var y: Float, var vx: Float, var vy: Float, val tint: Int)

/** An expanding ripple ring. */
class A8Ripple(val x: Float, val y: Float) {
    var r: Float = 0f
        internal set
}

/** Ripple Pond: tap the water to send ripples that push leaves onto the lily pads. */
class RipplePondSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.RIPPLE_POND
    override val pointsPerGood: Double = 30.0
    override val targetGood: Double = 1.6

    val pads: List<Pair<Float, Float>> = listOf(250f to 380f, 760f to 700f, 330f to 1120f)
    val padR = 95f - difficulty * 3f
    val leaves: MutableList<A8Leaf> = mutableListOf()
    val ripples: MutableList<A8Ripple> = mutableListOf()
    val maxRipple = 460f

    init { repeat(2 + difficulty / 4) { leaves += newLeaf() } }

    private fun newLeaf(): A8Leaf {
        while (true) {
            val x = 120f + random.nextFloat() * 760f
            val y = 150f + random.nextFloat() * 1200f
            if (pads.all { dist(x, y, it.first, it.second) > padR + 150f }) {
                val a = random.nextFloat() * 2f * PI.toFloat()
                val s = 25f + difficulty * 6f
                return A8Leaf(x, y, cos(a) * s, sin(a) * s, random.nextInt(3))
            }
        }
    }

    fun tap(x: Float, y: Float) {
        if (!acceptInput()) return
        if (ripples.size < 4) ripples += A8Ripple(x, y)
    }

    override fun tick(dt: Float) {
        for (rp in ripples) {
            val before = rp.r
            rp.r += 520f * dt
            for (l in leaves) {
                val d = dist(l.x, l.y, rp.x, rp.y)
                if (d in before..rp.r && d > 1f) {
                    val push = 260f * (1f - rp.r / maxRipple).coerceAtLeast(0f) + 40f
                    l.vx += (l.x - rp.x) / d * push
                    l.vy += (l.y - rp.y) / d * push
                }
            }
        }
        ripples.removeAll { it.r >= maxRipple }
        val drift = 25f + difficulty * 6f
        for ((i, l) in leaves.withIndex()) {
            // Water drag back toward a slow drift.
            val sp = sqrt(l.vx * l.vx + l.vy * l.vy)
            if (sp > drift) { val k = 1f - 1.3f * dt; l.vx *= k; l.vy *= k }
            l.x += l.vx * dt
            l.y += l.vy * dt
            val pad = pads.firstOrNull { dist(l.x, l.y, it.first, it.second) < padR * 0.75f }
            if (pad != null) { hit(pad.first, pad.second); leaves[i] = newLeaf(); continue }
            if (l.x < -20f || l.x > 1020f || l.y < -20f || l.y > 1520f) { miss(l.x.coerceIn(0f, 1000f), l.y.coerceIn(0f, 1500f)); leaves[i] = newLeaf() }
        }
    }

    override fun detail(): String = "$good leaves landed · $bad drifted off"
}

/** A gate of Magnet Run: a wall across the course at absolute [y] with a gap centred at [gapX]. */
class A8Gate(val y: Float, val gapX: Float, val gapW: Float) {
    var done: Boolean = false
        internal set
}

/** Magnet Run: the steel ball climbs the course; tap to flip the centre magnet between pull and push and steer it through the gaps. */
class MagnetRunSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.MAGNET_RUN
    override val pointsPerGood: Double = 22.0
    override val pointsPerBad: Double = 16.0
    override val targetGood: Double = 2.4

    var x: Float = 500f
        private set
    var y: Float = 1200f
        private set
    private var vx = 0f
    /** True = pull toward the centre line, false = push away from it. */
    var pull: Boolean = true
        private set
    val gates: MutableList<A8Gate> = mutableListOf()
    val camY: Float get() = y - 1150f
    private val speed = 330f + difficulty * 24f
    private var nextGate = 800f

    init { fill() }

    private fun fill() {
        while (nextGate > y - 1700f) {
            val gapW = 230f - difficulty * 8f
            val gx = when (random.nextInt(3)) { 0 -> 500f; 1 -> 40f + gapW / 2; else -> 960f - gapW / 2 }
            gates += A8Gate(nextGate, gx, gapW)
            nextGate -= 520f - difficulty * 15f
        }
        gates.removeAll { it.y > y + 400f }
    }

    fun flip() { if (acceptInput()) pull = !pull }

    override fun tick(dt: Float) {
        val off = x - 500f
        val force = if (pull) -off * 7f else (if (abs(off) < 1f) 1f else off.sign) * (900f + abs(off) * 2f)
        vx += force * dt
        vx *= 1f - 2.8f * dt
        x += vx * dt
        // Side rails keep the ball inside the course.
        if (x < RAIL) { x = RAIL; vx = abs(vx) * 0.4f }
        if (x > 1000f - RAIL) { x = 1000f - RAIL; vx = -abs(vx) * 0.4f }
        val oldY = y
        y -= speed * dt
        for (g in gates) {
            if (g.done || g.y > oldY || g.y < y) continue
            g.done = true
            if (abs(x - g.gapX) <= g.gapW / 2 - 18f) hit(x, g.y) else miss(x, g.y)
        }
        fill()
    }

    override fun detail(): String = "$good gates · $bad hits"

    companion object { const val RAIL = 90f }
}

/** Thermal Glide: hold to rise, let go to dive. Collect feathers, keep off the ground and away from storm clouds. */
class ThermalGlideSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.THERMAL_GLIDE
    override val pointsPerGood: Double = 16.0
    override val pointsPerBad: Double = 20.0
    override val targetGood: Double = 4.0

    /** Distance flown (world x of the glider); the glider is drawn at a fixed screen x. */
    var x: Float = 0f
        private set
    var y: Float = 700f
        private set
    var vy: Float = 0f
        private set
    var holding: Boolean = false
        private set
    /** Feathers (dust = true) and storm clouds (dust = false), absolute coordinates. */
    val things: MutableList<A8Spot> = mutableListOf()
    val camX: Float get() = x - 280f
    private val speed = 360f + difficulty * 25f
    private var next = 600f
    private var stun = 0f

    fun press() { if (acceptInput()) holding = true }
    fun release() { advance(); holding = false }

    override fun tick(dt: Float) {
        vy += (if (holding) -1500f else 1000f) * dt
        vy = vy.coerceIn(-650f, 750f)
        y += vy * dt
        x += speed * dt
        if (y < 60f) { y = 60f; vy = 0f }
        if (stun > 0f) stun -= dt
        if (y > 1420f) { y = 1420f; vy = -800f; if (stun <= 0f) { miss(x, y); stun = 0.6f } }
        while (next < x + 1200f) {
            val storm = difficulty >= 3 && random.nextInt(4) == 0
            things += A8Spot(next, 200f + random.nextFloat() * 1050f, !storm)
            next += 260f - difficulty * 6f + random.nextFloat() * 160f
        }
        for (t in things) {
            if (t.taken) continue
            val d = dist(x, y, t.x, t.y)
            if (t.dust && d < 60f) { t.taken = true; hit(t.x, t.y) }
            if (!t.dust && d < 95f && stun <= 0f) { t.taken = true; miss(x, y); stun = 0.6f }
        }
        things.removeAll { it.x < x - 600f }
    }

    override fun detail(): String = "$good feathers · $bad bumps"
}

/** Spin Lock: rings spin; tap as the outer unlocked ring's notch passes the pin at the top. */
class SpinLockSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SPIN_LOCK
    override val pointsPerGood: Double = 18.0
    override val pointsPerBad: Double = 14.0
    override val targetGood: Double = 3.0

    val ringCount = if (difficulty >= 5) 4 else 3
    /** Notch angle of each ring, outer ring first (radians, 0 = right, pin at -PI/2). */
    val angles: FloatArray = FloatArray(ringCount)
    val speeds: FloatArray = FloatArray(ringCount)
    val locked: BooleanArray = BooleanArray(ringCount)
    var opened: Int = 0
        private set
    /** Seconds the open lock is shown before the next one. */
    var openFor: Float = 0f
        private set
    val tolerance: Float = 0.30f - difficulty * 0.014f

    init { newLock() }

    private fun newLock() {
        for (i in 0 until ringCount) {
            angles[i] = random.nextFloat() * 2f * PI.toFloat()
            speeds[i] = (1.3f + i * 0.35f + difficulty * 0.16f + opened * 0.1f + random.nextFloat() * 0.5f) * if ((i + random.nextInt(2)) % 2 == 0) 1f else -1f
            locked[i] = false
        }
    }

    /** Index of the ring to lock next, or -1 when open. */
    val active: Int get() = locked.indexOfFirst { !it }

    /** Signed angle from ring [i]'s notch to the pin, -PI..PI. */
    fun offPin(i: Int): Float {
        var d = (angles[i] + PI.toFloat() / 2) % (2f * PI.toFloat())
        if (d > PI) d -= 2f * PI.toFloat()
        if (d < -PI) d += 2f * PI.toFloat()
        return d
    }

    fun tap() {
        if (!acceptInput() || openFor > 0f) return
        val i = active
        if (i < 0) return
        if (abs(offPin(i)) <= tolerance) {
            locked[i] = true
            angles[i] = -PI.toFloat() / 2
            hit(500f, 750f - 300f + i * 70f)
            if (active < 0) { opened++; openFor = 0.9f; emit(FX_PULSE, 500f, 750f) }
        } else {
            miss(500f, 450f)
            // A miss shakes the last locked ring loose.
            val last = locked.indexOfLast { it }
            if (last >= 0 && difficulty >= 4) locked[last] = false
        }
    }

    override fun tick(dt: Float) {
        if (openFor > 0f) {
            openFor -= dt
            if (openFor <= 0f) newLock()
            return
        }
        for (i in 0 until ringCount) if (!locked[i]) angles[i] = (angles[i] + speeds[i] * dt) % (2f * PI.toFloat())
    }

    override fun result(durationMs: Long): ChallengeResult {
        good += opened * 2
        return super.result(durationMs)
    }

    override fun detail(): String = "$opened locks open · $bad slips"
}

/** An orb of Spark Chain; [burst] counts up from 0 once it has gone off. */
class A8Orb(var x: Float, var y: Float, var vx: Float, var vy: Float) {
    var burst: Float = -1f
        internal set
}

/** Spark Chain: one tap per field sets off a spark; orbs it touches go off too. Pick the moment for the longest chain. */
class SparkChainSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SPARK_CHAIN
    override val pointsPerGood: Double = 4.0
    override val pointsPerBad: Double = 10.0
    override val targetGood: Double = 9.0

    val orbs: MutableList<A8Orb> = mutableListOf()
    val orbR = 30f
    val blastR = 125f - difficulty * 3f
    val blastTime = 0.55f
    /** The player's spark: position and age, null before the tap. */
    var spark: A8Orb? = null
        private set
    var fields: Int = 0
        private set
    var best: Int = 0
        private set
    /** Orbs set off in this field so far. */
    var chain: Int = 0
        private set
    private var settle = 0f

    init { newField() }

    private fun newField() {
        orbs.clear()
        val n = 16 + difficulty
        repeat(n) {
            val a = random.nextFloat() * 2f * PI.toFloat()
            val s = 60f + random.nextFloat() * 60f + difficulty * 8f
            orbs += A8Orb(80f + random.nextFloat() * 840f, 120f + random.nextFloat() * 1260f, cos(a) * s, sin(a) * s)
        }
        spark = null
        chain = 0
        settle = 0f
        fields++
    }

    fun tap(x: Float, y: Float) {
        if (!acceptInput() || spark != null) return
        spark = A8Orb(x, y, 0f, 0f).also { it.burst = 0f }
    }

    private fun radiusOf(o: A8Orb): Float = blastR * (o.burst / blastTime).coerceIn(0f, 1f)

    override fun tick(dt: Float) {
        for (o in orbs) {
            if (o.burst >= 0f) { o.burst += dt; continue }
            o.x += o.vx * dt; o.y += o.vy * dt
            if (o.x < orbR || o.x > 1000f - orbR) o.vx = -o.vx
            if (o.y < orbR || o.y > 1500f - orbR) o.vy = -o.vy
        }
        val s = spark ?: return
        s.burst += dt
        val live = orbs.filter { it.burst in 0f..blastTime } + listOfNotNull(s.takeIf { it.burst <= blastTime })
        for (o in orbs) {
            if (o.burst >= 0f) continue
            if (live.any { dist(o.x, o.y, it.x, it.y) <= radiusOf(it) + orbR }) {
                o.burst = 0f
                chain++
                hit(o.x, o.y)
            }
        }
        if (live.isEmpty()) {
            settle += dt
            if (settle > 0.6f) {
                if (chain < 3) miss(500f, 750f)
                best = maxOf(best, chain)
                newField()
            }
        }
    }

    override fun detail(): String = "$good orbs in $fields fields · best chain $best"
}

/** Rope Swing: tap to grab the nearest anchor ahead and swing; tap again to let go and fly. */
class RopeSwingSession(difficulty: Int, random: Random, clock: Clock) : Action08Sim(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ROPE_SWING
    override val pointsPerGood: Double = 30.0
    override val targetGood: Double = 1.3

    /** Anchors along the course, absolute x and y. */
    val anchors: MutableList<Pair<Float, Float>> = mutableListOf()
    var x: Float = 0f
        private set
    var y: Float = 0f
        private set
    var vx: Float = 0f
        private set
    var vy: Float = 0f
        private set
    /** Anchor held, -1 while flying. */
    var holding: Int = 0
        private set
    private var rope = 0f
    private var best = 0
    private var lastHeld = 0
    val reach = 520f - difficulty * 10f
    val camX: Float get() = x - 350f
    private val g = 1300f

    init {
        anchors += 300f to 300f
        while (anchors.size < 8) addAnchor()
        x = 300f - 250f; y = 300f + 200f
        rope = dist(x, y, 300f, 300f)
    }

    private fun addAnchor() {
        val (lx, _) = anchors.last()
        anchors += (lx + 380f + random.nextFloat() * 160f + difficulty * 12f) to (220f + random.nextFloat() * 200f)
    }

    fun tap() {
        if (!acceptInput()) return
        if (holding >= 0) { holding = -1; return }
        val i = anchors.indices.filter { anchors[it].first > x - 80f }.minByOrNull { dist(x, y, anchors[it].first, anchors[it].second) } ?: return
        val (ax, ay) = anchors[i]
        val d = dist(x, y, ax, ay)
        if (d > reach) return
        holding = i
        rope = d.coerceAtLeast(120f)
    }

    override fun tick(dt: Float) {
        vy += g * dt
        x += vx * dt
        y += vy * dt
        if (holding >= 0) {
            val (ax, ay) = anchors[holding]
            // The rope winds in to a comfortable length, which also adds swing.
            if (rope > ROPE) rope = (rope - 380f * dt).coerceAtLeast(ROPE)
            val dx = x - ax
            val dy = y - ay
            val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
            if (d > rope) {
                // Keep the rope taut: project position and remove outward speed.
                val nx = dx / d
                val ny = dy / d
                x = ax + nx * rope; y = ay + ny * rope
                val out = vx * nx + vy * ny
                if (out > 0f) { vx -= out * nx; vy -= out * ny }
            }
            // A little pump at the bottom of the swing keeps it lively.
            if (abs(dx) < 60f && dy > 0f && abs(vx) < 1100f) vx += 1600f * dt * (if (vx >= 0f) 1f else -1f)
            if (holding > best) { best = holding; hit(ax, ay) }
            lastHeld = holding
            while (anchors.size < holding + 8) addAnchor()
        }
        if (y > 1500f) {
            miss(x, 1450f)
            val (ax, ay) = anchors[lastHeld]
            x = ax - 200f; y = ay + 220f; vx = 0f; vy = 0f
            holding = lastHeld
            rope = dist(x, y, ax, ay)
        }
    }

    override fun detail(): String = "$good anchors · $bad falls"

    companion object { const val ROPE = 300f }
}
