package com.microchallenge.app.platform

import com.microchallenge.core.store.InMemoryStore
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdatesTest {
    @Test fun versionsCompareNumerically() {
        assertTrue(isNewerVersion("0.10.0", "0.9.2"))
        assertTrue(isNewerVersion("1.0", "0.9.9"))
        assertTrue(isNewerVersion("0.9.2.1", "0.9.2"))
        assertFalse(isNewerVersion("0.9.2", "0.9.2"))
        assertFalse(isNewerVersion("0.9.2", "0.9.2.0"))
        assertFalse(isNewerVersion("0.9.1", "0.9.2"))
    }

    @Test fun laterSnoozesTheSameVersion() {
        var now = 1_000L
        val gate = UpdatePromptGate(InMemoryStore(), { now }, snoozeMs = 100)
        val v1 = UpdateState.Available("1.0.0")
        assertTrue(gate.shouldOffer(v1))
        gate.snooze(v1)
        assertFalse(gate.shouldOffer(v1))
        now += 99
        assertFalse(gate.shouldOffer(v1))
        now += 1
        assertTrue(gate.shouldOffer(v1))
    }

    @Test fun aNewerVersionIsOfferedRightAway() {
        val gate = UpdatePromptGate(InMemoryStore(), { 5_000L })
        gate.snooze(UpdateState.Available("1.0.0"))
        assertTrue(gate.shouldOffer(UpdateState.Available("1.1.0")))
        assertFalse(gate.shouldOffer(UpdateState.Available("1.0.0")))
    }
}
