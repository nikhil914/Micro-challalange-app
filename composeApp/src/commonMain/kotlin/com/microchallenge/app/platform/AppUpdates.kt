package com.microchallenge.app.platform

import com.microchallenge.core.store.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Where the app stands against the newest version in the store. */
sealed interface UpdateState {
    /** Up to date, not checked yet, or not installed from a store. */
    data object None : UpdateState

    /** A newer version is in the store. [version] is shown when the platform knows it. */
    data class Available(val version: String? = null) : UpdateState

    /** Flexible update downloading in the background (Android). */
    data class Downloading(val percent: Int) : UpdateState

    /** Downloaded and waiting for a restart to install (Android). */
    data object Ready : UpdateState
}

/**
 * Store updates. Android: Play In-App Updates (flexible download in the background;
 * a high-priority release goes straight to Play's full-screen update). iOS: App Store
 * lookup, and the update button opens the store page.
 */
interface AppUpdater {
    val state: StateFlow<UpdateState>

    /** Asks the store for a newer version. Safe to call on every return to the foreground. */
    fun check()

    /** Starts the update the player agreed to. */
    fun start()

    /** Restarts into a downloaded update. */
    fun install()

    object None : AppUpdater {
        override val state: StateFlow<UpdateState> = MutableStateFlow(UpdateState.None)
        override fun check() = Unit
        override fun start() = Unit
        override fun install() = Unit
    }
}

/**
 * Decides when to offer an available update, so "Later" is not met by the same
 * question on every launch: once per version, then again after [snoozeMs].
 * A downloaded update is always offered, since installing it only needs a restart.
 */
class UpdatePromptGate(
    private val store: KeyValueStore,
    private val now: () -> Long,
    private val snoozeMs: Long = THREE_DAYS_MS,
) {
    fun shouldOffer(state: UpdateState.Available): Boolean {
        val key = state.version.orEmpty()
        if (store.getString(KEY_VERSION) != key) return true
        return now() - store.getLong(KEY_AT) >= snoozeMs
    }

    fun snooze(state: UpdateState.Available) {
        store.putString(KEY_VERSION, state.version.orEmpty())
        store.putLong(KEY_AT, now())
    }

    companion object {
        const val THREE_DAYS_MS = 3L * 24 * 60 * 60 * 1000
        private const val KEY_VERSION = "update_snoozed_version"
        private const val KEY_AT = "update_snoozed_at"
    }
}

/** True when [latest] is a higher dotted version than [current] ("1.10.0" > "1.9.2"). */
fun isNewerVersion(latest: String, current: String): Boolean {
    val a = latest.trim().split('.').map { it.toIntOrNull() ?: 0 }
    val b = current.trim().split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}
