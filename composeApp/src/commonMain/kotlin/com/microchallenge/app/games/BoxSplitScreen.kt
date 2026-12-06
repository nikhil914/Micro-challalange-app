package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.BoxSplitSession

@Composable
fun BoxSplitScreen(session: BoxSplitSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    // A drag (or two taps: one corner, then the other) draws a rectangle.
    var anchor by remember(session) { mutableIntStateOf(-1) }
    var dragTo by remember(session) { mutableIntStateOf(-1) }
    val input by rememberUpdatedState(onInput)
    val covered = session.boxes.sumOf { it.area }
    // Changes on every draw, erase or hint, so the canvas below redraws (the session isn't Compose state).
    val stamp = session.moves * 1000 + session.hintsUsed + session.boxes.size * 7
    fun cellAt(o: Offset, px: IntSize): Int {
        val side = minOf(px.width, px.height).toFloat()
        val c = (o.x / side * n).toInt()
        val r = (o.y / side * n).toInt()
        return if (r in 0 until n && c in 0 until n) r * n + c else -1
    }
    PuzzleLayout(
        session,
        status = if (anchor >= 0 && dragTo < 0) "Now tap the opposite corner" else "$covered of ${session.cellCount} squares boxed",
        controls = { PuzzleHint("Drag from corner to corner, or tap two corners. Tap a box to remove it.") },
    ) {
        Box(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Box Split board, ${session.boxes.size} rectangles drawn, $covered of ${session.cellCount} squares covered" }
                .pointerInput(session) {
                    detectDragGestures(
                        onDragStart = { o -> anchor = cellAt(o, size); dragTo = anchor },
                        onDrag = { change, _ -> cellAt(change.position, size).let { if (it >= 0) dragTo = it } },
                        onDragEnd = {
                            if (anchor >= 0 && dragTo >= 0) session.draw(anchor, dragTo)
                            anchor = -1; dragTo = -1
                            input()
                        },
                        onDragCancel = { anchor = -1; dragTo = -1 },
                    )
                }
                .pointerInput(session) {
                    detectTapGestures(onTap = { o ->
                        val cell = cellAt(o, size)
                        if (cell < 0) return@detectTapGestures
                        when {
                            anchor >= 0 -> { session.draw(anchor, cell); anchor = -1 }
                            session.boxAt(cell) != null -> session.erase(cell)
                            else -> anchor = cell
                        }
                        input()
                    })
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (stamp < 0) return@Canvas
                val cell = size.minDimension / n
                for (i in 0 until n * n) {
                    drawRect(if ((i / n + i % n) % 2 == 0) Palette.Surface2 else Palette.Surface1,
                        Offset((i % n) * cell, (i / n) * cell), Size(cell, cell))
                }
                val pad = cell * 0.08f
                for (b in session.boxes) {
                    val tl = Offset(b.left * cell + pad, b.top * cell + pad)
                    val sz = Size((b.right - b.left + 1) * cell - 2 * pad, (b.bottom - b.top + 1) * cell - 2 * pad)
                    val ok = session.isValid(b)
                    val tint = if (ok) Palette.Correct else Palette.Primary
                    drawRoundRect(tint.copy(alpha = 0.28f), tl, sz, CornerRadius(cell * 0.18f))
                    // Valid boxes get a solid edge, others a thin one: shape of the edge, not only colour.
                    drawRoundRect(tint, tl, sz, CornerRadius(cell * 0.18f), style = Stroke(if (ok) cell * 0.07f else cell * 0.035f))
                }
                if (anchor >= 0) {
                    val end = if (dragTo >= 0) dragTo else anchor
                    val top = minOf(anchor / n, end / n)
                    val left = minOf(anchor % n, end % n)
                    val bottom = maxOf(anchor / n, end / n)
                    val right = maxOf(anchor % n, end % n)
                    drawRoundRect(
                        Palette.Accent, Offset(left * cell + pad, top * cell + pad),
                        Size((right - left + 1) * cell - 2 * pad, (bottom - top + 1) * cell - 2 * pad),
                        CornerRadius(cell * 0.18f), style = Stroke(cell * 0.06f),
                    )
                }
            }
            TileGrid(n, n, Modifier.fillMaxSize(), gap = 0.dp) { cell ->
                val clue = session.clueAt(cell)
                if (clue > 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("$clue", fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                            fontSize = if (n > 6) 20.sp else 26.sp, color = Palette.Text)
                    }
                }
            }
        }
    }
}
