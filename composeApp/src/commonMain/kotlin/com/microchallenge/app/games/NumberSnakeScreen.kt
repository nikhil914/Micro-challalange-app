package com.microchallenge.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.challenges.games.NumberSnakeSession

@Composable
fun NumberSnakeScreen(session: NumberSnakeSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    val next = session.nextNumber
    val picked = session.selected
    val status = when {
        picked < 0 -> "Tap a number to continue from it"
        next > 0 -> "Tap an empty square next to ${session.valueAt(picked)} to write $next"
        else -> "${session.valueAt(picked)} is done this way: pick another or switch direction"
    }
    PuzzleLayout(
        session, status,
        controls = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton(
                    if (session.countingUp) "Counting up" else "Counting down",
                    { session.setCountingUp(!session.countingUp); onInput() },
                    Modifier.weight(1f), enabled = session.isActive,
                )
                SoftButton("Erase", { if (session.erase()) onInput() }, Modifier.weight(1f),
                    enabled = session.isActive && picked >= 0 && !session.isGiven(picked) && session.valueAt(picked) > 0)
            }
        },
    ) {
        TileGrid(n, n, Modifier.fillMaxSize(), gap = if (n > 5) 4.dp else 6.dp) { cell ->
            val v = session.valueAt(cell)
            val given = session.isGiven(cell)
            val selected = picked == cell
            val reachable = next > 0 && v == 0 && picked >= 0 && session.adjacent(picked, cell)
            PressTile(
                "Row ${cell / n + 1}, column ${cell % n + 1}, ${if (v == 0) "empty" else "$v"}${if (given) ", given" else ""}" +
                    if (reachable) ", tap to write $next" else "",
                { if (session.tap(cell)) onInput() },
                Modifier.fillMaxSize(),
                face = when {
                    selected -> Palette.Primary.copy(alpha = 0.55f)
                    reachable -> Palette.Accent.copy(alpha = 0.22f)
                    given -> Palette.Surface1
                    else -> Palette.Surface2
                },
                edge = when {
                    selected -> Palette.Text
                    reachable -> Palette.Accent
                    else -> Palette.Outline
                },
                shape = RoundedCornerShape(10.dp),
            ) {
                if (v > 0) {
                    Text("$v", fontFamily = AppFonts.display, fontSize = if (n > 5) 20.sp else 26.sp,
                        fontWeight = if (given) FontWeight.Black else FontWeight.Bold,
                        color = if (given) Palette.Text else Palette.Accent)
                }
            }
        }
    }
}
