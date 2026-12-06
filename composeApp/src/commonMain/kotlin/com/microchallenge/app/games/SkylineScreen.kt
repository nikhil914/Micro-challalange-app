package com.microchallenge.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.SkylineSession

@Composable
fun SkylineScreen(session: SkylineSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    PuzzleLayout(
        session,
        status = "Edge numbers: towers seen from there",
        controls = { PuzzleNumberPad(n, session.isActive && session.selected >= 0, { v -> if (session.enter(v)) onInput() }) },
    ) {
        // (n + 2) x (n + 2) frame: clues on the edges, the grid in the middle.
        Column(Modifier.fillMaxSize()) {
            SkylineClueRow(session.top, "from the top", Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().weight(n.toFloat())) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    for (r in 0 until n) SkylineClue(session.left[r], "Row ${r + 1} from the left", Modifier.weight(1f))
                }
                Box(Modifier.weight(n.toFloat()).fillMaxHeight()) { NumberFillGrid(session, onInput) }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    for (r in 0 until n) SkylineClue(session.right[r], "Row ${r + 1} from the right", Modifier.weight(1f))
                }
            }
            SkylineClueRow(session.bottom, "from the bottom", Modifier.weight(1f))
        }
    }
}

@Composable
private fun SkylineClueRow(clues: IntArray, side: String, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Box(Modifier.weight(1f))
        for (c in clues.indices) SkylineClue(clues[c], "Column ${c + 1} $side", Modifier.weight(1f))
        Box(Modifier.weight(1f))
    }
}

@Composable
private fun SkylineClue(value: Int, where: String, modifier: Modifier) {
    Box(
        modifier.fillMaxSize().semantics { contentDescription = if (value > 0) "$where: $value towers seen" else "$where: no clue" },
        contentAlignment = Alignment.Center,
    ) {
        if (value > 0) {
            Text("$value", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Palette.Xp)
        }
    }
}
