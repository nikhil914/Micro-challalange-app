package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.CubeFoldSession
import com.microchallenge.core.challenges.games.DayFinderQuestion
import com.microchallenge.core.challenges.games.DayFinderSession
import com.microchallenge.core.challenges.games.GearTurnSession
import com.microchallenge.core.challenges.games.KeepTrackSession
import com.microchallenge.core.challenges.games.LinkUpSession
import com.microchallenge.core.challenges.games.MatrixGapSession
import com.microchallenge.core.challenges.games.MatrixItem
import com.microchallenge.core.challenges.games.PaperPunchSession
import com.microchallenge.core.challenges.games.PathRecallSession
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.SeesawSession
import com.microchallenge.core.challenges.games.ShellSwapQuestion
import com.microchallenge.core.challenges.games.ShellSwapSession
import com.microchallenge.core.challenges.games.VennSortSession
import com.microchallenge.core.challenges.games.WhichFirstSession
import kotlin.math.PI
import kotlin.math.sin

/** The six named colours of Cube Fold and Link Up, in the order of CubeFoldSession.COLOR_NAMES. */
private val q3Named = listOf(
    Color(0xFFFF5A5F), Color(0xFF4C9BFF), Color(0xFF3CCB7F), Color(0xFFFFC53D), Color(0xFFA77BFF), Color(0xFFF2F2F7),
)

/** Simple shapes for Keep Track and Matrix Gap: 0 circle, 1 square, 2 triangle, 3 diamond. */
private fun DrawScope.q3Shape(kind: Int, c: Offset, r: Float, color: Color) {
    when (kind) {
        0 -> drawCircle(color, r, c)
        1 -> drawRect(color, Offset(c.x - r * 0.85f, c.y - r * 0.85f), Size(r * 1.7f, r * 1.7f))
        2 -> drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.8f); lineTo(c.x - r, c.y + r * 0.8f); close() }, color)
        else -> drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close() }, color)
    }
}

private fun ordinal(n: Int) = "$n" + when {
    n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th"
}

/**
 * Layout for the memory games: score row, the prompt, and the answer buttons only once the
 * study phase is over (taps during study can't answer).
 */
@Composable
private fun Q3Study(
    session: QuizSession<*>,
    elapsedMs: Long,
    onInput: () -> Unit,
    hint: String,
    studying: Boolean,
    labels: List<String>,
    columns: Int = 2,
    prompt: @Composable ColumnScope.() -> Unit,
) {
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status(if (studying) "Watch closely" else hint, session.streak), pick.statusColor())
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = prompt)
        Spacer(Modifier.height(12.dp))
        val rows = labels.indices.chunked(columns)
        Column(Modifier.height((rows.size * 72).dp)) {
            if (!studying) rows.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { i -> ChunkyButton(labels[i], { pick.choose(i) }, Modifier.weight(1f), height = 64.dp, fontSize = if (labels[i].length > 6) 18.sp else 22.sp) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun CubeFoldScreen(session: CubeFoldSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Opposite the starred face?", columns = 2) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp).clearAndSetSemantics {
            contentDescription = "Cube net, starred face is ${CubeFoldSession.COLOR_NAMES[q.colors[q.marked]]}"
        }) {
            val minR = q.cells.minOf { it / 5 }; val maxR = q.cells.maxOf { it / 5 }
            val minC = q.cells.minOf { it % 5 }; val maxC = q.cells.maxOf { it % 5 }
            val step = minOf(size.width / (maxC - minC + 1), size.height / (maxR - minR + 1))
            val ox = (size.width - step * (maxC - minC + 1)) / 2
            val oy = (size.height - step * (maxR - minR + 1)) / 2
            q.cells.forEachIndexed { i, c ->
                val tl = Offset(ox + (c % 5 - minC) * step, oy + (c / 5 - minR) * step)
                drawRect(q3Named[q.colors[i]], tl + Offset(2f, 2f), Size(step - 4f, step - 4f))
                if (i == q.marked) {
                    val ctr = tl + Offset(step / 2, step / 2)
                    drawCircle(Palette.Night, step * 0.22f, ctr)
                    drawIcon(GameArt.ICON_STAR, ctr, step * 0.18f, Color.White)
                }
            }
        }
    }
}

