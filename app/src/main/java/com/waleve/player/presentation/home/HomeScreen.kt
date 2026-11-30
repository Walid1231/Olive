package com.waleve.player.presentation.home

import androidx.compose.material.icons.rounded.AutoAwesome
import com.waleve.player.presentation.components.staggerItem
import com.waleve.player.presentation.components.barInset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import com.waleve.player.presentation.components.springClick
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleve.player.domain.model.Song
import com.waleve.player.presentation.components.Artwork
import com.waleve.player.presentation.components.Avatar
import com.waleve.player.presentation.components.GlassChip
import com.waleve.player.presentation.components.GlassGradientH
import com.waleve.player.presentation.components.GlassIconButton
import com.waleve.player.presentation.components.GlassProgress
import com.waleve.player.presentation.components.GradientButton
import com.waleve.player.presentation.components.Overline
import com.waleve.player.presentation.components.PhotoCard
import com.waleve.player.presentation.components.SectionHeader
import com.waleve.player.presentation.components.SongListItem
import com.waleve.player.presentation.components.glass
import com.waleve.player.presentation.theme.GlassAccent
import com.waleve.player.presentation.theme.GlassInk
import com.waleve.player.presentation.theme.GlassMuted
import com.waleve.player.presentation.theme.GlassSub
import java.util.Calendar

