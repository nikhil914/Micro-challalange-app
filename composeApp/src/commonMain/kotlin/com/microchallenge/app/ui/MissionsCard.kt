package com.microchallenge.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.core.engine.DailyMissions
import com.microchallenge.core.engine.MissionBoard

private val WEEKDAYS = listOf("M", "T", "W", "T", "F", "S", "S")

/** Today's three missions on the Play tab, with this week's "all done" track. */
@Composable
fun MissionsCard(board: MissionBoard, onSwap: (Int) -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (board.allDone) "Missions complete" else "Today's missions", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (board.allDone) "+${DailyMissions.BONUS_XP} XP earned. New missions tomorrow."
                    else "${board.doneCount}/${board.missions.size} done  ·  all 3 for +${DailyMissions.BONUS_XP} XP",
                    style = MaterialTheme.typography.bodySmall, color = Palette.TextDim,
                )
            }
            WeekTrack(board.week)
        }
        board.missions.forEachIndexed { i, m ->
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${m.text}, ${if (m.done) "done" else "not done"}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckDot(m.done)
                Spacer(Modifier.width(10.dp))
                Text(
                    m.text, style = MaterialTheme.typography.bodyMedium,
                    color = if (m.done) Palette.TextDim else Palette.Text,
                    textDecoration = if (m.done) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                if (board.canSwap && !m.done) {
                    TextButton(onClick = { onSwap(i) }) { Text("Swap", color = Palette.Primary) }
                }
            }
        }
    }
}

@Composable
private fun CheckDot(done: Boolean) {
    Box(
        Modifier.size(22.dp).clip(CircleShape)
            .background(if (done) Palette.Correct else Color.Transparent)
            .border(2.dp, if (done) Palette.Correct else Palette.Outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Text("✓", color = Color(0xFF06281A), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
    }
}

/** Seven dots, Monday to Sunday: filled on days with all missions done. */
@Composable
private fun WeekTrack(week: List<Boolean>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "${week.count { it }} of 7 days this week with all missions done"
        },
    ) {
        week.forEachIndexed { i, done ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (done) Palette.Xp else Palette.Surface3))
                Text(WEEKDAYS[i], style = MaterialTheme.typography.labelSmall, color = Palette.TextFaint)
            }
        }
    }
}
