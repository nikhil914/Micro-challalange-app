package com.microchallenge.app.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.challenges.games.JugPourSession

private val JugWater = Color(0xFF38BDF8)

@Composable
fun JugPourScreen(session: JugPourSession, elapsedMs: Long, onInput: () -> Unit) {
    var picked by remember(session) { mutableIntStateOf(-1) }
    val status = when {
        picked >= 0 -> "Pour jug ${picked + 1} into which jug?"
        else -> "Measure exactly ${session.target} L in one jug"
    }
    PuzzleLayout(
        session, status, boardAspect = 1.1f,
        controls = {
            PuzzleHint(
                if (session.hasTap) "Tap a jug, then another to pour. Fill and Empty use the tap and the drain."
                else "No tap here: pour between jugs only. Tap a jug, then the one to pour into.",
            )
        },
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val biggest = session.capacities.max()
            for (j in 0 until session.jugCount) {
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val amount = session.amount(j)
                    val cap = session.capacities[j]
                    Text("$amount / $cap L", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = if (amount == session.target) Palette.Correct else Palette.Text)
                    Spacer(Modifier.height(6.dp))
                    PressTile(
                        "Jug ${j + 1}, holds $amount of $cap litres${if (picked == j) ", picked" else ""}",
                        {
                            when {
                                picked < 0 -> picked = j
                                picked == j -> picked = -1
                                else -> { if (session.pour(picked, j)) onInput(); picked = -1 }
                            }
                        },
                        Modifier.fillMaxWidth().weight(1f),
                        face = if (picked == j) Palette.Primary.copy(alpha = 0.35f) else Palette.Surface1,
                        edge = if (picked == j) Palette.Text else Palette.Outline,
                    ) {
                        JugDrawing(amount, cap, biggest, Modifier.fillMaxSize().padding(10.dp))
                    }
                    if (session.hasTap) {
                        Spacer(Modifier.height(6.dp))
                        SoftButton("Fill", { if (session.fill(j)) { picked = -1; onInput() } }, Modifier.fillMaxWidth(),
                            enabled = session.isActive && amount < cap)
                        Spacer(Modifier.height(6.dp))
                        SoftButton("Empty", { if (session.empty(j)) { picked = -1; onInput() } }, Modifier.fillMaxWidth(),
                            enabled = session.isActive && amount > 0)
                    }
                }
            }
        }
    }
}

/** A jug whose height matches its capacity, with one tick per litre and animated water. */
@Composable
private fun JugDrawing(amount: Int, capacity: Int, biggest: Int, modifier: Modifier) {
    val level by animateFloatAsState(amount.toFloat() / capacity, tween(350), label = "water")
    Canvas(modifier) {
        val h = size.height * capacity / biggest
        val w = size.width * 0.8f
        val left = (size.width - w) / 2
        val top = size.height - h
        val corner = CornerRadius(w * 0.12f, w * 0.12f)
        drawRoundRect(Palette.Surface3, Offset(left, top), Size(w, h), corner)
        val waterH = h * level
        if (waterH > 0f) {
            drawRoundRect(
                Brush.verticalGradient(listOf(JugWater, Color(0xFF0369A1)), startY = size.height - waterH, endY = size.height),
                Offset(left, size.height - waterH), Size(w, waterH), corner,
            )
        }
        for (l in 1 until capacity) {
            val y = size.height - h * l / capacity
            drawLine(Palette.TextFaint, Offset(left, y), Offset(left + w * 0.22f, y), strokeWidth = 2f)
        }
        drawRoundRect(Palette.Text, Offset(left, top), Size(w, h), corner, style = Stroke(width = 4f))
    }
}
