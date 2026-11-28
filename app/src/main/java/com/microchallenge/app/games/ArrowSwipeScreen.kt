package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.ArrowSwipeSession
import com.microchallenge.core.challenges.games.SwipeDir
import kotlin.math.abs

private const val SWIPE_FEEDBACK_MS = 350L

/**
 * Arrow Swipe: the whole area takes swipes. Normal arrows are solid cyan; flipped arrows are
 * hollow orange with a "FLIP" tag, so the cue is shape and text as well as color.
 * TalkBack users get one custom action per direction.
 */
@Composable
fun ArrowSwipeScreen(session: ArrowSwipeSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val currentOnInput by rememberUpdatedState(onInput)
    val currentElapsed by rememberUpdatedState(elapsedMs)
    var feedbackAt by remember(session) { mutableLongStateOf(-1L) }
    val q = session.current
    val showFeedback = feedbackAt >= 0 && elapsedMs - feedbackAt < SWIPE_FEEDBACK_MS

    fun swipe(dir: SwipeDir) {
        val ok = session.swipe(dir)
        if (ok) { if (session.streak >= 3) feedback.combo(session.streak) else feedback.correct() } else feedback.wrong()
        feedbackAt = currentElapsed
        currentOnInput()
    }
    val swipeHandler by rememberUpdatedState(::swipe)

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            session.correct, session.mistakes,
            status = when {
                !showFeedback -> "Swipe!"
                session.lastAnswerCorrect == true -> if (session.streak >= 3) "${session.streak} in a row" else "Nice"
                else -> "Other way"
            },
            statusColor = when {
                !showFeedback -> Palette.TextDim
                session.lastAnswerCorrect == true -> Palette.Correct
                else -> Palette.Wrong
            },
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .pointerInput(session) {
                    var total = Offset.Zero
                    var fired = false
                    detectDragGestures(
                        onDragStart = { total = Offset.Zero; fired = false },
                        onDrag = { change, amount ->
                            change.consume()
                            total += amount
                            // Fire as soon as the swipe is long enough, not on release: it feels faster.
                            if (!fired && total.getDistance() > 48.dp.toPx()) {
                                fired = true
                                val dir = if (abs(total.x) > abs(total.y)) {
                                    if (total.x > 0) SwipeDir.RIGHT else SwipeDir.LEFT
                                } else {
                                    if (total.y > 0) SwipeDir.DOWN else SwipeDir.UP
                                }
                                swipeHandler(dir)
                            }
                        },
                    )
                }
                .semantics {
                    contentDescription = (if (q.reversed) "Flipped arrow pointing " else "Arrow pointing ") +
                        q.arrow.name.lowercase() + (if (q.reversed) ". Swipe the opposite way." else ".")
                    liveRegion = LiveRegionMode.Polite
                    customActions = SwipeDir.entries.map { d ->
                        CustomAccessibilityAction("Swipe ${d.name.lowercase()}") { swipeHandler(d); true }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val shift = 70.dp
            val (dx, dy) = when (q.drift) {
                SwipeDir.UP -> 0.dp to -shift
                SwipeDir.DOWN -> 0.dp to shift
                SwipeDir.LEFT -> -shift to 0.dp
                SwipeDir.RIGHT -> shift to 0.dp
                null -> 0.dp to 0.dp
            }
            Box(Modifier.offset(dx, dy), contentAlignment = Alignment.Center) {
                ArrowGlyph(q.arrow, q.reversed)
                if (q.reversed) {
                    Text(
                        "FLIP", color = Palette.Streak, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                        fontSize = 18.sp, modifier = Modifier.offset(y = 96.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArrowGlyph(dir: SwipeDir, hollow: Boolean) {
    val angle = when (dir) { SwipeDir.UP -> 0f; SwipeDir.RIGHT -> 90f; SwipeDir.DOWN -> 180f; SwipeDir.LEFT -> 270f }
    Canvas(Modifier.size(160.dp).rotate(angle)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.5f, h * 0.05f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.64f, h * 0.5f)
            lineTo(w * 0.64f, h * 0.95f)
            lineTo(w * 0.36f, h * 0.95f)
            lineTo(w * 0.36f, h * 0.5f)
            lineTo(w * 0.08f, h * 0.5f)
            close()
        }
        if (hollow) drawPath(p, Palette.Streak, style = Stroke(w * 0.06f))
        else drawPath(p, Palette.Accent)
    }
}
