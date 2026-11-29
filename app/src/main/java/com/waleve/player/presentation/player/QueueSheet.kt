package com.waleve.player.presentation.player

import android.content.Context
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.waleve.player.domain.model.PlayerState
import com.waleve.player.domain.model.Song
import com.waleve.player.presentation.components.Artwork
import com.waleve.player.presentation.components.springClick
import com.waleve.player.presentation.theme.GlassAccent
import com.waleve.player.presentation.theme.GlassDanger
import com.waleve.player.presentation.theme.GlassInk
import com.waleve.player.presentation.theme.GlassPanel
import com.waleve.player.presentation.theme.GlassSub
import com.waleve.player.service.PlaybackController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** "Play next" / "Add to queue" from any song menu, without a ViewModel. */
object QueueActions {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps { fun playbackController(): PlaybackController }

    private fun controller(context: Context) =
        EntryPointAccessors.fromApplication(context.applicationContext, Deps::class.java).playbackController()

    fun playNext(context: Context, song: Song) = controller(context).playNext(song)
    fun addToQueue(context: Context, song: Song) = controller(context).addToQueue(song)
}

private val ROW_HEIGHT = 64.dp

/**
 * Up next: tap to jump, hold ≡ and drag to reorder, swipe sideways to remove.
 * For an audiobook it's the chapter list (in order, no reordering).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    playerState: PlayerState,
    controller: PlaybackController,
    onDismiss: () -> Unit,
) {
    val isBook = playerState.currentSong?.isAudiobook == true
    // Local copy so drags feel instant; the player gets one move when you let go.
    // uid = the song's place in the queue when it was copied (unique even if a song is queued twice).
    val items = remember { mutableStateListOf<QItem>() }
    var dragUid by remember { mutableStateOf<Int?>(null) }
    var dragFrom by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playerState.queue) {
        if (dragUid == null) { items.clear(); items.addAll(playerState.queue.mapIndexed { i, s -> QItem(i, s) }) }
    }

    val current = playerState.currentIndex
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { if (current > 0) listState.scrollToItem((current - 1).coerceAtLeast(0)) }
    val rowPx = with(LocalDensity.current) { ROW_HEIGHT.toPx() }
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = GlassPanel,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isBook) "Chapters" else "Up next", color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text(
                        if (isBook) "${items.size} chapters · tap one to jump there"
                        else "${items.size} songs · hold ≡ to move · swipe to remove",
                        color = GlassSub, fontSize = 12.sp,
                    )
                }
                if (!isBook && playerState.shuffleEnabled) {
                    Icon(Icons.Rounded.Shuffle, "Shuffle is on", tint = GlassAccent, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                itemsIndexed(items, key = { _, q -> q.uid }) { i, q ->
                    val song = q.song
                    val isCurrent = q.uid == current && dragUid == null
                    val dragging = dragUid == q.uid
                    val row: @Composable () -> Unit = {
                        QueueRow(
                            song = song,
                            number = i + 1,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && playerState.isPlaying,
                            done = !isBook && q.uid < current,
                            lifted = dragging,
                            showHandle = !isBook,
                            handle = Modifier.pointerInput(q.uid) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragUid = q.uid; dragFrom = items.indexOfFirst { it.uid == q.uid }; dragOffset = 0f
                                    },
                                    onDragEnd = {
                                        val to = items.indexOfFirst { it.uid == q.uid }
                                        dragUid = null; dragOffset = 0f
                                        if (dragFrom >= 0 && to >= 0 && dragFrom != to) controller.moveInQueue(dragFrom, to)
                                    },
                                    onDragCancel = { dragUid = null; dragOffset = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val at = items.indexOfFirst { it.uid == q.uid }
                                    if (dragOffset > rowPx / 2 && at in 0 until items.lastIndex) {
                                        items.add(at + 1, items.removeAt(at)); dragOffset -= rowPx
                                    } else if (dragOffset < -rowPx / 2 && at > 0) {
                                        items.add(at - 1, items.removeAt(at)); dragOffset += rowPx
                                    }
                                }
                            },
                            onClick = { controller.playAt(q.uid) },
                            modifier = Modifier
                                .zIndex(if (dragging) 1f else 0f)
                                .graphicsLayer { translationY = if (dragging) dragOffset else 0f },
                        )
                    }
                    if (isBook || isCurrent || dragUid != null) row()
                    else {
                        val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
                            if (v != SwipeToDismissBoxValue.Settled) {
                                items.removeAll { it.uid == q.uid }
                                controller.removeFromQueue(q.uid)
                                true
                            } else false
                        })
                        SwipeToDismissBox(
                            state = state,
                            backgroundContent = {
                                Row(
                                    Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
                                        .background(GlassDanger.copy(alpha = 0.18f)).padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Icon(Icons.Rounded.Delete, null, tint = GlassDanger)
                                    Icon(Icons.Rounded.Delete, null, tint = GlassDanger)
                                }
                            },
                        ) { row() }
                    }
                }
            }
        }
    }
}

/** One queue entry; [uid] = its place in the player's queue when copied. */
private data class QItem(val uid: Int, val song: Song)

@Composable
private fun QueueRow(
    song: Song,
    number: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    done: Boolean,
    lifted: Boolean,
    showHandle: Boolean,
    handle: Modifier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val elevation by animateDpAsState(if (lifted) 14.dp else 0.dp, label = "lift")
    Row(
        modifier.fillMaxWidth().height(ROW_HEIGHT).padding(vertical = 4.dp)
            .shadow(elevation, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    lifted -> GlassPanel
                    isCurrent -> GlassAccent.copy(alpha = 0.16f)
                    else -> Color.Transparent
                }
            )
            .springClick(pressedScale = 0.98f, onClick = onClick)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Artwork(song.albumArtUri, Modifier.size(44.dp).graphicsLayer { alpha = if (done) 0.5f else 1f }, corner = 10.dp, seed = song.title.hashCode())
            if (isPlaying) Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.GraphicEq, "Playing", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = if (isCurrent) GlassAccent else GlassInk.copy(alpha = if (done) 0.55f else 1f),
                fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (isCurrent) "Now playing" else song.artist,
                color = if (isCurrent) GlassAccent else GlassSub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (showHandle && !isCurrent) {
            Icon(
                Icons.Rounded.DragHandle, "Hold and drag to move", tint = GlassSub,
                modifier = handle.size(44.dp).padding(10.dp),
            )
        } else {
            Text("$number", color = GlassSub, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 14.dp))
        }
    }
}
