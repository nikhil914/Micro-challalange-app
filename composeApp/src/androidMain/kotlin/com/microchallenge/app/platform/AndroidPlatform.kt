package com.microchallenge.app.platform

import android.content.Context
import android.os.SystemClock
import com.microchallenge.core.engine.Clock

/** Monotonic time from elapsedRealtimeNanos: immune to wall-clock changes, keeps counting in deep sleep. */
object AndroidClock : Clock {
    override fun monotonicMs(): Long = SystemClock.elapsedRealtimeNanos() / 1_000_000
    override fun wallMs(): Long = System.currentTimeMillis()
}

/** Builds the Android services. Pass the application context, not an Activity. */
fun androidPlatformServices(context: Context): PlatformServices =
    PlatformServices(store = SharedPrefsStore(context.applicationContext), clock = AndroidClock)
