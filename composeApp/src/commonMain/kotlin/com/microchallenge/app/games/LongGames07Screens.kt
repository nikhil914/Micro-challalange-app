package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.challenges.games.B7SimSession
import com.microchallenge.core.challenges.games.BusyDaySession
import com.microchallenge.core.challenges.games.CipherShiftSession
import com.microchallenge.core.challenges.games.CityMapSession
import com.microchallenge.core.challenges.games.DominoChainSession
import com.microchallenge.core.challenges.games.PriceMemorySession
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.RecipeScaleSession
import com.microchallenge.core.challenges.games.SkyControlSession
import com.microchallenge.core.challenges.games.StudyAskSession
import com.microchallenge.core.challenges.games.SumPyramidSession
import com.microchallenge.core.challenges.games.SuspectFace
import com.microchallenge.core.challenges.games.SuspectLineupSession
import com.microchallenge.core.challenges.games.TrainSwitchSession

private val l7Colors = listOf(
    Color(0xFFFF5A5F), Color(0xFF4DA3FF), Color(0xFF3DDC84), Color(0xFFFFD23F), Color(0xFFB47CFF), Color(0xFFFF9F43),
)
private val l7ColorNames = listOf("red", "blue", "green", "yellow", "purple", "orange")

/** Plays the shared right / wrong feedback when [count] goes up. */
@Composable
private fun L7Feedback(key: Any, count: Int, good: Boolean?, streak: Int) {
    val feedback = LocalGameFeedback.current
    LaunchedEffect(key, count) {
        if (count == 0) return@LaunchedEffect
        when (good) {
            true -> if (streak >= 3) feedback.combo(streak) else feedback.correct()
            false -> feedback.wrong()
            null -> {}
        }
    }
}

