package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.games.batches.B9Effects
import com.microchallenge.app.games.batches.B9Hint
import com.microchallenge.app.games.batches.B9Hud
import com.microchallenge.app.games.batches.B9View
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.core.challenges.games.Action10Sim
import com.microchallenge.core.challenges.games.BalanceBeamSession
import com.microchallenge.core.challenges.games.BubbleRiseSession
import com.microchallenge.core.challenges.games.ColorMixShotSession
import com.microchallenge.core.challenges.games.EchoBatSession
import com.microchallenge.core.challenges.games.EclipseSession
import com.microchallenge.core.challenges.games.KiteFlyerSession
import com.microchallenge.core.challenges.games.ParticleSortSession
import com.microchallenge.core.challenges.games.PlanetSlingSession
import com.microchallenge.core.challenges.games.SoftLandingSession
import com.microchallenge.core.challenges.games.WaveRiderSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val a10Good = listOf(Color(0xFFFFE27A), Color.White, Color(0xFF7CF5C8))
private val a10Bad = listOf(Color(0xFFFF6B6B), Color(0xFFFFB4A8))
private val a10Space = listOf(Color(0xFF0B0A24), Color(0xFF1D1450))

/** Paint colours of Color Mix Shot: red, yellow, blue, orange, green, purple. */
private val a10Paint = listOf(Color(0xFFE5484D), Color(0xFFFFD23F), Color(0xFF3D7BFF), Color(0xFFFF9F43), Color(0xFF3DDC84), Color(0xFFA066FF))

/**
 * Shared frame of the batch 10 motion games: advances the session, turns its events into
 * particles and feedback, and draws the world with [draw]. Touch callbacks get world
 * coordinates: [onDown] when a finger lands, [onMove] while it drags, [onUp] when it lifts.
 */
@Composable
private fun A10Stage(
    session: Action10Sim,
    elapsedMs: Long,
    left: String,
    right: String,
    hint: String,
    description: String,
    sky: List<Color>,
    onDown: (Float, Float) -> Unit,
    onMove: (Float, Float) -> Unit = { _, _ -> },
    onUp: () -> Unit = {},
    draw: DrawScope.(B9View, Float) -> Unit,
) {
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(10) }
    val down by rememberUpdatedState(onDown)
    val move by rememberUpdatedState(onMove)
    val up by rememberUpdatedState(onUp)
    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        Action10Sim.FX_GOOD -> fx.burst(e.x, e.y, 18, a10Good, 80f, 380f, 0.7f, 9f, 200f, 120f)
        else -> fx.burst(e.x, e.y, 12, a10Bad, 40f, 240f, 0.6f, 8f, 300f)
    }
    SideEffect {
        for (e in events) if (e.kind == Action10Sim.FX_GOOD) feedback.correct() else feedback.wrong()
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(left, right, description)
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = hint }
                .pointerInput(session) {
                    awaitEachGesture {
                        val first = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        down(v.worldX(first.position.x), v.worldY(first.position.y))
                        var id = first.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == id } ?: break
                            if (!change.pressed) break
                            move(v.worldX(change.position.x), v.worldY(change.position.y))
                            id = change.id
                        }
                        up()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (elapsedMs < 0) return@Canvas
                drawRect(Brush.verticalGradient(sky))
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                draw(v, session.simSeconds)
                fx.draw(this, v, dt)
            }
        }
        B9Hint(hint)
    }
}

private fun DrawScope.a10Stars(v: B9View, shift: Float, t: Float) {
    for (i in 0 until 40) {
        val sx = ((i * 7919 + 13) % 1000).toFloat()
        val sy = (((i * 4271 + 7) % 1500) - shift * 0.3f).mod(1500f)
        drawCircle(Color.White.copy(alpha = 0.25f + 0.35f * ((sin(t * 1.3f + i) + 1f) / 2f)), v.s(2f + (i % 3)), v.p(sx, sy))
    }
}

