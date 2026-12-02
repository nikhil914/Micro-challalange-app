package com.microchallenge.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.TrailLinkSession
import com.microchallenge.core.challenges.games.TrailLinkSession.TapResult

private const val TRAIL_WRONG_MS = 350L

/**
 * Trail Link: labelled discs on a grid. Linked discs turn green with a check; numbers are round,
 * letters are drawn on a square-ish badge so the two kinds differ by shape too.
 */
@Composable
fun TrailLinkScreen(session: TrailLinkSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val currentOnInput by rememberUpdatedState(onInput)
    val currentElapsed by rememberUpdatedState(elapsedMs)
    var wrongAt by remember(session) { mutableLongStateOf(-1L) }

    fun tap(cell: Int) {
        when (session.tap(cell)) {
            TapResult.CORRECT, TapResult.COMPLETED -> feedback.correct()
            TapResult.WRONG -> { feedback.wrong(); wrongAt = currentElapsed }
            TapResult.IGNORED -> Unit
        }
        currentOnInput()
    }
    val tapHandler by rememberUpdatedState(::tap)
    val flashWrong = wrongAt >= 0 && elapsedMs - wrongAt < TRAIL_WRONG_MS

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            session.progress, session.mistakes,
            status = session.next?.let { "Next: $it" } ?: "Linked!",
            statusColor = if (flashWrong) Palette.Wrong else Palette.Accent,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (r in 0 until session.rows) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until session.columns) {
                        val cell = r * session.columns + c
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            val label = session.cells[cell]
                            if (label != null) {
                                TrailDisc(
                                    label = label,
                                    done = session.isDone(cell),
                                    wrong = flashWrong && session.lastWrongCell == cell,
                                    onTap = { tapHandler(cell) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailDisc(label: String, done: Boolean, wrong: Boolean, onTap: () -> Unit) {
    val isLetter = label.first().isLetter()
    val shape = if (isLetter) androidx.compose.foundation.shape.RoundedCornerShape(30) else CircleShape
    val currentOnTap by rememberUpdatedState(onTap)
    val bg = when {
        done -> Palette.Correct.copy(alpha = 0.25f)
        wrong -> Palette.Wrong.copy(alpha = 0.35f)
        isLetter -> Palette.Surface3
        else -> Palette.Surface2
    }
    val edge = when {
        done -> Palette.Correct
        wrong -> Palette.Wrong
        isLetter -> Palette.Xp
        else -> Palette.Accent
    }
    Box(
        Modifier.aspectRatio(1f).background(bg, shape).border(2.dp, edge, shape)
            .pointerInput(Unit) { detectTapGestures(onPress = { currentOnTap() }) }
            .semantics {
                role = Role.Button
                contentDescription = if (done) "$label, linked" else label
                onClick(label = "Link") { currentOnTap(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (done) "✓" else label,
            color = if (done) Palette.Correct else Palette.Text,
            fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 24.sp,
        )
    }
}
