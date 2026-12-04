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
import com.microchallenge.core.challenges.games.ArrowMazeSession

/** Arrow Maze: a grid of arrows; the start square glows cyan with a ring, the hop count sits on top. */
@Composable
fun ArrowMazeScreen(session: ArrowMazeSession, elapsedMs: Long, onInput: () -> Unit) {
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    val q = session.current
    val n = q.size
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status("Where do you land?", session.streak), pick.statusColor())
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "Start at row ${q.start / n + 1} column ${q.start % n + 1}, hop ${q.steps} times"
                liveRegion = LiveRegionMode.Polite
            },
        ) {
            Box(Modifier.size(22.dp).border(3.dp, Palette.Accent, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text("Start, then hop", color = Palette.TextDim, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.background(Palette.Xp, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 2.dp)) {
                Text("${q.steps}", fontSize = 32.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Color(0xFF2A1A08))
            }
            Spacer(Modifier.width(10.dp))
            Text("times", color = Palette.TextDim, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        TileGrid(n, n, Modifier.weight(1f).fillMaxWidth(), gap = 6.dp) { cell ->
            val isStart = cell == q.start
            val dir = q.arrows[cell]
            val label = "Row ${cell / n + 1} column ${cell % n + 1}, arrow ${MAZE_DIRS[dir]}" + if (isStart) ", start" else ""
            PressTile(
                label, onPress = { pick.choose(cell) }, modifier = Modifier.fillMaxSize(),
                face = if (isStart) Palette.Accent.copy(alpha = 0.22f) else Palette.Surface2,
                edge = if (isStart) Palette.Accent else Palette.Outline,
                shape = RoundedCornerShape(12.dp),
            ) {
                Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                    val c = center
                    val r = size.minDimension / 2f
                    if (isStart) drawCircle(Palette.Accent, r, c, style = Stroke(3.dp.toPx()))
                    rotate(dir * 90f, c) {
                        val arrow = Path().apply {
                            moveTo(c.x, c.y - r * 0.7f)
                            lineTo(c.x + r * 0.45f, c.y - r * 0.1f)
                            lineTo(c.x + r * 0.15f, c.y - r * 0.1f)
                            lineTo(c.x + r * 0.15f, c.y + r * 0.6f)
                            lineTo(c.x - r * 0.15f, c.y + r * 0.6f)
                            lineTo(c.x - r * 0.15f, c.y - r * 0.1f)
                            lineTo(c.x - r * 0.45f, c.y - r * 0.1f)
                            close()
                        }
                        drawPath(arrow, if (isStart) Palette.Accent else Palette.Text)
                    }
                }
            }
        }
    }
}

private val MAZE_DIRS = listOf("up", "right", "down", "left")
