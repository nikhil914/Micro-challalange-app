package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.games.batches.B9Effects
import com.microchallenge.app.games.batches.B9Hint
import com.microchallenge.app.games.batches.B9Hud
import com.microchallenge.app.games.batches.B9View
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.core.challenges.games.FlipRunnerSession
import kotlin.math.exp
import kotlin.math.sin

private val FlipBgTop = Color(0xFF0A0626)
private val FlipBgBottom = Color(0xFF1A0838)
private val FlipSlab = Color(0xFF2A1F63)
private val FlipEdge = Color(0xFF39F3FF)
private val FlipSpike = Color(0xFFFF3B6B)
private val FlipRunner = Color(0xFFFFE66D)
private val FlipRunnerEdge = Color(0xFFFF9F40)
private val FlipSpark = Color(0xFF6DFFB3)

private class FlipAnim {
    var angle = 0f
    var squash = 0f
    var shake = 0f
}

@Composable
fun FlipRunnerScreen(session: FlipRunnerSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(88) }
    val anim = remember(session) { FlipAnim() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        FlipRunnerSession.FX_FLIP -> fx.burst(e.x, e.y, 10, listOf(FlipEdge, Color.White), 60f, 240f, 0.4f, 7f, 0f)
        FlipRunnerSession.FX_LAND -> {
            anim.squash = 1f
            fx.burst(e.x, e.y, 12, listOf(FlipEdge.copy(alpha = 0.8f)), 80f, 300f, 0.35f, 6f, 600f * e.a, 0f)
        }
        FlipRunnerSession.FX_HIT -> {
            anim.shake = 1f
            fx.burst(e.x, e.y, 40, listOf(FlipSpike, FlipRunner, Color.White), 120f, 620f, 0.8f, 10f, 0f)
        }
        FlipRunnerSession.FX_SPARK -> fx.burst(e.x, e.y, 20, listOf(FlipSpark, Color.White), 80f, 380f, 0.6f, 8f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            FlipRunnerSession.FX_SPARK -> { feedback.correct(); if (e.a.toInt() % 5 == 0) feedback.combo(e.a.toInt()) }
            FlipRunnerSession.FX_HIT -> feedback.wrong()
        }
    }
    val targetAngle = if (session.gravity < 0) 180f else 0f
    anim.angle += (targetAngle - anim.angle) * (1f - exp(-16f * dt))
    anim.squash = (anim.squash - dt * 5f).coerceAtLeast(0f)
    anim.shake = (anim.shake - dt * 3f).coerceAtLeast(0f)
    if (!session.isComplete) {
        fx.add(
            FlipRunnerSession.RUNNER_X - 20f, session.runnerY + (fx.rng.nextFloat() - 0.5f) * 40f,
            -session.speed * 0.9f, 0f, 0.3f, FlipRunnerEdge.copy(alpha = 0.6f), 9f,
        )
    }

    fun flip() {
        session.flip()
        currentOnInput()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "♥".repeat(session.lives.coerceAtLeast(0)) + "♡".repeat((FlipRunnerSession.MAX_LIVES - session.lives).coerceAtLeast(0)),
            right = "${(session.distance / 100f).toInt()} m · ${session.sparksTaken} sparks",
            description = "${session.lives} lives, ${(session.distance / 100f).toInt()} metres, ${session.sparksTaken} sparks",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics {
                    contentDescription = if (session.gravity > 0) "Running on the floor" else "Running on the ceiling"
                    customActions = listOf(CustomAccessibilityAction("Flip gravity") { flip(); true })
                }
                .pointerInput(session) { detectTapGestures(onPress = { flip() }) },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v0 = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val v = B9View(v0.scale, v0.ox, v0.oy + anim.shake * sin(session.simSeconds * 80f) * v0.s(14f))
                val t = session.simSeconds
                val d = session.distance
                drawRect(Brush.verticalGradient(listOf(FlipBgTop, FlipBgBottom)))

                // Parallax: far towers and near pillars scroll at different speeds.
                val ceil = FlipRunnerSession.CEIL_Y
                val floor = FlipRunnerSession.FLOOR_Y
                for (layer in 0 until 2) {
                    val k = if (layer == 0) 0.15f else 0.4f
                    val spacing = if (layer == 0) 160f else 260f
                    val off = (d * k) % spacing
                    var x = -off
                    var i = ((d * k) / spacing).toInt()
                    while (x < session.worldW + spacing) {
                        val h = 80f + ((i * 37) % 5) * 40f
                        val col = if (layer == 0) Color(0xFF1C1248) else Color(0xFF241757)
                        drawRect(col, v.p(x, ceil - 10f - h * (1 - layer)), Size(v.s(spacing * 0.55f), v.s(h * (1 - layer) + 1f)))
                        drawRect(col, v.p(x, floor + 10f), Size(v.s(spacing * 0.55f), v.s(h)))
                        x += spacing
                        i++
                    }
                }
                // Tunnel glow lines.
                for (k in 0 until 8) {
                    val y = ceil + (floor - ceil) * (k + 0.5f) / 8f
                    val dash = 120f
                    var x = -((d * 1.0f) % (dash * 2f))
                    while (x < session.worldW) {
                        drawLine(Color.White.copy(alpha = 0.035f), v.p(x, y), v.p(x + dash, y), v.s(2f))
                        x += dash * 2f
                    }
                }

                val start = d - FlipRunnerSession.RUNNER_X - 60f
                val end = start + session.worldW + 120f
                drawSurface(v, session, onCeiling = false, start, end)
                drawSurface(v, session, onCeiling = true, start, end)

                for (s in session.spikes) {
                    if (s.pos < start || s.pos > end) continue
                    val x = FlipRunnerSession.RUNNER_X + (s.pos - d)
                    val base = if (s.onCeiling) ceil else floor
                    val dir = if (s.onCeiling) 1f else -1f
                    val hw = FlipRunnerSession.SPIKE_HALF
                    for (k in -1..1) {
                        val cx = x + k * hw * 0.66f
                        val tri = Path().apply {
                            moveTo(v.x(cx - hw * 0.36f), v.y(base))
                            lineTo(v.x(cx), v.y(base + dir * 58f))
                            lineTo(v.x(cx + hw * 0.36f), v.y(base))
                            close()
                        }
                        drawPath(tri, FlipSpike)
                    }
                    drawCircle(Brush.radialGradient(listOf(FlipSpike.copy(alpha = 0.4f), Color.Transparent), v.p(x, base + dir * 30f), v.s(80f)), v.s(80f), v.p(x, base + dir * 30f))
                }

                for (k in session.sparks) {
                    if (k.taken || k.pos < start || k.pos > end) continue
                    val c = v.p(FlipRunnerSession.RUNNER_X + (k.pos - d), k.y)
                    val r = v.s(18f)
                    drawCircle(Brush.radialGradient(listOf(FlipSpark.copy(alpha = 0.5f), Color.Transparent), c, r * 3f), r * 3f, c)
                    rotate(t * 120f, c) {
                        drawRect(FlipSpark, Offset(c.x - r * 0.7f, c.y - r * 0.7f), Size(r * 1.4f, r * 1.4f))
                    }
                }

                fx.draw(this, v, dt)

                // Runner: a bright block that rolls over as gravity flips and squashes on landing.
                val rc = v.p(FlipRunnerSession.RUNNER_X, session.runnerY)
                val half = v.s(FlipRunnerSession.RUNNER_HALF)
                val blink = session.shielded && ((t * 12f).toInt() % 2 == 0)
                if (!blink && session.lives > 0) {
                    val sq = anim.squash * 0.25f
                    rotate(anim.angle, rc) {
                        val w = half * 2f * (1f + sq)
                        val h = half * 2f * (1f - sq)
                        drawCircle(Brush.radialGradient(listOf(FlipRunner.copy(alpha = 0.45f), Color.Transparent), rc, half * 2.6f), half * 2.6f, rc)
                        drawRoundRect(
                            Brush.verticalGradient(listOf(Color.White, FlipRunner, FlipRunnerEdge), rc.y - h / 2f, rc.y + h / 2f),
                            Offset(rc.x - w / 2f, rc.y - h / 2f + half * sq), Size(w, h), CornerRadius(half * 0.35f),
                        )
                        // Visor shows which way is up for the runner.
                        drawRoundRect(Color(0xFF2B0B4D), Offset(rc.x, rc.y - h * 0.3f + half * sq), Size(w * 0.38f, h * 0.22f), CornerRadius(half * 0.1f))
                    }
                }
            }
        }
        B9Hint("Tap anywhere to flip gravity.")
    }
}

