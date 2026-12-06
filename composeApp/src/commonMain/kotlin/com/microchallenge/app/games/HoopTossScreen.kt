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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.microchallenge.core.challenges.games.HoopTossSession
import kotlin.math.sin

private val HoopBgTop = Color(0xFF120A30)
private val HoopBgBottom = Color(0xFF1F0E3A)
private val HoopFloor = Color(0xFF2B1A4F)
private val HoopRim = Color(0xFFFF7A2F)
private val HoopNet = Color(0xFFEDE7FF)
private val HoopBall = Color(0xFFFF8C3A)
private val HoopBallDark = Color(0xFFB4501A)
private val HoopSeam = Color(0xFF4A1E0A)
private val HoopSpot = Color(0xFFFFF3C4)
private val HoopGood = Color(0xFF34E0A1)
private val HoopGold = Color(0xFFFFC83D)

/** Drag in progress (world units) and net swish timers per hoop. */
private class HoopAim {
    var active = false
    var x0 = 0f
    var y0 = 0f
    var x1 = 0f
    var y1 = 0f
    val swish = FloatArray(3)
    var spinAngle = 0f
}

/** Swipe length to throw speed. */
private const val HOOP_POWER = 4.2f

@Composable
fun HoopTossScreen(session: HoopTossSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(90) }
    val aim = remember(session) { HoopAim() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        HoopTossSession.FX_BASKET -> {
            val clean = e.a > 0.5f
            fx.burst(e.x, e.y + 40f, if (clean) 40 else 26, if (clean) listOf(HoopGold, Color.White, HoopGood) else listOf(HoopGood, Color.White), 140f, 600f, 0.9f, 10f, 700f, 350f)
            val i = session.hoops.indices.minByOrNull { kotlin.math.abs(session.hoops[it].x - e.x) + kotlin.math.abs(session.hoops[it].y - e.y) } ?: -1
            if (i in aim.swish.indices) aim.swish[i] = 1f
        }
        HoopTossSession.FX_RIM -> fx.burst(e.x, e.y, 8, listOf(HoopRim, Color.White), 60f, 240f, 0.35f, 6f, 300f)
        HoopTossSession.FX_MISS -> fx.burst(e.x, e.y - 20f, 10, listOf(Color.White.copy(alpha = 0.5f)), 60f, 200f, 0.4f, 7f, 600f, 300f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            HoopTossSession.FX_BASKET -> { feedback.correct(); if (e.b >= 3f) feedback.combo(e.b.toInt()) }
            HoopTossSession.FX_MISS -> feedback.wrong()
        }
    }
    for (i in aim.swish.indices) aim.swish[i] = (aim.swish[i] - dt * 1.6f).coerceAtLeast(0f)
    aim.spinAngle += if (session.ready) 0f else session.spin * 0.25f * dt
    if (!session.ready) fx.add(session.ballX, session.ballY, 0f, 0f, 0.3f, HoopBall.copy(alpha = 0.5f), 26f)

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.baskets} in",
            right = "Run ${session.streak} · Swish ${session.swishes}",
            description = "${session.baskets} baskets from ${session.throwsMade} throws",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Court with ${session.hoops.size} moving hoops. Swipe up to throw the ball." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        aim.active = true
                        aim.x0 = v.worldX(down.position.x)
                        aim.y0 = v.worldY(down.position.y)
                        aim.x1 = aim.x0
                        aim.y1 = aim.y0
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            aim.x1 = v.worldX(change.position.x)
                            aim.y1 = v.worldY(change.position.y)
                            change.consume()
                            if (!change.pressed) break
                        }
                        aim.active = false
                        session.flick((aim.x1 - aim.x0) * HOOP_POWER, (aim.y1 - aim.y0) * HOOP_POWER)
                        currentOnInput()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(HoopBgTop, HoopBgBottom)))
                // Swinging spotlights.
                for (k in 0 until 3) {
                    val sx = v.x(200f + k * 300f)
                    val swing = sin(t * 0.6f + k * 2f) * v.s(180f)
                    val beam = Path().apply {
                        moveTo(sx - v.s(20f), 0f)
                        lineTo(sx + v.s(20f), 0f)
                        lineTo(sx + swing + v.s(160f), size.height)
                        lineTo(sx + swing - v.s(160f), size.height)
                        close()
                    }
                    drawPath(beam, Brush.verticalGradient(listOf(HoopSpot.copy(alpha = 0.1f), Color.Transparent)))
                }
                // Floor with a key line.
                val floorY = v.y(HoopTossSession.REST_Y + 50f)
                drawRect(HoopFloor, Offset(0f, floorY), Size(size.width, size.height - floorY))
                drawOval(Color.White.copy(alpha = 0.12f), v.p(320f, HoopTossSession.REST_Y + 30f), Size(v.s(360f), v.s(90f)), style = Stroke(v.s(4f)))

                session.hoops.forEach { h -> drawHoopBack(v, h.x, h.y, h.halfWidth) }

                // Aim guide while dragging: the first part of the arc.
                if (aim.active && session.ready) {
                    var vx = (aim.x1 - aim.x0) * HOOP_POWER
                    var vy = (aim.y1 - aim.y0) * HOOP_POWER
                    val sp = kotlin.math.sqrt(vx * vx + vy * vy)
                    if (sp > HoopTossSession.MAX_THROW) { vx *= HoopTossSession.MAX_THROW / sp; vy *= HoopTossSession.MAX_THROW / sp }
                    if (vy < -400f) {
                        for (k in 1..9) {
                            val s = k * 0.035f
                            val px = session.ballX + vx * s
                            val py = session.ballY + vy * s + 0.5f * HoopTossSession.GRAVITY * s * s
                            drawCircle(Color.White.copy(alpha = 0.6f - k * 0.05f), v.s(9f - k * 0.5f), v.p(px, py))
                        }
                    }
                }

                fx.draw(this, v, dt)

                // Ball (drawn between the back and front of the hoops so it drops through).
                val bc = v.p(session.ballX, session.ballY)
                val br = v.s(HoopTossSession.BALL_R)
                if (session.ready) {
                    drawOval(Color.Black.copy(alpha = 0.3f), Offset(bc.x - br, bc.y + br * 0.8f), Size(br * 2f, br * 0.5f))
                }
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC08A), HoopBall, HoopBallDark), Offset(bc.x - br * 0.3f, bc.y - br * 0.35f), br * 1.5f), br, bc)
                rotate(aim.spinAngle, bc) {
                    drawLine(HoopSeam, Offset(bc.x - br, bc.y), Offset(bc.x + br, bc.y), v.s(3f))
                    drawLine(HoopSeam, Offset(bc.x, bc.y - br), Offset(bc.x, bc.y + br), v.s(3f))
                    drawArc(HoopSeam, -60f, 120f, false, Offset(bc.x - br * 1.6f, bc.y - br), Size(br * 2f, br * 2f), style = Stroke(v.s(3f)))
                    drawArc(HoopSeam, 120f, 120f, false, Offset(bc.x - br * 0.4f, bc.y - br), Size(br * 2f, br * 2f), style = Stroke(v.s(3f)))
                }

                session.hoops.forEachIndexed { i, h -> drawHoopFront(v, h.x, h.y, h.halfWidth, aim.swish.getOrElse(i) { 0f }, t) }
            }
        }
        B9Hint("Swipe up from the ball to throw. Longer swipes throw harder.")
    }
}

