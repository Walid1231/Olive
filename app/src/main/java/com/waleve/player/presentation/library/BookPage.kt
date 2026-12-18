package com.waleve.player.presentation.library

import com.waleve.player.presentation.components.hangQuote
import com.waleve.player.presentation.components.staggerIn
import com.waleve.player.presentation.components.barInset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleve.player.domain.model.Song
import com.waleve.player.presentation.components.Artwork
import com.waleve.player.presentation.components.GlassIconButton
import com.waleve.player.presentation.components.GlassProgress
import com.waleve.player.presentation.components.GradientButton
import com.waleve.player.presentation.components.glass
import com.waleve.player.presentation.components.rememberCoverColor
import com.waleve.player.presentation.components.springClick
import com.waleve.player.presentation.theme.GlassAccent
import com.waleve.player.presentation.theme.GlassDanger
import com.waleve.player.presentation.theme.GlassInk
import com.waleve.player.presentation.theme.GlassMenu
import com.waleve.player.presentation.theme.GlassSub

/** An audiobook's own page: big cover, one Resume button, every chapter with how far you got. */
@Composable
fun BookPage(
    albumName: String,
    artistName: String,
    chapters: List<Song>,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    viewModel: LibraryViewModel,
    deleteSongs: (List<Song>) -> Unit,
) {
    val pvm: com.waleve.player.presentation.player.PlayerViewModel = hiltViewModel()
    val ps by pvm.playerState.collectAsStateWithLifecycle()
    val posVersion by viewModel.positionsVersion.collectAsStateWithLifecycle()

    val progress = remember(chapters, posVersion) { chapters.map { viewModel.chapterProgress(it) } }
    val bookFrac = remember(chapters, posVersion) { viewModel.bookProgress(chapters) }
    val resumeAt = remember(chapters, posVersion) { viewModel.resumeIndex(chapters) }
    val total = chapters.sumOf { it.duration }
    val left = (total * (1f - bookFrac)).toLong()
    val started = progress.any { it > 0f }
    val finished = bookFrac >= 0.995f
    val current = ps.currentSong?.takeIf { s -> chapters.any { it.id == s.id } }
    val tint = rememberCoverColor(chapters.firstOrNull()?.albumArtUri, GlassAccent)

    fun play(index: Int, fromStart: Boolean = false) {
        if (chapters.isEmpty()) return
        if (fromStart) {
            pvm.playbackController.setQueue(chapters, index, 0L)
            pvm.onSongPlayed(chapters[index].id)
        } else onSongClick(chapters, index)
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // The slim title bar shows once the big cover has scrolled away
    val showBar by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 1 ||
                (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > 420)
        }
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp + barInset),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, onBack, contentDescription = "Back")
                Spacer(Modifier.width(12.dp))
                Text("Audiobook", color = GlassSub, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.Delete, { deleteSongs(chapters) }, tint = GlassDanger, contentDescription = "Delete book")
            }
        }
        // ── Cover + name ── (shrinks, lifts and fades a little as you scroll: parallax)
        item {
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer {
                        val off = if (listState.firstVisibleItemIndex == 1) listState.firstVisibleItemScrollOffset.toFloat()
                            else if (listState.firstVisibleItemIndex > 1) size.height else 0f
                        val f = (off / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        translationY = off * 0.45f
                        scaleX = 1f - 0.12f * f; scaleY = 1f - 0.12f * f
                        alpha = 1f - 0.85f * f
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.40f), tint.copy(alpha = 0.10f), Color.Transparent)))
                    .padding(top = 22.dp, bottom = 6.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Artwork(
                    chapters.firstOrNull()?.albumArtUri,
                    Modifier.size(196.dp).shadow(26.dp, RoundedCornerShape(24.dp), ambientColor = tint, spotColor = tint),
                    corner = 24.dp, seed = albumName.hashCode(),
                )
                Spacer(Modifier.height(16.dp))
                val bookTitle = albumName.ifBlank { "Untitled" }
                Text(
                    bookTitle, color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp,
                    lineHeight = 28.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    modifier = Modifier.hangQuote(bookTitle, androidx.compose.ui.text.TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), centered = true),
                )
                Spacer(Modifier.height(4.dp))
                Text(artistName, color = GlassSub, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text(
                    buildString {
                        append("${chapters.size} ${if (chapters.size == 1) "chapter" else "chapters"} · ${formatLength(total)}")
                        if (started && !finished) append(" · ${formatLength(left)} left")
                        if (finished) append(" · Finished")
                    },
                    color = GlassSub, fontSize = 12.5.sp,
                )
            }
        }
        // ── Progress + Resume ──
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (started) GlassProgress(bookFrac.coerceIn(0f, 1f), Modifier.fillMaxWidth())
                val resumeCh = chapters.getOrNull(resumeAt)
                val label = when {
                    chapters.isEmpty() -> "Nothing here any more"
                    finished -> "Listen again"
                    !started -> "Start listening"
                    chapters.size > 1 -> "Resume · Chapter ${resumeAt + 1} · ${formatClock(resumeCh?.let { viewModel.chapterPosition(it) } ?: 0L)}"
                    else -> "Resume · ${formatClock(resumeCh?.let { viewModel.chapterPosition(it) } ?: 0L)}"
                }
                GradientButton(
                    label,
                    { if (finished) play(0, fromStart = true) else play(resumeAt) },
                    Modifier.fillMaxWidth(),
                    icon = if (finished) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                    enabled = chapters.isNotEmpty(),
                    height = 52.dp,
                )
            }
        }
        // ── Chapters ──
        if (chapters.size > 1) item {
            Text("Chapters", color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        }
        itemsIndexed(chapters, key = { _, s -> "ch_${s.id}" }) { i, ch ->
            ChapterRow(
                number = i + 1,
                song = ch,
                progress = progress.getOrElse(i) { 0f },
                positionMs = remember(ch, posVersion) { viewModel.chapterPosition(ch) },
                isCurrent = current?.id == ch.id,
                isPlaying = current?.id == ch.id && ps.isPlaying,
                accent = tint,
                onClick = { if (current?.id == ch.id) pvm.playPause() else play(i) },
                onPlayFromStart = { play(i, fromStart = true) },
                onMoveToSongs = { viewModel.toggleAudiobook(ch) },
                onDelete = { deleteSongs(listOf(ch)) },
                modifier = Modifier.staggerIn("ch${ch.id}"),
            )
        }
    }
    // Slim frosted title bar
    androidx.compose.animation.AnimatedVisibility(
        visible = showBar,
        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) +
            androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(220)) { -it / 3 },
        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)
                .glass(RoundedCornerShape(22.dp), alpha = 0.94f)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, onBack, contentDescription = "Back")
            Spacer(Modifier.width(10.dp))
            Artwork(chapters.firstOrNull()?.albumArtUri, Modifier.size(34.dp), corner = 8.dp, seed = albumName.hashCode())
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(albumName, color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (bookFrac in 0.001f..0.995f) "${(bookFrac * 100).toInt()}% · ${formatLength(left)} left" else artistName,
                    color = GlassSub, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(com.waleve.player.presentation.components.GlassGradient)
                    .springClick { if (current != null) pvm.playPause() else if (finished) play(0, fromStart = true) else play(resumeAt) },
                contentAlignment = Alignment.Center,
            ) {
                com.waleve.player.presentation.components.PlayPauseIcon(
                    playing = current != null && ps.isPlaying, color = Color.White, modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    }
}

