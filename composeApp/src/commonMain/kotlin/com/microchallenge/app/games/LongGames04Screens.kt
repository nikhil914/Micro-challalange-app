package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.LocalGameFeedback
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.challenges.games.BalloonBankSession
import com.microchallenge.core.challenges.games.DoubleBackSession
import com.microchallenge.core.challenges.games.ExactChangeSession
import com.microchallenge.core.challenges.games.Gate
import com.microchallenge.core.challenges.games.LogicGatesSession
import com.microchallenge.core.challenges.games.NumberForgeSession
import com.microchallenge.core.challenges.games.OrderUpSession
import com.microchallenge.core.challenges.games.PegPlanSession
import com.microchallenge.core.challenges.games.QuizSession
import com.microchallenge.core.challenges.games.RebuildSession
import com.microchallenge.core.challenges.games.RoomRecallSession
import com.microchallenge.core.challenges.games.ShortRouteSession
import com.microchallenge.core.challenges.games.TruthStatement
import com.microchallenge.core.challenges.games.TruthTellersSession
import com.microchallenge.core.challenges.games.ValueLineSession
import com.microchallenge.core.challenges.games.WhoHasWhatSession

private val l4Colors = listOf(Palette.Accent, Palette.Gold, Palette.Correct, Palette.Xp, Palette.Primary, Palette.Streak)

/** Plays the shared right / wrong feedback whenever a task of [session] ends. */
@Composable
private fun L4Feedback(session: QuizSession<*>) {
    val feedback = LocalGameFeedback.current
    val count = session.answeredCount
    LaunchedEffect(session, count) {
        if (count == 0) return@LaunchedEffect
        when (session.lastAnswerCorrect) {
            true -> if (session.streak >= 3) feedback.combo(session.streak) else feedback.correct()
            false -> feedback.wrong()
            null -> {}
        }
    }
}

/** Score row, the task area, and controls under it. */
@Composable
private fun L4Frame(session: QuizSession<*>, status: String, controls: @Composable ColumnScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    L4Feedback(session)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.correct, session.mistakes, status, Palette.TextDim)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = content)
        Spacer(Modifier.height(10.dp))
        controls()
    }
}

@Composable
private fun L4Tile(label: String, text: String, modifier: Modifier, on: Boolean = false, size: Int = 24, color: Color = Palette.Text, onPress: () -> Unit) {
    PressTile(label, onPress, modifier, face = if (on) Palette.Primary else Palette.Surface3, edge = if (on) Palette.Text else Palette.Outline, shape = RoundedCornerShape(14.dp)) {
        Text(text, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = size.sp, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
private fun L4Buttons(vararg buttons: Pair<String, () -> Unit>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        buttons.forEach { (t, f) -> SoftButton(t, f, Modifier.weight(1f)) }
    }
}

@Composable
fun NumberForgeScreen(session: NumberForgeSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, if (session.picked >= 0 && session.op < 0) "Pick + − × ÷" else "Make ${q.target}", controls = {
        Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberForgeSession.OPS.forEachIndexed { i, o ->
                L4Tile("Operation $o", o, Modifier.weight(1f).fillMaxHeight(), on = session.op == i) { session.tapOp(i); onInput() }
            }
        }
        Spacer(Modifier.height(10.dp))
        L4Buttons("Reset" to { session.reset(); onInput() }, "New hand" to { session.skip(); onInput() })
    }) {
        Text("${q.target}", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 64.sp, color = Palette.Xp,
            modifier = Modifier.semantics { contentDescription = "Target ${q.target}" })
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            session.cards.forEachIndexed { i, v ->
                if (v == null) Spacer(Modifier.weight(1f))
                else L4Tile("Card $v", "$v", Modifier.weight(1f).fillMaxHeight(), on = session.picked == i, size = 30) { session.tapCard(i); onInput() }
            }
        }
    }
}

