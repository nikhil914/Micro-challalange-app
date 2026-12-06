package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.ZeroOneSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ZeroOneSun = Color(0xFFFFC83D)

@Composable
fun ZeroOneScreen(session: ZeroOneSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    val empty = (0 until session.cellCount).count { session.valueAt(it) == 0 }
    PuzzleLayout(
        session,
        status = "$empty empty · tap: sun, moon, clear",
        controls = { PuzzleHint("No three alike in a row. Each row and column: half suns, half moons.") },
    ) {
        TileGrid(n, n, Modifier.fillMaxSize(), gap = if (n > 4) 5.dp else 8.dp) { cell ->
            val v = session.valueAt(cell)
            val given = session.isGiven(cell)
            val conflict = session.hasConflict(cell)
            val name = when (v) { ZeroOneSession.SUN -> "sun"; ZeroOneSession.MOON -> "moon"; else -> "empty" }
            PressTile(
                "Row ${cell / n + 1}, column ${cell % n + 1}, $name${if (given) ", given" else ""}${if (conflict) ", breaks a rule" else ""}",
                { if (session.tap(cell)) onInput() },
                Modifier.fillMaxSize(),
                face = puzzleCellFace(false, given),
                edge = puzzleCellEdge(false, conflict),
                shape = RoundedCornerShape(12.dp),
            ) {
                val side: Dp = if (n > 4) 34.dp else 52.dp
                when (v) {
                    ZeroOneSession.SUN -> ZeroOneSunIcon(side, dim = !given)
                    ZeroOneSession.MOON -> ArtIcon(GameArt.ICON_MOON, side, color = if (given) Color(0xFFB388FF) else Color(0xFF9C7BE0))
                }
            }
        }
    }
}

/** A sun: disc plus eight rays, so it never depends on colour to tell it from the moon. */
@Composable
private fun ZeroOneSunIcon(side: Dp, dim: Boolean) {
    Canvas(Modifier.size(side)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        val col = if (dim) ZeroOneSun.copy(alpha = 0.85f) else ZeroOneSun
        drawCircle(col, r * 0.48f, c)
        for (i in 0 until 8) {
            val a = i * PI / 4
            val from = Offset(c.x + (cos(a) * r * 0.66f).toFloat(), c.y + (sin(a) * r * 0.66f).toFloat())
            val to = Offset(c.x + (cos(a) * r * 0.95f).toFloat(), c.y + (sin(a) * r * 0.95f).toFloat())
            drawLine(col, from, to, strokeWidth = r * 0.14f, cap = StrokeCap.Round)
        }
        drawCircle(Palette.Night.copy(alpha = 0.25f), r * 0.48f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.06f))
    }
}
