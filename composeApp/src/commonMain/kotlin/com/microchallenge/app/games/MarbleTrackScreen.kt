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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.games.batches.B9Effects
import com.microchallenge.app.games.batches.B9Hint
import com.microchallenge.app.games.batches.B9Hud
import com.microchallenge.app.games.batches.B9View
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.core.challenges.games.MarbleTrackSession
import com.microchallenge.core.challenges.games.MarbleTrackSession.Piece
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

private val MarbleTileA = Color(0xFF1C1842)
private val MarbleTileB = Color(0xFF221D4E)
private val MarbleGroove = Color(0xFF0B0920)
private val MarbleRail = Color(0xFF8C7CFF)
private val MarbleRailHot = Color(0xFFC7BDFF)
private val MarbleSteelLight = Color(0xFFFFFFFF)
private val MarbleSteel = Color(0xFFB9C3D9)
private val MarbleSteelDark = Color(0xFF4A5474)
private val MarbleGem = Color(0xFF3DF2B0)
private val MarbleGemDeep = Color(0xFF0E9C6B)
private val MarbleBump = Color(0xFFFF6B6B)
private val MarbleGold = Color(0xFFFFC83D)

/** Displayed angle of each tile, eased toward its real quarter turns. */
private class MarbleTrackAnim(n: Int, rot: IntArray) {
    val shown = FloatArray(n) { rot[it] * 90f }
    val target = FloatArray(n) { rot[it] * 90f }
    val last = rot.copyOf()
    var shake = 0f
}

