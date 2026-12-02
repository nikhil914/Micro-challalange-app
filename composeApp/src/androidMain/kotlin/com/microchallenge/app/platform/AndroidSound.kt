package com.microchallenge.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * SoundPool for low-latency effects. SoundPool loads from files, so the bundled WAV
 * bytes are written once to the cache directory. Game audio attributes keep it on
 * the media volume and let it mix with other apps.
 */
class AndroidSound(private val context: Context) : SoundEngine {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    @Volatile private var ids: Map<Sfx, Int> = emptyMap()

    override suspend fun load(clips: Map<Sfx, ByteArray>) {
        val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
        ids = withContext(Dispatchers.IO) {
            clips.mapValues { (sfx, bytes) ->
                val file = File(dir, "${sfx.file}.wav")
                if (file.length() != bytes.size.toLong()) file.writeBytes(bytes)
                pool.load(file.path, 1)
            }
        }
    }

    override fun play(sfx: Sfx) {
        val id = ids[sfx] ?: return
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    override fun pause() = pool.autoPause()

    override fun resume() = pool.autoResume()
}
