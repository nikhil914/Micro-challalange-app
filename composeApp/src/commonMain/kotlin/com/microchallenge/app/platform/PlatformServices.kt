package com.microchallenge.app.platform

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.store.KeyValueStore

/**
 * Everything the shared app needs from the platform, built once by each host
 * (MainActivity, MainViewController, desktop main) and passed into App().
 * Plain constructor injection: no DI framework.
 *
 * Phase 3 adds haptics, sound and share here.
 */
class PlatformServices(
    val store: KeyValueStore,
    val clock: Clock,
)
