package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.microchallenge.core.challenges.games.Action08Sim
import com.microchallenge.core.challenges.games.CometWeaveSession
import com.microchallenge.core.challenges.games.KeepUpSession
import com.microchallenge.core.challenges.games.MagnetRunSession
import com.microchallenge.core.challenges.games.OrbitHopSession
import com.microchallenge.core.challenges.games.PendulumDropSession
import com.microchallenge.core.challenges.games.RipplePondSession
import com.microchallenge.core.challenges.games.RopeSwingSession
import com.microchallenge.core.challenges.games.SparkChainSession
import com.microchallenge.core.challenges.games.SpinLockSession
import com.microchallenge.core.challenges.games.ThermalGlideSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val a8Good = listOf(Color(0xFFFFE27A), Color.White, Color(0xFF7CF5C8))
private val a8Bad = listOf(Color(0xFFFF6B6B), Color(0xFFFFB4A8))
private val a8Space = listOf(Color(0xFF0B0A24), Color(0xFF1D1450))

/**
 * Shared frame of the batch 08 motion games: advances the session, turns its events into
 * particles and feedback, and draws the world with [draw] (world coordinates via the view).
 * [onDown] gets world coordinates; [onUp] fires when the finger lifts.
 */
@Composable
private fun A8Stage(
    session: Action08Sim,
    elapsedMs: Long,
    left: String,
    right: String,
    hint: String,
    description: String,
    sky: List<Color>,
    onDown: (Float, Float) -> Unit,
    onUp: () -> Unit = {},
    draw: DrawScope.(B9View, Float) -> Unit,
) {
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(8) }
    val down by rememberUpdatedState(onDown)
    val up by rememberUpdatedState(onUp)
    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        Action08Sim.FX_GOOD -> fx.burst(e.x, e.y, 18, a8Good, 80f, 380f, 0.7f, 9f, 200f, 120f)
        Action08Sim.FX_BAD -> fx.burst(e.x, e.y, 12, a8Bad, 40f, 240f, 0.6f, 8f, 300f)
        else -> fx.burst(e.x, e.y, 40, a8Good, 120f, 600f, 1f, 10f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            Action08Sim.FX_GOOD -> feedback.correct()
            Action08Sim.FX_BAD -> feedback.wrong()
            else -> feedback.combo(3)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(left, right, description)
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = hint }
                .pointerInput(session) {
                    awaitEachGesture {
                        val d = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        down(v.worldX(d.position.x), v.worldY(d.position.y))
                        waitForUpOrCancellation()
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

private fun DrawScope.a8Stars(v: B9View, shift: Float, t: Float, seed: Int = 1) {
    for (i in 0 until 40) {
        val sx = ((i * 7919 + seed * 31) % 1000).toFloat()
        val sy = (((i * 4271 + seed * 17) % 1500) - shift * 0.3f).mod(1500f)
        drawCircle(Color.White.copy(alpha = 0.25f + 0.35f * ((sin(t * 1.3f + i) + 1f) / 2f)), v.s(2f + (i % 3)), v.p(sx, sy))
    }
}

@Composable
fun OrbitHopScreen(session: OrbitHopSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} hops", "${session.bad} lost", "Tap to leap off your planet toward the next one up.",
        "${session.good} hops, ${session.bad} lost", a8Space, onDown = { _, _ -> session.tap(); onInput() }) { v, t ->
        val cam = session.camY
        a8Stars(v, cam, t)
        session.planets.forEachIndexed { i, p ->
            val c = v.p(p.x, p.y - cam)
            val hue = listOf(Color(0xFF7C5CFF), Color(0xFF2EC5FF), Color(0xFFFF7AB8), Color(0xFF55E39B))[i % 4]
            drawCircle(hue.copy(alpha = 0.18f), v.s(p.r * 1.5f), c)
            drawCircle(Brush.radialGradient(listOf(hue, hue.copy(alpha = 0.6f)), c, v.s(p.r)), v.s(p.r), c)
            // A stripe shows the spin.
            drawLine(Color.White.copy(alpha = 0.5f), c, c + Offset(cos(p.angle), sin(p.angle)) * v.s(p.r * 0.85f), v.s(6f), StrokeCap.Round)
        }
        val ship = v.p(session.shipX, session.shipY - cam)
        val a = session.shipAngle()
        if (session.on >= 0) drawLine(Color.White.copy(alpha = 0.25f), ship, ship + Offset(cos(a), sin(a)) * v.s(160f), v.s(4f), StrokeCap.Round)
        rotate(a * 180f / PI.toFloat() + 90f, ship) {
            val path = Path().apply {
                moveTo(ship.x, ship.y - v.s(22f)); lineTo(ship.x - v.s(14f), ship.y + v.s(16f)); lineTo(ship.x + v.s(14f), ship.y + v.s(16f)); close()
            }
            drawPath(path, Color(0xFFFFE27A))
        }
    }
}