@Composable
fun ExactChangeScreen(session: ExactChangeSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Fewest coins", controls = {
        Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            q.coins.forEach { c -> L4Tile("Add a $c coin", "$c", Modifier.weight(1f).fillMaxHeight(), size = 20, color = Palette.Gold) { session.addCoin(c); onInput() } }
        }
        Spacer(Modifier.height(10.dp))
        ChunkyButton("Give change", { session.give(); onInput() }, Modifier.fillMaxWidth(), height = 56.dp)
    }) {
        Text("Price ${q.price}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
        Text("Paid ${q.paid}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.TextDim)
        Spacer(Modifier.height(16.dp))
        Text("Your change (tap a coin to take it back)", fontSize = 14.sp, color = Palette.TextDim)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            session.tray.forEachIndexed { i, c ->
                PressTile("Coin $c, take back", { session.removeAt(i); onInput() }, Modifier.size(44.dp), face = Palette.Gold.copy(alpha = 0.3f), edge = Palette.Gold, shape = RoundedCornerShape(50)) {
                    Text("$c", fontWeight = FontWeight.Black, color = Palette.Text)
                }
            }
        }
    }
}

@Composable
fun ValueLineScreen(session: ValueLineSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Smallest first") {
        val cols = if (q.labels.size > 4) 3 else 2
        val rows = (q.labels.size + cols - 1) / cols
        TileGrid(rows, cols, Modifier.fillMaxWidth().height((rows * 100).dp), gap = 10.dp) { i ->
            if (i < q.labels.size) {
                val at = session.placed.indexOf(i)
                L4Tile(q.labels[i] + if (at >= 0) ", placed ${at + 1}" else "", if (at >= 0) "${at + 1}" else q.labels[i], Modifier.fillMaxSize(),
                    on = at >= 0, size = 26) { session.tap(i); onInput() }
            }
        }
    }
}

@Composable
fun ShortRouteScreen(session: ShortRouteSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Shortest trip through every stop", controls = { PuzzleHint("Tap the last stop again to take it back.") }) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val side = maxWidth
            Canvas(Modifier.fillMaxSize()) {
                fun pt(p: Pair<Float, Float>) = Offset(p.first * size.width, p.second * size.height)
                var at = pt(q.start)
                for (i in session.route) { val p = pt(q.stops[i]); drawLine(Palette.Accent, at, p, size.width * 0.012f, StrokeCap.Round); at = p }
                drawRect(Palette.Gold, pt(q.start) - Offset(size.width * 0.03f, size.width * 0.03f), Size(size.width * 0.06f, size.width * 0.06f))
            }
            val dot: Dp = 44.dp
            q.stops.forEachIndexed { i, p ->
                val at = session.route.indexOf(i)
                PressTile("Stop ${i + 1}" + if (at >= 0) ", visited ${at + 1}" else "", { session.tap(i); onInput() },
                    Modifier.offset(side * p.first - dot / 2, side * p.second - dot / 2).size(dot),
                    face = if (at >= 0) Palette.Primary else Palette.Surface3, shape = RoundedCornerShape(50)) {
                    if (at >= 0) Text("${at + 1}", fontWeight = FontWeight.Black, color = Palette.Text)
                }
            }
        }
    }
}

