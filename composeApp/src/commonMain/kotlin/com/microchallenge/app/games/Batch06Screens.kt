package com.microchallenge.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.core.challenges.games.CampSiteSession
import com.microchallenge.core.challenges.games.FairSplitSession
import com.microchallenge.core.challenges.games.FenceLoopSession
import com.microchallenge.core.challenges.games.IceSlideSession
import com.microchallenge.core.challenges.games.KnightTrailSession
import com.microchallenge.core.challenges.games.LampLightSession
import com.microchallenge.core.challenges.games.PegHopSession
import com.microchallenge.core.challenges.games.SeaIslesSession
import com.microchallenge.core.challenges.games.ShadeOutSession
import com.microchallenge.core.challenges.games.ShapeFitSession
import kotlin.math.abs

/** Team and piece colours for the batch 06 puzzles (all bright enough on the dark board). */
private val b6Colors = listOf(Palette.Primary, Palette.Accent, Palette.Gold, Palette.Correct, Palette.Xp, Palette.Streak)

private fun b6Where(cell: Int, n: Int) = "Row ${cell / n + 1}, column ${cell % n + 1}"

@Composable
private fun B6Number(value: Int, color: Color, big: Boolean = true) {
    Text("$value", fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = if (big) 22.sp else 16.sp, color = color)
}

/**
 * A square board of tappable tiles. Inline, and the cell drawing is keyed to [version] (a
 * number that changes with every move or pick): sessions are plain objects, so without it
 * Compose could reuse old cell drawings.
 */
@Composable
private inline fun B6Board(
    n: Int,
    version: Int,
    label: (Int) -> String,
    face: (Int) -> Color,
    edge: (Int) -> Color = { Palette.Outline },
    gap: Int = 4,
    crossinline onTap: (Int) -> Unit,
    crossinline content: @Composable BoxScope.(Int) -> Unit,
) {
    TileGrid(n, n, Modifier.fillMaxSize(), gap = gap.dp) { cell ->
        PressTile(label(cell), { onTap(cell) }, Modifier.fillMaxSize(), face = face(cell), edge = edge(cell), shape = RoundedCornerShape(8.dp)) {
            if (version >= 0) content(cell)
        }
    }
}

/** Changes with every move, hint and pick, for [B6Board] and canvases. */
private fun b6Version(moves: Int, hints: Int, extra: Int = 0) = moves * 1000 + hints * 10 + extra + 1

@Composable
fun LampLightScreen(session: LampLightSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    val dark = (0 until n * n).count { !session.isWall(it) && !session.isLit(it) }
    PuzzleLayout(session, status = if (dark == 0) "All lit: check the rules" else "$dark squares still dark",
        controls = { PuzzleHint("Tap a white square for a lamp. Wall numbers count the lamps beside them.") }) {
        B6Board(
            n, version,
            label = { c ->
                when {
                    session.isWall(c) -> "${b6Where(c, n)}, wall" + if (session.numberAt(c) >= 0) " needing ${session.numberAt(c)} lamps" else ""
                    session.isMarked(c) -> "${b6Where(c, n)}, lamp" + if (session.clashes(c)) ", shines on another lamp" else ""
                    else -> "${b6Where(c, n)}, ${if (session.isLit(c)) "lit" else "dark"}"
                }
            },
            face = { c -> if (session.isWall(c)) Palette.Night else if (session.isLit(c)) Palette.Gold.copy(alpha = 0.25f) else Palette.Surface2 },
            edge = { c -> if (session.clashes(c) || session.wallOver(c)) Palette.Wrong else Palette.Outline },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { c ->
            if (session.isWall(c) && session.numberAt(c) >= 0) B6Number(session.numberAt(c), if (session.wallOver(c)) Palette.Wrong else Palette.Text)
            if (session.isMarked(c)) {
                Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                    val r = size.minDimension / 2
                    drawCircle(Palette.Gold.copy(alpha = 0.35f), r)
                    drawCircle(if (session.clashes(c)) Palette.Wrong else Palette.Gold, r * 0.6f)
                }
            }
        }
    }
}

