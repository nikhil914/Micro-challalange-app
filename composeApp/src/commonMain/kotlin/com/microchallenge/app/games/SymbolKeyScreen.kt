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
import com.microchallenge.core.challenges.games.SymbolKeySession

/** Symbol Key: the key strip on top (symbol over digit), the symbol to decode in the middle, digits below. */
@Composable
fun SymbolKeyScreen(session: SymbolKeySession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(
        session, elapsedMs, onInput,
        hint = "Which digit?",
        columns = if (q.key.size == 6) 3 else 4,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.background(Palette.Surface1, RoundedCornerShape(20.dp)).padding(12.dp)
                    .clearAndSetSemantics {
                        contentDescription = "Key: " + q.key.mapIndexed { i, s -> "${GameArt.name(s)} is ${i + 1}" }.joinToString(", ")
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                q.key.withIndex().chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (i, s) ->
                            Column(
                                Modifier.width(56.dp).background(Palette.Surface2, RoundedCornerShape(12.dp)).padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ArtIcon(s, 30.dp)
                                Text(
                                    "${i + 1}", fontSize = 20.sp, fontFamily = AppFonts.display,
                                    fontWeight = FontWeight.Black, color = Palette.Text,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier.size(132.dp).background(Palette.Surface2, CircleShape).border(3.dp, Palette.Accent, CircleShape)
                    .clearAndSetSemantics {
                        contentDescription = "Symbol: ${GameArt.name(q.symbol)}"
                        liveRegion = LiveRegionMode.Polite
                    },
                contentAlignment = Alignment.Center,
            ) {
                ArtIcon(q.symbol, 88.dp)
            }
        }
    }
}
