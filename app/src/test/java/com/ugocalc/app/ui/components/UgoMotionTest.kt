package com.ugocalc.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UgoMotionTest {

    @Test
    fun `clampStaggerDelayMs handles negative, zero, normal, and capped indices`() {
        assertEquals(0L, UgoMotion.clampStaggerDelayMs(-5))
        assertEquals(0L, UgoMotion.clampStaggerDelayMs(0))
        assertEquals(42L, UgoMotion.clampStaggerDelayMs(1))
        assertEquals(126L, UgoMotion.clampStaggerDelayMs(3))
        assertEquals(252L, UgoMotion.clampStaggerDelayMs(6))
        // Indici molto alti restano cappati per mantenere istantanee le liste lunghe
        assertEquals(252L, UgoMotion.clampStaggerDelayMs(50))
        assertEquals(100L, UgoMotion.clampStaggerDelayMs(10, stepMs = 25, maxSteps = 4))
    }

    @Test
    fun `easing curves map 0 to 0, 1 to 1, and remain monotonic across unit interval`() {
        val curves = listOf(
            UgoMotion.iOSNavCurve,
            UgoMotion.FluidDecelerate,
            UgoMotion.FluidStandard,
            UgoMotion.FluidExit,
        )
        for (curve in curves) {
            assertEquals(0f, curve.transform(0f), 1e-4f)
            assertEquals(1f, curve.transform(1f), 1e-4f)
            var prev = 0f
            for (step in 1..20) {
                val t = step / 20f
                val value = curve.transform(t)
                assertTrue("Curve should be monotonically non-decreasing at t=$t", value >= prev - 1e-4f)
                assertTrue("Curve value should stay within [0, 1] at t=$t", value in -1e-4f..1.0001f)
                prev = value
            }
        }
    }

    @Test
    fun `spring specs are positively damped and responsive`() {
        val springs = listOf(
            UgoMotion.snappySpring<Float>(),
            UgoMotion.fluidSpring<Float>(),
            UgoMotion.bouncySpring<Float>(),
            UgoMotion.gentleSpring<Float>(),
        )
        for (spec in springs) {
            assertTrue("Damping ratio must be positive and <= 1.0", spec.dampingRatio in 0.5f..1.0f)
            assertTrue("Stiffness must be strictly positive", spec.stiffness > 0f)
        }
        assertEquals(1.0f, UgoMotion.sizeSpring().dampingRatio, 1e-4f)
    }
}