@Composable
fun BalanceBeamScreen(session: BalanceBeamSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} held", "${session.bad} tips", "Tap where to drop the next weight. Keep the beam near level.",
        "${session.good} weights held, ${session.bad} tips, next weight ${session.next}", listOf(Color(0xFF1C2541), Color(0xFF3A506B)),
        onDown = { x, _ -> session.drop(x); onInput() }) { v, _ ->
        val pivot = v.p(session.pivotX, session.pivotY)
        val tri = Path().apply { moveTo(pivot.x, pivot.y); lineTo(pivot.x - v.s(70f), pivot.y + v.s(160f)); lineTo(pivot.x + v.s(70f), pivot.y + v.s(160f)); close() }
        drawPath(tri, Color(0xFF5BC0BE))
        val danger = kotlin.math.abs(session.angle) / session.limit
        val deg = session.angle * 180f / PI.toFloat()
        rotate(deg, pivot) {
            drawRoundRect(Color(0xFFE8E1D0).copy(alpha = 1f), Offset(pivot.x - v.s(session.half), pivot.y - v.s(18f)), Size(v.s(session.half * 2), v.s(18f)), CornerRadius(v.s(6f)))
            drawRoundRect(Color(0xFFFF6B6B).copy(alpha = (danger - 0.5f).coerceIn(0f, 0.5f)), Offset(pivot.x - v.s(session.half), pivot.y - v.s(18f)), Size(v.s(session.half * 2), v.s(18f)), CornerRadius(v.s(6f)))
            for (it in session.items) {
                val s = 36f + it.weight * 14f
                val x = pivot.x + v.s(it.pos * session.half)
                val y = pivot.y - v.s(18f + s + it.drop)
                val fade = if (it.age > session.stay - 2f) 1f - (it.age - (session.stay - 2f)) / 2f else 1f
                drawRoundRect(listOf(Color(0xFFFFD23F), Color(0xFFFF9F43), Color(0xFFE5484D))[it.weight - 1].copy(alpha = fade.coerceIn(0.2f, 1f)),
                    Offset(x - v.s(s / 2), y), Size(v.s(s), v.s(s)), CornerRadius(v.s(8f)))
            }
        }
        // The weight waiting to drop.
        val s = 36f + session.next * 14f
        drawRoundRect(listOf(Color(0xFFFFD23F), Color(0xFFFF9F43), Color(0xFFE5484D))[session.next - 1], v.p(500f - s / 2, 120f), Size(v.s(s), v.s(s)), CornerRadius(v.s(8f)))
    }
}

@Composable
fun PlanetSlingScreen(session: PlanetSlingSession, elapsedMs: Long, onInput: () -> Unit) {
    val aim = remember(session) { mutableStateOf<Pair<Float, Float>?>(null) }
    A10Stage(session, elapsedMs, "${session.good} targets", "shot ${session.tries + if (session.flying) 0 else 1}", "Drag to aim, lift to launch. Gravity bends the path.",
        "${session.good} targets reached", a10Space,
        onDown = { x, y -> aim.value = x to y },
        onMove = { x, y -> aim.value = x to y },
        onUp = { aim.value?.let { (x, y) -> session.aim(x, y); onInput() }; aim.value = null }) { v, t ->
        a10Stars(v, 0f, t)
        val ring = v.p(session.targetX, session.targetY)
        drawCircle(Color(0xFF7CF5C8).copy(alpha = 0.2f + 0.1f * sin(t * 4f)), v.s(session.targetR), ring)
        drawCircle(Color(0xFF7CF5C8), v.s(session.targetR), ring, style = Stroke(v.s(5f)))
        for ((x, y, r) in session.planets) {
            drawCircle(Color(0xFF7C5CFF).copy(alpha = 0.12f), v.s(r * 2.6f), v.p(x, y))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF9F43), Color(0xFFB0462A)), v.p(x, y), v.s(r)), v.s(r), v.p(x, y))
        }
        aim.value?.let { (x, y) ->
            if (!session.flying) {
                // A short guide at low levels, just the direction at high levels.
                val secs = if (session.difficulty <= 4) 0.8f else 0.3f
                for ((px, py) in session.preview(x, y, secs)) drawCircle(Color.White.copy(alpha = 0.6f), v.s(5f), v.p(px, py))
            }
        }
        session.trail.forEachIndexed { i, (x, y) -> drawCircle(Color(0xFFFFE27A).copy(alpha = i / 90f), v.s(4f), v.p(x, y)) }
        drawCircle(Color.White, v.s(14f), v.p(session.px, session.py))
        drawRect(Color(0xFF4A4560), v.p(session.launchX - 50f, session.launchY + 20f), Size(v.s(100f), v.s(30f)))
    }
}

