package com.microchallenge.app.platform

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.microchallenge.core.engine.Clock

/** Monotonic time from elapsedRealtimeNanos: immune to wall-clock changes, keeps counting in deep sleep. */
object AndroidClock : Clock {
    override fun monotonicMs(): Long = SystemClock.elapsedRealtimeNanos() / 1_000_000
    override fun wallMs(): Long = System.currentTimeMillis()
}

/** Opens the Android share sheet. Uses the application context, so it needs FLAG_ACTIVITY_NEW_TASK. */
class AndroidShareSheet(private val context: Context) : ShareSheet {
    override fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * Builds the Android services. Pass any context; the application context is kept.
 * [review] lives in :androidApp, which owns the Play dependency and the Activity.
 */
fun androidPlatformServices(
    context: Context,
    review: ReviewPrompt = ReviewPrompt { },
    updates: AppUpdater = AppUpdater.None,
    reminders: ReminderScheduler = ReminderScheduler.None,
    widget: HomeWidgetRefresher = HomeWidgetRefresher.None,
): PlatformServices {
    val app = context.applicationContext
    return PlatformServices(
        store = SharedPrefsStore(app),
        clock = AndroidClock,
        haptics = AndroidHaptics(app),
        sound = AndroidSound(app),
        share = AndroidShareSheet(app),
        review = review,
        updates = updates,
        reminders = reminders,
        widget = widget,
    )
}
