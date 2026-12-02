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

    override fun perform(haptic: Haptic) {
        when (haptic) {
            Haptic.Selection -> selection.selectionChanged()
            Haptic.Light -> light.impactOccurred()
            Haptic.Medium -> medium.impactOccurred()
            Haptic.Heavy -> heavy.impactOccurred()
            Haptic.Success -> notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            Haptic.Error -> notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        }
    }
}
