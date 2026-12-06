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
import androidx.compose.foundation.layout.BoxScope
import com.microchallenge.core.challenges.games.QuizSession

private const val PICK_FEEDBACK_MS = 450L

/** Answer handling for quiz games that draw their own board instead of [QuizLayout]'s buttons. */
class QuizPick(
    /** Answer option [index]; a second touch before the next question is drawn is dropped. */
    val choose: (index: Int) -> Unit,
    /** True for a moment after each answer. */
    val flashing: Boolean,
    val lastCorrect: Boolean?,
) {
    /** Status text for [QuizScoreRow]: [hint] normally, a short verdict right after an answer. */
    fun status(hint: String, streak: Int): String = when {
        !flashing -> hint
        lastCorrect == true -> if (streak >= 3) "$streak in a row" else "Nice"
        else -> "Not quite"
    }

    fun statusColor(): Color = when {
        !flashing -> Palette.TextDim
        lastCorrect == true -> Palette.Correct
        else -> Palette.Wrong
    }
}

/** Same feedback rules as [QuizLayout]: shared flash, combo badge, haptics and sound. */
@Composable
fun rememberQuizPick(session: QuizSession<*>, elapsedMs: Long, onInput: () -> Unit): QuizPick {
    val feedback = LocalGameFeedback.current
    var feedbackAt by remember(session) { mutableLongStateOf(-1L) }
    val answeredAtCompose = session.answeredCount
    val flashing = feedbackAt >= 0 && elapsedMs - feedbackAt < PICK_FEEDBACK_MS
    val choose: (Int) -> Unit = choose@{ index ->
        if (session.answeredCount != answeredAtCompose) return@choose
        val ok = session.answer(index)
        if (session.answeredCount == answeredAtCompose) return@choose // time is up or the index was out of range
        if (ok) {
            if (session.streak >= 3) feedback.combo(session.streak) else feedback.correct()
        } else {
            feedback.wrong()
        }
        feedbackAt = elapsedMs
        onInput()
    }
    return QuizPick(choose, flashing, session.lastAnswerCorrect)
}

/**
 * A square-ish tile that reacts on touch down (not release), with a button role and a label
 * for TalkBack. Used by the grid games.
 */
@Composable
fun PressTile(
    label: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    face: Color = Palette.Surface2,
    edge: Color = Palette.Outline,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val currentOnPress by rememberUpdatedState(onPress)
    Box(
        modifier.background(face, shape).border(2.dp, edge, shape)
            .pointerInput(Unit) { detectTapGestures(onPress = { currentOnPress() }) }
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick { currentOnPress(); true }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** One of the [GameArt] icons on its own, [side] wide. Decorative: callers describe it to TalkBack. */
@Composable
fun ArtIcon(icon: Int, side: Dp, modifier: Modifier = Modifier, color: Color = GameArt.color(icon)) {
    Canvas(modifier.size(side)) {
        val r = this.size.minDimension / 2f
        drawIcon(icon, Offset(r, r), r * 0.86f, color)
    }
}

/**
 * Short grid of tiles: [rows] x [columns], each cell filled by [cell], all with equal weights.
 * Inline, so the cells are rebuilt whenever the calling screen recomposes: a cell lambda that
 * only reads the session would otherwise be reused and skipped, and the tiles would go stale.
 */
@Composable
inline fun TileGrid(
    rows: Int,
    columns: Int,
    modifier: Modifier = Modifier,
    gap: Dp = 8.dp,
    cell: @Composable BoxScope.(index: Int) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until columns) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        cell(r * columns + c)
                    }
                }
            }
        }
    }
}
