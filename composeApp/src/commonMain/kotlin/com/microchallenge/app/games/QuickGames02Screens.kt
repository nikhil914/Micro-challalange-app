package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.AngleEyeSession
import com.microchallenge.core.challenges.games.BigOrBoldSession
import com.microchallenge.core.challenges.games.BiggerSliceSession
import com.microchallenge.core.challenges.games.EdgeWatchSession
import com.microchallenge.core.challenges.games.MidpointSession
import com.microchallenge.core.challenges.games.SeekItem
import com.microchallenge.core.challenges.games.ShadowMatchSession
import com.microchallenge.core.challenges.games.SwipeSortSession
import com.microchallenge.core.challenges.games.TargetSeekSession
import com.microchallenge.core.challenges.games.TrueLengthSession
import com.microchallenge.core.challenges.games.TwinFlashSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Card colours for batch 02 drawings. */
private val q2Colors = listOf(Palette.Accent, Palette.Gold, Palette.Correct, Palette.Xp, Palette.Primary, Palette.Streak)

@Composable
private fun Q2Big(text: String, size: Int = 56, color: Color = Palette.Text) {
    Text(text, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = size.sp, color = color)
}

@Composable
fun TwinFlashScreen(session: TwinFlashSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val hidden = q.hideAfterMs > 0 && elapsedMs - q.shownAtMs > q.hideAfterMs
    QuizLayout(session, elapsedMs, onInput, hint = if (hidden) "Same or different?" else "Look closely") {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(2f).clearAndSetSemantics {
                contentDescription = if (hidden) "Shapes hidden" else "Two shapes, compare them"
            },
        ) {
            val r = size.height * 0.36f
            listOf(q.leftIcon to q.leftTurn, q.rightIcon to q.rightTurn).forEachIndexed { i, (icon, turn) ->
                val c = Offset(size.width * (0.25f + 0.5f * i), size.height / 2)
                drawCircle(Palette.Surface2, r * 1.2f, c)
                if (hidden) drawCircle(Palette.Surface3, r * 0.35f, c)
                else rotate(turn * 90f, c) { drawIcon(icon, c, r) }
            }
        }
    }
}

@Composable
fun SwipeSortScreen(session: SwipeSortSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = q.rule) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(q.rule, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Palette.Xp)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.size(width = 200.dp, height = 140.dp).padding(4.dp)
                    .then(Modifier.semantics { contentDescription = "Card: ${q.card}" }),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(Palette.Surface3, cornerRadius = CornerRadius(28f))
                }
                Q2Big(q.card, if (q.card.length > 4) 38 else 56)
            }
        }
    }
}

/** Draws a Target Seek item: shape (circle, square, triangle, diamond) with a fill (solid, hollow, striped). */
private fun DrawScope.drawSeek(item: SeekItem, c: Offset, r: Float) {
    val color = listOf(Palette.Accent, Palette.Gold, Palette.Correct)[item.fill]
    val path = Path().apply {
        when (item.shape) {
            0 -> addOval(Rect(c, r))
            1 -> addRect(Rect(c, r * 0.85f))
            2 -> { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.8f); lineTo(c.x - r, c.y + r * 0.8f); close() }
            else -> { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close() }
        }
    }
    when (item.fill) {
        0 -> drawPath(path, color)
        1 -> drawPath(path, color, style = Stroke(r * 0.18f))
        else -> {
            drawPath(path, color, style = Stroke(r * 0.12f))
            clipPath(path) {
                var x = c.x - r * 2
                while (x < c.x + r * 2) { drawLine(color, Offset(x, c.y + r), Offset(x + r * 2, c.y - r), r * 0.12f); x += r * 0.4f }
            }
        }
    }
}

private fun seekName(item: SeekItem) =
    listOf("solid", "hollow", "striped")[item.fill] + " " + listOf("circle", "square", "triangle", "diamond")[item.shape]

@Composable
fun TargetSeekScreen(session: TargetSeekSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status("Find the match", session.streak), pick.statusColor())
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Target ", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.TextDim)
            Canvas(Modifier.size(56.dp).semantics { contentDescription = "Target: ${seekName(q.target)}" }) { drawSeek(q.target, center, size.minDimension * 0.4f) }
        }
        Spacer(Modifier.height(10.dp))
        val rows = q.grid.size / q.columns
        TileGrid(rows, q.columns, Modifier.fillMaxWidth().weight(1f), gap = 8.dp) { i ->
            val item = q.grid[i]
            PressTile(seekName(item), { pick.choose(i) }, Modifier.fillMaxSize(), shape = RoundedCornerShape(14.dp)) {
                Canvas(Modifier.fillMaxSize().padding(10.dp)) { drawSeek(item, center, size.minDimension * 0.42f) }
            }
        }
    }
}

