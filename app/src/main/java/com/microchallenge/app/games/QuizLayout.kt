package com.microchallenge.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.QuizSession

private const val QUIZ_FEEDBACK_MS = 450L

/** Look of one answer button. Null fields fall back to the default purple button. */
data class QuizButtonLook(val face: Color? = null, val edge: Color? = null, val leading: String? = null)

/**
 * Shared layout for one-question-at-a-time games: score row, a prompt area that fills the
 * middle, and the answer buttons at the bottom ([columns] per row).
 * Every answer goes through [QuizSession.answer], with shared correct / wrong feedback.
 */
@Composable
fun QuizLayout(
    session: QuizSession<*>,
    elapsedMs: Long,
    onInput: () -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    buttonHeight: Dp = 64.dp,
    look: (index: Int) -> QuizButtonLook = { QuizButtonLook() },
    label: (index: Int, text: String) -> String = { _, t -> t },
    prompt: @Composable BoxScope.() -> Unit,
) {
    val feedback = LocalGameFeedback.current
    var feedbackAt by remember(session) { mutableLongStateOf(-1L) }
    val showFeedback = feedbackAt >= 0 && elapsedMs - feedbackAt < QUIZ_FEEDBACK_MS
    val question = session.current
    val answeredAtCompose = session.answeredCount

    fun choose(index: Int) {
        // A second touch that lands before the next question is drawn is dropped.
        if (session.answeredCount != answeredAtCompose) return
        val scored = session.current.scored
        val ok = session.answer(index)
        if (scored) {
            if (ok) {
                if (session.streak >= 3) feedback.combo(session.streak) else feedback.correct()
            } else {
                feedback.wrong()
            }
            feedbackAt = elapsedMs
        }
        onInput()
    }

    Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            correct = session.correct,
            mistakes = session.mistakes,
            status = when {
                !showFeedback -> hint
                session.lastAnswerCorrect == true -> if (session.streak >= 3) "${session.streak} in a row" else "Nice"
                else -> "Not quite"
            },
            statusColor = when {
                !showFeedback -> Palette.TextDim
                session.lastAnswerCorrect == true -> Palette.Correct
                else -> Palette.Wrong
            },
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center, content = prompt)
        Spacer(Modifier.height(12.dp))
        val options = question.options
        options.indices.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { i ->
                    val l = look(i)
                    val text = label(i, options[i])
                    ChunkyButton(
                        text = text,
                        onClick = { choose(i) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = text },
                        face = l.face ?: Palette.Primary,
                        edge = l.edge ?: Palette.PrimaryEdge,
                        height = buttonHeight,
                        fontSize = if (text.length > 6) 18.sp else 22.sp,
                        leading = l.leading,
                    )
                }
                // Keep a short last row the same width as the others.
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** "✓ n   status   ✗ m" row used at the top of quiz and tap games. */
@Composable
fun QuizScoreRow(correct: Int, mistakes: Int, status: String, statusColor: Color = Palette.TextDim) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "✓ $correct", color = Palette.Correct, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
            fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = "$correct right" },
        )
        Text(
            status, color = statusColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            "✗ $mistakes", color = Palette.Wrong, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
            fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = "$mistakes wrong" },
        )
    }
}