private fun DrawScope.drawHoopBack(v: B9View, x: Float, y: Float, half: Float) {
    // Back half of the rim and a small board.
    drawRect(Color.White.copy(alpha = 0.08f), v.p(x - half - 20f, y - 130f), Size(v.s(half * 2f + 40f), v.s(110f)))
    drawRect(Color.White.copy(alpha = 0.25f), v.p(x - half - 20f, y - 130f), Size(v.s(half * 2f + 40f), v.s(110f)), style = Stroke(v.s(3f)))
    drawArc(HoopRim.copy(alpha = 0.6f), 180f, 180f, false, v.p(x - half, y - 16f), Size(v.s(half * 2f), v.s(32f)), style = Stroke(v.s(7f)))
}

private fun DrawScope.drawHoopFront(v: B9View, x: Float, y: Float, half: Float, swish: Float, t: Float) {
    // Net: strands that stretch and sway after a basket.
    val depth = 90f + swish * 40f
    for (k in 0..6) {
        val f = k / 6f
        val top = x - half + f * half * 2f
        val bottom = x - half * 0.55f + f * half * 1.1f + sin(t * 14f + k) * 10f * swish
        drawLine(HoopNet.copy(alpha = 0.65f), v.p(top, y), v.p(bottom, y + depth), v.s(2.5f))
    }
    for (row in 1..2) {
        val ry = y + depth * row / 3f
        val shrink = 1f - 0.45f * row / 3f
        drawLine(HoopNet.copy(alpha = 0.5f), v.p(x - half * shrink, ry), v.p(x + half * shrink, ry), v.s(2f))
    }
    drawArc(HoopRim, 0f, 180f, false, v.p(x - half, y - 16f), Size(v.s(half * 2f), v.s(32f)), style = Stroke(v.s(8f)))
    drawCircle(HoopRim, v.s(HoopTossSession.RIM_R), v.p(x - half, y))
    drawCircle(HoopRim, v.s(HoopTossSession.RIM_R), v.p(x + half, y))
    if (swish > 0f) {
        drawCircle(HoopGood.copy(alpha = 0.35f * swish), v.s(half * (1.2f + (1f - swish))), v.p(x, y), style = Stroke(v.s(6f)))
    }
}
