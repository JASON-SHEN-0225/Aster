package com.aster.app.nativeui

import kotlin.math.abs
import kotlin.math.roundToInt

/** Velocity is measured in slots/second. Slot 2 is an action, never a drag destination. */
internal fun landingSlot(position: Float, velocity: Float): Int {
    val predicted = position + (velocity * .055f).coerceIn(-.62f, .62f)
    val slot = predicted.roundToInt().coerceIn(0, 4)
    return if (slot != 2) slot else if (predicted < 2f || (predicted == 2f && velocity < 0f)) 1 else 3
}

internal fun lensStretch(speed: Float) = (abs(speed) / 13f).coerceIn(0f, 1f)