@Composable
fun CometWeaveScreen(session: CometWeaveSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} stardust", "${session.bad} crashes", "Hold to bend toward the nearest well. Let go to fly straight.",
        "${session.good} stardust, ${session.bad} crashes", a8Space, onDown = { _, _ -> session.press(); onInput() }, onUp = { session.release() }) { v, t ->
        val cam = session.camY
        a8Stars(v, cam, t, 2)
        for (s in session.spots) {
            if (s.taken) continue
            val c = v.p(s.x, s.y - cam)
            if (s.dust) drawCircle(Color(0xFFFFE27A), v.s(12f + 4f * sin(t * 6f + s.x)), c)
            else {
                drawCircle(Color(0xFF7C5CFF).copy(alpha = 0.15f), v.s(170f), c)
                drawCircle(Color(0xFF7C5CFF).copy(alpha = 0.3f), v.s(90f), c)
                drawCircle(Color(0xFF120B2E), v.s(40f), c)
                drawCircle(Color(0xFFB8A6FF), v.s(40f), c, style = Stroke(v.s(4f)))
            }
        }
        session.target?.let { w -> drawLine(Color(0xFFB8A6FF).copy(alpha = 0.5f), v.p(session.x, session.y - cam), v.p(w.x, w.y - cam), v.s(3f)) }
        session.trail.forEachIndexed { i, (x, y) ->
            drawCircle(Color(0xFF7CF5C8).copy(alpha = i / session.trail.size.toFloat() * 0.6f), v.s(4f + i * 0.6f), v.p(x, y - cam))
        }
        drawCircle(Color.White, v.s(20f), v.p(session.x, session.y - cam))
    }
}

@Composable
fun PendulumDropScreen(session: PendulumDropSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} landed", "${session.bad} splashed", "Tap to let the cargo go. Land it on a boat.",
        "${session.good} landed, ${session.bad} splashed", listOf(Color(0xFF1B2A5C), Color(0xFF3F6FB5)), onDown = { _, _ -> session.tap(); onInput() }) { v, t ->
        val pivot = v.p(session.pivotX, session.pivotY)
        drawRect(Color(0xFF2B2F45), v.p(session.pivotX - 300f, session.pivotY - 30f), Size(v.s(600f), v.s(30f)))
        val cargo = v.p(session.cargoX, session.cargoY)
        if (session.hanging) drawLine(Color(0xFFCFD6E6), pivot, cargo, v.s(5f))
        if (session.hanging || session.falling) drawRoundRect(Color(0xFFFF9F43), cargo - Offset(v.s(34f), v.s(26f)), Size(v.s(68f), v.s(52f)), CornerRadius(v.s(8f)))
        drawRect(Color(0xFF1E5AA8), v.p(0f, session.waterY), Size(v.s(1000f), v.s(1500f - session.waterY)))
        for (k in 0 until 6) drawLine(Color.White.copy(alpha = 0.2f), v.p(k * 180f + 40f * sin(t + k), session.waterY + 30f + k * 18f), v.p(k * 180f + 90f + 40f * sin(t + k), session.waterY + 30f + k * 18f), v.s(3f))
        for (b in session.boats) {
            val hull = Path().apply {
                moveTo(v.x(b.x - b.width / 2), v.y(session.waterY - 30f)); lineTo(v.x(b.x + b.width / 2), v.y(session.waterY - 30f))
                lineTo(v.x(b.x + b.width / 2 - 30f), v.y(session.waterY + 10f)); lineTo(v.x(b.x - b.width / 2 + 30f), v.y(session.waterY + 10f)); close()
            }
            drawPath(hull, Color(0xFFE8E1D0))
        }
    }
}

