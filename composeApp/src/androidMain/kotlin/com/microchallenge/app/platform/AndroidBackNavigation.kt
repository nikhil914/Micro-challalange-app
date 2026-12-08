package com.microchallenge.app.platform

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// The Activity's own back dispatcher, so back presses reach the app on every Android version.
@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

@Composable
actual fun rememberExitApp(): (() -> Unit)? {
    val activity = LocalActivity.current ?: return null
    return remember(activity) { { activity.finish() } }
}
