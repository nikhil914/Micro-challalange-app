package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.GameColors
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.PaintSpillSession

@Composable
fun PaintSpillScreen(session: PaintSpillSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val patch = session.patchCells
    val colors = GameColors.entries
    PuzzleLayout(
        session,
        status = "Patch ${patch.size} of ${session.cellCount} squares",
        controls = {
            Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until session.colorCount) {
                    val current = c == session.current
                    PressTile(
                        "Spill ${colors[c].label}${if (current) ", current colour" else ""}",
                        {
                            val before = session.patchSize
                            if (session.spill(c)) {
                                if (session.patchSize - before >= 6) feedback.correct()
                                onInput()
                            }
                        },
                        Modifier.weight(1f).fillMaxSize(),
                        face = if (current) Palette.Surface1 else colors[c].color,
                        edge = if (current) Palette.TextFaint else Palette.Text,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        // Dark ink on light paints, white on dark ones.
                        val ink = when {
                            current -> Palette.TextFaint
                            colors[c].color.luminance() > 0.35f -> Palette.Night
                            else -> Color.White
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Canvas(Modifier.size(22.dp)) { drawPaintMark(c, Offset(size.width / 2, size.height / 2), size.minDimension / 2, ink) }
                            Text(colors[c].label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ink)
                        }
                    }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Paint board, patch covers ${patch.size} of ${session.cellCount} squares" }) {
            val n = session.size
            val cell = size.minDimension / n
            for (i in 0 until session.cellCount) {
                val x = (i % n) * cell
                val y = (i / n) * cell
                val col = session.colorAt(i)
                drawRect(colors[col].color, Offset(x, y), Size(cell, cell))
                if (i in patch) {
                    drawRect(Color.White.copy(alpha = 0.12f), Offset(x, y), Size(cell, cell))
                } else {
                    drawPaintMark(col, Offset(x + cell / 2, y + cell / 2), cell * 0.2f, Color.Black.copy(alpha = 0.35f))
                }
            }
            // Outline the patch's outer edge.
            for (i in patch) {
                val x = (i % n) * cell
                val y = (i / n) * cell
                val stroke = cell * 0.08f
                if (i % n == 0 || (i - 1) !in patch) drawLine(Color.White, Offset(x, y), Offset(x, y + cell), stroke)
                if (i % n == n - 1 || (i + 1) !in patch) drawLine(Color.White, Offset(x + cell, y), Offset(x + cell, y + cell), stroke)
                if (i < n || (i - n) !in patch) drawLine(Color.White, Offset(x, y), Offset(x + cell, y), stroke)
                if (i >= n * (n - 1) || (i + n) !in patch) drawLine(Color.White, Offset(x, y + cell), Offset(x + cell, y + cell), stroke)
            }
            drawRoundRect(Palette.Outline, Offset.Zero, Size(cell * n, cell * n), CornerRadius(8f), style = Stroke(3f))
        }
    }
}

/** A different small shape for every paint colour, so colours are never the only cue. */
private fun DrawScope.drawPaintMark(color: Int, c: Offset, r: Float, tint: Color) {
    when (color) {
        0 -> drawCircle(tint, r * 0.8f, c)
        1 -> drawRect(tint, Offset(c.x - r * 0.7f, c.y - r * 0.7f), Size(r * 1.4f, r * 1.4f))
        2 -> drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.8f); lineTo(c.x - r, c.y + r * 0.8f); close() }, tint)
        3 -> drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close() }, tint)
        4 -> drawCircle(tint, r * 0.75f, c, style = Stroke(r * 0.35f))
        else -> {
            drawRect(tint, Offset(c.x - r, c.y - r * 0.28f), Size(r * 2, r * 0.56f))
            drawRect(tint, Offset(c.x - r * 0.28f, c.y - r), Size(r * 0.56f, r * 2))
        }
    }
}
