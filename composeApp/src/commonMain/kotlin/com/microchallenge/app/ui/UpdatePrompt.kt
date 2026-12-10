package com.microchallenge.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.microchallenge.app.platform.AppUpdater
import com.microchallenge.app.platform.UpdatePromptGate
import com.microchallenge.app.platform.UpdateState
import com.microchallenge.app.ui.design.ConfirmDialog
import com.microchallenge.app.ui.design.Palette

/**
 * Offers a store update while the player is on Home, never during a game.
 * "Later" on a new version snoozes it (see [UpdatePromptGate]); "Later" on a
 * downloaded update waits until the next launch.
 */
@Composable
fun UpdatePrompt(state: UpdateState, updater: AppUpdater, gate: UpdatePromptGate, visible: Boolean) {
    var dismissedReady by remember { mutableStateOf(false) }
    var dismissedAvailable by remember { mutableStateOf<UpdateState.Available?>(null) }
    if (!visible) return
    when (state) {
        is UpdateState.Available -> {
            val offer = remember(state) { gate.shouldOffer(state) }
            if (!offer || dismissedAvailable == state) return
            ConfirmDialog(
                title = "Update available",
                message = state.version?.let { "MicroMind $it is out with fixes and new games. Update now?" }
                    ?: "A new version of MicroMind is out with fixes and new games. Update now?",
                confirmText = "Update",
                dismissText = "Later",
                onConfirm = { dismissedAvailable = state; updater.start() },
                onDismiss = { dismissedAvailable = state; gate.snooze(state) },
                confirmColor = Palette.Accent,
            )
        }
        UpdateState.Ready -> {
            if (dismissedReady) return
            ConfirmDialog(
                title = "Update ready",
                message = "The new version is downloaded. Restart MicroMind to finish installing. Your progress is saved.",
                confirmText = "Restart",
                dismissText = "Later",
                onConfirm = { dismissedReady = true; updater.install() },
                onDismiss = { dismissedReady = true },
                confirmColor = Palette.Accent,
            )
        }
        is UpdateState.Downloading, UpdateState.None -> Unit
    }
}
