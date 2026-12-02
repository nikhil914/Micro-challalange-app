package com.microchallenge.app.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Things the OS can ask the app to open: Android app shortcuts, iOS Home Screen Quick Actions. */
enum class LaunchAction(val id: String) {
    Daily("daily"),
    Stats("stats");

    companion object {
        /** Matches a shortcut id or a full type such as "com.microchallenge.app.daily". */
        fun parse(value: String?): LaunchAction? {
            val key = value?.substringAfterLast('.')?.lowercase() ?: return null
            return entries.firstOrNull { it.id == key }
        }
    }
}

/**
 * One-slot mailbox between the platform host and App(). The host posts an action
 * (possibly before the UI exists); App() handles it once and clears it.
 */
class LaunchActions {
    private val _pending = MutableStateFlow<LaunchAction?>(null)
    val pending: StateFlow<LaunchAction?> = _pending.asStateFlow()

    fun post(action: LaunchAction?) {
        if (action != null) _pending.value = action
    }

    /** Returns the pending action and clears it. */
    fun take(): LaunchAction? = _pending.value.also { _pending.value = null }
}
