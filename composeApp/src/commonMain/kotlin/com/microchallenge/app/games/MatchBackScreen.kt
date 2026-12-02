package com.microchallenge.app.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.GameColors
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.MatchBackSession

/** Symbols for Match Back: each has its own icon, color and name, so color is never the only cue. */
private val MATCH_BACK_SYMBOLS: List<Triple<Int, Color, String>> = listOf(
    Triple(GameArt.ICON_STAR, GameColors.YELLOW.color, "star"),
    Triple(GameArt.ICON_HEART, GameColors.RED.color, "heart"),
    Triple(GameArt.ICON_MOON, GameColors.BLUE.color, "moon"),
    Triple(GameArt.ICON_BOLT, GameColors.ORANGE.color, "bolt"),
    Triple(GameArt.ICON_GEM, GameColors.PURPLE.color, "gem"),
    Triple(GameArt.ICON_DROP, Color(0xFF56B4E9), "drop"),
    Triple(GameArt.ICON_CROWN, Palette.Gold, "crown"),
    Triple(GameArt.ICON_LEAF, GameColors.GREEN.color, "leaf"),
)

/** Match Back: one big card per step, plus a row of dots showing how far back to look. */
@Composable
fun MatchBackScreen(session: MatchBackSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val back = session.back
    QuizLayout(
        session, elapsedMs, onInput,
        hint = if (q.scored) "Same as $back back?" else "Remember it",
        columns = q.options.size,
        buttonHeight = 80.dp,
        look = { i ->
            when {
                !q.scored -> QuizButtonLook()
                i == 1 -> QuizButtonLook(Palette.Correct, Palette.CorrectEdge, "=")
                else -> QuizButtonLook(leading = "≠")
            }
        },
    ) {
        val (icon, color, name) = MATCH_BACK_SYMBOLS[q.symbol % MATCH_BACK_SYMBOLS.size]
        // Pop each new card in so repeats of the same symbol still read as a new step.
        val pop = remember(q.position) { Animatable(0.7f) }
        LaunchedEffect(q.position) { pop.animateTo(1f, tween(160)) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(200.dp).scale(pop.value)
                    .background(Palette.Surface2, RoundedCornerShape(36.dp))
                    .border(2.dp, color.copy(alpha = 0.6f), RoundedCornerShape(36.dp))
                    .clearAndSetSemantics {
                        contentDescription = "Card ${q.position + 1}: $name"
                        liveRegion = LiveRegionMode.Polite
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(130.dp)) {
                    val r = size.minDimension / 2f
                    drawIcon(icon, Offset(r, r), r * 0.9f, color)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(back) { Box(Modifier.size(12.dp).background(Palette.TextFaint, RoundedCornerShape(6.dp))) }
                Box(Modifier.size(16.dp).background(Palette.Accent, RoundedCornerShape(8.dp)))
            }
            Text("Card ${q.position + 1}", color = Palette.TextFaint, fontSize = 14.sp)
        }
    }
}
