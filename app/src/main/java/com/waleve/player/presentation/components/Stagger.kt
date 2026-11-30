package com.waleve.player.presentation.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Cards and rows rise in one after another when a screen opens (or new results arrive).
 * Only what shows up in the first moment animates; scrolling later never replays it.
 */
class StaggerState {
    internal val created = SystemClock.uptimeMillis()
    internal var count = 0
    internal val seen = HashSet<Any>()
}

/** Optional override (e.g. fresh search results); otherwise each screen gets its own state. */
val LocalStagger = compositionLocalOf<StaggerState?> { null }

/** One state per screen instance (nav back-stack entry), so going back or switching tabs never replays. */
private object StaggerRegistry {
    private val map = object : LinkedHashMap<String, StaggerState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, StaggerState>?) = size > 40
    }
    fun of(id: String): StaggerState = synchronized(map) { map.getOrPut(id) { StaggerState() } }
}

@Composable
private fun currentStagger(): StaggerState? {
    LocalStagger.current?.let { return it }
    val owner = androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current
    val id = (owner as? androidx.navigation.NavBackStackEntry)?.id ?: return null
    return remember(id) { StaggerRegistry.of(id) }
}

/** A LazyColumn item that rises in after the one before it. */
fun androidx.compose.foundation.lazy.LazyListScope.staggerItem(
    key: String,
    content: @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Unit,
) = item(key = key) {
    val scope = this
    androidx.compose.foundation.layout.Box(Modifier.staggerIn(key)) { scope.content() }
}

/** Fade + rise in, a little after the item before it. [key] = something unique for this item. */
@Composable
fun Modifier.staggerIn(key: Any): Modifier {
    val state = currentStagger() ?: return this
    val delayMs = remember(state, key) {
        if (key in state.seen || SystemClock.uptimeMillis() - state.created > 900) -1L
        else {
            state.seen += key
            (state.count++).coerceAtMost(12) * 40L
        }
    }
    if (delayMs < 0) return this
    val anim = remember(state, key) { Animatable(0f) }
    LaunchedEffect(state, key) {
        delay(delayMs)
        anim.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 240f))
    }
    return this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 22.dp.toPx()
    }
}
