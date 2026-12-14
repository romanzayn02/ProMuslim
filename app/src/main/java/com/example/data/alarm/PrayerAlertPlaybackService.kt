package com.example.data.alarm

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.ui.alarm.PrayerAlertActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class ActivePrayerAlertPayload(
    val target: PrayerAlertTarget,
    val notificationId: Int,
    val titleBn: String,
    val titleEn: String,
    val arabicTitle: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val waqtWindowFormatted: String,
    val isAudioPlaying: Boolean,
    val isFullScreenPreview: Boolean,
    val triggeredAtMillis: Long
)

/**
 * Reliable, single-shot Prayer Notification Alert Service (Android 7–16 / HyperOS / OneUI hardened):
 * - Decouples the user-visible Prayer Waqt Notification (posted via NotificationManager.notify()
 *   with a per-target notification ID) from the short-lived mediaPlayback Foreground Service carrier,
 *   so heads-up banners always pop cleanly and NEVER vanish when audio finishes.
 * - Unconditionally calls startForeground() synchronously on entry to onStartCommand() so Android 12-16
 *   never throws ForegroundServiceDidNotStartInTimeException.
 * - Attaches FullScreenIntent ONLY when the screen is off or locked (preventing screen-on hijacks
 *   or OEM suppression during Test Banner / active phone usage).
 * - Falls back to an audible high-importance notification channel if Android blocks background
 *   foreground-service starts (e.g., when Exact Alarm permission has not yet been granted).
 */
class PrayerAlertPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var voiceAnnouncer: PrayerVoiceAnnouncer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeAlertJob: Job? = null
    private var autoStopJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var currentAlertNotificationId: Int? = null

    override fun onCreate() {
        super.onCreate()
        currentInstance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel(this)

        val targetId = intent?.getStringExtra(EXTRA_TARGET_ID)
        val target = PrayerAlertTarget.fromId(targetId)
        val waqtWindow = intent?.getStringExtra(EXTRA_WAQT_WINDOW).orEmpty()
        val offsetMins = intent?.getIntExtra(EXTRA_OFFSET_MINS, 0) ?: 0
        val isTestAlert = intent?.getBooleanExtra(EXTRA_IS_TEST_ALERT, false) ?: false
        val forceFullScreenPreview = intent?.getBooleanExtra(EXTRA_FORCE_OPEN_FULLSCREEN, false) ?: false
        val alertToken = intent?.getLongExtra(EXTRA_ALERT_TOKEN, 0L) ?: 0L
        val notificationAlreadyPosted = intent?.getBooleanExtra(EXTRA_NOTIFICATION_ALREADY_POSTED, false) ?: false
        val wasScreenOffOrLocked = intent?.getBooleanExtra(EXTRA_WAS_SCREEN_OFF_OR_LOCKED, false) ?: false
        if (alertToken > 0L) {
            lastHandledAlertToken = alertToken
        }

        val cached = UserPreferencesRepository.cachedSnapshot
        val initialLang = intent?.getStringExtra(EXTRA_LANG_CODE)?.let { AppLanguage.fromCode(it) }
            ?: cached?.appLanguage
            ?: AppLanguage.BANGLA
        val initialUseBnDigits = if (intent?.hasExtra(EXTRA_USE_BN_DIGITS) == true) {
            intent.getBooleanExtra(EXTRA_USE_BN_DIGITS, initialLang == AppLanguage.BANGLA)
        } else {
            cached?.useBanglaDigits ?: (initialLang == AppLanguage.BANGLA)
        }
        val initialWakeScreenPref = if (intent?.hasExtra(EXTRA_WAKE_SCREEN) == true) {
            intent.getBooleanExtra(EXTRA_WAKE_SCREEN, true)
        } else {
            cached?.prayerAlerts?.wakeScreenWhenOff ?: true
        }
        val initialVibratePref = if (intent?.hasExtra(EXTRA_VIBRATE) == true) {
            intent.getBooleanExtra(EXTRA_VIBRATE, true)
        } else {
            cached?.prayerAlerts?.vibrateOnAlert ?: true
        }
        val initialSoundOption = intent?.getStringExtra(EXTRA_SOUND_OPTION_CODE)
            ?.let { PrayerAlertSoundOption.fromCode(it) }
            ?: cached?.prayerAlerts?.soundOption
        val initialRespectSilent = if (intent?.hasExtra(EXTRA_RESPECT_SILENT) == true) {
            intent.getBooleanExtra(EXTRA_RESPECT_SILENT, true)
        } else {
            cached?.prayerAlerts?.respectSilentMode
        }
        val initialUseAlarmStream = if (intent?.hasExtra(EXTRA_USE_ALARM_STREAM) == true) {
            intent.getBooleanExtra(EXTRA_USE_ALARM_STREAM, false)
        } else {
            cached?.prayerAlerts?.useAlarmAudioStream
        }

        // CRITICAL: Always call startForeground() synchronously FIRST with the silent playback carrier
        // so Android 12-16 never throws ForegroundServiceDidNotStartInTimeException AND the actual
        // user-visible prayer alert notification stays cleanly independent of FGS lifecycle.
        val carrierNotification = buildPlaybackCarrierNotification(
            context = this,
            lang = initialLang,
            target = target,
            isTestAlert = isTestAlert
        )
        val enteredForeground = startForegroundCompat(ALERT_PLAYBACK_CARRIER_ID, carrierNotification)
        if (!enteredForeground) {
            if (intent?.action == ACTION_TRIGGER_WAQT_ALERT) {
                postAudibleFallbackNotification(
                    context = applicationContext,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    isTestAlert = isTestAlert,
                    lang = initialLang,
                    useBnDigits = initialUseBnDigits,
                    wakeScreen = initialWakeScreenPref && !forceFullScreenPreview,
                    vibrate = initialVibratePref,
                    soundOptionHint = initialSoundOption,
                    respectSilentHint = initialRespectSilent,
                    useAlarmStreamHint = initialUseAlarmStream
                )
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action != ACTION_TRIGGER_WAQT_ALERT) {
            val dismiss = intent?.getBooleanExtra(EXTRA_DISMISS_NOTIFICATION, true) ?: true
            val notifId = intent?.getIntExtra(EXTRA_NOTIFICATION_ID, -1)?.takeIf { it > 0 }
            stopPlaybackAndService(dismissNotification = dismiss, targetNotificationId = notifId)
            return START_NOT_STICKY
        }

        acquireShortWakeLock()
        activeAlertJob?.cancel()
        activeAlertJob = serviceScope.launch {
            handleFullWaqtAlert(
                target = target,
                waqtWindow = waqtWindow,
                offsetMins = offsetMins,
                isTestAlert = isTestAlert,
                forceFullScreenPreview = forceFullScreenPreview,
                notificationAlreadyPosted = notificationAlreadyPosted,
                wasScreenOffOrLocked = wasScreenOffOrLocked,
                initialLang = initialLang,
                initialUseBnDigits = initialUseBnDigits,
                initialWakeScreen = initialWakeScreenPref,
                initialVibrate = initialVibratePref
            )
        }
        return START_NOT_STICKY
    }

    private suspend fun handleFullWaqtAlert(
        target: PrayerAlertTarget,
        waqtWindow: String,
        offsetMins: Int,
        isTestAlert: Boolean,
        forceFullScreenPreview: Boolean,
        notificationAlreadyPosted: Boolean,
        wasScreenOffOrLocked: Boolean = false,
        initialLang: AppLanguage,
        initialUseBnDigits: Boolean,
        initialWakeScreen: Boolean,
        initialVibrate: Boolean
    ) {
        stopAudioAndVoiceOnly()
        PrayerTonePreviewPlayer.stop()
        autoStopJob?.cancel()

        val snapshot = UserPreferencesRepository.cachedSnapshot ?: runCatching {
            UserPreferencesRepository(applicationContext).settingsFlow.first()
        }.getOrNull()

        val lang = snapshot?.appLanguage ?: initialLang
        val useBnDigits = snapshot?.useBanglaDigits ?: initialUseBnDigits
        val alertSettings = snapshot?.prayerAlerts
        val wakeScreen = alertSettings?.wakeScreenWhenOff ?: initialWakeScreen
        val vibrate = alertSettings?.vibrateOnAlert ?: initialVibrate
        val respectSilent = alertSettings?.respectSilentMode ?: true
        val useAlarmAudioStream = alertSettings?.useAlarmAudioStream ?: false
        val soundOption = alertSettings?.soundOption ?: PrayerAlertSoundOption.SPIRITUAL_CHIME
        val customPath = alertSettings?.customAudioPath.orEmpty()

        val subtitlePair = buildSubtitlePair(target, offsetMins, isTestAlert)
        val formattedWindow = AppStrings.digits(waqtWindow, useBnDigits)
        val alertNotificationId = notificationIdForTarget(target, isTestAlert)
        currentAlertNotificationId = alertNotificationId

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringerMode = audioManager.ringerMode
        // When useAlarmAudioStream is ON, always bypass silent/vibrate ringer mode and play on STREAM_ALARM.
        // Otherwise respect Silent/Vibrate mode for scheduled alerts when respectSilent is enabled.
        val shouldSilenceAudio = soundOption == PrayerAlertSoundOption.SILENT_BANNER ||
            (!useAlarmAudioStream && !isTestAlert && respectSilent && ringerMode != AudioManager.RINGER_MODE_NORMAL)

        // Populate active payload BEFORE posting fullScreenIntent or launching PrayerAlertActivity
        _activeAlert.value = ActivePrayerAlertPayload(
            target = target,
            notificationId = alertNotificationId,
            titleBn = target.titleBn,
            titleEn = target.titleEn,
            arabicTitle = target.arabicTitle,
            subtitleBn = subtitlePair.first,
            subtitleEn = subtitlePair.second,
            waqtWindowFormatted = formattedWindow,
            isAudioPlaying = !shouldSilenceAudio,
            isFullScreenPreview = forceFullScreenPreview,
            triggeredAtMillis = System.currentTimeMillis()
        )

        // Only attach FullScreenIntent when screen is actually off or locked (never hijack an unlocked screen
        // during Test Banner or normal phone usage — show a clean heads-up banner instead).
        val shouldAttachFullScreen = wakeScreen &&
            !forceFullScreenPreview &&
            (wasScreenOffOrLocked || isDeviceScreenOffOrLocked(this))

        if (!forceFullScreenPreview) {
            // If PrayerAlertReceiver already posted the notification synchronously at t=0ms,
            // skip re-posting to avoid duplicate banner/vibration while still playing audio here.
            if (!notificationAlreadyPosted) {
                val waqtNotification = buildWaqtNotification(
                    context = this,
                    notificationId = alertNotificationId,
                    lang = lang,
                    useBnDigits = useBnDigits,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    attachFullScreenIntent = shouldAttachFullScreen,
                    isTestAlert = isTestAlert,
                    vibrateEnabled = vibrate,
                    useAudibleFallbackChannel = false
                )
                runCatching {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(alertNotificationId, waqtNotification)
                }
            }
        } else {
            runCatching {
                val previewIntent = Intent(applicationContext, PrayerAlertActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_TARGET_ID, target.id)
                    putExtra(EXTRA_NOTIFICATION_ID, alertNotificationId)
                    putExtra(EXTRA_WAQT_WINDOW, waqtWindow)
                    putExtra(EXTRA_OFFSET_MINS, offsetMins)
                    putExtra(EXTRA_IS_TEST_ALERT, isTestAlert)
                    putExtra(EXTRA_FORCE_OPEN_FULLSCREEN, true)
                }
                applicationContext.startActivity(previewIntent)
            }
        }

        // On API 26+, the notification channel itself handles vibration;
        // trigger manual vibration on API < 26 or during Full-Screen Preview (which has no heads-up notification).
        if ((Build.VERSION.SDK_INT < Build.VERSION_CODES.O || forceFullScreenPreview) &&
            vibrate &&
            (useAlarmAudioStream || ringerMode != AudioManager.RINGER_MODE_SILENT)
        ) {
            triggerGentlePulseVibration(this)
        }

        val onPlaybackFinished = {
            _activeAlert.value = _activeAlert.value?.copy(isAudioPlaying = false)
            autoStopJob = serviceScope.launch {
                val holdAfterAudioMs = if (forceFullScreenPreview || shouldAttachFullScreen) 8_000L else 1_200L
                delay(holdAfterAudioMs)
                // Always remove the playback carrier cleanly; preserve the posted waqt notification in the shade!
                stopPlaybackAndService(dismissNotification = false)
            }
        }

        val startedAudio = if (!shouldSilenceAudio) {
            if (soundOption.isVoiceAlert) {
                playVoiceAlertOnce(
                    option = soundOption,
                    target = target,
                    offsetMins = offsetMins,
                    useAlarmStream = useAlarmAudioStream,
                    useMediaStream = isTestAlert && !useAlarmAudioStream,
                    useNotificationUsage = respectSilent && !useAlarmAudioStream,
                    onCompleted = onPlaybackFinished
                )
            } else {
                playAlertAudioOnce(
                    option = soundOption,
                    customPath = customPath,
                    useAlarmStream = useAlarmAudioStream,
                    useMediaStream = isTestAlert && !useAlarmAudioStream,
                    useNotificationUsage = respectSilent && !useAlarmAudioStream,
                    onCompleted = onPlaybackFinished
                )
            }
        } else {
            false
        }

        _activeAlert.value = _activeAlert.value?.copy(isAudioPlaying = startedAudio)

        if (!startedAudio) {
            if (!forceFullScreenPreview && !shouldAttachFullScreen) {
                // Silent banner / muted mode: stop the carrier service cleanly while leaving the notification visible!
                stopPlaybackAndService(dismissNotification = false)
            } else {
                autoStopJob = serviceScope.launch {
                    delay(10_000L)
                    stopPlaybackAndService(dismissNotification = false)
                }
            }
        }
    }

    private suspend fun playVoiceAlertOnce(
        option: PrayerAlertSoundOption,
        target: PrayerAlertTarget,
        offsetMins: Int,
        useAlarmStream: Boolean,
        useMediaStream: Boolean,
        useNotificationUsage: Boolean,
        onCompleted: () -> Unit
    ): Boolean {
        val introFile = withContext(Dispatchers.IO) {
            runCatching {
                PrayerSoundSynthesizer.ensureVoiceIntroChimeFile(applicationContext)
            }.getOrNull()
        }
        val usage = resolveAudioUsage(useAlarmStream, useMediaStream, useNotificationUsage)

        requestTransientAudioFocus(usage)

        val startSpokenAnnouncement = {
            val announcer = PrayerVoiceAnnouncer(applicationContext)
            voiceAnnouncer = announcer
            val script = PrayerVoiceAnnouncer.buildSpokenScript(
                option = option,
                target = target,
                offsetMins = offsetMins,
                isPreviewSample = false
            )
            announcer.speakAnnouncement(
                option = option,
                textToSpeak = script,
                audioUsage = usage,
                onUnsupportedFallback = {
                    serviceScope.launch {
                        val fallbackChime = withContext(Dispatchers.IO) {
                            PrayerSoundSynthesizer.ensureBuiltInToneFile(
                                applicationContext,
                                PrayerAlertSoundOption.SPIRITUAL_CHIME
                            )
                        }
                        if (fallbackChime != null) {
                            playFileWithUsage(fallbackChime, usage) { onCompleted() }
                        } else {
                            onCompleted()
                        }
                    }
                },
                onCompleted = {
                    voiceAnnouncer = null
                    onCompleted()
                }
            )
        }

        if (introFile != null && introFile.exists()) {
            val startedIntro = playFileWithUsage(introFile, usage) {
                startSpokenAnnouncement()
            }
            if (startedIntro) {
                return true
            }
        }

        startSpokenAnnouncement()
        return true
    }

    private suspend fun playAlertAudioOnce(
        option: PrayerAlertSoundOption,
        customPath: String,
        useAlarmStream: Boolean,
        useMediaStream: Boolean,
        useNotificationUsage: Boolean,
        onCompleted: () -> Unit
    ): Boolean {
        val fileToPlay = withContext(Dispatchers.IO) {
            resolveAudioFile(applicationContext, option, customPath)
        } ?: return false

        if (!fileToPlay.exists()) return false

        val usage = resolveAudioUsage(useAlarmStream, useMediaStream, useNotificationUsage)
        requestTransientAudioFocus(usage)
        return playFileWithUsage(fileToPlay, usage, onCompleted)
    }

    private fun resolveAudioUsage(
        useAlarmStream: Boolean,
        useMediaStream: Boolean,
        useNotificationUsage: Boolean
    ): Int {
        if (useAlarmStream) return AudioAttributes.USAGE_ALARM
        if (useMediaStream) return AudioAttributes.USAGE_MEDIA
        if (useNotificationUsage) {
            // If Notification stream is audible use USAGE_NOTIFICATION; otherwise fall back to USAGE_MEDIA
            // (ringerMode == RINGER_MODE_NORMAL was already verified above) so alerts aren't lost on split-volume OEMs.
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val notifVol = runCatching { am?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 1 }.getOrDefault(1)
            return if (notifVol > 0) AudioAttributes.USAGE_NOTIFICATION else AudioAttributes.USAGE_MEDIA
        }
        return AudioAttributes.USAGE_ALARM
    }

    private fun playFileWithUsage(
        fileToPlay: File,
        usage: Int,
        onCompleted: () -> Unit
    ): Boolean {
        return runCatching {
            val contentType = if (usage == AudioAttributes.USAGE_MEDIA) {
                AudioAttributes.CONTENT_TYPE_MUSIC
            } else {
                AudioAttributes.CONTENT_TYPE_SONIFICATION
            }
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(contentType)
                        .build()
                )
                setDataSource(fileToPlay.absolutePath)
                isLooping = false
                setOnCompletionListener {
                    stopMediaPlayerOnly()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopMediaPlayerOnly()
                    onCompleted()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            true
        }.getOrDefault(false)
    }

    private fun requestTransientAudioFocus(usage: Int) {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                val legacyStream = when (usage) {
                    AudioAttributes.USAGE_ALARM -> AudioManager.STREAM_ALARM
                    AudioAttributes.USAGE_MEDIA -> AudioManager.STREAM_MUSIC
                    else -> AudioManager.STREAM_NOTIFICATION
                }
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    legacyStream,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonTransientAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun resolveAudioFile(
        context: Context,
        option: PrayerAlertSoundOption,
        customPath: String
    ): File? {
        return when (option) {
            PrayerAlertSoundOption.SILENT_BANNER -> null
            PrayerAlertSoundOption.CUSTOM_FILE -> {
                PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, customPath)
                    ?: PrayerSoundSynthesizer.ensureBuiltInToneFile(
                        context,
                        PrayerAlertSoundOption.SPIRITUAL_CHIME
                    )
            }
            else -> PrayerSoundSynthesizer.ensureBuiltInToneFile(context, option)
        }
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

    private fun acquireShortWakeLock() {
        runCatching {
            releaseWakeLock()
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ProMuslim:PrayerWaqtAlertWakeLock"
            ).apply {
                acquire(60_000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        }
    }

    private fun stopAudioAndVoiceOnly() {
        voiceAnnouncer?.stop()
        voiceAnnouncer = null
        stopMediaPlayerOnly()
        abandonTransientAudioFocus()
    }

    private fun stopMediaPlayerOnly() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    internal fun stopPlaybackAndService(
        dismissNotification: Boolean,
        targetNotificationId: Int? = null
    ) {
        activeAlertJob?.cancel()
        activeAlertJob = null
        autoStopJob?.cancel()
        autoStopJob = null
        stopAudioAndVoiceOnly()
        val idToCancel = targetNotificationId ?: currentAlertNotificationId ?: _activeAlert.value?.notificationId
        _activeAlert.value = null
        releaseWakeLock()

        // Always remove the short-lived playback carrier foreground notification cleanly
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        if (dismissNotification && idToCancel != null) {
            runCatching {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(idToCancel)
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        if (currentInstance === this) {
            currentInstance = null
        }
        activeAlertJob?.cancel()
        autoStopJob?.cancel()
        stopAudioAndVoiceOnly()
        _activeAlert.value = null
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val LEGACY_CHANNEL_ID_V1 = "pro_muslim_waqt_alerts_v1"
        const val CHANNEL_ID_PRAYER_ALERTS = "pro_muslim_waqt_alerts_v2"
        const val CHANNEL_ID_PRAYER_ALERTS_NO_VIB = "pro_muslim_waqt_alerts_novib_v2"
        const val CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK = "pro_muslim_waqt_alerts_audible_v3"
        const val CHANNEL_ID_FOREGROUND_PLAYBACK = "pro_muslim_alert_playback_fg"

        const val ALERT_PLAYBACK_CARRIER_ID = 4900
        private const val ALERT_NOTIFICATION_BASE_ID = 4910
        const val TEST_ALERT_NOTIFICATION_ID = 4950

        const val ACTION_TRIGGER_WAQT_ALERT = "com.example.action.TRIGGER_WAQT_ALERT"

        const val EXTRA_TARGET_ID = "extra_target_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_WAQT_WINDOW = "extra_waqt_window"
        const val EXTRA_OFFSET_MINS = "extra_offset_mins"
        const val EXTRA_TRIGGER_AT_MILLIS = "extra_trigger_at_millis"
        const val EXTRA_IS_TEST_ALERT = "extra_is_test_alert"
        const val EXTRA_FORCE_OPEN_FULLSCREEN = "extra_force_open_fullscreen"
        const val EXTRA_DISMISS_NOTIFICATION = "extra_dismiss_notification"
        const val EXTRA_LANG_CODE = "extra_lang_code"
        const val EXTRA_USE_BN_DIGITS = "extra_use_bn_digits"
        const val EXTRA_WAKE_SCREEN = "extra_wake_screen"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_SOUND_OPTION_CODE = "extra_sound_option_code"
        const val EXTRA_RESPECT_SILENT = "extra_respect_silent"
        const val EXTRA_USE_ALARM_STREAM = "extra_use_alarm_stream"
        const val EXTRA_ALERT_TOKEN = "extra_alert_token"
        const val EXTRA_NOTIFICATION_ALREADY_POSTED = "extra_notification_already_posted"
        const val EXTRA_WAS_SCREEN_OFF_OR_LOCKED = "extra_was_screen_off_or_locked"

        @Volatile
        private var currentInstance: PrayerAlertPlaybackService? = null

        @Volatile
        internal var lastHandledAlertToken: Long = 0L

        private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

        private val _activeAlert = MutableStateFlow<ActivePrayerAlertPayload?>(null)
        val activeAlert: StateFlow<ActivePrayerAlertPayload?> = _activeAlert.asStateFlow()

        fun notificationIdForTarget(target: PrayerAlertTarget, isTestAlert: Boolean = false): Int =
            if (isTestAlert) TEST_ALERT_NOTIFICATION_ID else ALERT_NOTIFICATION_BASE_ID + target.ordinal

        internal fun isDeviceScreenOffOrLocked(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val interactive = runCatching { pm?.isInteractive ?: true }.getOrDefault(true)
            val locked = runCatching { km?.isKeyguardLocked ?: false }.getOrDefault(false)
            return !interactive || locked
        }

        fun buildSubtitlePair(
            target: PrayerAlertTarget,
            offsetMins: Int,
            isTestAlert: Boolean
        ): Pair<String, String> {
            return when {
                target == PrayerAlertTarget.FAJR && offsetMins == FAJR_OFFSET_15M_BEFORE_END -> {
                    "ফজরের ওয়াক্ত শেষ হতে ১৫ মিনিট বাকি — দ্রুত সালাত আদায় করুন" to
                        "15 minutes remaining before Fajr waqt ends"
                }
                target == PrayerAlertTarget.FAJR_END -> {
                    val mins = abs(offsetMins).coerceAtLeast(1)
                    "ফজরের ওয়াক্ত শেষ হতে $mins মিনিট বাকি — দ্রুত সালাত আদায় করুন" to
                        "$mins minutes remaining before Fajr waqt ends"
                }
                target == PrayerAlertTarget.SUNRISE_MAKRUH && offsetMins < 0 -> {
                    "সূর্যোদয়ের নিষিদ্ধ (মাকরূহ) সময় শুরু হতে ${abs(offsetMins)} মিনিট বাকি — ফজর বাকি থাকলে দ্রুত আদায় করুন" to
                        "Sunrise forbidden (Makruh) window starts in ${abs(offsetMins)} min — offer Fajr now"
                }
                target == PrayerAlertTarget.SUNRISE_MAKRUH -> {
                    "সূর্যোদয়ের নিষিদ্ধ (মাকরূহ) সময় শুরু হয়েছে — এখন সকল নামাজ পড়া নিষিদ্ধ" to
                        "Sunrise forbidden (Makruh) window has started — pause all prayers until sunlight clears"
                }
                target == PrayerAlertTarget.ZAWAL_MAKRUH && offsetMins < 0 -> {
                    "দ্বিপ্রহর যাওয়ালের নিষিদ্ধ (মাকরূহ) সময় শুরু হতে ${abs(offsetMins)} মিনিট বাকি" to
                        "Midday Zawal forbidden (Makruh) window begins in ${abs(offsetMins)} min"
                }
                target == PrayerAlertTarget.ZAWAL_MAKRUH -> {
                    "দ্বিপ্রহর যাওয়ালের নিষিদ্ধ (মাকরূহ) সময় শুরু হয়েছে — যোহরের পূর্ব পর্যন্ত নামাজ স্থগিত রাখুন" to
                        "Midday Zawal forbidden (Makruh) window has started — pause prayers until Dhuhr enters"
                }
                target == PrayerAlertTarget.ASR_MAKRUH && offsetMins < 0 -> {
                    "আসরের মাকরূহ সময় শুরু হতে ${abs(offsetMins)} মিনিট বাকি — এখনই আসরের ফরজ আদায় করুন" to
                        "Asr Makruh starts in ${abs(offsetMins)} min — offer Asr now"
                }
                target == PrayerAlertTarget.ASR_MAKRUH -> {
                    "আসরের মাকরূহ সময় শুরু হয়েছে — আজকের আসর বাকি থাকলে দ্রুত আদায় করুন" to
                        "Asr Makruh window has started — offer today's Asr immediately if missed"
                }
                target == PrayerAlertTarget.ISHA_MAKRUH && offsetMins < 0 -> {
                    "ইশার উত্তম সময় (মধ্যরাত) শেষ হতে ${abs(offsetMins)} মিনিট বাকি — এখনই ইশা আদায় করুন" to
                        "Isha Makruh (Islamic Midnight) starts in ${abs(offsetMins)} min — pray Isha now"
                }
                target == PrayerAlertTarget.ISHA_MAKRUH -> {
                    "শরয়ী মধ্যরাত (ইশা মাকরূহ) শুরু হয়েছে — ইশা বাকি থাকলে দ্রুত আদায় করুন" to
                        "Isha Makruh (Islamic Midnight) has started — pray Isha promptly"
                }
                target == PrayerAlertTarget.SAHRI && offsetMins < 0 -> {
                    "সাহরীর শেষ সময়ের ${abs(offsetMins)} মিনিট বাকি" to
                        "${abs(offsetMins)} minutes remaining until Sahri ends"
                }
                offsetMins < 0 -> {
                    "${target.titleBn} ওয়াক্ত শুরু হতে ${abs(offsetMins)} মিনিট বাকি" to
                        "${target.titleEn} begins in ${abs(offsetMins)} minutes"
                }
                offsetMins > 0 && target == PrayerAlertTarget.SUNRISE -> {
                    "ইশরাক নামাজের উত্তম সময় শুরু হয়েছে" to "Ishraq prayer window has started"
                }
                offsetMins > 0 -> {
                    "${target.titleBn} ওয়াক্ত শুরু হয়েছে (+${offsetMins} মি.)" to
                        "${target.titleEn} waqt active (+${offsetMins} min)"
                }
                target == PrayerAlertTarget.MAGHRIB -> {
                    "মাগরিবের ওয়াক্ত ও ইফতারের সময় হয়েছে" to "Maghrib Salah & Iftar time has entered"
                }
                else -> {
                    "${target.titleBn}-এর ওয়াক্ত শুরু হয়েছে — সালাত আদায়ের প্রস্তুতি নিন" to
                        "${target.titleEn} waqt has started — time for Salah"
                }
            }
        }

        private fun buildPlaybackCarrierNotification(
            context: Context,
            lang: AppLanguage,
            target: PrayerAlertTarget,
            isTestAlert: Boolean = false
        ): Notification {
            val title = if (lang == AppLanguage.BANGLA) {
                "${target.titleBn} এলার্ট অডিও চলছে"
            } else {
                "${target.titleEn} alert audio playing"
            }
            val dismissIntent = Intent(context, PrayerAlertReceiver::class.java).apply {
                action = PrayerAlertReceiver.ACTION_DISMISS_ACTIVE_ALERT
                putExtra(EXTRA_NOTIFICATION_ID, notificationIdForTarget(target, isTestAlert))
            }
            val stopPending = PendingIntent.getBroadcast(
                context,
                target.requestCode + 400,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_ID_FOREGROUND_PLAYBACK)
                .setSmallIcon(R.drawable.ic_stat_prayer_alert)
                .setContentTitle(title)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setSilent(true)
                .setOngoing(false)
                .addAction(
                    0,
                    if (lang == AppLanguage.BANGLA) "থামান" else "Stop",
                    stopPending
                )
                .build()
        }

        internal fun buildWaqtNotification(
            context: Context,
            notificationId: Int,
            lang: AppLanguage,
            useBnDigits: Boolean,
            target: PrayerAlertTarget,
            waqtWindow: String,
            offsetMins: Int,
            attachFullScreenIntent: Boolean,
            isTestAlert: Boolean,
            vibrateEnabled: Boolean = true,
            useAudibleFallbackChannel: Boolean = false
        ): Notification {
            val (subBn, subEn) = buildSubtitlePair(target, offsetMins, isTestAlert)
            val titleText = AppStrings.digits(
                if (lang == AppLanguage.BANGLA) {
                    "${target.titleBn} • ${target.arabicTitle}"
                } else {
                    "${target.titleEn} • ${target.arabicTitle}"
                },
                useBnDigits
            )
            val bodyBase = if (lang == AppLanguage.BANGLA) subBn else subEn
            val bodyText = AppStrings.digits(
                if (waqtWindow.isNotBlank()) "$bodyBase ($waqtWindow)" else bodyBase,
                useBnDigits
            )

            val openMainIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPending = PendingIntent.getActivity(
                context,
                target.requestCode + 100,
                openMainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissBroadcastIntent = Intent(context, PrayerAlertReceiver::class.java).apply {
                action = PrayerAlertReceiver.ACTION_DISMISS_ACTIVE_ALERT
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val stopPending = PendingIntent.getBroadcast(
                context,
                target.requestCode + 200 + (if (isTestAlert) 50 else 0),
                dismissBroadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val channelId = when {
                useAudibleFallbackChannel -> CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK
                vibrateEnabled -> CHANNEL_ID_PRAYER_ALERTS
                else -> CHANNEL_ID_PRAYER_ALERTS_NO_VIB
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_prayer_alert)
                .setContentTitle(titleText)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(
                    if (attachFullScreenIntent) {
                        NotificationCompat.CATEGORY_ALARM
                    } else {
                        NotificationCompat.CATEGORY_REMINDER
                    }
                )
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setContentIntent(contentPending)
                .setDeleteIntent(stopPending)
                .addAction(
                    0,
                    if (lang == AppLanguage.BANGLA) "বন্ধ করুন" else "Mute / OK",
                    stopPending
                )

            if (!useAudibleFallbackChannel) {
                builder.setDefaults(0)
            } else {
                builder.setDefaults(NotificationCompat.DEFAULT_SOUND or if (vibrateEnabled) NotificationCompat.DEFAULT_VIBRATE else 0)
            }

            if (attachFullScreenIntent) {
                val fullScreenIntent = Intent(context, PrayerAlertActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_TARGET_ID, target.id)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                    putExtra(EXTRA_WAQT_WINDOW, waqtWindow)
                    putExtra(EXTRA_OFFSET_MINS, offsetMins)
                    putExtra(EXTRA_IS_TEST_ALERT, isTestAlert)
                }
                val fullScreenPending = PendingIntent.getActivity(
                    context,
                    target.requestCode + 300,
                    fullScreenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setFullScreenIntent(fullScreenPending, true)
            }

            return builder.build()
        }

        /**
         * Posts the user-visible prayer alert notification SYNCHRONOUSLY inside BroadcastReceiver.onReceive()
         * with zero coroutine or disk I/O delay, guaranteeing immediate lock-screen / heads-up delivery even
         * if an OEM (e.g., Xiaomi HyperOS) delays or restricts starting the background audio service.
         */
        internal fun postSynchronousWaqtNotificationFromReceiver(
            context: Context,
            target: PrayerAlertTarget,
            waqtWindow: String,
            offsetMins: Int,
            isTestAlert: Boolean,
            lang: AppLanguage,
            useBnDigits: Boolean,
            wakeScreen: Boolean,
            vibrate: Boolean
        ): Int {
            ensureChannel(context)
            val notifId = notificationIdForTarget(target, isTestAlert)
            val isOffOrLocked = isDeviceScreenOffOrLocked(context)
            val attachFullScreen = wakeScreen && isOffOrLocked
            val waqtNotif = buildWaqtNotification(
                context = context,
                notificationId = notifId,
                lang = lang,
                useBnDigits = useBnDigits,
                target = target,
                waqtWindow = waqtWindow,
                offsetMins = offsetMins,
                attachFullScreenIntent = attachFullScreen,
                isTestAlert = isTestAlert,
                vibrateEnabled = vibrate,
                useAudibleFallbackChannel = false
            )
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(notifId, waqtNotif)
            }
            if (wakeScreen && isOffOrLocked) {
                pulseWakeScreenBriefly(context)
            }
            return notifId
        }

        internal fun pulseWakeScreenBriefly(context: Context) {
            runCatching {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
                @Suppress("DEPRECATION")
                val screenLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "ProMuslim:WaqtScreenPulse"
                )
                screenLock.acquire(4_000L)
            }
        }

        internal fun postAudibleFallbackNotification(
            context: Context,
            target: PrayerAlertTarget,
            waqtWindow: String,
            offsetMins: Int,
            isTestAlert: Boolean,
            lang: AppLanguage,
            useBnDigits: Boolean,
            wakeScreen: Boolean,
            vibrate: Boolean,
            soundOptionHint: PrayerAlertSoundOption? = null,
            respectSilentHint: Boolean? = null,
            useAlarmStreamHint: Boolean? = null
        ) {
            runCatching {
                ensureChannel(context)
                val cached = UserPreferencesRepository.cachedSnapshot
                val soundOption = soundOptionHint ?: cached?.prayerAlerts?.soundOption ?: PrayerAlertSoundOption.SPIRITUAL_CHIME
                val respectSilent = respectSilentHint ?: cached?.prayerAlerts?.respectSilentMode ?: true
                val useAlarmStream = useAlarmStreamHint ?: cached?.prayerAlerts?.useAlarmAudioStream ?: false
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val ringerNormal = runCatching { am?.ringerMode == AudioManager.RINGER_MODE_NORMAL }.getOrDefault(true)
                val shouldBeAudible = soundOption != PrayerAlertSoundOption.SILENT_BANNER &&
                    (useAlarmStream || !respectSilent || ringerNormal || isTestAlert)

                val notifId = notificationIdForTarget(target, isTestAlert)
                val isOffOrLocked = isDeviceScreenOffOrLocked(context)
                val attachFullScreen = wakeScreen && isOffOrLocked
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val fallbackNotif = buildWaqtNotification(
                    context = context,
                    notificationId = notifId,
                    lang = lang,
                    useBnDigits = useBnDigits,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    attachFullScreenIntent = attachFullScreen,
                    isTestAlert = isTestAlert,
                    vibrateEnabled = vibrate,
                    useAudibleFallbackChannel = shouldBeAudible
                )
                nm.notify(notifId, fallbackNotif)
                if (wakeScreen && isOffOrLocked) {
                    pulseWakeScreenBriefly(context)
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && vibrate) {
                    triggerGentlePulseVibration(context)
                }
            }
        }

        internal fun triggerGentlePulseVibration(context: Context) {
            runCatching {
                val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vibrator?.hasVibrator() == true) {
                    val timings = longArrayOf(0L, 260L, 180L, 320L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(timings, -1)
                    }
                }
            }
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ID_V1) }

                if (nm.getNotificationChannel(CHANNEL_ID_PRAYER_ALERTS) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID_PRAYER_ALERTS,
                        "Prayer Waqt Alerts (নামাজের ওয়াক্ত এলার্ট)",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Exact Salah waqt heads-up banners and screen-off wake cards"
                        setSound(null, null)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 240L, 160L, 280L)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setBypassDnd(true)
                    }
                    nm.createNotificationChannel(channel)
                }

                if (nm.getNotificationChannel(CHANNEL_ID_PRAYER_ALERTS_NO_VIB) == null) {
                    val silentVibChannel = NotificationChannel(
                        CHANNEL_ID_PRAYER_ALERTS_NO_VIB,
                        "Prayer Waqt Alerts (No Vibration)",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Exact Salah waqt heads-up banners and screen-off wake cards without vibration"
                        setSound(null, null)
                        enableVibration(false)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setBypassDnd(true)
                    }
                    nm.createNotificationChannel(silentVibChannel)
                }

                if (nm.getNotificationChannel(CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK) == null) {
                    val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    val soundAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val audibleFallback = NotificationChannel(
                        CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK,
                        "Prayer Waqt Alerts (System Sound Fallback)",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Ensures prayer alerts remain audible if the OS restricts background audio services"
                        setSound(defaultSound, soundAttrs)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 240L, 160L, 280L)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setBypassDnd(true)
                    }
                    nm.createNotificationChannel(audibleFallback)
                }

                if (nm.getNotificationChannel(CHANNEL_ID_FOREGROUND_PLAYBACK) == null) {
                    val carrierChannel = NotificationChannel(
                        CHANNEL_ID_FOREGROUND_PLAYBACK,
                        "Prayer Alert Audio Playback",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Temporary background audio carrier while a prayer chime or voice alert plays"
                        setSound(null, null)
                        enableVibration(false)
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(carrierChannel)
                }
            }
        }

        fun triggerWaqtAlert(
            context: Context,
            target: PrayerAlertTarget,
            waqtWindow: String,
            offsetMins: Int = 0,
            isTestAlert: Boolean = false,
            forceOpenFullScreenPreview: Boolean = false,
            langCodeHint: String? = null,
            useBnDigitsHint: Boolean? = null,
            wakeScreenHint: Boolean? = null,
            vibrateHint: Boolean? = null,
            soundOptionHint: PrayerAlertSoundOption? = null,
            respectSilentHint: Boolean? = null,
            useAlarmStreamHint: Boolean? = null,
            alertToken: Long = 0L,
            notificationAlreadyPosted: Boolean = false,
            wasScreenOffOrLockedHint: Boolean? = null
        ) {
            PrayerTonePreviewPlayer.stop()
            ensureChannel(context)
            val appCtx = context.applicationContext
            val cached = UserPreferencesRepository.cachedSnapshot
            val resolvedLang = langCodeHint?.let { AppLanguage.fromCode(it) }
                ?: cached?.appLanguage
                ?: AppLanguage.BANGLA
            val resolvedUseBnDigits = useBnDigitsHint
                ?: cached?.useBanglaDigits
                ?: (resolvedLang == AppLanguage.BANGLA)
            val resolvedWakeScreen = wakeScreenHint
                ?: cached?.prayerAlerts?.wakeScreenWhenOff
                ?: true
            val resolvedVibrate = vibrateHint
                ?: cached?.prayerAlerts?.vibrateOnAlert
                ?: true

            val intent = Intent(appCtx, PrayerAlertPlaybackService::class.java).apply {
                action = ACTION_TRIGGER_WAQT_ALERT
                putExtra(EXTRA_TARGET_ID, target.id)
                putExtra(EXTRA_WAQT_WINDOW, waqtWindow)
                putExtra(EXTRA_OFFSET_MINS, offsetMins)
                putExtra(EXTRA_IS_TEST_ALERT, isTestAlert)
                putExtra(EXTRA_FORCE_OPEN_FULLSCREEN, forceOpenFullScreenPreview)
                putExtra(EXTRA_LANG_CODE, resolvedLang.code)
                putExtra(EXTRA_USE_BN_DIGITS, resolvedUseBnDigits)
                putExtra(EXTRA_WAKE_SCREEN, resolvedWakeScreen)
                putExtra(EXTRA_VIBRATE, resolvedVibrate)
                if (soundOptionHint != null) putExtra(EXTRA_SOUND_OPTION_CODE, soundOptionHint.code)
                if (respectSilentHint != null) putExtra(EXTRA_RESPECT_SILENT, respectSilentHint)
                if (useAlarmStreamHint != null) putExtra(EXTRA_USE_ALARM_STREAM, useAlarmStreamHint)
                if (alertToken > 0L) putExtra(EXTRA_ALERT_TOKEN, alertToken)
                putExtra(EXTRA_NOTIFICATION_ALREADY_POSTED, notificationAlreadyPosted)
                if (wasScreenOffOrLockedHint != null) {
                    putExtra(EXTRA_WAS_SCREEN_OFF_OR_LOCKED, wasScreenOffOrLockedHint)
                }
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }.onFailure {
                // If Android 12-16 / OEM battery saver blocks background foreground-service start,
                // immediately upgrade/post the heads-up notification on the audible fallback channel!
                postAudibleFallbackNotification(
                    context = appCtx,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    isTestAlert = isTestAlert,
                    lang = resolvedLang,
                    useBnDigits = resolvedUseBnDigits,
                    wakeScreen = resolvedWakeScreen && !forceOpenFullScreenPreview,
                    vibrate = resolvedVibrate,
                    soundOptionHint = soundOptionHint,
                    respectSilentHint = respectSilentHint,
                    useAlarmStreamHint = useAlarmStreamHint
                )
            }
        }

        fun stopActiveAlert(
            context: Context,
            dismissNotification: Boolean = true,
            notificationId: Int? = null
        ) {
            val appCtx = context.applicationContext
            val idToCancel = notificationId ?: _activeAlert.value?.notificationId
            _activeAlert.value = null
            if (dismissNotification && idToCancel != null) {
                runCatching {
                    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(idToCancel)
                }
            }
            val running = currentInstance
            if (running != null) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    running.stopPlaybackAndService(dismissNotification, idToCancel)
                } else {
                    mainHandler.post {
                        running.stopPlaybackAndService(dismissNotification, idToCancel)
                    }
                }
            }
        }
    }
}
