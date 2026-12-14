package com.example.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.local.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PrayerAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_DISMISS_ACTIVE_ALERT -> {
                val notifId = intent.getIntExtra(PrayerAlertPlaybackService.EXTRA_NOTIFICATION_ID, -1)
                    .takeIf { it > 0 }
                PrayerAlertPlaybackService.stopActiveAlert(
                    context = context.applicationContext,
                    dismissNotification = true,
                    notificationId = notifId
                )
                return
            }

            ACTION_AUTO_RESUME_ALERTS -> {
                val appCtx = context.applicationContext
                val pendingResult = goAsync()
                val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                receiverScope.launch {
                    try {
                        val repo = UserPreferencesRepository(appCtx)
                        repo.setNotificationsSuspended(suspended = false, untilEpochMs = 0L)
                        PrayerAlertScheduler(appCtx).scheduleAllFromStoredPreferences()
                        com.example.widget.PrayerWidgetProvider.refreshAllWidgets(appCtx)
                    } finally {
                        pendingResult.finish()
                        receiverScope.cancel()
                    }
                }
                return
            }

            ACTION_DAILY_ROLLOVER_SYNC -> {
                val appCtx = context.applicationContext
                val pendingResult = goAsync()
                val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                receiverScope.launch {
                    try {
                        PrayerAlertScheduler(appCtx).scheduleAllFromStoredPreferences()
                        com.example.widget.PrayerWidgetProvider.refreshAllWidgets(appCtx)
                    } finally {
                        pendingResult.finish()
                        receiverScope.cancel()
                    }
                }
                return
            }

            ACTION_WAQT_ALARM_FIRED -> {
                val appCtx = context.applicationContext
                val isTestFlag = intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_IS_TEST_ALERT, false)
                val cachedNow = UserPreferencesRepository.cachedSnapshot
                if (!isTestFlag && cachedNow?.prayerAlerts?.isEffectivelySuspended(System.currentTimeMillis()) == true) {
                    return
                }
                // Acquire CPU wake lock FIRST so Doze / HyperOS cannot re-sleep between receiver and service
                val wakeLock = runCatching {
                    val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ProMuslim:WaqtAlarmWakeLock")
                        ?.apply { acquire(15_000L) }
                }.getOrNull()

                val cached = UserPreferencesRepository.cachedSnapshot
                val target = PrayerAlertTarget.fromId(
                    intent.getStringExtra(PrayerAlertPlaybackService.EXTRA_TARGET_ID)
                )
                val waqtWindow = intent.getStringExtra(PrayerAlertPlaybackService.EXTRA_WAQT_WINDOW).orEmpty()
                val offsetMins = intent.getIntExtra(PrayerAlertPlaybackService.EXTRA_OFFSET_MINS, 0)
                val isTestAlert = intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_IS_TEST_ALERT, false)
                val scheduledTriggerAt = intent.getLongExtra(
                    PrayerAlertPlaybackService.EXTRA_TRIGGER_AT_MILLIS,
                    0L
                )
                val langCode = intent.getStringExtra(PrayerAlertPlaybackService.EXTRA_LANG_CODE)
                val resolvedLang = langCode?.let { AppLanguage.fromCode(it) }
                    ?: cached?.appLanguage
                    ?: AppLanguage.BANGLA
                val resolvedUseBnDigits = if (intent.hasExtra(PrayerAlertPlaybackService.EXTRA_USE_BN_DIGITS)) {
                    intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_USE_BN_DIGITS, resolvedLang == AppLanguage.BANGLA)
                } else {
                    cached?.useBanglaDigits ?: (resolvedLang == AppLanguage.BANGLA)
                }
                val resolvedWakeScreen = if (intent.hasExtra(PrayerAlertPlaybackService.EXTRA_WAKE_SCREEN)) {
                    intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_WAKE_SCREEN, true)
                } else {
                    cached?.prayerAlerts?.wakeScreenWhenOff ?: true
                }
                val resolvedVibrate = if (intent.hasExtra(PrayerAlertPlaybackService.EXTRA_VIBRATE)) {
                    intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_VIBRATE, true)
                } else {
                    cached?.prayerAlerts?.vibrateOnAlert ?: true
                }
                val soundOption = intent.getStringExtra(PrayerAlertPlaybackService.EXTRA_SOUND_OPTION_CODE)
                    ?.let { PrayerAlertSoundOption.fromCode(it) }
                    ?: cached?.prayerAlerts?.soundOption
                    ?: PrayerAlertSoundOption.SPIRITUAL_CHIME
                val respectSilent = if (intent.hasExtra(PrayerAlertPlaybackService.EXTRA_RESPECT_SILENT)) {
                    intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_RESPECT_SILENT, true)
                } else {
                    cached?.prayerAlerts?.respectSilentMode ?: true
                }
                val useAlarmStream = if (intent.hasExtra(PrayerAlertPlaybackService.EXTRA_USE_ALARM_STREAM)) {
                    intent.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_USE_ALARM_STREAM, false)
                } else {
                    cached?.prayerAlerts?.useAlarmAudioStream ?: false
                }

                // Capture screen-off/locked state BEFORE posting & pulsing wake lock so the service knows too
                val wasScreenOffOrLocked = PrayerAlertPlaybackService.isDeviceScreenOffOrLocked(appCtx)

                // 1. SYNCHRONOUSLY post the lock-screen / heads-up notification right here inside onReceive()
                // with ZERO coroutine or disk I/O delay so it appears immediately while locked even on strict OEMs.
                PrayerAlertPlaybackService.postSynchronousWaqtNotificationFromReceiver(
                    context = appCtx,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    isTestAlert = isTestAlert,
                    lang = resolvedLang,
                    useBnDigits = resolvedUseBnDigits,
                    wakeScreen = resolvedWakeScreen,
                    vibrate = resolvedVibrate
                )

                // 2. Start playback service for custom Adhan / Chime / Bangla-English voice audio.
                val alertToken = System.nanoTime().coerceAtLeast(1L)
                PrayerAlertPlaybackService.triggerWaqtAlert(
                    context = appCtx,
                    target = target,
                    waqtWindow = waqtWindow,
                    offsetMins = offsetMins,
                    isTestAlert = isTestAlert,
                    langCodeHint = resolvedLang.code,
                    useBnDigitsHint = resolvedUseBnDigits,
                    wakeScreenHint = resolvedWakeScreen,
                    vibrateHint = resolvedVibrate,
                    soundOptionHint = soundOption,
                    respectSilentHint = respectSilent,
                    useAlarmStreamHint = useAlarmStream,
                    alertToken = alertToken,
                    notificationAlreadyPosted = true,
                    wasScreenOffOrLockedHint = wasScreenOffOrLocked
                )

                // 3. Reschedule tomorrow's occurrence (for non-test alarms) AND run a 1.5s HyperOS FGS watchdog:
                // if the OEM silently froze startForegroundService() without throwing, immediately upgrade to
                // the audible system-sound notification channel so the alert is never silent on lock screen!
                val pendingResult = goAsync()
                val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                receiverScope.launch {
                    try {
                        if (!isTestAlert) {
                            val now = System.currentTimeMillis()
                            val advanceFiredAfter = maxOf(now, scheduledTriggerAt) + 5_000L
                            PrayerAlertScheduler(appCtx).scheduleAllFromStoredPreferences(
                                nowMillis = now,
                                firedTarget = target,
                                firedTargetAdvanceAfterMillis = advanceFiredAfter
                            )
                            com.example.widget.PrayerWidgetProvider.refreshAllWidgets(appCtx)
                        }
                        if (soundOption != PrayerAlertSoundOption.SILENT_BANNER) {
                            delay(1_500L)
                            if (PrayerAlertPlaybackService.lastHandledAlertToken != alertToken) {
                                PrayerAlertPlaybackService.postAudibleFallbackNotification(
                                    context = appCtx,
                                    target = target,
                                    waqtWindow = waqtWindow,
                                    offsetMins = offsetMins,
                                    isTestAlert = isTestAlert,
                                    lang = resolvedLang,
                                    useBnDigits = resolvedUseBnDigits,
                                    wakeScreen = resolvedWakeScreen,
                                    vibrate = resolvedVibrate,
                                    soundOptionHint = soundOption,
                                    respectSilentHint = respectSilent,
                                    useAlarmStreamHint = useAlarmStream
                                )
                            }
                        }
                    } finally {
                        runCatching {
                            if (wakeLock?.isHeld == true) wakeLock.release()
                        }
                        pendingResult.finish()
                        receiverScope.cancel()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_WAQT_ALARM_FIRED = "com.example.action.WAQT_ALARM_FIRED"
        const val ACTION_DISMISS_ACTIVE_ALERT = "com.example.action.DISMISS_ACTIVE_ALERT"
        const val ACTION_AUTO_RESUME_ALERTS = "com.example.action.AUTO_RESUME_ALERTS"
        const val ACTION_DAILY_ROLLOVER_SYNC = "com.example.action.DAILY_ROLLOVER_SYNC"
    }
}