@Composable
fun DoubleBackScreen(session: DoubleBackSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    QuizLayout(session, elapsedMs, onInput, hint = if (q.scored) "Same as ${q.n} back?" else "Remember this", columns = 2) {
        Canvas(Modifier.size(220.dp).clearAndSetSemantics { contentDescription = "Square ${q.place + 1} lit with letter ${q.letter}" }) {
            val step = size.width / 3
            for (c in 0 until 9) {
                drawRect(if (c == q.place) Palette.Primary else Palette.Surface2, Offset((c % 3) * step + 3f, (c / 3) * step + 3f), Size(step - 6f, step - 6f))
            }
        }
        Text("${q.letter}", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 44.sp, color = Palette.Text,
            modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Answer buttons for study-then-answer tasks, hidden while [studying]. */
@Composable
private fun L4Answers(session: QuizSession<*>, elapsedMs: Long, onInput: () -> Unit, labels: List<String>, studying: Boolean) {
    val pick = rememberQuizPick(session, elapsedMs, onInput)
    Column(Modifier.fillMaxWidth().height((((labels.size + 1) / 2) * 72).dp)) {
        if (!studying) labels.indices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { i -> ChunkyButton(labels[i], { pick.choose(i) }, Modifier.weight(1f), height = 60.dp, fontSize = 18.sp) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun RoomRecallScreen(session: RoomRecallSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    L4Frame(session, if (studying) "Remember where things are" else "Where was it?",
        controls = { L4Answers(session, elapsedMs, onInput, q.rooms, studying) }) {
        if (studying) {
            q.rooms.forEachIndexed { r, room ->
                val things = q.placements.filter { it.second == r }.joinToString { it.first }
                Text("$room: ${things.ifEmpty { "nothing" }}", fontSize = 19.sp, color = l4Colors[r % l4Colors.size], fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp))
            }
        } else {
            Text(q.asked, fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 44.sp, color = Palette.Text)
        }
    }
}

@Composable
fun OrderUpScreen(session: OrderUpSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    L4Frame(session, if (studying) "Take the orders" else "Serve customer ${q.customer + 1}", controls = {
        if (!studying) {
            Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                q.menu.forEach { item ->
                    val on = item in session.plate
                    PressTile("Menu item $item${if (on) ", on the plate" else ""}", { session.toggle(item); onInput() }, Modifier.weight(1f).fillMaxHeight(),
                        face = if (on) Palette.Primary else Palette.Surface3, edge = if (on) Palette.Text else Palette.Outline, shape = RoundedCornerShape(12.dp)) {
                        Canvas(Modifier.fillMaxSize().padding(10.dp)) { drawIcon(item, center, size.minDimension * 0.45f) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            ChunkyButton("Serve", { session.serve(); onInput() }, Modifier.fillMaxWidth(), height = 56.dp)
        }
    }) {
        if (studying) {
            q.orders.forEachIndexed { c, order ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp).semantics { contentDescription = "Customer ${c + 1} orders items ${order.joinToString()}" }) {
                    Text("${c + 1}", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 28.sp, color = Palette.Xp, modifier = Modifier.width(40.dp))
                    order.forEach { item -> Canvas(Modifier.size(52.dp)) { drawIcon(item, center, size.minDimension * 0.42f) } }
                }
            }
        } else {
            Text("Customer ${q.customer + 1}", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 36.sp, color = Palette.Text)
            Row(Modifier.padding(top = 12.dp)) { session.plate.forEach { item -> Canvas(Modifier.size(44.dp)) { drawIcon(item, center, size.minDimension * 0.42f) } } }
        }
    }
}

@Composable
fun RebuildScreen(session: RebuildSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val studying = elapsedMs < q.studyEndMs
    L4Frame(session, if (studying) "Remember the pattern" else "Paint it back", controls = {
        if (!studying) {
            Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 1..q.colors) {
                    PressTile("Colour $c${if (session.brush == c) ", picked" else ""}", { session.pickBrush(c); onInput() }, Modifier.weight(1f).fillMaxHeight(),
                        face = l4Colors[c - 1], edge = if (session.brush == c) Palette.Text else Palette.Outline, shape = RoundedCornerShape(12.dp)) {}
                }
                SoftButton("Check", { session.check(); onInput() }, Modifier.weight(1.4f))
            }
        }
    }) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            TileGrid(q.side, q.side, Modifier.fillMaxSize(), gap = 5.dp) { cell ->
                val c = if (studying) q.pattern[cell] else session.board[cell]
                PressTile("Row ${cell / q.side + 1}, column ${cell % q.side + 1}" + if (c > 0) ", colour $c" else "",
                    { if (!studying) { session.paint(cell); onInput() } }, Modifier.fillMaxSize(),
                    face = if (c > 0) l4Colors[c - 1] else Palette.Surface2, shape = RoundedCornerShape(8.dp)) {}
            }
        }
    }
}

@Composable
fun BalloonBankScreen(session: BalloonBankSession, elapsedMs: Long, onInput: () -> Unit) {
    val feedback = LocalGameFeedback.current
    val colors = listOf(Palette.Correct, Palette.Gold, Palette.Wrong)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        QuizScoreRow(session.balloons - session.popped, session.popped, "Banked ${session.banked}", Palette.Xp)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            if (session.lastPopped) Text("Pop!", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 56.sp, color = Palette.Wrong)
            else Canvas(Modifier.fillMaxSize().clearAndSetSemantics {
                contentDescription = listOf("Calm", "Lively", "Wild")[session.color] + " balloon worth ${session.value}"
            }) {
                val r = size.minDimension * (0.12f + 0.025f * session.pumps).coerceAtMost(0.45f)
                val c = Offset(size.width / 2, size.height * 0.5f)
                drawLine(Palette.TextDim, c + Offset(0f, r), c + Offset(0f, r + size.height * 0.2f), 3f)
                drawOval(colors[session.color], c - Offset(r * 0.88f, r), Size(r * 1.76f, r * 2f))
                drawCircle(Color.White.copy(alpha = 0.35f), r * 0.2f, c + Offset(-r * 0.35f, -r * 0.45f))
            }
        }
        Text("Worth ${session.value}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChunkyButton("Pump", { if (!session.pump()) feedback.wrong(); onInput() }, Modifier.weight(1f), height = 64.dp)
            ChunkyButton("Bank", { if (session.bank()) feedback.correct(); onInput() }, Modifier.weight(1f), height = 64.dp, face = Palette.Correct, edge = Palette.CorrectEdge)
        }
    }
}

