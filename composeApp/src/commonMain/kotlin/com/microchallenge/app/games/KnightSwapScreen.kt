package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.KnightSwapSession
import com.microchallenge.core.challenges.games.KnightSwapSession.Companion.DARK
import com.microchallenge.core.challenges.games.KnightSwapSession.Companion.EMPTY
import com.microchallenge.core.challenges.games.KnightSwapSession.Companion.LIGHT

private val KnightLight = Color(0xFFF4F2FF)
private val KnightDark = Color(0xFF2A2350)

@Composable
fun KnightSwapScreen(session: KnightSwapSession, elapsedMs: Long, onInput: () -> Unit) {
    val targets = session.targets
    PuzzleLayout(
        session,
        status = if (session.selected >= 0) "Tap a glowing square to jump" else "Tap a knight to move it",
        boardAspect = session.columns.toFloat() / session.rows,
        controls = { PuzzleHint("Rings show where each colour must end up: light knights on the dark knights' squares, and back.") },
    ) {
        TileGrid(session.rows, session.columns, Modifier.fillMaxSize(), gap = 4.dp) { cell ->
            val open = session.isOpen(cell)
            val piece = session.pieceAt(cell)
            val selected = session.selected == cell
            val target = cell in targets
            val goal = when {
                session.isLightGoal(cell) -> "light goal"
                session.isDarkGoal(cell) -> "dark goal"
                else -> null
            }
            val checker = (cell / session.columns + cell % session.columns) % 2 == 0
            val label = buildString {
                append("Row ${cell / session.columns + 1}, column ${cell % session.columns + 1}, ")
                append(when { !open -> "blocked"; piece == LIGHT -> "light knight"; piece == DARK -> "dark knight"; else -> "empty" })
                if (goal != null) append(", $goal")
                if (target) append(", can jump here")
            }
            PressTile(
                label, { if (open && session.tap(cell)) onInput() }, Modifier.fillMaxSize(),
                face = when {
                    !open -> Palette.Night
                    selected -> Palette.Primary.copy(alpha = 0.6f)
                    target -> Palette.Accent.copy(alpha = 0.3f)
                    checker -> Palette.Surface3
                    else -> Palette.Surface2
                },
                edge = if (target) Palette.Accent else Palette.Outline,
                shape = RoundedCornerShape(8.dp),
            ) {
                if (open) {
                    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                        val r = size.minDimension / 2
                        val c = Offset(size.width / 2, size.height / 2)
                        // Goal ring in the colour that belongs here, dashed by thickness rather than hue alone.
                        if (session.isLightGoal(cell)) drawCircle(KnightLight.copy(alpha = 0.5f), r * 0.92f, c, style = Stroke(r * 0.08f))
                        if (session.isDarkGoal(cell)) drawCircle(Color(0xFF8B7FD6), r * 0.92f, c, style = Stroke(r * 0.16f))
                        if (piece == LIGHT) drawKnight(c, r * 0.8f, KnightLight, Palette.Night)
                        if (piece == DARK) drawKnight(c, r * 0.8f, KnightDark, Color(0xFFCFCBEB))
                        if (target && piece == EMPTY) drawCircle(Palette.Accent, r * 0.16f, c)
                    }
                }
            }
        }
    }
}

/** Simple horse-head silhouette inside a circle of radius [r]. */
private fun DrawScope.drawKnight(c: Offset, r: Float, fill: Color, rim: Color) {
    val p = Path().apply {
        fun pt(x: Float, y: Float) = Offset(c.x + x * r, c.y + y * r)
        val pts = listOf(
            pt(-0.55f, 0.85f), pt(-0.45f, 0.25f), pt(-0.15f, -0.1f), pt(-0.55f, -0.05f), pt(-0.7f, -0.3f),
            pt(-0.2f, -0.75f), pt(0.05f, -0.95f), pt(0.15f, -0.7f), pt(0.5f, -0.45f), pt(0.6f, 0.2f), pt(0.55f, 0.85f),
        )
        moveTo(pts[0].x, pts[0].y)
        for (q in pts.drop(1)) lineTo(q.x, q.y)
        close()
    }
    drawPath(p, fill)
    drawPath(p, rim, style = Stroke(r * 0.09f))
    drawCircle(rim, r * 0.08f, Offset(c.x + 0.05f * r, c.y - 0.45f * r))
}
