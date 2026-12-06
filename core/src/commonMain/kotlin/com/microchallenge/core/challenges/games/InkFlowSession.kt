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
 * Ink Flow: drops fall from a sliding spout. The player draws ink lines for them to roll
 * along into a cup at the bottom. Lines fade after a few seconds and only so much ink can
 * be on the page at once, so the player keeps redrawing. The cup moves after every catch.
 *
 * Drops are circles under gravity that collide with every ink segment (push out, lose most
 * of the normal speed, keep the tangential speed), so they bounce, roll and slide.
 */
class InkFlowSession(
    difficulty: Int,
    private val random: Random,
    clock: Clock,
) : Batch09Sim(difficulty, clock) {

    override val type: ChallengeType get() = ChallengeType.INK_FLOW

    class Drop(var x: Float, var y: Float, var vx: Float = 0f, var vy: Float = 0f) {
        /** Seconds since the drop last touched ink, for the screen's trail. */
        var airTime: Float = 0f
    }

    /** One drawn line: flat x,y pairs, and the tick it was started on. */
    class Stroke(bornTick: Int) {
        /** Tick the stroke was finished on; its fade timer runs from here. */
        var bornTick: Int = bornTick
            internal set
        val points = ArrayList<Float>()
        var length = 0f
        val pointCount: Int get() = points.size / 2
    }

    val drops = ArrayList<Drop>()
    val strokes = ArrayList<Stroke>()
    private var drawing: Stroke? = null

    /** Spout x (it slides along the top) and the cup's centre x and its target. */
    var spoutX: Float = 500f
        private set
    var cupX: Float = 500f
        private set
    private var cupTarget = 500f

    val cupHalfWidth: Float = (118f - this.difficulty * 4f).coerceAtLeast(80f)
    val inkBudget: Float = (1700f - this.difficulty * 60f).coerceAtLeast(1000f)
    val strokeLifeTicks: Int = ticksOf((3.6f - this.difficulty * 0.15f).coerceAtLeast(2.1f))
    private val dropEvery: Int = ticksOf((1.7f - this.difficulty * 0.08f).coerceAtLeast(0.85f))
    private val spoutPeriod = (9f - this.difficulty * 0.3f).coerceAtLeast(5.5f)
    private val spoutPhase = random.nextFloat() * 2f * PI.toFloat()

    var caught = 0
        private set
    var missed = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    var linesDrawn = 0
        private set

    /** Ink currently on the page (live strokes), in world units. */
    val inkUsed: Float get() = strokes.sumOf { it.length.toDouble() }.toFloat()

    private var nextDropTick = ticksOf(1.0f)

    init {
        cupX = pickCupX()
        cupTarget = cupX
    }

    /**
     * The cup always sits off to one side, clear of everything the spout passes over, so no
     * drop falls in without riding the ink.
     */
    private fun pickCupX(): Float {
        val lo = cupHalfWidth + 24f
        val hi = SPOUT_CENTER - SPOUT_SWING - cupHalfWidth - DROP_R - 12f
        val x = lo + random.nextFloat() * (hi - lo).coerceAtLeast(0f)
        return if (random.nextBoolean()) x else worldW - x
    }

    /** Fraction of its life a stroke has left, 1 fresh to 0 gone. */
    fun lifeLeft(stroke: Stroke): Float =
        if (stroke === drawing) 1f else (1f - (ticks - stroke.bornTick).toFloat() / strokeLifeTicks).coerceIn(0f, 1f)

    fun startStroke(x: Float, y: Float) {
        if (!acceptInput()) return
        val s = Stroke(ticks)
        s.points += x.coerceIn(0f, worldW)
        s.points += y.coerceIn(0f, worldH)
        strokes += s
        drawing = s
        linesDrawn++
    }

    fun extendStroke(x: Float, y: Float) {
        val s = drawing ?: return
        if (!acceptInput()) return
        val cx = x.coerceIn(0f, worldW)
        val cy = y.coerceIn(0f, worldH)
        val lx = s.points[s.points.size - 2]
        val ly = s.points[s.points.size - 1]
        val d = dist(cx, cy, lx, ly)
        if (d < MIN_POINT_GAP) return
        // Out of ink: the oldest finished strokes give theirs back first.
        while (inkUsed + d > inkBudget) {
            val oldest = strokes.firstOrNull { it !== s } ?: return
            strokes.remove(oldest)
            emit(FX_FADE, oldest.points[0], oldest.points[1])
        }
        s.points += cx
        s.points += cy
        s.length += d
    }

    fun endStroke() {
        val s = drawing ?: return
        advance()
        drawing = null
        // A tap with no drag leaves nothing useful.
        if (s.pointCount < 2) strokes.remove(s)
        else s.bornTick = ticks // The fade timer starts when the stroke is finished.
    }

    override fun tick(dt: Float) {
        val t = simSeconds
        spoutX = SPOUT_CENTER + SPOUT_SWING * sin(t * 2f * PI.toFloat() / spoutPeriod + spoutPhase)
        cupX += (cupTarget - cupX) * (1f - kotlin.math.exp(-2.4f * dt))

        strokes.removeAll { it !== drawing && ticks - it.bornTick >= strokeLifeTicks }

        if (ticks >= nextDropTick) {
            drops += Drop(spoutX, SPOUT_Y + 20f, (random.nextFloat() - 0.5f) * 40f, 60f)
            nextDropTick = ticks + dropEvery + random.nextInt(ticksOf(0.35f) + 1)
        }

        val it = drops.iterator()
        while (it.hasNext()) {
            val d = it.next()
            d.vy += GRAVITY * dt
            d.vx *= 0.999f
            val speed = sqrt(d.vx * d.vx + d.vy * d.vy)
            if (speed > MAX_SPEED) {
                d.vx *= MAX_SPEED / speed
                d.vy *= MAX_SPEED / speed
            }
            d.x += d.vx * dt
            d.y += d.vy * dt
            d.airTime += dt
            for (s in strokes) collideStroke(d, s)
            collideCup(d)
            // Side walls.
            if (d.x < DROP_R) { d.x = DROP_R; d.vx = abs(d.vx) * 0.5f }
            if (d.x > worldW - DROP_R) { d.x = worldW - DROP_R; d.vx = -abs(d.vx) * 0.5f }

            if (d.y > CUP_TOP + 30f && abs(d.x - cupX) < cupHalfWidth - DROP_R * 0.5f && d.y < CUP_BOTTOM) {
                caught++
                combo++
                if (combo > bestCombo) bestCombo = combo
                emit(FX_CATCH, d.x, CUP_TOP + 30f, combo.toFloat())
                it.remove()
                if (caught % 2 == 0) cupTarget = pickCupX()
            } else if (d.y > worldH + 40f) {
                missed++
                combo = 0
                emit(FX_SPLASH, d.x, worldH)
                it.remove()
            }
        }
    }

    private fun collideStroke(d: Drop, s: Stroke) {
        val p = s.points
        var i = 0
        while (i + 3 < p.size) {
            collideSegment(d, p[i], p[i + 1], p[i + 2], p[i + 3], 0.15f, 0.996f)
            i += 2
        }
    }

    private fun collideCup(d: Drop) {
        val l = cupX - cupHalfWidth
        val r = cupX + cupHalfWidth
        collideSegment(d, l, CUP_TOP, l + 14f, CUP_BOTTOM, 0.35f, 0.98f)
        collideSegment(d, r, CUP_TOP, r - 14f, CUP_BOTTOM, 0.35f, 0.98f)
    }

    /** Pushes the drop out of a segment and removes most of its speed into it. */
    private fun collideSegment(d: Drop, ax: Float, ay: Float, bx: Float, by: Float, bounce: Float, slide: Float) {
        val t = segmentT(d.x, d.y, ax, ay, bx, by)
        val cx = ax + (bx - ax) * t
        val cy = ay + (by - ay) * t
        var nx = d.x - cx
        var ny = d.y - cy
        val dd = sqrt(nx * nx + ny * ny)
        val reach = DROP_R + INK_HALF_WIDTH
        if (dd >= reach) return
        if (dd < 1e-3f) { nx = 0f; ny = -1f } else { nx /= dd; ny /= dd }
        d.x = cx + nx * reach
        d.y = cy + ny * reach
        val vn = d.vx * nx + d.vy * ny
        if (vn < 0f) {
            d.vx -= (1f + bounce) * vn * nx
            d.vy -= (1f + bounce) * vn * ny
            d.vx *= slide
            d.vy *= slide
        }
        d.airTime = 0f
    }

    override fun result(durationMs: Long): ChallengeResult {
        val total = caught + missed
        val acc = if (total == 0) 0.0 else caught.toDouble() / total
        val volume = (caught * 1.0 / (14 + difficulty)).coerceAtMost(1.0)
        return scored(
            points = caught * 62.0 + bestCombo * 12.0 - missed * 8.0,
            performance = 0.6 * acc + 0.4 * volume,
            correct = caught,
            mistakes = missed,
            durationMs = durationMs,
            detail = if (total == 0) "No drops reached the bottom" else "$caught in the cup · best run $bestCombo",
        )
    }

    companion object {
        const val FX_CATCH = 1
        const val FX_SPLASH = 2
        const val FX_FADE = 3

        const val DROP_R = 17f
        const val INK_HALF_WIDTH = 7f
        const val SPOUT_Y = 70f
        const val SPOUT_CENTER = 500f
        const val SPOUT_SWING = 170f
        const val CUP_TOP = 1300f
        const val CUP_BOTTOM = 1440f
        const val GRAVITY = 1250f
        const val MAX_SPEED = 1500f
        const val MIN_POINT_GAP = 14f
    }
}
