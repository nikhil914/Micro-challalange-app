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
import com.microchallenge.core.challenges.games.RunningTotalSession
import com.microchallenge.core.challenges.games.RunningTotalSession.Phase

/**
 * Running Total: the start number and each step flash in the middle, with a dot per item below.
 * The four totals only show their numbers while answering, so they never give the sum away.
 */
@Composable
fun RunningTotalScreen(session: RunningTotalSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val phase = session.phase()
    val round = session.round
    val answeredAtCompose = session.answeredCount

    fun choose(i: Int) {
        if (session.answeredCount != answeredAtCompose) return
        val ok = session.answer(i)
        if (session.answeredCount == answeredAtCompose) return
        if (ok) feedback.correct() else feedback.wrong()
        onInput()
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            session.correct, session.mistakes,
            status = when (phase) {
                Phase.SHOW -> "Keep count"
                Phase.ANSWER -> "Total?"
                Phase.GAP -> if (session.lastCorrect == true) "Nice" else "Not quite"
            },
            statusColor = when {
                phase != Phase.GAP -> Palette.TextDim
                session.lastCorrect == true -> Palette.Correct
                else -> Palette.Wrong
            },
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (phase) {
                Phase.SHOW -> {
                    val i = session.visibleItem()
                    if (i >= 0) {
                        val text = round.itemLabel(i)
                        Text(
                            text, fontSize = 88.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                            color = when {
                                i == 0 -> Palette.Text
                                round.steps[i - 1] < 0 -> Palette.Streak
                                else -> Palette.Accent
                            },
                            modifier = Modifier.semantics {
                                contentDescription = text.replace("-", "minus").replace("+", "plus")
                                liveRegion = LiveRegionMode.Assertive
                            },
                        )
                    }
                }
                Phase.ANSWER -> Text("= ?", fontSize = 72.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Palette.TextDim)
                Phase.GAP -> session.lastRound?.let {
                    Text(
                        "= ${it.total}", fontSize = 72.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                        color = if (session.lastCorrect == true) Palette.Correct else Palette.Wrong,
                        modifier = Modifier.semantics { contentDescription = "Total was ${it.total}" },
                    )
                }
            }
        }
        // One dot per item: filled once it has been shown.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.clearAndSetSemantics { }) {
            val shown = session.itemsShown()
            repeat(round.itemCount) { k ->
                Box(
                    Modifier.size(12.dp).background(if (k < shown) Palette.Accent else Palette.Surface3, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val answering = phase == Phase.ANSWER
        round.choices.indices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { i ->
                    val text = if (answering) "${round.choices[i]}" else "?"
                    ChunkyButton(
                        text = text,
                        onClick = { choose(i) },
                        enabled = answering,
                        modifier = Modifier.weight(1f).alpha(if (answering) 1f else 0.45f).semantics { contentDescription = text },
                        height = 64.dp,
                        fontSize = 24.sp,
                    )
                }
            }
        }
    }
}