@Composable
fun PaperPunchScreen(session: PaperPunchSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Where are the holes?", columns = 4) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val foldText = q.folds.joinToString(", then ") { if (it == 0) "left half over the right" else "top half over the bottom" }
            Text("Folded $foldText, then punched.", color = Palette.TextDim, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.size(150.dp).clearAndSetSemantics { contentDescription = "Folded paper with one hole" }) {
                val step = size.width / 4
                for (cell in 0 until 16) {
                    val away = (0 in q.folds && cell % 4 < 2) || (1 in q.folds && cell / 4 < 2)
                    drawRect(if (away) Palette.Surface1 else Palette.Text.copy(alpha = 0.85f), Offset((cell % 4) * step + 1f, (cell / 4) * step + 1f), Size(step - 2f, step - 2f))
                }
                drawCircle(Palette.Night, step * 0.25f, Offset((q.punch % 4 + 0.5f) * step, (q.punch / 4 + 0.5f) * step))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                q.patterns.forEachIndexed { i, holes ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(64.dp).semantics { contentDescription = "Pattern ${'A' + i}, ${holes.size} holes" }) {
                            val step = size.width / 4
                            drawRect(Palette.Text.copy(alpha = 0.85f))
                            for (h in holes) drawCircle(Palette.Night, step * 0.25f, Offset((h % 4 + 0.5f) * step, (h / 4 + 0.5f) * step))
                        }
                        Text("${'A' + i}", color = Palette.Text, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun GearTurnScreen(session: GearTurnSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which way does the last wheel turn?") {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f).clearAndSetSemantics {
            contentDescription = "${q.sizes.size} wheels. Links: " + q.links.joinToString { listOf("teeth", "belt", "crossed belt")[it] }
        }) {
            val n = q.sizes.size
            val perRow = minOf(n, 5)
            val slot = size.width / perRow
            val r = slot * 0.36f
            fun centre(i: Int): Offset {
                // Snake: left to right, then right to left on the second row.
                val row = i / perRow
                val col = if (row % 2 == 0) i % perRow else perRow - 1 - i % perRow
                return Offset((col + 0.5f) * slot, size.height * (if (n > perRow) 0.28f + 0.44f * row else 0.5f))
            }
            for (i in 0 until n - 1) {
                val a = centre(i); val b = centre(i + 1)
                val w = r * 0.12f
                when (q.links[i]) {
                    0 -> drawLine(Palette.TextFaint, a, b, w * 0.6f)
                    1 -> {
                        val dx = b.x - a.x; val dy = b.y - a.y
                        val len = kotlin.math.sqrt(dx * dx + dy * dy)
                        val nx = -dy / len * r * 0.8f; val ny = dx / len * r * 0.8f
                        drawLine(Palette.Accent, a + Offset(nx, ny), b + Offset(nx, ny), w)
                        drawLine(Palette.Accent, a - Offset(nx, ny), b - Offset(nx, ny), w)
                    }
                    else -> {
                        val dx = b.x - a.x; val dy = b.y - a.y
                        val len = kotlin.math.sqrt(dx * dx + dy * dy)
                        val nx = -dy / len * r * 0.8f; val ny = dx / len * r * 0.8f
                        drawLine(Palette.Wrong, a + Offset(nx, ny), b - Offset(nx, ny), w)
                        drawLine(Palette.Wrong, a - Offset(nx, ny), b + Offset(nx, ny), w)
                    }
                }
            }
            for (i in 0 until n) {
                val c = centre(i)
                val rr = r * q.sizes[i]
                val teeth = 10
                for (k in 0 until teeth) {
                    val a = 2 * PI * k / teeth
                    drawLine(Palette.Gold, c, c + Offset((kotlin.math.cos(a) * rr * 1.12f).toFloat(), (sin(a) * rr * 1.12f).toFloat()), rr * 0.22f)
                }
                drawCircle(Palette.Gold, rr, c)
                drawCircle(Palette.Night, rr * 0.25f, c)
                if (i == 0) drawArc(Palette.Text, -60f, 120f, false, c - Offset(rr * 1.35f, rr * 1.35f), Size(rr * 2.7f, rr * 2.7f), style = Stroke(rr * 0.12f, cap = StrokeCap.Round))
                if (i == n - 1) drawCircle(Palette.Text, rr * 1.3f, c, style = Stroke(rr * 0.06f))
            }
        }
    }
}

