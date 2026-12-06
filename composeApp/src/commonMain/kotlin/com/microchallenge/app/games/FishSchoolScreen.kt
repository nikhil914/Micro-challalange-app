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
import com.microchallenge.core.challenges.games.FishSchoolSession
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

private val FishWaterTop = Color(0xFF0B4A78)
private val FishWaterBottom = Color(0xFF041431)
private val FishRay = Color(0xFF9EE7FF)
private val FishBody = Color(0xFFFFB347)
private val FishBodyAlt = Color(0xFFFF7A59)
private val FishBelly = Color(0xFFFFF0C8)
private val FishShark = Color(0xFF7E8DA8)
private val FishSharkDark = Color(0xFF3B4660)
private val FishFood = Color(0xFFFFD84D)
private val FishLure = Color(0xFF7DFFCF)
private val FishBlood = Color(0xFFFF5E6C)
private val FishSand = Color(0xFF2B2A3F)

@Composable
fun FishSchoolScreen(session: FishSchoolSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(84) }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        FishSchoolSession.FX_EAT -> fx.burst(e.x, e.y, 16, listOf(FishFood, Color.White), 60f, 260f, 0.6f, 7f, -80f)
        FishSchoolSession.FX_BITE -> fx.burst(e.x, e.y, 26, listOf(FishBlood, FishBody, Color.White), 80f, 380f, 0.7f, 9f, 0f)
        FishSchoolSession.FX_CHARGE -> fx.burst(e.x, e.y, 18, listOf(Color.White.copy(alpha = 0.6f)), 40f, 200f, 0.6f, 10f, -160f)
        FishSchoolSession.FX_JOIN -> fx.burst(e.x, e.y, 10, listOf(FishRay), 40f, 160f, 0.6f, 7f, -100f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            FishSchoolSession.FX_EAT -> { feedback.correct(); if (e.a.toInt() % 5 == 0) feedback.combo(e.a.toInt()) }
            FishSchoolSession.FX_BITE -> feedback.wrong()
        }
    }
    // Bubbles rise from the sand and from the school.
    if (fx.rng.nextFloat() < 0.25f) {
        fx.add(fx.rng.nextFloat() * session.worldW, session.worldH, 0f, -120f - fx.rng.nextFloat() * 80f, 4f, Color.White.copy(alpha = 0.35f), 6f + fx.rng.nextFloat() * 6f)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.eaten} food",
            right = "${session.fish.size} fish",
            description = "${session.eaten} food eaten, ${session.fish.size} fish in the school",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Sea with your school of fish, food and a shark. Hold and drag to lead the fish." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        session.setLure(v.worldX(down.position.x), v.worldY(down.position.y))
                        currentOnInput()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            session.setLure(v.worldX(change.position.x), v.worldY(change.position.y))
                            change.consume()
                            currentOnInput()
                        }
                        session.releaseLure()
                        currentOnInput()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(FishWaterTop, FishWaterBottom)))
                // Swaying light shafts from the surface.
                for (k in 0 until 5) {
                    val x = v.x(120f + k * 200f + sin(t * 0.5f + k) * 50f)
                    val ray = Path().apply {
                        moveTo(x - v.s(30f), 0f)
                        lineTo(x + v.s(30f), 0f)
                        lineTo(x + v.s(160f), size.height * 0.8f)
                        lineTo(x + v.s(40f), size.height * 0.8f)
                        close()
                    }
                    drawPath(ray, Brush.verticalGradient(listOf(FishRay.copy(alpha = 0.12f), Color.Transparent), 0f, size.height * 0.8f))
                }
                // Sand and swaying weed.
                drawRect(FishSand, Offset(0f, v.y(session.worldH - 40f)), Size(size.width, size.height))
                for (k in 0 until 9) {
                    val bx = 60f + k * 110f
                    val weed = Path().apply {
                        moveTo(v.x(bx), v.y(session.worldH - 30f))
                        quadraticTo(v.x(bx + sin(t + k) * 40f), v.y(session.worldH - 140f), v.x(bx + sin(t * 1.3f + k) * 30f), v.y(session.worldH - 220f - (k % 3) * 40f))
                    }
                    drawPath(weed, Color(0xFF1F6B4F), style = Stroke(v.s(10f)))
                }

                for (f in session.food) {
                    val c = v.p(f.x, f.y)
                    drawCircle(Brush.radialGradient(listOf(FishFood.copy(alpha = 0.5f), Color.Transparent), c, v.s(36f)), v.s(36f), c)
                    drawCircle(FishFood, v.s(11f), c)
                }

                if (session.lureOn) {
                    val c = v.p(session.lureX, session.lureY)
                    val pulse = 1f + 0.15f * sin(t * 8f)
                    drawCircle(FishLure.copy(alpha = 0.25f), v.s(60f) * pulse, c)
                    drawCircle(FishLure, v.s(60f) * pulse, c, style = Stroke(v.s(4f)))
                    drawCircle(Color.White, v.s(10f), c)
                }

                fx.draw(this, v, dt)

                session.fish.forEachIndexed { i, f ->
                    val ang = f.heading * 180f / PI.toFloat()
                    drawFish(v, f.x, f.y, ang, if (i % 3 == 0) FishBodyAlt else FishBody, t * 14f + i)
                }

                // Shark, facing where it swims, with a bigger tail beat while charging.
                val sAng = atan2(session.sharkVy, session.sharkVx) * 180f / PI.toFloat()
                val sc = v.p(session.sharkX, session.sharkY)
                if (session.sharkCharging) {
                    drawCircle(Brush.radialGradient(listOf(FishBlood.copy(alpha = 0.3f), Color.Transparent), sc, v.s(170f)), v.s(170f), sc)
                }
                rotate(sAng, sc) {
                    val L = v.s(150f)
                    val H = v.s(48f)
                    val beat = sin(t * (if (session.sharkCharging) 22f else 9f)) * H * 0.6f
                    val body = Path().apply {
                        moveTo(sc.x + L * 0.6f, sc.y)
                        quadraticTo(sc.x + L * 0.1f, sc.y - H, sc.x - L * 0.45f, sc.y - H * 0.25f)
                        lineTo(sc.x - L * 0.75f, sc.y - H * 0.8f + beat)
                        lineTo(sc.x - L * 0.65f, sc.y + beat * 0.3f)
                        lineTo(sc.x - L * 0.75f, sc.y + H * 0.8f + beat)
                        lineTo(sc.x - L * 0.45f, sc.y + H * 0.25f)
                        quadraticTo(sc.x + L * 0.1f, sc.y + H, sc.x + L * 0.6f, sc.y)
                        close()
                    }
                    drawPath(body, Brush.verticalGradient(listOf(FishShark, FishSharkDark), sc.y - H, sc.y + H))
                    val fin = Path().apply {
                        moveTo(sc.x, sc.y - H * 0.6f)
                        lineTo(sc.x - L * 0.25f, sc.y - H * 1.4f)
                        lineTo(sc.x - L * 0.2f, sc.y - H * 0.5f)
                        close()
                    }
                    drawPath(fin, FishSharkDark)
                    drawCircle(Color.White, v.s(6f), Offset(sc.x + L * 0.35f, sc.y - H * 0.25f))
                    drawCircle(Color.Black, v.s(3f), Offset(sc.x + L * 0.36f, sc.y - H * 0.25f))
                }
            }
        }
        B9Hint("Hold and drag to lead the school to food. Watch for the shark.")
    }
}

private fun DrawScope.drawFish(v: B9View, x: Float, y: Float, angle: Float, color: Color, beatPhase: Float) {
    val c = v.p(x, y)
    val L = v.s(46f)
    val H = v.s(17f)
    val beat = sin(beatPhase) * H * 0.5f
    rotate(angle, c) {
        val tail = Path().apply {
            moveTo(c.x - L * 0.35f, c.y)
            lineTo(c.x - L * 0.75f, c.y - H * 0.9f + beat)
            lineTo(c.x - L * 0.75f, c.y + H * 0.9f + beat)
            close()
        }
        drawPath(tail, color.copy(alpha = 0.9f))
        drawOval(Brush.verticalGradient(listOf(color, FishBelly), c.y - H, c.y + H), Offset(c.x - L * 0.45f, c.y - H), Size(L * 0.95f, H * 2f))
        drawCircle(Color.Black, v.s(3f), Offset(c.x + L * 0.28f, c.y - H * 0.25f))
    }
}
