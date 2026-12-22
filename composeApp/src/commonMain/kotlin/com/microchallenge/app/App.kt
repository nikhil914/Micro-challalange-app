package com.microchallenge.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.microchallenge.app.platform.GatedHaptics
import com.microchallenge.app.platform.GatedSound
import com.microchallenge.app.platform.HapticFeedbackBridge
import com.microchallenge.app.platform.LaunchAction
import com.microchallenge.app.platform.LocalHaptics
import com.microchallenge.app.platform.LocalReminders
import com.microchallenge.app.platform.LocalReviewPrompt
import com.microchallenge.app.platform.LocalShareSheet
import com.microchallenge.app.platform.LocalSound
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.app.platform.Sfx
import com.microchallenge.app.platform.UpdatePromptGate
import com.microchallenge.app.resources.Res
import com.microchallenge.app.ui.AppRoot
import com.microchallenge.app.ui.MicroMindTheme
import com.microchallenge.app.ui.UpdatePrompt
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.shell.Screen
import com.microchallenge.core.store.InMemoryStore
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Root of the shared UI, hosted by MainActivity (Android), MainViewController (iOS)
 * and main() (desktop), each passing its own [services].
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun App(services: PlatformServices) {
    val vm = viewModel { MainViewModel(services) }
    val state by vm.state.collectAsStateWithLifecycle()
    val controller = vm.controller

    // Feedback that follows the user's settings at the moment it fires.
    val settings by rememberUpdatedState(state.settings)
    val haptics = remember(services) { GatedHaptics(services.haptics) { settings.hapticsOn } }
    val sound = remember(services) { GatedSound(services.sound) { settings.soundOn } }
    // Screens call Compose's LocalHapticFeedback; route it to the native engine.
    val hapticFeedback = remember(haptics) { HapticFeedbackBridge(haptics) }

    LaunchedEffect(services) {
        services.sound.load(Sfx.entries.associateWith { Res.readBytes(it.path) })
    }

    // Pause the round timer and audio when the app leaves the foreground
    // (Android onStop, iOS background), resume on return. Same code on every platform.
    LifecycleStartEffect(controller, services) {
        services.sound.resume()
        controller.onForeground()
        services.updates.check()
        onStopOrDispose {
            controller.onBackground()
            services.widget.refresh()
            services.sound.pause()
        }
    }

    // Daily reminder: (re)schedule whenever it is switched or its time changes, and on every launch.
    LaunchedEffect(services, state.settings.reminderOn, state.settings.reminderMinutes) {
        services.reminders.sync(state.settings.reminderOn, state.settings.reminderMinutes)
    }

    // Home-screen widget: redraw once a play is saved (streak, Daily done).
    val showingResult = state.screen is Screen.Result
    LaunchedEffect(services, showingResult) { if (showingResult) services.widget.refresh() }

    // Immersive system UI only while a game is running.
    val playing = state.screen is Screen.Playing
    LaunchedEffect(services, playing) { services.chrome.setImmersive(playing) }

    // Store updates, offered on Home only.
    val update by services.updates.state.collectAsStateWithLifecycle()
    val updateGate = remember(services) { UpdatePromptGate(services.store, now = { services.clock.wallMs() }) }

    // App shortcuts (Android) and Home Screen Quick Actions (iOS).
    val pendingAction by services.launchActions.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAction) {
        when (services.launchActions.take()) {
            LaunchAction.Daily -> controller.openDaily()
            LaunchAction.Stats -> controller.showStats()
            null -> Unit
        }
    }

    CompositionLocalProvider(
        LocalHaptics provides haptics,
        LocalHapticFeedback provides hapticFeedback,
        LocalSound provides sound,
        LocalShareSheet provides services.share,
        LocalReviewPrompt provides services.review,
        LocalReminders provides services.reminders,
    ) {
        MicroMindTheme(reduceMotion = state.settings.reduceMotion) {
            AppRoot(state, controller)
            UpdatePrompt(update, services.updates, updateGate, visible = state.screen is Screen.Home)
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    App(PlatformServices(store = InMemoryStore(), clock = FakeClock()))
}
