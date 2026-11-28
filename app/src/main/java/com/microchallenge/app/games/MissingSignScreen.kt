package com.microchallenge.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.MissingSignSession

/** Missing Sign: the sum with dashed gaps for the signs, and one button per candidate sign (set). */
@Composable
fun MissingSignScreen(session: MissingSignSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val twoGaps = q.numbers.size == 3
    QuizLayout(
        session, elapsedMs, onInput,
        hint = if (twoGaps) "Fill both gaps" else "Which sign?",
        columns = 2,
        label = { _, t -> t },
    ) {
        val spoken = buildString {
            q.numbers.forEachIndexed { i, n -> if (i > 0) append(" blank "); append(n) }
            append(" equals ${q.result}")
        }
        Row(
            Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val size = if (twoGaps) 40.sp else 52.sp
            q.numbers.forEachIndexed { i, n ->
                if (i > 0) Gap(if (twoGaps) 44 else 56)
                Text("$n", fontSize = size, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Palette.Text)
            }
            Text(" = ${q.result}", fontSize = size, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Palette.Accent)
        }
    }
}

@Composable
private fun Gap(sizeDp: Int) {
    Box(
        Modifier.padding(horizontal = 6.dp).size(sizeDp.dp)
            .background(Palette.Surface3, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text("?", fontSize = (sizeDp * 0.6f).sp, color = Palette.Xp, fontWeight = FontWeight.Black)
    }
}
