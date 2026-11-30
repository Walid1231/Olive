package com.waleve.player.presentation.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.waleve.player.presentation.theme.GlassMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** What the floating player + tab bar blur (the screen content and the cover backdrop). */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** Height of the mini player + tab bar floating over the screen. */
val LocalBarInset = compositionLocalOf { 0.dp }

/** Space under the last item so it can scroll up above the floating player + tab bar. */
val barInset: Dp
    @Composable @ReadOnlyComposable get() = LocalBarInset.current

/** Real frosted glass needs Android 12+; older phones keep the plain see-through glass. */
val frostedAvailable: Boolean
    @Composable @ReadOnlyComposable get() = Build.VERSION.SDK_INT >= 31 && LocalHazeState.current != null

/** Frosted glass: whatever scrolls behind is blurred, like Apple Music's bars. */
@Composable
fun Modifier.frosted(shape: Shape): Modifier {
    val state = LocalHazeState.current ?: return this
    if (Build.VERSION.SDK_INT < 31) return this
    val dark = GlassMode.dark
    val style = remember(dark) {
        HazeStyle(
            backgroundColor = if (dark) Color(0xFF10131D) else Color(0xFFF0F2F8),
            tint = HazeTint(if (dark) Color(0xFF141927).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.50f)),
            blurRadius = 28.dp,
            noiseFactor = 0.05f,
        )
    }
    return this.clip(shape).hazeEffect(state, style)
}
