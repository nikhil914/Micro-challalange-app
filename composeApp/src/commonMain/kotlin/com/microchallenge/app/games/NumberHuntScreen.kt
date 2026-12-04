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
import com.microchallenge.core.challenges.games.NumberHuntSession

/** Number Hunt: the target in a gold badge on top, the board as a grid of tiles below. */
@Composable
fun NumberHuntScreen(session: NumberHuntSession, elapsedMs: Long, onInput: () -> Unit) {
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    val q = session.current
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status("Find it!", session.streak), pick.statusColor())
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "Find ${q.target}"
                liveRegion = LiveRegionMode.Polite
            },
        ) {
            Text("FIND", color = Palette.TextDim, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.background(Palette.Xp, RoundedCornerShape(14.dp)).padding(horizontal = 20.dp, vertical = 2.dp),
            ) {
                Text(
                    "${q.target}", fontSize = 40.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                    color = Color(0xFF2A1A08),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        TileGrid(session.rows, session.columns, Modifier.weight(1f).fillMaxWidth()) { i ->
            val n = q.numbers[i]
            PressTile("$n", onPress = { pick.choose(i) }, modifier = Modifier.fillMaxSize()) {
                Text(
                    "$n", fontSize = 26.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black,
                    color = Palette.Text,
                )
            }
        }
    }
}
