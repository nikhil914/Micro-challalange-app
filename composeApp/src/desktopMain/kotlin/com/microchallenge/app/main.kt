package com.microchallenge.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/** Desktop window sized like a phone, for quick UI iteration: ./gradlew :composeApp:run */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "MicroMind",
        state = rememberWindowState(width = 412.dp, height = 892.dp),
    ) {
        App()
    }
}
