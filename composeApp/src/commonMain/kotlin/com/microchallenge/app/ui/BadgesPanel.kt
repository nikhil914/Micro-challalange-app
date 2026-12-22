package com.microchallenge.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.app.ui.design.Shapes
import com.microchallenge.core.engine.BadgeView

/** Badges on the Progress tab: earned ones lit, locked ones dimmed with their progress. Tap one for its goal. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BadgesPanel(badges: List<BadgeView>, modifier: Modifier = Modifier) {
    var selected by remember { mutableStateOf<BadgeView?>(null) }
    Panel(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Badges", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${badges.count { it.earned }} / ${badges.size}", style = MaterialTheme.typography.labelMedium, color = Palette.Xp)
        }
        val pick = selected
        Text(
            if (pick == null) "Tap a badge to see its goal."
            else "${pick.icon} ${pick.title}: ${pick.description}." +
                if (pick.earned) " Earned." else if (pick.goal > 1) " ${pick.current} / ${pick.goal}." else "",
            style = MaterialTheme.typography.bodySmall, color = Palette.TextDim, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 4,
        ) {
            badges.forEach { b -> BadgeTile(b, selected == b, Modifier.weight(1f)) { selected = b } }
        }
    }
}

@Composable
private fun BadgeTile(b: BadgeView, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(Shapes.card)
            .background(if (isSelected) Palette.Surface3 else Palette.Surface2)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${b.title}, ${if (b.earned) "earned" else "locked, ${b.current} of ${b.goal}"}. ${b.description}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .background(if (b.earned) Palette.Xp.copy(alpha = 0.18f) else Palette.Surface1)
                .border(1.5.dp, if (b.earned) Palette.Xp else Palette.Outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (b.earned) b.icon else "🔒", fontSize = 18.sp, modifier = Modifier.alpha(if (b.earned) 1f else 0.6f))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            b.title, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2,
            overflow = TextOverflow.Ellipsis, color = if (b.earned) Palette.Text else Palette.TextFaint,
        )
        if (!b.earned && b.goal > 1) {
            Text("${b.current}/${b.goal}", style = MaterialTheme.typography.labelSmall, color = Palette.TextFaint)
        }
    }
}
