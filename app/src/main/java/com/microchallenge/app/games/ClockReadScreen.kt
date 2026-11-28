package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.semantics
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.ClockReadSession
import com.microchallenge.core.challenges.games.FaceTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Clock Reader: an analog face (short thick hour hand, long thin minute hand) and four times. */
@Composable
fun ClockReadScreen(session: ClockReadSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "What time is it?", columns = 2) {
        ClockFace(q.time, q.showNumbers)
    }
}

@Composable
private fun ClockFace(time: FaceTime, numbers: Boolean) {
    val measurer = rememberTextMeasurer()
    Canvas(
        Modifier.fillMaxHeight().aspectRatio(1f)
            .semantics { contentDescription = "Clock face. Read the hands and pick the time." },
    ) {
        val r = min(size.width, size.height) / 2f * 0.92f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Palette.Surface2, r, c)
        drawCircle(Palette.Accent, r, c, style = Stroke(r * 0.04f))
        fun at(fraction: Double, len: Float): Offset {
            val a = fraction * 2 * PI - PI / 2
            return Offset(c.x + (cos(a) * len).toFloat(), c.y + (sin(a) * len).toFloat())
        }
        for (i in 0 until 60) {
            val major = i % 5 == 0
            drawLine(
                if (major) Palette.Text else Palette.TextFaint,
                at(i / 60.0, r * (if (major) 0.84f else 0.9f)), at(i / 60.0, r * 0.95f),
                strokeWidth = if (major) r * 0.03f else r * 0.012f, cap = StrokeCap.Round,
            )
        }
        if (numbers) {
            val style = TextStyle(color = Palette.Text, fontSize = (r * 0.17f).toSp(), fontWeight = FontWeight.Bold)
            for (h in 1..12) {
                val p = at(h / 12.0, r * 0.68f)
                val layout = measurer.measure("$h", style)
                drawText(layout, topLeft = p - Offset(layout.size.width / 2f, layout.size.height / 2f))
            }
        }
        val hourFrac = ((time.hour % 12) + time.minute / 60.0) / 12.0
        drawLine(Palette.Xp, c, at(hourFrac, r * 0.48f), strokeWidth = r * 0.08f, cap = StrokeCap.Round)
        drawLine(Palette.Text, c, at(time.minute / 60.0, r * 0.8f), strokeWidth = r * 0.035f, cap = StrokeCap.Round)
        drawCircle(Palette.Primary, r * 0.06f, c)
    }
}
