package com.microchallenge.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.platform.LocalShareSheet
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.app.ui.design.RoundIconButton
import com.microchallenge.app.ui.design.Shapes
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.app.ui.design.StatTile
import com.microchallenge.core.engine.DailyStats
import com.microchallenge.core.engine.WeekRecap

/** Daily stats: played, average, Daily streak and best, and how the stars spread. */
@Composable
fun DailyStatsPanel(stats: DailyStats, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth()) {
        Text("Your Dailies", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatTile("${stats.played}", "Played")
            StatTile("${stats.average}", "Average")
            StatTile("${stats.currentStreak}", "Streak", color = Palette.Streak)
            StatTile("${stats.bestStreak}", "Best")
        }
        if (stats.played > 0) {
            Spacer(Modifier.height(12.dp))
            val top = stats.stars.max().coerceAtLeast(1)
            (3 downTo 0).forEach { n ->
                val count = stats.stars[n]
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "$n stars: $count" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("★".repeat(n) + "☆".repeat(3 - n), style = MaterialTheme.typography.labelMedium,
                        color = Palette.Xp, modifier = Modifier.width(52.dp))
                    Box(Modifier.weight(1f).height(16.dp)) {
                        Box(
                            Modifier.fillMaxWidth(count.toFloat() / top).fillMaxHeight().clip(Shapes.pill)
                                .background(if (count > 0) Palette.Primary else Palette.Surface3),
                        )
                    }
                    Text("$count", style = MaterialTheme.typography.labelMedium, color = Palette.TextDim,
                        modifier = Modifier.padding(start = 8.dp).width(28.dp))
                }
            }
        }
    }
}

/** Last week's recap on the Play tab, from the first open of a new week until dismissed. */
@Composable
fun WeekRecapCard(recap: WeekRecap, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val share = LocalShareSheet.current
    Panel(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("LAST WEEK", style = MaterialTheme.typography.labelMedium, color = Palette.Xp)
                Text("Your week in MicroMind", style = MaterialTheme.typography.titleMedium)
            }
            RoundIconButton("✕", "Dismiss", onDismiss)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatTile("${recap.rounds}", "Rounds")
            StatTile("${recap.daysPlayed}/7", "Days")
            StatTile("${recap.newGolds}", "New golds", color = Palette.Gold)
            StatTile("+${recap.xp}", "XP", color = Palette.Xp)
        }
        recap.bestType?.let {
            Text("Best round: ${recap.bestScore} in ${it.title}", style = MaterialTheme.typography.bodyMedium,
                color = Palette.TextDim, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(10.dp))
        SoftButton("Share my week", { share.shareText(recap.shareText()) }, Modifier.fillMaxWidth())
    }
}
