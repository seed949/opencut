package com.zaitxcode.opencut.core.render

import com.zaitxcode.opencut.core.model.Adjustment
import com.zaitxcode.opencut.core.model.Clip
import com.zaitxcode.opencut.core.model.CurvePoint
import com.zaitxcode.opencut.core.model.SpeedSpec
import org.junit.Assert.assertEquals
import org.junit.Test

/** Speed ramp math (Fase 2, 8 Des 2026): trapezoid integral of the curve. */
class RenderRampTest {

    private val rampUp = SpeedSpec(
        mode = "ramp",
        curvePoints = listOf(CurvePoint(0f, 0.5f), CurvePoint(1f, 2f)),
    )

    @Test
    fun rampUpAverageSpeedIs125() {
        assertEquals(1.25, averageRampSpeed(rampUp), 0.001)
    }

    @Test
    fun rampUpIntegralAtHalfIs04375() {
        // Speed at t=0.5 is 1.25; trapezoid 0..0.5: (0.5 + 1.25) / 2 * 0.5.
        assertEquals(0.4375, integrateRamp(rampUp, 0.5), 0.001)
    }

    @Test
    fun rampUpIntegralStartsAtZeroAndEndsAtAverage() {
        assertEquals(0.0, integrateRamp(rampUp, 0.0), 0.001)
        assertEquals(1.25, integrateRamp(rampUp, 1.0), 0.001)
    }

    @Test
    fun sourceTimeUsConsumesWholeSourceOverTarget() {
        val layer = RenderLayer(
            segmentId = "s",
            materialId = "m",
            kind = LayerKind.VIDEO,
            uri = "",
            content = "",
            clip = Clip(),
            adjustment = Adjustment(),
            filter = null,
            sourceStartUs = 0L,
            sourceDurationUs = 10_000_000L,
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetStartUs = 0L,
            targetDurationUs = 8_000_000L,
            speed = 1f,
            speedSpec = rampUp,
        )
        // 10 s of source over an 8 s target (10 / 1.25).
        assertEquals(0L, layer.sourceTimeUs(0L))
        assertEquals(10_000_000L, layer.sourceTimeUs(8_000_000L))
        // Halfway through the 8 s target only 0.4375 * 8 s = 3.5 s of source
        // has played (the ramp starts slow).
        assertEquals(3_500_000L, layer.sourceTimeUs(4_000_000L))
    }

    @Test
    fun sourceTimeUsIsLinearWithoutRamp() {
        val layer = RenderLayer(
            segmentId = "s",
            materialId = "m",
            kind = LayerKind.VIDEO,
            uri = "",
            content = "",
            clip = Clip(),
            adjustment = Adjustment(),
            filter = null,
            sourceStartUs = 1_000_000L,
            sourceDurationUs = 10_000_000L,
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetStartUs = 0L,
            targetDurationUs = 5_000_000L,
            speed = 2f,
        )
        assertEquals(1_000_000L, layer.sourceTimeUs(0L))
        assertEquals(5_000_000L, layer.sourceTimeUs(2_000_000L))
    }
}
