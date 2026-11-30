package com.example.data.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.ProMuslimApplication
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage

/**
 * Hardened Foreground Media Playback Service for uninterrupted background Qur'an recitation
 * with lock-screen / notification shade Play-Pause, Previous, Next, and Stop controls.
 *
 * Key Android 12–16 reliability guarantees:
 * - Always calls startForeground() synchronously on entry to onStartCommand() before any early exit
 *   so ForegroundServiceDidNotStartInTimeException can never occur.
 * - Uses PendingIntent.getBroadcast() targeting QuranPlaybackActionReceiver for all action buttons
 *   and swipe-delete intent so background control taps are never blocked by Android 8+ background limits.
 * - Updates the active notification in-place via NotificationManager.notify() while running instead
 *   of repeatedly calling startForegroundService() on every verse transition.
 */
class QuranAudioPlaybackService : Service() {

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel(this)
        val app = application as? ProMuslimApplication
        val player = app?.container?.quranAudioPlayer
        val state = player?.playbackState?.value

        // CRITICAL: Call startForeground() synchronously FIRST before any stopSelf() branch
        // so Android 12–16 never crashes with ForegroundServiceDidNotStartInTimeException.
        val initialNotification = if (state != null && state.hasActiveSession) {
            buildNotification(this, state)
        } else {
            buildEmptyShutdownNotification(this)
        }
        val enteredForeground = startForegroundCompat(NOTIFICATION_ID, initialNotification)

        if (app == null || player == null) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> {
                player.togglePauseResume()
                refreshNotificationFromState(player.playbackState.value)
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                player.skipNext()
                refreshNotificationFromState(player.playbackState.value)
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                player.skipPrevious()
                refreshNotificationFromState(player.playbackState.value)
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                player.stop()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
        }

        if (state == null || !state.hasActiveSession) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        if (!enteredForeground) {
            runCatching {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, initialNotification)
            }
        }

        return START_NOT_STICKY
    }

    internal fun refreshNotificationFromState(state: AudioPlaybackState) {
        if (!state.hasActiveSession) {
            stopForegroundAndSelf()
            return
        }
        ensureChannel(this)
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildNotification(this, state))
        }
    }

    internal fun stopForegroundAndSelf() {
        stopForegroundCompat()
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
        }
        stopSelf()
    }

    private fun startForegroundCompat(notificationId: Int, notification: Notification): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    notificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(notificationId, notification)
            }
            true
        }.getOrDefault(false)
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "pro_muslim_quran_playback_v1"
        private const val NOTIFICATION_ID = 4109

        const val ACTION_SYNC = "com.example.action.QURAN_SYNC"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.QURAN_TOGGLE_PAUSE"
        const val ACTION_NEXT = "com.example.action.QURAN_NEXT"
        const val ACTION_PREV = "com.example.action.QURAN_PREV"
        const val ACTION_STOP = "com.example.action.QURAN_STOP"

        @Volatile
        private var activeInstance: QuranAudioPlaybackService? = null

        private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Qur'an Recitation Playback",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Shows mini controls while Qur'an audio plays in the background"
                        setShowBadge(false)
                        setSound(null, null)
                        enableVibration(false)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        private fun buildEmptyShutdownNotification(context: Context): Notification {
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_prayer_alert)
                .setContentTitle("Pro Muslim")
                .setSilent(true)
                .setOngoing(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        }

        internal fun buildNotification(context: Context, state: AudioPlaybackState): Notification {
            val cached = UserPreferencesRepository.cachedSnapshot
            val lang = cached?.appLanguage ?: AppLanguage.BANGLA
            val useBnDigits = cached?.useBanglaDigits ?: (lang == AppLanguage.BANGLA)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val prevPending = broadcastActionPendingIntent(context, ACTION_PREV, 101)
            val togglePending = broadcastActionPendingIntent(context, ACTION_TOGGLE_PAUSE, 102)
            val nextPending = broadcastActionPendingIntent(context, ACTION_NEXT, 103)
            val stopPending = broadcastActionPendingIntent(context, ACTION_STOP, 104)

            val surahTitle = state.activeSurahName.ifBlank {
                "Surah ${state.activeSurahNumber ?: ""}"
            }
            val ayahNum = state.activeAyahNumber ?: 1
            val title = AppStrings.digits(
                if (lang == AppLanguage.BANGLA) {
                    "$surahTitle • আয়াত $ayahNum"
                } else {
                    "$surahTitle • Ayah $ayahNum"
                },
                useBnDigits
            )
            val subtitle = when {
                state.isBuffering -> AppStrings.tr(lang, "তেলাওয়াত লোড হচ্ছে…", "Buffering recitation…")
                state.isPlaying -> AppStrings.tr(lang, "কুরআন তেলাওয়াত চলছে", "Playing Qur'an recitation")
                else -> AppStrings.tr(lang, "তেলাওয়াত বিরতিতে আছে", "Recitation paused")
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_prayer_alert)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(contentPendingIntent)
                .setDeleteIntent(stopPending)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(state.isPlaying || state.isBuffering)
                .setSilent(true)

            if (state.canSkipPrevious) {
                builder.addAction(
                    android.R.drawable.ic_media_previous,
                    AppStrings.tr(lang, "আগেরটি", "Prev"),
                    prevPending
                )
            }
            builder.addAction(
                if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (state.isPlaying) AppStrings.tr(lang, "বিরতি", "Pause") else AppStrings.tr(lang, "চালান", "Play"),
                togglePending
            )
            if (state.canSkipNext) {
                builder.addAction(
                    android.R.drawable.ic_media_next,
                    AppStrings.tr(lang, "পরেরটি", "Next"),
                    nextPending
                )
            }
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                AppStrings.tr(lang, "বন্ধ", "Stop"),
                stopPending
            )

            return builder.build()
        }

        private fun broadcastActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, QuranPlaybackActionReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun startOrUpdate(context: Context) {
            val appCtx = context.applicationContext
            ensureChannel(appCtx)

            val running = activeInstance
            if (running != null) {
                val app = appCtx as? ProMuslimApplication
                val currentState = app?.container?.quranAudioPlayer?.playbackState?.value
                if (currentState != null) {
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        running.refreshNotificationFromState(currentState)
                    } else {
                        mainHandler.post { running.refreshNotificationFromState(currentState) }
                    }
                    return
                }
            }

            val intent = Intent(appCtx, QuranAudioPlaybackService::class.java).apply {
                action = ACTION_SYNC
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure {
                // If Android 14/15 blocks background FGS promotion, still update/post the notification
                // cleanly so media controls remain accessible without crashing.
                val app = appCtx as? ProMuslimApplication
                val state = app?.container?.quranAudioPlayer?.playbackState?.value
                if (state != null && state.hasActiveSession) {
                    runCatching {
                        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(NOTIFICATION_ID, buildNotification(appCtx, state))
                    }
                }
            }
        }

        fun stopService(context: Context) {
            val appCtx = context.applicationContext
            val running = activeInstance
            if (running != null) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    running.stopForegroundAndSelf()
                } else {
                    mainHandler.post { running.stopForegroundAndSelf() }
                }
            } else {
                runCatching {
                    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(NOTIFICATION_ID)
                }
                runCatching {
                    appCtx.stopService(Intent(appCtx, QuranAudioPlaybackService::class.java))
                }
            }
        }
    }
}
