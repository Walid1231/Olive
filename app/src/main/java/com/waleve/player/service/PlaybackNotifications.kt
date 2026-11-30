package com.waleve.player.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.core.app.NotificationManagerCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import com.google.common.collect.ImmutableList
import com.waleve.player.R

/**
 * The player on the lock screen + in the notification shade.
 * Songs: previous · play/pause · next. Audiobooks also get ⏪15 s and ⏩30 s.
 */
object PlaybackNotifications {
    /** A fresh channel just for the player, visible on the lock screen. */
    const val CHANNEL_ID = "olive_player"
    private const val OLD_CHANNEL_ID = "default_channel_id"

    const val ACTION_BACK = "olive.SKIP_BACK"
    const val ACTION_FORWARD = "olive.SKIP_FORWARD"
    const val BACK_MS = 15_000L
    const val FORWARD_MS = 30_000L
    val BACK = SessionCommand(ACTION_BACK, Bundle.EMPTY)
    val FORWARD = SessionCommand(ACTION_FORWARD, Bundle.EMPTY)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.playback_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.playback_channel_description)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
        // The old Media3 channel may have been hidden on the lock screen; it isn't used any more
        if (nm.getNotificationChannel(OLD_CHANNEL_ID) != null) runCatching { nm.deleteNotificationChannel(OLD_CHANNEL_ID) }
    }

    fun isAudiobook(item: MediaMetadata?): Boolean = item?.mediaType == MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER

    @OptIn(UnstableApi::class)
    fun buttons(audiobook: Boolean): List<CommandButton> = if (!audiobook) emptyList() else listOf(
        CommandButton.Builder(CommandButton.ICON_SKIP_BACK_15).setSessionCommand(BACK).setDisplayName("Back 15 seconds").build(),
        CommandButton.Builder(CommandButton.ICON_SKIP_FORWARD_30).setSessionCommand(FORWARD).setDisplayName("Forward 30 seconds").build(),
    )

    /** Seek by [deltaMs] without running past the end. */
    fun skip(player: Player, deltaMs: Long) {
        val d = player.duration
        val to = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        player.seekTo(if (d > 0) to.coerceAtMost((d - 500).coerceAtLeast(0L)) else to)
    }

    /** What stops the player from showing on the lock screen (that the app can see), or null. */
    enum class Problem { NOTIFICATIONS_OFF, CHANNEL_OFF, HIDDEN_ON_LOCK_SCREEN }

    fun problem(context: Context): Problem? {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return Problem.NOTIFICATIONS_OFF
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(CHANNEL_ID) ?: return null
            if (ch.importance == NotificationManager.IMPORTANCE_NONE) return Problem.CHANNEL_OFF
            if (ch.lockscreenVisibility == Notification.VISIBILITY_SECRET) return Problem.HIDDEN_ON_LOCK_SCREEN
        }
        return null
    }

    private const val DIAG = "player_notification_diag"

    /** Something kept the player off the lock screen / shade (shown by "Check why" in settings). */
    fun record(context: Context, what: String) {
        android.util.Log.w("OlivePlayer", what)
        context.getSharedPreferences(DIAG, Context.MODE_PRIVATE).edit()
            .putString("issue", what.take(200)).putLong("at", System.currentTimeMillis()).apply()
    }

    /** Is the player's notification posted right now? (null = can't tell) */
    @OptIn(UnstableApi::class)
    fun isPosted(context: Context): Boolean? = runCatching {
        context.getSystemService(NotificationManager::class.java)?.activeNotifications
            ?.any { it.id == DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID }
    }.getOrNull()

    /** Plain facts about why the player might not show, label → value. */
    fun diagnose(context: Context): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        out += "Phone" to "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        out += "Notifications" to if (NotificationManagerCompat.from(context).areNotificationsEnabled()) "allowed" else "OFF"
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            out += "Notification permission" to if (granted) "granted" else "NOT granted"
        }
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            val ch = nm.getNotificationChannel(CHANNEL_ID)
            out += "Music controls" to if (ch == null) "not created yet" else {
                val imp = when (ch.importance) {
                    NotificationManager.IMPORTANCE_NONE -> "OFF"; NotificationManager.IMPORTANCE_MIN -> "minimised"
                    NotificationManager.IMPORTANCE_LOW -> "silent"; else -> "on"
                }
                val lock = when (ch.lockscreenVisibility) {
                    Notification.VISIBILITY_SECRET -> "HIDDEN on lock screen"; Notification.VISIBILITY_PRIVATE -> "private on lock screen"
                    else -> "shown on lock screen"
                }
                "$imp · $lock"
            }
        }
        out += "Player notification" to when (isPosted(context)) { true -> "showing now"; false -> "NOT posted"; null -> "unknown" }
        val am = context.getSystemService(android.app.ActivityManager::class.java)
        @Suppress("DEPRECATION")
        val svc = runCatching { am?.getRunningServices(100)?.firstOrNull { it.service.className == PlaybackService::class.java.name } }.getOrNull()
        out += "Player service" to when { svc == null -> "not running"; svc.foreground -> "running in foreground"; else -> "running, NOT in foreground" }
        if (Build.VERSION.SDK_INT >= 28) out += "Background use" to if (am?.isBackgroundRestricted == true) "RESTRICTED" else "allowed"
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        out += "Battery optimisation" to if (pm?.isIgnoringBatteryOptimizations(context.packageName) == true) "off for Olive" else "on"
        val prefs = context.getSharedPreferences(DIAG, Context.MODE_PRIVATE)
        prefs.getString("issue", null)?.let {
            out += "Last problem" to "$it · ${android.text.format.DateUtils.getRelativeTimeSpanString(prefs.getLong("at", 0L))}"
        }
        return out
    }

    /** Olive's notification settings (the player's own page when notifications are on). */
    fun settingsIntent(context: Context, problem: Problem?): Intent = when {
        Build.VERSION.SDK_INT >= 26 && problem != Problem.NOTIFICATIONS_OFF ->
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        Build.VERSION.SDK_INT >= 26 ->
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** Media3's notification on our lock-screen channel; audiobooks show ⏪15 · ▶ · ⏩30 when folded. */
@UnstableApi
class OliveNotificationProvider(context: Context) : DefaultMediaNotificationProvider(
    context,
    { DEFAULT_NOTIFICATION_ID },
    PlaybackNotifications.CHANNEL_ID,
    R.string.playback_channel_name,
) {
    init { setSmallIcon(R.drawable.ic_w_music) }

    override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        showPauseButton: Boolean,
    ): ImmutableList<CommandButton> {
        val base = super.getMediaButtons(session, playerCommands, mediaButtonPreferences, showPauseButton)
        val back = base.firstOrNull { it.sessionCommand?.customAction == PlaybackNotifications.ACTION_BACK } ?: return base
        val forward = base.firstOrNull { it.sessionCommand?.customAction == PlaybackNotifications.ACTION_FORWARD } ?: return base
        val playPause = base.firstOrNull { it.playerCommand == Player.COMMAND_PLAY_PAUSE } ?: return base
        val prev = base.filter { it.playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS || it.playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM }
        val next = base.filter { it.playerCommand == Player.COMMAND_SEEK_TO_NEXT || it.playerCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM }
        return ImmutableList.builder<CommandButton>()
            .add(back.inCompactView(0)).addAll(prev)
            .add(playPause.inCompactView(1))
            .addAll(next).add(forward.inCompactView(2))
            .build()
    }

    private fun CommandButton.inCompactView(index: Int): CommandButton {
        val b = CommandButton.Builder(icon)
            .setDisplayName(displayName)
            .setEnabled(isEnabled)
            .setExtras(Bundle(extras).apply { putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, index) })
        val cmd = sessionCommand
        if (cmd != null) b.setSessionCommand(cmd) else b.setPlayerCommand(playerCommand)
        return b.build()
    }
}
