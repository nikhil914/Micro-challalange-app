package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.SumCagesSession

@Composable
fun SumCagesScreen(session: SumCagesSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    PuzzleLayout(
        session,
        status = "Each row and column once; cages add up",
        controls = { PuzzleNumberPad(session.maxValue, session.isActive && session.selected >= 0, { v -> if (session.enter(v)) onInput() }) },
    ) {
        TileGrid(n, n, Modifier.fillMaxSize(), gap = 0.dp) { cell ->
            val v = session.valueAt(cell)
            val given = session.isGiven(cell)
            val selected = session.selected == cell
            val conflict = session.hasConflict(cell)
            val sum = session.sumLabelAt(cell)
            val label = buildString {
                append("Row ${cell / n + 1}, column ${cell % n + 1}, ")
                append(if (v == 0) "empty" else "$v")
                if (sum > 0) append(", cage adds to $sum")
                if (given) append(", given")
                if (conflict) append(", breaks a rule")
            }
            PressTile(
                label, { if (session.select(cell)) onInput() }, Modifier.fillMaxSize(),
                face = puzzleCellFace(selected, given, session.cageOf[cell] % 2 == 1),
                edge = if (selected || conflict) puzzleCellEdge(selected, conflict) else Palette.Surface1,
                shape = RoundedCornerShape(0.dp),
            ) {
                if (v > 0) {
                    Text(
                        "$v", fontFamily = AppFonts.display, fontSize = if (n > 5) 22.sp else 28.sp,
                        fontWeight = if (given) FontWeight.Black else FontWeight.Bold,
                        color = when { conflict -> Palette.Wrong; given -> Palette.Text; else -> Palette.Accent },
                    )
                }
                if (sum > 0) {
                    Text("$sum", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Palette.Xp,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 2.dp))
                }
            }
        }
        // Cage walls: a bright line wherever two neighbouring squares sit in different cages.
        Canvas(Modifier.fillMaxSize()) {
            val step = size.minDimension / n
            val w = step * 0.06f
            for (cell in 0 until n * n) {
                val r = cell / n
                val c = cell % n
                if (c + 1 < n && session.cageOf[cell] != session.cageOf[cell + 1]) {
                    drawLine(Palette.Text, Offset((c + 1) * step, r * step), Offset((c + 1) * step, (r + 1) * step), w, StrokeCap.Round)
                }
                if (r + 1 < n && session.cageOf[cell] != session.cageOf[cell + n]) {
                    drawLine(Palette.Text, Offset(c * step, (r + 1) * step), Offset((c + 1) * step, (r + 1) * step), w, StrokeCap.Round)
                }
            }
            drawRect(Palette.Text, style = Stroke(w * 1.4f))
        }
    }
}
