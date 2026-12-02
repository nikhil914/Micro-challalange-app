package com.microchallenge.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.core.challenges.games.CoinCountSession

/** Coin Count: the pile in rows of four, sized by value (bigger coin, bigger number). */
@Composable
fun CoinCountScreen(session: CoinCountSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "What's the total?", columns = 2) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clearAndSetSemantics { contentDescription = "Coins: " + q.coins.joinToString(", ") },
        ) {
            q.coins.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { CoinDisc(it) }
                }
            }
        }
    }
}

@Composable
private fun CoinDisc(value: Int) {
    // Copper for small coins, silver for 5-10, gold for 20-50, so value is told by size, color and number.
    val (light, dark) = when {
        value <= 2 -> Color(0xFFF0A46A) to Color(0xFFA0552A)
        value <= 10 -> Color(0xFFE8ECF5) to Color(0xFF8D96AD)
        else -> Color(0xFFFFE07A) to Color(0xFFC98A00)
    }
    val size: Dp = when (value) { 1 -> 54.dp; 2 -> 58.dp; 5 -> 62.dp; 10 -> 66.dp; 20 -> 70.dp; else -> 76.dp }
    Box(
        Modifier.size(size).background(Brush.radialGradient(listOf(light, dark)), CircleShape)
            .border(3.dp, dark, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text("$value", fontSize = (size.value * 0.36f).sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, color = Color(0xFF2A1A08))
    }
}
