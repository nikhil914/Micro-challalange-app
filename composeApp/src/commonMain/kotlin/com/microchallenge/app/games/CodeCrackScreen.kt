package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.challenges.games.CodeCrackSession

@Composable
fun CodeCrackScreen(session: CodeCrackSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val guesses = session.guesses.toList()
    val listState = rememberLazyListState()
    LaunchedEffect(guesses.size) { if (guesses.isNotEmpty()) listState.animateScrollToItem(guesses.size - 1) }
    PuzzleLayout(
        session,
        status = "${session.length} symbols${if (session.repeatsAllowed) ", repeats allowed" else ", no repeats"}",
        boardAspect = 0.9f,
        controls = {
            // Symbol keys.
            Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (s in 0 until session.symbolCount) {
                    PressTile("Add ${GameArt.name(s)}", { if (session.put(s)) onInput() }, Modifier.weight(1f).fillMaxSize(),
                        shape = RoundedCornerShape(12.dp)) {
                        ArtIcon(s, 34.dp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton("Delete", { if (session.backspace()) onInput() }, Modifier.weight(1f), enabled = session.isActive)
                ChunkyButton(
                    "Check", {
                        val g = session.submit()
                        if (g != null) {
                            if (session.solved) feedback.correct() else if (g.exact + g.partial == 0) feedback.wrong()
                            onInput()
                        }
                    },
                    Modifier.weight(1f), enabled = session.isActive && session.isGuessFull, height = 52.dp,
                )
            }
        },
    ) {
        Column(Modifier.fillMaxSize().background(Palette.Surface1, RoundedCornerShape(16.dp)).padding(10.dp)) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(guesses) { i, g ->
                    CodeCrackRow(g.symbols, g.exact, g.partial, "Guess ${i + 1}")
                }
                if (guesses.isEmpty()) {
                    item {
                        Text("Make a first guess. Pegs tell you how close it was.", style = MaterialTheme.typography.bodyMedium,
                            color = Palette.TextDim, modifier = Modifier.padding(8.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Current guess: tap a slot to clear it.
            Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until session.length) {
                    val s = session.slot(i)
                    val locked = session.isRevealed(i)
                    PressTile(
                        "Slot ${i + 1}, ${if (s < 0) "empty" else GameArt.name(s)}${if (locked) ", revealed" else ""}",
                        { if (session.clear(i)) onInput() },
                        Modifier.weight(1f).fillMaxSize(),
                        face = Palette.Surface3,
                        edge = if (locked) Palette.Xp else Palette.Outline,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (s >= 0) ArtIcon(s, 38.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeCrackRow(symbols: List<Int>, exact: Int, partial: Int, label: String) {
    Row(
        Modifier.fillMaxWidth().height(44.dp).background(Palette.Surface2, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp)
            .clearAndSetSemantics {
                contentDescription = "$label: ${symbols.joinToString { GameArt.name(it) }}. $exact gold, $partial silver"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (s in symbols) { ArtIcon(s, 28.dp); Spacer(Modifier.width(4.dp)) }
        Spacer(Modifier.weight(1f))
        // Gold pegs filled, silver pegs as rings: shape tells them apart, not just colour.
        Canvas(Modifier.size(width = (symbols.size * 14).dp, height = 14.dp)) {
            val r = size.height / 2 * 0.8f
            var x = r
            repeat(exact) { drawCircle(Palette.Gold, r, Offset(x, size.height / 2)); x += r * 2.6f }
            repeat(partial) { drawCircle(Palette.Silver, r * 0.85f, Offset(x, size.height / 2), style = Stroke(r * 0.4f)); x += r * 2.6f }
        }
    }
}