@Composable
fun BubbleRiseScreen(session: BubbleRiseSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} gaps", "${session.bad} pops", "Tap beside the bubble to puff it the other way.",
        "${session.good} gaps passed, ${session.bad} pops", listOf(Color(0xFF0E3B5C), Color(0xFF1B6CA8)), onDown = { x, _ -> session.puff(x); onInput() }) { v, t ->
        val cam = session.camY
        for (r in session.rows) {
            val y = r.y - cam
            val l = r.gapX - r.gapW / 2
            val rr = r.gapX + r.gapW / 2
            var x = 0f
            while (x < 1000f) {
                if (x + 50f <= l || x >= rr) {
                    val p = Path().apply { moveTo(v.x(x), v.y(y + 25f)); lineTo(v.x(x + 25f), v.y(y - 30f)); lineTo(v.x(x + 50f), v.y(y + 25f)); close() }
                    drawPath(p, if (r.done) Color(0xFF7A8AA0) else Color(0xFFCFD6E6))
                }
                x += 50f
            }
        }
        val c = v.p(session.x, session.y - cam)
        if (session.popped > 0f) {
            drawCircle(Color.White.copy(alpha = session.popped), v.s(session.radius * (1.6f - session.popped)), c, style = Stroke(v.s(3f)))
        } else {
            drawCircle(Color(0xFF9FE7FF).copy(alpha = 0.35f), v.s(session.radius), c)
            drawCircle(Color.White.copy(alpha = 0.8f), v.s(session.radius), c, style = Stroke(v.s(3f)))
            drawCircle(Color.White.copy(alpha = 0.7f), v.s(10f), c - Offset(v.s(14f), v.s(14f)))
        }
        for (k in 0 until 8) drawCircle(Color.White.copy(alpha = 0.15f), v.s(5f), v.p((k * 137f + 40f) % 1000f, (1500f - (t * 90f + k * 190f) % 1500f)))
    }
}

