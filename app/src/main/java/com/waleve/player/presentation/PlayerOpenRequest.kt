package com.waleve.player.presentation

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow

/** Tapping the player notification (or lock-screen player) opens Now Playing, not just the app. */
object PlayerOpenRequest {
    const val ACTION = "com.waleve.player.OPEN_PLAYER"

    val pending = MutableStateFlow(false)

    fun intent(context: android.content.Context): Intent =
        Intent(context, com.waleve.player.MainActivity::class.java)
            .setAction(ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)

    fun handle(intent: Intent?) {
        if (intent?.action == ACTION) pending.value = true
    }
}