@Composable
fun MarbleTrackScreen(session: MarbleTrackSession, elapsedMs: Long, onInput: () -> Unit) {
    val currentOnInput by rememberUpdatedState(onInput)
    val feedback = LocalGameFeedback.current
    val haptics = LocalHapticFeedback.current
    val fx = remember(session) { B9Effects(82) }
    val anim = remember(session) { MarbleTrackAnim(session.pieces.size, session.rotations) }

    session.advance()
    val dt = fx.frame(elapsedMs)
    val events = fx.take(session.fxEvents)
    for (e in events) when (e.kind) {
        MarbleTrackSession.FX_GEM -> fx.burst(e.x, e.y, 30, listOf(MarbleGem, Color.White, MarbleGold), 120f, 560f, 0.8f, 10f, 300f, 120f)
        MarbleTrackSession.FX_BOUNCE -> {
            fx.burst(e.x, e.y, 18, listOf(MarbleBump, Color.White), 100f, 420f, 0.5f, 8f, 0f)
            anim.shake = 1f
        }
        MarbleTrackSession.FX_LOCKED -> fx.burst(e.x, e.y, 8, listOf(MarbleBump.copy(alpha = 0.6f)), 40f, 160f, 0.4f, 7f, 0f)
    }
    SideEffect {
        for (e in events) when (e.kind) {
            MarbleTrackSession.FX_GEM -> { feedback.correct(); if (e.a >= 3f) feedback.combo(e.a.toInt()) }
            MarbleTrackSession.FX_BOUNCE -> feedback.wrong()
            MarbleTrackSession.FX_LOCKED -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    // Ease every tile toward its quarter turn (always turning clockwise).
    for (i in anim.shown.indices) {
        if (session.rotations[i] != anim.last[i]) {
            val steps = ((session.rotations[i] - anim.last[i]) % 4 + 4) % 4
            anim.target[i] += steps * 90f
            anim.last[i] = session.rotations[i]
        }
        anim.shown[i] += (anim.target[i] - anim.shown[i]) * (1f - exp(-18f * dt))
    }
    anim.shake = (anim.shake - dt * 3f).coerceAtLeast(0f)
    val (mx, my) = session.position()
    if (fx.rng.nextFloat() < 0.8f) fx.add(mx, my, 0f, 0f, 0.35f, MarbleRailHot.copy(alpha = 0.5f), 16f)

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        B9Hud(
            left = "◆ ${session.collected}",
            right = "Run ${session.streak} · Bumps ${session.bounces}",
            description = "${session.collected} gems, ${session.bounces} bounces",
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .semantics { contentDescription = "Track grid, ${MarbleTrackSession.COLS} by ${MarbleTrackSession.ROWS}. Tap a tile to turn it." }
                .pointerInput(session) {
                    detectTapGestures(onPress = { pos ->
                        val v = B9View.fit(size.width.toFloat(), size.height.toFloat(), session.worldW, session.worldH)
                        val c = floor(v.worldX(pos.x) / MarbleTrackSession.TILE).toInt()
                        val r = floor(v.worldY(pos.y) / MarbleTrackSession.TILE).toInt()
                        if (session.rotate(c, r)) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnInput()
                    })
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val v0 = B9View.fit(size.width, size.height, session.worldW, session.worldH)
                val jolt = anim.shake * sin(session.simSeconds * 70f) * v0.s(10f)
                val v = B9View(v0.scale, v0.ox + jolt, v0.oy)
                val tile = MarbleTrackSession.TILE
                val t = session.simSeconds

                for (r in 0 until MarbleTrackSession.ROWS) for (c in 0 until MarbleTrackSession.COLS) {
                    val i = session.idx(c, r)
                    val tl = v.p(c * tile + 6f, r * tile + 6f)
                    val sz = Size(v.s(tile - 12f), v.s(tile - 12f))
                    val under = session.isMarbleTile(c, r)
                    drawRoundRect(
                        Brush.linearGradient(listOf(if ((r + c) % 2 == 0) MarbleTileA else MarbleTileB, MarbleGroove), tl, Offset(tl.x + sz.width, tl.y + sz.height)),
                        tl, sz, CornerRadius(v.s(22f)),
                    )
                    drawRoundRect(
                        (if (under) MarbleRailHot else Color.White).copy(alpha = if (under) 0.45f else 0.08f),
                        tl, sz, CornerRadius(v.s(22f)), style = Stroke(v.s(if (under) 5f else 2f)),
                    )
                    val center = v.p((c + 0.5f) * tile, (r + 0.5f) * tile)
                    rotate(anim.shown[i], center) {
                        drawPiece(v, session.pieces[i], c * tile, r * tile, tile)
                    }
                }

                // Gems.
                for (g in session.gems) {
                    val c = g % MarbleTrackSession.COLS
                    val r = g / MarbleTrackSession.COLS
                    val ctr = v.p((c + 0.5f) * tile, (r + 0.5f) * tile)
                    val s = v.s(34f) * (1f + 0.1f * sin(t * 5f + g))
                    drawCircle(Brush.radialGradient(listOf(MarbleGem.copy(alpha = 0.5f), Color.Transparent), ctr, s * 2.4f), s * 2.4f, ctr)
                    rotate(t * 60f + g * 30f, ctr) {
                        val gem = Path().apply {
                            moveTo(ctr.x, ctr.y - s)
                            lineTo(ctr.x + s * 0.8f, ctr.y)
                            lineTo(ctr.x, ctr.y + s)
                            lineTo(ctr.x - s * 0.8f, ctr.y)
                            close()
                        }
                        drawPath(gem, Brush.linearGradient(listOf(Color.White, MarbleGem, MarbleGemDeep), Offset(ctr.x - s, ctr.y - s), Offset(ctr.x + s, ctr.y + s)))
                    }
                }

                fx.draw(this, v, dt)

                // The marble, with a highlight that spins as it rolls.
                val mc = v.p(mx, my)
                val mr = v.s(36f)
                drawCircle(Color.Black.copy(alpha = 0.35f), mr, Offset(mc.x + mr * 0.2f, mc.y + mr * 0.25f))
                drawCircle(Brush.radialGradient(listOf(MarbleSteelLight, MarbleSteel, MarbleSteelDark), Offset(mc.x - mr * 0.35f, mc.y - mr * 0.4f), mr * 1.5f), mr, mc)
                val roll = session.rolled / 36f
                for (k in 0 until 3) {
                    val a = roll + k * 2.1f
                    drawCircle(MarbleRail.copy(alpha = 0.55f), mr * 0.13f, Offset(mc.x + cos(a) * mr * 0.55f, mc.y + sin(a) * mr * 0.55f))
                }
                drawCircle(Color.White.copy(alpha = 0.9f), mr * 0.22f, Offset(mc.x - mr * 0.38f, mc.y - mr * 0.42f))
            }
        }
        B9Hint("Tap tiles ahead of the marble to turn them. The tile under it is locked.")
    }
}

/** Draws [piece] at rotation 0 in the tile whose top left is (x0,y0). */
private fun DrawScope.drawPiece(v: B9View, piece: Piece, x0: Float, y0: Float, tile: Float) {
    val glow = Stroke(v.s(54f), cap = StrokeCap.Butt)
    val groove = Stroke(v.s(40f), cap = StrokeCap.Butt)
    val rail = Stroke(v.s(4f), cap = StrokeCap.Butt)
    fun straight(vertical: Boolean) {
        val a = if (vertical) v.p(x0 + tile / 2f, y0) else v.p(x0, y0 + tile / 2f)
        val b = if (vertical) v.p(x0 + tile / 2f, y0 + tile) else v.p(x0 + tile, y0 + tile / 2f)
        drawLine(MarbleRail.copy(alpha = 0.22f), a, b, glow.width)
        drawLine(MarbleGroove, a, b, groove.width)
        val off = v.s(18f)
        if (vertical) {
            drawLine(MarbleRail, Offset(a.x - off, a.y), Offset(b.x - off, b.y), rail.width)
            drawLine(MarbleRail, Offset(a.x + off, a.y), Offset(b.x + off, b.y), rail.width)
        } else {
            drawLine(MarbleRail, Offset(a.x, a.y - off), Offset(b.x, b.y - off), rail.width)
            drawLine(MarbleRail, Offset(a.x, a.y + off), Offset(b.x, b.y + off), rail.width)
        }
    }
    when (piece) {
        Piece.STRAIGHT -> straight(true)
        Piece.CROSS -> { straight(true); straight(false) }
        Piece.CURVE -> {
            // Quarter circle around the top-right corner, joining the top and right edges.
            val corner = v.p(x0 + tile, y0)
            fun arc(radius: Float, color: Color, stroke: Stroke) {
                val r = v.s(radius)
                drawArc(color, 90f, 90f, false, Offset(corner.x - r, corner.y - r), Size(r * 2f, r * 2f), style = stroke)
            }
            arc(tile / 2f, MarbleRail.copy(alpha = 0.22f), glow)
            arc(tile / 2f, MarbleGroove, groove)
            arc(tile / 2f - 18f, MarbleRail, rail)
            arc(tile / 2f + 18f, MarbleRail, rail)
        }
    }
    // Bolt in the middle of each tile, so turning reads as a dial.
    drawCircle(MarbleRail.copy(alpha = 0.25f), v.s(6f), v.p(x0 + tile * 0.18f, y0 + tile * 0.82f))
    if (piece == Piece.CURVE) drawCircle(MarbleRailHot.copy(alpha = 0.3f), v.s(4f), v.p(x0 + tile * 0.82f, y0 + tile * 0.18f))
}
