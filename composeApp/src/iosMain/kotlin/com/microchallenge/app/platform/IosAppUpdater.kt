package com.microchallenge.app.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSJSONSerialization
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.currentLocale
import platform.Foundation.dataTaskWithURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Compares the installed version with the App Store's (iTunes lookup by bundle id) and
 * opens the store page on "Update". Checks at most every [CHECK_EVERY_S] seconds; an app
 * not in the store yet, or no network, leaves the state at None.
 */
@OptIn(ExperimentalForeignApi::class)
class IosAppUpdater : AppUpdater {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.None)
    override val state: StateFlow<UpdateState> = _state

    private var storeUrl: String? = null
    private var lastCheck = 0.0

    override fun check() {
        val now = NSDate().timeIntervalSince1970
        if (now - lastCheck < CHECK_EVERY_S) return
        lastCheck = now
        val bundle = NSBundle.mainBundle
        val bundleId = bundle.bundleIdentifier ?: return
        val current = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: return
        val country = (NSLocale.currentLocale.objectForKey(NSLocaleCountryCode) as? String)?.lowercase()
        val query = "bundleId=$bundleId" + (country?.let { "&country=$it" } ?: "")
        val url = NSURL.URLWithString("https://itunes.apple.com/lookup?$query") ?: return
        NSURLSession.sharedSession.dataTaskWithURL(url) { data, _, error ->
            if (error != null || data == null) return@dataTaskWithURL
            val app = parse(data) ?: return@dataTaskWithURL
            dispatch_async(dispatch_get_main_queue()) {
                storeUrl = app.second
                _state.value = if (isNewerVersion(app.first, current)) UpdateState.Available(app.first) else UpdateState.None
            }
        }.resume()
    }

    override fun start() {
        val url = storeUrl?.let { NSURL.URLWithString(it) } ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }

    override fun install() = Unit

    /** (version, trackViewUrl) of the first result, or null when the app is not listed. */
    private fun parse(data: NSData): Pair<String, String>? {
        val root = NSJSONSerialization.JSONObjectWithData(data, 0uL, null) as? Map<*, *> ?: return null
        val app = (root["results"] as? List<*>)?.firstOrNull() as? Map<*, *> ?: return null
        val version = app["version"] as? String ?: return null
        val link = app["trackViewUrl"] as? String ?: return null
        return version to link
    }

    private companion object {
        const val CHECK_EVERY_S = 6 * 60 * 60.0
    }
}
