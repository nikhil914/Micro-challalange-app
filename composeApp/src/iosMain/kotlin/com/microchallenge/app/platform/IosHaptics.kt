package com.microchallenge.app.platform

import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator

/** UIKit feedback generators (Taptic Engine). Call on the main thread, as Compose callbacks are. */
class IosHaptics : HapticEngine {
    private val selection = UISelectionFeedbackGenerator()
    private val light = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val heavy = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val notification = UINotificationFeedbackGenerator()

    init {
        // prepare() wakes the Taptic Engine for a few seconds, so the next tap fires with
        // no start-up delay. Re-armed after every haptic, which covers a whole 10 s game.
        prepareAll()
    }

    private fun prepareAll() {
        selection.prepare()
        light.prepare()
        medium.prepare()
        heavy.prepare()
        notification.prepare()
    }

    override fun perform(haptic: Haptic) {
        when (haptic) {
            Haptic.Selection -> selection.selectionChanged()
            Haptic.Light -> light.impactOccurred()
            Haptic.Medium -> medium.impactOccurred()
            Haptic.Heavy -> heavy.impactOccurred()
            Haptic.Success -> notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            Haptic.Error -> notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        }
        prepareAll()
    }
}