@Composable
fun KiteFlyerScreen(session: KiteFlyerSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} s high", "${session.bad} crashes", "Hold to pull the line, let go to ease off. Watch the strain in gusts.",
        "${session.good} seconds high, ${session.bad} crashes, strain ${(session.strain * 100).toInt()} percent", listOf(Color(0xFF4DA3FF), Color(0xFFBFE3FF)),
        onDown = { _, _ -> session.press(); onInput() }, onUp = { session.release() }) { v, t ->
        val zoneY = (1f - session.highZone) * 1200f + 100f
        drawRect(Color.White.copy(alpha = 0.12f), v.p(0f, 0f), Size(v.s(1000f), v.s(zoneY)))
        for (k in 0 until 4) {
            val cx = ((k * 300f + t * 60f * session.wind * 2f) % 1300f) - 150f
            drawCircle(Color.White.copy(alpha = 0.7f), v.s(50f), v.p(cx, 180f + k * 120f))
            drawCircle(Color.White.copy(alpha = 0.7f), v.s(40f), v.p(cx + 50f, 190f + k * 120f))
        }
        drawRect(Color(0xFF3DDC84), v.p(0f, 1400f), Size(v.s(1000f), v.s(100f)))
        val hand = v.p(500f, 1380f)
        if (session.down <= 0f) {
            val kx = 500f + sin(t * 1.3f) * 160f * session.wind
            val ky = (1f - session.height) * 1200f + 100f
            val kite = v.p(kx, ky)
            val strainColor = if (session.strain > 0.75f) Color(0xFFFF6B6B) else Color(0xFF2B2440)
            drawLine(strainColor, hand, kite, v.s(2f + session.strain * 4f))
            rotate(sin(t * 2f) * 12f, kite) {
                val p = Path().apply { moveTo(kite.x, kite.y - v.s(60f)); lineTo(kite.x + v.s(42f), kite.y); lineTo(kite.x, kite.y + v.s(70f)); lineTo(kite.x - v.s(42f), kite.y); close() }
                drawPath(p, Color(0xFFE5484D))
                drawLine(Color.White, kite - Offset(0f, v.s(60f)), kite + Offset(0f, v.s(70f)), v.s(3f))
            }
        }
        // Strain gauge.
        drawRoundRect(Color.Black.copy(alpha = 0.25f), v.p(60f, 1430f), Size(v.s(880f), v.s(30f)), CornerRadius(v.s(15f)))
        drawRoundRect(if (session.strain > 0.75f) Color(0xFFFF6B6B) else Color(0xFFFFD23F), v.p(60f, 1430f), Size(v.s(880f * session.strain.coerceIn(0f, 1f)), v.s(30f)), CornerRadius(v.s(15f)))
    }
}

@Composable
fun ParticleSortScreen(session: ParticleSortSession, elapsedMs: Long, onInput: () -> Unit) {
    val sand = listOf(Color(0xFFE5484D), Color(0xFFFFD23F), Color(0xFF3D7BFF))
    A10Stage(session, elapsedMs, "${session.good} sorted", "${session.bad} spilled", "Tap left or right of the chute to move it. Match each colour to its jar.",
        "${session.good} grains sorted, ${session.bad} spilled", listOf(Color(0xFF241E3A), Color(0xFF3A2F5B)), onDown = { x, _ -> session.tap(x); onInput() }) { v, _ ->
        drawRect(Color(0xFF4A4560), v.p(440f, 0f), Size(v.s(120f), v.s(70f)))
        val cx = session.laneX(session.chute)
        drawLine(Color(0xFFCFD6E6), v.p(500f, session.chuteY - 120f), v.p(cx, session.chuteY + 40f), v.s(16f), StrokeCap.Round)
        for (i in 0 until session.jars) {
            val x = session.laneX(i)
            val w = 1000f / session.jars - 60f
            drawRoundRect(sand[session.jarColors[i]].copy(alpha = 0.35f), v.p(x - w / 2, session.jarY), Size(v.s(w), v.s(180f)), CornerRadius(v.s(20f)))
            drawRoundRect(sand[session.jarColors[i]], v.p(x - w / 2, session.jarY), Size(v.s(w), v.s(180f)), CornerRadius(v.s(20f)), style = Stroke(v.s(6f)))
        }
        for (g in session.grains) drawCircle(sand[g.color], v.s(9f), v.p(g.x, g.y))
    }
}

@Composable
fun EclipseScreen(session: EclipseSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} eclipses", "${session.bad} off", "Tap when all three moons line up on one side of the sun.",
        "${session.good} eclipses caught, ${session.bad} off", a10Space, onDown = { _, _ -> session.tap(); onInput() }) { v, t ->
        a10Stars(v, 0f, t)
        val c = v.p(500f, 750f)
        val close = (1f - session.spread() / (session.tolerance * 3f)).coerceIn(0f, 1f)
        drawCircle(Color(0xFFFFD23F).copy(alpha = 0.15f + 0.25f * close), v.s(130f), c)
        drawCircle(Color(0xFFFFB020), v.s(80f), c)
        val moons = listOf(Color(0xFFCFD6E6), Color(0xFF9FE7FF), Color(0xFFFFB4A8))
        for (i in 0..2) {
            drawCircle(Color.White.copy(alpha = 0.12f), v.s(session.radii[i]), c, style = Stroke(v.s(2f)))
            val a = session.angles[i]
            drawCircle(moons[i], v.s(28f - i * 3f), c + Offset(cos(a), sin(a)) * v.s(session.radii[i]))
        }
    }
}