@Composable
fun SeesawScreen(session: SeesawSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which weight balances it?", columns = 2) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.8f).clearAndSetSemantics {
            contentDescription = "Left: " + q.left.joinToString { "${it.second} kilos at distance ${it.first}" } + ". Empty hook on the right at distance ${q.hook}"
        }) {
            val mid = size.width / 2
            val y = size.height * 0.72f
            val step = size.width * 0.105f
            drawLine(Palette.Text, Offset(mid - step * 4.4f, y), Offset(mid + step * 4.4f, y), size.height * 0.03f, StrokeCap.Round)
            drawPath(Path().apply { moveTo(mid, y); lineTo(mid + step * 0.5f, size.height * 0.95f); lineTo(mid - step * 0.5f, size.height * 0.95f); close() }, Palette.TextDim)
            for (d in 1..4) for (s in listOf(-1, 1)) drawCircle(Palette.TextFaint, step * 0.06f, Offset(mid + s * d * step, y + step * 0.2f))
            val block = step * 0.55f
            for ((d, kg) in q.left) {
                val x = mid - d * step
                // One small block per kilo, stacked in a column of up to 4.
                for (k in 0 until kg) {
                    val col = k / 4
                    val row = k % 4
                    drawRect(Palette.Accent, Offset(x - block / 2 + (col - (kg - 1) / 8f) * block * 0.5f, y - (row + 1) * block * 1.05f - col * 2f), Size(block, block))
                }
            }
            val hx = mid + q.hook * step
            drawCircle(Palette.Xp, block * 0.6f, Offset(hx, y - block * 0.8f), style = Stroke(block * 0.12f))
        }
    }
}

private fun DrawScope.matrixCell(item: MatrixItem, tl: Offset, side: Float) {
    val color = listOf(Palette.Accent, Palette.Gold, Palette.Correct)[item.color]
    val r = side * 0.14f
    for (k in 0 until item.count) {
        val c = tl + Offset(side * (k + 1) / (item.count + 1), side / 2)
        q3Shape(item.shape, c, r, color)
    }
}

@Composable
fun MatrixGapScreen(session: MatrixGapSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Which piece fills the gap?", columns = 4) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(210.dp).clearAndSetSemantics { contentDescription = "Three by three pattern with a gap" }) {
                val side = size.width / 3
                for (i in 0 until 9) {
                    val tl = Offset((i % 3) * side, (i / 3) * side)
                    drawRoundRect(if (i == q.gap) Palette.Surface3 else Palette.Surface2, tl + Offset(3f, 3f), Size(side - 6f, side - 6f), CornerRadius(12f))
                    if (i != q.gap) matrixCell(q.grid[i], tl, side)
                    else drawCircle(Palette.Xp, side * 0.12f, tl + Offset(side / 2, side / 2), style = Stroke(side * 0.03f))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                q.choices.forEachIndexed { i, item ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(70.dp).semantics { contentDescription = "Piece ${'A' + i}" }) {
                            drawRoundRect(Palette.Surface2, cornerRadius = CornerRadius(12f))
                            matrixCell(item, Offset.Zero, size.width)
                        }
                        Text("${'A' + i}", color = Palette.Text, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShellSwapScreen(session: ShellSwapSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val t = elapsedMs - q.shownAtMs
    val studying = elapsedMs < q.studyEndMs
    Q3Study(session, elapsedMs, onInput, "Where is the gem?", studying, q.options, columns = q.cups) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f).clearAndSetSemantics {
            contentDescription = if (studying) "Cups shuffling" else "${q.cups} cups in a row"
        }) { drawCups(q, t, studying) }
    }
}

