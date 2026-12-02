package com.microchallenge.app.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.create

/**
 * AVAudioPlayer per effect, two voices each so quick repeats overlap. The Ambient
 * session category mixes with the user's music and respects the silent switch.
 */
@OptIn(ExperimentalForeignApi::class)
class IosSound : SoundEngine {
    private var voices: Map<Sfx, List<AVAudioPlayer>> = emptyMap()
    private var paused = false

    override suspend fun load(clips: Map<Sfx, ByteArray>) {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)
        session.setActive(true, error = null)
        voices = clips.mapValues { (_, bytes) ->
            val data = bytes.toNSData()
            List(VOICES) {
                AVAudioPlayer(data = data, error = null).also { it.prepareToPlay() }
            }
        }
    }

    override fun play(sfx: Sfx) {
        if (paused) return
        val players = voices[sfx] ?: return
        val player = players.firstOrNull { !it.playing } ?: players.first()
        player.currentTime = 0.0
        if (!player.play()) {
            // A phone call, Siri or another app's audio can end our session without the
            // app going to the background. Reactivate it and try once more.
            AVAudioSession.sharedInstance().setActive(true, error = null)
            player.play()
        }
    }

    override fun pause() {
        paused = true
        voices.values.flatten().forEach { it.stop() }
        AVAudioSession.sharedInstance().setActive(false, error = null)
    }

    override fun resume() {
        paused = false
        AVAudioSession.sharedInstance().setActive(true, error = null)
    }

    private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }

    private companion object {
        const val VOICES = 2
    }
}
