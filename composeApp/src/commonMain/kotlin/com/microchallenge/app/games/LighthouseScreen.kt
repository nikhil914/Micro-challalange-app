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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.microchallenge.core.challenges.games.LighthouseSession
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val HouseSkyTop = Color(0xFF02040F)
private val HouseSkyBottom = Color(0xFF0A1236)
private val HouseSeaTop = Color(0xFF07122E)
private val HouseSeaBottom = Color(0xFF020611)
private val HouseBeam = Color(0xFFFFF3B0)
private val HouseHull = Color(0xFFE9EEF9)
private val HouseHullShade = Color(0xFF7C8AAE)
private val HouseSail = Color(0xFFFFE9C4)
private val HouseSignal = Color(0xFF34E0A1)
private val HouseMiss = Color(0xFFFF6B6B)
private val HouseTowerRed = Color(0xFFD9473F)
private val HouseTowerWhite = Color(0xFFF2F0F8)

private class HouseStars {
    val rng = Random(86)
    val stars = List(60) { Triple(rng.nextFloat(), rng.nextFloat() * 0.12f, rng.nextFloat()) }
}

@Composable
fun LighthouseScreen(session: LighthouseSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(86) }
    val sky = remember(session) { HouseStars() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        LighthouseSession.FX_SPOTTED -> {
            fx.burst(e.x, e.y - 40f, 24, listOf(HouseSignal, Color.White, HouseBeam), 100f, 460f, 0.8f, 9f, 300f, 200f)
        }
        LighthouseSession.FX_MISSED -> fx.burst(e.x, e.y, 10, listOf(HouseMiss), 40f, 200f, 0.6f, 8f, 0f)
        LighthouseSession.FX_WRONG -> fx.burst(e.x, e.y, 12, listOf(Color(0xFF6FA8FF), Color.White.copy(alpha = 0.6f)), 40f, 220f, 0.5f, 6f, 200f, 120f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            LighthouseSession.FX_SPOTTED -> feedback.correct()
            LighthouseSession.FX_MISSED, LighthouseSession.FX_WRONG -> feedback.wrong()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.spotted} signalled",
            right = "${session.missed} slipped by",
            description = "${session.spotted} ships signalled, ${session.missed} slipped by, ${session.wrongTaps} wrong taps",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics {
                    val visible = session.ships.count { it.everLit && !it.spotted }
                    contentDescription = "Dark sea. $visible lit ships waiting for a signal. Tap a ship after the beam lights it."
                }
                .pointerInput(session) {
                    detectTapGestures(onPress = { pos ->
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        session.tap(v.worldX(pos.x), v.worldY(pos.y))
                        currentOnInput()
                    })
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                val horizon = v.y(LighthouseSession.SEA_TOP - 40f)
                drawRect(Brush.verticalGradient(listOf(HouseSkyTop, HouseSkyBottom), 0f, horizon), size = Size(size.width, horizon))
                for ((sx, sy, k) in sky.stars) {
                    drawCircle(Color.White.copy(alpha = 0.3f + 0.5f * ((sin(t * 1.5f + k * 20f) + 1f) / 2f)), 1.5f + k * 1.5f, Offset(sx * size.width, sy * size.height))
                }
                drawRect(Brush.verticalGradient(listOf(HouseSeaTop, HouseSeaBottom), horizon, size.height), Offset(0f, horizon), Size(size.width, size.height - horizon))
                // Rolling wave lines, denser near the shore.
                for (k in 0 until 16) {
                    val wy = LighthouseSession.SEA_TOP + k * k * 4.2f
                    val path = Path()
                    var x = 0f
                    path.moveTo(v.x(0f), v.y(wy))
                    while (x <= session.worldW) {
                        path.lineTo(v.x(x), v.y(wy + sin(x * 0.012f + t * (1f + k * 0.06f) + k) * (3f + k * 0.6f)))
                        x += 25f
                    }
                    drawPath(path, Color(0xFF3B5A9A).copy(alpha = 0.12f + k * 0.008f), style = Stroke(1.5f + k * 0.15f))
                }

                // The beam: a long soft cone and a brighter core, lighting the waves it crosses.
                val lamp = v.p(LighthouseSession.LAMP_X, LighthouseSession.LAMP_Y)
                val reach = v.s(1500f)
                val a = session.beamAngle
                fun dir(off: Float) = Offset(sin(a + off), -cos(a + off))
                val half = LighthouseSession.BEAM_HALF
                val cone = Path().apply {
                    moveTo(lamp.x, lamp.y)
                    val l = dir(-half * 1.4f)
                    val r = dir(half * 1.4f)
                    lineTo(lamp.x + l.x * reach, lamp.y + l.y * reach)
                    lineTo(lamp.x + r.x * reach, lamp.y + r.y * reach)
                    close()
                }
                drawPath(cone, Brush.radialGradient(listOf(HouseBeam.copy(alpha = 0.42f), HouseBeam.copy(alpha = 0.08f), Color.Transparent), lamp, reach))
                val core = Path().apply {
                    moveTo(lamp.x, lamp.y)
                    val l = dir(-half * 0.5f)
                    val r = dir(half * 0.5f)
                    lineTo(lamp.x + l.x * reach, lamp.y + l.y * reach)
                    lineTo(lamp.x + r.x * reach, lamp.y + r.y * reach)
                    close()
                }
                drawPath(core, Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), lamp, reach * 0.8f))

                for (s in session.ships) {
                    val glow = session.glowOf(s)
                    val alpha = when {
                        s.spotted -> 0.55f + 0.45f * glow
                        s.everLit -> 0.16f + 0.84f * glow
                        else -> 0f
                    }
                    if (alpha <= 0f) continue
                    drawShip(v, s.x, s.y, s.size, s.vx > 0f, alpha, s.spotted, t)
                }

                fx.draw(this, v, dt)
                drawTower(v, t)
            }
        }
        B9Hint("Tap each ship the beam lights up, before it sails off.")
    }
}

