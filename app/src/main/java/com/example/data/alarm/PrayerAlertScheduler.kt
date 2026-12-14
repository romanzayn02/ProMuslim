package com.example.data.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.NotificationSuspendPreset
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.PrayerName
import com.example.widget.PrayerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ScheduledWaqtAlertInstance(
    val target: PrayerAlertTarget,
    val triggerAtMillis: Long,
    val waqtWindowFormatted: String,
    val offsetMinutes: Int
)

/**
 * Doze-piercing scheduler for Prayer Notification Alerts (hardened for Android 12–16 & Xiaomi HyperOS).
 * Uses AlarmManager.setAlarmClock() whenever SCHEDULE_EXACT_ALARM is granted — the only Android API
 * guaranteed to exit Deep Doze before the trigger instant, wake the CPU while locked, and grant a
 * background FGS/broadcast power allowlist exemption instead of being deferred until screen unlock.
 */
class PrayerAlertScheduler(private val context: Context) {

    suspend fun scheduleAllFromStoredPreferences(
        nowMillis: Long = System.currentTimeMillis(),
        firedTarget: PrayerAlertTarget? = null,
        firedTargetAdvanceAfterMillis: Long? = null
    ): List<ScheduledWaqtAlertInstance> =
        withContext(Dispatchers.Default) {
            val repo = UserPreferencesRepository(context)
            repo.clearExpiredSuspensionIfNeeded(nowMillis)
            val snapshot = repo.settingsFlow.first()
            scheduleAllFromSettings(
                settings = snapshot,
                nowMillis = nowMillis,
                firedTarget = firedTarget,
                firedTargetAdvanceAfterMillis = firedTargetAdvanceAfterMillis
            )
        }

    suspend fun scheduleAllFromSettings(
        settings: UserSettingsSnapshot,
        nowMillis: Long = System.currentTimeMillis(),
        firedTarget: PrayerAlertTarget? = null,
        firedTargetAdvanceAfterMillis: Long? = null
    ): List<ScheduledWaqtAlertInstance> = withContext(Dispatchers.Default) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alerts = settings.prayerAlerts

        if (alerts.isEffectivelySuspended(nowMillis)) {
            for (target in PrayerAlertTarget.entries) {
                cancelTargetAlarm(alarmManager, target)
            }
            cancelDailyRolloverSyncAlarm(alarmManager)
            if (alerts.suspendedUntilEpochMs > nowMillis + 1_000L) {
                scheduleAutoResumeAlarm(alarmManager, alerts.suspendedUntilEpochMs)
            } else {
                cancelAutoResumeAlarm(alarmManager)
            }
            PrayerWidgetProvider.requestWidgetUpdate(context)
            return@withContext emptyList()
        }

        cancelAutoResumeAlarm(alarmManager)
        val computedUpcoming = computeNextAlertInstances(
            settings = settings,
            nowMillis = nowMillis,
            firedTarget = firedTarget,
            firedTargetAdvanceAfterMillis = firedTargetAdvanceAfterMillis
        )
        val activeMap = computedUpcoming.associateBy { it.target }

