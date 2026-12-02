package com.microchallenge.app

import androidx.compose.ui.window.ComposeUIViewController
import com.microchallenge.app.platform.LaunchAction
import com.microchallenge.app.platform.iosPlatformServices
import platform.UIKit.UIViewController

/** Entry point called from Swift (iosApp/iosApp/GameHostViewController.swift). */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController = ComposeUIViewController { App(iosPlatformServices) }

/**
 * Called from Swift for a Home Screen Quick Action (UIApplicationShortcutItem.type),
 * on cold start or while running. Returns false for an unknown type.
 */
@Suppress("unused")
fun handleQuickAction(type: String): Boolean {
    val action = LaunchAction.parse(type) ?: return false
    iosPlatformServices.launchActions.post(action)
    return true
}
