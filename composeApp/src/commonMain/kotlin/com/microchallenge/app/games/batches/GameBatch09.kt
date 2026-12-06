package com.microchallenge.app.games.batches

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import com.microchallenge.app.games.FireflyJarScreen
import com.microchallenge.app.games.FishSchoolScreen
import com.microchallenge.app.games.FlipRunnerScreen
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.HoopTossScreen
import com.microchallenge.app.games.InkFlowScreen
import com.microchallenge.app.games.LanternDriftScreen
import com.microchallenge.app.games.LighthouseScreen
import com.microchallenge.app.games.MarbleTrackScreen
import com.microchallenge.app.games.ShapeShifterScreen
import com.microchallenge.app.games.SnowballScreen
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.games.Batch09Fx
import com.microchallenge.core.challenges.games.FireflyJarSession
import com.microchallenge.core.challenges.games.FishSchoolSession
import com.microchallenge.core.challenges.games.FlipRunnerSession
import com.microchallenge.core.challenges.games.HoopTossSession
import com.microchallenge.core.challenges.games.InkFlowSession
import com.microchallenge.core.challenges.games.LanternDriftSession
import com.microchallenge.core.challenges.games.LighthouseSession
import com.microchallenge.core.challenges.games.MarbleTrackSession
import com.microchallenge.core.challenges.games.ShapeShifterSession
import com.microchallenge.core.challenges.games.SnowballSession
import com.microchallenge.core.model.ChallengeType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Menu tiles for the games added in batch 09 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch09Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.INK_FLOW to GameGlyph.Art(GameArt.ICON_DROP),
    ChallengeType.MARBLE_TRACK to GameGlyph.Label("@"),
    ChallengeType.LANTERN_DRIFT to GameGlyph.Art(GameArt.ICON_MOON),
    ChallengeType.FISH_SCHOOL to GameGlyph.Label("><>"),
    ChallengeType.SHAPE_SHIFTER to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.LIGHTHOUSE to GameGlyph.Art(GameArt.ICON_BOLT),
    ChallengeType.FIREFLY_JAR to GameGlyph.Art(GameArt.ICON_STAR),
    ChallengeType.FLIP_RUNNER to GameGlyph.Label("^v"),
    ChallengeType.SNOWBALL to GameGlyph.Label("*"),
    ChallengeType.HOOP_TOSS to GameGlyph.Label("+2"),
)

/**
 * Draws [session] when it is one of batch 09's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch09Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is InkFlowSession -> { InkFlowScreen(session, elapsedMs, onInput); true }
    is MarbleTrackSession -> { MarbleTrackScreen(session, elapsedMs, onInput); true }
    is LanternDriftSession -> { LanternDriftScreen(session, elapsedMs, onInput); true }
    is FishSchoolSession -> { FishSchoolScreen(session, elapsedMs, onInput); true }
    is ShapeShifterSession -> { ShapeShifterScreen(session, elapsedMs, onInput); true }
    is LighthouseSession -> { LighthouseScreen(session, elapsedMs, onInput); true }
    is FireflyJarSession -> { FireflyJarScreen(session, elapsedMs, onInput); true }
    is FlipRunnerSession -> { FlipRunnerScreen(session, elapsedMs, onInput); true }
    is SnowballSession -> { SnowballScreen(session, elapsedMs, onInput); true }
    is HoopTossSession -> { HoopTossScreen(session, elapsedMs, onInput); true }
    else -> false
}

// ---- Shared drawing helpers for the batch 09 motion games ----

/**
 * Maps a game's world box onto the canvas: uniform scale, centred. World units in, pixels out.
 */
internal class B9View(val scale: Float, val ox: Float, val oy: Float) {
    fun x(wx: Float) = ox + wx * scale
    fun y(wy: Float) = oy + wy * scale
    fun p(wx: Float, wy: Float) = Offset(ox + wx * scale, oy + wy * scale)
    fun s(len: Float) = len * scale
    fun worldX(px: Float) = (px - ox) / scale
    fun worldY(py: Float) = (py - oy) / scale

