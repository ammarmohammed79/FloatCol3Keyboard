package com.floatcol3.keyboard.engine

import kotlin.math.max
import kotlin.math.min

/**
 * Computes clamped floating coordinates and optional edge-snapping
 * for the vertical 3-column floating keyboard window.
 */
object FloatingPositioner {

    data class Point(val x: Float, val y: Float)

    fun clamp(
        x: Float,
        y: Float,
        panelWidth: Int,
        panelHeight: Int,
        containerWidth: Int,
        containerHeight: Int,
        marginPx: Int = 0
    ): Point {
        val minX = marginPx.toFloat()
        val minY = marginPx.toFloat()
        val maxX = max(minX, (containerWidth - panelWidth - marginPx).toFloat())
        val maxY = max(minY, (containerHeight - panelHeight - marginPx).toFloat())
        return Point(
            x = min(max(x, minX), maxX),
            y = min(max(y, minY), maxY)
        )
    }

    /**
     * Snaps X to the nearest screen edge (left or right) when within [snapThresholdPx]
     * or when [alwaysSnap] is enabled.
     */
    fun snapToEdge(
        x: Float,
        y: Float,
        panelWidth: Int,
        panelHeight: Int,
        containerWidth: Int,
        containerHeight: Int,
        marginPx: Int,
        snapThresholdPx: Int = 48,
        alwaysSnap: Boolean = false
    ): Point {
        val clamped = clamp(x, y, panelWidth, panelHeight, containerWidth, containerHeight, marginPx)
        val leftEdge = marginPx.toFloat()
        val rightEdge = max(leftEdge, (containerWidth - panelWidth - marginPx).toFloat())

        val distLeft = clamped.x - leftEdge
        val distRight = rightEdge - clamped.x

        val snappedX = when {
            alwaysSnap -> if (distLeft <= distRight) leftEdge else rightEdge
            distLeft <= snapThresholdPx -> leftEdge
            distRight <= snapThresholdPx -> rightEdge
            else -> clamped.x
        }
        return Point(snappedX, clamped.y)
    }

    /**
     * Default docked position: right side, vertically centered-lower for comfortable thumb reach.
     */
    fun defaultPosition(
        panelWidth: Int,
        panelHeight: Int,
        containerWidth: Int,
        containerHeight: Int,
        marginPx: Int
    ): Point {
        val targetX = (containerWidth - panelWidth - marginPx).toFloat()
        val targetY = (containerHeight - panelHeight - marginPx * 2).toFloat()
        return clamp(targetX, targetY, panelWidth, panelHeight, containerWidth, containerHeight, marginPx)
    }
}
