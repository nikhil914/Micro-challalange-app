package com.microchallenge.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.core.shell.Screen
import com.microchallenge.app.ui.design.AppFonts
import com.microchallenge.app.ui.design.ChunkyButton
import com.microchallenge.app.ui.design.ConfettiBurst
import com.microchallenge.app.ui.design.Encouragement
import com.microchallenge.app.ui.design.Flame
import com.microchallenge.app.ui.design.GameEndPause
import com.microchallenge.app.ui.design.GameIcon
import com.microchallenge.app.ui.design.GradientBar
import com.microchallenge.app.ui.design.LocalReduceMotion
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.app.ui.design.RankBadge
import com.microchallenge.app.ui.design.RoundIconButton
import com.microchallenge.app.ui.design.Shapes
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.app.ui.design.StarRow
import com.microchallenge.app.ui.design.StatTile
import com.microchallenge.app.platform.LocalReviewPrompt
import com.microchallenge.app.platform.LocalShareSheet
import com.microchallenge.app.platform.LocalSound
import com.microchallenge.app.platform.Sfx
import com.microchallenge.app.ui.design.starsFor
import com.microchallenge.app.ui.design.style
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.DailyStats
import com.microchallenge.core.engine.Progression
import kotlinx.coroutines.delay

/** Taps on the results are ignored for this long after they appear. */
private const val ARM_DELAY_MS = 400L

/** The store review card waits for the score count-up to finish. */
private const val REVIEW_DELAY_MS = 1_800L