@Composable
fun KeepUpScreen(session: KeepUpSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} bounces", "${session.bad} drops", "Tap a ball to bounce it back up.",
        "${session.good} bounces, ${session.bad} drops", listOf(Color(0xFF14213D), Color(0xFF2C3E78)), onDown = { x, y -> session.tap(x, y); onInput() }) { v, _ ->
        drawRect(Color(0xFFFF6B6B).copy(alpha = 0.35f), v.p(0f, 1490f), Size(v.s(1000f), v.s(10f)))
        val colors = listOf(Color(0xFFFFD23F), Color(0xFF4DA3FF), Color(0xFF3DDC84), Color(0xFFFF7AB8))
        session.balls.forEachIndexed { i, b ->
            if (b.away > 0f) return@forEachIndexed
            val c = v.p(b.x, b.y)
            drawCircle(Color.Black.copy(alpha = 0.25f), v.s(session.radius * (0.4f + b.y / 2500f)), v.p(b.x, 1490f))
            drawCircle(colors[i % 4], v.s(session.radius), c)
            drawCircle(Color.White.copy(alpha = 0.45f), v.s(session.radius * 0.3f), c - Offset(v.s(20f), v.s(20f)))
        }
    }
}

@Composable
fun RipplePondScreen(session: RipplePondSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} on pads", "${session.bad} drifted off", "Tap the water near a leaf. Ripples push it away from the tap.",
        "${session.good} leaves on pads, ${session.bad} drifted off", listOf(Color(0xFF0F3D3E), Color(0xFF14605E)), onDown = { x, y -> session.tap(x, y); onInput() }) { v, _ ->
        for ((x, y) in session.pads) {
            drawCircle(Color(0xFF3DDC84), v.s(session.padR), v.p(x, y))
            drawCircle(Color(0xFF2AA866), v.s(session.padR * 0.75f), v.p(x, y), style = Stroke(v.s(3f)))
        }
        for (r in session.ripples) {
            val k = 1f - r.r / session.maxRipple
            drawCircle(Color.White.copy(alpha = 0.5f * k), v.s(r.r), v.p(r.x, r.y), style = Stroke(v.s(5f)))
        }
        val tints = listOf(Color(0xFFFFB347), Color(0xFFE85D3A), Color(0xFFF2D06B))
        for (l in session.leaves) {
            val c = v.p(l.x, l.y)
            drawOval(tints[l.tint], c - Offset(v.s(34f), v.s(20f)), Size(v.s(68f), v.s(40f)))
            drawLine(Color(0xFF7A4A1E), c - Offset(v.s(26f), 0f), c + Offset(v.s(26f), 0f), v.s(3f))
        }
    }
}

