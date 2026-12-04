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
import com.microchallenge.core.challenges.games.CrowdCountSession

/** Crowd Count: cyan circles and gold squares scattered over the play area. Shape tells them apart, color helps. */
@Composable
fun CrowdCountScreen(session: CrowdCountSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(
        session, elapsedMs, onInput,
        hint = "Which group is bigger?",
        columns = 2,
        buttonHeight = 80.dp,
        look = { i -> QuizButtonLook(leading = if (i == 0) "●" else "■") },
    ) {
        Canvas(
            Modifier.fillMaxSize().background(Palette.Surface1, RoundedCornerShape(24.dp))
                .clearAndSetSemantics { contentDescription = "A crowd of ${q.dots.size} circles and squares" },
        ) {
            val pad = 10.dp.toPx()
            val w = size.width - pad * 2
            val h = size.height - pad * 2
            val r = minOf(w, h) * 0.034f
            val side = r * 1.77f // same area as the circle, so size never hints at the answer
            q.dots.forEach { d ->
                val c = Offset(pad + d.x * w, pad + d.y * h)
                if (d.kind == 0) {
                    drawCircle(CROWD_CIRCLE, r, c)
                } else {
                    drawRect(CROWD_SQUARE, Offset(c.x - side / 2, c.y - side / 2), Size(side, side))
                }
            }
        }
    }
}

private val CROWD_CIRCLE = Color(0xFF22D3EE)
private val CROWD_SQUARE = Color(0xFFFFC83D)