@Composable
fun WaveRiderScreen(session: WaveRiderSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} jumps", "${session.bad} wipeouts", "Hold going downhill to gain speed, let go over the crest to fly.",
        "${session.good} clean jumps, ${session.bad} wipeouts", listOf(Color(0xFFFFB27A), Color(0xFF6C4BD8)),
        onDown = { _, _ -> session.press(); onInput() }, onUp = { session.release() }) { v, _ ->
        val cam = session.camX
        val sea = Path().apply {
            moveTo(v.x(0f), v.y(1500f))
            var x = 0f
            while (x <= 1000f) { lineTo(v.x(x), v.y(session.ground(cam + x))); x += 12f }
            lineTo(v.x(1000f), v.y(1500f)); close()
        }
        drawPath(sea, Brush.verticalGradient(listOf(Color(0xFF2EC5FF), Color(0xFF1B3A8C)), v.y(800f), v.y(1500f)))
        val me = v.p(session.x - cam, session.y - 26f)
        drawCircle(if (session.holding) Color(0xFF1B1530) else Color(0xFFFFE27A), v.s(26f), me)
        drawCircle(Color.White.copy(alpha = 0.6f), v.s(8f), me - Offset(v.s(8f), v.s(8f)))
    }
}

@Composable
fun EchoBatScreen(session: EchoBatSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} stretches", "${session.bad} bumps", "Drag up and down to fly. Each pulse shows the cave for a moment.",
        "${session.good} stretches flown, ${session.bad} bumps", listOf(Color(0xFF07060F), Color(0xFF141129)),
        onDown = { _, y -> session.steer(y); onInput() }, onMove = { _, y -> session.steer(y) }) { v, _ ->
        val cam = session.camX
        val vis = session.visibility
        val pulseR = session.sincePulse * 1400f
        if (session.sincePulse < 0.9f) drawCircle(Color(0xFF7CF5C8).copy(alpha = 0.4f * (1f - session.sincePulse / 0.9f)), v.s(pulseR), v.p(session.x - cam, session.y), style = Stroke(v.s(4f)))
        if (vis > 0f) {
            val top = Path().apply {
                moveTo(v.x(0f), v.y(0f)); var x = 0f
                while (x <= 1000f) { lineTo(v.x(x), v.y(session.ceiling(cam + x))); x += 14f }
                lineTo(v.x(1000f), v.y(0f)); close()
            }
            val bottom = Path().apply {
                moveTo(v.x(0f), v.y(1500f)); var x = 0f
                while (x <= 1000f) { lineTo(v.x(x), v.y(session.floor(cam + x))); x += 14f }
                lineTo(v.x(1000f), v.y(1500f)); close()
            }
            drawPath(top, Color(0xFF5B4E9E).copy(alpha = vis))
            drawPath(bottom, Color(0xFF5B4E9E).copy(alpha = vis))
        }
        val b = v.p(session.x - cam, session.y)
        val wing = sin(session.simSeconds * 18f) * v.s(18f)
        drawLine(Color(0xFFCFC6E6), b, b + Offset(-v.s(40f), -wing), v.s(8f), StrokeCap.Round)
        drawLine(Color(0xFFCFC6E6), b, b + Offset(v.s(40f), -wing), v.s(8f), StrokeCap.Round)
        drawCircle(Color(0xFFCFC6E6), v.s(16f), b)
    }
}

