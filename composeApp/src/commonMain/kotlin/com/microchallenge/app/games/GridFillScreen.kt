package com.microchallenge.app.games

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.GridFillSession
import com.microchallenge.core.challenges.games.NumberFillSession

@Composable
fun GridFillScreen(session: GridFillSession, elapsedMs: Long, onInput: () -> Unit) {
    PuzzleLayout(
        session,
        status = "${session.emptyCount} empty squares",
        controls = { PuzzleNumberPad(session.maxValue, session.isActive && session.selected >= 0, { v -> if (session.enter(v)) onInput() }) },
    ) {
        NumberFillGrid(session, onInput, shade = { cell -> session.boxOf(cell) % 2 == 1 })
    }
}

/**
 * The tappable number grid shared by Grid Fill and Skyline. [shade] tints alternate boxes.
 * Inline so it redraws with the screen (see [TileGrid]).
 */
@Composable
inline fun NumberFillGrid(session: NumberFillSession, noinline onInput: () -> Unit, shade: (Int) -> Boolean = { false }) {
    val n = session.size
    TileGrid(n, n, Modifier.fillMaxSize(), gap = if (n > 5) 4.dp else 6.dp) { cell ->
        val v = session.valueAt(cell)
        val given = session.isGiven(cell)
        val selected = session.selected == cell
        val conflict = session.hasConflict(cell)
        val label = buildString {
            append("Row ${cell / n + 1}, column ${cell % n + 1}, ")
            append(if (v == 0) "empty" else "$v")
            if (given) append(", given")
            if (conflict) append(", breaks a rule")
        }
        PressTile(
            label, { if (session.select(cell)) onInput() }, Modifier.fillMaxSize(),
            face = puzzleCellFace(selected, given, shade(cell)),
            edge = puzzleCellEdge(selected, conflict),
            shape = RoundedCornerShape(10.dp),
        ) {
            if (v > 0) {
                Text(
                    "$v", fontFamily = AppFonts.display, fontSize = if (n > 5) 22.sp else 30.sp,
                    fontWeight = if (given) FontWeight.Black else FontWeight.Bold,
                    color = when {
                        conflict -> Palette.Wrong
                        given -> Palette.Text
                        else -> Palette.Accent
                    },
                )
            }
        }
    }
}
