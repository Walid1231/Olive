package com.waleve.player.presentation.player

import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import com.waleve.player.presentation.components.springClick
import com.waleve.player.presentation.components.GlassGradient
import com.waleve.player.presentation.components.GlassGradientH
import com.waleve.player.presentation.components.glass
import com.waleve.player.presentation.theme.GlassAccent
import com.waleve.player.presentation.theme.GlassInk
import android.media.AudioManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.KeyboardArrowDown
import com.waleve.player.presentation.components.sharedCover
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.waleve.player.R
import com.waleve.player.domain.model.PlayerState
import com.waleve.player.domain.model.RepeatMode
import com.waleve.player.domain.model.Song
import com.waleve.player.presentation.components.ShareSongBottomSheet
import com.waleve.player.presentation.components.formatDuration
import com.waleve.player.presentation.playlist.AddToPlaylistBottomSheet
import com.waleve.player.presentation.playlist.PlaylistViewModel
import com.waleve.player.presentation.playlist.SharePlaylistViewModel
import com.waleve.player.presentation.theme.GhibliForestDeep
import com.waleve.player.presentation.theme.GhibliForestLight
import com.waleve.player.presentation.theme.GhibliLeaf
import com.waleve.player.presentation.theme.GhibliNightDeep
import com.waleve.player.presentation.theme.GhibliNightMid
import com.waleve.player.presentation.theme.GhibliNightSky
import com.waleve.player.presentation.theme.LocalGhibliColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerState,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onToggleFavorite: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    isFavorite: Boolean = false,
    isNightMode: Boolean = false,
    sleepTimerRemaining: Long = 0L,
    modifier: Modifier = Modifier,
    playlistViewModel: PlaylistViewModel? = null,
) {
    val song = playerState.currentSong
    val gc = LocalGhibliColors.current
    val context = LocalContext.current

    var showPlaylistSheet by remember { mutableStateOf(false) }
    var songToShare by remember { mutableStateOf<Song?>(null) }
    var showLyrics by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }

    val shareVm: SharePlaylistViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val playerViewModel: PlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val lyrics by playerViewModel.lyrics.collectAsStateWithLifecycle()

    val isBook = song?.isAudiobook == true
    val displayTitle  = cleanTrackTitle(song?.title?.let { com.waleve.player.domain.model.TitleCleaner.display(it, song.artist) })
    val displayArtist = cleanArtistName(song?.artist)
    // Context label: show album name like Spotify shows playlist name
    val contextLabel  = song?.album?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Now Playing"

    // Connected earbuds (name + Left / Right / Case battery) or the phone's own output
    val headset by playerViewModel.headset.collectAsStateWithLifecycle()
    val audioOutput = remember(context, headset?.name) { detectAudioOutput(context) }
    val budsPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { playerViewModel.refreshHeadset() }

    // ── Animated colours ─────────────────────────────────────────────────────
    val bgTop by animateColorAsState(
        targetValue = if (isNightMode) GhibliNightSky else GhibliForestDeep,
        animationSpec = tween(1400), label = "bgTop",
    )
    val bgBottom by animateColorAsState(
        targetValue = if (isNightMode) GhibliNightDeep else Color(0xFF0D2B1D),
        animationSpec = tween(1400), label = "bgBottom",
    )
    val accentColor by animateColorAsState(
        targetValue = GlassAccent,
        animationSpec = tween(1000), label = "accent",
    )
    // Every song gets its own mood: the cover's main colour washes the screen (like Spotify)
    val coverColor = com.waleve.player.presentation.components.rememberCoverColor(song?.albumArtUri, GlassAccent)
    val tint by animateColorAsState(coverColor, tween(900), label = "coverTint")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        // Soft, blurred copy of the cover behind everything (Android 12+ can blur)
        if (android.os.Build.VERSION.SDK_INT >= 31 && !song?.albumArtUri.isNullOrEmpty()) {
            androidx.compose.animation.Crossfade(
                targetState = song?.albumArtUri,
                animationSpec = androidx.compose.animation.core.tween(700),
                label = "bgCover",
            ) { art: String? ->
                AsyncImage(
                    model = art, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { alpha = 0.30f }
                        .blur(70.dp),
                )
            }
        }
        // The cover's colours drift slowly behind everything (a living background)
        LivingBackdrop(tint)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            // ── Top Bar ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Back",
                        tint = NpInk,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall,
                        color = NpInk.copy(alpha = 0.50f),
                        letterSpacing = 1.5.sp,
                        fontSize = 9.sp,
                    )
                    Text(
                        text = contextLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NpInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Up next / chapters
                IconButton(onClick = { showQueue = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = if (isBook) "Chapters" else "Up next",
                        tint = NpInk,
                        modifier = Modifier.size(24.dp),
                    )
                }
                // ··· overflow menu
                Box {
                    IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "More options",
                            tint = NpInk,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        modifier = Modifier.background(gc.surfaceCard),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add to Playlist", color = gc.textPrimary) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = gc.accent) },
                            onClick = { showPlaylistSheet = true; showOverflowMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text(if (showLyrics) "Hide Lyrics" else "Show Lyrics", color = gc.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    if (showLyrics) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Filled.Notes,
                                    null, tint = gc.accent,
                                )
                            },
                            onClick = { showLyrics = !showLyrics; showOverflowMenu = false },
                        )
                    }
                }
            }

            // ── Lyrics or Album Art ───────────────────────────────────────────
            if (showLyrics) {
                LyricsView(
                    lyrics = lyrics,
                    currentPosition = playerState.currentPosition,
                    isPlaying = playerState.isPlaying,
                    durationMs = playerState.duration,
                    speed = playerState.playbackSpeed,
                    onSeek = onSeek,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                // Large square album art — signature Spotify look
                val appIconPainter = androidx.compose.ui.res.painterResource(R.mipmap.ic_launcher_foreground)
                // The cover takes whatever height is left, so the controls below always fit
                // Paused → the cover sinks back a little; playing → it comes forward (Apple Music feel)
                val artScale by androidx.compose.animation.core.animateFloatAsState(
                    if (playerState.isPlaying || playerState.isLoading) 1f else 0.88f,
                    androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 260f), label = "artScale",
                )
                // Swipe the cover: left = next song, right = previous
                val artDrag = remember { androidx.compose.animation.core.Animatable(0f) }
                val artScope = androidx.compose.runtime.rememberCoroutineScope()
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .pointerInput(song?.id) {
                            val limit = size.width * 0.22f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val x = artDrag.value
                                    artScope.launch {
                                        if (kotlin.math.abs(x) > limit) {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            artDrag.animateTo(if (x < 0) -size.width.toFloat() else size.width.toFloat(), tween(160))
                                            if (x < 0) onNext() else onPrevious()
                                            artDrag.snapTo(if (x < 0) size.width * 0.6f else -size.width * 0.6f)
                                        }
                                        artDrag.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 300f))
                                    }
                                },
                                onDragCancel = { artScope.launch { artDrag.animateTo(0f) } },
                            ) { change, amount ->
                                change.consume()
                                artScope.launch { artDrag.snapTo(artDrag.value + amount) }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                Box(
                    modifier = Modifier
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        // Flies in from the mini player's cover
                        .sharedCover()
                        .graphicsLayer {
                            scaleX = artScale; scaleY = artScale
                            translationX = artDrag.value
                            rotationZ = artDrag.value / size.width * 6f
                            alpha = 1f - (kotlin.math.abs(artDrag.value) / size.width).coerceIn(0f, 0.6f)
                        }
                        // Glow underneath in the cover's own colour
                        .shadow(34.dp, RoundedCornerShape(30.dp), ambientColor = tint, spotColor = tint)
                        .glass(RoundedCornerShape(30.dp), alpha = 0.45f, elevation = 18.dp)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFFB38A), Color(0xFFE0607E)))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!song?.albumArtUri.isNullOrEmpty()) {
                        AsyncImage(
                            model = song?.albumArtUri,
                            contentDescription = "Album Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = appIconPainter,
                            fallback = appIconPainter,
                        )
                    } else {
                        // Placeholder with a music note
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.radialGradient(
                                    listOf(accentColor.copy(alpha = 0.25f), gc.surfaceCard)
                                )
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(110.dp),
                            )
                        }
                    }
                }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // ── Song Info + Heart ─────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 22.sp,
                        color = NpInk,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 40.dp,
                        ),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = displayArtist,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        color = NpInk.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isBook) {
                        // Audiobook: which chapter, and how long the rest of the book takes at this speed
                        val q = playerState.queue
                        val idx = playerState.currentIndex
                        val leftMs = remember(q, idx, playerState.duration, playerState.currentPosition / 10_000, playerState.playbackSpeed) {
                            val rest = q.drop(idx + 1).sumOf { it.duration }
                            ((playerState.duration - playerState.currentPosition).coerceAtLeast(0L) + rest) /
                                playerState.playbackSpeed.coerceAtLeast(0.25f).toDouble()
                        }.toLong()
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            buildString {
                                if (q.size > 1 && idx >= 0) append("Chapter ${idx + 1} of ${q.size}  ·  ")
                                append("${formatBookLeft(leftMs)} left")
                            },
                            color = accentColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (isFavorite) accentColor else NpInk.copy(alpha = 0.6f),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Seek Bar ─────────────────────────────────────────────────────
            var isSeeking by remember { mutableStateOf(false) }
            var seekPosition by remember { mutableFloatStateOf(0f) }
            val displayPosition = if (isSeeking) seekPosition else playerState.currentPosition.toFloat()
            val duration = playerState.duration.toFloat().coerceAtLeast(1f)
            val fraction = (displayPosition / duration).coerceIn(0f, 1f)
            // Touching the bar makes it thicker, grows the thumb and shows the time above your finger
            val barH by androidx.compose.animation.core.animateDpAsState(
                if (isSeeking) 8.dp else 4.dp, androidx.compose.animation.core.spring(stiffness = 700f), label = "barH",
            )
            val thumb by androidx.compose.animation.core.animateDpAsState(
                if (isSeeking) 22.dp else 14.dp, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 600f), label = "thumb",
            )
            var barW by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            var bubbleW by remember { androidx.compose.runtime.mutableIntStateOf(0) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .onSizeChanged { barW = it.width }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val newPos = (offset.x / size.width.toFloat() * duration).coerceIn(0f, duration)
                            seekPosition = newPos
                            onSeek(newPos.toLong())
                        }
                    }
                    .pointerInput(duration) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isSeeking = true
                                seekPosition = (offset.x / size.width.toFloat() * duration).coerceIn(0f, duration)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                seekPosition = (change.position.x / size.width.toFloat() * duration).coerceIn(0f, duration)
                            },
                            onDragEnd = {
                                onSeek(seekPosition.toLong())
                                isSeeking = false
                            },
                            onDragCancel = { isSeeking = false },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                // Track background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barH)
                        .clip(CircleShape)
                        .background(NpInk.copy(alpha = 0.10f))
                )
                // Progress fill
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.003f))
                        .height(barH)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(tint, GlassAccent)))
                )
                // Thumb
                if (fraction > 0.005f || isSeeking) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceAtLeast(0.001f))
                            .wrapContentWidth(Alignment.End),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(thumb)
                                .shadow(if (isSeeking) 8.dp else 0.dp, CircleShape, ambientColor = tint, spotColor = tint)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(3.dp, tint, CircleShape),
                        )
                    }
                }
                // Time bubble above the finger
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSeeking,
                    enter = androidx.compose.animation.fadeIn(tween(120)) + androidx.compose.animation.scaleIn(initialScale = 0.7f),
                    exit = androidx.compose.animation.fadeOut(tween(160)) + androidx.compose.animation.scaleOut(targetScale = 0.8f),
                    modifier = Modifier.offset {
                        val x = (fraction * barW - bubbleW / 2f).coerceIn(0f, (barW - bubbleW).coerceAtLeast(0).toFloat())
                        androidx.compose.ui.unit.IntOffset(x.toInt(), -(40.dp).roundToPx())
                    },
                ) {
                    Text(
                        formatDuration(seekPosition.toLong()),
                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                        modifier = Modifier
                            .onSizeChanged { bubbleW = it.width }
                            .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = tint, spotColor = tint)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(tint, GlassAccent)))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Timestamps: elapsed left, negative remaining right (Spotify style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatDuration(displayPosition.toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = NpInk.copy(alpha = 0.50f),
                )
                val remaining = (playerState.duration - displayPosition.toLong()).coerceAtLeast(0L)
                Text(
                    "-${formatDuration(remaining)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NpInk.copy(alpha = 0.50f),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Transport Controls ────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBook) {
                    // Audiobook: chapter skip on the sides, ⏪15 / ⏩30 next to play
                    IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Filled.SkipPrevious, "Previous chapter", tint = NpInk.copy(alpha = 0.55f), modifier = Modifier.size(26.dp))
                    }
                    IconButton(onClick = { playerViewModel.skipBy(-15_000) }, modifier = Modifier.size(56.dp)) {
                        Icon(
                            androidx.compose.ui.res.painterResource(androidx.media3.session.R.drawable.media3_icon_skip_back_15),
                            "Back 15 seconds", tint = NpInk, modifier = Modifier.size(36.dp),
                        )
                    }
                } else {
                // Shuffle
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Filled.Shuffle, "Shuffle",
                        tint = if (playerState.shuffleEnabled) accentColor else NpInk.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp),
                    )
                }
                // Previous
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Previous", tint = NpInk, modifier = Modifier.size(36.dp))
                }
                }
                // Play / Pause — large white circle
                Box(
                    modifier = Modifier.springClick(onClick = onPlayPause)
                        .size(72.dp)
                        .shadow(14.dp, CircleShape, ambientColor = GlassAccent, spotColor = GlassAccent)
                        .clip(CircleShape)
                        .background(GlassGradient)
                        ,
                    contentAlignment = Alignment.Center,
                ) {
                    com.waleve.player.presentation.components.PlayPauseIcon(
                        playing = playerState.isPlaying,
                        color = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
                if (isBook) {
                    IconButton(onClick = { playerViewModel.skipBy(30_000) }, modifier = Modifier.size(56.dp)) {
                        Icon(
                            androidx.compose.ui.res.painterResource(androidx.media3.session.R.drawable.media3_icon_skip_forward_30),
                            "Forward 30 seconds", tint = NpInk, modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Filled.SkipNext, "Next chapter", tint = NpInk.copy(alpha = 0.55f), modifier = Modifier.size(26.dp))
                    }
                } else {
                // Next
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipNext, "Next", tint = NpInk, modifier = Modifier.size(36.dp))
                }
                // Repeat
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = when (playerState.repeatMode) {
                            RepeatMode.ONE -> Icons.Filled.RepeatOne
                            else -> Icons.Filled.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = when (playerState.repeatMode) {
                            RepeatMode.OFF -> NpInk.copy(alpha = 0.45f)
                            else -> accentColor
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Audio output + earbuds battery ─────────────────────────────────
            OutputBatteryRow(
                headset = headset,
                fallback = audioOutput,
                accent = accentColor,
                sleepLabel = if (sleepTimerRemaining > 0) "⏾ " + formatSleep(sleepTimerRemaining) else null,
                onAskPermission = { budsPermission.launch(com.waleve.player.service.HeadsetBatteryMonitor.permissions()) },
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ── Bottom Action Row: Sleep · Speed · Share · Queue ─────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Sleep Timer
                val sleepVm: SleepTimerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val sleepEot by sleepVm.endOfTrack.collectAsState()
                val isSleepActive = sleepTimerRemaining > 0 || sleepEot
                Box {
                    SpotifyActionButton(
                        icon = Icons.Filled.Timer,
                        label = when { sleepEot -> "End of track"; isSleepActive -> formatSleep(sleepTimerRemaining); else -> "Sleep" },
                        tint = if (isSleepActive) accentColor else NpInk.copy(alpha = 0.55f),
                        isActive = isSleepActive,
                        onClick = { showTimerMenu = true },
                    )
                    if (showTimerMenu) SleepTimerSheet(onDismiss = { showTimerMenu = false })
                }

                // Speed
                val isSpeedActive = playerState.playbackSpeed != 1f
                Box {
                    SpotifyActionButton(
                        icon = Icons.Filled.Speed,
                        label = if (isSpeedActive) "${playerState.playbackSpeed}×" else "Speed",
                        tint = if (isSpeedActive) accentColor else NpInk.copy(alpha = 0.55f),
                        isActive = isSpeedActive,
                        onClick = { showSpeedMenu = true },
                    )
                    DropdownMenu(
                        expanded = showSpeedMenu,
                        onDismissRequest = { showSpeedMenu = false },
                        modifier = Modifier.background(gc.surfaceCard),
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            DropdownMenuItem(
                                text = { Text("${speed}×", color = gc.textPrimary) },
                                onClick = { onSetSpeed(speed); showSpeedMenu = false },
                            )
                        }
                    }
                }

                // Listen together
                val togetherVm: com.waleve.player.presentation.together.TogetherViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val tHost by togetherVm.hosting.collectAsState()
                val tGuest by togetherVm.guest.collectAsState()
                var showTogether by remember { mutableStateOf(false) }
                val inSession = tHost != null || tGuest != null
                SpotifyActionButton(
                    icon = Icons.Filled.Headphones,
                    label = "Together",
                    tint = if (inSession) accentColor else NpInk.copy(alpha = 0.55f),
                    isActive = inSession,
                    onClick = { showTogether = true },
                )
                if (showTogether) com.waleve.player.presentation.together.ListenTogetherSheet(onDismiss = { showTogether = false }, vm = togetherVm)

                // Share
                SpotifyActionButton(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    onClick = { songToShare = song },
                )

                // Add to Playlist / Queue
                SpotifyActionButton(
                    icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                    label = "Playlist",
                    onClick = { showPlaylistSheet = true },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── Lyrics chip ───────────────────────────────────────────────────
            Box(
                modifier = Modifier.springClick { showLyrics = !showLyrics }
                    .clip(RoundedCornerShape(50.dp))
                    .background(
                        if (showLyrics) accentColor.copy(alpha = 0.25f)
                        else NpInk.copy(alpha = 0.08f)
                    )
                    .border(
                        1.dp,
                        if (showLyrics) accentColor.copy(alpha = 0.5f) else NpInk.copy(alpha = 0.12f),
                        RoundedCornerShape(50.dp),
                    )
                    
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        if (showLyrics) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = if (showLyrics) accentColor else NpInk.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Lyrics",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showLyrics) accentColor else NpInk.copy(alpha = 0.6f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // ── Bottom Sheets ─────────────────────────────────────────────────────────

    if (showQueue) QueueSheet(playerState, playerViewModel.playbackController, onDismiss = { showQueue = false })

    if (showPlaylistSheet && playlistViewModel != null && playerState.currentSong != null) {
        val playlists by playlistViewModel.playlists.collectAsStateWithLifecycle()
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onPlaylistSelected = { playlistId ->
                playlistViewModel.addSongToPlaylist(playlistId, playerState.currentSong!!.id)
                showPlaylistSheet = false
            },
            onCreatePlaylist = { name, desc ->
                playlistViewModel.createPlaylist(name, desc)
            },
            onDismiss = { showPlaylistSheet = false },
        )
    }

    songToShare?.let { s ->
        val friends by shareVm.friends.collectAsStateWithLifecycle()
        val isSharing by shareVm.isSharing.collectAsStateWithLifecycle()
        ShareSongBottomSheet(
            song = s,
            friends = friends,
            isSharing = isSharing,
            uploadProgress = shareVm.uploadProgress.collectAsStateWithLifecycle().value,
            onShare = { uids ->
                shareVm.shareSong(s, uids)
            },
            onDismiss = { songToShare = null },
        )
    }
}

// ── Spotify-style action button (icon + label column) ─────────────────────────

@Composable
private fun SpotifyActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = NpInk.copy(alpha = 0.55f),
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.springClick(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            icon, null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

// ── Audio output + earbuds battery row ─────────────────────────────────────────

@Composable
private fun OutputBatteryRow(
    headset: com.waleve.player.service.HeadsetBattery?,
    fallback: AudioOutputInfo,
    accent: Color,
    sleepLabel: String?,
    onAskPermission: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), alpha = 0.6f, elevation = 0.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (headset != null) Icons.Filled.Headphones else fallback.icon,
                contentDescription = null, tint = accent, modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                headset?.name ?: fallback.label,
                color = NpInk.copy(alpha = 0.78f), fontWeight = FontWeight.Bold, fontSize = 12.sp,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // Earbuds that only share one level: show it right here
            if (headset != null && !headset.hasSides && headset.overall != null) {
                BudBattery(null, headset.overall, false, accent)
                if (sleepLabel != null) Spacer(Modifier.width(8.dp))
            }
            if (sleepLabel != null) {
                Text(sleepLabel, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        when {
            headset == null -> Unit
            !headset.canRead -> {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.springClick(onClick = onAskPermission)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Bluetooth, null, tint = accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show earbuds battery", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
            }
            headset.hasSides -> {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    headset.left?.let { BudBattery("L", it, headset.leftCharging, accent) }
                    headset.right?.let { BudBattery("R", it, headset.rightCharging, accent) }
                    headset.case?.let { BudBattery("Case", it, headset.caseCharging, accent) }
                }
            }
        }
    }
}

/** "L ▮▮▮▯ 80%" — a tiny battery that turns amber / red when low and green while charging. */
@Composable
private fun BudBattery(label: String?, level: Int, charging: Boolean, accent: Color) {
    val color = when {
        charging -> Color(0xFF34C759)
        level <= 20 -> Color(0xFFFF5A5F)
        level <= 40 -> Color(0xFFF5A524)
        else -> accent
    }
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(NpInk.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label != null) {
            Text(label, color = NpInk.copy(alpha = 0.6f), fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
            Spacer(Modifier.width(5.dp))
        }
        Box(
            Modifier.size(width = 19.dp, height = 10.dp)
                .border(1.2.dp, color.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                .padding(1.6.dp),
        ) {
            Box(
                Modifier.fillMaxWidth((level / 100f).coerceIn(0.06f, 1f))
                    .height(6.8.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color),
            )
        }
        Box(
            Modifier.size(width = 2.dp, height = 4.dp)
                .clip(RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp))
                .background(color.copy(alpha = 0.85f)),
        )
        Spacer(Modifier.width(5.dp))
        Text("$level%", color = NpInk, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
        if (charging) {
            Icon(androidx.compose.material.icons.Icons.Rounded.Bolt, null, tint = color, modifier = Modifier.padding(start = 2.dp).size(11.dp))
        }
    }
}

// ── Audio output detection ─────────────────────────────────────────────────────

data class AudioOutputInfo(val icon: ImageVector, val label: String)

private fun detectAudioOutput(context: Context): AudioOutputInfo {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    return when {
        am.isBluetoothScoOn || am.isBluetoothA2dpOn ->
            AudioOutputInfo(Icons.Filled.Bluetooth, "Bluetooth Audio")
        am.isWiredHeadsetOn ->
            AudioOutputInfo(Icons.Filled.HeadsetMic, "Wired Headphones")
        else ->
            AudioOutputInfo(Icons.Filled.VolumeUp, "Phone Speaker")
    }
}

// ── Lyrics View ───────────────────────────────────────────────────────────────

@Composable
private fun LyricsView(
    lyrics: com.waleve.player.domain.model.Lyrics?,
    currentPosition: Long,
    isPlaying: Boolean,
    durationMs: Long,
    speed: Float,
    onSeek: (Long) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (lyrics == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = accentColor, modifier = Modifier.size(36.dp))
        }
        return
    }

    // Smooth clock: the player reports every ~0.5 s, we fill the frames in between
    var pos by remember { androidx.compose.runtime.mutableLongStateOf(currentPosition) }
    LaunchedEffect(currentPosition, isPlaying, speed) {
        pos = currentPosition
        if (!isPlaying) return@LaunchedEffect
        val start = androidx.compose.runtime.withFrameMillis { it }
        while (true) {
            androidx.compose.runtime.withFrameMillis { t -> pos = currentPosition + ((t - start) * speed).toLong() }
        }
    }

    if (lyrics.syncedLyrics.isEmpty()) {
        val plainText = lyrics.plainLyrics
        if (plainText.isNullOrBlank()) {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.AutoMirrored.Filled.Notes, null, tint = NpInk.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No lyrics found for this song", color = NpInk.copy(alpha = 0.55f), style = MaterialTheme.typography.bodyLarge)
                }
            }
            return
        }
        // Not time-synced: scroll along with the song so the right part is roughly in view
        val scroll = rememberScrollState()
        val dragged by scroll.interactionSource.collectIsDraggedAsState()
        var userAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        LaunchedEffect(dragged) { if (dragged) userAt = System.currentTimeMillis() }
        val second = pos / 1000
        LaunchedEffect(second, durationMs) {
            if (durationMs <= 0 || dragged || System.currentTimeMillis() - userAt < 4000) return@LaunchedEffect
            val f = ((pos - durationMs * 0.06f) / (durationMs * 0.88f)).coerceIn(0f, 1f)
            scroll.animateScrollTo((scroll.maxValue * f).toInt(), tween(950, easing = androidx.compose.animation.core.LinearEasing))
        }
        Column(modifier = modifier.verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Not time-synced · scrolls along with the song",
                color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(accentColor.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(plainText, color = NpInk.copy(alpha = 0.85f), fontSize = 18.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(120.dp))
        }
        return
    }

    val lines = lyrics.syncedLyrics
    // Light up a line just as it starts being sung
    val activeIndex by remember(lines) { androidx.compose.runtime.derivedStateOf { lines.indexOfLast { it.timestampMs <= pos + 180 } } }
    val listState = rememberLazyListState()
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var userAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedEffect(dragged) { if (dragged) userAt = System.currentTimeMillis() }

    // Keep the sung line in the upper-middle of the view
    LaunchedEffect(activeIndex, dragged) {
        if (activeIndex < 0 || dragged) return@LaunchedEffect
        val wait = 3500 - (System.currentTimeMillis() - userAt)
        if (wait > 0) kotlinx.coroutines.delay(wait)
        listState.animateScrollToItem(activeIndex)
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val topPad = maxHeight * 0.36f
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPad, bottom = maxHeight * 0.55f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(lines) { index, line ->
                val isActive = index == activeIndex
                val isPast = index < activeIndex
                val scale by animateFloatAsState(if (isActive) 1.1f else 1f, tween(350), label = "lyricScale")
                val dim by animateColorAsState(
                    when {
                        isActive -> NpInk.copy(alpha = 0.45f)
                        isPast -> NpInk.copy(alpha = 0.55f)
                        else -> NpInk.copy(alpha = 0.32f)
                    },
                    tween(350), label = "lyricDim",
                )
                val end = lines.getOrNull(index + 1)?.timestampMs ?: (line.timestampMs + 4000)
                KaraokeLine(
                    text = line.text,
                    progress = {
                        when {
                            index < activeIndex -> 0f
                            index > activeIndex -> 0f
                            else -> ((pos - line.timestampMs).toFloat() / (end - line.timestampMs).coerceAtLeast(1)).coerceIn(0f, 1f)
                        }
                    },
                    base = dim,
                    fill = accentColor,
                    bold = isActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSeek(line.timestampMs) }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            item {
                Text("Tap a line to jump there · Lyrics by LRCLIB", color = NpInk.copy(alpha = 0.35f), fontSize = 11.sp, modifier = Modifier.padding(top = 16.dp))
            }
        }
    }
}

/** A lyric line whose colour sweeps across (row by row) as it's being sung. */
@Composable
private fun KaraokeLine(
    text: String,
    progress: () -> Float,
    base: Color,
    fill: Color,
    bold: Boolean,
    modifier: Modifier = Modifier,
) {
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val weight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
    Box(modifier) {
        Text(text, color = base, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(
            text, color = fill, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = weight, textAlign = TextAlign.Center,
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().drawWithContent {
                val l = layout ?: return@drawWithContent
                val p = progress()
                if (p <= 0f) return@drawWithContent
                if (p >= 1f) { drawContent(); return@drawWithContent }
                var total = 0f
                for (i in 0 until l.lineCount) total += l.getLineRight(i) - l.getLineLeft(i)
                var remain = total * p
                for (i in 0 until l.lineCount) {
                    if (remain <= 0f) break
                    val left = l.getLineLeft(i)
                    val take = minOf(l.getLineRight(i) - left, remain)
                    clipRect(left = left, top = l.getLineTop(i), right = left + take, bottom = l.getLineBottom(i)) {
                        this@drawWithContent.drawContent()
                    }
                    remain -= take
                }
            },
        )
    }
}

// ── String utilities ──────────────────────────────────────────────────────────

private fun cleanTrackTitle(raw: String?): String {
    if (raw.isNullOrBlank()) return "No song selected"
    return raw
        .replace(Regex("_+"), " ")
        .replace(Regex("""\s*-\s*"""), " – ")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
}

private fun cleanArtistName(raw: String?): String =
    if (raw.isNullOrBlank() || raw.trim() == "<unknown>") "Unknown Artist" else raw.trim()

/** Text / icon colour on the light glass Now Playing screen. */
private val NpInk: androidx.compose.ui.graphics.Color get() = GlassInk

/** "2h 05m" / "14m" / "<1m" — time left in an audiobook. */
private fun formatBookLeft(ms: Long): String {
    val m = ms / 60_000
    return when {
        m >= 60 -> "${m / 60}h ${(m % 60).toString().padStart(2, '0')}m"
        m >= 1 -> "${m}m"
        else -> "<1m"
    }
}

/** Three soft blobs in the cover's colours, drifting slowly (redrawn only; no recomposition). */
@Composable
private fun LivingBackdrop(tint: Color) {
    val second = remember(tint) { tint.shiftHue(40f, 0.08f) }
    val third = remember(tint) { tint.shiftHue(-35f, -0.05f) }
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "living")
    fun spec(ms: Int) = androidx.compose.animation.core.infiniteRepeatable<Float>(
        tween(ms, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        androidx.compose.animation.core.RepeatMode.Reverse,
    )
    val a = t.animateFloat(0f, 1f, spec(13_000), label = "a")
    val b = t.animateFloat(0f, 1f, spec(17_000), label = "b")
    val c = t.animateFloat(0f, 1f, spec(23_000), label = "c")
    Box(
        Modifier.fillMaxSize().drawBehind {
            val w = size.width
            val h = size.height
            fun blob(col: Color, alpha: Float, cx: Float, cy: Float, r: Float) = drawCircle(
                Brush.radialGradient(listOf(col.copy(alpha = alpha), col.copy(alpha = 0f)), center = Offset(cx, cy), radius = r),
                radius = r, center = Offset(cx, cy),
            )
            val av = a.value; val bv = b.value; val cv = c.value
            blob(tint, 0.60f, w * (0.15f + 0.55f * av), h * (0.10f + 0.16f * bv), w * 1.0f)
            blob(second, 0.40f, w * (0.90f - 0.60f * bv), h * (0.32f + 0.18f * cv), w * 0.85f)
            blob(third, 0.30f, w * (0.25f + 0.50f * cv), h * (0.62f + 0.12f * av), w * 0.9f)
            // Calmer towards the bottom so the controls stay easy to read
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to tint.copy(alpha = 0.04f)))
        }
    )
}

/** Same colour, hue turned by [degrees] and brightness nudged by [light]. */
private fun Color.shiftHue(degrees: Float, light: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    hsv[2] = (hsv[2] + light).coerceIn(0.15f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