        for (target in PrayerAlertTarget.entries) {
            val instance = activeMap[target]
            if (instance == null) {
                cancelTargetAlarm(alarmManager, target)
            } else {
                scheduleSingleExactAlert(alarmManager, instance, settings)
            }
        }
        if (alerts.totalActiveCount > 0 || alerts.autoEnableSahriInRamadan) {
            scheduleDailyRolloverSyncAlarm(alarmManager, settings, nowMillis)
        } else {
            cancelDailyRolloverSyncAlarm(alarmManager)
        }
        PrayerWidgetProvider.requestWidgetUpdate(context)
        computedUpcoming
    }

    /**
     * Schedules a real end-to-end AlarmManager.setAlarmClock() test alert [delaySeconds] in the future
     * so users can lock their phone immediately and verify real background/lock-screen delivery.
     */
    fun scheduleDelayedLockScreenTestAlert(
        delaySeconds: Int = 10,
        target: PrayerAlertTarget,
        waqtWindow: String,
        offsetMins: Int,
        settings: UserSettingsSnapshot
    ): Long {
        val triggerAtMillis = System.currentTimeMillis() + delaySeconds.coerceIn(3, 60) * 1_000L
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_WAQT_ALARM_FIRED
            putExtra(PrayerAlertPlaybackService.EXTRA_TARGET_ID, target.id)
            putExtra(PrayerAlertPlaybackService.EXTRA_WAQT_WINDOW, waqtWindow)
            putExtra(PrayerAlertPlaybackService.EXTRA_OFFSET_MINS, offsetMins)
            putExtra(PrayerAlertPlaybackService.EXTRA_TRIGGER_AT_MILLIS, triggerAtMillis)
            putExtra(PrayerAlertPlaybackService.EXTRA_IS_TEST_ALERT, true)
            putExtra(PrayerAlertPlaybackService.EXTRA_LANG_CODE, settings.appLanguage.code)
            putExtra(PrayerAlertPlaybackService.EXTRA_USE_BN_DIGITS, settings.useBanglaDigits)
            putExtra(PrayerAlertPlaybackService.EXTRA_WAKE_SCREEN, settings.prayerAlerts.wakeScreenWhenOff)
            putExtra(PrayerAlertPlaybackService.EXTRA_VIBRATE, settings.prayerAlerts.vibrateOnAlert)
            putExtra(PrayerAlertPlaybackService.EXTRA_SOUND_OPTION_CODE, settings.prayerAlerts.soundOption.code)
            putExtra(PrayerAlertPlaybackService.EXTRA_RESPECT_SILENT, settings.prayerAlerts.respectSilentMode)
            putExtra(PrayerAlertPlaybackService.EXTRA_USE_ALARM_STREAM, settings.prayerAlerts.useAlarmAudioStream)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_LOCKSCREEN_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        dispatchDozePiercingAlarm(
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            showIntentRequestCode = TEST_LOCKSCREEN_ALARM_REQUEST_CODE + 1,
            operation = pendingIntent
        )
        return triggerAtMillis
    }

    private fun scheduleSingleExactAlert(
        alarmManager: AlarmManager,
        instance: ScheduledWaqtAlertInstance,
        settings: UserSettingsSnapshot
    ) {
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_WAQT_ALARM_FIRED
            putExtra(PrayerAlertPlaybackService.EXTRA_TARGET_ID, instance.target.id)
            putExtra(PrayerAlertPlaybackService.EXTRA_WAQT_WINDOW, instance.waqtWindowFormatted)
            putExtra(PrayerAlertPlaybackService.EXTRA_OFFSET_MINS, instance.offsetMinutes)
            putExtra(PrayerAlertPlaybackService.EXTRA_TRIGGER_AT_MILLIS, instance.triggerAtMillis)
            putExtra(PrayerAlertPlaybackService.EXTRA_IS_TEST_ALERT, false)
            putExtra(PrayerAlertPlaybackService.EXTRA_LANG_CODE, settings.appLanguage.code)
            putExtra(PrayerAlertPlaybackService.EXTRA_USE_BN_DIGITS, settings.useBanglaDigits)
            putExtra(PrayerAlertPlaybackService.EXTRA_WAKE_SCREEN, settings.prayerAlerts.wakeScreenWhenOff)
            putExtra(PrayerAlertPlaybackService.EXTRA_VIBRATE, settings.prayerAlerts.vibrateOnAlert)
            putExtra(PrayerAlertPlaybackService.EXTRA_SOUND_OPTION_CODE, settings.prayerAlerts.soundOption.code)
            putExtra(PrayerAlertPlaybackService.EXTRA_RESPECT_SILENT, settings.prayerAlerts.respectSilentMode)
            putExtra(PrayerAlertPlaybackService.EXTRA_USE_ALARM_STREAM, settings.prayerAlerts.useAlarmAudioStream)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            instance.target.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        dispatchDozePiercingAlarm(
            alarmManager = alarmManager,
            triggerAtMillis = instance.triggerAtMillis,
            showIntentRequestCode = instance.target.requestCode + 500,
            operation = pendingIntent
        )
    }

    private fun dispatchDozePiercingAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        showIntentRequestCode: Int,
        operation: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            val showAppIntent = Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showPendingIntent = PendingIntent.getActivity(
                context,
                showIntentRequestCode,
                showAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val scheduledAlarmClock = runCatching {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent),
                    operation
                )
                true
            }.getOrDefault(false)
            if (scheduledAlarmClock) return

            val scheduledExact = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
                true
            }.getOrDefault(false)
            if (scheduledExact) return
        }

        // Safe fallback if exact alarm permission is not yet granted
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation
            )
        }
    }

    private fun cancelTargetAlarm(alarmManager: AlarmManager, target: PrayerAlertTarget) {
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_WAQT_ALARM_FIRED
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            target.requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    private fun scheduleAutoResumeAlarm(alarmManager: AlarmManager, triggerAtMillis: Long) {
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_AUTO_RESUME_ALERTS
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            AUTO_RESUME_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            val scheduled = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                true
            }.getOrDefault(false)
            if (scheduled) return
        }
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAutoResumeAlarm(alarmManager: AlarmManager) {
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_AUTO_RESUME_ALERTS
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            AUTO_RESUME_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    private fun scheduleDailyRolloverSyncAlarm(
        alarmManager: AlarmManager,
        settings: UserSettingsSnapshot,
        nowMillis: Long
    ) {
        val tz = settings.location.resolveTimeZone()
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 2)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_DAILY_ROLLOVER_SYNC
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_ROLLOVER_SYNC_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                pendingIntent
            )
        }
    }

    private fun cancelDailyRolloverSyncAlarm(alarmManager: AlarmManager) {
        val intent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_DAILY_ROLLOVER_SYNC
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_ROLLOVER_SYNC_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    companion object {
        private const val MINUTE_MS = 60_000L
        private const val HOUR_MS = 3_600_000L
        private const val TEST_LOCKSCREEN_ALARM_REQUEST_CODE = 9950
        private const val AUTO_RESUME_ALARM_REQUEST_CODE = 4299
        private const val DAILY_ROLLOVER_SYNC_REQUEST_CODE = 4298

        /**
         * Computes the target epoch timestamp for a timed suspend preset (`0L` for indefinite).
         */
        fun computePresetResumeEpochMillis(
            preset: NotificationSuspendPreset,
            settings: UserSettingsSnapshot,
            nowMillis: Long = System.currentTimeMillis()
        ): Long = when (preset) {
            NotificationSuspendPreset.ONE_HOUR -> nowMillis + HOUR_MS
            NotificationSuspendPreset.THREE_HOURS -> nowMillis + 3L * HOUR_MS
            NotificationSuspendPreset.UNTIL_NEXT_FAJR -> {
                val today = buildDayScheduleForOffset(settings, nowMillis, dayDelta = 0)
                val todayFajr = today.obligatoryWaqts.firstOrNull { it.prayer == PrayerName.FAJR }
                // Resume 1 minute before Fajr starts so the Fajr alert itself can fire on time
                val todayResume = todayFajr?.startMillis?.minus(MINUTE_MS)
                if (todayResume != null && todayResume > nowMillis + 15_000L) {
                    todayResume
                } else {
                    val tomorrow = buildDayScheduleForOffset(settings, nowMillis, dayDelta = 1)
                    val tomorrowFajr = tomorrow.obligatoryWaqts.firstOrNull { it.prayer == PrayerName.FAJR }
                    (tomorrowFajr?.startMillis?.minus(MINUTE_MS)) ?: (nowMillis + 12L * HOUR_MS)
                }
            }
            NotificationSuspendPreset.UNTIL_TOMORROW_8AM -> {
                val tz = settings.location.resolveTimeZone()
                val cal = Calendar.getInstance(tz).apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, 8)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= nowMillis + 60_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                cal.timeInMillis
            }
            NotificationSuspendPreset.INDEFINITE -> 0L
        }

        fun formatResumeClockTime(
            epochMs: Long,
            settings: UserSettingsSnapshot,
            nowMillis: Long = System.currentTimeMillis()
        ): String {
            val tz = settings.location.resolveTimeZone()
            val pattern = if (settings.use24HourFormat) "HH:mm" else "h:mm a"
            val timeText = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = tz
            }.format(Date(epochMs))

            val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
            val targetCal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }
            val isSameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)

            return if (isSameDay) {
                timeText
            } else {
                if (settings.appLanguage == AppLanguage.BANGLA) {
                    "আগামীকাল $timeText"
                } else {
                    "Tomorrow $timeText"
                }
            }
        }

        /**
         * Pure, deterministic calculation of the next future trigger epoch for every enabled PrayerAlertTarget.
         * Evaluates today's schedule first; if a target's trigger time has already passed, uses tomorrow's exact schedule.
         */
        fun computeNextAlertInstances(
            settings: UserSettingsSnapshot,
            nowMillis: Long,
            firedTarget: PrayerAlertTarget? = null,
            firedTargetAdvanceAfterMillis: Long? = null
        ): List<ScheduledWaqtAlertInstance> {
            val alerts = settings.prayerAlerts
            if (alerts.isEffectivelySuspended(nowMillis)) return emptyList()
            if (alerts.totalActiveCount == 0 && !alerts.autoEnableSahriInRamadan) return emptyList()

            val yesterdaySchedule = if (alerts.ishaMakruhEnabled) {
                buildDayScheduleForOffset(settings, nowMillis, dayDelta = -1)
            } else {
                null
            }
            val todaySchedule = buildDayScheduleForOffset(settings, nowMillis, dayDelta = 0)
            val tomorrowSchedule = buildDayScheduleForOffset(settings, nowMillis, dayDelta = 1)

            val scheduled = mutableListOf<ScheduledWaqtAlertInstance>()
            for (target in PrayerAlertTarget.entries) {
                val manualEnabled = alerts.isEnabled(target)
                val offsetMins = alerts.offsetMinutes(target)
                val targetMinTriggerMillis = if (target == firedTarget && firedTargetAdvanceAfterMillis != null) {
                    maxOf(nowMillis + 2_000L, firedTargetAdvanceAfterMillis)
                } else {
                    nowMillis + 2_000L
                }

                if (target == PrayerAlertTarget.SAHRI && !manualEnabled) {
                    if (!alerts.autoEnableSahriInRamadan) continue
                    val (todayTrigger, todayWindow) = computeTriggerEpochAndWindow(
                        schedule = todaySchedule,
                        target = target,
                        offsetMins = offsetMins,
                        settings = settings
                    )
                    if (todaySchedule.hijriComponents.isRamadan && todayTrigger > targetMinTriggerMillis) {
                        scheduled.add(
                            ScheduledWaqtAlertInstance(
                                target = target,
                                triggerAtMillis = todayTrigger,
                                waqtWindowFormatted = todayWindow,
                                offsetMinutes = offsetMins
                            )
                        )
                    } else if (tomorrowSchedule.hijriComponents.isRamadan) {
                        val (tomorrowTrigger, tomorrowWindow) = computeTriggerEpochAndWindow(
                            schedule = tomorrowSchedule,
                            target = target,
                            offsetMins = offsetMins,
                            settings = settings
                        )
                        scheduled.add(
                            ScheduledWaqtAlertInstance(
                                target = target,
                                triggerAtMillis = tomorrowTrigger,
                                waqtWindowFormatted = tomorrowWindow,
                                offsetMinutes = offsetMins
                            )
                        )
                    }
                    continue
                }

                if (!manualEnabled) continue

                // Handle summer nights where yesterday's Islamic Midnight (Isha Makruh) falls after 00:00 AM today
                if (target == PrayerAlertTarget.ISHA_MAKRUH && yesterdaySchedule != null) {
                    val (yestTrigger, yestWindow) = computeTriggerEpochAndWindow(
                        schedule = yesterdaySchedule,
                        target = target,
                        offsetMins = offsetMins,
                        settings = settings
                    )
                    if (yestTrigger > targetMinTriggerMillis) {
                        scheduled.add(
                            ScheduledWaqtAlertInstance(
                                target = target,
                                triggerAtMillis = yestTrigger,
                                waqtWindowFormatted = yestWindow,
                                offsetMinutes = offsetMins
                            )
                        )
                        continue
                    }
                }

                val (todayTrigger, todayWindow) = computeTriggerEpochAndWindow(
                    schedule = todaySchedule,
                    target = target,
                    offsetMins = offsetMins,
                    settings = settings
                )

                val chosen = if (todayTrigger > targetMinTriggerMillis) {
                    ScheduledWaqtAlertInstance(
                        target = target,
                        triggerAtMillis = todayTrigger,
                        waqtWindowFormatted = todayWindow,
                        offsetMinutes = offsetMins
                    )
                } else {
                    val (tomorrowTrigger, tomorrowWindow) = computeTriggerEpochAndWindow(
                        schedule = tomorrowSchedule,
                        target = target,
                        offsetMins = offsetMins,
                        settings = settings
                    )
                    ScheduledWaqtAlertInstance(
                        target = target,
                        triggerAtMillis = tomorrowTrigger,
                        waqtWindowFormatted = tomorrowWindow,
                        offsetMinutes = offsetMins
                    )
                }
                scheduled.add(chosen)
            }
            return scheduled.sortedBy { it.triggerAtMillis }
        }

        private fun computeTriggerEpochAndWindow(
            schedule: DailyPrayerSchedule,
            target: PrayerAlertTarget,
            offsetMins: Int,
            settings: UserSettingsSnapshot
        ): Pair<Long, String> {
            fun cardOf(prayer: PrayerName) =
                schedule.obligatoryWaqts.first { it.prayer == prayer }

            return when (target) {
                PrayerAlertTarget.FAJR -> {
                    val c = cardOf(PrayerName.FAJR)
                    val window = "${c.startFormatted} – ${c.endFormatted}"
                    if (offsetMins == FAJR_OFFSET_15M_BEFORE_END) {
                        // 15 minutes before Fajr waqt ends (Sunrise)
                        (c.endMillis - 15L * MINUTE_MS) to window
                    } else {
                        (c.startMillis + offsetMins * MINUTE_MS) to window
                    }
                }
                PrayerAlertTarget.FAJR_END -> {
                    val c = cardOf(PrayerName.FAJR)
                    val safeBeforeEndMins = if (offsetMins >= 0) -15 else offsetMins
                    (c.endMillis + safeBeforeEndMins * MINUTE_MS) to "${c.startFormatted} – ${c.endFormatted}"
                }
                PrayerAlertTarget.DHUHR -> {
                    val c = cardOf(PrayerName.DHUHR)
                    (c.startMillis + offsetMins * MINUTE_MS) to "${c.startFormatted} – ${c.endFormatted}"
                }
                PrayerAlertTarget.ASR -> {
                    val c = cardOf(PrayerName.ASR)
                    (c.startMillis + offsetMins * MINUTE_MS) to "${c.startFormatted} – ${c.endFormatted}"
                }
                PrayerAlertTarget.MAGHRIB -> {
                    val c = cardOf(PrayerName.MAGHRIB)
                    (c.startMillis + offsetMins * MINUTE_MS) to "${c.startFormatted} – ${c.endFormatted}"
                }
                PrayerAlertTarget.ISHA -> {
                    val c = cardOf(PrayerName.ISHA)
                    (c.startMillis + offsetMins * MINUTE_MS) to "${c.startFormatted} – ${c.endFormatted}"
                }
                PrayerAlertTarget.SAHRI -> {
                    val fajrCard = cardOf(PrayerName.FAJR)
                    val sahriEndMillis = fajrCard.startMillis - settings.sahriWarningMinutes * MINUTE_MS
                    (sahriEndMillis + offsetMins * MINUTE_MS) to schedule.sahriEndFormatted
                }
                PrayerAlertTarget.SUNRISE_MAKRUH -> {
                    val sunriseSlot = schedule.forbiddenSlots.firstOrNull { it.id == "SUNRISE" }
                    val makruhStart = sunriseSlot?.startMillis ?: cardOf(PrayerName.FAJR).endMillis
                    val window = sunriseSlot?.let { "${it.startFormatted} – ${it.endFormatted}" }
                        ?: schedule.sunriseFormatted
                    (makruhStart + offsetMins * MINUTE_MS) to window
                }
                PrayerAlertTarget.ZAWAL_MAKRUH -> {
                    val zawalSlot = schedule.forbiddenSlots.firstOrNull { it.id == "ZAWAL" }
                    val makruhStart = zawalSlot?.startMillis ?: (cardOf(PrayerName.DHUHR).startMillis - 5L * MINUTE_MS)
                    val window = zawalSlot?.let { "${it.startFormatted} – ${it.endFormatted}" }
                        ?: cardOf(PrayerName.DHUHR).startFormatted
                    (makruhStart + offsetMins * MINUTE_MS) to window
                }
                PrayerAlertTarget.SUNRISE -> {
                    val fajrCard = cardOf(PrayerName.FAJR)
                    val sunriseSlot = schedule.forbiddenSlots.firstOrNull { it.id == "SUNRISE" }
                    val sunriseMillis = sunriseSlot?.startMillis ?: fajrCard.endMillis
                    val ishraqSlot = schedule.naflSlots.firstOrNull { it.id == "ISHRAQ" }
                    val window = ishraqSlot?.let { "${it.startFormatted} – ${it.endFormatted}" }
                        ?: schedule.sunriseFormatted
                    (sunriseMillis + offsetMins * MINUTE_MS) to window
                }
                PrayerAlertTarget.ASR_MAKRUH -> {
                    val asrCard = cardOf(PrayerName.ASR)
                    val makruhStart = asrCard.makruhStartMillis
                        ?: (cardOf(PrayerName.MAGHRIB).startMillis - settings.forbiddenBufferMinutes * MINUTE_MS)
                    val window = schedule.asrMakruhWindowFormatted.ifBlank {
                        "${asrCard.startFormatted} – ${asrCard.fullEndFormatted}"
                    }
                    (makruhStart + offsetMins * MINUTE_MS) to window
                }
                PrayerAlertTarget.ISHA_MAKRUH -> {
                    val ishaCard = cardOf(PrayerName.ISHA)
                    val makruhStart = ishaCard.makruhStartMillis ?: ishaCard.endMillis
                    val window = schedule.ishaMakruhWindowFormatted.ifBlank {
                        schedule.islamicMidnightFormatted
                    }
                    (makruhStart + offsetMins * MINUTE_MS) to window
                }
            }
        }

        internal fun buildDayScheduleForOffset(
            settings: UserSettingsSnapshot,
            referenceNowMillis: Long,
            dayDelta: Int,
            isViewingToday: Boolean = false
        ): DailyPrayerSchedule {
            val tz = settings.location.resolveTimeZone()
            val targetCal = Calendar.getInstance(tz).apply {
                timeInMillis = referenceNowMillis
                add(Calendar.DAY_OF_YEAR, dayDelta)
            }
            val prevCal = (targetCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            val nextCal = (targetCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

            fun solarFor(cal: Calendar) = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.let { noonCal ->
                SolarPrayerCalculator.calculateSolarDayTimings(
                    year = cal.get(Calendar.YEAR),
                    month1Based = cal.get(Calendar.MONTH) + 1,
                    day = cal.get(Calendar.DAY_OF_MONTH),
                    latitude = settings.location.latitude,
                    longitude = settings.location.longitude,
                    timeZoneOffsetHours = tz.getOffset(noonCal.timeInMillis) / 3_600_000.0,
                    method = settings.calculationMethod,
                    madhab = settings.asrMadhab,
                    highLatRule = settings.highLatitudeRule,
                    customFajrAngle = settings.customFajrAngle,
                    customIshaAngle = settings.customIshaAngle,
                    altitudeMeters = settings.location.altitudeMeters
                )
            }

            val todaySolar = solarFor(targetCal)
            val prevSolar = solarFor(prevCal)
            val nextSolar = solarFor(nextCal)

            val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = tz
            }.format(Date(targetCal.timeInMillis))
            val gregorianReadable = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).apply {
                timeZone = tz
            }.format(Date(targetCal.timeInMillis))
            val hijriComp = SolarPrayerCalculator.calculateHijriComponents(targetCal, settings.hijriDayOffset)

            return SolarPrayerCalculator.buildFullDailySchedule(
                nowCal = targetCal,
                nowMillis = referenceNowMillis,
                dateIso = dateIso,
                gregorianReadable = gregorianReadable,
                hijriReadable = hijriComp.formattedEn(),
                location = settings.location,
                method = settings.calculationMethod,
                madhab = settings.asrMadhab,
                rawTimings24h = todaySolar.prayerTimings24h,
                offsets = settings.waqtOffsets,
                sahriWarningMinutes = settings.sahriWarningMinutes,
                forbiddenBufferMinutes = settings.forbiddenBufferMinutes,
                use24HourFormat = settings.use24HourFormat,
                completedIds = emptySet(),
                isLive = false,
                hijriDayOffset = settings.hijriDayOffset,
                isViewingToday = isViewingToday,
                prevDayTimings24h = prevSolar.prayerTimings24h,
                nextDayTimings24h = nextSolar.prayerTimings24h,
                rawZawalStart24h = todaySolar.zawalStart24h,
                onlyProperSalahTimes = settings.onlyProperSalahTimes
            )
        }
    }
}
