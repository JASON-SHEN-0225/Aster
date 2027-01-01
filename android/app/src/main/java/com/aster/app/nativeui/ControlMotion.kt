package com.aster.app.nativeui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun recoilSpring(amount: Float) =
    spring<Float>(dampingRatio = .90f - .42f * abs(amount), stiffness = 690f)

internal fun recoilVelocity(amount: Float) = amount * 43f

/** A separate, interruptible spring carries a stopped lens past the finger and back. */
@Stable
internal class ControlMotion(private val scope: CoroutineScope) {
    private val samples = DragDynamics()
    private val drift = Animatable(0f)
    private var pendingStop: Job? = null
    private var rebound: Job? = null
    var speed by mutableFloatStateOf(0f)
        private set
    val displacement: Float get() = drift.value.coerceIn(-1f, 1f)

    fun begin(position: Float, time: Long) {
        cancel()
        samples.begin(position, time)
    }

    fun move(position: Float, time: Long) {
        pendingStop?.cancel()
        val before = speed
        val impulse = samples.move(position, time)
        speed = samples.velocity
        if (before * speed < 0f) settle()
        kick(impulse)
        // A stationary finger stops producing move events.
        pendingStop = scope.launch {
            delay(36)
            kick(samples.stop(time + 36))
            speed = 0f
        }
    }

    fun release(time: Long): Float {
        pendingStop?.cancel()
        val launchSpeed = samples.releaseVelocity(time)
        kick(samples.stop(time))
        speed = 0f
        return launchSpeed
    }

    fun cancel() {
        pendingStop?.cancel()
        speed = 0f
        settle()
    }

    private fun settle() {
        rebound?.cancel()
        rebound = scope.launch { drift.snapTo(0f) }
    }

    private fun kick(amount: Float) {
        if (abs(amount) < .045f) return
        rebound?.cancel()
        rebound = scope.launch {
            drift.animateTo(
                0f, recoilSpring(amount), initialVelocity = recoilVelocity(amount),
            )
        }
    }
}

@Composable
internal fun rememberControlMotion(): ControlMotion {
    val scope = rememberCoroutineScope()
    return remember(scope) { ControlMotion(scope) }
}

/** A short sweep starts at contact even when a quick tap is shorter than one frame. */
@Composable
internal fun Modifier.pressLight(source: InteractionSource, tint: Color): Modifier {
    val phase = remember { Animatable(1f) }
    var origin by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(source) {
        source.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    origin = interaction.pressPosition.x
                    phase.snapTo(0f)
                    phase.animateTo(.42f, tween(145, easing = LinearOutSlowInEasing))
                }
                is PressInteraction.Release -> phase.animateTo(1f, tween(350))
                is PressInteraction.Cancel -> phase.animateTo(1f, tween(100))
            }
        }
    }
    return drawWithContent {
        val t = phase.value
        if (t < 1f && size.width > 0f) {
            val x = if (origin.isFinite()) origin.coerceIn(0f, size.width) else size.width / 2
            val center = Offset(x + (size.width - x) * t * t, size.height * (.25f + t * .5f))
            val radius = size.width * (.22f + .84f * t)
            drawRect(Brush.radialGradient(
                listOf(tint.copy(alpha = .26f * (1f - t)), tint.copy(alpha = 0f)), center, radius,
            ))
        }
        drawContent()
    }
}
