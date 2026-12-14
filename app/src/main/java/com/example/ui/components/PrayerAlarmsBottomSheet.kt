package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ComponentName
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.AdaptiveSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.speech.tts.TextToSpeech
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerTonePreviewPlayer
import com.example.data.alarm.PrayerVoiceAnnouncer
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.PrayerAlertsSettings
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.adaptiveSheetContainerColor
import kotlin.math.abs

import com.example.data.local.UserSettingsSnapshot
import com.example.domain.model.NotificationSuspendPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerAlarmsBottomSheet(
    settingsSnapshot: UserSettingsSnapshot,
    alertsSettings: PrayerAlertsSettings,
    nextAlertSummary: String?,
    alertStatusMessage: String?,
    onToggleSuspendNotifications: () -> Unit = {},
    onSuspendNotificationsWithPreset: (NotificationSuspendPreset) -> Unit = {},
    onResumeNotifications: () -> Unit = {},
    onSetAllFiveFardAlerts: (Boolean) -> Unit,
    onSetAllFourMakruhAlerts: (Boolean) -> Unit = {},
    onSetAutoEnableSahriInRamadan: (Boolean) -> Unit = {},
    onSetTargetEnabled: (PrayerAlertTarget, Boolean) -> Unit,
    onSetTargetOffset: (PrayerAlertTarget, Int) -> Unit,
    onSelectSoundOption: (PrayerAlertSoundOption) -> Unit,
    onImportCustomAudioUri: (Uri) -> Unit,
    onSetWakeScreenWhenOff: (Boolean) -> Unit,
    onSetRespectSilentMode: (Boolean) -> Unit,
    onSetVibrateOnAlert: (Boolean) -> Unit,
    onSetUseAlarmAudioStream: (Boolean) -> Unit = {},
    onPreviewSound: () -> Unit,
    onStopPreview: () -> Unit,
    onTriggerTestAlert: () -> Unit,
    onPreviewFullScreenAlert: () -> Unit = {},
    onScheduleTenSecondLockTest: () -> Unit = {},
    onRefreshSchedule: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPreviewPlaying by PrayerTonePreviewPlayer.isPreviewPlaying.collectAsStateWithLifecycle()
    val voicePreviewFallbackWarning by PrayerTonePreviewPlayer.voicePreviewFallbackWarning.collectAsStateWithLifecycle()

    var hasPostNotifPermission by remember {
        mutableStateOf(checkNotificationPermission(context))
    }
    var isChannelDegraded by remember {
        mutableStateOf(isAlertChannelDegraded(context, alertsSettings.vibrateOnAlert))
    }
    var canExactAlarm by remember {
        mutableStateOf(checkExactAlarmPermission(context))
    }
    var canFullScreenWake by remember {
        mutableStateOf(checkFullScreenIntentPermission(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(checkBatteryUnrestricted(context))
    }
    var hasPromptedNotifOnce by remember { mutableStateOf(false) }
    var alarmStreamVolume by remember {
        mutableStateOf(readAlarmStreamVolume(context))
    }
    var isSelectedVoicePackInstalled by remember { mutableStateOf(true) }
    var resumeCheckTick by remember { mutableStateOf(0) }
    var pendingPostNotifAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(alertsSettings.soundOption, alertsSettings.vibrateOnAlert, alertsSettings.useAlarmAudioStream, resumeCheckTick) {
        isChannelDegraded = isAlertChannelDegraded(context, alertsSettings.vibrateOnAlert)
        alarmStreamVolume = readAlarmStreamVolume(context)
        if (alertsSettings.soundOption.isVoiceAlert) {
            isSelectedVoicePackInstalled = PrayerVoiceAnnouncer.isVoiceLanguageAvailable(
                context = context,
                isBangla = alertsSettings.soundOption == PrayerAlertSoundOption.BANGLA_VOICE
            )
        } else {
            isSelectedVoicePackInstalled = true
        }
    }

    // Re-check permissions and refresh alarm schedule when returning from OS settings
    DisposableEffect(lifecycleOwner, alertsSettings.vibrateOnAlert) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPostNotifPermission = checkNotificationPermission(context)
                isChannelDegraded = isAlertChannelDegraded(context, alertsSettings.vibrateOnAlert)
                canExactAlarm = checkExactAlarmPermission(context)
                canFullScreenWake = checkFullScreenIntentPermission(context)
                isBatteryUnrestricted = checkBatteryUnrestricted(context)
                alarmStreamVolume = readAlarmStreamVolume(context)
                resumeCheckTick++
                onRefreshSchedule()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopPreview()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val nowReady = granted && checkNotificationPermission(context)
        hasPostNotifPermission = nowReady
        isChannelDegraded = isAlertChannelDegraded(context, alertsSettings.vibrateOnAlert)
        val deferred = pendingPostNotifAction
        pendingPostNotifAction = null
        if (nowReady) {
            onRefreshSchedule()
            deferred?.invoke()
        } else if (!granted && hasPromptedNotifOnce) {
            // Only redirect to OS Settings if the system dialog can no longer be shown (permanently denied)
            val activity = context.findActivity()
            val canShowAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (!canShowAgain) {
                openAppNotificationSettings(context, alertsSettings.vibrateOnAlert)
            }
        }
        hasPromptedNotifOnce = true
    }

    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportCustomAudioUri(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer_alarms_bottom_sheet"),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 16.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "নামাজের ওয়াক্ত এলার্ট ও কাস্টম সাউন্ড",
                                    "Prayer Waqt Alerts & Custom Sound"
                                ),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        AdaptiveSheetCloseButton(
                            onClick = {
                                onStopPreview()
                                onDismiss()
                            }
                        )
                    }
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "সিস্টেম ক্লক এলার্ম নয় — স্বতন্ত্র সাউন্ডে ১ বার বাজবে এবং স্ক্রিন বন্ধ থাকলে ফুল-স্ক্রিন কার্ড দেখাবে।",
                            "Clean prayer notification alert — plays once with distinct sound and wakes lock screen without clock-alarm clutter."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!nextAlertSummary.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = AppStrings.digits(nextAlertSummary, useBnDigits),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (!alertStatusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = alertStatusMessage,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 1-Tap Master Suspend Notifications Card (Tap to mute/resume, Long-press or timer icon for timed pause)
            item(key = "alarms_sheet_suspend_card") {
                NotificationSuspendCard(
                    settings = settingsSnapshot,
                    onToggleSuspend = onToggleSuspendNotifications,
                    onSuspendWithPreset = onSuspendNotificationsWithPreset,
                    onResumeNotifications = onResumeNotifications,
                    testTagPrefix = "alarms_sheet_suspend"
                )
            }

            // Permission Readiness Cards (shown if any Android permission, channel, battery restriction, or Xiaomi HyperOS lock-screen step needs attention)
            val isXiaomiDevice = isXiaomiHyperOsDevice()
            val showBatteryHint = alertsSettings.totalActiveCount > 0 && !isBatteryUnrestricted
            val showHyperOsCard = isXiaomiDevice && alertsSettings.totalActiveCount > 0
            if (!hasPostNotifPermission || isChannelDegraded || !canExactAlarm || (alertsSettings.wakeScreenWhenOff && !canFullScreenWake) || showBatteryHint || showHyperOsCard) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "লক স্ক্রিনে সঠিক সময়ে এলার্ট পেতে নিচের অনুমতি দিন",
                                        "Enable Permissions for Lock-Screen Alerts"
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            if (!hasPostNotifPermission || isChannelDegraded) {
                                Button(
                                    onClick = {
                                        if (isChannelDegraded && hasPostNotifPermission) {
                                            openAppNotificationSettings(context, alertsSettings.vibrateOnAlert)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            openAppNotificationSettings(context, alertsSettings.vibrateOnAlert)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("grant_post_notifications_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isChannelDegraded && hasPostNotifPermission) {
                                            AppStrings.tr(
                                                lang,
                                                "নোটিফিকেশন চ্যানেল (হাই/পপ-আপ) চালু করুন",
                                                "Enable High-Priority Alert Banner Channel"
                                            )
                                        } else {
                                            AppStrings.tr(
                                                lang,
                                                "নোটিফিকেশন অনুমতি দিন",
                                                "Allow Prayer Notifications"
                                            )
                                        }
                                    )
                                }
                            }

                            if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Button(
                                    onClick = {
                                        com.example.data.permissions.AppPermissionsHelper.openExactAlarmSettings(context)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        AppStrings.tr(
                                            lang,
                                            "সঠিক সময়ে এলার্ট (Exact Alarm) চালু করুন",
                                            "Allow Exact Alarm (Required for Lock Screen)"
                                        )
                                    )
                                }
                            }

                            if (alertsSettings.wakeScreenWhenOff && !canFullScreenWake && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                OutlinedButton(
                                    onClick = {
                                        com.example.data.permissions.AppPermissionsHelper.openFullScreenIntentSettings(context)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        AppStrings.tr(
                                            lang,
                                            "লক স্ক্রিনে ফুল-স্ক্রিন এলার্ট অনুমতি দিন",
                                            "Allow Lock-Screen Full-Screen Alert"
                                        )
                                    )
                                }
                            }

                            if (showBatteryHint || showHyperOsCard) {
                                OutlinedButton(
                                    onClick = { openAppBatteryDetailsSettings(context) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("battery_unrestricted_settings_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        AppStrings.tr(
                                            lang,
                                            "ব্যাটারি সেভার → No Restrictions সেট করুন",
                                            "Set Battery Saver → No Restrictions"
                                        )
                                    )
                                }
                            }

                            if (showHyperOsCard) {
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "Xiaomi / POCO (HyperOS) ফোনে ফোন লক থাকা অবস্থায় এলার্ট পেতে Autostart এবং Other Permissions → Show on Lock Screen চালু রাখুন:",
                                        "On Xiaomi / POCO (HyperOS), enable Background Autostart & 'Show on Lock screen' so alerts fire while locked:"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { openXiaomiAutostartSettings(context) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = AppStrings.tr(lang, "Autostart", "Autostart"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { openXiaomiOtherPermissionsSettings(context) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = AppStrings.tr(lang, "লক-স্ক্রিন অনুমতি", "Lock Permissions"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Master 5 Fard Toggle Card
            item {
                val allFiveEnabled = alertsSettings.activeFardCount == 5
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allFiveEnabled) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (allFiveEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "সকল ৫ ওয়াক্ত ফরজ নামাজের এলার্ট",
                                    "All 5 Daily Salah Alerts"
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.digits(
                                    AppStrings.tr(
                                        lang,
                                        "সক্রিয়: ${alertsSettings.activeFardCount}/৫ ওয়াক্ত",
                                        "Active: ${alertsSettings.activeFardCount}/5 obligatory prayers"
                                    ),
                                    useBnDigits
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = allFiveEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSetAllFiveFardAlerts(enable)
                            },
                            modifier = Modifier.testTag("switch_all_five_fard_alerts")
                        )
                    }
                }
            }

            // Master 4 Makruh / Forbidden Windows Toggle Card
            item {
                val allFourMakruhEnabled = alertsSettings.activeMakruhCount == 4
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allFourMakruhEnabled) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (allFourMakruhEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "সকল ৪টি মাকরূহ / নিষিদ্ধ সময়ের এলার্ট",
                                    "All 4 Makruh / Forbidden Time Alerts"
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.digits(
                                    AppStrings.tr(
                                        lang,
                                        "সক্রিয়: ${alertsSettings.activeMakruhCount}/৪ (সূর্যোদয়, যাওয়াল, সূর্যাস্ত, মধ্যরাত)",
                                        "Active: ${alertsSettings.activeMakruhCount}/4 (Sunrise, Zawal, Sunset, Midnight)"
                                    ),
                                    useBnDigits
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = allFourMakruhEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSetAllFourMakruhAlerts(enable)
                            },
                            modifier = Modifier.testTag("switch_all_four_makruh_alerts")
                        )
                    }
                }
            }

            // Auto-Enable Sahri in Ramadan Card
            item {
                val autoSahri = alertsSettings.autoEnableSahriInRamadan
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (autoSahri) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (autoSahri) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "রমজানে সাহরীর এলার্ট স্বয়ংক্রিয় চালু",
                                    "Auto-Enable Sahri Alert in Ramadan"
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "পবিত্র রমজান মাসে সাহরীর এলার্ট নিজে থেকেই চালু হবে এবং ঈদে বন্ধ হবে (নফল রোজার জন্য নিচ থেকে আলাদাভাবে চালু রাখুন)",
                                    "Turns on automatically throughout Ramadan and turns off at Eid (toggle Sahri below directly for year-round fasts)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = autoSahri,
                            onCheckedChange = { enable ->
                                if (enable && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSetAutoEnableSahriInRamadan(enable)
                            },
                            modifier = Modifier.testTag("switch_auto_sahri_ramadan")
                        )
                    }
                }
            }

            // Custom Sound & Tone Picker Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "এলার্ট সাউন্ড, বাংলা/ইংরেজি ভয়েস ও কাস্টম আযান",
                                    "Alert Sound, Bangla/English Voice & Custom Audio"
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        PrayerAlertSoundOption.entries.forEach { option ->
                            val selected = alertsSettings.soundOption == option
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.6.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (option == PrayerAlertSoundOption.CUSTOM_FILE && alertsSettings.customAudioPath.isBlank()) {
                                            customAudioLauncher.launch(arrayOf("audio/*"))
                                        } else {
                                            onSelectSoundOption(option)
                                        }
                                    }
                                    .testTag("sound_option_${option.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.title(lang),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val sub = if (option == PrayerAlertSoundOption.CUSTOM_FILE && alertsSettings.customAudioName.isNotBlank()) {
                                            AppStrings.tr(
                                                lang,
                                                "নির্বাচিত ফাইল: ${alertsSettings.customAudioName}",
                                                "Selected: ${alertsSettings.customAudioName}"
                                            )
                                        } else {
                                            option.subtitle(lang)
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (option == PrayerAlertSoundOption.CUSTOM_FILE) {
                                        OutlinedButton(
                                            onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("pick_custom_audio_button")
                                        ) {
                                            Icon(
                                                imageVector = if (alertsSettings.customAudioName.isNotBlank()) {
                                                    Icons.Filled.AudioFile
                                                } else {
                                                    Icons.Outlined.UploadFile
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = AppStrings.tr(lang, "ফাইল বাছুন", "Browse"),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (alertsSettings.soundOption.isVoiceAlert &&
                            (!isSelectedVoicePackInstalled || voicePreviewFallbackWarning)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "আপনার ফোনে এই ভাষার অফলাইন ভয়েস ডাটা পাওয়া যায়নি। নিচের বাটন থেকে ফোনের Text-to-Speech ভয়েস ডাটা ডাউনলোড/চালু করুন (না থাকলে স্বয়ংক্রিয়ভাবে চাইম বাজবে)।",
                                            "Offline voice pack for this language wasn't detected on your phone. Open TTS settings below to install voice data (falls back to chime automatically)."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                                )
                                            }.onFailure {
                                                runCatching {
                                                    context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            AppStrings.tr(
                                                lang,
                                                "ভয়েস ডাটা সেটিংস খুলুন",
                                                "Open Voice / TTS Settings"
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Preview Sound/Voice & Test Banner Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isPreviewPlaying) onStopPreview() else onPreviewSound()
                                },
                                enabled = alertsSettings.soundOption != PrayerAlertSoundOption.SILENT_BANNER,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preview_alert_sound_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPreviewPlaying) {
                                        AppStrings.tr(lang, "থামান", "Stop")
                                    } else if (alertsSettings.soundOption.isVoiceAlert) {
                                        AppStrings.tr(lang, "ভয়েস শুনুন", "Preview Voice")
                                    } else {
                                        AppStrings.tr(lang, "সাউন্ড শুনুন", "Preview Tone")
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        pendingPostNotifAction = onTriggerTestAlert
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTriggerTestAlert()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_full_alert_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppStrings.tr(lang, "টেস্ট ব্যানার", "Test Banner"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Dedicated Full-Screen Alert Preview & 10-Second Lock-Screen Alarm Test Buttons
                        FilledTonalButton(
                            onClick = {
                                if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingPostNotifAction = onPreviewFullScreenAlert
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onPreviewFullScreenAlert()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preview_fullscreen_alert_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "ফুল-স্ক্রিন এলার্ট প্রিভিউ দেখুন",
                                    "Preview Full-Screen Wake Alert"
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingPostNotifAction = onScheduleTenSecondLockTest
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onScheduleTenSecondLockTest()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_10s_lockscreen_test_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "১০ সেকেন্ডে লক-স্ক্রিন টেস্ট (ফোন লক করে দেখুন)",
                                    "Test in 10s (Lock Phone to Verify)"
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // Screen-Off Wake & Silent Behavior Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "স্ক্রিন ও সাইলেন্ট মোড আচরণ",
                                "Screen Wake & Silent Mode Behavior"
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        BehaviorSwitchRow(
                            title = AppStrings.tr(
                                lang,
                                "স্ক্রিন বন্ধ থাকলে ফুল-স্ক্রিন এলার্ট দেখান",
                                "Full-Screen Wake Alert When Screen Is Off"
                            ),
                            subtitle = AppStrings.tr(
                                lang,
                                "ফোন লক বা স্ক্রিন অফ থাকলে ওয়াক্তের কার্ড দেখিয়ে স্ক্রিন জাগাবে; স্ক্রিন চালু থাকলে উপরে সাধারণ ব্যানার দেখাবে",
                                "Wakes lock screen gently when off; shows clean top banner when screen is already on"
                            ),
                            checked = alertsSettings.wakeScreenWhenOff,
                            onCheckedChange = onSetWakeScreenWhenOff,
                            testTag = "switch_wake_screen_off"
                        )

                        HorizontalDivider()

                        BehaviorSwitchRow(
                            title = AppStrings.tr(
                                lang,
                                "এলার্ম অডিও স্ট্রিম ব্যবহার করুন (মিউট ও কম ভলিউম বাইপাস)",
                                "Use Alarm Audio Stream (Bypass Mute & Low Media)"
                            ),
                            subtitle = AppStrings.tr(
                                lang,
                                "ফোন সাইলেন্ট/ভাইব্রেট বা মিডিয়া ভলিউম ০% থাকলেও ফোনের এলার্ম ভলিউমে ওয়াক্ত ও মাকরূহ এলার্ট বাজবে",
                                "Plays alert chime, custom Adhan & voice via Android's Alarm volume even when phone is muted or media/ring volume is down"
                            ),
                            checked = alertsSettings.useAlarmAudioStream,
                            onCheckedChange = onSetUseAlarmAudioStream,
                            testTag = "switch_use_alarm_audio_stream"
                        )

                        if (alertsSettings.useAlarmAudioStream && alarmStreamVolume == 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = AppStrings.tr(
                                                lang,
                                                "আপনার ফোনের সিস্টেম এলার্ম ভলিউম বর্তমানে ০%! শব্দ শুনতে এলার্ম ভলিউম বাড়ান।",
                                                "Your phone's system Alarm volume is currently 0%. Turn up Alarm volume so alerts are audible."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            AppStrings.tr(
                                                lang,
                                                "সাউন্ড ও এলার্ম ভলিউম সেটিংস খুলুন",
                                                "Open Sound & Alarm Volume Settings"
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        BehaviorSwitchRow(
                            title = AppStrings.tr(
                                lang,
                                "ফোন সাইলেন্ট/ভাইব্রেট মোডে থাকলে শব্দ বন্ধ রাখুন",
                                "Respect Phone Silent / Vibrate Mode"
                            ),
                            subtitle = if (alertsSettings.useAlarmAudioStream) {
                                AppStrings.tr(
                                    lang,
                                    "এলার্ম অডিও স্ট্রিম চালু থাকায় সাইলেন্ট/ভাইব্রেট মোড বাইপাস হবে",
                                    "Overridden while Alarm Audio Stream is enabled so alerts still play when muted"
                                )
                            } else {
                                AppStrings.tr(
                                    lang,
                                    "মসজিদে বা মিটিংয়ে ফোন সাইলেন্ট থাকলে অডিও বাজবে না (শুধু কার্ড/ভাইব্রেশন দেখাবে)",
                                    "Automatically mutes audio when your phone ringer is set to Silent or Vibrate"
                                )
                            },
                            checked = alertsSettings.respectSilentMode && !alertsSettings.useAlarmAudioStream,
                            enabled = !alertsSettings.useAlarmAudioStream,
                            onCheckedChange = onSetRespectSilentMode,
                            testTag = "switch_respect_silent_mode"
                        )

                        HorizontalDivider()

                        BehaviorSwitchRow(
                            title = AppStrings.tr(
                                lang,
                                "মৃদু ভাইব্রেশন",
                                "Gentle Vibration Pulse"
                            ),
                            subtitle = AppStrings.tr(
                                lang,
                                "এলার্টের সময় সংক্ষিপ্ত ২-পালস ভাইব্রেশন দিবে",
                                "Short two-pulse haptic alert when waqt enters"
                            ),
                            checked = alertsSettings.vibrateOnAlert,
                            onCheckedChange = onSetVibrateOnAlert,
                            testTag = "switch_vibrate_alert"
                        )
                    }
                }
            }

            // Per-Waqt Schedule & Pre-Alert Offset Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "ওয়াক্তভিত্তিক এলার্ট ও অগ্রিম সময়",
                                "Per-Waqt Schedule & Pre-Alert Timing"
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        PrayerAlertTarget.entries.forEachIndexed { index, target ->
                            if (index > 0) {
                                HorizontalDivider()
                            }
                            val enabled = alertsSettings.isEnabled(target)
                            val autoSahriActiveNote = target == PrayerAlertTarget.SAHRI &&
                                !enabled &&
                                alertsSettings.autoEnableSahriInRamadan
                            val currentOffset = alertsSettings.offsetMinutes(target)
                            val availableOffsets = when (target) {
                                PrayerAlertTarget.FAJR -> listOf(0, -5, -10, -15, -30, FAJR_OFFSET_15M_BEFORE_END)
                                PrayerAlertTarget.FAJR_END -> listOf(-15, -10, -20, -30)
                                PrayerAlertTarget.SUNRISE_MAKRUH,
                                PrayerAlertTarget.ZAWAL_MAKRUH,
                                PrayerAlertTarget.ASR_MAKRUH -> listOf(0, -5, -10, -15)
                                PrayerAlertTarget.ISHA_MAKRUH -> listOf(0, -10, -15, -30)
                                PrayerAlertTarget.SAHRI -> listOf(-30, -20, -15, -10, -5)
                                PrayerAlertTarget.SUNRISE -> listOf(0, 16, 20)
                                else -> listOf(0, -5, -10, -15, -30)
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${target.title(lang)}  •  ${target.arabicTitle}",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (target.isMakruhTarget) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                        Text(
                                            text = if (autoSahriActiveNote) {
                                                AppStrings.tr(
                                                    lang,
                                                    "রমজানে স্বয়ংক্রিয়ভাবে চালু হবে (${formatOffsetDescription(target, currentOffset, lang, useBnDigits)})",
                                                    "Auto-enabled in Ramadan (${formatOffsetDescription(target, currentOffset, lang, useBnDigits)})"
                                                )
                                            } else {
                                                formatOffsetDescription(target, currentOffset, lang, useBnDigits)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (enabled || autoSahriActiveNote) {
                                                if (target.isMakruhTarget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    AdaptiveSwitch(
                                        checked = enabled,
                                        onCheckedChange = { checked ->
                                            if (checked && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            onSetTargetEnabled(target, checked)
                                        },
                                        modifier = Modifier.testTag("switch_alert_${target.id.lowercase()}")
                                    )
                                }

                                if (enabled || autoSahriActiveNote) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        availableOffsets.forEach { mins ->
                                            FilterChip(
                                                selected = currentOffset == mins,
                                                onClick = { onSetTargetOffset(target, mins) },
                                                label = {
                                                    Text(
                                                        text = formatOffsetChipLabel(target, mins, lang, useBnDigits),
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BehaviorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AdaptiveSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatOffsetChipLabel(
    target: PrayerAlertTarget,
    mins: Int,
    lang: AppLanguage,
    useBnDigits: Boolean
): String {
    val raw = when {
        target == PrayerAlertTarget.FAJR && mins == FAJR_OFFSET_15M_BEFORE_END ->
            AppStrings.tr(lang, "শেষের ১৫ মি. আগে", "15m before End")
        target == PrayerAlertTarget.FAJR_END ->
            AppStrings.tr(lang, "শেষের ${abs(mins)} মি. আগে", "${abs(mins)}m before End")
        target.isMakruhTarget && mins == 0 ->
            AppStrings.tr(lang, "মাকরূহ শুরুতে", "At Makruh Start")
        target.isMakruhTarget && mins < 0 ->
            AppStrings.tr(lang, "${abs(mins)} মি. আগে", "${abs(mins)}m before")
        mins == 0 && target == PrayerAlertTarget.SUNRISE ->
            AppStrings.tr(lang, "সূর্যোদয়ে", "At Sunrise")
        mins == 0 ->
            AppStrings.tr(lang, "ঠিক ওয়াক্তে", "Exact Waqt")
        mins > 0 && target == PrayerAlertTarget.SUNRISE ->
            AppStrings.tr(lang, "+$mins মি. (ইশরাক)", "+${mins}m (Ishraq)")
        mins < 0 ->
            AppStrings.tr(lang, "${abs(mins)} মি. আগে", "${abs(mins)}m before")
        else ->
            AppStrings.tr(lang, "+$mins মি.", "+${mins}m")
    }
    return AppStrings.digits(raw, useBnDigits)
}

private fun formatOffsetDescription(
    target: PrayerAlertTarget,
    mins: Int,
    lang: AppLanguage,
    useBnDigits: Boolean
): String {
    val raw = when {
        target == PrayerAlertTarget.FAJR && mins == FAJR_OFFSET_15M_BEFORE_END ->
            AppStrings.tr(
                lang,
                "ফজরের ওয়াক্ত শেষ হওয়ার ১৫ মিনিট আগে এলার্ট দিবে",
                "Alerts 15 minutes before Fajr waqt ends"
            )
        target == PrayerAlertTarget.FAJR_END ->
            AppStrings.tr(
                lang,
                "ফজরের ওয়াক্ত শেষ হওয়ার ${abs(mins)} মিনিট আগে ঐচ্ছিক সতর্কতা দিবে",
                "Optional reminder ${abs(mins)} min before Fajr waqt ends"
            )
        target == PrayerAlertTarget.SUNRISE_MAKRUH && mins == 0 ->
            AppStrings.tr(
                lang,
                "সূর্যোদয়ের নিষিদ্ধ (মাকরূহ) সময় শুরু হলেই সতর্ক করবে",
                "Alerts right when Sunrise forbidden (Makruh) window starts"
            )
        target == PrayerAlertTarget.SUNRISE_MAKRUH && mins < 0 ->
            AppStrings.tr(
                lang,
                "সূর্যোদয়ের নিষিদ্ধ সময় শুরু হওয়ার ${abs(mins)} মিনিট আগে সতর্ক করবে",
                "Warns ${abs(mins)} min before Sunrise forbidden window starts"
            )
        target == PrayerAlertTarget.ZAWAL_MAKRUH && mins == 0 ->
            AppStrings.tr(
                lang,
                "দ্বিপ্রহর যাওয়ালের নিষিদ্ধ (মাকরূহ) সময় শুরু হলেই সতর্ক করবে",
                "Alerts right when Midday Zawal forbidden window starts"
            )
        target == PrayerAlertTarget.ZAWAL_MAKRUH && mins < 0 ->
            AppStrings.tr(
                lang,
                "দ্বিপ্রহর যাওয়ালের নিষিদ্ধ সময় শুরু হওয়ার ${abs(mins)} মিনিট আগে সতর্ক করবে",
                "Warns ${abs(mins)} min before Midday Zawal forbidden window starts"
            )
        target == PrayerAlertTarget.ASR_MAKRUH && mins == 0 ->
            AppStrings.tr(
                lang,
                "আসরের মাকরূহ ওয়াক্ত (সূর্যাস্তের পূর্ববর্তী সময়) শুরু হলেই সতর্ক করবে",
                "Alerts right when Asr Makruh (pre-sunset window) begins"
            )
        target == PrayerAlertTarget.ASR_MAKRUH && mins < 0 ->
            AppStrings.tr(
                lang,
                "আসরের মাকরূহ শুরু হওয়ার ${abs(mins)} মিনিট আগে সতর্ক করবে",
                "Warns ${abs(mins)} min before Asr Makruh begins"
            )
        target == PrayerAlertTarget.ISHA_MAKRUH && mins == 0 ->
            AppStrings.tr(
                lang,
                "ইশার মাকরূহ (ইসলামি মধ্যরাত) শুরু হলেই সতর্ক করবে",
                "Alerts right when Isha Makruh (Islamic Midnight) begins"
            )
        target == PrayerAlertTarget.ISHA_MAKRUH && mins < 0 ->
            AppStrings.tr(
                lang,
                "ইশার মাকরূহ (মধ্যরাত) শুরু হওয়ার ${abs(mins)} মিনিট আগে সতর্ক করবে",
                "Warns ${abs(mins)} min before Isha Makruh (Midnight) begins"
            )
        mins == 0 && target == PrayerAlertTarget.SUNRISE ->
            AppStrings.tr(lang, "সূর্যোদয়ের ঠিক সময়ে এলার্ট দিবে", "Alerts at exact sunrise")
        mins == 0 ->
            AppStrings.tr(lang, "ওয়াক্ত শুরু হওয়ার সাথে সাথে এলার্ট দিবে", "Alerts right when waqt starts")
        mins > 0 && target == PrayerAlertTarget.SUNRISE ->
            AppStrings.tr(lang, "সূর্যোদয়ের $mins মিনিট পর ইশরাকের সময়ে এলার্ট দিবে", "Alerts $mins min after sunrise for Ishraq")
        mins < 0 && target == PrayerAlertTarget.SAHRI ->
            AppStrings.tr(lang, "সাহরীর শেষ সময়ের ${abs(mins)} মিনিট আগে সতর্ক করবে", "Alerts ${abs(mins)} min before Sahri ends")
        mins < 0 ->
            AppStrings.tr(lang, "ওয়াক্ত শুরুর ${abs(mins)} মিনিট আগে রিমাইন্ডার দিবে", "Pre-alert ${abs(mins)} min before waqt starts")
        else ->
            AppStrings.tr(lang, "ওয়াক্ত শুরুর $mins মিনিট পর এলার্ট দিবে", "Alerts $mins min after waqt starts")
    }
    return AppStrings.digits(raw, useBnDigits)
}

private fun readAlarmStreamVolume(context: Context): Int {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 1
    return runCatching { am.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(1)
}

private fun checkNotificationPermission(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val systemEnabled = runCatching {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(true)
    return runtimeGranted && systemEnabled
}

private fun activeAlertChannelId(vibrateOnAlert: Boolean): String =
    if (vibrateOnAlert) {
        PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS
    } else {
        PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS_NO_VIB
    }

private fun isAlertChannelDegraded(context: Context, vibrateOnAlert: Boolean): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        PrayerAlertPlaybackService.ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel = nm?.getNotificationChannel(activeAlertChannelId(vibrateOnAlert))
        // Catch both completely muted (IMPORTANCE_NONE) and demoted channels (< IMPORTANCE_HIGH)
        // where OEMs like HyperOS/OneUI silently suppress heads-up prayer banners.
        if (channel != null && channel.importance < NotificationManager.IMPORTANCE_HIGH) {
            return true
        }
    }
    return false
}

private fun checkBatteryUnrestricted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        runCatching { pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true }.getOrDefault(true)
    } else {
        true
    }
}

private fun isXiaomiHyperOsDevice(): Boolean {
    val maker = Build.MANUFACTURER.orEmpty().lowercase()
    val brand = Build.BRAND.orEmpty().lowercase()
    return maker.contains("xiaomi") || maker.contains("poco") || maker.contains("redmi") ||
        brand.contains("xiaomi") || brand.contains("poco") || brand.contains("redmi")
}

private fun openAppBatteryDetailsSettings(context: Context) {
    if (isXiaomiHyperOsDevice()) {
        val openedMiuiBattery = runCatching {
            val miuiIntent = Intent().apply {
                component = ComponentName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                )
                putExtra("package_name", context.packageName)
                putExtra("package_label", "Pro Muslim")
            }
            context.startActivity(miuiIntent)
            true
        }.getOrDefault(false)
        if (openedMiuiBattery) return
    }
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
}

private fun openXiaomiAutostartSettings(context: Context) {
    val opened = runCatching {
        val intent = Intent().apply {
            component = ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    if (!opened) {
        openAppBatteryDetailsSettings(context)
    }
}

private fun openXiaomiOtherPermissionsSettings(context: Context) {
    val opened = runCatching {
        val intent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            setClassName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
            )
            putExtra("extra_pkgname", context.packageName)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    if (!opened) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openAppNotificationSettings(context: Context, vibrateOnAlert: Boolean) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PrayerAlertPlaybackService.ensureChannel(context)
            val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, activeAlertChannelId(vibrateOnAlert))
            }
            context.startActivity(channelIntent)
        } else {
            val appIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(appIntent)
        }
    }.onFailure {
        runCatching {
            val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            context.startActivity(fallback)
        }
    }
}

private fun checkExactAlarmPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.canScheduleExactAlarms()
    } else {
        true
    }
}

private fun checkFullScreenIntentPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.canUseFullScreenIntent()
    } else {
        true
    }
}
