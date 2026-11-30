package com.example.data.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ProMuslimApplication

/**
 * Handles media control taps (Prev, Play/Pause, Next, Stop, and Swipe-Dismiss) from the
 * Qur'an background playback notification via PendingIntent.getBroadcast so controls work
 * reliably on Android 8–16 even when the app is backgrounded or the screen is locked.
 */
class QuranPlaybackActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? ProMuslimApplication
        val player = app?.container?.quranAudioPlayer

        when (action) {
            QuranAudioPlaybackService.ACTION_TOGGLE_PAUSE -> {
                player?.togglePauseResume()
            }
            QuranAudioPlaybackService.ACTION_NEXT -> {
                player?.skipNext()
            }
            QuranAudioPlaybackService.ACTION_PREV -> {
                player?.skipPrevious()
            }
            QuranAudioPlaybackService.ACTION_STOP -> {
                if (player != null) {
                    player.stop()
                } else {
                    QuranAudioPlaybackService.stopService(context)
                }
            }
        }
    }
}
