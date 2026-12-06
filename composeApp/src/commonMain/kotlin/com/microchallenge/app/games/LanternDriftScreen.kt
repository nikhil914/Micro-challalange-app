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
import androidx.compose.ui.graphics.StrokeCap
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
import com.microchallenge.core.challenges.games.LanternDriftSession
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val LanternSkyTop = Color(0xFF050A24)
private val LanternSkyBottom = Color(0xFF1E1046)
private val LanternMoon = Color(0xFFFFF1C9)
private val LanternPaper = Color(0xFFFF9B3D)
private val LanternPaperHot = Color(0xFFFFD27A)
private val LanternRed = Color(0xFFE5483A)
private val LanternBranch = Color(0xFF0B0716)
private val LanternLeaf = Color(0xFF1C3A2E)
private val LanternWind = Color(0xFFBFE8FF)
private val LanternFire = Color(0xFFFF5A2A)

private class LanternSky {
    val rng = Random(83)
    val stars = List(90) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
}

@Composable
fun LanternDriftScreen(session: LanternDriftSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(83) }
    val sky = remember(session) { LanternSky() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        LanternDriftSession.FX_GUST -> repeat(14) {
            val side = (fx.rng.nextFloat() - 0.5f) * 160f
            fx.add(e.x - e.b * side, e.y + e.a * side, e.a * (500f + fx.rng.nextFloat() * 400f), e.b * (500f + fx.rng.nextFloat() * 400f),
                0.45f + fx.rng.nextFloat() * 0.3f, LanternWind.copy(alpha = 0.55f), 6f, 0f, 2.5f)
        }
        LanternDriftSession.FX_BURN -> {
            fx.burst(e.x, e.y, 34, listOf(LanternFire, LanternPaperHot, LanternRed), 80f, 420f, 0.8f, 11f, -240f)
            fx.burst(e.x, e.y, 12, listOf(Color(0x66888899)), 30f, 120f, 1.4f, 22f, -120f)
        }
        LanternDriftSession.FX_SAVED -> fx.burst(e.x, 40f, 22, listOf(LanternPaperHot, Color.White), 60f, 300f, 0.9f, 8f, 120f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            LanternDriftSession.FX_SAVED -> { feedback.correct(); if (e.a.toInt() % 5 == 0) feedback.combo(e.a.toInt()) }
            LanternDriftSession.FX_BURN -> feedback.wrong()
        }
    }
    // Embers drift up from each lantern.
    for (l in session.lanterns) if (fx.rng.nextFloat() < 0.35f) {
        fx.add(l.x + (fx.rng.nextFloat() - 0.5f) * 20f, l.y + 30f, l.vx * 0.3f, 30f + fx.rng.nextFloat() * 40f, 0.7f, LanternPaperHot.copy(alpha = 0.7f), 4f, 0f, 0.5f)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.saved} saved",
            right = "${session.burned} burned",
            description = "${session.saved} lanterns saved, ${session.burned} burned",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Night sky with rising lanterns. Swipe to blow wind." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        var lx = v.worldX(down.position.x)
                        var ly = v.worldY(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val x = v.worldX(change.position.x)
                            val y = v.worldY(change.position.y)
                            val dx = x - lx
                            val dy = y - ly
                            if (sqrt(dx * dx + dy * dy) > 50f) {
                                session.gust((x + lx) / 2f, (y + ly) / 2f, dx, dy)
                                lx = x
                                ly = y
                                currentOnInput()
                            }
                            change.consume()
                            if (!change.pressed) break
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(LanternSkyTop, LanternSkyBottom)))
                // Stars drift down slowly with the climb; the moon barely moves.
                for ((sx, sy, k) in sky.stars) {
                    val y = ((sy * size.height + t * session.scroll * v.scale * 0.15f * (0.3f + k)) % size.height)
                    val tw = 0.35f + 0.65f * ((sin(t * 2f + k * 30f) + 1f) / 2f)
                    drawCircle(Color.White.copy(alpha = tw * 0.8f), (0.8f + k * 1.6f) * v.scale * 1.6f, Offset(sx * size.width, y))
                }
                val moon = v.p(800f, 220f + t * 2f)
                drawCircle(Brush.radialGradient(listOf(LanternMoon.copy(alpha = 0.35f), Color.Transparent), moon, v.s(220f)), v.s(220f), moon)
                drawCircle(LanternMoon, v.s(70f), moon)
                drawCircle(LanternSkyTop.copy(alpha = 0.85f), v.s(62f), Offset(moon.x + v.s(28f), moon.y - v.s(14f)))

                // Branches: dark boughs with leaf clusters.
                for (b in session.branches) {
                    val a = v.p(b.rootX, b.rootY)
                    val c = v.p(b.tipX, b.tipY)
                    val w = v.s(LanternDriftSession.BRANCH_R * 2f)
                    drawLine(LanternBranch, a, c, w * 1.25f, StrokeCap.Round)
                    drawLine(Color(0xFF241A36), a, c, w * 0.45f, StrokeCap.Round)
                    val leaves = 6
                    for (k in 1..leaves) {
                        val f = k / (leaves + 1f)
                        val lx = b.rootX + (b.tipX - b.rootX) * f
                        val ly = b.rootY + (b.tipY - b.rootY) * f + if (k % 2 == 0) -26f else 26f
                        val sway = sin(t * 1.6f + b.seed + k) * 4f
                        drawOval(LanternLeaf, v.p(lx - 30f + sway, ly - 14f), Size(v.s(60f), v.s(28f)))
                    }
                }

                fx.draw(this, v, dt)

                for (l in session.lanterns) {
                    val c = v.p(l.x, l.y)
                    val r = v.s(LanternDriftSession.LANTERN_R)
                    val flicker = 0.85f + 0.15f * sin(t * 13f + l.phase * 7f)
                    drawCircle(Brush.radialGradient(listOf(LanternPaper.copy(alpha = 0.45f * flicker), Color.Transparent), c, r * 3.4f), r * 3.4f, c)
                    rotate(l.vx * 0.04f, c) {
                        drawRoundRect(
                            Brush.verticalGradient(listOf(LanternPaperHot, LanternPaper, LanternRed), c.y - r * 1.2f, c.y + r * 1.2f),
                            Offset(c.x - r, c.y - r * 1.2f), Size(r * 2f, r * 2.4f), CornerRadius(r * 0.9f),
                        )
                        drawCircle(Color.White.copy(alpha = 0.55f * flicker), r * 0.45f, Offset(c.x, c.y + r * 0.35f))
                        // Ribs and rim.
                        for (k in -1..1) drawLine(LanternRed.copy(alpha = 0.6f), Offset(c.x + k * r * 0.5f, c.y - r * 1.1f), Offset(c.x + k * r * 0.5f, c.y + r * 1.1f), v.s(2f))
                        drawRoundRect(Color(0xFF5A1B12), Offset(c.x - r * 0.55f, c.y + r * 1.1f), Size(r * 1.1f, r * 0.25f), CornerRadius(r * 0.1f))
                    }
                }
            }
        }
        B9Hint("Swipe across the sky to blow the lanterns clear of the branches.")
    }
}
