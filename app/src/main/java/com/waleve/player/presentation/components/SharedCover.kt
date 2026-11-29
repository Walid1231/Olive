package com.waleve.player.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** The app-wide shared-transition scope (set around the whole UI). */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The enter/exit animation of the screen part that shows a cover (mini player / Now Playing). */
val LocalCoverScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** The cover flies between the mini player and Now Playing. No-op when there's nothing to fly to. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val scope = LocalCoverScope.current ?: return this
    return with(shared) {
        this@sharedCover.sharedElement(
            rememberSharedContentState(key = "now_playing_cover"),
            animatedVisibilityScope = scope,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) },
        )
    }
}
