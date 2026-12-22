package com.microchallenge.app.android

import android.app.Application
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.app.platform.androidPlatformServices

/** Owns the platform services for the process, so Activity recreation reuses one SoundPool and store. */
class MicroMindApplication : Application() {
    // Both are lazy: property initializers run in the constructor, before Android attaches the
    // base context, and anything that touches the context there (applicationContext included)
    // crashes the app on launch.
    val review: PlayReviewPrompt by lazy { PlayReviewPrompt(this) }
    val updates: PlayAppUpdater by lazy { PlayAppUpdater(this) }
    val reminders: AndroidReminders by lazy { AndroidReminders(this) }
    val services: PlatformServices by lazy { androidPlatformServices(this, review, updates, reminders, AndroidHomeWidget(this)) }
}
