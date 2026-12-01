package com.microchallenge.app.platform

import com.microchallenge.core.store.KeyValueStore
import platform.Foundation.NSUserDefaults

/**
 * Key/value store on NSUserDefaults. Keys get a [prefix] so [clear] only removes
 * this app's progress, not system or framework entries in the same domain.
 */
class UserDefaultsStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    private val prefix: String = "tinydb.",
) : KeyValueStore {
    private fun k(key: String) = prefix + key
    private fun has(key: String) = defaults.objectForKey(k(key)) != null

    override fun getInt(key: String, default: Int) = if (has(key)) defaults.integerForKey(k(key)).toInt() else default
    override fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), k(key))
    override fun getLong(key: String, default: Long) = if (has(key)) defaults.integerForKey(k(key)) else default
    override fun putLong(key: String, value: Long) = defaults.setInteger(value, k(key))
    override fun getString(key: String, default: String) = defaults.stringForKey(k(key)) ?: default
    override fun putString(key: String, value: String) = defaults.setObject(value, k(key))
    override fun getBoolean(key: String, default: Boolean) = if (has(key)) defaults.boolForKey(k(key)) else default
    override fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, k(key))
    override fun remove(key: String) = defaults.removeObjectForKey(k(key))

    override fun clear() {
        defaults.dictionaryRepresentation().keys
            .mapNotNull { it as? String }
            .filter { it.startsWith(prefix) }
            .forEach { defaults.removeObjectForKey(it) }
    }
}
