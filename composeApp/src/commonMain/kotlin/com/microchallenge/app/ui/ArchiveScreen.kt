package com.microchallenge.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.GameIcon
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.app.ui.design.RoundIconButton
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.app.ui.design.StarRow
import com.microchallenge.app.ui.design.starsFor
import com.microchallenge.app.ui.design.staggerIn
import com.microchallenge.core.engine.LocalDays
import com.microchallenge.core.engine.DailyStats
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.ArchiveEntry

/** Past Dailies: see how each went, or play one that was missed. */
@Composable
fun ArchiveScreen(entries: List<ArchiveEntry>, stats: DailyStats, onPlay: (Long) -> Unit, onBack: () -> Unit) {
    val played = entries.count { it.score != null }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton("‹", "Back", onBack)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Past dailies", style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() })
                    Text("$played of ${AppController.ARCHIVE_DAYS} played. Missed one? Your first try counts.",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
                }
            }
        }
        if (stats.played > 0) item(key = "stats") { DailyStatsPanel(stats) }
        itemsIndexed(entries, key = { _, e -> e.day }) { i, e ->
            ArchiveRow(e, onPlay, Modifier.staggerIn(1 + i.coerceAtMost(8)))
        }
    }
}

@Composable
private fun ArchiveRow(e: ArchiveEntry, onPlay: (Long) -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIcon(e.type, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(LocalDays.shortLabel(e.day).uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = Palette.TextFaint, fontWeight = FontWeight.Bold)
                Text(e.type.title, style = MaterialTheme.typography.titleMedium)
            }
            val score = e.score
            if (score != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("$score", style = MaterialTheme.typography.titleLarge, color = Palette.Xp)
                    StarRow(starsFor(score), size = 14.dp, animate = false)
                }
            } else {
                SoftButton("Play", { onPlay(e.day) }, Modifier.width(96.dp).padding(start = 8.dp))
            }
        }
    }
}
