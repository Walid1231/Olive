package com.waleve.player.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * A header part that slides away as the list below scrolls up, and comes back when you
 * pull down at the top of the list. Put [connection] on a parent with Modifier.nestedScroll.
 */
@Stable
class CollapseState {
    /** How far the header has slid away, in px. Read only in layout/draw → no recomposition. */
    var offset by mutableFloatStateOf(0f)
        private set
    private var maxPx = 0f

    /** 0 = fully open, 1 = fully tucked away. */
    val fraction: Float get() = if (maxPx > 0f) (offset / maxPx).coerceIn(0f, 1f) else 0f

    internal fun setMax(px: Float) {
        maxPx = px
        if (offset > px) offset = px
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y >= 0f || maxPx <= 0f) return Offset.Zero
            // Finger moving up: tuck the header away before the list scrolls
            val next = (offset - available.y).coerceIn(0f, maxPx)
            val used = next - offset
            offset = next
            return Offset(0f, -used)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f || offset <= 0f) return Offset.Zero
            // The list is back at the top and you keep pulling: bring the header back
            val next = (offset - available.y).coerceIn(0f, maxPx)
            val used = offset - next
            offset = next
            return Offset(0f, used)
        }
    }
}

@Composable
fun rememberCollapseState(): CollapseState = remember { CollapseState() }

/** Shrinks this part's height by the collapsed amount (sliding it up and fading it out). */
fun Modifier.collapsible(state: CollapseState): Modifier = this
    .clipToBounds()
    .layout { measurable, constraints ->
        val p = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        state.setMax(p.height.toFloat())
        val off = state.offset.roundToInt().coerceIn(0, p.height)
        layout(p.width, p.height - off) { p.placeRelative(0, -off) }
    }
    .graphicsLayer { alpha = 1f - state.fraction * 0.9f }