private fun DrawScope.drawCups(q: ShellSwapQuestion, t: Long, studying: Boolean) {
    val slot = size.width / q.cups
    val y = size.height * 0.6f
    // Which slot each cup sits in, after the swaps finished so far.
    val slotOf = IntArray(q.cups) { it }
    val moving = (t - ShellSwapQuestion.SHOW_MS).coerceAtLeast(0L)
    val done = if (studying) (moving / q.swapMs).toInt().coerceAtMost(q.swaps.size) else q.swaps.size
    for (k in 0 until done) {
        val (a, b) = q.swaps[k]
        for (cup in slotOf.indices) slotOf[cup] = when (slotOf[cup]) { a -> b; b -> a; else -> slotOf[cup] }
    }
    val frac = if (studying && done < q.swaps.size && t >= ShellSwapQuestion.SHOW_MS) (moving % q.swapMs).toFloat() / q.swapMs else 0f
    val swap = q.swaps.getOrNull(done)
    val w = slot * 0.6f
    val h = size.height * 0.4f
    if (t < ShellSwapQuestion.SHOW_MS) drawCircle(Palette.Gold, slot * 0.1f, Offset((q.start + 0.5f) * slot, y + h * 0.25f))
    for (cup in slotOf.indices) {
        var x = (slotOf[cup] + 0.5f) * slot
        var lift = if (t < ShellSwapQuestion.SHOW_MS && cup == q.start) h * 0.45f else 0f
        if (swap != null && frac > 0f && slotOf[cup] in listOf(swap.first, swap.second)) {
            val to = if (slotOf[cup] == swap.first) swap.second else swap.first
            x += (to - slotOf[cup]) * slot * frac
            lift = (if (slotOf[cup] == swap.first) 1 else -1) * h * 0.25f * sin(PI * frac).toFloat()
        }
        val top = y - h / 2 - lift
        drawPath(Path().apply {
            moveTo(x - w * 0.35f, top); lineTo(x + w * 0.35f, top); lineTo(x + w / 2, top + h); lineTo(x - w / 2, top + h); close()
        }, Palette.Primary)
        drawRect(Palette.PrimaryEdge, Offset(x - w / 2, top + h - h * 0.12f), Size(w, h * 0.12f))
    }
}

