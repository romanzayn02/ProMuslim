package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Private (non-exported) receiver for widget button taps and scheduled boundary refreshes so
 * third-party apps cannot broadcast ACTION_TOGGLE_SUSPEND to silence prayer notifications.
 */
class PrayerWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            PrayerWidgetProvider.ACTION_TOGGLE_SUSPEND -> {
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
                        PrayerWidgetProvider.refreshAllWidgets(appCtx, preloadedSettings = updated)
                    } finally {
                        pendingResult.finish()
                        scope.cancel()
                    }
                }
            }

            PrayerWidgetProvider.ACTION_WIDGET_REFRESH -> {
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
                        PrayerWidgetProvider.refreshAllWidgets(appCtx, preloadedSettings = updated)
                    } finally {
                        pendingResult.finish()
                        scope.cancel()
                    }
                }
            }
        }
    }
}
