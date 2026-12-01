package com.microchallenge.core.engine

/** JVM time source, for desktop runs and JVM tools. */
object SystemClockJvm : Clock {
    override fun monotonicMs(): Long = System.nanoTime() / 1_000_000
    override fun wallMs(): Long = System.currentTimeMillis()
}
