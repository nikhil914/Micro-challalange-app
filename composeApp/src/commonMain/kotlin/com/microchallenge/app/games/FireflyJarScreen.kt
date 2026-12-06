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
import com.microchallenge.core.challenges.games.FireflyJarSession
import kotlin.math.sin

private val FlyNightTop = Color(0xFF060B1F)
private val FlyNightBottom = Color(0xFF10233A)
private val FlyGlow = Color(0xFFD8FF6B)
private val FlyGlowDim = Color(0xFF6E8A2A)
private val FlyLight = Color(0xFFFFE2A1)
private val FlyGrass = Color(0xFF071710)
private val FlyGlass = Color(0x66BFE3FF)
private val FlyBat = Color(0xFF030308)
private val FlyHurt = Color(0xFFFF6B6B)

@Composable
fun FireflyJarScreen(session: FireflyJarSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(87) }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        FireflyJarSession.FX_JAR -> fx.burst(e.x, e.y, 24, listOf(FlyGlow, Color.White), 60f, 320f, 0.9f, 8f, -150f)
        FireflyJarSession.FX_EATEN -> fx.burst(e.x, e.y, 14, listOf(FlyHurt, FlyGlowDim), 60f, 260f, 0.5f, 7f, 300f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            FireflyJarSession.FX_JAR -> { feedback.correct(); if (e.a.toInt() % 5 == 0) feedback.combo(e.a.toInt()) }
            FireflyJarSession.FX_EATEN -> feedback.wrong()
        }
    }
    for (f in session.fireflies) if (session.isBright(f) && fx.rng.nextFloat() < 0.4f) {
        fx.add(f.x, f.y, 0f, 0f, 0.5f, FlyGlow.copy(alpha = 0.45f), 7f)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.jarred} in the jar",
            right = "${session.eaten} lost",
            description = "${session.jarred} fireflies in the jar, ${session.eaten} lost to bats",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Night garden with fireflies and a jar. Hold and drag your light to lead them in." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        session.setLight(v.worldX(down.position.x), v.worldY(down.position.y))
                        currentOnInput()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            session.setLight(v.worldX(change.position.x), v.worldY(change.position.y))
                            change.consume()
                            currentOnInput()
                        }
                        session.releaseLight()
                        currentOnInput()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(FlyNightTop, FlyNightBottom)))
                // Tree silhouettes on both sides.
                drawOval(Color(0xFF040A14), v.p(-260f, 120f), Size(v.s(480f), v.s(900f)))
                drawOval(Color(0xFF040A14), v.p(800f, 260f), Size(v.s(460f), v.s(820f)))

                if (session.lightOn) {
                    val c = v.p(session.lightX, session.lightY)
                    val r = v.s(FireflyJarSession.ATTRACT_R)
                    drawCircle(Brush.radialGradient(listOf(FlyLight.copy(alpha = 0.3f), Color.Transparent), c, r), r, c)
                    drawCircle(FlyLight.copy(alpha = 0.25f), r, c, style = Stroke(v.s(2f)))
                    drawCircle(FlyLight, v.s(16f) * (1f + 0.1f * sin(t * 10f)), c)
                }

                drawJar(v, session.jarX, session.jarHalfMouth, session.jarred, t)

                // Grass along the ground.
                val ground = FireflyJarSession.GROUND_Y
                val grass = Path().apply {
                    moveTo(0f, size.height)
                    var x = -20f
                    while (x <= session.worldW + 20f) {
                        lineTo(v.x(x), v.y(ground + 20f))
                        lineTo(v.x(x + 12f + sin(t * 1.5f + x) * 6f), v.y(ground - 40f - (x * 7f % 50f)))
                        x += 24f
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(grass, FlyGrass)

                fx.draw(this, v, dt)

                for (f in session.fireflies) {
                    val c = v.p(f.x, f.y)
                    val bright = session.isBright(f)
                    val k = if (bright) 1f else 0.25f
                    drawCircle(Brush.radialGradient(listOf(FlyGlow.copy(alpha = 0.55f * k), Color.Transparent), c, v.s(42f)), v.s(42f), c)
                    drawCircle(if (bright) Color.White else FlyGlowDim, v.s(7f), c)
                    if (f.held) drawCircle(FlyLight.copy(alpha = 0.5f), v.s(13f), c, style = Stroke(v.s(2f)))
                }

                for (b in session.bats) {
                    val c = v.p(b.x, b.y)
                    val flap = sin(t * 18f + b.phase)
                    val dir = if (b.vx > 0f) 1f else -1f
                    val w = v.s(70f)
                    val wings = Path().apply {
                        moveTo(c.x, c.y)
                        quadraticTo(c.x - w * 0.5f, c.y - w * 0.6f * flap, c.x - w, c.y - w * 0.2f * flap)
                        quadraticTo(c.x - w * 0.55f, c.y + w * 0.1f, c.x, c.y + w * 0.12f)
                        quadraticTo(c.x + w * 0.55f, c.y + w * 0.1f, c.x + w, c.y - w * 0.2f * flap)
                        quadraticTo(c.x + w * 0.5f, c.y - w * 0.6f * flap, c.x, c.y)
                        close()
                    }
                    drawPath(wings, FlyBat)
                    drawCircle(FlyBat, w * 0.18f, Offset(c.x + dir * w * 0.1f, c.y))
                    drawCircle(FlyHurt, w * 0.04f, Offset(c.x + dir * w * 0.2f, c.y - w * 0.04f))
                }
            }
        }
        B9Hint("Hold your light near fireflies, then lead them slowly into the jar.")
    }
}

private fun DrawScope.drawJar(v: B9View, x: Float, half: Float, jarred: Int, t: Float) {
    val top = FireflyJarSession.JAR_MOUTH_Y
    val bottom = FireflyJarSession.GROUND_Y + 10f
    val body = Path().apply {
        moveTo(v.x(x - half), v.y(top))
        cubicTo(v.x(x - half - 60f), v.y(top + 60f), v.x(x - half - 60f), v.y(bottom), v.x(x - half + 10f), v.y(bottom))
        lineTo(v.x(x + half - 10f), v.y(bottom))
        cubicTo(v.x(x + half + 60f), v.y(bottom), v.x(x + half + 60f), v.y(top + 60f), v.x(x + half), v.y(top))
    }
    // Inner glow grows with the catch.
    val glow = (jarred / 12f).coerceAtMost(1f)
    drawCircle(
        Brush.radialGradient(listOf(FlyGlow.copy(alpha = 0.15f + 0.45f * glow), Color.Transparent), v.p(x, (top + bottom) / 2f), v.s(half + 120f)),
        v.s(half + 120f), v.p(x, (top + bottom) / 2f),
    )
    drawPath(body, FlyGlass.copy(alpha = 0.15f))
    drawPath(body, FlyGlass, style = Stroke(v.s(6f)))
    // Little glowing dots for fireflies already inside.
    for (k in 0 until jarred.coerceAtMost(24)) {
        val px = x + sin(k * 2.3f + t * 0.8f) * (half * 0.8f)
        val py = top + 60f + ((k * 37) % 150) + sin(t * 1.3f + k) * 10f
        drawCircle(FlyGlow.copy(alpha = 0.6f + 0.4f * sin(t * 3f + k)), v.s(5f), v.p(px, py))
    }
    // Rim of the open mouth.
    drawRoundRect(Color(0xFF9FB4D8), v.p(x - half - 10f, top - 14f), Size(v.s(half * 2f + 20f), v.s(16f)), CornerRadius(v.s(8f)))
}