@Composable
fun EdgeWatchScreen(session: EdgeWatchSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    var letter by remember(q) { mutableIntStateOf(-1) }
    val showing = elapsedMs - q.shownAtMs < q.flashMs
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes,
            pick.status(if (showing) "Watch" else if (letter < 0) "Which letter?" else "Where was the dot?", session.streak), pick.statusColor())
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (showing) Q2Big(q.letters[q.letter], 64)
                }
                // Spots around the edge: 4 at the sides, 8 adds the corners. Spot 0 is the top, then clockwise.
                val grid = 5
                TileGrid(grid, grid, Modifier.fillMaxSize(), gap = 6.dp) { cell ->
                    val spot = edgeSpot(cell, grid, q.spots)
                    if (spot >= 0) {
                        val lit = showing && spot == q.spot
                        val decoy = showing && spot in q.decoys
                        PressTile(
                            "Spot ${spot + 1}", { if (!showing && letter >= 0) pick.choose(letter * q.spots + spot) }, Modifier.fillMaxSize(),
                            face = Palette.Surface2, edge = if (!showing && letter >= 0) Palette.Accent else Palette.Outline, shape = RoundedCornerShape(50),
                        ) {
                            if (lit || decoy) Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                                if (lit) drawCircle(Palette.Gold) else drawCircle(Palette.Gold, style = Stroke(size.minDimension * 0.12f))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            q.letters.forEachIndexed { i, l ->
                PressTile("Letter $l${if (letter == i) ", picked" else ""}", { if (!showing) letter = i }, Modifier.weight(1f).fillMaxHeight(),
                    face = if (letter == i) Palette.Primary else Palette.Surface3, edge = if (letter == i) Palette.Text else Palette.Outline,
                    shape = RoundedCornerShape(14.dp)) { Q2Big(l, 30) }
            }
        }
    }
}

/** Spot index (clockwise from the top) for [cell] of a [grid] x [grid] ring, or -1. */
private fun edgeSpot(cell: Int, grid: Int, spots: Int): Int {
    val r = cell / grid
    val c = cell % grid
    val mid = grid / 2
    val last = grid - 1
    val ring = when {
        r == 0 && c == mid -> 0
        r == 0 && c == last -> 1
        r == mid && c == last -> 2
        r == last && c == last -> 3
        r == last && c == mid -> 4
        r == last && c == 0 -> 5
        r == mid && c == 0 -> 6
        r == 0 && c == 0 -> 7
        else -> -1
    }
    if (ring < 0) return -1
    return if (spots == 8) ring else if (ring % 2 == 0) ring / 2 else -1
}

@Composable
fun ShadowMatchScreen(session: ShadowMatchSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    val color = q2Colors[q.shape.sum() % q2Colors.size]
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status("Which shadow fits?", session.streak), pick.statusColor())
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.size(130.dp).semantics { contentDescription = "A shape of ${q.shape.size} squares" }) { drawCells(q.shape, color) }
        Spacer(Modifier.height(14.dp))
        TileGrid(2, 2, Modifier.fillMaxWidth().weight(1f), gap = 10.dp) { i ->
            if (i < q.shadows.size) {
                PressTile("Shadow ${i + 1}", { pick.choose(i) }, Modifier.fillMaxSize(), shape = RoundedCornerShape(14.dp)) {
                    Canvas(Modifier.fillMaxSize().padding(14.dp)) { drawCells(q.shadows[i], Palette.TextDim) }
                }
            }
        }
    }
}

/** Draws cells (row * 4 + column) centred in the canvas. */
private fun DrawScope.drawCells(cells: List<Int>, color: Color) {
    val side = ShadowMatchSession.SIDE
    val rows = cells.maxOf { it / side } - cells.minOf { it / side } + 1
    val cols = cells.maxOf { it % side } - cells.minOf { it % side } + 1
    val step = minOf(size.width / cols, size.height / rows).coerceAtMost(size.minDimension / 3f)
    val ox = (size.width - step * cols) / 2 - cells.minOf { it % side } * step
    val oy = (size.height - step * rows) / 2 - cells.minOf { it / side } * step
    for (c in cells) drawRect(color, Offset(ox + (c % side) * step + 1f, oy + (c / side) * step + 1f), Size(step - 2f, step - 2f))
}

@Composable
fun BigOrBoldScreen(session: BigOrBoldSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status("Tap the bigger number", session.streak), pick.statusColor())
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            q.values.forEachIndexed { i, v ->
                PressTile("$v", { pick.choose(i) }, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(20.dp)) {
                    Q2Big("$v", (120 * q.sizes[i]).toInt())
                }
            }
        }
    }
}

