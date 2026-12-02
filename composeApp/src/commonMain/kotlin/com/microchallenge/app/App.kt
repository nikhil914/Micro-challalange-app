package com.microchallenge.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.microchallenge.app.platform.GatedHaptics
import com.microchallenge.app.platform.GatedSound
import com.microchallenge.app.platform.Haptic
import com.microchallenge.app.platform.LaunchAction
import com.microchallenge.app.platform.LocalHaptics
import com.microchallenge.app.platform.LocalShareSheet
import com.microchallenge.app.platform.LocalSound
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.app.platform.Sfx
import com.microchallenge.app.resources.Res
import com.microchallenge.app.resources.app_name
import com.microchallenge.app.resources.shell_progress
import com.microchallenge.app.resources.shell_running_on
import com.microchallenge.app.resources.shell_tagline
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.store.InMemoryStore
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

// Night, Text and TextDim from the app's design tokens (app/ui/design/Tokens.kt).
// The full design system moves into this module in Phase 4.
private val Night = Color(0xFF0F0C24)
private val Ink = Color(0xFFF4F2FF)
private val InkDim = Color(0xFFBDB8DE)
private val Primary = Color(0xFF7C5CFF)

/**
 * Root of the shared UI, hosted by MainActivity (Android), MainViewController (iOS)
 * and main() (desktop), each passing its own [services]. For now a launcher shell
 * that proves shared state, persistence, lifecycle, resources and the platform
 * bridges work on every target; the real screens move here in Phase 4.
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

    LaunchedEffect(services) {
        services.sound.load(Sfx.entries.associateWith { Res.readBytes(it.path) })
    }

    // Pause the 10-second window and audio when the app leaves the foreground
    // (Android onStop, iOS background), resume on return. Same code on every platform.
    LifecycleStartEffect(controller, services) {
        services.sound.resume()
        controller.onForeground()
        onStopOrDispose {
            controller.onBackground()
            services.sound.pause()
        }
    }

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
        LocalSound provides sound,
        LocalShareSheet provides services.share,
    ) {
        MaterialTheme(colorScheme = darkColorScheme(primary = Primary, background = Night, onBackground = Ink)) {
            LauncherShell(
                progress = stringResource(
                    Res.string.shell_progress,
                    controller.rankTitle(), controller.repo.totalPlays(), controller.streakNow(),
                ),
                where = "${state.tab} · ${state.screen::class.simpleName}",
                soundOn = state.settings.soundOn,
                onToggleSound = { controller.setSound(!state.settings.soundOn) },
            )
        }
    }
}

/** Temporary home screen with quick checks for the platform bridges. Replaced in Phase 4. */
@Composable
private fun LauncherShell(progress: String, where: String, soundOn: Boolean, onToggleSound: () -> Unit) {
    val haptics = LocalHaptics.current
    val sound = LocalSound.current
    val share = LocalShareSheet.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Night)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.app_name), color = Ink, fontSize = 40.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.shell_tagline, ChallengeType.entries.size), color = InkDim, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text(progress, color = InkDim, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(Res.string.shell_running_on, platformName()), color = InkDim, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text(where, color = InkDim, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { haptics.perform(Haptic.Success) }) { Text("Haptic") }
            TextButton(onClick = { sound.play(Sfx.Correct) }) { Text("Sound") }
            TextButton(onClick = onToggleSound) { Text(if (soundOn) "Sound: on" else "Sound: off") }
            TextButton(onClick = { share.shareText("I'm trying MicroMind: 10-second brain games.") }) { Text("Share") }
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    App(PlatformServices(store = InMemoryStore(), clock = FakeClock()))
}
