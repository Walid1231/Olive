package com.waleve.player.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp

/**
 * ▶ ⇄ ⏸ that morphs: each half of the triangle slides and squares off into one pause bar.
 * [playing] = true shows pause (the action you'd take).
 */
@Composable
fun PlayPauseIcon(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "playPause",
    )
    val path = remember { Path() }
    Canvas(modifier.semantics { contentDescription = if (playing) "Pause" else "Play" }) {
        val w = size.width
        val h = size.height
        fun p(play: Offset, pause: Offset) = Offset(lerp(play.x, pause.x, t) * w, lerp(play.y, pause.y, t) * h)
        // Play (nudged right so it looks centred): (0.30,0.17) (0.30,0.83) (0.86,0.50), split at x = 0.58
        // Pause: two bars 0.22–0.42 and 0.58–0.78, from y 0.18 to 0.82
        path.reset()
        // left half of ▶  ⇄  left bar
        p(Offset(0.30f, 0.17f), Offset(0.22f, 0.18f)).let { path.moveTo(it.x, it.y) }
        p(Offset(0.58f, 0.335f), Offset(0.42f, 0.18f)).let { path.lineTo(it.x, it.y) }
        p(Offset(0.58f, 0.665f), Offset(0.42f, 0.82f)).let { path.lineTo(it.x, it.y) }
        p(Offset(0.30f, 0.83f), Offset(0.22f, 0.82f)).let { path.lineTo(it.x, it.y) }
        path.close()
        // right half of ▶ (a sliver to the tip)  ⇄  right bar
        p(Offset(0.58f, 0.335f), Offset(0.58f, 0.18f)).let { path.moveTo(it.x, it.y) }
        p(Offset(0.86f, 0.50f), Offset(0.78f, 0.18f)).let { path.lineTo(it.x, it.y) }
        p(Offset(0.86f, 0.50f), Offset(0.78f, 0.82f)).let { path.lineTo(it.x, it.y) }
        p(Offset(0.58f, 0.665f), Offset(0.58f, 0.82f)).let { path.lineTo(it.x, it.y) }
        path.close()
        drawPath(path, color, style = Fill)
        // A thin round-joined outline softens the corners
        drawPath(path, color, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
    }
}
