package com.microchallenge.app.platform

import com.microchallenge.core.engine.Clock
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime
import platform.posix.timespec

/**
 * Monotonic time from CLOCK_MONOTONIC, which on Darwin keeps counting while the
 * device sleeps (like Android's elapsedRealtime) and ignores wall-clock changes.
 */
@OptIn(ExperimentalForeignApi::class)
object IosClock : Clock {
    override fun monotonicMs(): Long = memScoped {
        val ts = alloc<timespec>()
        clock_gettime(CLOCK_MONOTONIC.convert(), ts.ptr)
        ts.tv_sec * 1_000L + ts.tv_nsec / 1_000_000L
    }

    override fun wallMs(): Long = (NSDate().timeIntervalSince1970 * 1_000.0).toLong()
}

/**
 * Forwards immersive mode to the Swift host (iosApp/iosApp/GameHostViewController.swift),
 * which hides the home indicator and defers system edge gestures while a game runs.
 */
object IosSystemChrome : SystemChrome {
    /** Set by the Swift host; called on the main thread. */
    var listener: ((Boolean) -> Unit)? = null

    override fun setImmersive(on: Boolean) {
        listener?.invoke(on)
    }
}

/**
 * One set of services for the app's lifetime, shared by MainViewController and the
 * Quick Action handler (handleQuickAction in MainViewController.kt).
 */
val iosPlatformServices: PlatformServices by lazy {
    PlatformServices(
        store = UserDefaultsStore(),
        clock = IosClock,
        haptics = IosHaptics(),
        sound = IosSound(),
        share = IosShareSheet(),
        review = IosReviewPrompt(),
        chrome = IosSystemChrome,
        updates = IosAppUpdater(),
    )
}
