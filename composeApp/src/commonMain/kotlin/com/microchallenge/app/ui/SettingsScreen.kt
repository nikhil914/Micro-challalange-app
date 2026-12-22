package com.microchallenge.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.Panel
import com.microchallenge.app.ui.design.RoundIconButton
import com.microchallenge.app.ui.design.SoftButton
import com.microchallenge.core.engine.DailyReminder

/** What the Settings screen shows for the daily reminder. */
data class ReminderSetting(
    /** False on platforms without reminders: the row is hidden. */
    val supported: Boolean,
    val on: Boolean,
    val minutes: Int,
    /** The OS refused notification permission on the last try. */
    val blocked: Boolean,
)

@Composable
fun SettingsScreen(
    hapticsOn: Boolean,
    onHaptics: (Boolean) -> Unit,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
    reduceMotion: Boolean,
    onReduceMotion: (Boolean) -> Unit,
    autoStart: Boolean,
    onAutoStart: (Boolean) -> Unit,
    reminder: ReminderSetting,
    onReminder: (Boolean) -> Unit,
    onReminderTime: (Int) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton("‹", "Back", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        }
        Spacer(Modifier.height(8.dp))
        if (reminder.supported) {
            Panel(Modifier.fillMaxWidth()) {
                ToggleRow(
                    "Daily reminder",
                    "One nudge at ${DailyReminder.timeLabel(reminder.minutes)}, only on days you haven't played yet",
                    reminder.on, onReminder,
                )
                if (reminder.on) {
                    HorizontalDivider(color = Palette.Outline)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Reminder time", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { pickTime = true }) {
                            Text(DailyReminder.timeLabel(reminder.minutes), color = Palette.Primary)
                        }
                    }
                }
                if (reminder.blocked && !reminder.on) {
                    Text("Notifications are off for MicroMind. Turn them on in your phone's settings to get the reminder.",
                        style = MaterialTheme.typography.bodySmall, color = Palette.Wrong,
                        modifier = Modifier.padding(bottom = 12.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Panel(Modifier.fillMaxWidth()) {
            ToggleRow("Vibration feedback", "Taps, countdown ticks and results", hapticsOn, onHaptics)
            HorizontalDivider(color = Palette.Outline)
            ToggleRow("Sound effects", "Countdown, right and wrong answers, results", soundOn, onSound)
            HorizontalDivider(color = Palette.Outline)
            ToggleRow("Reduce motion", "Turns off confetti, glows and looping animations", reduceMotion, onReduceMotion)
            HorizontalDivider(color = Palette.Outline)
            ToggleRow("Start a challenge on open", "Skip the home screen and jump straight into a random game",
                autoStart, onAutoStart)
        }
        Spacer(Modifier.height(20.dp))
        SoftButton("Reset all progress", { confirm = true }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        SoftButton("Privacy policy", { uriHandler.openUri(PRIVACY_POLICY_URL) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Text("All scores stay on this device. No account, no ads, no tracking.",
            style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint)
    }
    if (pickTime) {
        ReminderTimeDialog(reminder.minutes, onPick = { pickTime = false; onReminderTime(it) }, onDismiss = { pickTime = false })
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = Palette.Surface2,
            title = { Text("Reset progress?") },
            text = { Text("This deletes all scores, streaks and levels. It cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirm = false; onReset() }) { Text("Reset", color = Palette.Wrong) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(minutes: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val time = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Surface2,
        title = { Text("Reminder time") },
        text = {
            TimePicker(
                time,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Palette.Surface3,
                    selectorColor = Palette.Primary,
                    timeSelectorSelectedContainerColor = Palette.Primary.copy(alpha = 0.3f),
                    timeSelectorUnselectedContainerColor = Palette.Surface3,
                    periodSelectorSelectedContainerColor = Palette.Primary.copy(alpha = 0.3f),
                ),
            )
        },
        confirmButton = { TextButton(onClick = { onPick(time.hour * 60 + time.minute) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Public privacy policy page (GitHub Pages, from docs/privacy.md). Also entered in Play Console and App Store Connect. */
const val PRIVACY_POLICY_URL = "https://nikhil914.github.io/Micro-challalange-app/privacy/"

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.TextDim)
        }
        Switch(
            checked = checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Palette.Primary, checkedThumbColor = Color.White,
                uncheckedTrackColor = Palette.Surface3, uncheckedThumbColor = Palette.TextDim,
                uncheckedBorderColor = Palette.Outline,
            ),
        )
    }
}
