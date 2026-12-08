package com.microchallenge.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler

// BackHandler is deprecated in favour of NavigationEventHandler; it still works on iOS in CMP 1.12.
@Suppress("DEPRECATION")
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

// iOS apps never close themselves, so Home has no exit prompt there.
@Composable
actual fun rememberExitApp(): (() -> Unit)? = null
