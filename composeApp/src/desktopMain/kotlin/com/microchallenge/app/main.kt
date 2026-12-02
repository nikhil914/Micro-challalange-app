package com.microchallenge.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.microchallenge.app.platform.desktopPlatformServices

/** Desktop window sized like a phone, for quick UI iteration: ./gradlew :composeApp:run */
fun main() = application {
    val services = desktopPlatformServices()
    Window(
        onCloseRequest = ::exitApplication,
        title = "MicroMind",
        state = rememberWindowState(width = 412.dp, height = 892.dp),
    ) {
        App(services)
    }
}
