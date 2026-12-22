package com.microchallenge.app.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Game screens read platform feedback from these; App() provides setting-aware instances. */
val LocalHaptics = staticCompositionLocalOf<HapticEngine> { HapticEngine.None }
val LocalSound = staticCompositionLocalOf<SoundEngine> { SoundEngine.None }
val LocalShareSheet = staticCompositionLocalOf { ShareSheet { } }
val LocalReviewPrompt = staticCompositionLocalOf { ReviewPrompt { } }
val LocalReminders = staticCompositionLocalOf<ReminderScheduler> { ReminderScheduler.None }