/** Home (Figma "01 Home"): greeting, search, chips, continue listening, recently played, quick picks. */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isNightMode: Boolean,
    onThemeToggle: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchOnline: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenLibrary: (Int) -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    notificationCount: Int = 0,
    currentPlayingSongId: Long? = null,
) {
    val continueListening by viewModel.continueListening.collectAsStateWithLifecycle()
    val allAudiobooks by viewModel.audiobooks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val songCount by viewModel.songCount.collectAsStateWithLifecycle()

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }
    val firstName = profile?.displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() && it != "Unknown" } ?: "there"
    val quickPicks = (mostPlayed.ifEmpty { recentlyPlayed }).take(6)

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp + barInset),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // ── Header ──
        staggerItem("home_1") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting, color = GlassSub, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(firstName, color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        Icon(androidx.compose.material.icons.Icons.Rounded.AutoAwesome, null, tint = GlassAccent, modifier = Modifier.size(20.dp))
                    }
                }
                var sleepSheet by remember { mutableStateOf(false) }
                GlassIconButton(Icons.Rounded.Bedtime, { sleepSheet = true }, contentDescription = "Sleep timer")
                if (sleepSheet) com.waleve.player.presentation.player.SleepTimerSheet(onDismiss = { sleepSheet = false })
                Spacer(Modifier.width(8.dp))
                Box {
                    GlassIconButton(
                        Icons.Rounded.Notifications, onOpenFriends,
                        contentDescription = if (notificationCount > 0) "Inbox, $notificationCount new" else "Inbox",
                    )
                    com.waleve.player.presentation.components.CountBadge(
                        notificationCount,
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-5).dp),
                        ring = com.waleve.player.presentation.theme.GlassPanel,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Avatar(profile?.avatarUrl, profile?.displayName ?: "Olive", 44.dp, Modifier.springClick(onClick = onOpenProfile))
            }
        }
        // ── Search pill ──
        staggerItem("home_2") {
            Row(
                Modifier.springClick(onClick = onSearchOnline).fillMaxWidth().glass(RoundedCornerShape(26.dp), alpha = 0.7f).padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = GlassSub, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Search songs, audiobooks, artists…", color = GlassMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        // ── Music access (shown only until granted) ──
        staggerItem("home_3") { com.waleve.player.presentation.components.StoragePermissionCard(onGranted = viewModel::scanMusic) }
        if (isScanning && songCount == 0) {
            staggerItem("home_4") {
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp), alpha = 0.7f).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = GlassAccent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Finding songs and audiobooks on your phone…", color = GlassInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
        // ── New: home-screen widget (until added or dismissed) ──
        staggerItem("home_5") {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val tipPrefs = remember { ctx.getSharedPreferences("tips", android.content.Context.MODE_PRIVATE) }
            var showTip by remember { mutableStateOf(!tipPrefs.getBoolean("widget_tip_done", false) && !com.waleve.player.widget.WidgetPin.isAdded(ctx)) }
            androidx.compose.animation.AnimatedVisibility(showTip) {
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), alpha = 0.8f).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(GlassGradientH), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Widgets, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("New: Olive widget", color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text("Play, pause and skip from your home screen", color = GlassSub, fontSize = 12.sp)
                    }
                    GradientButton("Add", {
                        com.waleve.player.widget.WidgetPin.request(ctx)
                        tipPrefs.edit().putBoolean("widget_tip_done", true).apply(); showTip = false
                    }, height = 36.dp)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Close, "Dismiss", tint = GlassMuted,
                        modifier = Modifier.size(28.dp).padding(4.dp).springClick {
                            tipPrefs.edit().putBoolean("widget_tip_done", true).apply(); showTip = false
                        },
                    )
                }
            }
        }
        // ── Chips ──
        staggerItem("home_6") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip("For you", true, {})
                GlassChip("Songs", false, { onOpenLibrary(0) }, count = songCount.takeIf { it > 0 })
                GlassChip("Audiobooks", false, { onOpenLibrary(1) }, count = allAudiobooks.size.takeIf { it > 0 })
                GlassChip("Downloads", false, onOpenDownloads)
            }
        }
        // ── Continue listening ──
        continueListening.firstOrNull()?.let { last ->
            staggerItem("home_7") {
                // Follows the player: if this book is loaded, the card shows its live state
                val pvm: com.waleve.player.presentation.player.PlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val ps by pvm.playerState.collectAsStateWithLifecycle()
                val now = ps.currentSong?.takeIf { it.isAudiobook && it.album == last.album && it.artist == last.artist }
                val ch = now ?: last
                val book = allAudiobooks.filter { it.album == ch.album && it.artist == ch.artist }
                val idx = book.indexOfFirst { it.id == ch.id }.coerceAtLeast(0)
                // Same real progress as the Library (saved positions; finished chapters = 100%)
                val posVersion by viewModel.positionsVersion.collectAsStateWithLifecycle()
                val frac = remember(book, posVersion) { viewModel.bookProgress(book) }
                val left = (book.sumOf { it.duration } * (1f - frac)).toLong()
                val playingHere = now != null && ps.isPlaying
                // A soft wash of the book's own cover colour
                val tint = com.waleve.player.presentation.components.rememberCoverColor(ch.albumArtUri, GlassAccent)
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp), alpha = 0.72f)
                        .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.28f), tint.copy(alpha = 0.06f), Color.Transparent)))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(
                        ch.albumArtUri,
                        Modifier.size(104.dp).shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = tint, spotColor = tint),
                        corner = 18.dp, seed = ch.album.hashCode(),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Overline(if (playingHere) "Now listening" else "Continue listening")
                        Text(ch.album.ifBlank { ch.title }, color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 2, lineHeight = 21.sp, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                if (book.size > 1) append("Chapter ${idx + 1} of ${book.size}  ·  ")
                                append(if (frac >= 0.985f) "Finished" else "${formatLeft(left)} left")
                            },
                            color = GlassSub, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        GlassProgress(frac.coerceIn(0f, 1f))
                        when {
                            ps.isLoading && now != null -> GradientButton("Loading…", {}, height = 34.dp, loading = true)
                            playingHere -> GradientButton("Pause", { pvm.playbackController.pause() }, icon = Icons.Rounded.Pause, height = 34.dp)
                            now != null -> GradientButton("Resume", { pvm.playbackController.play() }, icon = Icons.Rounded.PlayArrow, height = 34.dp)
                            else -> GradientButton("Resume", { onSongClick(book.ifEmpty { listOf(ch) }, if (book.isEmpty()) 0 else idx) }, icon = Icons.Rounded.PlayArrow, height = 34.dp)
                        }
                    }
                }
            }
        }
        // ── Recently played ──
        if (recentlyPlayed.isNotEmpty()) {
            staggerItem("home_8") { SectionHeader("Recently played", action = "See all", onAction = { onOpenLibrary(0) }) }
            staggerItem("home_9") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyPlayed.take(12), key = { "r_${it.id}" }) { song ->
                        PhotoCard(
                            model = song.albumArtUri, title = song.title, subtitle = song.artist,
                            seed = song.title.hashCode(),
                            onClick = { onSongClick(recentlyPlayed, recentlyPlayed.indexOf(song)) },
                            modifier = Modifier.width(132.dp).aspectRatio(0.8f),
                        )
                    }
                }
            }
        }
        // ── Quick picks ──
        if (quickPicks.isNotEmpty()) {
            staggerItem("home_10") { SectionHeader("Quick picks", action = "Shuffle", onAction = { val s = quickPicks.shuffled(); onSongClick(s, 0) }) }
            staggerItem("home_11") {
                Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), alpha = 0.55f).padding(6.dp)) {
                    quickPicks.forEachIndexed { i, song ->
                        SongListItem(
                            song = song,
                            onClick = { onSongClick(quickPicks, i) },
                            onFavoriteClick = {},
                            onAddToPlaylist = {},
                            isPlaying = song.id == currentPlayingSongId,
                        )
                    }
                }
            }
        }
        // ── Empty state ──
        if (recentlyPlayed.isEmpty() && mostPlayed.isEmpty() && continueListening.isEmpty()) {
            staggerItem("home_12") {
                Column(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp), alpha = 0.55f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(GlassGradientH), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LibraryMusic, null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(if (songCount > 0) "Your music is ready" else "Let's find your music", color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (songCount > 0) "$songCount songs in your library. Play something and it'll show up here."
                        else "Olive scans your phone for music and audiobooks, or search online to stream and download.",
                        color = GlassSub, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isScanning) CircularProgressIndicator(Modifier.size(24.dp), color = GlassAccent, strokeWidth = 2.dp)
                        else com.waleve.player.presentation.components.GlassButton("Rescan", viewModel::scanMusic, icon = Icons.Rounded.Refresh, height = 40.dp)
                        GradientButton(if (songCount > 0) "Open library" else "Search online", { if (songCount > 0) onOpenLibrary(0) else onSearchOnline() }, height = 40.dp)
                    }
                }
            }
        }
    }
}

/** "2h 15m" / "40m" (at least 1m). */
private fun formatLeft(ms: Long): String {
    val m = (ms / 60_000).coerceAtLeast(1)
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}
