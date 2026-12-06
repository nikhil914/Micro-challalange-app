package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.IslandBridgesSession

@Composable
fun IslandBridgesScreen(session: IslandBridgesSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    // Changes on every move or hint, so the bridge drawing is redrawn.
    val stamp = session.moves * 1000 + session.hintsUsed
    PuzzleLayout(
        session,
        status = if (session.picked >= 0) "Now tap an island in line with it" else "Tap two islands to add a bridge",
        controls = { PuzzleHint("Each number is how many bridges touch that island. Tap a pair again for a double bridge, a third time to remove it. Bridges never cross, and every island must be joined.") },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (stamp < 0) return@Canvas
            val step = size.minDimension / n
            fun centre(i: Int) = session.islands[i].let { Offset((it % n + 0.5f) * step, (it / n + 0.5f) * step) }
            for (l in session.links.indices) {
                val count = session.bridgesOn(l)
                if (count == 0) continue
                val a = centre(session.links[l].a)
                val b = centre(session.links[l].b)
                val flat = a.y == b.y
                val gap = if (count == 2) step * 0.12f else 0f
                for (k in 0 until count) {
                    val off = if (count == 1) 0f else if (k == 0) -gap else gap
                    val shift = if (flat) Offset(0f, off) else Offset(off, 0f)
                    drawLine(Palette.Accent, a + shift, b + shift, step * 0.07f, StrokeCap.Round)
                }
            }
        }
        TileGrid(n, n, Modifier.fillMaxSize(), gap = 0.dp) { cell ->
            val i = session.islandAt(cell)
            if (i >= 0) {
                val have = session.degree(i)
                val need = session.need[i]
                val picked = session.picked == i
                PressTile(
                    "Island needing $need bridges, has $have${if (picked) ", picked" else ""}",
                    { session.tapIsland(i); onInput() },
                    Modifier.fillMaxSize().padding(3.dp),
                    face = when { picked -> Palette.Primary; have == need -> Palette.Correct.copy(alpha = 0.45f); else -> Palette.Surface3 },
                    edge = when { picked -> Palette.Text; have > need -> Palette.Wrong; else -> Palette.Outline },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("$need", fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                        fontSize = if (n > 7) 16.sp else 22.sp, color = if (have > need) Palette.Wrong else Palette.Text)
                }
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    }
}
