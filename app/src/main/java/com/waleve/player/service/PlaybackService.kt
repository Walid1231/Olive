package com.waleve.player.service

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import android.app.PendingIntent
import android.content.Intent

class PlaybackService : MediaSessionService() {

    @dagger.hilt.EntryPoint
    @dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
    interface Deps {
        fun streamRepository(): com.waleve.player.domain.repository.StreamRepository
        fun streamResolver(): com.waleve.player.data.remote.StreamResolver
        fun okHttpClient(): okhttp3.OkHttpClient
    }

    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        // Player on the lock screen: own channel (shown on the lock screen) + audiobook skip buttons
        PlaybackNotifications.ensureChannel(this)
        setMediaNotificationProvider(OliveNotificationProvider(this))
        // If Android refuses the foreground start, still show the controls as a normal notification
        setListener(object : MediaSessionService.Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                PlaybackNotifications.record(this@PlaybackService, "Android didn't allow the player to start in the foreground")
                val s = mediaSession ?: return
                mainHandler.post { postNormally(s) }
            }
        })

        // Online songs: links fetched on demand, refreshed silently, cached (see StreamEngine)
        val deps = dagger.hilt.android.EntryPointAccessors.fromApplication(applicationContext, Deps::class.java)
        val resolver = deps.streamResolver()
        val engine = StreamEngine(this, deps.streamRepository(), deps.okHttpClient()) { url -> resolver.headersFor(url) }

        // Live Listen Together: a copy of the decoded audio goes to LiveAudioTap (idle unless live)
        val renderers = object : androidx.media3.exoplayer.DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink =
                androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(com.waleve.player.service.live.LiveAudioTap.processor))
                    .build()
        }

        val player = ExoPlayer.Builder(this, renderers)
            .setMediaSourceFactory(
                androidx.media3.exoplayer.source.DefaultMediaSourceFactory(engine.dataSourceFactory)
                    .setLoadErrorHandlingPolicy(engine.loadErrorPolicy)
            )
            .setLoadControl(engine.loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        // Tapping the notification / lock-screen player opens Now Playing
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            com.waleve.player.presentation.PlayerOpenRequest.intent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, PreviousGoesBack(player))
            .setSessionActivity(pendingIntent)
            .setCallback(SessionCallback())
            .build()

        // Audiobooks get ⏪15 / ⏩30 on the lock screen and notification; songs keep previous / next
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = updateButtons()
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) = updateButtons()
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                mainHandler.removeCallbacks(checkPosted)
                if (isPlaying) mainHandler.postDelayed(checkPosted, 4_000)
            }
        })
    }

    private val mainHandler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }
    private var reposted = false

    private val checkPosted = Runnable { checkPostedNow() }

    /** Playing for a few seconds but no player notification? Note why, and try once more. */
    @OptIn(UnstableApi::class)
    private fun checkPostedNow() {
        val s = mediaSession ?: return
        if (!s.player.isPlaying || PlaybackNotifications.isPosted(this) != false) return
        PlaybackNotifications.record(
            this,
            "Playing but no player notification (session added: ${isSessionAdded(s)}, state ${s.player.playbackState}, items ${s.player.mediaItemCount})",
        )
        if (!reposted) {
            reposted = true
            onUpdateNotification(s, true)
        }
    }

    @OptIn(UnstableApi::class)
    private fun postNormally(s: MediaSession) {
        runCatching { super.onUpdateNotification(s, false) }
            .onFailure { PlaybackNotifications.record(this, "Fallback failed: ${it.javaClass.simpleName}: ${it.message}") }
    }

    /** Any error while showing the player is noted; if the foreground start fails, post it normally. */
    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (e: Exception) {
            PlaybackNotifications.record(this, "${e.javaClass.simpleName}: ${e.message}")
            if (startInForegroundRequired) postNormally(session)
        }
    }

    private var bookButtons: Boolean? = null

    @OptIn(UnstableApi::class)
    private fun updateButtons() {
        val session = mediaSession ?: return
        val book = PlaybackNotifications.isAudiobook(session.player.currentMediaItem?.mediaMetadata)
        if (book == bookButtons) return
        bookButtons = book
        session.setMediaButtonPreferences(PlaybackNotifications.buttons(book))
    }

    @OptIn(UnstableApi::class)
    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(PlaybackNotifications.BACK)
                        .add(PlaybackNotifications.FORWARD)
                        .build()
                )
                .setMediaButtonPreferences(
                    PlaybackNotifications.buttons(PlaybackNotifications.isAudiobook(session.player.currentMediaItem?.mediaMetadata))
                )
                .build()

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: androidx.media3.session.SessionCommand,
            args: android.os.Bundle,
        ): com.google.common.util.concurrent.ListenableFuture<androidx.media3.session.SessionResult> {
            when (customCommand.customAction) {
                PlaybackNotifications.ACTION_BACK -> PlaybackNotifications.skip(session.player, -PlaybackNotifications.BACK_MS)
                PlaybackNotifications.ACTION_FORWARD -> PlaybackNotifications.skip(session.player, PlaybackNotifications.FORWARD_MS)
                else -> return com.google.common.util.concurrent.Futures.immediateFuture(
                    androidx.media3.session.SessionResult(androidx.media3.session.SessionResult.RESULT_ERROR_NOT_SUPPORTED)
                )
            }
            return com.google.common.util.concurrent.Futures.immediateFuture(
                androidx.media3.session.SessionResult(androidx.media3.session.SessionResult.RESULT_SUCCESS)
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(checkPosted)
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}

/**
 * ⏮ in the notification, on the lock screen and on headphones goes to the previous song, the same
 * as ⏮ inside Olive. Media3's default restarts the song instead once it's past 3 seconds, so the
 * button looked like it did nothing.
 */
private class PreviousGoesBack(player: androidx.media3.common.Player) : androidx.media3.common.ForwardingPlayer(player) {
    override fun seekToPrevious() {
        if (hasPreviousMediaItem()) seekToPreviousMediaItem() else seekTo(0)
    }
}

/** The User-Agent each YouTube client uses; googlevideo checks it against the link's "c=". */
object YouTubeHeaders {
    const val VR_UA = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    private const val ANDROID_UA = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip"
    private const val MUSIC_UA = "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14) gzip"
    private const val IOS_UA = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
    private const val TV_UA = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    private const val WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val VISIONOS_UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15"

    fun forClient(c: String): Map<String, String> = when {
        c.equals("VISIONOS", true) -> mapOf("User-Agent" to VISIONOS_UA)
        c.equals("ANDROID_VR", true) -> mapOf("User-Agent" to VR_UA)
        c.equals("ANDROID_MUSIC", true) -> mapOf("User-Agent" to MUSIC_UA)
        c.startsWith("ANDROID", true) -> mapOf("User-Agent" to ANDROID_UA)
        c.startsWith("IOS", true) -> mapOf("User-Agent" to IOS_UA)
        c.startsWith("TV", true) -> mapOf("User-Agent" to TV_UA, "Origin" to "https://www.youtube.com", "Referer" to "https://www.youtube.com/")
        else -> mapOf("User-Agent" to WEB_UA, "Origin" to "https://www.youtube.com", "Referer" to "https://www.youtube.com/")
    }
}
