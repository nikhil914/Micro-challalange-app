package com.microchallenge.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.UntimedPuzzle

/**
 * Shared layout for untimed puzzles: a status line (moves against par, or a game's own
 * words), the square board filling the middle, and the game's controls under it. The host
 * adds the clock above and Hint / Give up below.
 *
 * Inline, so the board is rebuilt each time the screen recomposes (every frame). Puzzle
 * sessions are plain objects, not Compose state, so a skipped board would show old moves.
 */
@Composable
inline fun PuzzleLayout(
    puzzle: UntimedPuzzle,
    status: String,
    modifier: Modifier = Modifier,
    boardAspect: Float = 1f,
    controls: @Composable ColumnScope.() -> Unit = {},
    board: @Composable BoxScope.() -> Unit,
) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (puzzle.solved) "Solved!" else status,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (puzzle.solved) Palette.Correct else Palette.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            "Moves ${puzzle.moves} · par ${puzzle.par}",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextDim,
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.aspectRatio(boardAspect, matchHeightConstraintsFirst = true)) { board() }
        }
        Spacer(Modifier.height(10.dp))
        controls()
    }
}

/** Row of number keys 1..[max] plus a clear key, for the number-placing puzzles. */
@Composable
fun PuzzleNumberPad(max: Int, enabled: Boolean, onNumber: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (v in 1..max) {
            PressTile(
                "Enter $v", { if (enabled) onNumber(v) }, Modifier.weight(1f).fillMaxSize(),
                face = if (enabled) Palette.Surface3 else Palette.Surface1, shape = RoundedCornerShape(12.dp),
            ) {
                Text("$v", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 24.sp,
                    color = if (enabled) Palette.Text else Palette.TextFaint)
            }
        }
        PressTile(
            "Clear square", { if (enabled) onNumber(0) }, Modifier.weight(1f).fillMaxSize(),
            face = Palette.Surface2, shape = RoundedCornerShape(12.dp),
        ) {
            Text("Clear", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                color = if (enabled) Palette.TextDim else Palette.TextFaint)
        }
    }
}

/** Square face colour for a puzzle cell: picked cells glow, given cells sit a little darker. */
fun puzzleCellFace(selected: Boolean, given: Boolean, shade: Boolean = false): Color = when {
    selected -> Palette.Primary.copy(alpha = 0.55f)
    given -> Palette.Surface1
    shade -> Palette.Surface3
    else -> Palette.Surface2
}

/** Border colour for a puzzle cell: coral for a broken rule, bright for the pick. */
fun puzzleCellEdge(selected: Boolean, conflict: Boolean): Color = when {
    conflict -> Palette.Wrong
    selected -> Palette.Text
    else -> Palette.Outline
}

/** Small spacer-padded label, e.g. under a board. */
@Composable
fun PuzzleHint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.TextDim, textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp))
}