@Composable
fun MagnetRunScreen(session: MagnetRunSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} gates", if (session.pull) "PULL" else "PUSH", "Tap to flip the magnet. Pull draws the ball to the middle, push sends it out.",
        "${session.good} gates, ${session.bad} hits, magnet ${if (session.pull) "pulling" else "pushing"}", listOf(Color(0xFF1A1A2E), Color(0xFF2E2350)),
        onDown = { _, _ -> session.flip(); onInput() }) { v, t ->
        val cam = session.camY
        val tint = if (session.pull) Color(0xFF4DA3FF) else Color(0xFFFF6B6B)
        // Field lines from the centre line.
        for (k in 0 until 6) {
            val off = ((t * 120f * (if (session.pull) -1 else 1)) + k * 80f).mod(480f)
            drawLine(tint.copy(alpha = 0.18f), v.p(500f - off, 0f), v.p(500f - off, 1500f), v.s(3f))
            drawLine(tint.copy(alpha = 0.18f), v.p(500f + off, 0f), v.p(500f + off, 1500f), v.s(3f))
        }
        drawLine(tint, v.p(500f, 0f), v.p(500f, 1500f), v.s(6f))
        val rail = MagnetRunSession.RAIL
        drawRect(Color(0xFF4A4560), v.p(0f, 0f), Size(v.s(rail - 40f), v.s(1500f)))
        drawRect(Color(0xFF4A4560), v.p(1040f - rail, 0f), Size(v.s(rail - 40f), v.s(1500f)))
        for (g in session.gates) {
            val y = g.y - cam
            val l = g.gapX - g.gapW / 2
            val r = g.gapX + g.gapW / 2
            val col = if (g.done) Color(0xFF6B6680) else Color(0xFFE8E1D0)
            drawRect(col, v.p(0f, y - 14f), Size(v.s(l), v.s(28f)))
            drawRect(col, v.p(r, y - 14f), Size(v.s(1000f - r), v.s(28f)))
        }
        val ball = v.p(session.x, session.y - cam)
        drawCircle(Color(0xFFB8C2D6), v.s(30f), ball)
        drawCircle(Color.White.copy(alpha = 0.6f), v.s(10f), ball - Offset(v.s(9f), v.s(9f)))
    }
}

@Composable
fun ThermalGlideScreen(session: ThermalGlideSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} feathers", "${session.bad} bumps", "Hold to rise, let go to dive. Avoid the ground and dark clouds.",
        "${session.good} feathers, ${session.bad} bumps", listOf(Color(0xFFFF9A62), Color(0xFF6C4BD8)),
        onDown = { _, _ -> session.press(); onInput() }, onUp = { session.release() }) { v, t ->
        val cam = session.camX
        for (k in 0 until 5) {
            val hx = (k * 260f - cam * 0.4f).mod(1300f) - 150f
            drawCircle(Color(0xFF3A2A6B).copy(alpha = 0.5f), v.s(260f), v.p(hx, 1600f))
        }
        drawRect(Color(0xFF2A1F4D), v.p(0f, 1440f), Size(v.s(1000f), v.s(60f)))
        for (s in session.things) {
            if (s.taken) continue
            val c = v.p(s.x - cam, s.y)
            if (s.dust) {
                drawOval(Color.White, c - Offset(v.s(10f), v.s(26f)), Size(v.s(20f), v.s(52f)))
                drawLine(Color(0xFFCFC6E6), c + Offset(0f, v.s(26f)), c - Offset(0f, v.s(22f)), v.s(2f))
            } else {
                drawCircle(Color(0xFF2B2440), v.s(70f), c)
                drawCircle(Color(0xFF2B2440), v.s(55f), c + Offset(v.s(55f), v.s(10f)))
                drawCircle(Color(0xFF2B2440), v.s(55f), c - Offset(v.s(55f), v.s(-10f)))
            }
        }
        val g = v.p(session.x - cam, session.y)
        val tilt = (session.vy / 750f) * 25f
        rotate(tilt, g) {
            drawLine(Color.White, g - Offset(v.s(60f), 0f), g + Offset(v.s(60f), 0f), v.s(8f), StrokeCap.Round)
            drawCircle(Color(0xFFFFE27A), v.s(14f), g)
        }
        if (session.holding) drawCircle(Color.White.copy(alpha = 0.15f + 0.1f * sin(t * 12f)), v.s(90f), g)
    }
}