@Composable
fun DayFinderScreen(session: DayFinderSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = "Count the days", columns = 2) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text("The ${ordinal(q.known)} is a ${DayFinderQuestion.DAY_NAMES[q.knownDay]}.", color = Palette.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Text("What day is the ${ordinal(q.asked)}?", color = Palette.Xp, fontSize = 28.sp, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PathRecallScreen(session: PathRecallSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val feedback = LocalGameFeedback.current
    val studying = elapsedMs < q.studyEndMs
    val shown = if (studying) ((elapsedMs - q.shownAtMs) / q.stepMs + 1).toInt().coerceIn(0, q.path.size) else 0
    val progress = session.progress
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, if (studying) "Watch the path" else "Tap it again, start to end",
            if (studying) Palette.TextDim else Palette.Xp)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true)) {
                TileGrid(q.side, q.side, Modifier.fillMaxSize(), gap = 6.dp) { cell ->
                    val step = q.path.indexOf(cell)
                    val lit = (studying && step in 0 until shown) || (!studying && step in 0 until progress)
                    val newest = studying && step == shown - 1
                    PressTile(
                        "Row ${cell / q.side + 1}, column ${cell % q.side + 1}" + if (lit) ", on the path" else "",
                        {
                            if (!studying) {
                                val before = session.correct + session.mistakes
                                val ok = session.tap(cell)
                                if (session.correct + session.mistakes != before) { if (ok) feedback.correct() else feedback.wrong() }
                                onInput()
                            }
                        },
                        Modifier.fillMaxSize(),
                        face = when { newest -> Palette.Gold; lit -> Palette.Primary; else -> Palette.Surface2 },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        if (lit && !studying) Text("${step + 1}", color = Palette.Text, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LinkUpScreen(session: LinkUpSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    Q3Study(session, elapsedMs, onInput, "Which colour went with this?", studying, q.options) {
        if (studying) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics {
                contentDescription = "Learn the pairs: " + q.pairs.joinToString { "icon ${it.first} is ${com.microchallenge.core.challenges.games.CubeFoldSession.COLOR_NAMES[it.second]}" }
            }) {
                q.pairs.forEach { (icon, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(56.dp)) { drawIcon(icon, center, size.minDimension * 0.42f, Palette.Text) }
                        Canvas(Modifier.size(width = 48.dp, height = 22.dp)) { drawRoundRect(q3Named[color], cornerRadius = CornerRadius(8f)) }
                    }
                }
            }
        } else {
            Canvas(Modifier.size(120.dp).semantics { contentDescription = "Icon ${q.askIcon}" }) { drawIcon(q.askIcon, center, size.minDimension * 0.42f, Palette.Text) }
        }
    }
}

@Composable
fun WhichFirstScreen(session: WhichFirstSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    val index = ((elapsedMs - q.shownAtMs) / q.stepMs).toInt()
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, pick.status(if (studying) "Remember the order" else "Which came first?", session.streak), pick.statusColor())
        Spacer(Modifier.height(12.dp))
        if (studying) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val icon = q.sequence.getOrNull(index)
                if (icon != null) Canvas(Modifier.size(150.dp).clearAndSetSemantics { contentDescription = "Icon ${index + 1} of ${q.sequence.size}" }) {
                    drawIcon(icon, center, size.minDimension * 0.42f)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                q.pair.forEachIndexed { i, icon ->
                    PressTile("Icon ${i + 1}", { pick.choose(i) }, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(20.dp)) {
                        Canvas(Modifier.fillMaxSize().padding(24.dp)) { drawIcon(icon, center, size.minDimension * 0.42f) }
                    }
                }
            }
        }
    }
}

@Composable
fun KeepTrackScreen(session: KeepTrackSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    val index = ((elapsedMs - q.shownAtMs) / q.stepMs).toInt()
    val colors = listOf(Palette.Accent, Palette.Gold, Palette.Correct)
    Q3Study(session, elapsedMs, onInput, "How many of these?", studying, q.options, columns = q.options.size) {
        val kind = if (studying) q.sequence.getOrNull(index) else q.asked
        // A short blank between items keeps repeats visible as separate flashes.
        val blank = studying && (elapsedMs - q.shownAtMs) % q.stepMs > q.stepMs * 3 / 4
        if (kind != null && !blank) Canvas(Modifier.size(140.dp).clearAndSetSemantics {
            contentDescription = if (studying) "Shape ${index + 1}" else "Count this shape"
        }) { q3Shape(kind, center, size.minDimension * 0.4f, colors[kind]) }
        else Spacer(Modifier.size(140.dp))
    }
}

@Composable
fun VennSortScreen(session: VennSortSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val colors = listOf(Palette.Accent, Palette.Gold, Palette.Correct)
    QuizLayout(session, elapsedMs, onInput, hint = "Where does it go?", columns = 2, buttonHeight = if (q.sets.size == 3) 48.dp else 64.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${q.number}", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 56.sp, color = Palette.Text)
            Canvas(Modifier.size(width = 220.dp, height = 140.dp).clearAndSetSemantics { contentDescription = "Circles: " + q.sets.joinToString() }) {
                val r = size.height * 0.38f
                val centres = if (q.sets.size == 2) listOf(Offset(size.width * 0.38f, size.height / 2), Offset(size.width * 0.62f, size.height / 2))
                else listOf(Offset(size.width * 0.38f, size.height * 0.4f), Offset(size.width * 0.62f, size.height * 0.4f), Offset(size.width * 0.5f, size.height * 0.64f))
                centres.forEachIndexed { i, c ->
                    drawCircle(colors[i].copy(alpha = 0.18f), r, c)
                    drawCircle(colors[i], r, c, style = Stroke(4f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                q.sets.forEachIndexed { i, s -> Text(s, color = colors[i], fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }
}
