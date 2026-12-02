package com.microchallenge.app.platform

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Haptics on the system Vibrator. Uses predefined effects on API 29+, tuned one-shots before. */
class AndroidHaptics(context: Context) : HapticEngine {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    override fun perform(haptic: Haptic) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(effectFor(haptic))
    }

    private fun effectFor(haptic: Haptic): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return when (haptic) {
                Haptic.Selection, Haptic.Light -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                Haptic.Medium -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                Haptic.Heavy -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                Haptic.Success -> VibrationEffect.createWaveform(longArrayOf(0, 12, 70, 22), intArrayOf(0, 120, 0, 200), -1)
                Haptic.Error -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            }
        }
        return when (haptic) {
            Haptic.Selection, Haptic.Light -> VibrationEffect.createOneShot(10, 80)
            Haptic.Medium -> VibrationEffect.createOneShot(20, 150)
            Haptic.Heavy -> VibrationEffect.createOneShot(35, 255)
            Haptic.Success -> VibrationEffect.createWaveform(longArrayOf(0, 12, 70, 22), intArrayOf(0, 120, 0, 200), -1)
            Haptic.Error -> VibrationEffect.createWaveform(longArrayOf(0, 30, 60, 30), intArrayOf(0, 255, 0, 255), -1)
        }
    }
}
