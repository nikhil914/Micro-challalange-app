package com.microchallenge.app.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.microchallenge.app.App
import com.microchallenge.app.platform.LaunchAction

/** Android host for the shared Compose Multiplatform UI in :composeApp. */
class MainActivity : ComponentActivity() {
    private val services get() = (application as MicroMindApplication).services
    private val updates get() = (application as MicroMindApplication).updates

    // Play's update screens report back here; the outcome arrives through PlayAppUpdater's listener.
    private val updateLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }

    // Android 13+ notification permission, asked only when the player turns the daily reminder on.
    private val reminders get() = (application as MicroMindApplication).reminders
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        reminders.onPermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        updates.launcher = updateLauncher
        reminders.permissionLauncher = notificationPermission
        if (savedInstanceState == null) handleIntent(intent)
        setContent { App(services) }
    }

    override fun onResume() {
        super.onResume()
        (application as MicroMindApplication).review.activity = this
    }

    override fun onPause() {
        (application as MicroMindApplication).review.activity = null
        super.onPause()
    }

    override fun onDestroy() {
        if (updates.launcher === updateLauncher) updates.launcher = null
        if (reminders.permissionLauncher === notificationPermission) reminders.permissionLauncher = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** App shortcuts (res/xml/shortcuts.xml) arrive as intent actions. */
    private fun handleIntent(intent: Intent?) {
        services.launchActions.post(LaunchAction.parse(intent?.action))
    }
}
