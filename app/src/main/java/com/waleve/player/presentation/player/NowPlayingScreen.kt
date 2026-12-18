package com.waleve.player.presentation.player

import com.waleve.player.presentation.components.hangQuote
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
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
    var showTogether by remember { mutableStateOf(false) }

    val shareVm: SharePlaylistViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val playerViewModel: PlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val sleepVm: SleepTimerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val togetherVm: com.waleve.player.presentation.together.TogetherViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val lyrics by playerViewModel.lyrics.collectAsStateWithLifecycle()
    val sleepEot by sleepVm.endOfTrack.collectAsState()
    val tHost by togetherVm.hosting.collectAsState()
    val tGuest by togetherVm.guest.collectAsState()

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

    // ── Colours: the whole screen comes from the cover ─────────────────────────
    val coverColor = com.waleve.player.presentation.components.rememberCoverColor(song?.albumArtUri, GlassAccent)
    val tint by animateColorAsState(coverColor, tween(900), label = "coverTint")
    val deepTop = remember(tint) { tint.deep(0.34f) }
    val deepBottom = remember(tint) { tint.deep(0.13f) }   // same hue as the top, only darker
    val accent = remember(tint) { tint.bright() }          // artist name, active buttons
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val appIconPainter = androidx.compose.ui.res.painterResource(R.mipmap.ic_launcher_foreground)

    // White status bar icons on this dark, full-screen page
    LightSystemBars(isNightMode)

    // ── Pull down (handle or cover) to close ───────────────────────────────────
    val back by androidx.compose.runtime.rememberUpdatedState(onBack)
    var closing by remember { mutableStateOf(false) }
    val dismiss = remember { androidx.compose.animation.core.Animatable(0f) }
    val dismissAt = with(androidx.compose.ui.platform.LocalDensity.current) { 130.dp.toPx() }
    val pullToClose = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = {
                scope.launch {
                    if (dismiss.value > dismissAt && !closing) { closing = true; back() }
                    else dismiss.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 380f))
                }
            },
            onDragCancel = { scope.launch { dismiss.animateTo(0f) } },
        ) { change, dy ->
            change.consume()
            scope.launch { dismiss.snapTo((dismiss.value + dy).coerceAtLeast(0f)) }
        }
    }

    // Swipe the cover sideways: left = next song, right = previous
    val artDrag = remember { androidx.compose.animation.core.Animatable(0f) }
    // While playing the cover drifts slowly (like animated artwork); paused → it settles
    val drift = androidx.compose.animation.core.rememberInfiniteTransition(label = "drift")
    val kb = drift.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            tween(18_000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "kb",
    )
    val playingness = animateFloatAsState(if (playerState.isPlaying) 1f else 0f, tween(1400), label = "playing")
    val artAlpha = animateFloatAsState(if (showLyrics) 0f else 1f, tween(450), label = "artAlpha")
    val lyricDim = animateFloatAsState(if (showLyrics) 1f else 0f, tween(450), label = "lyricDim")

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // follows the finger with some resistance, shrinks a little, corners round off
                translationY = dismiss.value * 0.45f
                val f = (dismiss.value / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                scaleX = 1f - f * 0.12f; scaleY = 1f - f * 0.12f
                shape = RoundedCornerShape(32.dp)
                clip = dismiss.value > 0f
            }
            .background(Brush.verticalGradient(listOf(deepTop, deepBottom))),
    ) {
        // 1 · Blurred copy of the cover fills the screen (Android 12+ can blur)
        if (android.os.Build.VERSION.SDK_INT >= 31 && !song?.albumArtUri.isNullOrEmpty()) {
            androidx.compose.animation.Crossfade(
                targetState = song?.albumArtUri,
                animationSpec = tween(700),
                label = "bgCover",
            ) { art: String? ->
                val ctx = androidx.compose.ui.platform.LocalContext.current
                // Blurred anyway: a small decode looks the same and is far cheaper to draw
                val small = remember(art) { coil.request.ImageRequest.Builder(ctx).data(art).size(160).build() }
                AsyncImage(
                    model = small, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { alpha = 0.55f; scaleX = 1.25f; scaleY = 1.25f }
                        .blur(90.dp),
                )
            }
        }
        // 2 · The cover's colours drift slowly behind everything (living background)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f }) { LivingBackdrop(tint) }

        // 3 · The cover itself: edge to edge at the top, melting into the background
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                // Flies in from the mini player's cover
                .sharedCover()
                .graphicsLayer {
                    val p = playingness.value
                    val k = kb.value
                    val s = 1f + 0.07f * k * p
                    scaleX = s; scaleY = s
                    translationX = artDrag.value + (k - 0.5f) * 16.dp.toPx() * p
                    rotationZ = artDrag.value / size.width * 4f
                    alpha = artAlpha.value * (1f - (kotlin.math.abs(artDrag.value) / size.width).coerceIn(0f, 0.6f))
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    // soft bottom edge: the picture fades out instead of ending in a line
                    drawRect(
                        com.waleve.player.presentation.components.easedVerticalFade(Color.Black, fromAlpha = 1f, toAlpha = 0f, from = 0.5f, to = 1f),
                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                    )
                },
        ) {
            if (!song?.albumArtUri.isNullOrEmpty()) {
                androidx.compose.animation.Crossfade(targetState = song?.albumArtUri, animationSpec = tween(500), label = "art") { art: String? ->
                    AsyncImage(
                        model = art,
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = appIconPainter,
                        fallback = appIconPainter,
                    )
                }
            } else {
                // No cover: a glow in the song's colour with a music note
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.radialGradient(listOf(tint.copy(alpha = 0.55f), Color.Transparent))
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(120.dp))
                }
            }
        }

        // 4 · Scrims: status bar stays readable on top, the controls sit on a calm dark base
        Box(
            Modifier.fillMaxWidth().height(150.dp)
                .background(com.waleve.player.presentation.components.easedVerticalFade(Color.Black, fromAlpha = 0.32f, toAlpha = 0f))
        )
        Box(
            Modifier.fillMaxSize().background(
                com.waleve.player.presentation.components.easedVerticalFade(deepBottom, fromAlpha = 0f, toAlpha = 0.94f, from = 0.34f, to = 1f)
            )
        )
        // Lyrics: everything behind dims a little more
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = lyricDim.value }.background(Color.Black.copy(alpha = 0.32f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── Handle + where it's playing from (tap or pull down to close) ──
            val labelShadow = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.45f), blurRadius = 10f),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(pullToClose)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) { if (!closing) { closing = true; back() } }
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(width = 40.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.6f)))
                Spacer(Modifier.height(8.dp))
                Text(
                    "PLAYING FROM", style = labelShadow, color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold,
                )
                Text(
                    contextLabel, style = labelShadow, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 48.dp),
                )
            }

            val moreButton: @Composable () -> Unit = {
                MoreMenu(
                    expanded = showOverflowMenu,
                    onExpand = { showOverflowMenu = it },
                    showLyrics = showLyrics,
                    onPlaylist = { showPlaylistSheet = true },
                    onShare = { songToShare = song },
                    onLyrics = { showLyrics = !showLyrics },
                )
            }
            val favButton: @Composable () -> Unit = {
                NpChip(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Favourite",
                    tint = if (isFavorite) accent else Color.White, onClick = onToggleFavorite,
                )
            }

            if (showLyrics) {
                // ── Lyrics: small cover + names on top, the words fill the middle ──
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = song?.albumArtUri, contentDescription = null, contentScale = ContentScale.Crop,
                        error = appIconPainter, fallback = appIconPainter,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.10f)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            displayTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 40.dp),
                        )
                        Text(displayArtist, color = accent, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(10.dp))
                    favButton()
                    Spacer(Modifier.width(8.dp))
                    moreButton()
                }
                LyricsView(
                    lyrics = lyrics,
                    currentPosition = playerState.currentPosition,
                    isPlaying = playerState.isPlaying,
                    durationMs = playerState.duration,
                    speed = playerState.playbackSpeed,
                    onSeek = onSeek,
                    accentColor = accent,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(8.dp))
            } else {
                // The cover shows through here: swipe sideways for next / previous, pull down to close
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(pullToClose)
                        .pointerInput(song?.id) {
                            val limit = size.width * 0.22f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val x = artDrag.value
                                    scope.launch {
                                        if (kotlin.math.abs(x) > limit) {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            artDrag.animateTo(if (x < 0) -size.width.toFloat() else size.width.toFloat(), tween(160))
                                            if (x < 0) onNext() else onPrevious()
                                            artDrag.snapTo(if (x < 0) size.width * 0.6f else -size.width * 0.6f)
                                        }
                                        artDrag.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 300f))
                                    }
                                },
                                onDragCancel = { scope.launch { artDrag.animateTo(0f) } },
                            ) { change, amount ->
                                change.consume()
                                scope.launch { artDrag.snapTo(artDrag.value + amount) }
                            }
                        },
                )

                // ── Title + artist (left) · favourite + more (right) ──
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            fontSize = 22.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 40.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayArtist,
                            fontSize = 17.sp,
                            color = accent,
                            fontWeight = FontWeight.Medium,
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
                                color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    favButton()
                    Spacer(modifier = Modifier.width(10.dp))
                    moreButton()
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // ── Seek bar: thin, grows under your finger with the time above it ──
            var isSeeking by remember { mutableStateOf(false) }
            var seekPosition by remember { mutableFloatStateOf(0f) }
            val displayPosition = if (isSeeking) seekPosition else playerState.currentPosition.toFloat()
            val duration = playerState.duration.toFloat().coerceAtLeast(1f)
            val fraction = (displayPosition / duration).coerceIn(0f, 1f)
            val barH by androidx.compose.animation.core.animateDpAsState(
                if (isSeeking) 8.dp else 4.dp, androidx.compose.animation.core.spring(stiffness = 700f), label = "barH",
            )
            val thumb by androidx.compose.animation.core.animateDpAsState(
                if (isSeeking) 20.dp else 0.dp, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 600f), label = "thumb",
            )
            var barW by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            var bubbleW by remember { androidx.compose.runtime.mutableIntStateOf(0) }

            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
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
                Box(Modifier.fillMaxWidth().height(barH).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
                Box(
                    Modifier.fillMaxWidth(fraction.coerceAtLeast(0.003f)).height(barH).clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isSeeking) 1f else 0.9f))
                )
                if (isSeeking || thumb > 0.5.dp) {
                    Box(
                        modifier = Modifier.fillMaxWidth(fraction.coerceAtLeast(0.001f)).wrapContentWidth(Alignment.End),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(thumb)
                                .shadow(8.dp, CircleShape, ambientColor = tint, spotColor = tint)
                                .clip(CircleShape)
                                .background(Color.White),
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
                        style = com.waleve.player.presentation.components.tabularNums,
                        color = deepTop, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                        modifier = Modifier
                            .onSizeChanged { bubbleW = it.width }
                            .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = deepBottom, spotColor = deepBottom)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Elapsed left, remaining right
            val timeStyle = com.waleve.player.presentation.components.tabularNums
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatDuration(displayPosition.toLong()), style = timeStyle, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
                val remaining = (playerState.duration - displayPosition.toLong()).coerceAtLeast(0L)
                Text("-${formatDuration(remaining)}", style = timeStyle, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
            }

            Spacer(modifier = Modifier.height(if (showLyrics) 6.dp else 12.dp))

            // ── Transport: big, plain white controls ──
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBook) {
                    // Audiobook: chapter skip on the sides, ⏪15 / ⏩30 next to play
                    NpButton("Previous chapter", 48.dp, onPrevious) {
                        Icon(Icons.Filled.SkipPrevious, "Previous chapter", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(28.dp))
                    }
                    NpButton("Back 15 seconds", 64.dp, { playerViewModel.skipBy(-15_000) }) {
                        Icon(
                            androidx.compose.ui.res.painterResource(androidx.media3.session.R.drawable.media3_icon_skip_back_15),
                            "Back 15 seconds", tint = Color.White, modifier = Modifier.size(40.dp),
                        )
                    }
                } else {
                    NpButton("Shuffle", 48.dp, onToggleShuffle) {
                        Icon(
                            Icons.Filled.Shuffle, "Shuffle",
                            tint = if (playerState.shuffleEnabled) accent else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    NpButton("Previous", 64.dp, onPrevious) {
                        Icon(Icons.Filled.FastRewind, "Previous", tint = Color.White, modifier = Modifier.size(46.dp))
                    }
                }
                // Play / pause: big, no circle, morphs between the two shapes
                NpButton(if (playerState.isPlaying) "Pause" else "Play", 84.dp, onPlayPause) {
                    com.waleve.player.presentation.components.PlayPauseIcon(
                        playing = playerState.isPlaying,
                        color = Color.White,
                        modifier = Modifier.size(52.dp),
                    )
                }
                if (isBook) {
                    NpButton("Forward 30 seconds", 64.dp, { playerViewModel.skipBy(30_000) }) {
                        Icon(
                            androidx.compose.ui.res.painterResource(androidx.media3.session.R.drawable.media3_icon_skip_forward_30),
                            "Forward 30 seconds", tint = Color.White, modifier = Modifier.size(40.dp),
                        )
                    }
                    NpButton("Next chapter", 48.dp, onNext) {
                        Icon(Icons.Filled.SkipNext, "Next chapter", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(28.dp))
                    }
                } else {
                    NpButton("Next", 64.dp, onNext) {
                        Icon(Icons.Filled.FastForward, "Next", tint = Color.White, modifier = Modifier.size(46.dp))
                    }
                    NpButton("Repeat", 48.dp, onCycleRepeat) {
                        Icon(
                            imageVector = if (playerState.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "Repeat",
                            tint = if (playerState.repeatMode == RepeatMode.OFF) Color.White.copy(alpha = 0.55f) else accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            if (!showLyrics) {
                Spacer(modifier = Modifier.height(10.dp))
                // ── Volume ──
                VolumeRow(Modifier.fillMaxWidth().padding(horizontal = 24.dp))
                Spacer(modifier = Modifier.height(4.dp))
                // ── Where the sound goes + earbuds battery ──
                OutputLine(
                    headset = headset,
                    fallback = audioOutput,
                    accent = accent,
                    onAskPermission = { budsPermission.launch(com.waleve.player.service.HeadsetBatteryMonitor.permissions()) },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── Lyrics · [sleep · speed · together] · up next ──
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NpButton(if (showLyrics) "Hide lyrics" else "Lyrics", 46.dp, { showLyrics = !showLyrics }) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .background(if (showLyrics) Color.White.copy(alpha = 0.22f) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.FormatQuote, "Lyrics", tint = if (showLyrics) Color.White else Color.White.copy(alpha = 0.72f), modifier = Modifier.size(24.dp))
                    }
                }

                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val sleepOn = sleepTimerRemaining > 0 || sleepEot
                    CapsuleItem(
                        Icons.Filled.Bedtime, "Sleep timer",
                        label = when { sleepEot -> "End"; sleepTimerRemaining > 0 -> formatSleep(sleepTimerRemaining); else -> null },
                        active = sleepOn, accent = accent,
                    ) { showTimerMenu = true }
                    val speedOn = playerState.playbackSpeed != 1f
                    Box {
                        CapsuleItem(
                            Icons.Filled.Speed, "Playback speed",
                            label = if (speedOn) "${playerState.playbackSpeed}×" else null,
                            active = speedOn, accent = accent,
                        ) { showSpeedMenu = true }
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
                    CapsuleItem(
                        Icons.Filled.People, "Listen together", label = null,
                        active = tHost != null || tGuest != null, accent = accent,
                    ) { showTogether = true }
                }

                NpButton(if (isBook) "Chapters" else "Up next", 46.dp, { showQueue = true }) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, if (isBook) "Chapters" else "Up next", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // ── Bottom Sheets ─────────────────────────────────────────────────────────

    if (showTimerMenu) SleepTimerSheet(onDismiss = { showTimerMenu = false })
    if (showTogether) com.waleve.player.presentation.together.ListenTogetherSheet(onDismiss = { showTogether = false }, vm = togetherVm)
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

// ── Small parts of the full-screen player ─────────────────────────────────────

/** White status / navigation bar icons while this dark page is open; the theme's own when it closes. */
@Composable
private fun LightSystemBars(isNightMode: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view, isNightMode) {
        val window = (view.context as? android.app.Activity)?.window
        val bars = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            bars?.isAppearanceLightStatusBars = !isNightMode
            bars?.isAppearanceLightNavigationBars = !isNightMode
        }
    }
}

/** A big, plain control: just the glyph, with a soft press. */
@Composable
private fun NpButton(description: String, box: androidx.compose.ui.unit.Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.springClick(onClick = onClick).size(box)
            // One label for TalkBack (the glyph inside would otherwise be read a second time)
            .clearAndSetSemantics { contentDescription = description; role = androidx.compose.ui.semantics.Role.Button },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Small round glass button next to the song name (favourite, more). */
@Composable
private fun NpChip(icon: ImageVector, description: String, tint: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier.springClick(onClick = onClick).size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(18.dp))
    }
}

/** ··· next to the song name: add to playlist, share, lyrics. */
@Composable
private fun MoreMenu(
    expanded: Boolean,
    onExpand: (Boolean) -> Unit,
    showLyrics: Boolean,
    onPlaylist: () -> Unit,
    onShare: () -> Unit,
    onLyrics: () -> Unit,
) {
    val gc = LocalGhibliColors.current
    Box {
        NpChip(Icons.Filled.MoreHoriz, "More options") { onExpand(true) }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpand(false) },
            modifier = Modifier.background(gc.surfaceCard),
        ) {
            DropdownMenuItem(
                text = { Text("Add to Playlist", color = gc.textPrimary) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = gc.accent) },
                onClick = { onExpand(false); onPlaylist() },
            )
            DropdownMenuItem(
                text = { Text("Share", color = gc.textPrimary) },
                leadingIcon = { Icon(Icons.Filled.Share, null, tint = gc.accent) },
                onClick = { onExpand(false); onShare() },
            )
            DropdownMenuItem(
                text = { Text(if (showLyrics) "Hide Lyrics" else "Show Lyrics", color = gc.textPrimary) },
                leadingIcon = {
                    Icon(if (showLyrics) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Filled.Notes, null, tint = gc.accent)
                },
                onClick = { onExpand(false); onLyrics() },
            )
        }
    }
}