@Composable
fun TrueLengthScreen(session: TrueLengthSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which line is longer?") {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.3f).clearAndSetSemantics { contentDescription = "Two lines, top and bottom" }) {
            for (i in 0..1) {
                val y = size.height * (0.3f + 0.4f * i)
                val half = size.width * q.lengths[i] / 2
                val a = Offset(size.width / 2 - half, y)
                val b = Offset(size.width / 2 + half, y)
                val w = size.width * 0.012f
                drawLine(Palette.Text, a, b, w, StrokeCap.Round)
                val fin = size.width * 0.06f
                // Fins point back over the line (1, "in") or away from it (2, "out").
                val dir = when (q.fins[i]) { 1 -> 1f; 2 -> -1f; else -> 0f }
                if (dir != 0f) for ((end, sign) in listOf(a to 1f, b to -1f)) {
                    drawLine(Palette.Accent, end, end + Offset(fin * sign * dir, -fin), w, StrokeCap.Round)
                    drawLine(Palette.Accent, end, end + Offset(fin * sign * dir, fin), w, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun MidpointScreen(session: MidpointSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which mark is halfway?", columns = 3, label = { i, _ -> listOf("1st", "2nd", "3rd")[i] }) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.4f).clearAndSetSemantics { contentDescription = "A line with three marks, counted from the left end" }) {
            val len = size.width * 0.84f
            val c = center
            rotate(q.tiltDeg, c) {
                val start = Offset(c.x - len / 2, c.y)
                val w = size.width * 0.014f
                drawLine(Palette.Text, start, start + Offset(len, 0f), w, StrokeCap.Round)
                if (q.heavyEnd >= 0) drawCircle(Palette.TextDim, size.width * 0.04f, start + Offset(len * q.heavyEnd, 0f))
                q.marks.forEachIndexed { k, m ->
                    val p = start + Offset(len * m, 0f)
                    drawLine(Palette.Accent, p + Offset(0f, -size.width * 0.05f), p + Offset(0f, size.width * 0.05f), w, StrokeCap.Round)
                    // Dots above each mark count 1, 2, 3 from the left end, matching the buttons.
                    repeat(k + 1) { d -> drawCircle(Palette.Xp, w * 0.9f, p + Offset((d - k / 2f) * w * 3f, -size.width * 0.08f)) }
                }
            }
        }
    }
}

@Composable
fun AngleEyeScreen(session: AngleEyeSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = if (q.nearRight) "Closer to a right angle?" else "Which angle is wider?") {
        Canvas(Modifier.fillMaxWidth().aspectRatio(2f).clearAndSetSemantics { contentDescription = "Two angles, left and right" }) {
            for (i in 0..1) {
                val c = Offset(size.width * (0.25f + 0.5f * i), size.height / 2)
                val arm = size.height * 0.42f * q.armLengths[i]
                val t0 = q.turns[i] * PI.toFloat() / 180f
                val t1 = (q.turns[i] + q.angles[i]) * PI.toFloat() / 180f
                val w = size.height * 0.03f
                drawLine(Palette.Text, c, c + Offset(cos(t0) * arm, sin(t0) * arm), w, StrokeCap.Round)
                drawLine(Palette.Text, c, c + Offset(cos(t1) * arm, sin(t1) * arm), w, StrokeCap.Round)
                drawCircle(Palette.Accent, w, c)
            }
        }
    }
}

@Composable
fun BiggerSliceScreen(session: BiggerSliceSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which share is bigger?") {
        Row(Modifier.fillMaxWidth().aspectRatio(2f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (i in 0..1) {
                Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "${q.tops[i]} of ${q.bottoms[i]}" }, contentAlignment = Alignment.Center) {
                    if (q.numerals && i == 0) Q2Big("${q.tops[i]}/${q.bottoms[i]}", 44)
                    else Canvas(Modifier.fillMaxSize().padding(8.dp)) { drawShare(q.tops[i], q.bottoms[i], q.pies[i]) }
                }
            }
        }
    }
}

private fun DrawScope.drawShare(top: Int, bottom: Int, pie: Boolean) {
    if (pie) {
        val r = size.minDimension / 2
        val tl = Offset(center.x - r, center.y - r)
        val sweep = 360f / bottom
        for (k in 0 until bottom) {
            drawArc(if (k < top) Palette.Gold else Palette.Surface3, -90f + k * sweep, sweep, true, tl, Size(r * 2, r * 2))
            drawArc(Palette.Night, -90f + k * sweep, sweep, true, tl, Size(r * 2, r * 2), style = Stroke(2f))
        }
    } else {
        val h = size.height * 0.4f
        val y = (size.height - h) / 2
        val step = size.width / bottom
        for (k in 0 until bottom) {
            drawRect(if (k < top) Palette.Gold else Palette.Surface3, Offset(k * step + 1f, y), Size(step - 2f, h))
        }
    }
}