@Composable
fun SoftLandingScreen(session: SoftLandingSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} points", "${session.bad} crashes", "Hold to fire the engine. It steers toward your finger. Land slowly on the pad.",
        "${session.good} points, ${session.bad} crashes, fuel ${(session.fuel * 100).toInt()} percent", a10Space,
        onDown = { x, _ -> session.press(x); onInput() }, onMove = { x, _ -> session.move(x) }, onUp = { session.release() }) { v, t ->
        a10Stars(v, 0f, t)
        drawRect(Color(0xFF4A4560), v.p(0f, session.groundY + 30f), Size(v.s(1000f), v.s(1500f - session.groundY - 30f)))
        drawRoundRect(Color(0xFF3DDC84), v.p(session.padX - session.padW / 2, session.groundY + 18f), Size(v.s(session.padW), v.s(16f)), CornerRadius(v.s(6f)))
        val c = v.p(session.x, session.y)
        if (session.thrusting && session.fuel > 0f) {
            val flame = Path().apply { moveTo(c.x - v.s(14f), c.y + v.s(26f)); lineTo(c.x + v.s(14f), c.y + v.s(26f)); lineTo(c.x, c.y + v.s(70f + 15f * sin(t * 40f))); close() }
            drawPath(flame, Color(0xFFFF9F43))
        }
        val tooFast = session.vy > session.safeSpeed
        drawRoundRect(if (tooFast) Color(0xFFFF6B6B) else Color(0xFFE8E1D0), c - Offset(v.s(26f), v.s(30f)), Size(v.s(52f), v.s(56f)), CornerRadius(v.s(14f)))
        drawLine(Color(0xFFE8E1D0), c + Offset(-v.s(20f), v.s(24f)), c + Offset(-v.s(34f), v.s(36f)), v.s(4f))
        drawLine(Color(0xFFE8E1D0), c + Offset(v.s(20f), v.s(24f)), c + Offset(v.s(34f), v.s(36f)), v.s(4f))
        drawRoundRect(Color.Black.copy(alpha = 0.3f), v.p(40f, 40f), Size(v.s(240f), v.s(22f)), CornerRadius(v.s(11f)))
        drawRoundRect(Color(0xFFFFD23F), v.p(40f, 40f), Size(v.s(240f * session.fuel), v.s(22f)), CornerRadius(v.s(11f)))
    }
}

@Composable
fun ColorMixShotScreen(session: ColorMixShotSession, elapsedMs: Long, onInput: () -> Unit) {
    A10Stage(session, elapsedMs, "${session.good} matches", "${session.bad} misses", "Tap two paint pots, then tap where to fire. Red and blue make purple.",
        "${session.good} matches, ${session.bad} misses, ${session.loaded.size} colours loaded", listOf(Color(0xFF241E3A), Color(0xFF3A2F5B)),
        onDown = { x, y -> session.tap(x, y); onInput() }) { v, _ ->
        for (t in session.targets) {
            val c = v.p(t.x, t.y)
            drawCircle(Color.White, v.s(session.targetR), c)
            drawCircle(a10Paint[t.color], v.s(session.targetR * 0.78f), c)
        }
        for (b in session.blobs) drawCircle(a10Paint[b.color], v.s(24f), v.p(b.x, b.y))
        drawRoundRect(Color(0xFF4A4560), v.p(session.cannonX - 50f, session.cannonY - 20f), Size(v.s(100f), v.s(80f)), CornerRadius(v.s(16f)))
        session.loaded.forEachIndexed { i, p -> drawCircle(a10Paint[p], v.s(18f), v.p(session.cannonX - 22f + i * 44f, session.cannonY + 20f)) }
        if (session.loaded.size == 2) drawCircle(a10Paint[ColorMixShotSession.mix(session.loaded[0], session.loaded[1])], v.s(26f), v.p(session.cannonX, session.cannonY - 50f))
        for (i in 0..2) {
            drawCircle(a10Paint[i], v.s(60f), v.p(session.buttonX(i), session.buttonY))
            drawCircle(Color.White.copy(alpha = 0.5f), v.s(60f), v.p(session.buttonX(i), session.buttonY), style = Stroke(v.s(4f)))
        }
    }
}