@Composable
fun CampSiteScreen(session: CampSiteSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    PuzzleLayout(session, status = "One tent beside each tree", boardAspect = (n + 1f) / (n + 1f),
        controls = { PuzzleHint("Tap a square to pitch a tent. Tents never touch, even at corners. Edge numbers count tents in that row or column.") }) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().weight(n.toFloat())) {
                Box(Modifier.weight(n.toFloat()).fillMaxHeight()) {
                    B6Board(
                        n, version,
                        label = { c ->
                            when {
                                session.isTree(c) -> "${b6Where(c, n)}, tree"
                                session.isMarked(c) -> "${b6Where(c, n)}, tent" + if (session.crowded(c)) ", touching another tent" else ""
                                else -> "${b6Where(c, n)}, grass"
                            }
                        },
                        face = { c -> if (session.isTree(c)) Palette.Surface1 else Palette.Surface2 },
                        edge = { c -> if (session.crowded(c)) Palette.Wrong else Palette.Outline },
                        onTap = { c -> if (session.tap(c)) onInput() },
                    ) { c ->
                        if (session.isTree(c) || session.isMarked(c)) {
                            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                                val r = size.minDimension / 2
                                if (session.isTree(c)) {
                                    drawIcon(GameArt.ICON_LEAF, center, r * 0.9f, Palette.Correct)
                                } else {
                                    val p = Path().apply { moveTo(center.x, center.y - r * 0.8f); lineTo(center.x + r * 0.9f, center.y + r * 0.7f); lineTo(center.x - r * 0.9f, center.y + r * 0.7f); close() }
                                    drawPath(p, if (session.crowded(c)) Palette.Wrong else Palette.Accent)
                                }
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    for (r in 0 until n) B6Count(session.rowCounts[r], session.tentsInRow(r), "Row ${r + 1}", Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (c in 0 until n) B6Count(session.columnCounts[c], session.tentsInColumn(c), "Column ${c + 1}", Modifier.weight(1f))
                Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun B6Count(want: Int, have: Int, where: String, modifier: Modifier) {
    Box(modifier.fillMaxSize().semantics { contentDescription = "$where: $want tents, $have placed" }, contentAlignment = Alignment.Center) {
        B6Number(want, when { have == want -> Palette.TextFaint; have > want -> Palette.Wrong; else -> Palette.Xp }, big = false)
    }
}

@Composable
fun FenceLoopScreen(session: FenceLoopSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    val stamp = session.moves * 1000 + session.hintsUsed
    PuzzleLayout(session, status = "Mark the squares inside the fence",
        controls = { PuzzleHint("Numbers count fence sides around their square. One field, no holes.") }) {
        B6Board(
            n, version, gap = 0,
            label = { c -> "${b6Where(c, n)}, ${if (session.isMarked(c)) "inside" else "outside"}" + if (session.clueAt(c) >= 0) ", ${session.clueAt(c)} fence sides" else "" },
            face = { c -> if (session.isMarked(c)) Palette.Correct.copy(alpha = 0.3f) else Palette.Surface2 },
            edge = { Palette.Surface1 },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { c ->
            val clue = session.clueAt(c)
            if (clue >= 0) {
                val have = session.fenceAround(c)
                B6Number(clue, when { have == clue -> Palette.TextDim; have > clue -> Palette.Wrong; else -> Palette.Text })
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (stamp < 0) return@Canvas
            val step = size.minDimension / n
            val w = step * 0.09f
            for (c in 0 until n * n) {
                val x = (c % n) * step
                val y = (c / n) * step
                if (session.fenceOn(c, 0)) drawLine(Palette.Accent, Offset(x, y), Offset(x + step, y), w, StrokeCap.Round)
                if (session.fenceOn(c, 3)) drawLine(Palette.Accent, Offset(x, y), Offset(x, y + step), w, StrokeCap.Round)
                if (c / n == n - 1 && session.isMarked(c)) drawLine(Palette.Accent, Offset(x, y + step), Offset(x + step, y + step), w, StrokeCap.Round)
                if (c % n == n - 1 && session.isMarked(c)) drawLine(Palette.Accent, Offset(x + step, y), Offset(x + step, y + step), w, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun KnightTrailScreen(session: KnightTrailSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    val trail = session.trail
    val targets = session.targets().toSet()
    PuzzleLayout(session, status = if (targets.isEmpty() && !session.solved) "No hops left: tap the knight to step back" else "${trail.size} of ${session.openCount} squares",
        controls = { PuzzleHint("Hop two squares one way and one across. Tap the knight to step back.") }) {
        B6Board(
            n, version,
            label = { c ->
                when {
                    !session.isOpen(c) -> "${b6Where(c, n)}, closed"
                    c == trail.last() -> "${b6Where(c, n)}, knight, step ${trail.size}"
                    c in trail -> "${b6Where(c, n)}, visited, step ${trail.indexOf(c) + 1}"
                    c in targets -> "${b6Where(c, n)}, can hop here"
                    else -> "${b6Where(c, n)}, open"
                }
            },
            face = { c ->
                when {
                    !session.isOpen(c) -> Palette.Night
                    c == trail.last() -> Palette.Primary
                    c in trail -> Palette.Primary.copy(alpha = 0.3f)
                    else -> Palette.Surface2
                }
            },
            edge = { c -> if (c in targets) Palette.Accent else if (session.isOpen(c)) Palette.Outline else Palette.Night },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { c ->
            val step = trail.indexOf(c)
            if (step >= 0) B6Number(step + 1, Palette.Text, big = n < 7)
        }
    }
}

@Composable
fun PegHopScreen(session: PegHopSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, session.picked + 1)
    val n = session.size
    val landing = if (session.picked >= 0) session.jumpsFrom(session.picked).map { it.to }.toSet() else emptySet()
    PuzzleLayout(session, status = if (session.stuck) "No jumps left: undo" else "${session.pegCount} pegs left",
        controls = {
            Row(Modifier.fillMaxWidth().height(52.dp)) {
                com.microchallenge.app.ui.design.SoftButton("Undo jump", { if (session.undo()) onInput() }, Modifier.fillMaxWidth())
            }
        }) {
        B6Board(
            n, version,
            label = { c -> "${b6Where(c, n)}, " + when { c == session.picked -> "peg, picked"; session.hasPeg(c) -> "peg"; c in landing -> "empty, jump here"; else -> "empty" } },
            face = { Palette.Surface1 },
            edge = { c -> if (c in landing) Palette.Accent else Palette.Outline },
            onTap = { c -> session.tap(c); onInput() },
        ) { c ->
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val r = size.minDimension / 2
                if (session.hasPeg(c)) {
                    drawCircle(if (c == session.picked) Palette.Primary else Palette.Gold, r * 0.8f)
                    drawCircle(Color.White.copy(alpha = 0.35f), r * 0.25f, center + Offset(-r * 0.25f, -r * 0.25f))
                } else {
                    drawCircle(Palette.Night, r * 0.4f)
                }
            }
        }
    }
}

@Composable
fun ShapeFitScreen(session: ShapeFitSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, session.picked + 1)
    val n = session.size
    val left = session.pieces.count { it.at < 0 }
    PuzzleLayout(session, status = if (session.picked >= 0) "Tap where the dotted square goes" else "$left pieces left in the tray",
        controls = {
            Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                session.pieces.forEachIndexed { i, p ->
                    if (p.at < 0) {
                        // Read the shape here so a turn makes a new drawing (pieces are plain objects).
                        val shape = p.shape
                        PressTile("Piece ${i + 1}, ${shape.size} squares${if (session.picked == i) ", picked" else ""}",
                            { session.pick(i); onInput() }, Modifier.weight(1f).fillMaxHeight(),
                            face = if (session.picked == i) Palette.Surface3 else Palette.Surface2,
                            edge = if (session.picked == i) Palette.Text else Palette.Outline, shape = RoundedCornerShape(10.dp)) {
                            B6Shape(shape, b6Colors[i % b6Colors.size])
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(48.dp).padding(top = 6.dp)) {
                com.microchallenge.app.ui.design.SoftButton("Turn piece", { if (session.turnPicked()) onInput() }, Modifier.fillMaxWidth(), enabled = session.picked >= 0)
            }
        }) {
        B6Board(
            n, version, gap = 2,
            label = { c -> if (!session.inFrame(c)) "${b6Where(c, n)}, outside the frame" else session.pieceAt(c).let { "${b6Where(c, n)}, " + if (it >= 0) "piece ${it + 1}" else "empty" } },
            face = { c -> if (!session.inFrame(c)) Color.Transparent else session.pieceAt(c).let { if (it >= 0) b6Colors[it % b6Colors.size] else Palette.Surface2 } },
            edge = { c -> if (session.inFrame(c)) Palette.Outline else Color.Transparent },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { }
    }
}

/** A small drawing of a piece; its first square (the one you tap to place it) has a dot. */
@Composable
private fun B6Shape(shape: List<Pair<Int, Int>>, color: Color) {
    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
        val rows = shape.maxOf { it.first } + 1
        val cols = shape.maxOf { it.second } + 1
        val step = minOf(size.width / cols, size.height / rows)
        val ox = (size.width - step * cols) / 2
        val oy = (size.height - step * rows) / 2
        shape.forEachIndexed { k, (r, c) ->
            drawRect(color, Offset(ox + c * step + 1f, oy + r * step + 1f), Size(step - 2f, step - 2f))
            if (k == 0) drawCircle(Palette.Night, step * 0.18f, Offset(ox + (c + 0.5f) * step, oy + (r + 0.5f) * step))
        }
    }
}

@Composable
fun SeaIslesScreen(session: SeaIslesSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    PuzzleLayout(session, status = "Shade the sea around the islands",
        controls = { PuzzleHint("Each island holds one number, its size. Sea joins up, with no 2x2 block of sea.") }) {
        B6Board(
            n, version,
            label = { c -> "${b6Where(c, n)}, " + when { session.numberAt(c) > 0 -> "island of ${session.numberAt(c)}"; session.isMarked(c) -> "sea"; else -> "land" } },
            face = { c -> if (session.isMarked(c)) Palette.Primary.copy(alpha = 0.7f) else Palette.Surface2 },
            edge = { c -> if (session.inPool(c)) Palette.Wrong else Palette.Outline },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { c -> if (session.numberAt(c) > 0) B6Number(session.numberAt(c), Palette.Text) }
    }
}

@Composable
fun ShadeOutScreen(session: ShadeOutSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    PuzzleLayout(session, status = "Shade repeats out of each row and column",
        controls = { PuzzleHint("Shaded squares never touch side by side, and the rest stay joined.") }) {
        B6Board(
            n, version,
            label = { c -> "${b6Where(c, n)}, ${session.valueAt(c)}" + when { session.isMarked(c) -> ", shaded"; session.repeats(c) -> ", repeats"; else -> "" } },
            face = { c -> if (session.isMarked(c)) Palette.Night else Palette.Surface2 },
            edge = { c -> if (session.touching(c)) Palette.Wrong else Palette.Outline },
            onTap = { c -> if (session.tap(c)) onInput() },
        ) { c ->
            B6Number(session.valueAt(c), when { session.isMarked(c) -> Palette.TextFaint; session.repeats(c) -> Palette.Wrong; else -> Palette.Text }, big = n < 7)
        }
    }
}

@Composable
fun IceSlideScreen(session: IceSlideSession, elapsedMs: Long, onInput: () -> Unit) {
    val n = session.size
    var drag by remember(session) { mutableStateOf(Offset.Zero) }
    val input by rememberUpdatedState(onInput)
    val stamp = session.moves * 1000 + session.hintsUsed
    fun go(d: Int) { if (session.slide(d)) input() }
    PuzzleLayout(session, status = "Stop the puck on the goal",
        controls = {
            Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Left" to 3, "Up" to 0, "Down" to 2, "Right" to 1).forEach { (name, d) ->
                    PressTile("Slide $name", { go(d) }, Modifier.weight(1f).fillMaxHeight(), face = Palette.Surface3, shape = RoundedCornerShape(12.dp)) {
                        Text(name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Palette.Text)
                    }
                }
            }
        }) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Ice board: puck at ${b6Where(session.position, n)}, goal at ${b6Where(session.goal, n)}. Swipe or use the buttons." }
                .pointerInput(session) {
                    detectDragGestures(
                        onDragStart = { drag = Offset.Zero },
                        onDrag = { change, amount -> drag += amount; change.consume() },
                        onDragEnd = {
                            if (abs(drag.x) > 24f || abs(drag.y) > 24f) {
                                go(if (abs(drag.x) > abs(drag.y)) (if (drag.x > 0) 1 else 3) else (if (drag.y > 0) 2 else 0))
                            }
                        },
                    )
                },
        ) {
            if (stamp < 0) return@Canvas
            val step = size.minDimension / n
            for (c in 0 until n * n) {
                val o = Offset((c % n) * step, (c / n) * step)
                drawRect(if ((c / n + c % n) % 2 == 0) Palette.Surface2 else Palette.Surface3, o, Size(step, step))
                if (session.isRock(c)) drawCircle(Palette.TextFaint, step * 0.38f, o + Offset(step / 2, step / 2))
            }
            val g = Offset((session.goal % n + 0.5f) * step, (session.goal / n + 0.5f) * step)
            drawCircle(Palette.Correct, step * 0.36f, g, style = Stroke(step * 0.08f))
            drawCircle(Palette.Correct, step * 0.12f, g)
            val path = session.lastPath
            for (k in 1 until path.size) {
                val a = Offset((path[k - 1] % n + 0.5f) * step, (path[k - 1] / n + 0.5f) * step)
                val b = Offset((path[k] % n + 0.5f) * step, (path[k] / n + 0.5f) * step)
                drawLine(Palette.Accent.copy(alpha = 0.35f), a, b, step * 0.18f, StrokeCap.Round)
            }
            val p = Offset((session.position % n + 0.5f) * step, (session.position / n + 0.5f) * step)
            drawCircle(Palette.Accent, step * 0.32f, p)
            drawCircle(Color.White.copy(alpha = 0.4f), step * 0.1f, p + Offset(-step * 0.1f, -step * 0.1f))
        }
    }
}

@Composable
fun FairSplitScreen(session: FairSplitSession, elapsedMs: Long, onInput: () -> Unit) {
    val version = b6Version(session.moves, session.hintsUsed, 0)
    val n = session.size
    PuzzleLayout(session, status = "Every team adds up to ${session.target}",
        controls = {
            Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (t in 0 until session.teams) {
                    val sum = session.teamSum(t)
                    val on = session.brush == t
                    PressTile("Team ${t + 1} brush, total $sum of ${session.target}${if (on) ", picked" else ""}",
                        { session.pickBrush(t); onInput() }, Modifier.weight(1f).fillMaxHeight(),
                        face = b6Colors[t].copy(alpha = if (on) 0.85f else 0.35f), edge = if (on) Palette.Text else Palette.Outline,
                        shape = RoundedCornerShape(12.dp)) {
                        B6Number(sum, if (sum > session.target) Palette.Wrong else Palette.Text, big = false)
                    }
                }
            }
        }) {
        B6Board(
            n, version,
            label = { c -> "${b6Where(c, n)}, ${session.valueAt(c)}, " + session.teamAt(c).let { if (it < 0) "no team" else "team ${it + 1}" } + if (session.isAnchor(c)) ", fixed" else "" },
            face = { c -> session.teamAt(c).let { if (it < 0) Palette.Surface2 else b6Colors[it].copy(alpha = 0.55f) } },
            edge = { c -> if (session.isAnchor(c)) Palette.Text else Palette.Outline },
            onTap = { c -> if (session.paintCell(c)) onInput() },
        ) { c -> B6Number(session.valueAt(c), Palette.Text) }
    }
}