private fun verdict(score: Int) = when {
    score >= 900 -> "UNREAL"
    score >= 700 -> "Clutch"
    score >= 450 -> "Solid run"
    score >= 200 -> "Warming up"
    else -> "Run it back"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    r: Screen.Result,
    onAgain: () -> Unit,
    onRetry: () -> Unit,
    onHome: () -> Unit,
    /** Spoiler-free Daily card; null for a normal play. */
    dailyShare: String? = null,
    /** Time shown on the daily reminder offer, when [Screen.Result.offerReminder] is set. */
    reminderMinutes: Int = DailyReminder.DEFAULT_MINUTES,
    /** The player accepted the reminder offer (the app then asks the OS for permission). */
    onReminderYes: () -> Unit = {},
    /** Daily stats, shown under a Daily's results. */
    dailyStats: DailyStats? = null,
) {
    val res = r.result
    val style = res.type.skill.style()
    val reduce = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val share = LocalShareSheet.current
    val review = LocalReviewPrompt.current
    val sound = LocalSound.current

    // A short pause with an upbeat line comes first, so fast taps from the game can't skip the results.
    var revealed by remember(r) { mutableStateOf(false) }
    // Buttons start working a moment after the results show, so a tap already on its way is ignored.
    var armed by remember(r) { mutableStateOf(false) }
    val message = remember(r) { Encouragement.next() }
    LaunchedEffect(r, revealed) { if (revealed) { delay(ARM_DELAY_MS); armed = true } }
    fun guarded(action: () -> Unit): () -> Unit = { if (armed) action() }

    if (!revealed) {
        GameEndPause(res.type, message, onDone = { revealed = true })
        return
    }

    // Score counts up with a haptic tick every 100 points, then lands.
    val count = remember(r) { Animatable(if (reduce) res.score.toFloat() else 0f) }
    LaunchedEffect(r) {
        var lastTick = 0
        count.animateTo(res.score.toFloat(), tween(if (reduce) 0 else 1000, easing = FastOutSlowInEasing)) {
            val hundreds = value.toInt() / 100
            if (hundreds > lastTick) { lastTick = hundreds; haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        sound.play(Sfx.Finish)
    }
    // After a good win (see ReviewGate), once the score has landed. No question of our own first.
    LaunchedEffect(r) { if (r.askReview) { delay(REVIEW_DELAY_MS); review.request() } }
    val celebrate = (r.isBest && r.previousBest > 0) || r.rankedUp || r.streakMilestone > 0 || r.badgesUnlocked.isNotEmpty()
    var showRankUp by remember(r) { mutableStateOf(false) }
    var reminderAnswered by remember(r) { mutableStateOf(false) }
    LaunchedEffect(r) { if (r.rankedUp) { delay(1_300); showRankUp = true } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton("✕", "Home", guarded(onHome))
                Spacer(Modifier.weight(1f))
                if (r.isDaily) {
                    Text(if (r.archiveDay == null) "DAILY DONE" else "PAST DAILY DONE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black,
                        color = Palette.Xp, modifier = Modifier.clip(Shapes.pill).background(Palette.Xp.copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIcon(res.type, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(res.type.title, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(14.dp))
                StarRow(starsFor(res.score), size = 44.dp)
                Text(
                    "${count.value.toInt()}",
                    style = TextStyle(
                        brush = Brush.verticalGradient(listOf(Color.White, lerp(style.start, Color.White, 0.3f))),
                        fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 96.sp, lineHeight = 100.sp,
                    ),
                    modifier = Modifier.semantics { contentDescription = "Score ${res.score} out of 1000" },
                )
                Text(verdict(res.score), style = MaterialTheme.typography.headlineSmall, color = style.start)
                if (res.detail.isNotBlank()) {
                    Text(res.detail, style = MaterialTheme.typography.bodyLarge, color = Palette.TextDim,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
                if (r.isBest && r.previousBest > 0) {
                    Spacer(Modifier.height(10.dp))
                    NewBestPill(res.score - r.previousBest)
                }
                Spacer(Modifier.height(18.dp))
                Panel(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        StatTile(if (r.isBest) "${res.score}" else "${r.previousBest}", "Best",
                            color = if (r.isBest) Palette.Xp else Palette.Text)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Flame(size = 24.dp)
                                Text(" ${r.streak}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black,
                                    color = Palette.Streak)
                            }
                            Text("STREAK", style = MaterialTheme.typography.labelSmall, color = Palette.TextFaint)
                        }
                        StatTile("${res.difficulty}", "Level")
                    }
                }
                Spacer(Modifier.height(12.dp))
                XpPanel(r)
                if (r.badgesUnlocked.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    BadgesEarned(r.badgesUnlocked)
                }
                if (r.missionsDone.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    MissionsDone(r.missionsDone, r.missionBonusXp)
                }
                if (r.streakMilestone > 0) {
                    Spacer(Modifier.height(12.dp))
                    StreakMilestone(r.streakMilestone, guarded {
                        share.shareText("I just hit a ${r.streakMilestone}-day streak in MicroMind!")
                    })
                }
                if (r.isDaily) {
                    Text(if (r.archiveDay == null) "Daily challenge complete. A new one unlocks at midnight."
                        else "Saved to your past dailies.",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                }
                if (dailyStats != null) {
                    Spacer(Modifier.height(12.dp))
                    DailyStatsPanel(dailyStats)
                }
                if (r.offerReminder && !reminderAnswered) {
                    Spacer(Modifier.height(12.dp))
                    ReminderOffer(
                        reminderMinutes,
                        onYes = guarded { reminderAnswered = true; onReminderYes() },
                        onNo = guarded { reminderAnswered = true },
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            ChunkyButton("Next game", guarded(onAgain), Modifier.fillMaxWidth(), height = 64.dp, fontSize = 22.sp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton("Retry", guarded(onRetry), Modifier.weight(1f))
                SoftButton("Share", guarded {
                    share.shareText(dailyShare ?: "I scored ${res.score} in ${res.type.title} on MicroMind. Can you beat it?")
                }, Modifier.weight(1f))
            }
        }
        if (celebrate) ConfettiBurst(r)
        AnimatedVisibility(showRankUp, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut()) {
            RankUpOverlay(r.rank.title) { showRankUp = false }
        }
    }
}

@Composable
private fun BadgesEarned(badges: List<String>) {
    Panel(Modifier.fillMaxWidth()) {
        Text(if (badges.size == 1) "BADGE EARNED" else "BADGES EARNED", style = MaterialTheme.typography.labelMedium,
            color = Palette.Xp, fontWeight = FontWeight.Black)
        badges.forEach { Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp)) }
        Text("See all your badges in Progress.", style = MaterialTheme.typography.bodySmall, color = Palette.TextDim,
            modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun MissionsDone(missions: List<String>, bonusXp: Int) {
    Panel(Modifier.fillMaxWidth()) {
        Text(if (missions.size == 1) "MISSION COMPLETE" else "MISSIONS COMPLETE", style = MaterialTheme.typography.labelMedium,
            color = Palette.Correct, fontWeight = FontWeight.Black)
        missions.forEach { Text("✓  $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
        if (bonusXp > 0) {
            Text("All of today's missions done  +$bonusXp XP", style = MaterialTheme.typography.titleSmall, color = Palette.Xp,
                fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** Shown once per install, after a first Daily or a 2-day streak. Never on first launch. */
@Composable
private fun ReminderOffer(minutes: Int, onYes: () -> Unit, onNo: () -> Unit) {
    Panel(Modifier.fillMaxWidth()) {
        Text("Want a nudge for the Daily?", style = MaterialTheme.typography.titleMedium)
        Text(
            "One reminder a day at ${DailyReminder.timeLabel(minutes)}, only if you haven't played yet. Change it anytime in Settings.",
            style = MaterialTheme.typography.bodySmall, color = Palette.TextDim, modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton("No thanks", onNo, Modifier.weight(1f))
            SoftButton("Turn on", onYes, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NewBestPill(gain: Int) {
    val reduce = LocalReduceMotion.current
    val glow = if (!reduce) {
        val t = rememberInfiniteTransition(label = "best")
        t.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "glow").value
    } else 1f
    Text(
        "NEW BEST  +$gain",
        Modifier.scale(glow).clip(Shapes.pill)
            .background(Brush.horizontalGradient(listOf(Palette.Xp, Palette.Streak)))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = Color(0xFF2A1C00), fontFamily = AppFonts.display, fontWeight = FontWeight.Black, fontSize = 18.sp,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XpPanel(r: Screen.Result) {
    val g = r.xpGain
    // The missions bonus is shown on its own panel, so the bar animates this play's XP only.
    val before = r.xpTotal - g.total - r.missionBonusXp
    val next = Progression.nextRank(r.xpTotal)
    // If this play ranked up, the bar starts from empty for the new rank.
    val from = if (r.rankedUp) 0f else Progression.rankProgress(before)
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RankBadge(r.rank.title, Progression.rankProgress(r.xpTotal), size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Text(r.rank.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("+${g.total} XP", style = MaterialTheme.typography.titleLarge, color = Palette.Xp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        GradientBar(Progression.rankProgress(r.xpTotal), animateFrom = from, durationMs = 1_100)
        Text(
            if (next == null) "Max rank reached" else "${next.minXp - r.xpTotal} XP to ${next.title}",
            style = MaterialTheme.typography.labelMedium, color = Palette.TextDim, modifier = Modifier.padding(top = 6.dp),
        )
        val extras = buildList {
            if (g.streakBonus > 0) add("Streak +${g.streakBonus}")
            if (g.comboBonus > 0) add("Hot run x${r.combo} +${g.comboBonus}")
            if (g.bestBonus > 0) add("New best +${g.bestBonus}")
        }
        if (extras.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                extras.forEach {
                    Text(it, Modifier.clip(Shapes.pill).background(Palette.Xp.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium, color = Palette.Xp)
                }
            }
        }
    }
}

@Composable
private fun StreakMilestone(days: Int, onShare: () -> Unit) {
    Panel(
        Modifier.fillMaxWidth().border(1.dp, Palette.Streak.copy(alpha = 0.6f), Shapes.card),
        color = lerp(Palette.Surface1, Palette.StreakHot, 0.18f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Flame(size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("$days-day streak!", style = MaterialTheme.typography.headlineSmall, color = Palette.Streak)
                Text("You showed up $days days in a row.", style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            }
        }
        Spacer(Modifier.height(12.dp))
        ChunkyButton("Share streak", onShare, Modifier.fillMaxWidth(), face = Palette.Streak, edge = Color(0xFFB34A12),
            height = 48.dp, fontSize = 16.sp)
    }
}

@Composable
private fun RankUpOverlay(title: String, onDismiss: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Palette.Night.copy(alpha = 0.92f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurst("rank_$title")
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text("RANK UP", style = MaterialTheme.typography.titleMedium, color = Palette.Xp, fontWeight = FontWeight.Black,
                letterSpacing = 4.sp)
            Spacer(Modifier.height(18.dp))
            RankBadge(title, 1f, size = 150.dp)
            Spacer(Modifier.height(18.dp))
            Text(title, style = MaterialTheme.typography.displayMedium)
            Text("New rank unlocked. Keep the streak going.", style = MaterialTheme.typography.bodyLarge,
                color = Palette.TextDim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            ChunkyButton("Nice!", onDismiss, Modifier.width(220.dp), face = Palette.Xp, edge = Palette.XpEdge,
                textColor = Color(0xFF2A1C00))
        }
    }
}
