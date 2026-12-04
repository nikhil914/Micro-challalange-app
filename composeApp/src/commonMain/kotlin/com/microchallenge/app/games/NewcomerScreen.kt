package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.NewcomerSession
import com.microchallenge.core.challenges.games.NewcomerSession.Phase
import com.microchallenge.core.challenges.games.NewcomerSession.TapResult

private const val NEWCOMER_FLASH_MS = 450L

/** Newcomer: cards (icon plus a number badge) on a grid that reshuffles every round. */
@Composable
fun NewcomerScreen(session: NewcomerSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    var flashAt by remember(session) { mutableLongStateOf(-1L) }
    val currentElapsed by rememberUpdatedState(elapsedMs)
    val phase = session.phase()
    val board = session.currentBoard()
    val round = session.roundCount
    val flashing = flashAt >= 0 && elapsedMs - flashAt < NEWCOMER_FLASH_MS

    fun tap(index: Int) {
        if (session.roundCount != round) return // the board moved on under this touch
        when (session.tap(index)) {
            TapResult.CORRECT -> feedback.correct()
            TapResult.WRONG -> feedback.wrong()
            TapResult.IGNORED -> return
        }
        flashAt = currentElapsed
        onInput()
    }

    val columns = if (session.maxBoard > 9) 4 else 3
    val rows = (session.maxBoard + columns - 1) / columns
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            session.correct, session.mistakes,
            status = when {
                phase == Phase.STUDY -> "Remember these"
                flashing && session.lastTapCorrect == true -> "Nice"
                flashing -> "Not quite"
                else -> "Tap the new card"
            },
            statusColor = when {
                phase == Phase.STUDY -> Palette.Accent
                flashing && session.lastTapCorrect == true -> Palette.Correct
                flashing -> Palette.Wrong
                else -> Palette.TextDim
            },
        )
        Spacer(Modifier.height(16.dp))
        TileGrid(rows, columns, Modifier.weight(1f).fillMaxWidth()) { i ->
            val card = board.getOrNull(i)
            if (card != null) {
                val icon = NewcomerSession.icon(card)
                val number = NewcomerSession.number(card)
                PressTile(
                    "${GameArt.name(icon)} $number", onPress = { tap(i) }, modifier = Modifier.fillMaxSize(),
                    face = Palette.Surface2, edge = Palette.Outline,
                ) {
                    ArtIcon(icon, 50.dp)
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).background(Palette.Xp, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$number", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF2A1A08))
                    }
                }
            }
        }
    }
}
