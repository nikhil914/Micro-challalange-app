package com.microchallenge.core.text

import kotlin.math.abs
import kotlin.math.floor

/**
 * Rounds to the nearest whole number, halves up, exactly like `java.lang.Math.round(double)`.
 * Kept so scores and ratings stay identical to the JVM-only build.
 */
fun roundHalfUp(value: Double): Long = floor(value + 0.5).toLong()

/**
 * Formats [value] with exactly [decimals] digits after the point and a '.' separator,
 * like `String.format(Locale.US, "%.Nf", value)`, without JVM APIs.
 */
fun formatFixed(value: Double, decimals: Int): String {
    require(decimals >= 0) { "decimals must be >= 0" }
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = roundHalfUp(abs(value) * factor)
    val whole = scaled / factor
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    if (decimals == 0) return "$sign$whole"
    val frac = (scaled % factor).toString().padStart(decimals, '0')
    return "$sign$whole.$frac"
}

fun formatFixed(value: Float, decimals: Int): String = formatFixed(value.toDouble(), decimals)
