package com.microchallenge.app

import androidx.compose.ui.window.ComposeUIViewController
import com.microchallenge.app.platform.iosPlatformServices
import platform.UIKit.UIViewController

/** Entry point called from SwiftUI (iosApp/iosApp/ContentView.swift). */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController {
    val services = iosPlatformServices()
    return ComposeUIViewController { App(services) }
}
