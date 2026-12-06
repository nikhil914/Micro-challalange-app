package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.games.batches.B9Effects
import com.microchallenge.app.games.batches.B9Hud
import com.microchallenge.app.games.batches.B9View
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.ShapeShifterSession
import com.microchallenge.core.challenges.games.ShapeShifterSession.Shape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private val ShiftBgTop = Color(0xFF140B36)
private val ShiftBgBottom = Color(0xFF060418)

private fun shiftColor(s: Shape): Color = when (s) {
    Shape.CIRCLE -> Color(0xFF3DD8FF)
    Shape.SQUARE -> Color(0xFFFFC83D)
    Shape.TRIANGLE -> Color(0xFFFF5FA2)
    Shape.STAR -> Color(0xFF5DF29A)
}

private class ShiftAnim {
    var morph = 1f
    var lastSelected: Shape? = null
    var catchGlow = 0f
}

@Composable
fun ShapeShifterScreen(session: ShapeShifterSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val haptics = LocalHapticFeedback.current
    val fx = remember(session) { B9Effects(85) }
    val anim = remember(session) { ShiftAnim() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        ShapeShifterSession.FX_CATCH -> {
            val c = shiftColor(Shape.entries[e.b.toInt()])
            fx.burst(e.x, e.y, 30, listOf(c, Color.White), 140f, 620f, 0.7f, 10f, 600f, 300f)
            anim.catchGlow = 1f
        }
        ShapeShifterSession.FX_BOUNCE -> fx.burst(e.x, e.y, 14, listOf(Color(0xFFFF6B6B), Color.White), 80f, 300f, 0.45f, 8f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            ShapeShifterSession.FX_CATCH -> { feedback.correct(); if (e.a >= 3f) feedback.combo(e.a.toInt()) }
            ShapeShifterSession.FX_BOUNCE -> feedback.wrong()
        }
    }
    if (anim.lastSelected != session.selected) {
        anim.lastSelected = session.selected
        anim.morph = 0f
    }
    anim.morph += (1f - anim.morph) * (1f - exp(-14f * dt))
    anim.catchGlow = (anim.catchGlow - dt * 2.5f).coerceAtLeast(0f)
    // Comet trails behind flying shapes.
    for (th in session.visible()) if (th.state == ShapeShifterSession.State.FLYING) {
        val (x, y) = session.positionOf(th)
        fx.add(x, y, 0f, 0f, 0.3f, shiftColor(th.shape).copy(alpha = 0.6f), 16f)
    }

    fun pick(s: Shape) {
        if (session.select(s)) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnInput()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.caught} caught",
            right = "Run ${session.combo}",
            description = "${session.caught} caught, ${session.dropped} missed, catcher is ${session.selected.label}",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics {
                    val next = session.nextToLand()
                    contentDescription = "Catcher is ${session.selected.label}." + (next?.let { " Next shape: ${it.shape.label}." } ?: "")
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(ShiftBgTop, ShiftBgBottom)))
                // Perspective floor lines.
                val floorY = v.y(ShapeShifterSession.CATCH_Y + 60f)
                for (k in -6..6) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(v.x(500f + k * 40f), floorY), Offset(v.x(500f + k * 260f), size.height), 1.5f)
                }
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, floorY), Offset(size.width, floorY), 2f)

                fx.draw(this, v, dt)

                for (th in session.visible()) {
                    val (x, y) = session.positionOf(th)
                    val c = shiftColor(th.shape)
                    val ctr = v.p(x, y)
                    val r = v.s(44f)
                    val alpha = if (th.state == ShapeShifterSession.State.BOUNCED) 0.5f else 1f
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.35f * alpha), Color.Transparent), ctr, r * 2.2f), r * 2.2f, ctr)
                    rotate(session.angleOf(th), ctr) {
                        shiftShape(th.shape, ctr, r, c.copy(alpha = alpha), Fill)
                        shiftShape(th.shape, ctr, r, Color.White.copy(alpha = 0.7f * alpha), Stroke(v.s(4f)))
                    }
                }

                // Catcher: a glowing pad with the chosen shape, popping in on each switch.
                val cc = v.p(ShapeShifterSession.CATCH_X, ShapeShifterSession.CATCH_Y + 10f)
                val col = shiftColor(session.selected)
                val pop = 0.7f + 0.3f * anim.morph + 0.08f * sin(anim.morph * PI.toFloat())
                drawOval(Brush.radialGradient(listOf(col.copy(alpha = 0.5f + 0.4f * anim.catchGlow), Color.Transparent), Offset(cc.x, cc.y + v.s(40f)), v.s(200f)),
                    Offset(cc.x - v.s(200f), cc.y), Size(v.s(400f), v.s(90f)))
                drawOval(Color(0xFF2A2460), Offset(cc.x - v.s(130f), cc.y + v.s(26f)), Size(v.s(260f), v.s(46f)))
                drawOval(col.copy(alpha = 0.8f), Offset(cc.x - v.s(130f), cc.y + v.s(26f)), Size(v.s(260f), v.s(46f)), style = Stroke(v.s(4f)))
                rotate(sin(t * 2f) * 6f, cc) {
                    shiftShape(session.selected, cc, v.s(64f) * pop, col.copy(alpha = 0.3f), Fill)
                    shiftShape(session.selected, cc, v.s(64f) * pop, col, Stroke(v.s(8f)))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in Shape.entries) {
                val on = s == session.selected
                val c = shiftColor(s)
                Column(
                    Modifier
                        .weight(1f)
                        .height(76.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) c.copy(alpha = 0.28f) else Palette.Surface2)
                        .border(if (on) 3.dp else 1.dp, if (on) c else Palette.Outline, RoundedCornerShape(18.dp))
                        .semantics {
                            role = Role.Button
                            selected = on
                            contentDescription = s.label
                        }
                        .pointerInput(session, s) { detectTapGestures(onPress = { pick(s) }) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Canvas(Modifier.size(34.dp)) {
                        shiftShape(s, Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.42f, c, Fill)
                    }
                    Text(s.label, color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun DrawScope.shiftShape(shape: Shape, c: Offset, r: Float, color: Color, style: DrawStyle) {
    when (shape) {
        Shape.CIRCLE -> drawCircle(color, r, c, style = style)
        Shape.SQUARE -> drawRoundRect(color, Offset(c.x - r * 0.85f, c.y - r * 0.85f), Size(r * 1.7f, r * 1.7f),
            androidx.compose.ui.geometry.CornerRadius(r * 0.18f), style = style)
        Shape.TRIANGLE -> {
            val p = Path().apply {
                moveTo(c.x, c.y - r)
                lineTo(c.x + r * 0.95f, c.y + r * 0.75f)
                lineTo(c.x - r * 0.95f, c.y + r * 0.75f)
                close()
            }
            drawPath(p, color, style = style)
        }
        Shape.STAR -> {
            val p = Path()
            for (i in 0 until 10) {
                val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
                val rr = if (i % 2 == 0) r else r * 0.45f
                val x = c.x + cos(a) * rr
                val y = c.y + sin(a) * rr
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, color, style = style)
        }
    }
}
