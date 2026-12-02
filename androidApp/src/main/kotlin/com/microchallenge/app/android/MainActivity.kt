package com.microchallenge.app.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.microchallenge.app.App
import com.microchallenge.app.platform.androidPlatformServices

/** Android host for the shared Compose Multiplatform UI in :composeApp. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val services = androidPlatformServices(applicationContext)
        setContent { App(services) }
    }
}
