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
import com.microchallenge.core.challenges.games.TimeJump
import com.microchallenge.core.challenges.games.TimeJumpSession

/** Time Jump: the start time as a big digital readout, the jump in a chip under it. */
@Composable
fun TimeJumpScreen(session: TimeJumpSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "What time is it then?", columns = 2, buttonHeight = 72.dp) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "${TimeJump.format(q.startMinutes)}, " +
                    q.deltaLabel.replace("+", "plus").replace("-", "minus").replace(" h ", " hours ").replace("min", "minutes")
            },
        ) {
            Box(
                Modifier.background(Palette.Surface1, RoundedCornerShape(22.dp)).border(2.dp, Palette.Outline, RoundedCornerShape(22.dp))
                    .padding(horizontal = 28.dp, vertical = 8.dp),
            ) {
                Text(
                    TimeJump.format(q.startMinutes), fontSize = 72.sp, fontFamily = AppFonts.display,
                    fontWeight = FontWeight.Black, color = Palette.Text,
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.background(if (q.deltaMinutes < 0) Palette.Streak else Palette.Accent, RoundedCornerShape(50))
                    .padding(horizontal = 22.dp, vertical = 8.dp),
            ) {
                Text(q.deltaLabel, fontSize = 30.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Palette.Night)
            }
        }
    }
}
