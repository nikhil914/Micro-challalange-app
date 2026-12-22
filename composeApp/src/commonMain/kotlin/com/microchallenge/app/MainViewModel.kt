package com.microchallenge.app

import androidx.lifecycle.ViewModel
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.AppState
import kotlinx.coroutines.flow.StateFlow

/**
 * Multiplatform Jetpack ViewModel for the app shell. It survives configuration changes
 * on Android and lives for the whole scene on iOS. All logic sits in [AppController]
 * (core, unit tested); this class only owns it and exposes its [state].
 */
class MainViewModel(services: PlatformServices) : ViewModel() {
    val controller = AppController(services.store, services.clock, remindersSupported = services.reminders.supported)
    val state: StateFlow<AppState> = controller.state
}
