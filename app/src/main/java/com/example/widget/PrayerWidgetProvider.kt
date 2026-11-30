package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class PinWidgetResult {
    REQUESTED,
    UNSUPPORTED_LAUNCHER
}

class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                refreshAllWidgets(context.applicationContext)
            } finally {
                pendingResult.finish()
                scope.cancel()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val manager = AppWidgetManager.getInstance(context)
        val remaining = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
        if (remaining.isEmpty()) {
            cancelScheduledWidgetRefresh(context.applicationContext)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelScheduledWidgetRefresh(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_SUSPEND -> {
                val appCtx = context.applicationContext
                val pendingResult = goAsync()
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                scope.launch {
                    try {
                        val repo = UserPreferencesRepository(appCtx)
                        val now = System.currentTimeMillis()
                        repo.clearExpiredSuspensionIfNeeded(now)
                        val current = repo.settingsFlow.first()
                        val currentlySuspended = current.prayerAlerts.isEffectivelySuspended(now)
                        val nextSuspended = !currentlySuspended

                        repo.setNotificationsSuspended(
                            suspended = nextSuspended,
                            untilEpochMs = 0L
                        )
                        if (nextSuspended) {
                            PrayerAlertPlaybackService.stopActiveAlert(
                                context = appCtx,
                                dismissNotification = true
                            )
                        }
                        val updated = repo.settingsFlow.first()
                        PrayerAlertScheduler(appCtx).scheduleAllFromSettings(updated, nowMillis = now)
                        refreshAllWidgets(appCtx, preloadedSettings = updated)
                    } finally {
                        pendingResult.finish()
                        scope.cancel()
                    }
                }
            }

            ACTION_WIDGET_REFRESH -> {
                val appCtx = context.applicationContext
                val pendingResult = goAsync()
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                scope.launch {
                    try {
                        val repo = UserPreferencesRepository(appCtx)
                        val cleared = repo.clearExpiredSuspensionIfNeeded()
                        val updated = repo.settingsFlow.first()
                        if (cleared) {
                            PrayerAlertScheduler(appCtx).scheduleAllFromSettings(updated)
                        }
                        refreshAllWidgets(appCtx, preloadedSettings = updated)
                    } finally {
                        pendingResult.finish()
                        scope.cancel()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_SUSPEND = "com.example.widget.ACTION_TOGGLE_SUSPEND"
        const val ACTION_WIDGET_REFRESH = "com.example.widget.ACTION_WIDGET_REFRESH"
        private const val REQUEST_CODE_OPEN_APP = 7301
        private const val REQUEST_CODE_TOGGLE_MUTE = 7302
        private const val REQUEST_CODE_BOUNDARY_REFRESH = 7303

        fun requestWidgetUpdate(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, PrayerWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val intent = Intent(appCtx, PrayerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            appCtx.sendBroadcast(intent)
        }

        suspend fun refreshAllWidgets(
            context: Context,
            preloadedSettings: UserSettingsSnapshot? = null
        ) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, PrayerWidgetProvider::class.java))
            if (ids.isEmpty()) {
                cancelScheduledWidgetRefresh(appCtx)
                return
            }

            val now = System.currentTimeMillis()
            val settings = preloadedSettings ?: run {
                val repo = UserPreferencesRepository(appCtx)
                repo.clearExpiredSuspensionIfNeeded(now)
                repo.settingsFlow.first()
            }

            val computed = computeWidgetDisplayModel(settings, now)
            val views = buildRemoteViews(appCtx, settings, computed)

            for (widgetId in ids) {
                manager.updateAppWidget(widgetId, views)
            }

            if (computed.nextBoundaryRefreshMillis > now + 2_000L) {
                scheduleNextWidgetRefresh(appCtx, computed.nextBoundaryRefreshMillis)
            }
        }

        fun requestPinWidget(context: Context): PinWidgetResult {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                return PinWidgetResult.UNSUPPORTED_LAUNCHER
            }
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) {
                return PinWidgetResult.UNSUPPORTED_LAUNCHER
            }
            val provider = ComponentName(context, PrayerWidgetProvider::class.java)
            val accepted = runCatching {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
            return if (accepted) PinWidgetResult.REQUESTED else PinWidgetResult.UNSUPPORTED_LAUNCHER
        }

        private data class WidgetDisplayModel(
            val eyebrow: String,
            val nextPrayerName: String,
            val nextPrayerTime: String,
            val subtext: String,
            val isSuspended: Boolean,
            val mutePillLabel: String,
            val nextBoundaryRefreshMillis: Long
        )

        private fun computeWidgetDisplayModel(
            settings: UserSettingsSnapshot,
            nowMillis: Long
        ): WidgetDisplayModel {
            val lang = settings.appLanguage
            val useBnDigits = settings.useBanglaDigits
            val alerts = settings.prayerAlerts
            val isSuspended = alerts.isEffectivelySuspended(nowMillis)

            val todaySchedule = PrayerAlertScheduler.buildDayScheduleForOffset(
                settings = settings,
                referenceNowMillis = nowMillis,
                dayDelta = 0
            )
            val tomorrowSchedule = PrayerAlertScheduler.buildDayScheduleForOffset(
                settings = settings,
                referenceNowMillis = nowMillis,
                dayDelta = 1
            )

            val activeWaqt = todaySchedule.obligatoryWaqts.firstOrNull {
                nowMillis in it.startMillis until it.endMillis
            }
            val nextWaqt = todaySchedule.obligatoryWaqts.firstOrNull { it.startMillis > nowMillis }
                ?: tomorrowSchedule.obligatoryWaqts.firstOrNull { it.prayer == PrayerName.FAJR }
                ?: todaySchedule.obligatoryWaqts.first()

            val cityShort = settings.location.displayLabel(lang)
            val eyebrow = AppStrings.tr(
                lang,
                "পরবর্তী ওয়াক্ত • $cityShort",
                "NEXT PRAYER • $cityShort"
            )
            val nextPrayerName = nextWaqt.prayer.title(lang)
            val nextPrayerTime = AppStrings.digits(nextWaqt.startFormatted, useBnDigits)

            val subtext = when {
                isSuspended && alerts.isTimedSuspendActive(nowMillis) -> {
                    val resumeStr = AppStrings.digits(
                        PrayerAlertScheduler.formatResumeClockTime(
                            epochMs = alerts.suspendedUntilEpochMs,
                            settings = settings,
                            nowMillis = nowMillis
                        ),
                        useBnDigits
                    )
                    AppStrings.tr(
                        lang,
                        "স্থগিত • চালু হবে $resumeStr",
                        "Paused until $resumeStr"
                    )
                }
                isSuspended -> {
                    AppStrings.tr(
                        lang,
                        "সব এলার্ট স্থগিত • ট্যাপে চালু করুন",
                        "Alerts paused • Tap pill to resume"
                    )
                }
                activeWaqt != null -> {
                    val activeName = activeWaqt.prayer.title(lang)
                    val endsAt = AppStrings.digits(activeWaqt.endFormatted, useBnDigits)
                    AppStrings.tr(
                        lang,
                        "চলমান: $activeName • শেষ $endsAt",
                        "Now: $activeName • Ends $endsAt"
                    )
                }
                else -> {
                    val activeCount = alerts.totalActiveCount
                    if (activeCount > 0) {
                        AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "$activeCount টি এলার্ট সক্রিয়",
                                "$activeCount alerts active"
                            ),
                            useBnDigits
                        )
                    } else {
                        AppStrings.tr(
                            lang,
                            "প্রো মুসলিম খুলতে ট্যাপ করুন",
                            "Tap to open Pro Muslim"
                        )
                    }
                }
            }

            val mutePillLabel = if (isSuspended) {
                AppStrings.tr(lang, "স্থগিত", "Paused")
            } else {
                AppStrings.tr(lang, "চালু", "Active")
            }

            val candidateBoundaries = buildList {
                todaySchedule.obligatoryWaqts.forEach { w ->
                    if (w.startMillis > nowMillis + 2_000L) add(w.startMillis)
                    if (w.endMillis > nowMillis + 2_000L) add(w.endMillis)
                }
                if (nextWaqt.startMillis > nowMillis + 2_000L) add(nextWaqt.startMillis)
                if (isSuspended && alerts.suspendedUntilEpochMs > nowMillis + 2_000L) {
                    add(alerts.suspendedUntilEpochMs)
                }
            }
            val nextBoundary = (candidateBoundaries.minOrNull() ?: (nowMillis + 1_800_000L)) + 1_500L

            return WidgetDisplayModel(
                eyebrow = eyebrow,
                nextPrayerName = nextPrayerName,
                nextPrayerTime = nextPrayerTime,
                subtext = subtext,
                isSuspended = isSuspended,
                mutePillLabel = mutePillLabel,
                nextBoundaryRefreshMillis = nextBoundary
            )
        }

        private fun buildRemoteViews(
            context: Context,
            settings: UserSettingsSnapshot,
            model: WidgetDisplayModel
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer)

            views.setTextViewText(R.id.widget_eyebrow_text, model.eyebrow)
            views.setTextViewText(R.id.widget_prayer_name_text, model.nextPrayerName)
            views.setTextViewText(R.id.widget_prayer_time_text, model.nextPrayerTime)
            views.setTextViewText(R.id.widget_status_subtext, model.subtext)
            views.setTextColor(
                R.id.widget_status_subtext,
                ContextCompat.getColor(
                    context,
                    if (model.isSuspended) R.color.widget_subtext_paused else R.color.widget_subtext
                )
            )

            views.setInt(
                R.id.widget_mute_button,
                "setBackgroundResource",
                if (model.isSuspended) R.drawable.bg_widget_pill_paused else R.drawable.bg_widget_pill_active
            )
            views.setImageViewResource(
                R.id.widget_mute_icon,
                if (model.isSuspended) R.drawable.ic_widget_bell_paused else R.drawable.ic_widget_bell_active
            )
            views.setTextViewText(R.id.widget_mute_label, model.mutePillLabel)
            views.setTextColor(
                R.id.widget_mute_label,
                ContextCompat.getColor(
                    context,
                    if (model.isSuspended) R.color.widget_pill_paused_fg else R.color.widget_pill_active_fg
                )
            )
            val contentDesc = if (model.isSuspended) {
                AppStrings.tr(settings.appLanguage, "নোটিফিকেশন পুনরায় চালু করুন", "Resume prayer notifications")
            } else {
                AppStrings.tr(settings.appLanguage, "সব নোটিফিকেশন স্থগিত করুন", "Suspend all prayer notifications")
            }
            views.setContentDescription(R.id.widget_mute_button, contentDesc)

            // Tap prayer info -> Open Pro Muslim
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prayer_info_container, openAppPendingIntent)

            // Tap mute pill -> Instant 1-tap toggle without launching app
            val toggleIntent = Intent(context, PrayerWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_SUSPEND
            }
            val togglePendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_TOGGLE_MUTE,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_mute_button, togglePendingIntent)

            return views
        }

        private fun scheduleNextWidgetRefresh(context: Context, triggerAtMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_BOUNDARY_REFRESH,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }

        private fun cancelScheduledWidgetRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_BOUNDARY_REFRESH,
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
    }
}
