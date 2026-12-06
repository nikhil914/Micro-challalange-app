package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.CrownRowsSession

/** Muted zone tints: distinct from each other but dark enough for light marks on top. */
private val CrownZoneTints = listOf(
    Color(0xFF3B2F7A), Color(0xFF1F5A63), Color(0xFF6A3A55), Color(0xFF52602A),
    Color(0xFF6B4A1F), Color(0xFF2E4C80), Color(0xFF5B2E2E), Color(0xFF2F6B4C),
)

@Composable
fun CrownRowsScreen(session: CrownRowsSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    PuzzleLayout(
        session,
        status = "${session.crownCount} of $n crowns placed",
        controls = { PuzzleHint("Tap once for a dot (a note), twice for a crown, three times to clear. Thick lines mark the zones.") },
    ) {
        Box(Modifier.fillMaxSize()) {
            TileGrid(n, n, Modifier.fillMaxSize(), gap = 0.dp) { cell ->
                val mark = session.markAt(cell)
                val conflict = session.hasConflict(cell)
                PressTile(
                    "Row ${cell / n + 1}, column ${cell % n + 1}, zone ${session.zoneAt(cell) + 1}, " +
                        when (mark) { CrownRowsSession.CROWN -> "crown"; CrownRowsSession.DOT -> "dot"; else -> "empty" } +
                        if (conflict) ", clashes with another crown" else "",
                    { if (session.tap(cell)) onInput() },
                    Modifier.fillMaxSize(),
                    face = CrownZoneTints[session.zoneAt(cell) % CrownZoneTints.size],
                    edge = if (conflict) Palette.Wrong else Color.Black.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(0.dp),
                ) {
                    when (mark) {
                        CrownRowsSession.CROWN -> ArtIcon(GameArt.ICON_CROWN, if (n > 6) 30.dp else 40.dp,
                            color = if (conflict) Palette.Wrong else GameArt.color(GameArt.ICON_CROWN))
                        CrownRowsSession.DOT -> Canvas(Modifier.size(10.dp)) { drawCircle(Palette.TextDim) }
                    }
                }
            }
            // Thick borders between zones; drawn on top, never takes touches.
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.minDimension / n
                val w = cell * 0.07f
                for (i in 0 until n * n) {
                    val r = i / n
                    val c = i % n
                    if (c < n - 1 && session.zoneAt(i) != session.zoneAt(i + 1)) {
                        drawLine(Palette.Night, Offset((c + 1) * cell, r * cell), Offset((c + 1) * cell, (r + 1) * cell), w)
                    }
                    if (r < n - 1 && session.zoneAt(i) != session.zoneAt(i + n)) {
                        drawLine(Palette.Night, Offset(c * cell, (r + 1) * cell), Offset((c + 1) * cell, (r + 1) * cell), w)
                    }
                }
                drawRect(Palette.Night, Offset.Zero, androidx.compose.ui.geometry.Size(cell * n, cell * n),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(w * 1.4f))
            }
        }
    }
}
