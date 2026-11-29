package com.waleve.player.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import com.waleve.player.domain.model.Song
import com.waleve.player.presentation.theme.LocalGhibliColors

@Composable
fun SongListItem(
    song: Song,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onToggleAudiobook: (() -> Unit)? = null,
    showTrackNumber: Boolean = false,
    isPlaying: Boolean = false,
) {
    val gc = LocalGhibliColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // Use derivedStateOf for expensive string building so it only recalculates when song changes
    val subtitle = remember(song.artist, song.duration) {
        "${song.artist} • ${formatDuration(song.duration)}"
    }

    // Delete confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = gc.surfaceCard,
            titleContentColor = gc.textPrimary,
            textContentColor = gc.textMuted,
            title = { Text("Delete Song") },
            text = {
                Text("Remove \"${song.title}\" from your library? This won't delete the file from your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick?.invoke()
                    },
                ) {
                    Text("Delete", color = Color(0xFFFF6B6B))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = gc.textMuted)
                }
            },
        )
    }

    Row(
        modifier = modifier.springClick(onClick = onClick)
            .fillMaxWidth()
            .then(
                if (isPlaying) Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(gc.accent.copy(alpha = 0.10f))
                else Modifier
            )
            
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Now-playing equalizer indicator or track number
        if (isPlaying) {
            MiniEqualizer(
                color = gc.accent,
                modifier = Modifier.size(28.dp).padding(end = 4.dp),
            )
        } else if (showTrackNumber && song.trackNumber != null) {
            Text(
                text = song.trackNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = gc.textMuted,
                modifier = Modifier.width(28.dp),
            )
        }

        // Album art (gradient + note fallback when the file has no cover)
        Artwork(song.albumArtUri, Modifier.size(48.dp), corner = 12.dp, seed = song.title.hashCode())

        Spacer(modifier = Modifier.width(12.dp))

        // Song info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isPlaying) gc.accent else gc.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    velocity = 30.dp,
                ),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isPlaying) "♪ $subtitle" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isPlaying) gc.accent else gc.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Favorite button
        IconButton(onClick = onFavoriteClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (song.isFavorite) gc.accent else gc.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }

        // Overflow menu
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = gc.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(gc.surfaceCard),
            ) {
                val queueCtx = androidx.compose.ui.platform.LocalContext.current
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = gc.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    text = { Text("Play next", color = gc.textPrimary) },
                    onClick = {
                        menuExpanded = false
                        com.waleve.player.presentation.player.QueueActions.playNext(queueCtx, song)
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = gc.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    text = { Text("Add to queue", color = gc.textPrimary) },
                    onClick = {
                        menuExpanded = false
                        com.waleve.player.presentation.player.QueueActions.addToQueue(queueCtx, song)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to playlist", color = gc.textPrimary) },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
                if (onShareClick != null) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Rounded.Share, null, tint = gc.textPrimary, modifier = Modifier.size(18.dp))
                        },
                        text = { Text("Share with friend", color = gc.textPrimary) },
                        onClick = {
                            menuExpanded = false
                            onShareClick.invoke()
                        }
                    )
                }
                if (onToggleAudiobook != null) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                if (song.isAudiobook) Icons.Rounded.MusicNote else Icons.AutoMirrored.Rounded.MenuBook,
                                null, tint = gc.textPrimary, modifier = Modifier.size(18.dp),
                            )
                        },
                        text = {
                            Text(
                                if (song.isAudiobook) "Move to Songs" else "Move to Audiobooks",
                                color = gc.textPrimary,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleAudiobook.invoke()
                        }
                    )
                }
                if (onDeleteClick != null) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = Color(0xFFFF6B6B),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        text = { Text("Delete", color = Color(0xFFFF6B6B)) },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick.invoke()
                        }
                    )
                }
            }
        }
    }
}

/**
 * Mini equalizer bars for the current song: they dance while it plays and rest while it's paused.
 */
@Composable
fun MiniEqualizer(
    color: Color,
    modifier: Modifier = Modifier,
    maxBarHeight: androidx.compose.ui.unit.Dp = 16.dp,
) {
    if (!LocalPlaybackActive.current) {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            listOf(0.35f, 0.7f, 0.5f).forEach { fraction ->
                Box(Modifier.width(3.dp).height(maxBarHeight * fraction).clip(RoundedCornerShape(1.dp)).background(color))
            }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "equalizer")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.6f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(550, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar3",
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(maxBarHeight * fraction)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color),
            )
        }
    }
}

fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
