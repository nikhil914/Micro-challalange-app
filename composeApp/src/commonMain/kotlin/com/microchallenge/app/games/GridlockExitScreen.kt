package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.GridlockExitSession
import com.microchallenge.core.challenges.games.GridlockExitSession.Companion.EXIT_ROW
import com.microchallenge.core.challenges.games.GridlockExitSession.Companion.SIDE
import kotlin.math.roundToInt

@Composable
fun GridlockExitScreen(session: GridlockExitSession, elapsedMs: Long, onInput: () -> Unit) {
    // The block being dragged, and how far (in squares, clamped to its free range) it has moved.
    var held by remember(session) { mutableIntStateOf(-1) }
    var shift by remember(session) { mutableFloatStateOf(0f) }
    val input by rememberUpdatedState(onInput)
    // Changes on every move or hint, so the board is redrawn.
    val stamp = session.moves * 1000 + session.hintsUsed
    PuzzleLayout(
        session,
        status = "Slide the gold block out on the right",
        controls = { PuzzleHint("Drag a block along its length. Any distance counts as one move.") },
    ) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Gridlock board, ${session.blocks.size} blocks, gold block in row ${EXIT_ROW + 1}" }
                .pointerInput(session) {
                    val step = size.width.coerceAtMost(size.height) / SIDE.toFloat()
                    detectDragGestures(
                        onDragStart = { o ->
                            val c = (o.x / step).toInt()
                            val r = (o.y / step).toInt()
                            held = if (r in 0 until SIDE && c in 0 until SIDE) session.blockAt(r * SIDE + c) else -1
                            shift = 0f
                        },
                        onDrag = { change, drag ->
                            if (held >= 0) {
                                val b = session.blocks[held]
                                val range = session.slideRange(held)
                                shift = (shift + (if (b.flat) drag.x else drag.y) / step).coerceIn(range.first.toFloat(), range.last.toFloat())
                                change.consume()
                            }
                        },
                        onDragEnd = {
                            if (held >= 0) session.slide(held, shift.roundToInt())
                            held = -1; shift = 0f
                            input()
                        },
                        onDragCancel = { held = -1; shift = 0f },
                    )
                },
        ) {
            if (stamp < 0) return@Canvas
            val step = size.minDimension / SIDE
            drawRoundRect(Palette.Surface1, Offset.Zero, Size(step * SIDE, step * SIDE), CornerRadius(step * 0.2f))
            // Exit gap on the right edge of the gold block's row.
            drawRect(Palette.Correct.copy(alpha = 0.5f), Offset(step * SIDE - step * 0.08f, EXIT_ROW * step + step * 0.1f), Size(step * 0.08f, step * 0.8f))
            for (i in 0 until SIDE * SIDE) {
                drawRoundRect(Palette.Surface2, Offset((i % SIDE) * step + step * 0.06f, (i / SIDE) * step + step * 0.06f),
                    Size(step * 0.88f, step * 0.88f), CornerRadius(step * 0.12f))
            }
            session.blocks.forEachIndexed { i, b ->
                val move = if (i == held) shift * step else 0f
                val x = b.col * step + (if (b.flat) move else 0f)
                val y = b.row * step + (if (b.flat) 0f else move)
                val w = if (b.flat) b.length * step else step
                val h = if (b.flat) step else b.length * step
                val pad = step * 0.08f
                val face = when {
                    i == 0 -> Palette.Gold
                    b.length == 3 -> Palette.Primary
                    else -> Palette.Accent
                }
                drawRoundRect(face, Offset(x + pad, y + pad), Size(w - 2 * pad, h - 2 * pad), CornerRadius(step * 0.2f))
                drawRoundRect(Palette.Night.copy(alpha = 0.25f), Offset(x + pad * 2, y + pad * 2), Size(w - 4 * pad, h - 4 * pad), CornerRadius(step * 0.15f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(step * 0.04f))
            }
        }
    }
}
