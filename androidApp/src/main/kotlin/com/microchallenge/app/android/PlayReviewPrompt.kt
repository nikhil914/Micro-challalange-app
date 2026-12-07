package com.microchallenge.app.android

import android.app.Activity
import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory
import com.microchallenge.app.platform.ReviewPrompt
import java.lang.ref.WeakReference

/**
 * Play In-App Review. Play rations the card and may show nothing (always on sideloaded
 * installs), and never tells the app what the player chose, so failures are ignored.
 */
class PlayReviewPrompt(context: Context) : ReviewPrompt {
    private val manager = ReviewManagerFactory.create(context.applicationContext)
    private var resumed: WeakReference<Activity>? = null

    /** The resumed Activity, set by MainActivity; the card needs one to attach to. */
    var activity: Activity?
        get() = resumed?.get()
        set(value) { resumed = value?.let { WeakReference(it) } }

    override fun request() {
        manager.requestReviewFlow().addOnCompleteListener { task ->
            val host = activity
            if (task.isSuccessful && host != null && !host.isFinishing) {
                manager.launchReviewFlow(host, task.result)
            }
        }
    }
}
