package com.aster.app.nativeui

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DragDynamicsTest {
    private fun moving(speed: Float, step: Int = 8) = DragDynamics().apply {
        begin(0f, 0)
        for (time in step..144 step step) move(speed * time / 1000f, time.toLong())
    }

    @Test fun steadyDragDoesNotGenerateImpulse() {
        val drag = moving(5f)
        assertEquals(0f, drag.move(.76f, 152))
        assertEquals(0f, drag.move(.8f, 160))
        assertEquals(0f, moving(.8f).stop(160))
    }

    @Test fun abruptStopHasMoreMomentumThanGradualBraking() {
        val fast = moving(10f).move(1.44f, 152)
        val smooth = moving(10f)
        var position = 1.44f
        var largest = 0f
        for (i in 1..20) {
            position += (10f - i * .5f) * .016f
            largest = maxOf(largest, abs(smooth.move(position, 144L + i * 16)))
        }
        assertTrue(fast > .65f && largest < fast / 3)
        assertTrue(abs(smooth.stop(480)) < .10f)
    }

    @Test fun stopWhileHoldingIsSignedAndConsumedOnlyOnce() {
        val left = moving(-9f)
        assertEquals(-moving(9f).stop(180), left.stop(180), .001f)
        assertEquals(0f, left.stop(184))
        assertEquals(0f, left.releaseVelocity(184))
    }

    @Test fun flickExpiresAndReversalDoesNotKickForward() {
        val drag = moving(12f)
        assertTrue(drag.releaseVelocity(146) > 10f)
        assertEquals(0f, drag.releaseVelocity(205))
        assertEquals(0f, drag.move(1.5f, 152))
        assertTrue(drag.velocity < 0f)
    }

    @Test fun springMovesFromRestAndReturnsToTheFinger() {
        fun value(impulse: Float, ms: Long) = TargetBasedAnimation(
            animationSpec = recoilSpring(impulse),
            typeConverter = Float.VectorConverter,
            initialValue = 0f,
            targetValue = 0f,
            initialVelocityVector = AnimationVector1D(recoilVelocity(impulse)),
        ).getValueFromNanos(ms * 1_000_000L)

        val fast = moving(12f).stop(180)
        val slow = moving(2f).stop(180)
        assertTrue(value(fast, 46) in .55f..1f)
        assertTrue(abs(value(slow, 46)) < .1f)
        assertEquals(-value(fast, 46), value(-fast, 46), .001f)
        assertEquals(0f, value(fast, 600), .001f)
    }

    @Test fun samplingRateAndOutliers() {
        assertEquals(moving(9f, 16).stop(180), moving(9f, 8).stop(180), .015f)
        val drag = moving(1f)
        assertEquals(0f, drag.move(200f, 144))
        drag.move(200f, 152)
        assertTrue(abs(drag.stop(170)) <= 1f)
        drag.begin(0f, 220)
        assertEquals(0f, drag.releaseVelocity(221))
    }
}
