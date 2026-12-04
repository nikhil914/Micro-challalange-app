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
import com.microchallenge.core.challenges.games.LadderPathSession

/**
 * Ladder Path: rails line up with the letter buttons below (same widths and gaps as
 * [QuizLayout]'s button row), so each rail ends right above its letter.
 */
@Composable
fun LadderPathScreen(session: LadderPathSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Where do you land?", columns = q.rails) {
        val description = "Start on rail ${'A' + q.start}. Rungs from top: " +
            q.rungs.joinToString(", ") { "${'A' + it} to ${'A' + it + 1}" }
        Canvas(Modifier.fillMaxSize().padding(vertical = 4.dp).clearAndSetSemantics { contentDescription = description }) {
            val gap = 10.dp.toPx()
            val n = q.rails
            val colW = (size.width - gap * (n - 1)) / n
            fun x(i: Int) = i * (colW + gap) + colW / 2f
            val top = 40.dp.toPx()
            val bottom = size.height - 6.dp.toPx()
            val railW = 7.dp.toPx()
            for (i in 0 until n) {
                drawLine(
                    if (i == q.start) Palette.Accent.copy(alpha = 0.55f) else Palette.Surface3,
                    Offset(x(i), top), Offset(x(i), bottom), strokeWidth = railW, cap = StrokeCap.Round,
                )
            }
            val step = (bottom - top) / (q.rungs.size + 1)
            q.rungs.forEachIndexed { k, j ->
                val y = top + step * (k + 1)
                drawLine(Palette.Xp, Offset(x(j), y), Offset(x(j + 1), y), strokeWidth = railW * 0.8f, cap = StrokeCap.Round)
            }
            // Start marker: a glowing token with a downward pointer.
            val cx = x(q.start)
            val r = 13.dp.toPx()
            drawGlow(Offset(cx, top - r * 1.2f), r * 2.2f, Palette.Accent)
            drawCircle(Palette.Accent, r, Offset(cx, top - r * 1.2f))
            val tip = Path().apply {
                moveTo(cx - r * 0.55f, top - r * 1.35f)
                lineTo(cx + r * 0.55f, top - r * 1.35f)
                lineTo(cx, top - r * 0.55f)
                close()
            }
            drawPath(tip, Palette.Night)
        }
    }
}
