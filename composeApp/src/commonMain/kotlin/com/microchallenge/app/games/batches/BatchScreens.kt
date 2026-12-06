package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.core.challenges.ChallengeSession

/** Draws a game added in one of the batches. Returns false when no batch knows [session]. */
@Composable
fun BatchGameScreen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean {
    if (Batch01Screen(session, elapsedMs, onInput)) return true
    if (Batch02Screen(session, elapsedMs, onInput)) return true
    if (Batch03Screen(session, elapsedMs, onInput)) return true
    if (Batch04Screen(session, elapsedMs, onInput)) return true
    if (Batch05Screen(session, elapsedMs, onInput)) return true
    if (Batch06Screen(session, elapsedMs, onInput)) return true
    if (Batch07Screen(session, elapsedMs, onInput)) return true
    if (Batch08Screen(session, elapsedMs, onInput)) return true
    if (Batch09Screen(session, elapsedMs, onInput)) return true
    if (Batch10Screen(session, elapsedMs, onInput)) return true
    return false
}
