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
import androidx.compose.ui.graphics.drawscope.rotate
import com.microchallenge.core.challenges.games.CompassPuzzle
import com.microchallenge.core.challenges.games.CompassTurnSession
import com.microchallenge.core.challenges.games.Turn

/** Compass Turns: a compass with an arrow for the start heading, then the turns as numbered chips. */
@Composable
fun CompassTurnScreen(session: CompassTurnSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Where do you face?", columns = 4) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(150.dp).clearAndSetSemantics {
                    contentDescription = "Facing ${CompassPuzzle.NAMES[q.start]}. Then " +
                        q.turns.joinToString(", ") { it.spoken }
                },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize().padding(18.dp)) {
                    val c = center
                    val rad = size.minDimension / 2f
                    drawCircle(Palette.Surface2, rad, c)
                    drawCircle(Palette.Outline, rad, c, style = Stroke(3.dp.toPx()))
                    rotate(q.start * 90f, c) {
                        val arrow = Path().apply {
                            moveTo(c.x, c.y - rad * 0.85f)
                            lineTo(c.x + rad * 0.32f, c.y - rad * 0.2f)
                            lineTo(c.x + rad * 0.12f, c.y - rad * 0.2f)
                            lineTo(c.x + rad * 0.12f, c.y + rad * 0.5f)
                            lineTo(c.x - rad * 0.12f, c.y + rad * 0.5f)
                            lineTo(c.x - rad * 0.12f, c.y - rad * 0.2f)
                            lineTo(c.x - rad * 0.32f, c.y - rad * 0.2f)
                            close()
                        }
                        drawPath(arrow, Palette.Accent)
                    }
                }
                CompassLetter("N", Modifier.align(Alignment.TopCenter))
                CompassLetter("S", Modifier.align(Alignment.BottomCenter))
                CompassLetter("W", Modifier.align(Alignment.CenterStart))
                CompassLetter("E", Modifier.align(Alignment.CenterEnd))
            }
            Text(
                "Facing ${CompassPuzzle.NAMES[q.start]}", color = Palette.Text, fontSize = 18.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.clearAndSetSemantics { },
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.clearAndSetSemantics { }) {
                q.turns.withIndex().chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (i, t) -> TurnChip(i + 1, t) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassLetter(text: String, modifier: Modifier) {
    Text(text, modifier = modifier, color = Palette.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Black, fontFamily = AppFonts.display)
}

@Composable
private fun TurnChip(number: Int, turn: Turn) {
    val (word, tint) = when (turn) {
        Turn.RIGHT -> "Right" to Palette.Accent
        Turn.LEFT -> "Left" to Palette.Xp
        Turn.BACK -> "Around" to Palette.Streak
    }
    Row(
        Modifier.background(Palette.Surface2, RoundedCornerShape(50)).border(2.dp, tint, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$number", color = Palette.TextFaint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Text(word, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
