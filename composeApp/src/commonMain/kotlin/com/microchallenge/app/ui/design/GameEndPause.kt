package com.microchallenge.app.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.core.model.ChallengeType
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/** How long the game-end pause holds before the results show. */
const val GAME_END_PAUSE_MS = 1_600

/**
 * Short upbeat lines shown between the end of a game and its results. [next] never repeats
 * the line shown last time, and works through the whole list before any line comes back.
 */
object Encouragement {
    val lines = listOf(
        "Nice work!",
        "Brain warmed up!",
        "Sharp thinking!",
        "Look at you go!",
        "Every round counts.",
        "That's how you train.",
        "Your brain thanks you.",
        "Keep that spark going!",
        "Quick mind, nice moves!",
        "One more rep done!",
        "Focus mode: on.",
        "You showed up. That's a win.",
        "Getting sharper every round.",
        "Neurons firing!",
        "Smooth moves!",
        "Big brain energy!",
        "Practice makes progress.",
        "Well played!",
        "That took focus. Nice!",
        "You're on a roll!",
        "Ten seconds well spent.",
        "Mind like a spring!",
        "Stronger than last time.",
        "Keep climbing!",
    )

    private val bag = ArrayDeque<String>()
    private var last: String? = null

    fun next(random: Random = Random.Default): String {
        if (bag.isEmpty()) {
            val fresh = lines.shuffled(random).toMutableList()
            // A new shuffle can start with the line just shown; move it so it never repeats back to back.
            if (fresh.size > 1 && fresh.first() == last) fresh.add(fresh.removeAt(0))
            bag.addAll(fresh)
        }
        return bag.removeFirst().also { last = it }
    }

    /** Starts a fresh round; for tests. */
    internal fun restart() {
        bag.clear()
        last = null
    }
}

/**
 * Plays between the end of a game and its results. It eats every touch while it shows, so taps
 * still landing from the game can't press a results button by accident. Calls [onDone] after
 * [GAME_END_PAUSE_MS].
 */
@Composable
fun GameEndPause(type: ChallengeType, message: String, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val style = type.skill.style()
    val reduce = LocalReduceMotion.current
    val done by rememberUpdatedState(onDone)
    val pop = remember { Animatable(if (reduce) 1f else 0.6f) }
    val fade = remember { Animatable(if (reduce) 1f else 0f) }
    val ring = remember { Animatable(0f) }
    val bar = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            launch { bar.animateTo(1f, tween(GAME_END_PAUSE_MS, easing = LinearEasing)) }
            if (!reduce) {
                launch { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
                launch { fade.animateTo(1f, tween(220)) }
                launch { ring.animateTo(1f, tween(900)) }
            }
        }
        done()
    }

    Box(
        modifier.fillMaxSize().pointerInput(Unit) {
            // Swallow every pointer event, so nothing under or after this can react to it.
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(170.dp)) {
                Canvas(Modifier.size(170.dp)) {
                    val r = size.minDimension / 2f * (0.55f + 0.45f * ring.value)
                    drawCircle(style.start.copy(alpha = (1f - ring.value) * 0.7f), r, style = Stroke(6.dp.toPx()))
                }
                GameIcon(type, Modifier.scale(pop.value).floating(6.dp), size = 96.dp)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "ROUND COMPLETE", style = MaterialTheme.typography.labelMedium, color = style.start,
                fontWeight = FontWeight.Black, letterSpacing = 3.sp, modifier = Modifier.alpha(fade.value),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.displaySmall, color = Palette.Text, textAlign = TextAlign.Center,
                modifier = Modifier.scale(pop.value).alpha(fade.value).semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(26.dp))
            Canvas(Modifier.width(160.dp).height(6.dp)) {
                val cr = CornerRadius(size.height / 2, size.height / 2)
                drawRoundRect(Palette.Surface3, cornerRadius = cr)
                drawRoundRect(style.horizontal, size = Size(size.width * bar.value, size.height), cornerRadius = cr)
            }
        }
    }
}
