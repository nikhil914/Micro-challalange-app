package com.microchallenge.app.platform

import com.microchallenge.core.engine.SystemClockJvm
import com.microchallenge.core.store.KeyValueStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.ByteArrayInputStream
import java.util.prefs.Preferences
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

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

/** javax.sound Clips, one per effect. Desktop is for development, so failures are ignored. */
class DesktopSound : SoundEngine {
    private var clips: Map<Sfx, Clip> = emptyMap()

    override suspend fun load(clips: Map<Sfx, ByteArray>) {
        this.clips = withContext(Dispatchers.IO) {
            clips.mapNotNull { (sfx, bytes) ->
                runCatching {
                    val clip = AudioSystem.getClip()
                    clip.open(AudioSystem.getAudioInputStream(ByteArrayInputStream(bytes)))
                    sfx to clip
                }.getOrNull()
            }.toMap()
        }
    }

    override fun play(sfx: Sfx) {
        val clip = clips[sfx] ?: return
        clip.stop()
        clip.framePosition = 0
        clip.start()
    }

    override fun pause() = clips.values.forEach { it.stop() }

    override fun resume() = Unit
}

/** Desktop has no share sheet: copy the text to the clipboard. */
object ClipboardShare : ShareSheet {
    override fun shareText(text: String) {
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
    }
}

fun desktopPlatformServices(): PlatformServices = PlatformServices(
    store = PreferencesStore(),
    clock = SystemClockJvm,
    sound = DesktopSound(),
    share = ClipboardShare,
)