@Composable
fun PegPlanScreen(session: PegPlanSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Moves ${session.moves} · best ${q.par}", controls = { L4Buttons("Start over" to { session.restart(); onInput() }) }) {
        Text("Goal", fontSize = 15.sp, color = Palette.TextDim)
        PegRow(q.goal, Modifier.fillMaxWidth().height(90.dp), picked = -1, onTap = null)
        Spacer(Modifier.height(16.dp))
        PegRow(session.pegs, Modifier.fillMaxWidth().weight(1f), picked = session.picked) { p -> session.tapPeg(p); onInput() }
    }
}

@Composable
private fun PegRow(pegs: List<List<Int>>, modifier: Modifier, picked: Int, onTap: ((Int) -> Unit)?) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        pegs.forEachIndexed { p, balls ->
            val label = "Peg ${p + 1}, room for ${PegPlanSession.CAPACITY[p]}, " + if (balls.isEmpty()) "empty" else "balls " + balls.joinToString { listOf("red", "yellow", "green")[it] }
            val draw: @Composable () -> Unit = {
                Canvas(Modifier.fillMaxSize()) {
                    val x = size.width / 2
                    val r = minOf(size.width * 0.3f, size.height / 7f)
                    drawLine(Palette.TextDim, Offset(x, size.height), Offset(x, size.height - r * 2.2f * PegPlanSession.CAPACITY[p] - r * 0.5f), r * 0.25f, StrokeCap.Round)
                    balls.forEachIndexed { k, b ->
                        val lift = if (p == picked && k == balls.size - 1) r * 0.8f else 0f
                        drawCircle(listOf(Palette.Wrong, Palette.Gold, Palette.Correct)[b], r, Offset(x, size.height - r * (1.1f + 2.2f * k) - lift))
                    }
                }
            }
            if (onTap == null) Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Goal: $label" }) { draw() }
            else PressTile(label, { onTap(p) }, Modifier.weight(1f).fillMaxHeight(), edge = if (p == picked) Palette.Text else Palette.Outline) { draw() }
        }
    }
}

private fun sayStatement(s: TruthStatement, names: List<String>): String = when (s.kind) {
    0 -> "${names[s.a]} is honest."
    1 -> "${names[s.a]} is a liar."
    2 -> "${names[s.a]} and ${names[s.b]} are the same kind."
    else -> "${names[s.a]} and ${names[s.b]} are different kinds."
}

@Composable
fun TruthTellersScreen(session: TruthTellersSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Who is honest?", controls = {
        Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            q.names.forEachIndexed { i, n ->
                val honest = session.marks.getOrElse(i) { true }
                L4Tile("$n: ${if (honest) "honest" else "liar"}", "$n\n${if (honest) "Honest" else "Liar"}", Modifier.weight(1f).fillMaxHeight(),
                    on = honest, size = 14) { session.toggle(i); onInput() }
            }
        }
        Spacer(Modifier.height(10.dp))
        ChunkyButton("Check", { session.check(); onInput() }, Modifier.fillMaxWidth(), height = 56.dp)
    }) {
        q.statements.forEach { s ->
            Text("${q.names[s.speaker]}: \"${sayStatement(s, q.names)}\"", fontSize = 18.sp, color = Palette.Text, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        }
    }
}

