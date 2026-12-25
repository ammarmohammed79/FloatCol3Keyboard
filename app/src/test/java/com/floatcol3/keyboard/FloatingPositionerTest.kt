package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.FloatingPositioner
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingPositionerTest {

    @Test
    fun clampsOutOfBoundsCoordinatesInsideContainer() {
        val pt = FloatingPositioner.clamp(
            x = -200f,
            y = 5000f,
            panelWidth = 400,
            panelHeight = 900,
            containerWidth = 1080,
            containerHeight = 2400,
            marginPx = 16
        )
        assertEquals(16f, pt.x, 0.01f)
        assertEquals(1484f, pt.y, 0.01f)
    }

    @Test
    fun snapsToNearestEdgeWhenWithinThreshold() {
        val snappedLeft = FloatingPositioner.snapToEdge(
            x = 40f,
            y = 500f,
            panelWidth = 400,
            panelHeight = 800,
            containerWidth = 1080,
            containerHeight = 2400,
            marginPx = 16,
            snapThresholdPx = 50
        )
        assertEquals(16f, snappedLeft.x, 0.01f)

        val snappedRight = FloatingPositioner.snapToEdge(
            x = 640f,
            y = 500f,
            panelWidth = 400,
            panelHeight = 800,
            containerWidth = 1080,
            containerHeight = 2400,
            marginPx = 16,
            snapThresholdPx = 50
        )
        assertEquals(664f, snappedRight.x, 0.01f)
    }
}