@Composable
fun SpinLockScreen(session: SpinLockSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.opened} opened", "${session.bad} slips", "Tap when the glowing notch of the outer moving ring meets the pin at the top.",
        "${session.opened} locks opened, ${session.bad} slips", listOf(Color(0xFF16122E), Color(0xFF2A1F4D)), onDown = { _, _ -> session.tap(); onInput() }) { v, _ ->
        val c = v.p(500f, 750f)
        val active = session.active
        for (i in 0 until session.ringCount) {
            val r = v.s(380f - i * 70f)
            val on = i == active
            drawCircle(if (session.locked[i]) Color(0xFF3DDC84) else if (on) Color(0xFFCFC6E6) else Color(0xFF6B6680), r, c, style = Stroke(v.s(26f)))
            val a = session.angles[i]
            drawCircle(if (on) Color(0xFFFFE27A) else Color(0xFF1B1530), v.s(15f), c + Offset(cos(a), sin(a)) * r)
        }
        val pinTop = v.p(500f, 750f - 420f)
        drawLine(Color(0xFFFF6B6B), pinTop, v.p(500f, 750f - 380f + (session.ringCount - 1) * 70f), v.s(8f), StrokeCap.Round)
        if (session.openFor > 0f) drawCircle(Color(0xFF3DDC84).copy(alpha = 0.3f), v.s(120f), c)
    }
}

@Composable
fun SparkChainScreen(session: SparkChainSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.chain} in chain", "best ${session.best}", "One spark per field. Tap where the orbs are thickest.",
        "${session.chain} orbs in this chain, best ${session.best}", a8Space, onDown = { x, y -> session.tap(x, y); onInput() }) { v, _ ->
        val colors = listOf(Color(0xFF7CF5C8), Color(0xFFFF7AB8), Color(0xFFFFD23F), Color(0xFF4DA3FF))
        session.orbs.forEachIndexed { i, o ->
            val c = v.p(o.x, o.y)
            if (o.burst < 0f) {
                drawCircle(colors[i % 4].copy(alpha = 0.25f), v.s(session.orbR * 1.6f), c)
                drawCircle(colors[i % 4], v.s(session.orbR), c)
            } else if (o.burst <= session.blastTime) {
                val k = o.burst / session.blastTime
                drawCircle(colors[i % 4].copy(alpha = 0.5f * (1f - k)), v.s(session.blastR * k), c)
                drawCircle(Color.White.copy(alpha = 1f - k), v.s(session.blastR * k), c, style = Stroke(v.s(3f)))
            }
        }
        session.spark?.let { s ->
            val k = (s.burst / session.blastTime).coerceAtMost(1f)
            if (k < 1f) drawCircle(Color.White.copy(alpha = 0.6f * (1f - k)), v.s(session.blastR * k), v.p(s.x, s.y))
        }
    }
}

@Composable
fun RopeSwingScreen(session: RopeSwingSession, elapsedMs: Long, onInput: () -> Unit) {
    A8Stage(session, elapsedMs, "${session.good} anchors", "${session.bad} falls", "Tap to grab the nearest anchor ahead. Tap again to let go.",
        "${session.good} anchors reached, ${session.bad} falls", listOf(Color(0xFF0E2A47), Color(0xFF1E6091)), onDown = { _, _ -> session.tap(); onInput() }) { v, t ->
        val cam = session.camX
        for (k in 0 until 4) {
            val tx = (k * 330f - cam * 0.5f).mod(1320f) - 160f
            drawRect(Color(0xFF0B1F33), v.p(tx, 1100f), Size(v.s(120f), v.s(400f)))
            drawCircle(Color(0xFF12324F), v.s(170f), v.p(tx + 60f, 1100f))
        }
        val me = v.p(session.x - cam, session.y)
        session.anchors.forEachIndexed { i, (ax, ay) ->
            val p = v.p(ax - cam, ay)
            val inReach = session.holding < 0 && kotlin.math.hypot(ax - session.x, ay - session.y) <= session.reach && ax > session.x - 80f
            if (inReach) drawCircle(Color(0xFFFFE27A).copy(alpha = 0.25f + 0.15f * sin(t * 10f)), v.s(40f), p)
            drawCircle(if (i == session.holding) Color(0xFFFFE27A) else Color(0xFFCFD6E6), v.s(16f), p)
        }
        if (session.holding >= 0) {
            val (ax, ay) = session.anchors[session.holding]
            drawLine(Color(0xFFE8E1D0), v.p(ax - cam, ay), me, v.s(5f))
        }
        drawCircle(Color(0xFFFF9F43), v.s(26f), me)
        drawCircle(Color.White.copy(alpha = 0.5f), v.s(8f), me - Offset(v.s(8f), v.s(8f)))
    }
}