/** One button inside the bottom capsule; shows a short label when it's on (timer left, speed). */
@Composable
private fun CapsuleItem(icon: ImageVector, description: String, label: String?, active: Boolean, accent: Color, onClick: () -> Unit) {
    val c = if (active) accent else Color.White.copy(alpha = 0.75f)
    Row(
        Modifier.springClick(onClick = onClick).clip(RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, description, tint = c, modifier = Modifier.size(20.dp))
        if (label != null) {
            Spacer(Modifier.width(5.dp))
            Text(label, color = c, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

/** Phone media volume: follows the volume buttons, drag or tap to change. */
@Composable
private fun VolumeRow(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val am = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableFloatStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?, i: android.content.Intent?) {
                if (!dragging) level = am.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context, receiver, android.content.IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    fun set(f: Float) {
        level = f.coerceIn(0f, 1f)
        val idx = kotlin.math.round(level * max).toInt()
        if (idx != am.getStreamVolume(AudioManager.STREAM_MUSIC)) runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, 0) }
    }
    val h by androidx.compose.animation.core.animateDpAsState(if (dragging) 8.dp else 4.dp, label = "volH")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.VolumeDown, "Quieter", tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(28.dp)
                .pointerInput(Unit) { detectTapGestures { set(it.x / size.width) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true; set(it.x / size.width) },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        change.consume()
                        set(change.position.x / size.width)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(h).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
            Box(
                Modifier.fillMaxWidth(level.coerceAtLeast(0.001f)).height(h).clip(CircleShape)
                    .background(Color.White.copy(alpha = if (dragging) 0.95f else 0.78f))
            )
        }
        Icon(Icons.Filled.VolumeUp, "Louder", tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
    }
}

/** "🎧 Galaxy Buds · L 80% · R 75% · Case 40%" in one quiet line (or the phone's own output). */
@Composable
private fun OutputLine(
    headset: com.waleve.player.service.HeadsetBattery?,
    fallback: AudioOutputInfo,
    accent: Color,
    onAskPermission: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (headset != null) Icons.Filled.Headphones else fallback.icon,
            contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            headset?.name ?: fallback.label,
            color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        when {
            headset == null -> Unit
            !headset.canRead -> {
                Spacer(Modifier.width(8.dp))
                Text(
                    "Show battery", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp,
                    modifier = Modifier.springClick(onClick = onAskPermission).clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.18f)).padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
            headset.hasSides -> {
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    headset.left?.let { BudBattery("L", it, headset.leftCharging, accent) }
                    headset.right?.let { BudBattery("R", it, headset.rightCharging, accent) }
                    headset.case?.let { BudBattery("Case", it, headset.caseCharging, accent) }
                }
            }
            headset.overall != null -> {
                Spacer(Modifier.width(8.dp))
                BudBattery(null, headset.overall, false, accent)
            }
        }
    }
}