private fun DrawScope.drawSurface(v: B9View, session: FlipRunnerSession, onCeiling: Boolean, start: Float, end: Float) {
    val d = session.distance
    val y = if (onCeiling) FlipRunnerSession.CEIL_Y else FlipRunnerSession.FLOOR_Y
    val thickness = 34f
    val top = if (onCeiling) y - thickness else y
    fun slab(a: Float, b: Float) {
        if (b <= a) return
        val x0 = FlipRunnerSession.RUNNER_X + (a - d)
        val x1 = FlipRunnerSession.RUNNER_X + (b - d)
        drawRect(FlipSlab, v.p(x0, top), Size(v.s(x1 - x0), v.s(thickness)))
        drawLine(FlipEdge.copy(alpha = 0.3f), v.p(x0, y), v.p(x1, y), v.s(12f))
        drawLine(FlipEdge, v.p(x0, y), v.p(x1, y), v.s(3f))
    }
    var cursor = start
    for (g in session.gaps) {
        if (g.onCeiling != onCeiling || g.end < start || g.start > end) continue
        slab(cursor, g.start)
        // Warning glow at the lip of each gap.
        val lip = FlipRunnerSession.RUNNER_X + (g.start - d)
        drawCircle(FlipSpike.copy(alpha = 0.35f), v.s(14f), v.p(lip, y))
        cursor = g.end
    }
    slab(cursor, end)
}
