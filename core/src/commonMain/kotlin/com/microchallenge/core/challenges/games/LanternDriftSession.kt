package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Lantern Drift: paper lanterns rise from the bottom of the night. Branches reach in from
 * both sides and slide down as the view climbs. Swipe anywhere to blow a gust of wind in
 * the swipe's direction; lanterns near the swipe are pushed, more the closer they are. A
 * lantern that touches a branch burns out; one that reaches the top is saved.
 */
class LanternDriftSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.LANTERN_DRIFT

    class Lantern(var x: Float, var y: Float, val phase: Float) {
        var vx = 0f
        var vy = 0f
    }

    /** A branch: a thick line from the wall at [rootX] out to its tip, sliding down. */
    class Branch(val rootX: Float, var rootY: Float, val tipX: Float, var tipY: Float, val seed: Int)

    val lanterns = ArrayList<Lantern>()
    val branches = ArrayList<Branch>()

    var saved = 0
        private set
    var burned = 0
        private set
    var gusts = 0
        private set

    /** How fast the scenery slides down (the view rising), world units per second. */
    val scroll: Float get() = (70f + difficulty * 7f) * (1f + 0.35f * progress)

    private val rise = 165f + this.difficulty * 8f
    private val spawnEvery = ticksOf((1.9f - this.difficulty * 0.08f).coerceAtLeast(1.05f))
    private var nextSpawn = ticksOf(0.4f)
    private var nextBranchY = 0f
    private var branchSeed = 0
    private var lastSide = random.nextInt(2)

    init {
        // Fill the sky above the start with branches, leaving the bottom third clear.
        var y = 950f
        while (y > -260f) {
            addBranch(y)
            y -= branchGap()
        }
        nextBranchY = y
    }

    private fun branchGap(): Float = (330f - difficulty * 10f) + random.nextFloat() * 120f

    private fun addBranch(y: Float) {
        // Mostly alternate sides so a path always exists.
        val side = if (random.nextFloat() < 0.75f) 1 - lastSide else lastSide
        lastSide = side
        val reach = 300f + random.nextFloat() * (170f + difficulty * 18f)
        val rootX = if (side == 0) -20f else worldW + 20f
        val tipX = if (side == 0) reach else worldW - reach
        val droop = -60f + random.nextFloat() * 140f
        branches += Branch(rootX, y, tipX, y + droop, branchSeed++)
    }

    /**
     * A gust from a swipe through ([x],[y]) with swipe vector ([dx],[dy]) in world units.
     * Returns how many lanterns it moved.
     */
    fun gust(x: Float, y: Float, dx: Float, dy: Float): Int {
        if (!acceptInput()) return 0
        val len = sqrt(dx * dx + dy * dy)
        if (len < 8f) return 0
        gusts++
        val ux = dx / len
        val uy = dy / len
        val power = (len * 4f).coerceIn(250f, 950f)
        emit(FX_GUST, x, y, ux, uy)
        var moved = 0
        for (l in lanterns) {
            val d = dist(l.x, l.y, x, y)
            if (d > GUST_RADIUS) continue
            val k = 1f - d / GUST_RADIUS
            l.vx += ux * power * k
            // Wind can lift a lantern but only slows its rise a little.
            l.vy += uy * power * k * if (uy > 0f) 0.35f else 0.6f
            moved++
        }
        return moved
    }

    override fun tick(dt: Float) {
        val s = scroll * dt
        for (b in branches) {
            b.rootY += s
            b.tipY += s
        }
        branches.removeAll { it.rootY > worldH + 200f && it.tipY > worldH + 200f }
        nextBranchY += s
        while (nextBranchY > -260f) {
            addBranch(nextBranchY)
            nextBranchY -= branchGap()
        }

        if (ticks >= nextSpawn) {
            lanterns += Lantern(220f + random.nextFloat() * 560f, worldH + 60f, random.nextFloat() * 6.28f)
            nextSpawn = ticks + spawnEvery + random.nextInt(ticksOf(0.6f) + 1)
        }

        val drag = exp(-1.25f * dt)
        val it = lanterns.iterator()
        while (it.hasNext()) {
            val l = it.next()
            // Buoyancy pulls toward a steady rise; a gentle sway keeps them alive.
            l.vy += (-rise - l.vy) * (1f - exp(-1.6f * dt))
            l.vx += sin(simSeconds * 1.3f + l.phase) * 22f * dt
            l.vx *= drag
            l.x += l.vx * dt
            l.y += l.vy * dt
            if (l.x < LANTERN_R) { l.x = LANTERN_R; l.vx = abs(l.vx) * 0.4f }
            if (l.x > worldW - LANTERN_R) { l.x = worldW - LANTERN_R; l.vx = -abs(l.vx) * 0.4f }

            val hit = branches.any { b ->
                segmentDist(l.x, l.y, b.rootX, b.rootY, b.tipX, b.tipY) < LANTERN_R + BRANCH_R
            }
            if (hit) {
                burned++
                emit(FX_BURN, l.x, l.y)
                it.remove()
            } else if (l.y < -LANTERN_R) {
                saved++
                emit(FX_SAVED, l.x, 0f, saved.toFloat())
                it.remove()
            }
        }
    }

    override fun result(durationMs: Long): ChallengeResult {
        val total = saved + burned
        val rate = if (total == 0) 0.0 else saved.toDouble() / total
        return scored(
            points = saved * 70.0 - burned * 18.0,
            performance = rate,
            correct = saved,
            mistakes = burned,
            durationMs = durationMs,
            detail = if (total == 0) "No lanterns made it up yet" else "$saved saved · $burned burned",
        )
    }

    companion object {
        const val LANTERN_R = 30f
        const val BRANCH_R = 16f
        const val GUST_RADIUS = 340f

        const val FX_GUST = 1
        const val FX_BURN = 2
        const val FX_SAVED = 3
    }
}