@Composable
private fun ChapterRow(
    number: Int,
    song: Song,
    progress: Float,
    positionMs: Long,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onPlayFromStart: () -> Unit,
    onMoveToSongs: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = progress >= 0.995f
    val ring by animateFloatAsState(progress.coerceIn(0f, 1f), label = "ring")
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .springClick(pressedScale = 0.98f, onClick = onClick)
            .glass(RoundedCornerShape(20.dp), alpha = if (isCurrent) 0.85f else 0.55f)
            .then(if (isCurrent) Modifier.background(accent.copy(alpha = 0.14f)) else Modifier)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Number in a ring that fills as you listen; a tick when finished
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(40.dp)) {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2
                drawArc(
                    color = GlassInk.copy(alpha = 0.10f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke),
                )
                if (ring > 0f) drawArc(
                    color = if (done) GlassAccent else accent, startAngle = -90f, sweepAngle = 360f * ring, useCenter = false,
                    topLeft = Offset(inset, inset), size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            when {
                isPlaying -> Icon(Icons.Rounded.GraphicEq, "Playing", tint = accent, modifier = Modifier.size(20.dp))
                done -> Icon(Icons.Rounded.Check, "Finished", tint = GlassAccent, modifier = Modifier.size(20.dp))
                else -> Text("$number", color = if (isCurrent) accent else GlassInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = if (isCurrent) accent else GlassInk, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp,
                maxLines = 2, lineHeight = 19.sp, overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    done -> "Finished · ${formatLength(song.duration)}"
                    progress > 0f -> "${formatLength((song.duration - positionMs).coerceAtLeast(0L))} left · ${formatLength(song.duration)}"
                    else -> formatLength(song.duration)
                },
                style = com.waleve.player.presentation.components.tabularNums, color = GlassSub, fontSize = 12.sp, maxLines = 1,
            )
        }
        Box {
            Icon(
                Icons.Rounded.MoreVert, "More", tint = GlassSub,
                modifier = Modifier.size(40.dp).clip(CircleShape).springClick { menu = true }.padding(9.dp),
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = GlassMenu) {
                DropdownMenuItem(
                    text = { Text("Play from start", color = GlassInk) },
                    leadingIcon = { Icon(Icons.Rounded.Replay, null, tint = GlassAccent) },
                    onClick = { menu = false; onPlayFromStart() },
                )
                DropdownMenuItem(
                    text = { Text("Move to Songs", color = GlassInk) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = GlassAccent) },
                    onClick = { menu = false; onMoveToSongs() },
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = GlassDanger) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = GlassDanger) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

/** "6h 40m" / "25m" / "<1m". */
private fun formatLength(ms: Long): String {
    val m = ms / 60_000
    return when {
        m >= 60 -> "${m / 60}h ${m % 60}m"
        m >= 1 -> "${m}m"
        else -> "<1m"
    }
}

/** "1:02:05" / "12:40". */
private fun formatClock(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
