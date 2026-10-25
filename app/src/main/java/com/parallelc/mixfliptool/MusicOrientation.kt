package com.parallelc.mixfliptool

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal fun musicCoverGravity(y: Float, z: Float, hingeDegrees: Float): Pair<Float, Float> {
    val hinge = Math.toRadians(hingeDegrees.toDouble())
    return (-cos(hinge) * y + sin(hinge) * z).toFloat() to
        (sin(hinge) * y + cos(hinge) * z).toFloat()
}

internal fun musicVerticalOffset(top: Float, bottom: Float, height: Float, progress: Float): Float =
    (height - top - bottom) * progress

internal fun musicSwipeCommand(dx: Float, inverted: Boolean): String {
    val visibleDx = if (inverted) -dx else dx
    return if (visibleDx < 0f) "next" else "previous"
}

internal fun musicButtonCommand(command: String, inverted: Boolean): String =
    if (!inverted) command else when (command) {
        "previous" -> "next"
        "next" -> "previous"
        else -> command
    }

internal class MusicOrientation {
    var degrees = 0
        private set
    private var candidate = 0
    private var candidateSince = 0L

    fun update(x: Float, y: Float, z: Float, displayQuarterTurns: Int, now: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        val planar = sqrt(x * x + y * y)
        if (!magnitude.isFinite() || magnitude !in 7f..12f || planar < 4.5f) {
            candidate = degrees
            return false
        }
        val angle = ((Math.toDegrees(atan2(x.toDouble(), y.toDouble())) - displayQuarterTurns * 90 + 360) % 360).toFloat()
        val nearest = (angle / 90).roundToInt() * 90 % 360
        val distance = abs((angle - nearest + 540) % 360 - 180)
        // Keep the last orientation near diagonals and require a settled pose before relayout.
        if (nearest % 180 != 0 || distance > 30f || nearest == degrees) {
            candidate = degrees
            return false
        }
        if (candidate != nearest) {
            candidate = nearest
            candidateSince = now
        } else if (now - candidateSince >= 400L) {
            degrees = nearest
            return true
        }
        return false
    }
}
