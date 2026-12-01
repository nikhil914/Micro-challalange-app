package com.microchallenge.app.platform

import com.microchallenge.core.engine.SystemClockJvm
import com.microchallenge.core.store.KeyValueStore
import java.util.prefs.Preferences

/** Key/value store on java.util.prefs (per-user, survives restarts). */
class PreferencesStore(private val prefs: Preferences = Preferences.userRoot().node("micromind/tinydb")) : KeyValueStore {
    override fun getInt(key: String, default: Int) = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) = prefs.putInt(key, value)
    override fun getLong(key: String, default: Long) = prefs.getLong(key, default)
    override fun putLong(key: String, value: Long) = prefs.putLong(key, value)
    override fun getString(key: String, default: String): String = prefs.get(key, default)
    override fun putString(key: String, value: String) = prefs.put(key, value)
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.putBoolean(key, value)
    override fun remove(key: String) = prefs.remove(key)
    override fun clear() = prefs.clear()
}

fun desktopPlatformServices(): PlatformServices = PlatformServices(store = PreferencesStore(), clock = SystemClockJvm)