private fun DrawScope.drawShip(v: B9View, x: Float, y: Float, size: Float, right: Boolean, alpha: Float, signalled: Boolean, t: Float) {
    val c = v.p(x, y + sin(t * 2f + x * 0.01f) * 4f)
    val w = v.s(size)
    val dirX = if (right) 1f else -1f
    val hull = Path().apply {
        moveTo(c.x - w * 0.9f * dirX, c.y)
        lineTo(c.x + w * 1.0f * dirX, c.y)
        lineTo(c.x + w * 0.65f * dirX, c.y + w * 0.35f)
        lineTo(c.x - w * 0.75f * dirX, c.y + w * 0.35f)
        close()
    }
    drawPath(hull, Brush.verticalGradient(listOf(HouseHull, HouseHullShade), c.y, c.y + w * 0.35f), alpha = alpha)
    val sail = Path().apply {
        moveTo(c.x, c.y - w * 1.1f)
        lineTo(c.x + w * 0.6f * dirX, c.y - w * 0.1f)
        lineTo(c.x, c.y - w * 0.1f)
        close()
    }
    drawPath(sail, HouseSail, alpha = alpha)
    drawLine(HouseHullShade.copy(alpha = alpha), Offset(c.x, c.y - w * 1.15f), Offset(c.x, c.y), v.s(4f))
    // Wake behind it.
    drawLine(Color.White.copy(alpha = 0.25f * alpha), Offset(c.x - w * dirX, c.y + w * 0.3f), Offset(c.x - w * 2.2f * dirX, c.y + w * 0.38f), v.s(3f))
    if (signalled) {
        drawCircle(HouseSignal.copy(alpha = 0.35f), w * 0.5f, Offset(c.x, c.y - w * 1.25f))
        drawCircle(HouseSignal, w * 0.16f, Offset(c.x, c.y - w * 1.25f))
    }
}

private fun DrawScope.drawTower(v: B9View, t: Float) {
    val baseY = LighthouseSession.LAMP_Y
    // Rocks.
    drawOval(Color(0xFF151A2E), v.p(330f, baseY + 170f), Size(v.s(340f), v.s(200f)))
    drawOval(Color(0xFF0E1222), v.p(250f, baseY + 210f), Size(v.s(500f), v.s(200f)))
    // Striped tower, narrowing upward.
    val stripes = 5
    for (k in 0 until stripes) {
        val y0 = baseY + 40f + k * 40f
        val y1 = y0 + 40f
        val w0 = 46f + k * 8f
        val w1 = w0 + 8f
        val band = Path().apply {
            moveTo(v.x(500f - w0), v.y(y0))
            lineTo(v.x(500f + w0), v.y(y0))
            lineTo(v.x(500f + w1), v.y(y1))
            lineTo(v.x(500f - w1), v.y(y1))
            close()
        }
        drawPath(band, if (k % 2 == 0) HouseTowerRed else HouseTowerWhite)
    }
    // Lamp room.
    drawRect(Color(0xFF242A44), v.p(450f, baseY + 22f), Size(v.s(100f), v.s(20f)))
    val lamp = v.p(500f, baseY)
    drawCircle(Brush.radialGradient(listOf(Color.White, HouseBeam, Color.Transparent), lamp, v.s(80f)), v.s(80f) * (0.9f + 0.1f * sin(t * 9f)), lamp)
    drawRect(HouseBeam.copy(alpha = 0.9f), v.p(470f, baseY - 22f), Size(v.s(60f), v.s(44f)))
    val roof = Path().apply {
        moveTo(v.x(445f), v.y(baseY - 22f))
        lineTo(v.x(500f), v.y(baseY - 70f))
        lineTo(v.x(555f), v.y(baseY - 22f))
        close()
    }
    drawPath(roof, HouseTowerRed)
}
