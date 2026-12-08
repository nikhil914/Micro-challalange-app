package com.microchallenge.app.platform

import androidx.compose.runtime.Composable

/**
 * Handles the system back action (Android back button and gesture, iOS edge swipe where the
 * platform reports it, desktop Esc) while [enabled]. When disabled, back goes to the system.
 */
@Composable
expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Closes the app, or null where apps must not close themselves (iOS). */
@Composable
expect fun rememberExitApp(): (() -> Unit)?
