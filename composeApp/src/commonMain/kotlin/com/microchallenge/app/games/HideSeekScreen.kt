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
import com.microchallenge.core.challenges.games.HideSeekSession
import com.microchallenge.core.challenges.games.HideSeekSession.Phase
import com.microchallenge.core.challenges.games.HideSeekSession.TapResult

private const val SEEK_FLASH_MS = 500L

/**
 * Hide and Seek: icons show on the grid while studying, then every tile turns face down and the
 * icon to find is named on top. After a miss, the right tile shows its icon for a moment.
 */
@Composable
fun HideSeekScreen(session: HideSeekSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    var flashAt by remember(session) { mutableLongStateOf(-1L) }
    val currentElapsed by rememberUpdatedState(elapsedMs)
    val phase = session.phase()
    // Only reveal on the layout the tap was made on.
    val flashing = flashAt >= 0 && elapsedMs - flashAt < SEEK_FLASH_MS && phase == Phase.SEEK && session.askedOnLayout > 0

    fun tap(cell: Int) {
        when (session.tap(cell)) {
            TapResult.CORRECT -> feedback.correct()
            TapResult.WRONG -> feedback.wrong()
            TapResult.IGNORED -> return
        }
        flashAt = currentElapsed
        onInput()
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(
            session.correct, session.mistakes,
            status = if (phase == Phase.STUDY) "Remember!" else "Find it",
            statusColor = if (phase == Phase.STUDY) Palette.Accent else Palette.TextDim,
        )
        Box(
            Modifier.fillMaxWidth().height(92.dp).semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            if (phase == Phase.STUDY) {
                Text("Where is everything?", color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            } else {
                val icon = session.seeking
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = "Where was the ${GameArt.name(icon)}?" },
                ) {
                    Text("Where was", color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(68.dp).background(Palette.Surface2, CircleShape), contentAlignment = Alignment.Center) {
                        ArtIcon(icon, 50.dp)
                    }
                    Text("?", color = Palette.Text, fontSize = 26.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        val n = session.gridSize
        TileGrid(n, n, Modifier.weight(1f).fillMaxWidth()) { cell ->
            val icon = session.layout[cell]
            val r = cell / n + 1
            val c = cell % n + 1
            val showIcon = when {
                phase == Phase.STUDY -> icon != null
                flashing && session.lastTapCorrect == false && cell == session.lastAnswerCell -> true
                else -> false
            }
            val (face, edge) = when {
                flashing && cell == session.lastTapCell && session.lastTapCorrect == true -> Palette.Correct.copy(alpha = 0.3f) to Palette.Correct
                flashing && cell == session.lastTapCell -> Palette.Wrong.copy(alpha = 0.3f) to Palette.Wrong
                phase == Phase.SEEK -> Palette.Surface3 to Palette.Primary
                else -> Palette.Surface2 to Palette.Outline
            }
            val label = if (phase == Phase.STUDY) "Row $r column $c: ${icon?.let { GameArt.name(it) } ?: "empty"}" else "Row $r column $c"
            PressTile(label, onPress = { tap(cell) }, modifier = Modifier.fillMaxSize(), face = face, edge = edge) {
                if (showIcon && icon != null) ArtIcon(icon, 52.dp)
            }
        }
    }
}