/**
 * Score row, play area and controls. [stamp] must change whenever the board does (the round
 * clock works): it makes this frame recompose, so lambdas that only read the session redraw.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
private fun L7Frame(stamp: Long, correct: Int, mistakes: Int, status: String, controls: @Composable ColumnScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(correct, mistakes, status, Palette.TextDim)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = content)
        Spacer(Modifier.height(10.dp))
        controls()
    }
}

@Composable
private fun L7Tile(label: String, text: String, modifier: Modifier, on: Boolean = false, size: Int = 22, color: Color = Palette.Text, onPress: () -> Unit) {
    PressTile(label, onPress, modifier, face = if (on) Palette.Primary else Palette.Surface3, edge = if (on) Palette.Text else Palette.Outline, shape = RoundedCornerShape(14.dp)) {
        Text(text, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = size.sp, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
private fun L7Big(text: String, color: Color = Palette.Text, size: Int = 26) {
    Text(text, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = size.sp, color = color, textAlign = TextAlign.Center)
}

@Composable
private fun L7Line(text: String, color: Color = Palette.Text, size: Int = 18) {
    Text(text, fontSize = size.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
}

// ---- simulation games ----

private fun DrawScope.l7Train(center: Offset, color: Color, alpha: Float = 1f) {
    val w = size.width * 0.1f
    val h = w * 0.62f
    drawRoundRect(color.copy(alpha = alpha), Offset(center.x - w / 2, center.y - h / 2), Size(w, h), CornerRadius(h * 0.3f))
    drawRoundRect(Color.White.copy(alpha = 0.55f * alpha), Offset(center.x - w * 0.3f, center.y - h * 0.3f), Size(w * 0.6f, h * 0.25f), CornerRadius(h * 0.1f))
}

@Composable
fun TrainSwitchScreen(session: TrainSwitchSession, elapsedMs: Long, onInput: () -> Unit) {
    session.update()
    L7Feedback(session, session.events, session.lastGood, session.streak)
    val k = session.switchCount
    L7Frame(elapsedMs, session.correct, session.mistakes, "Send each train to its colour", controls = { PuzzleHint("Tap a switch to turn it on: the next train goes to its side station.") }) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val w = maxWidth
            val h = maxHeight
            val trunkX = 0.28f
            val stationX = 0.84f
            fun ty(y: Float) = 0.05f + 0.82f * y
            val t = elapsedMs
            Canvas(Modifier.fillMaxSize()) {
                if (t < 0) return@Canvas
                val stroke = size.width * 0.02f
                val x0 = trunkX * size.width
                drawLine(Palette.Outline, Offset(x0, 0f), Offset(x0, ty(1f) * size.height), stroke, StrokeCap.Round)
                for (i in 0 until k) {
                    val y = ty(session.switchY(i)) * size.height
                    val on = session.switches[i]
                    drawLine(if (on) Palette.Text else Palette.Outline.copy(alpha = 0.6f), Offset(x0, y), Offset(stationX * size.width, y), stroke, StrokeCap.Round)
                    drawCircle(l7Colors[session.stations[i]], size.width * 0.06f, Offset(stationX * size.width, y))
                }
                drawCircle(l7Colors[session.stations[k]], size.width * 0.06f, Offset(x0, ty(1f) * size.height + size.width * 0.03f))
                for (tr in session.trains) {
                    val c = l7Colors[tr.color]
                    when {
                        tr.station < 0 -> l7Train(Offset(x0, ty(tr.y) * size.height), c)
                        tr.station < k -> {
                            val y = ty(session.switchY(tr.station)) * size.height
                            val x = x0 + (stationX * size.width - x0) * tr.out
                            l7Train(Offset(x, y), c, 1f - tr.out * 0.5f)
                            if (!tr.good) drawCircle(Palette.Wrong, size.width * 0.075f, Offset(stationX * size.width, y), style = Stroke(size.width * 0.012f))
                        }
                        else -> {
                            l7Train(Offset(x0, ty(1f) * size.height), c, 1f - tr.out)
                            if (!tr.good) drawCircle(Palette.Wrong, size.width * 0.075f, Offset(x0, ty(1f) * size.height + size.width * 0.03f), style = Stroke(size.width * 0.012f))
                        }
                    }
                }
            }
            val tile = 56.dp
            for (i in 0 until k) {
                val on = session.switches[i]
                PressTile(
                    "Switch ${i + 1} to the ${l7ColorNames[session.stations[i]]} station, ${if (on) "on" else "off"}",
                    { session.toggle(i); onInput() },
                    Modifier.offset(w * 0.56f - tile / 2, h * ty(session.switchY(i)) - tile - 6.dp).size(tile, 44.dp),
                    face = if (on) Palette.Primary else Palette.Surface3, edge = if (on) Palette.Text else Palette.Outline, shape = RoundedCornerShape(12.dp),
                ) { Text(if (on) "ON" else "OFF", fontWeight = FontWeight.Black, fontSize = 15.sp, color = Palette.Text) }
            }
        }
    }
}

@Composable
fun SkyControlScreen(session: SkyControlSession, elapsedMs: Long, onInput: () -> Unit) {
    session.update()
    L7Feedback(session, session.events, session.lastGood, session.streak)
    L7Frame(elapsedMs, session.correct, session.mistakes, "Keep landings apart", controls = { PuzzleHint("Tap a plane to hold it, tap again to clear it to land.") }) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val w = maxWidth
            val h = maxHeight
            val lanes = listOf(0.28f, 0.72f)
            val top = 0.04f
            val span = 0.78f
            val t = session.simMs
            Canvas(Modifier.fillMaxSize()) {
                if (elapsedMs < 0) return@Canvas
                for (r in 0..1) {
                    val x = lanes[r] * size.width
                    drawLine(Palette.Outline.copy(alpha = 0.5f), Offset(x, 0f), Offset(x, (top + span) * size.height), size.width * 0.006f)
                    // Runway, with a bar that fills while it is still too soon after the last landing.
                    val ry = (top + span) * size.height + size.width * 0.04f
                    val rw = size.width * 0.3f
                    drawRoundRect(Palette.Surface3, Offset(x - rw / 2, ry), Size(rw, size.width * 0.06f), CornerRadius(8f))
                    val since = (t - session.lastLanding[r]).toFloat() / session.separationMs
                    if (since < 1f) drawRoundRect(Palette.Wrong.copy(alpha = 0.75f), Offset(x - rw / 2, ry), Size(rw * (1f - since), size.width * 0.06f), CornerRadius(8f))
                }
            }
            val tile = 52.dp
            for (p in session.planes) {
                val prog = session.progress(p)
                val x = w * lanes[p.runway] + if (p.held) 26.dp else 0.dp
                val y = h * (top + span * prog)
                PressTile(
                    "Plane to runway ${p.runway + 1}, ${(prog * 100).toInt()} percent in, ${if (p.held) "holding" else "landing"}",
                    { session.tap(p.id); onInput() },
                    Modifier.offset(x - tile / 2, y - tile / 2).size(tile),
                    face = if (p.held) Palette.Gold.copy(alpha = 0.35f) else Palette.Surface2,
                    edge = if (p.held) Palette.Gold else Palette.Outline, shape = RoundedCornerShape(50),
                ) {
                    val fuel = session.fuel(p)
                    val held = p.held
                    Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                        val path = Path().apply {
                            moveTo(size.width / 2, size.height)
                            lineTo(size.width * 0.15f, size.height * 0.15f)
                            lineTo(size.width / 2, size.height * 0.35f)
                            lineTo(size.width * 0.85f, size.height * 0.15f)
                            close()
                        }
                        drawPath(path, if (held) Palette.Gold else Palette.Text)
                        if (fuel < 1f) drawArc(Palette.Wrong, -90f, 360f * fuel, false, Offset(-6f, -6f), Size(size.width + 12f, size.height + 12f), style = Stroke(4f))
                    }
                }
            }
        }
    }
}

// ---- tasks ----

@Composable
private fun DominoFace(a: Int, b: Int, modifier: Modifier, label: String, on: Boolean = false, onPress: () -> Unit) {
    PressTile(label, onPress, modifier, face = if (on) Palette.Primary.copy(alpha = 0.5f) else Color(0xFFF4F1E8), edge = if (on) Palette.Primary else Palette.Outline, shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text("$a", Modifier.weight(1f), fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF1B1530), textAlign = TextAlign.Center)
            Box(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 6.dp).background(Color(0xFF1B1530)))
            Text("$b", Modifier.weight(1f), fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF1B1530), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun DominoChainScreen(session: DominoChainSession, elapsedMs: Long, onInput: () -> Unit) {
    L7Feedback(session, session.answeredCount, session.lastAnswerCorrect, session.streak)
    val q = session.current
    val d = q.dominoes
    L7Frame(elapsedMs, session.correct, session.mistakes, "Use every domino", controls = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton("Undo left", { session.takeBack(true); onInput() }, Modifier.weight(1f), enabled = session.chain.isNotEmpty())
            SoftButton("Undo right", { session.takeBack(false); onInput() }, Modifier.weight(1f), enabled = session.chain.isNotEmpty())
            SoftButton("New set", { session.skip(); onInput() }, Modifier.weight(1f))
        }
    }) {
        L7Line("Chain", Palette.TextDim, 14)
        Spacer(Modifier.height(6.dp))
        val chain = session.chain.toList()
        if (chain.isEmpty()) L7Line("Tap a domino to start", Palette.TextDim, 15)
        chain.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().height(46.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (i, flip) ->
                    val (a, b) = if (flip) d[i].second to d[i].first else d[i]
                    val end = i == chain.first().first || i == chain.last().first
                    DominoFace(a, b, Modifier.weight(1f).fillMaxHeight(), "Laid $a $b" + if (end) ", tap to take back" else "", on = end) {
                        if (end) { session.takeBack(i == chain.first().first); onInput() }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(18.dp))
        L7Line("Left to lay", Palette.TextDim, 14)
        Spacer(Modifier.height(6.dp))
        val left = d.indices.filter { i -> chain.none { it.first == i } }
        left.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().height(52.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { i -> DominoFace(d[i].first, d[i].second, Modifier.weight(1f).fillMaxHeight(), "Domino ${d[i].first} ${d[i].second}") { session.place(i); onInput() } }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun BusyDayScreen(session: BusyDaySession, elapsedMs: Long, onInput: () -> Unit) {
    L7Feedback(session, session.answeredCount, session.lastAnswerCorrect, session.streak)
    val q = session.current
    val broken = session.broken
    L7Frame(elapsedMs, session.correct, session.mistakes, if (broken.isNotEmpty()) "A rule is broken: fix it" else "Plan the day", controls = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton("New day", { session.skip(); onInput() }, Modifier.weight(1f))
            ChunkyButton("Check", { session.check(); onInput() }, Modifier.weight(1f), enabled = session.full, height = 52.dp)
        }
    }) {
        q.rules.forEachIndexed { i, r ->
            L7Line(session.ruleText(r), if (i in broken) Palette.Wrong else Palette.Text, 15)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            q.events.forEachIndexed { e, name ->
                val placed = session.plan.contains(e)
                L7Tile("$name" + if (placed) ", placed" else "", name, Modifier.weight(1f).fillMaxHeight(), on = session.picked == e, size = 13,
                    color = if (placed && session.picked != e) Palette.TextFaint else Palette.Text) { session.pick(e); onInput() }
            }
        }
        Spacer(Modifier.height(10.dp))
        q.slots.forEachIndexed { s, time ->
            if (s == q.morning) L7Line("Lunch", Palette.TextFaint, 12)
            val e = session.plan[s]
            Row(Modifier.fillMaxWidth().height(46.dp).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(time, Modifier.width(60.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Palette.TextDim)
                L7Tile("$time, ${if (e >= 0) q.events[e] else "empty"}", if (e >= 0) q.events[e] else "", Modifier.weight(1f).fillMaxHeight(), size = 16) {
                    session.tapSlot(s); onInput()
                }
            }
        }
    }
}

// ---- study then answer ----

@Composable
private fun <S, Q : com.microchallenge.core.challenges.games.QuizQuestion> L7StudyAsk(
    session: StudyAskSession<S, Q>,
    elapsedMs: Long,
    onInput: () -> Unit,
    studyHint: String,
    askHint: String,
    columns: Int = 2,
    option: (@Composable (index: Int, text: String, modifier: Modifier, onPress: () -> Unit) -> Unit)? = null,
    study: @Composable ColumnScope.(S) -> Unit,
    ask: @Composable ColumnScope.(Q) -> Unit,
) {
    L7Feedback(session, session.answeredCount, session.lastAnswerCorrect, session.streak)
    val studying = session.phase == StudyAskSession.Phase.STUDY && elapsedMs >= 0
    val q = session.current
    val answered = session.answeredCount
    L7Frame(elapsedMs, session.correct, session.mistakes, if (studying) studyHint else askHint, controls = {
        if (studying) {
            Box(Modifier.fillMaxWidth().height(6.dp).background(Palette.Surface3, RoundedCornerShape(3.dp))) {
                Box(Modifier.fillMaxWidth(session.studyLeft).fillMaxHeight().background(Palette.Xp, RoundedCornerShape(3.dp)))
            }
            Spacer(Modifier.height(10.dp))
            ChunkyButton("I'm ready", { session.ready(); onInput() }, Modifier.fillMaxWidth(), height = 56.dp)
        } else {
            q.options.indices.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { i ->
                        val press = { if (session.answeredCount == answered) { session.answer(i); onInput() } }
                        if (option != null) option(i, q.options[i], Modifier.weight(1f), press)
                        else ChunkyButton(q.options[i], press, Modifier.weight(1f).semantics { contentDescription = q.options[i] }, height = 58.dp,
                            fontSize = if (q.options[i].length > 6) 17.sp else 22.sp)
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }) {
        if (studying) study(session.scene) else ask(q)
    }
}

@Composable
fun CityMapScreen(session: CityMapSession, elapsedMs: Long, onInput: () -> Unit) {
    L7StudyAsk(session, elapsedMs, onInput, "Learn the map", "Where do you end up?", study = { map ->
        L7Line("Top of the map is up", Palette.TextDim, 13)
        Spacer(Modifier.height(8.dp))
        TileGrid(map.size, map.size, Modifier.fillMaxWidth().aspectRatio(1f), gap = 4.dp) { cell ->
            val mark = map.landmarks.firstOrNull { it.col == cell % map.size && it.row == cell / map.size }
            Box(Modifier.fillMaxSize().background(if (mark != null) Palette.Primary.copy(alpha = 0.45f) else Palette.Surface2, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                if (mark != null) Text(mark.name, fontSize = if (map.size > 4) 10.sp else 12.sp, fontWeight = FontWeight.Bold, color = Palette.Text, textAlign = TextAlign.Center)
            }
        }
    }) { q ->
        L7Line("Start at the ${q.start}, facing up.", Palette.Text, 20)
        Spacer(Modifier.height(10.dp))
        q.steps.forEach { L7Big(it.replaceFirstChar { c -> c.uppercase() }, Palette.Xp, 24) }
    }
}

@Composable
fun PriceMemoryScreen(session: PriceMemorySession, elapsedMs: Long, onInput: () -> Unit) {
    L7StudyAsk(session, elapsedMs, onInput, "Remember the prices", "Basket total?", study = { items ->
        items.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 24.dp)) {
                Text(item.name, Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                Text("${item.price}", fontFamily = AppFonts.display, fontSize = 28.sp, fontWeight = FontWeight.Black, color = Palette.Gold)
            }
        }
    }) { q ->
        val items = session.scene
        q.basket.forEach { (i, n) -> L7Big("$n × ${items[i].name}", Palette.Text, 28) }
    }
}

private val l7Hair = listOf(Color(0xFF231F20), Color(0xFFD9542B), Color(0xFFF2D06B), Color(0xFFB8B8C0))
private val l7Shirt = listOf(Color(0xFF3D7BFF), Color(0xFF2EB872), Color(0xFFE5484D), Color(0xFFFFC93C))

private fun DrawScope.l7Face(f: SuspectFace) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2, h * 0.42f)
    val r = w * 0.24f
    drawRoundRect(l7Shirt[f.shirt], Offset(w * 0.2f, h * 0.7f), Size(w * 0.6f, h * 0.3f), CornerRadius(w * 0.12f))
    drawCircle(l7Hair[f.hair], r * 1.08f, c - Offset(0f, r * 0.15f))
    drawCircle(Color(0xFFF1C7A0), r, c)
    if (f.beard == 1) drawArc(l7Hair[f.hair], 10f, 160f, true, Offset(c.x - r, c.y - r * 0.4f), Size(r * 2, r * 1.5f))
    drawCircle(Color(0xFF1B1530), r * 0.1f, c + Offset(-r * 0.38f, -r * 0.1f))
    drawCircle(Color(0xFF1B1530), r * 0.1f, c + Offset(r * 0.38f, -r * 0.1f))
    if (f.glasses == 1) {
        val s = Stroke(w * 0.025f)
        drawCircle(Color(0xFF1B1530), r * 0.27f, c + Offset(-r * 0.38f, -r * 0.1f), style = s)
        drawCircle(Color(0xFF1B1530), r * 0.27f, c + Offset(r * 0.38f, -r * 0.1f), style = s)
        drawLine(Color(0xFF1B1530), c + Offset(-r * 0.11f, -r * 0.1f), c + Offset(r * 0.11f, -r * 0.1f), w * 0.02f)
    }
    when (f.hat) {
        1 -> {
            drawArc(Color(0xFF6C4BD8), 180f, 180f, true, Offset(c.x - r * 1.05f, c.y - r * 1.25f), Size(r * 2.1f, r * 1.4f))
            drawRoundRect(Color(0xFF6C4BD8), Offset(c.x - r * 0.2f, c.y - r * 0.62f), Size(r * 1.35f, r * 0.18f), CornerRadius(r * 0.1f))
        }
        2 -> {
            drawRect(Color(0xFF2A2A33), Offset(c.x - r * 0.7f, c.y - r * 1.9f), Size(r * 1.4f, r * 1.05f))
            drawRect(Color(0xFF2A2A33), Offset(c.x - r * 1.15f, c.y - r * 0.9f), Size(r * 2.3f, r * 0.18f))
        }
    }
}

@Composable
fun SuspectLineupScreen(session: SuspectLineupSession, elapsedMs: Long, onInput: () -> Unit) {
    L7StudyAsk(session, elapsedMs, onInput, "Remember the suspect", "Who matches?", option = { i, _, modifier, press ->
        val face = session.current.faces[i]
        PressTile("Face ${i + 1}", press, modifier.height(120.dp), face = Palette.Surface2, shape = RoundedCornerShape(14.dp)) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) { l7Face(face) }
        }
    }, study = { scene ->
        L7Line("The witness says the suspect had:", Palette.TextDim, 16)
        Spacer(Modifier.height(12.dp))
        scene.described.forEach { L7Big(SuspectLineupSession.describe(scene.suspect, it), Palette.Text, 26) }
    }) {
        L7Line("Pick the face that matches every detail.", Palette.TextDim, 16)
    }
}

// ---- quizzes ----

@Composable
fun CipherShiftScreen(session: CipherShiftSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, "Crack the code") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            L7Line("${q.example} is written as", Palette.TextDim, 18)
            L7Big(q.exampleCode, Palette.Xp, 34)
            Spacer(Modifier.height(24.dp))
            L7Line("So what is", Palette.TextDim, 18)
            L7Big(q.code, Palette.Gold, 40)
        }
    }
}

@Composable
fun RecipeScaleScreen(session: RecipeScaleSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val unit = if (q.unit.isEmpty()) "" else " ${q.unit}"
    QuizLayout(session, elapsedMs, onInput, "Scale the recipe", label = { _, t -> t + unit }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            L7Line("Serves ${q.serves}", Palette.TextDim, 18)
            L7Big("${q.amount}$unit ${q.ingredient}", Palette.Text, 34)
            Spacer(Modifier.height(24.dp))
            L7Line("How much for", Palette.TextDim, 18)
            L7Big("${q.people} people?", Palette.Xp, 36)
        }
    }
}

@Composable
fun SumPyramidScreen(session: SumPyramidSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, "Each block = the two below") {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val n = q.rows.size
            q.rows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { c, v ->
                        val hidden = q.hidden == (r to c)
                        Box(
                            Modifier.size(if (n > 3) 62.dp else 74.dp, 52.dp)
                                .background(if (hidden) Palette.Primary else Palette.Surface3, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (hidden) "?" else "$v", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Palette.Text) }
                    }
                }
            }
        }
    }
}