    companion object {
        fun fit(w: Float, h: Float, worldW: Float, worldH: Float): B9View {
            val scale = min(w / worldW, h / worldH).coerceAtLeast(0.01f)
            return B9View(scale, (w - worldW * scale) / 2f, (h - worldH * scale) / 2f)
        }
    }
}

/** A particle in world units. */
internal class B9Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val maxLife: Float,
    val color: Color,
    val size: Float,
    val gravity: Float,
    val drag: Float,
) {
    var life = 0f
}

/**
 * Per-run effect state for a batch 09 screen: frame timing, particles, and which of the
 * session's events have been turned into effects. Plain mutable state; the host
 * recomposes every frame anyway.
 */
internal class B9Effects(seed: Int = 9) {
    val particles = ArrayList<B9Particle>(512)
    val rng = Random(seed)
    private var lastFrameMs = -1L
    private var seen = 0

    /** Seconds since the last frame, capped so a hitch never makes things jump. */
    fun frame(elapsedMs: Long): Float {
        val dt = if (lastFrameMs < 0) 0f else (elapsedMs - lastFrameMs).coerceIn(0L, 50L) / 1000f
        lastFrameMs = elapsedMs
        return dt
    }

    /** Events from [all] not handled yet. */
    fun take(all: List<Batch09Fx>): List<Batch09Fx> {
        if (seen >= all.size) return emptyList()
        val fresh = all.subList(seen, all.size).toList()
        seen = all.size
        return fresh
    }

    fun burst(
        x: Float,
        y: Float,
        count: Int,
        colors: List<Color>,
        speedMin: Float = 80f,
        speedMax: Float = 420f,
        life: Float = 0.7f,
        size: Float = 9f,
        gravity: Float = 500f,
        upBias: Float = 0f,
        drag: Float = 1.2f,
    ) {
        repeat(count) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val v = speedMin + rng.nextFloat() * (speedMax - speedMin)
            add(
                x, y, cos(a) * v, sin(a) * v - upBias,
                life * (0.6f + rng.nextFloat() * 0.6f), colors[rng.nextInt(colors.size)],
                size * (0.5f + rng.nextFloat()), gravity, drag,
            )
        }
    }

    fun add(x: Float, y: Float, vx: Float, vy: Float, life: Float, color: Color, size: Float, gravity: Float = 0f, drag: Float = 0f) {
        if (particles.size < MAX_PARTICLES) particles += B9Particle(x, y, vx, vy, life, color, size, gravity, drag)
    }

    /** Moves and draws every particle (additive glow), dropping dead ones. */
    fun draw(scope: DrawScope, view: B9View, dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += dt
            if (p.life >= p.maxLife) {
                it.remove()
                continue
            }
            val damp = 1f - (p.drag * dt).coerceAtMost(0.9f)
            p.vx *= damp
            p.vy = p.vy * damp + p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            val k = 1f - p.life / p.maxLife
            scope.drawCircle(
                p.color.copy(alpha = p.color.alpha * k),
                radius = view.s(p.size) * (0.35f + 0.65f * k),
                center = view.p(p.x, p.y),
                blendMode = BlendMode.Plus,
            )
        }
    }

    companion object {
        const val MAX_PARTICLES = 700
    }
}

/** Score line above a batch 09 game: two short stats in light text, read out politely. */
@Composable
internal fun B9Hud(left: String, right: String, description: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(left, color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(right, color = Palette.TextDim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Hint line under a batch 09 game, in light text. */
@Composable
internal fun B9Hint(text: String) {
    Text(
        text,
        color = Palette.TextDim,
        fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 6.dp, end = 6.dp),
    )
}

/** Smooth 0..1 pulse. */
internal fun b9Pulse(t: Float, speed: Float = 1f): Float = (sin(t * speed) + 1f) / 2f
