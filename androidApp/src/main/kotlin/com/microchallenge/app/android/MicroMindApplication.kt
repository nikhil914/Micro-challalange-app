package com.microchallenge.app.android

import android.app.Application
import com.microchallenge.app.platform.PlatformServices
import com.microchallenge.app.platform.androidPlatformServices

/** Owns the platform services for the process, so Activity recreation reuses one SoundPool and store. */
class MicroMindApplication : Application() {
    val review = PlayReviewPrompt(this)
    val services: PlatformServices by lazy { androidPlatformServices(this, review) }
}
