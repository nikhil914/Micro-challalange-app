package com.microchallenge.app.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.microchallenge.app.App
import com.microchallenge.app.platform.LaunchAction

/** Android host for the shared Compose Multiplatform UI in :composeApp. */
class MainActivity : ComponentActivity() {
    private val services get() = (application as MicroMindApplication).services

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** App shortcuts (res/xml/shortcuts.xml) arrive as intent actions. */
    private fun handleIntent(intent: Intent?) {
        services.launchActions.post(LaunchAction.parse(intent?.action))
    }
}
