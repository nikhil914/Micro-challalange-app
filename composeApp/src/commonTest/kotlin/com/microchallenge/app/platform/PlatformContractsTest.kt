package com.microchallenge.app.platform

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlatformContractsTest {
    @Test fun composeHapticTypesMapToNativeStrengths() {
        assertEquals(Haptic.Heavy, HapticFeedbackBridge.map(HapticFeedbackType.LongPress))
        assertEquals(Haptic.Selection, HapticFeedbackBridge.map(HapticFeedbackType.TextHandleMove))
        assertEquals(Haptic.Success, HapticFeedbackBridge.map(HapticFeedbackType.Confirm))
        assertEquals(Haptic.Error, HapticFeedbackBridge.map(HapticFeedbackType.Reject))
    }

    @Test fun launchActionParsesShortcutIdsAndTypes() {
        assertEquals(LaunchAction.Daily, LaunchAction.parse("daily"))
        assertEquals(LaunchAction.Daily, LaunchAction.parse("com.microchallenge.app.daily"))
        assertEquals(LaunchAction.Stats, LaunchAction.parse("com.microchallenge.app.STATS"))
        assertNull(LaunchAction.parse("android.intent.action.MAIN"))
        assertNull(LaunchAction.parse(null))
    }

    @Test fun launchActionsDeliverOnce() {
        val actions = LaunchActions()
        actions.post(null)
        assertNull(actions.take())
        actions.post(LaunchAction.Stats)
        assertEquals(LaunchAction.Stats, actions.pending.value)
        assertEquals(LaunchAction.Stats, actions.take())
        assertNull(actions.take())
    }

    @Test fun gatedHapticsFollowTheSettingAtCallTime() {
        val fired = mutableListOf<Haptic>()
        var on = false
        val record: (Haptic) -> Unit = { h -> fired += h }
        val haptics = GatedHaptics(record.asEngine()) { on }
        haptics.perform(Haptic.Light)
        on = true
        haptics.perform(Haptic.Success)
        assertEquals(listOf(Haptic.Success), fired)
    }

    @Test fun gatedSoundOnlyGatesPlay() {
        val log = mutableListOf<String>()
        val engine = object : SoundEngine {
            override suspend fun load(clips: Map<Sfx, ByteArray>) { log += "load" }
            override fun play(sfx: Sfx) { log += "play ${sfx.file}" }
            override fun pause() { log += "pause" }
            override fun resume() { log += "resume" }
        }
        var on = false
        val sound = GatedSound(engine) { on }
        sound.play(Sfx.Tap)
        sound.pause()
        on = true
        sound.play(Sfx.Correct)
        assertEquals(listOf("pause", "play correct"), log)
    }

    @Test fun everySfxPointsAtABundledWav() {
        assertTrue(Sfx.entries.all { it.path == "files/sfx/${it.file}.wav" })
        assertEquals(Sfx.entries.size, Sfx.entries.map { it.file }.toSet().size)
    }

    private fun ((Haptic) -> Unit).asEngine() = object : HapticEngine {
        override fun perform(haptic: Haptic) = this@asEngine(haptic)
    }
}
