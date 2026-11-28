package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.GameColors
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.StopSignalSession
import com.microchallenge.core.challenges.games.StopTapOutcome
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stop Signal: tap anywhere (fires on touch-down). The target is a green circle with "TAP";
 * on stop trials it turns into a red octagon with "STOP", so shape and text change too.
 */
@Composable
fun StopSignalScreen(session: StopSignalSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val currentOnInput by rememberUpdatedState(onInput)
    val trial = session.visible()
    val stopShowing = trial != null && session.isStopShowing(trial)
    val answered = trial != null && session.wasResponded(trial.index)

    val tap = {
        when (session.tap()) {
            StopTapOutcome.HIT -> feedback.correct()
            StopTapOutcome.FAILED_STOP, StopTapOutcome.STRAY -> feedback.wrong()
            StopTapOutcome.IGNORED -> Unit
        }
        currentOnInput()
    }
    val tapHandler by rememberUpdatedState(tap)

    Column(
        Modifier.fillMaxSize().padding(16.dp)
            .pointerInput(session) { detectTapGestures(onPress = { tapHandler() }) }
            .semantics {
                contentDescription = when {
                    trial == null -> "Wait for the target"
                    stopShowing -> "Stop! Do not tap"
                    else -> "Target. Tap now"
                }
                liveRegion = LiveRegionMode.Assertive
                onClick(label = "Tap") { tapHandler(); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QuizScoreRow(
            session.hits, session.failedStops,
            status = when (session.lastOutcome) {
                StopTapOutcome.FAILED_STOP -> "That was a STOP"
                StopTapOutcome.STRAY -> "Too early"
                else -> "Tap fast · hold on STOP"
            },
            statusColor = when (session.lastOutcome) {
                StopTapOutcome.FAILED_STOP, StopTapOutcome.STRAY -> Palette.Wrong
                else -> Palette.TextDim
            },
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (trial != null) {
                val alpha = if (answered) 0.45f else 1f
                Canvas(Modifier.size(220.dp)) {
                    val r = size.minDimension / 2f
                    val c = Offset(r, r)
                    if (stopShowing) {
                        val p = Path()
                        for (i in 0 until 8) {
                            val a = PI / 8 + i * PI / 4
                            val x = c.x + (cos(a) * r).toFloat()
                            val y = c.y + (sin(a) * r).toFloat()
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        p.close()
                        drawPath(p, GameColors.RED.color.copy(alpha = alpha))
                        drawPath(p, Palette.Text.copy(alpha = alpha), style = Stroke(r * 0.06f))
                    } else {
                        drawCircle(GameColors.GREEN.color.copy(alpha = alpha), r * 0.9f, c)
                    }
                }
                Text(
                    if (stopShowing) "STOP" else "TAP",
                    color = Palette.Text, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 44.sp,
                )
            } else {
                Text("…", color = Palette.TextFaint, fontSize = 44.sp)
            }
        }
    }
}
