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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.microchallenge.core.challenges.games.SnowballSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SnowSlopeTop = Color(0xFF24345E)
private val SnowSlopeBottom = Color(0xFF131C3A)
private val SnowWhite = Color(0xFFF2F7FF)
private val SnowShade = Color(0xFF9FB3D9)
private val SnowPine = Color(0xFF1E6B57)
private val SnowPineDark = Color(0xFF0F3D35)
private val SnowRock = Color(0xFF6A7088)
private val SnowRockDark = Color(0xFF3A3F55)
private val SnowFlake = Color(0xFF8FE3FF)

/** Tracks left in the snow behind the ball, in world units relative to the slope. */
private class SnowTrail {
    val xs = ArrayList<Float>()
    val ys = ArrayList<Float>()
    val rs = ArrayList<Float>()
    var lastRolled = 0f
}

@Composable
fun SnowballScreen(session: SnowballSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val fx = remember(session) { B9Effects(89) }
    val trail = remember(session) { SnowTrail() }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        SnowballSession.FX_CRASH -> {
            fx.burst(e.x, e.y, 30 + e.a.toInt(), listOf(SnowWhite, SnowShade), 120f, 520f, 0.8f, 12f, 0f)
            if (e.b > 0.5f) fx.burst(e.x, e.y, 10, listOf(SnowPine), 60f, 260f, 0.6f, 9f, 0f)
        }
        SnowballSession.FX_FLAKE -> fx.burst(e.x, e.y, 18, listOf(SnowFlake, Color.White), 60f, 300f, 0.6f, 8f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            SnowballSession.FX_CRASH -> feedback.wrong()
            SnowballSession.FX_FLAKE -> feedback.correct()
        }
    }
    // Record the track behind the ball as it rolls.
    val moved = session.rolled - trail.lastRolled
    if (moved > 0f) {
        for (i in trail.ys.indices) trail.ys[i] -= moved
        trail.lastRolled = session.rolled
        trail.xs += session.ballX
        trail.ys += SnowballSession.BALL_Y
        trail.rs += session.radius
        while (trail.ys.isNotEmpty() && trail.ys[0] < -100f) {
            trail.xs.removeAt(0); trail.ys.removeAt(0); trail.rs.removeAt(0)
        }
    }
    // Powder sprays off the ball's sides, more when turning hard.
    val spray = (kotlin.math.abs(session.ballVx) / 600f).coerceIn(0.2f, 1.5f)
    if (fx.rng.nextFloat() < 0.7f * spray) {
        val side = if (session.ballVx >= 0f) -1f else 1f
        fx.add(session.ballX + side * session.radius * 0.8f, SnowballSession.BALL_Y + session.radius * 0.3f,
            side * (80f + fx.rng.nextFloat() * 160f), -session.speed * 0.4f, 0.5f, SnowWhite.copy(alpha = 0.8f), 6f + fx.rng.nextFloat() * 5f, 0f, 2f)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "${session.points.toInt()} pts",
            right = "Size ${(session.radius / SnowballSession.MIN_R * 10f).toInt() / 10f}x",
            description = "${session.points.toInt()} points, snowball ${(session.radius / SnowballSession.MIN_R * 10f).toInt() / 10f} times its starting size",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Snowy slope with trees and rocks. Hold and drag left or right to steer the snowball." }
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        session.steer(v.worldX(down.position.x))
                        currentOnInput()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            session.steer(v.worldX(change.position.x))
                            change.consume()
                            currentOnInput()
                        }
                        session.release()
                        currentOnInput()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val t = session.simSeconds
                drawRect(Brush.verticalGradient(listOf(SnowSlopeTop, SnowSlopeBottom)))
                // Snow ripples rushing up the slope.
                val step = 90f
                var y = -(session.rolled % step)
                while (y < session.worldH) {
                    drawLine(Color.White.copy(alpha = 0.05f), v.p(0f, y), v.p(session.worldW, y + 30f), v.s(3f))
                    y += step
                }
                // Edges of the run.
                drawRect(Color(0xFF0E1530), Offset(0f, 0f), Size(v.x(SnowballSession.EDGE - 20f), size.height))
                drawRect(Color(0xFF0E1530), v.p(session.worldW - SnowballSession.EDGE + 20f, -2000f), Size(size.width, size.height + v.s(4000f)))

                // The track the ball carved.
                for (i in 1 until trail.ys.size) {
                    drawLine(
                        SnowShade.copy(alpha = 0.35f),
                        v.p(trail.xs[i - 1], trail.ys[i - 1]), v.p(trail.xs[i], trail.ys[i]),
                        v.s(trail.rs[i] * 1.3f), StrokeCap.Round,
                    )
                }

                for (th in session.things) {
                    if (th.hit && th.kind == SnowballSession.Kind.FLAKE) continue
                    when (th.kind) {
                        SnowballSession.Kind.TREE -> drawPine(v, th.x, th.y, th.r, th.hit)
                        SnowballSession.Kind.ROCK -> {
                            drawOval(Color.Black.copy(alpha = 0.25f), v.p(th.x - th.r + 10f, th.y - th.r * 0.5f + 12f), Size(v.s(th.r * 2.1f), v.s(th.r * 1.3f)))
                            drawOval(Brush.radialGradient(listOf(SnowRock, SnowRockDark), v.p(th.x - 10f, th.y - 10f), v.s(th.r * 1.4f)),
                                v.p(th.x - th.r, th.y - th.r * 0.7f), Size(v.s(th.r * 2f), v.s(th.r * 1.4f)))
                            drawOval(SnowWhite.copy(alpha = 0.8f), v.p(th.x - th.r * 0.6f, th.y - th.r * 0.7f), Size(v.s(th.r * 1.1f), v.s(th.r * 0.45f)))
                        }
                        SnowballSession.Kind.FLAKE -> {
                            val c = v.p(th.x, th.y)
                            drawCircle(Brush.radialGradient(listOf(SnowFlake.copy(alpha = 0.5f), Color.Transparent), c, v.s(th.r * 2.2f)), v.s(th.r * 2.2f), c)
                            rotate(t * 90f, c) {
                                for (k in 0 until 6) {
                                    val a = k * PI.toFloat() / 3f
                                    drawLine(Color.White, c, Offset(c.x + cos(a) * v.s(th.r), c.y + sin(a) * v.s(th.r)), v.s(4f), StrokeCap.Round)
                                }
                            }
                        }
                    }
                }

                fx.draw(this, v, dt)

                // The snowball: shaded sphere with clumps that roll past.
                val bc = v.p(session.ballX, SnowballSession.BALL_Y)
                val br = v.s(session.radius)
                drawOval(Color.Black.copy(alpha = 0.25f), Offset(bc.x - br * 0.9f, bc.y + br * 0.5f), Size(br * 2f, br * 0.8f))
                val blink = session.shielded && ((t * 12f).toInt() % 2 == 0)
                drawCircle(Brush.radialGradient(listOf(Color.White, SnowWhite, SnowShade), Offset(bc.x - br * 0.3f, bc.y - br * 0.35f), br * 1.4f), br, bc, alpha = if (blink) 0.5f else 1f)
                val roll = session.rolled / session.radius
                for (k in 0 until 5) {
                    val phase = (roll * 0.35f + k / 5f) % 1f
                    val cy = bc.y + br * (phase * 2f - 1f) * 0.8f
                    val cx = bc.x + br * 0.5f * sin(k * 1.9f)
                    val vis = sin(phase * PI.toFloat())
                    drawCircle(SnowShade.copy(alpha = 0.45f * vis), br * 0.12f, Offset(cx, cy))
                }
            }
        }
        B9Hint("Hold and drag to steer. Bigger is worth more but turns slower.")
    }
}

private fun DrawScope.drawPine(v: B9View, x: Float, y: Float, r: Float, hit: Boolean) {
    val c = v.p(x, y)
    drawOval(Color.Black.copy(alpha = 0.3f), Offset(c.x - v.s(r * 0.8f), c.y + v.s(r * 0.4f)), Size(v.s(r * 2.2f), v.s(r)))
    // Top-down pine: three stacked stars of needles.
    for (layer in 0 until 3) {
        val rr = v.s(r * (1.25f - layer * 0.33f))
        val star = Path()
        for (i in 0 until 16) {
            val a = i * PI.toFloat() / 8f + layer * 0.2f
            val rad = if (i % 2 == 0) rr else rr * 0.7f
            val px = c.x + cos(a) * rad
            val py = c.y + sin(a) * rad
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, if (layer % 2 == 0) SnowPineDark else SnowPine)
    }
    drawCircle(if (hit) SnowShade else SnowWhite.copy(alpha = 0.85f), v.s(r * 0.22f), c)
}