/** A deep, rich version of this colour for the dark background (grey covers stay grey). */
private fun Color.deep(value: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    if (hsv[1] >= 0.2f) hsv[1] = (hsv[1] * 1.12f).coerceAtMost(0.85f)
    hsv[2] = value
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** Light enough to read on the dark background (artist name, buttons that are on). */
private fun Color.bright(): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[1] = if (hsv[1] < 0.2f) hsv[1] * 0.5f else hsv[1].coerceIn(0.30f, 0.48f)
    hsv[2] = hsv[2].coerceAtLeast(0.96f)
    return Color(android.graphics.Color.HSVToColor(hsv))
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
            Text(label, color = NpInk.copy(alpha = 0.72f), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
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
                        isActive -> NpInk.copy(alpha = 0.7f)    // the sung line stands out most
                        isPast -> NpInk.copy(alpha = 0.4f)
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
    val hang = Modifier.hangQuote(text, androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = weight), centered = true)
    Box(modifier) {
      Box(hang) {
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

/** Text / icon colour on the dark, full-screen Now Playing page. */
private val NpInk: androidx.compose.ui.graphics.Color get() = Color.White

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
    // One hue, three lightnesses: the background never brings in colours the cover doesn't have
    val second = remember(tint) { tint.shiftHue(0f, 0.12f) }
    val third = remember(tint) { tint.shiftHue(0f, -0.10f) }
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
