package com.microchallenge.app.platform

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Routes Compose's [HapticFeedback] (used by every screen through LocalHapticFeedback)
 * to our [HapticEngine], so the same game code gets native haptics on Android and iOS
 * and follows the user's vibration setting when [engine] is gated.
 */
class HapticFeedbackBridge(private val engine: HapticEngine) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        engine.perform(map(hapticFeedbackType))
    }

    companion object {
        /** Games use TextHandleMove for small ticks and LongPress for strong events (big hits, mistakes). */
        fun map(type: HapticFeedbackType): Haptic = when (type) {
            HapticFeedbackType.LongPress -> Haptic.Heavy
            HapticFeedbackType.Confirm -> Haptic.Success
            HapticFeedbackType.Reject -> Haptic.Error
            HapticFeedbackType.ContextClick, HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff -> Haptic.Medium
            HapticFeedbackType.VirtualKey, HapticFeedbackType.KeyboardTap -> Haptic.Light
            else -> Haptic.Selection
        }
    }
}
