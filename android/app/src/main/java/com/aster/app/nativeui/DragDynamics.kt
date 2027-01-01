package com.aster.app.nativeui

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/** Positions are in thumb travel units (one tab, or 72 dp for a continuous slider). */
internal class DragDynamics {
    var velocity = 0f
        private set
    private var x = 0f
    private var time = 0L

    fun begin(position: Float, millis: Long) {
        velocity = 0f
        x = position
        time = millis
    }

    /** Return a signed, bounded visual impulse. Never feed it back into the setting. */
    fun move(position: Float, millis: Long): Float {
        val dt = millis - time
        if (dt <= 0) return 0f
        val previous = velocity
        val sample = ((position - x) * 1000f / dt).coerceIn(-24f, 24f)
        time = millis
        x = position
        val weight = 1f - exp(-dt / 20f)
        val reversal = previous * sample < 0f && abs(sample) > 1f
        velocity = if (reversal) sample * weight else previous + weight * (sample - previous)
        if (reversal || dt > 65) return 0f
        val loss = abs(previous) - abs(sample)
        if (loss <= 1.5f || abs(sample) > abs(previous) * .63f) return 0f
        velocity = sample
        return impulse(previous.sign * loss, dt)
    }

    fun stop(millis: Long): Float {
        val previous = velocity
        velocity = 0f
        return impulse(previous, (millis - time).coerceAtLeast(1L))
    }

    fun releaseVelocity(millis: Long): Float =
        velocity * (1f - (millis - time).coerceAtLeast(0L) / 52f).coerceIn(0f, 1f)

    private fun impulse(speed: Float, dt: Long): Float {
        val energy = ((abs(speed) - 1.2f) / 11f).coerceIn(0f, 1f)
        val abruptness = (36f / dt).coerceIn(0f, 1f)
        return speed.sign * energy * abruptness
    }
}
