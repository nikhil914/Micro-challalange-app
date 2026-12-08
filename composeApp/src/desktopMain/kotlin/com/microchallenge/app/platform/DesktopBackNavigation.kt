package com.microchallenge.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import kotlin.system.exitProcess

// BackHandler is deprecated in favour of NavigationEventHandler; it still works on desktop in CMP 1.12.
@Suppress("DEPRECATION")
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

@Composable
actual fun rememberExitApp(): (() -> Unit)? = { exitProcess(0) }
