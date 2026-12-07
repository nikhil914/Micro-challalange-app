package com.microchallenge.app.platform

import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

/** Asks StoreKit for its rating card in the active scene. iOS shows it at most 3 times a year. */
class IosReviewPrompt : ReviewPrompt {
    @Suppress("DEPRECATION")
    override fun request() {
        val scene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive } ?: return
        SKStoreReviewController.requestReviewInScene(scene)
    }
}
