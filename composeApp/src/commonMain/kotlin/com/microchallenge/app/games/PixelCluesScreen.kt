package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.PixelCluesSession

@Composable
fun PixelCluesScreen(session: PixelCluesSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    var cross by remember(session) { mutableStateOf(false) }
    // Clue bands take room in proportion to the longest clue list on each side.
    val left = (session.rowClues.maxOf { it.size }.coerceAtLeast(1) * 0.55f).coerceAtLeast(1f)
    val top = (session.columnClues.maxOf { it.size }.coerceAtLeast(1) * 0.55f).coerceAtLeast(1f)
    val filled = (0 until session.cellCount).count { session.mark(it) == PixelCluesSession.Mark.FILLED }
    PuzzleLayout(
        session,
        status = "$filled squares filled",
        boardAspect = (left + n) / (top + n),
        controls = {
            Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelModeTile("Fill", !cross, Modifier.weight(1f)) { cross = false }
                PixelModeTile("Cross out", cross, Modifier.weight(1f)) { cross = true }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().weight(top)) {
                Box(Modifier.weight(left))
                for (c in 0 until n) {
                    val clue = session.columnClues[c]
                    Column(
                        Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Column ${c + 1} clue ${clue.joinToString(" ")}" },
                        verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        for (v in clue) PixelClueText(v, session.isColumnDone(c))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().weight(n.toFloat())) {
                Column(Modifier.weight(left).fillMaxHeight()) {
                    for (r in 0 until n) {
                        val clue = session.rowClues[r]
                        Row(
                            Modifier.weight(1f).fillMaxWidth().padding(end = 4.dp)
                                .semantics { contentDescription = "Row ${r + 1} clue ${clue.joinToString(" ")}" },
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (v in clue) PixelClueText(v, session.isRowDone(r))
                        }
                    }
                }
                Box(Modifier.weight(n.toFloat()).fillMaxHeight()) {
                    TileGrid(n, n, Modifier.fillMaxSize(), gap = 3.dp) { cell ->
                        val mark = session.mark(cell)
                        val what = when (mark) {
                            PixelCluesSession.Mark.FILLED -> "filled"
                            PixelCluesSession.Mark.CROSSED -> "crossed out"
                            PixelCluesSession.Mark.EMPTY -> "empty"
                        }
                        PressTile(
                            "Row ${cell / n + 1}, column ${cell % n + 1}, $what",
                            { if (session.tap(cell, cross)) onInput() }, Modifier.fillMaxSize(),
                            face = if (mark == PixelCluesSession.Mark.FILLED) Palette.Accent else Palette.Surface2,
                            edge = if (mark == PixelCluesSession.Mark.FILLED) Palette.Accent else Palette.Outline,
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            if (mark == PixelCluesSession.Mark.CROSSED) {
                                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                                    val w = size.minDimension * 0.12f
                                    drawLine(Palette.TextDim, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
                                    drawLine(Palette.TextDim, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelClueText(value: Int, done: Boolean) {
    Text(
        "$value", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 15.sp,
        color = if (done) Palette.TextFaint else Palette.Xp, textAlign = TextAlign.Center,
    )
}

@Composable
private fun PixelModeTile(label: String, on: Boolean, modifier: Modifier, onPick: () -> Unit) {
    PressTile(
        "$label mode${if (on) ", selected" else ""}", onPick, modifier.fillMaxHeight(),
        face = if (on) Palette.Primary.copy(alpha = 0.55f) else Palette.Surface2,
        edge = if (on) Palette.Text else Palette.Outline, shape = RoundedCornerShape(12.dp),
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (on) Palette.Text else Palette.TextDim)
    }
}