@Composable
fun WhoHasWhatScreen(session: WhoHasWhatSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    L4Frame(session, "Match friends, pets and colours", controls = {
        for (f in 0..2) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(WhoHasWhatSession.FRIENDS[f], fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.Text, modifier = Modifier.width(56.dp))
                val pet = session.petPick[f].let { if (it < 0) "Pet?" else WhoHasWhatSession.PETS[it] }
                val col = session.colorPick[f].let { if (it < 0) "Colour?" else WhoHasWhatSession.COLORS[it] }
                L4Tile("${WhoHasWhatSession.FRIENDS[f]}'s pet: $pet", pet, Modifier.weight(1f).fillMaxHeight(), size = 16) { session.cyclePet(f); onInput() }
                L4Tile("${WhoHasWhatSession.FRIENDS[f]}'s colour: $col", col, Modifier.weight(1f).fillMaxHeight(), size = 16) { session.cycleColor(f); onInput() }
            }
        }
        Spacer(Modifier.height(8.dp))
        ChunkyButton("Check", { session.check(); onInput() }, Modifier.fillMaxWidth(), height = 52.dp)
    }) {
        q.clues.forEach { Text("• $it", fontSize = 16.sp, color = Palette.Text, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) }
    }
}

@Composable
fun LogicGatesScreen(session: LogicGatesSession, elapsedMs: Long, onInput: () -> Unit) {
    val q = session.current
    val measurer = rememberTextMeasurer()
    val lit = session.lit
    val switches = session.switches.toList()
    L4Frame(session, if (lit) "Lit!" else "Light the bulb", controls = {
        Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until q.inputs) {
                val on = switches.getOrElse(i) { false }
                L4Tile("Switch ${'A' + i}, ${if (on) "on" else "off"}", "${'A' + i} ${if (on) "1" else "0"}", Modifier.weight(1f).fillMaxHeight(), on = on, size = 18) { session.flip(i); onInput() }
            }
        }
        Spacer(Modifier.height(8.dp))
        L4Buttons("New circuit" to { session.skip(); onInput() })
    }) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.2f).clearAndSetSemantics { contentDescription = "Circuit with ${q.gates.count { it.kind != Gate.INPUT }} gates. Bulb is ${if (lit) "lit" else "dark"}" }) {
            // Leaves in order down the left, each gate to the right of its deepest child.
            val pos = HashMap<Int, Offset>()
            var leaf = 0
            val leaves = q.gates.count { it.kind == Gate.INPUT }
            fun depth(i: Int): Int = if (q.gates[i].kind == Gate.INPUT) 0 else 1 + q.gates[i].children.maxOf { depth(it) }
            val maxDepth = depth(q.gates.size - 1)
            fun place(i: Int): Offset {
                pos[i]?.let { return it }
                val g = q.gates[i]
                val p = if (g.kind == Gate.INPUT) Offset(size.width * 0.08f, size.height * (leaf++ + 0.5f) / leaves)
                else { val kids = g.children.map { place(it) }; Offset(size.width * (0.08f + 0.74f * depth(i) / maxDepth), kids.map { it.y }.average().toFloat()) }
                pos[i] = p
                return p
            }
            val root = place(q.gates.size - 1)
            for ((i, g) in q.gates.withIndex()) for (k in g.children) {
                val on = LogicGatesSession.value(q.gates, k, switches)
                drawLine(if (on) Palette.Gold else Palette.TextFaint, pos[k]!!, pos[i]!!, 5f)
            }
            drawLine(if (lit) Palette.Gold else Palette.TextFaint, root, Offset(size.width * 0.92f, root.y), 5f)
            drawCircle(if (lit) Palette.Gold else Palette.Surface3, size.width * 0.05f, Offset(size.width * 0.92f, root.y))
            for ((i, g) in q.gates.withIndex()) {
                val p = pos[i]!!
                val on = LogicGatesSession.value(q.gates, i, switches)
                val label = when (g.kind) { Gate.INPUT -> "${'A' + g.input}"; Gate.AND -> "AND"; Gate.OR -> "OR"; else -> "NOT" }
                val w = size.width * 0.13f
                val h = size.width * 0.07f
                drawRoundRect(if (on) Palette.Gold.copy(alpha = 0.35f) else Palette.Surface2, p - Offset(w / 2, h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 3))
                val text = measurer.measure(label, TextStyle(color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                drawText(text, topLeft = p - Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }
    }
}
