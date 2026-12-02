package com.microchallenge.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.app.resources.Res
import com.microchallenge.app.resources.app_name
import com.microchallenge.app.resources.shell_progress
import com.microchallenge.app.resources.shell_running_on
import com.microchallenge.app.resources.shell_tagline
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.store.InMemoryStore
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
 * that proves shared state, persistence, lifecycle and resources work on every target;
 * the real screens move here in Phase 4.
 */
@Composable
fun App(services: PlatformServices) {
    val vm = viewModel { MainViewModel(services) }
    val state by vm.state.collectAsStateWithLifecycle()
    val controller = vm.controller

    // Pause the 10-second window when the app leaves the foreground (Android onStop,
    // iOS background) and resume it on return. Same code on every platform.
    LifecycleStartEffect(controller) {
        controller.onForeground()
        onStopOrDispose { controller.onBackground() }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Primary, background = Night, onBackground = Ink)) {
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
            Text(
                stringResource(Res.string.shell_progress, controller.rankTitle(), controller.repo.totalPlays(), controller.streakNow()),
                color = InkDim, fontSize = 14.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.shell_running_on, platformName()), color = InkDim, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text("${state.tab} · ${state.screen::class.simpleName}", color = InkDim, fontSize = 12.sp)
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    App(PlatformServices(store = InMemoryStore(), clock = FakeClock()))
}
