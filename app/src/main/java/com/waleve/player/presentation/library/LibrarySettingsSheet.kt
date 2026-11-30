package com.waleve.player.presentation.library

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.waleve.player.presentation.components.springClick
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.waleve.player.data.cover.CoverArtFetcher
import com.waleve.player.data.cover.LibraryPrefs
import com.waleve.player.domain.repository.LocalMusicRepository
import com.waleve.player.presentation.components.GlassButton
import com.waleve.player.presentation.components.glass
import com.waleve.player.presentation.theme.GlassAccent
import com.waleve.player.presentation.theme.GlassAccentDeep
import com.waleve.player.presentation.theme.GlassInk
import com.waleve.player.presentation.theme.GlassSub
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibrarySettingsViewModel @Inject constructor(
    private val prefs: LibraryPrefs,
    private val covers: CoverArtFetcher,
    private val library: LocalMusicRepository,
    private val tracker: com.waleve.player.data.history.ListeningTracker,
    private val forYou: com.waleve.player.data.history.ForYouEngine,
) : ViewModel() {
    /** "Learn from what I play" is on unless history is paused. */
    val historyPaused = tracker.paused
    fun setLearn(on: Boolean) = tracker.setPaused(!on)

    fun clearHistory() = viewModelScope.launch {
        tracker.clearHistory()
        forYou.clearAll()
        flash("Listening history cleared")
    }

    fun resetNotInterested() = viewModelScope.launch {
        forYou.clearBlocked()
        flash("Not interested list cleared")
    }

    private suspend fun flash(msg: String) {
        _working.value = msg
        kotlinx.coroutines.delay(2500)
        if (_working.value == msg) _working.value = null
    }

    val hideJunk = prefs.hideJunk
    val autoCovers = prefs.autoCovers
    private val _working = MutableStateFlow<String?>(null)
    val working = _working.asStateFlow()

    fun setHideJunk(on: Boolean) { prefs.setHideJunk(on); rescan() }
    fun setAutoCovers(on: Boolean) { prefs.setAutoCovers(on); if (on) { covers.resetMisses(); findCovers() } }

    fun rescan() = viewModelScope.launch {
        _working.value = "Scanning your phone…"
        runCatching { library.scanMusic() }
        _working.value = null
    }

    fun findCovers() = viewModelScope.launch {
        _working.value = "Looking for missing covers…"
        runCatching { covers.run(maxLookups = 150) }
        val n = covers.found.value
        _working.value = if (n > 0) "Added $n cover${if (n == 1) "" else "s"}" else "No new covers found"
        kotlinx.coroutines.delay(2500)
        _working.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySettingsSheet(onDismiss: () -> Unit, vm: LibrarySettingsViewModel = hiltViewModel()) {
    val hideJunk by vm.hideJunk.collectAsStateWithLifecycle()
    val autoCovers by vm.autoCovers.collectAsStateWithLifecycle()
    val working by vm.working.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = com.waleve.player.presentation.theme.GlassPanel,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, tint = GlassAccentDeep, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text("Settings", color = GlassInk, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
            // ── Appearance ──
            val themeVm: com.waleve.player.presentation.theme.ThemeViewModel = hiltViewModel()
            val appearance by themeVm.mode.collectAsStateWithLifecycle()
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), alpha = 0.9f).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Appearance", color = GlassInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Dark glass keeps the blurred cover behind everything", color = GlassSub, fontSize = 12.sp)
                Spacer(Modifier.size(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.waleve.player.presentation.components.GlassChip("Auto", appearance == 0, { themeVm.setMode(0) }, icon = Icons.Rounded.BrightnessAuto)
                    com.waleve.player.presentation.components.GlassChip("Light", appearance == 1, { themeVm.setMode(1) }, icon = Icons.Rounded.LightMode)
                    com.waleve.player.presentation.components.GlassChip("Dark", appearance == 2, { themeVm.setMode(2) }, icon = Icons.Rounded.DarkMode)
                }
            }
            // ── Player on the lock screen ──
            val lockCtx = androidx.compose.ui.platform.LocalContext.current
            var lockProblem by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(com.waleve.player.service.PlaybackNotifications.problem(lockCtx))
            }
            // Re-check when coming back from the phone's settings
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                lockProblem = com.waleve.player.service.PlaybackNotifications.problem(lockCtx)
                onPauseOrDispose { }
            }
            Row(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), alpha = 0.9f).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Player on lock screen", color = GlassInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        when (lockProblem) {
                            null -> "Pause and skip from the lock screen. Not showing? Turn on lock screen notifications for Olive."
                            com.waleve.player.service.PlaybackNotifications.Problem.NOTIFICATIONS_OFF -> "Olive's notifications are off, so the player can't show on the lock screen"
                            com.waleve.player.service.PlaybackNotifications.Problem.CHANNEL_OFF -> "\"Music controls\" notifications are turned off"
                            com.waleve.player.service.PlaybackNotifications.Problem.HIDDEN_ON_LOCK_SCREEN -> "\"Music controls\" are hidden on the lock screen"
                        },
                        color = if (lockProblem == null) GlassSub else Color(0xFFE5484D), fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                GlassButton(
                    if (lockProblem == null) "Settings" else "Turn on",
                    { runCatching { lockCtx.startActivity(com.waleve.player.service.PlaybackNotifications.settingsIntent(lockCtx, lockProblem)) } },
                    height = 40.dp,
                )
            }
            // "Check why": plain facts about what keeps the player away (screenshot-friendly)
            var lockFacts by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
            Text(
                if (lockFacts == null) "Not showing? Check why" else "Hide check",
                color = GlassAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.springClick {
                    lockFacts = if (lockFacts == null) com.waleve.player.service.PlaybackNotifications.diagnose(lockCtx) else null
                }.padding(vertical = 2.dp),
            )
            lockFacts?.let { facts ->
                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                    lockFacts = com.waleve.player.service.PlaybackNotifications.diagnose(lockCtx)
                    onPauseOrDispose { }
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GlassInk.copy(alpha = 0.05f)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Play a song, then open this. A screenshot of it shows what's wrong.", color = GlassSub, fontSize = 11.5.sp)
                    facts.forEach { (label, value) ->
                        val bad = Regex("\\b(OFF|NOT|HIDDEN|RESTRICTED)\\b").containsMatchIn(value) || label == "Last problem"
                        Row {
                            Text(label, color = GlassSub, fontSize = 12.sp, modifier = Modifier.width(132.dp))
                            Text(value, color = if (bad) Color(0xFFE5484D) else GlassInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
            }
            SettingRow("Hide voice notes & recordings", "WhatsApp voice notes, call recordings, ringtones and clips under 20 s", hideJunk, vm::setHideJunk)
            SettingRow("Find missing covers online", "Songs and audiobooks without artwork get a matching cover", autoCovers, vm::setAutoCovers)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Rescan phone", { vm.rescan() }, Modifier.weight(1f), icon = Icons.Rounded.Refresh, enabled = working == null, height = 46.dp)
                GlassButton("Find covers", { vm.findCovers() }, Modifier.weight(1f), icon = Icons.Rounded.Image, enabled = working == null && autoCovers, height = 46.dp)
            }
            working?.let { Text(it, color = GlassAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp) }

            // ── For you ──
            val historyPaused by vm.historyPaused.collectAsStateWithLifecycle()
            SettingRow(
                "Learn from what I play",
                "For you suggests songs and audiobooks from what you listen to, finish or skip. Stays on this phone.",
                !historyPaused, vm::setLearn,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Clear history", { vm.clearHistory() }, Modifier.weight(1f), icon = Icons.Rounded.History, height = 46.dp)
                GlassButton("Reset hidden", { vm.resetNotInterested() }, Modifier.weight(1f), icon = Icons.Rounded.RestartAlt, height = 46.dp)
            }

            // ── App ──
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val updateVm: com.waleve.player.presentation.update.AppUpdateViewModel = hiltViewModel()
            val checking by updateVm.checking.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(Unit) {
                updateVm.messages.collect { android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_SHORT).show() }
            }
            Text("App · version ${com.waleve.player.BuildConfig.VERSION_NAME}", color = GlassSub, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(if (checking) "Checking…" else "Check for updates", { updateVm.checkNow() }, Modifier.weight(1f), icon = Icons.Rounded.SystemUpdate, enabled = !checking, height = 46.dp)
                GlassButton("Add widget", { com.waleve.player.widget.WidgetPin.request(ctx) }, Modifier.weight(1f), icon = Icons.Rounded.Widgets, height = 46.dp)
            }
            var streamingCheck by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            GlassButton("Streaming check", { streamingCheck = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Speed, height = 46.dp)
            if (streamingCheck) com.waleve.player.presentation.settings.StreamingCheckSheet(onDismiss = { streamingCheck = false })
        }
    }
}

@Composable
private fun SettingRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), alpha = 0.9f).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = GlassInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(sub, color = GlassSub, fontSize = 12.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = GlassAccent, checkedThumbColor = Color.White))
    }
}
