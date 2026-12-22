package com.microchallenge.app.platform

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.store.KeyValueStore

/**
 * Everything the shared app needs from the platform, built once by each host
 * (MainActivity, MainViewController, desktop main) and passed into App().
 * Plain constructor injection: no DI framework.
 */
class PlatformServices(
    val store: KeyValueStore,
    val clock: Clock,
    val haptics: HapticEngine = HapticEngine.None,
    val sound: SoundEngine = SoundEngine.None,
    val share: ShareSheet = ShareSheet { },
    val review: ReviewPrompt = ReviewPrompt { },
    val launchActions: LaunchActions = LaunchActions(),
    val chrome: SystemChrome = SystemChrome { },
    val updates: AppUpdater = AppUpdater.None,
    val reminders: ReminderScheduler = ReminderScheduler.None,
    val widget: HomeWidgetRefresher = HomeWidgetRefresher.None,
)
