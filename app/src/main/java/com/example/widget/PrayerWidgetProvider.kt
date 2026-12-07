package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.domain.model.WidgetBackgroundStyle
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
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

            val intent = Intent(appCtx, PrayerWidgetActionReceiver::class.java).apply {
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
            val isTransparent = settings.widgetBackgroundStyle == WidgetBackgroundStyle.TRANSPARENT
            val compactLayout = if (isTransparent) {
                R.layout.widget_next_prayer_transparent
            } else {
                R.layout.widget_next_prayer
            }
            val tallLayout = if (isTransparent) {
                R.layout.widget_next_prayer_tall_transparent
            } else {
                R.layout.widget_next_prayer_tall
            }
            val compactViews = buildViewsForLayout(
                context = appCtx,
                layoutResId = compactLayout,
                hasEyebrow = false,
                settings = settings,
                model = computed
            )
            val tallViews = buildViewsForLayout(
                context = appCtx,
                layoutResId = tallLayout,
                hasEyebrow = true,
                settings = settings,
                model = computed
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val responsiveViews = RemoteViews(
                    mapOf(
                        SizeF(160f, 44f) to compactViews,
                        SizeF(160f, 84f) to tallViews
                    )
                )
                for (widgetId in ids) {
                    manager.updateAppWidget(widgetId, responsiveViews)
                }
            } else {
                for (widgetId in ids) {
                    val minHeightDp = manager.getAppWidgetOptions(widgetId)
                        .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    val chosenViews = if (minHeightDp >= 84) tallViews else compactViews
                    manager.updateAppWidget(widgetId, chosenViews)
                }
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
            val currentLabel: String,
            val currentPrayerName: String,
            val currentTimeDetail: String,
            val nextLabel: String,
            val nextPrayerName: String,
            val nextPrayerTime: String,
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
                dayDelta = 0,
                isViewingToday = true
            )
            val tomorrowSchedule = PrayerAlertScheduler.buildDayScheduleForOffset(
                settings = settings,
                referenceNowMillis = nowMillis,
                dayDelta = 1
            )

            val activeForbidden = todaySchedule.activeForbiddenSlot?.takeIf { it.id != "SUNSET" }
            val activeWaqt = todaySchedule.activeRunningWaqt ?: todaySchedule.obligatoryWaqts.firstOrNull {
                nowMillis in it.startMillis until it.endMillis
            }
            val nextWaqt = todaySchedule.obligatoryWaqts.firstOrNull { it.startMillis > nowMillis }
                ?: tomorrowSchedule.obligatoryWaqts.firstOrNull { it.prayer == PrayerName.FAJR }
                ?: todaySchedule.obligatoryWaqts.first()

            val cityShort = settings.location.compactHeaderLabel(lang)
            val eyebrow = when {
                isSuspended && alerts.isTimedSuspendActive(nowMillis) -> {
                    val resumeStr = AppStrings.digits(
                        PrayerAlertScheduler.formatResumeClockTime(
                            epochMs = alerts.suspendedUntilEpochMs,
                            settings = settings,
                            nowMillis = nowMillis
                        ),
                        useBnDigits
                    )
                    AppStrings.tr(lang, "$cityShort • স্থগিত ($resumeStr পর্যন্ত)", "$cityShort • Paused until $resumeStr")
                }
                isSuspended -> AppStrings.tr(lang, "$cityShort • এলার্ট স্থগিত", "$cityShort • Alerts paused")
                else -> cityShort
            }

            val currentLabel: String
            val currentPrayerName: String
            val currentTimeDetail: String
            when {
                activeForbidden != null -> {
                    currentLabel = AppStrings.tr(lang, "নিষিদ্ধ", "AVOID")
                    currentPrayerName = AppStrings.tr(lang, activeForbidden.titleBn, activeForbidden.titleEn)
                    val endsAt = AppStrings.digits(activeForbidden.endFormatted, useBnDigits)
                    currentTimeDetail = AppStrings.tr(lang, "• শেষ $endsAt", "• ends $endsAt")
                }
                activeWaqt != null -> {
                    currentLabel = if (activeWaqt.isInMakruhNow) {
                        AppStrings.tr(lang, "মাকরূহ", "MAKRUH")
                    } else {
                        AppStrings.tr(lang, "চলমান", "NOW")
                    }
                    currentPrayerName = activeWaqt.prayer.title(lang)
                    val endsAt = AppStrings.digits(activeWaqt.fullEndFormatted, useBnDigits)
                    currentTimeDetail = AppStrings.tr(lang, "• শেষ $endsAt", "• ends $endsAt")
                }
                else -> {
                    currentLabel = AppStrings.tr(lang, "এখন", "NOW")
                    currentPrayerName = AppStrings.tr(lang, "চাশত / বিরতি", "Duha / Wait")
                    currentTimeDetail = ""
                }
            }

            val nextLabel = AppStrings.tr(lang, "পরবর্তী", "NEXT")
            val nextPrayerName = nextWaqt.prayer.title(lang)
            val nextPrayerTime = AppStrings.digits(nextWaqt.startFormatted, useBnDigits)

            val mutePillLabel = if (isSuspended) {
                AppStrings.tr(lang, "স্থগিত", "Paused")
            } else {
                AppStrings.tr(lang, "চালু", "Active")
            }

            val candidateBoundaries = buildList {
                todaySchedule.obligatoryWaqts.forEach { w ->
                    if (w.startMillis > nowMillis + 2_000L) add(w.startMillis)
                    if (w.endMillis > nowMillis + 2_000L) add(w.endMillis)
                    val makruhStart = w.makruhStartMillis
                    if (makruhStart != null && makruhStart > nowMillis + 2_000L) add(makruhStart)
                }
                todaySchedule.forbiddenSlots.forEach { slot ->
                    if (slot.startMillis > nowMillis + 2_000L) add(slot.startMillis)
                    if (slot.endMillis > nowMillis + 2_000L) add(slot.endMillis)
                }
                if (nextWaqt.startMillis > nowMillis + 2_000L) add(nextWaqt.startMillis)
                if (isSuspended && alerts.suspendedUntilEpochMs > nowMillis + 2_000L) {
                    add(alerts.suspendedUntilEpochMs)
                }
            }
            val nextBoundary = (candidateBoundaries.minOrNull() ?: (nowMillis + 1_800_000L)) + 1_500L

            return WidgetDisplayModel(
                eyebrow = eyebrow,
                currentLabel = currentLabel,
                currentPrayerName = currentPrayerName,
                currentTimeDetail = currentTimeDetail,
                nextLabel = nextLabel,
                nextPrayerName = nextPrayerName,
                nextPrayerTime = nextPrayerTime,
                isSuspended = isSuspended,
                mutePillLabel = mutePillLabel,
                nextBoundaryRefreshMillis = nextBoundary
            )
        }

        private fun applyThemeAwareColorRes(views: RemoteViews, viewId: Int, context: Context, colorResId: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(viewId, "setTextColor", colorResId)
            } else {
                views.setTextColor(viewId, ContextCompat.getColor(context, colorResId))
            }
        }

        private fun buildViewsForLayout(
            context: Context,
            layoutResId: Int,
            hasEyebrow: Boolean,
            settings: UserSettingsSnapshot,
            model: WidgetDisplayModel
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutResId)
            val bgStyle = settings.widgetBackgroundStyle
            val isTransparent = bgStyle == WidgetBackgroundStyle.TRANSPARENT

            if (!isTransparent) {
                val rootBgRes = if (bgStyle == WidgetBackgroundStyle.FROSTED) {
                    R.drawable.bg_prayer_widget_frosted
                } else {
                    R.drawable.bg_prayer_widget
                }
                views.setInt(R.id.widget_root, "setBackgroundResource", rootBgRes)
            }

            if (hasEyebrow) {
                views.setTextViewText(R.id.widget_eyebrow_text, model.eyebrow)
                if (isTransparent) {
                    views.setTextColor(
                        R.id.widget_eyebrow_text,
                        if (model.isSuspended) 0xFFFDBA74.toInt() else 0xFFEDC468.toInt()
                    )
                } else {
                    applyThemeAwareColorRes(
                        views,
                        R.id.widget_eyebrow_text,
                        context,
                        if (model.isSuspended) R.color.widget_subtext_paused else R.color.widget_eyebrow_text
                    )
                }
            }
            views.setTextViewText(R.id.widget_current_label, model.currentLabel)
            views.setTextViewText(R.id.widget_current_prayer_text, model.currentPrayerName)
            views.setTextViewText(R.id.widget_current_time_text, model.currentTimeDetail)
            views.setTextViewText(R.id.widget_next_label, model.nextLabel)
            views.setTextViewText(R.id.widget_next_prayer_text, model.nextPrayerName)
            views.setTextViewText(R.id.widget_next_time_text, model.nextPrayerTime)

            val pillBgRes = when {
                isTransparent && model.isSuspended -> R.drawable.bg_widget_pill_paused_transparent
                isTransparent -> R.drawable.bg_widget_pill_active_transparent
                model.isSuspended -> R.drawable.bg_widget_pill_paused
                else -> R.drawable.bg_widget_pill_active
            }
            views.setInt(R.id.widget_mute_button, "setBackgroundResource", pillBgRes)
            views.setImageViewResource(
                R.id.widget_mute_icon,
                if (model.isSuspended) R.drawable.ic_widget_bell_paused else R.drawable.ic_widget_bell_active
            )
            views.setTextViewText(R.id.widget_mute_label, model.mutePillLabel)
            if (isTransparent) {
                views.setTextColor(
                    R.id.widget_mute_label,
                    if (model.isSuspended) 0xFFFFE2C8.toInt() else 0xFFFFFFFF.toInt()
                )
            } else {
                applyThemeAwareColorRes(
                    views,
                    R.id.widget_mute_label,
                    context,
                    if (model.isSuspended) R.color.widget_pill_paused_fg else R.color.widget_pill_active_fg
                )
            }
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
            val toggleIntent = Intent(context, PrayerWidgetActionReceiver::class.java).apply {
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
            val intent = Intent(context, PrayerWidgetActionReceiver::class.java).apply {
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
            val intent = Intent(context, PrayerWidgetActionReceiver::class.java).apply {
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
