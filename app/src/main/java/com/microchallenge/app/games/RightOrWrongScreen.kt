package com.microchallenge.app.games

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.RightOrWrongSession

/** Right or Wrong: a finished sum in the middle, a red ✗ and a green ✓ button. */
@Composable
fun RightOrWrongScreen(session: RightOrWrongSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(
        session, elapsedMs, onInput,
        hint = "True or not?",
        columns = 2,
        buttonHeight = 88.dp,
        look = { i ->
            if (i == 0) QuizButtonLook(Palette.Wrong, androidx.compose.ui.graphics.Color(0xFFB83E3E), "✗")
            else QuizButtonLook(Palette.Correct, Palette.CorrectEdge, "✓")
        },
    ) {
        val text = "${q.expression} = ${q.shown}"
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text,
                fontSize = if (text.length > 14) 40.sp else 52.sp,
                fontFamily = AppFonts.display,
                fontWeight = FontWeight.Black,
                color = Palette.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = text.replace("×", " times ").replace("÷", " divided by ")
                        .replace("−", " minus ").replace("=", " equals ")
                },
            )
        }
    }
}
