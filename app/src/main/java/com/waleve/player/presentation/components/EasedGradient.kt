package com.waleve.player.presentation.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * A vertical fade whose alpha follows an S-curve (smoothstep) instead of a straight line.
 * A straight two-stop fade leaves a visible band where it starts and stops; the eased one
 * melts in and out. [from]/[to] are 0..1 positions; alpha goes [fromAlpha] → [toAlpha].
 */
fun easedVerticalFade(
    color: Color,
    fromAlpha: Float,
    toAlpha: Float,
    from: Float = 0f,
    to: Float = 1f,
    steps: Int = 12,
): Brush {
    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (from > 0f) stops += 0f to color.copy(alpha = fromAlpha)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val e = t * t * (3f - 2f * t)
        stops += (from + (to - from) * t) to color.copy(alpha = fromAlpha + (toAlpha - fromAlpha) * e)
    }
    if (to < 1f) stops += 1f to color.copy(alpha = toAlpha)
    return Brush.verticalGradient(*stops.toTypedArray())
}
