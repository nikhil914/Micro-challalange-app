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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.games.batches.B9Effects
import com.microchallenge.app.games.batches.B9Hint
import com.microchallenge.app.games.batches.B9Hud
import com.microchallenge.app.games.batches.B9View
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.core.challenges.games.InkFlowSession
import kotlin.math.sin

private val InkPaperTop = Color(0xFF101A3A)
private val InkPaperBottom = Color(0xFF070B1E)
private val InkLine = Color(0xFF7DE3FF)
private val InkDrop = Color(0xFF4FA8FF)
private val InkDropCore = Color(0xFFDDF4FF)
private val InkCupGlass = Color(0x55B8E6FF)
private val InkWater = Color(0xFF2F7DF0)
private val InkPipe = Color(0xFF9AA6C8)

@Composable
fun InkFlowScreen(session: InkFlowSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(81) }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        InkFlowSession.FX_CATCH -> {
            fx.burst(e.x, e.y, 26, listOf(InkLine, InkDropCore, InkDrop), 120f, 520f, 0.8f, 9f, 700f, 380f)
        }
        InkFlowSession.FX_SPLASH -> fx.burst(e.x, e.y - 10f, 14, listOf(InkDrop, InkDropCore), 80f, 360f, 0.6f, 7f, 900f, 420f)
        InkFlowSession.FX_FADE -> fx.burst(e.x, e.y, 8, listOf(InkLine.copy(alpha = 0.6f)), 20f, 90f, 0.6f, 6f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            InkFlowSession.FX_CATCH -> { feedback.correct(); if (e.a >= 3f) feedback.combo(e.a.toInt()) }
            InkFlowSession.FX_SPLASH -> feedback.wrong()
        }
    }
    // A short trail behind each falling drop.
    for (d in session.drops) if (fx.rng.nextFloat() < 0.6f) {
        fx.add(d.x, d.y, -d.vx * 0.05f, -d.vy * 0.05f, 0.35f, InkDrop.copy(alpha = 0.55f), 9f)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.caught} caught",
            right = "Run ${session.combo}",
            description = "${session.caught} drops caught, ${session.missed} missed",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Ink page. Drag to draw lines that guide drops into the cup." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        session.startStroke(v.worldX(down.position.x), v.worldY(down.position.y))
                        currentOnInput()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            session.extendStroke(v.worldX(change.position.x), v.worldY(change.position.y))
                            change.consume()
                            currentOnInput()
                        }
                        session.endStroke()
                        currentOnInput()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(InkPaperTop, InkPaperBottom)))
                // Faint paper grid that drifts slowly.
                val step = v.s(100f)
                var gx = v.ox % step
                while (gx < size.width) {
                    drawLine(Color.White.copy(alpha = 0.04f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                    gx += step
                }
                var gy = (v.oy + t * 6f) % step
                while (gy < size.height) {
                    drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, gy), Offset(size.width, gy), 1f)
                    gy += step
                }

                // Spout: a pipe along the top and a nozzle riding it.
                drawLine(InkPipe.copy(alpha = 0.35f), v.p(0f, 40f), v.p(session.worldW, 40f), v.s(10f), StrokeCap.Round)
                val nozzle = v.p(session.spoutX, InkFlowSession.SPOUT_Y)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFFD7DEF5), InkPipe), nozzle.y - v.s(40f), nozzle.y + v.s(14f)),
                    Offset(nozzle.x - v.s(26f), nozzle.y - v.s(40f)), Size(v.s(52f), v.s(54f)), CornerRadius(v.s(10f)),
                )
                drawCircle(InkDrop.copy(alpha = 0.35f + 0.3f * sin(t * 6f)), v.s(12f), Offset(nozzle.x, nozzle.y + v.s(18f)))

                // Ink strokes: soft glow then a bright core; they thin and fade with age.
                for (s in session.strokes) {
                    if (s.pointCount < 2) continue
                    val life = session.lifeLeft(s)
                    val path = Path()
                    val p = s.points
                    path.moveTo(v.x(p[0]), v.y(p[1]))
                    var i = 2
                    while (i + 1 < p.size) {
                        path.lineTo(v.x(p[i]), v.y(p[i + 1]))
                        i += 2
                    }
                    val w = v.s(InkFlowSession.INK_HALF_WIDTH * 2f)
                    drawPath(path, InkLine.copy(alpha = 0.18f * life), style = Stroke(w * 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, InkLine.copy(alpha = 0.35f + 0.65f * life), style = Stroke(w * (0.5f + 0.5f * life), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                drawCup(v, session.cupX, session.cupHalfWidth, session.caught, t)

                // Drops: glossy beads that stretch along their motion.
                for (d in session.drops) {
                    val c = v.p(d.x, d.y)
                    val r = v.s(InkFlowSession.DROP_R)
                    drawCircle(Brush.radialGradient(listOf(InkDrop.copy(alpha = 0.45f), Color.Transparent), c, r * 2.4f), r * 2.4f, c)
                    drawCircle(Brush.radialGradient(listOf(InkDropCore, InkDrop, Color(0xFF1B4FB0)), Offset(c.x - r * 0.35f, c.y - r * 0.35f), r * 1.4f), r, c)
                    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.25f, Offset(c.x - r * 0.35f, c.y - r * 0.4f))
                }

                fx.draw(this, v, dt)

                // Ink meter along the bottom edge.
                val used = (session.inkUsed / session.inkBudget).coerceIn(0f, 1f)
                drawRoundRect(Color.White.copy(alpha = 0.12f), v.p(40f, session.worldH - 26f), Size(v.s(session.worldW - 80f), v.s(12f)), CornerRadius(v.s(6f)))
                drawRoundRect(InkLine.copy(alpha = 0.8f), v.p(40f, session.worldH - 26f), Size(v.s((session.worldW - 80f) * (1f - used)), v.s(12f)), CornerRadius(v.s(6f)))
            }
        }
        B9Hint("Drag to draw. Lines fade, and the bar shows ink left.")
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCup(v: B9View, cx: Float, half: Float, caught: Int, t: Float) {
    val top = InkFlowSession.CUP_TOP
    val bottom = InkFlowSession.CUP_BOTTOM
    val glass = Path().apply {
        moveTo(v.x(cx - half), v.y(top))
        lineTo(v.x(cx - half + 14f), v.y(bottom))
        lineTo(v.x(cx + half - 14f), v.y(bottom))
        lineTo(v.x(cx + half), v.y(top))
    }
    // Water level rises with each catch and resets every 10.
    val level = ((caught % 10) + 1) / 11f
    val waterTop = bottom - (bottom - top - 20f) * level
    val wave = Path().apply {
        moveTo(v.x(cx - half + 14f * (1f - level) + 4f), v.y(waterTop))
        var x = cx - half + 10f
        while (x <= cx + half - 10f) {
            lineTo(v.x(x), v.y(waterTop + sin(x * 0.05f + t * 4f) * 5f))
            x += 12f
        }
        lineTo(v.x(cx + half - 14f), v.y(bottom - 4f))
        lineTo(v.x(cx - half + 14f), v.y(bottom - 4f))
        close()
    }
    drawPath(wave, Brush.verticalGradient(listOf(InkWater.copy(alpha = 0.9f), Color(0xFF173E8C)), v.y(waterTop), v.y(bottom)))
    drawPath(glass, InkCupGlass, style = Stroke(v.s(8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(glass, Color.White.copy(alpha = 0.7f), style = Stroke(v.s(2.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Target glow above the mouth.
    drawCircle(
        Brush.radialGradient(listOf(InkLine.copy(alpha = 0.22f), Color.Transparent), v.p(cx, top), v.s(half * 1.3f)),
        v.s(half * 1.3f), v.p(cx, top),
    )
}
