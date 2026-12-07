package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.BeamBounceSession

@Composable
fun BeamBounceScreen(session: BeamBounceSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    val beam = session.beam
    val lit = beam.toSet()
    PuzzleLayout(
        session,
        status = "${session.litCount} of ${session.targets.size} stars lit",
        controls = { PuzzleHint("Tap a mirror to turn it. Light every star with the beam from the left.") },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = size.minDimension / n
            for (i in 0 until n * n) {
                drawRoundRect(Palette.Surface2, Offset((i % n) * step + 2f, (i / n) * step + 2f), Size(step - 4f, step - 4f), CornerRadius(step * 0.12f))
            }
            fun centre(cell: Int) = Offset((cell % n + 0.5f) * step, (cell / n + 0.5f) * step)
            // The beam: from the left edge through each square, then off the board.
            var from = Offset(0f, (session.entryRow + 0.5f) * step)
            var dr = 0
            var dc = 1
            val width = step * 0.1f
            for (cell in beam) {
                val c = centre(cell)
                drawLine(Palette.Accent.copy(alpha = 0.35f), from, c, width * 2.4f, StrokeCap.Round)
                drawLine(Palette.Accent, from, c, width, StrokeCap.Round)
                from = c
                val m = session.mirrors.indexOf(cell)
                if (m >= 0) {
                    val ndr = if (session.isSlash(m)) -dc else dc
                    val ndc = if (session.isSlash(m)) -dr else dr
                    dr = ndr; dc = ndc
                }
            }
            val out = from + Offset(dc * step * 0.5f, dr * step * 0.5f)
            drawLine(Palette.Accent, from, out, width, StrokeCap.Round)
            // Entry arrow at the left edge.
            val e = Offset(0f, (session.entryRow + 0.5f) * step)
            drawLine(Palette.Text, e + Offset(-step * 0.02f, -step * 0.2f), e + Offset(step * 0.18f, 0f), step * 0.06f, StrokeCap.Round)
            drawLine(Palette.Text, e + Offset(-step * 0.02f, step * 0.2f), e + Offset(step * 0.18f, 0f), step * 0.06f, StrokeCap.Round)
            for (t in session.targets) {
                val on = t in lit
                drawStar(centre(t), step * 0.3f, if (on) Palette.Xp else Palette.TextFaint, filled = on)
            }
            for (m in session.mirrors.indices) {
                val c = centre(session.mirrors[m])
                val h = step * 0.36f
                val a = if (session.isSlash(m)) Offset(-h, h) else Offset(-h, -h)
                drawLine(Palette.Text, c + a, c - a, step * 0.1f, StrokeCap.Round)
            }
        }
        TileGrid(n, n, Modifier.fillMaxSize(), gap = 0.dp) { cell ->
            val m = session.mirrors.indexOf(cell)
            if (m >= 0) {
                PressTile(
                    "Mirror at row ${cell / n + 1}, column ${cell % n + 1}, leaning ${if (session.isSlash(m)) "right" else "left"}",
                    { if (session.tap(cell)) onInput() }, Modifier.fillMaxSize(),
                    face = Color.Transparent, edge = Color.Transparent, shape = RoundedCornerShape(0.dp),
                ) {}
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(c: Offset, r: Float, color: Color, filled: Boolean) {
    val path = androidx.compose.ui.graphics.Path()
    for (k in 0 until 10) {
        val radius = if (k % 2 == 0) r else r * 0.45f
        val a = -kotlin.math.PI / 2 + k * kotlin.math.PI / 5
        val p = Offset(c.x + radius * kotlin.math.cos(a).toFloat(), c.y + radius * kotlin.math.sin(a).toFloat())
        if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    if (filled) drawPath(path, color) else drawPath(path, color, style = Stroke(r * 0.15f))
}
