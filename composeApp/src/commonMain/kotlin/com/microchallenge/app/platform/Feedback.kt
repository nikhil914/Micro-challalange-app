package com.microchallenge.app.platform

/** Game feedback strengths, mapped to the best native feel on each platform. */
enum class Haptic {
    /** Small tick: a tap that registered, a tile moving. */
    Selection,
    Light,
    Medium,
    Heavy,
    /** Right answer, cleared level. */
    Success,
    /** Wrong answer, crash. */
    Error,
}

/** Haptic feedback. Android: Vibrator + VibrationEffect. iOS: UIKit feedback generators. */
interface HapticEngine {
    fun perform(haptic: Haptic)

    object None : HapticEngine {
        override fun perform(haptic: Haptic) = Unit
    }
}

/** Short sound effects bundled in composeResources/files/sfx/<file>.wav. */
enum class Sfx(val file: String) {
    Tap("tap"),
    Tick("tick"),
    Go("go"),
    Correct("correct"),
    Wrong("wrong"),
    Combo("combo"),
    Finish("finish");

    val path: String get() = "files/sfx/$file.wav"
}

/**
 * Low-latency sound effects. Android: SoundPool. iOS: AVAudioPlayer under the
 * Ambient audio session (mixes with the user's music, obeys the silent switch).
 */
interface SoundEngine {
    /** Decodes the clips. Called once at startup, off the main thread; plays before it finishes are dropped. */
    suspend fun load(clips: Map<Sfx, ByteArray>)

    fun play(sfx: Sfx)

    /** App went to the background: stop anything playing and release the audio session. */
    fun pause()

    /** App is back in the foreground. */
    fun resume()

    object None : SoundEngine {
        override suspend fun load(clips: Map<Sfx, ByteArray>) = Unit
        override fun play(sfx: Sfx) = Unit
        override fun pause() = Unit
        override fun resume() = Unit
    }
}

/** System share sheet for a result card. Android: ACTION_SEND chooser. iOS: UIActivityViewController. */
fun interface ShareSheet {
    fun shareText(text: String)
}

/**
 * The store's own rating card. Android: Play In-App Review. iOS: SKStoreReviewController.
 * The OS rations it and may show nothing, so callers never wait on it or explain it.
 */
fun interface ReviewPrompt {
    fun request()
}

/** Haptics that respect the user's setting, read at the time of each call. */
class GatedHaptics(private val engine: HapticEngine, private val enabled: () -> Boolean) : HapticEngine {
    override fun perform(haptic: Haptic) {
        if (enabled()) engine.perform(haptic)
    }
}

/** Sounds that respect the user's setting (off by default), read at the time of each call. */
class GatedSound(private val engine: SoundEngine, private val enabled: () -> Boolean) : SoundEngine by engine {
    override fun play(sfx: Sfx) {
        if (enabled()) engine.play(sfx)
    }
}

/**
 * System UI around the app. While a game runs the app asks for immersive mode: on iOS
 * the home indicator hides and edge swipes (home, Control Center, Notification Center)
 * need a second swipe, so a fast swipe in a game does not leave the app.
 */
fun interface SystemChrome {
    fun setImmersive(on: Boolean)
}
