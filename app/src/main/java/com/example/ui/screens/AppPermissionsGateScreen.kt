package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.permissions.AppPermissionsHelper
import com.example.data.permissions.AppPermissionsHelper.findActivityOrNull
import com.example.data.permissions.AppPermissionsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveGroupedCard
import com.example.ui.theme.AtmosphereBackdrop
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.PrayerAtmosphere
import com.example.ui.theme.SectionAccentHeader
import com.example.ui.theme.SurfaceTone

/**
 * Unskippable startup permission gate.
 * Blocks entry into Pro Muslim until every required system permission is granted and explicitly
 * confirmed by the user. Intercepts system back presses so users cannot bypass confirmation.
 */
@Composable
fun AppPermissionsGateScreen(
    snapshot: AppPermissionsSnapshot,
    onRefreshSnapshot: () -> Unit,
    onToggleLanguage: () -> Unit,
    onConfirmAndEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context.findActivityOrNull()
    val lifecycleOwner = LocalLifecycleOwner.current
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    var requestedLocationBefore by rememberSaveable { mutableStateOf(false) }
    var requestedNotifBefore by rememberSaveable { mutableStateOf(false) }
    var statusNotice by rememberSaveable { mutableStateOf<String?>(null) }

    // Prevent bypassing the gate via hardware/gesture back press
    BackHandler(enabled = true) {
        activity?.finish()
    }

    // Re-check all system permissions automatically whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        requestedLocationBefore = true
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onRefreshSnapshot()
        if (!granted) {
            statusNotice = AppStrings.tr(
                lang,
                "লোকেশন অনুমতি ছাড়া প্রবেশ করা যাবে না। অনুগ্রহ করে Allow দিন অথবা App Settings খুলুন।",
                "Location access is required to continue. Please allow it or enable it in App Settings."
            )
        } else {
            statusNotice = null
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        requestedNotifBefore = true
        onRefreshSnapshot()
        if (!granted) {
            statusNotice = AppStrings.tr(
                lang,
                "নোটিফিকেশন অনুমতি প্রয়োজন। অনুগ্রহ করে Allow দিন অথবা Notification Settings থেকে চালু করুন।",
                "Notification permission is required. Please allow it or enable it in Notification Settings."
            )
        } else {
            statusNotice = null
        }
    }

    fun requestLocation() {
        statusNotice = null
        val fineDeniedForever = AppPermissionsHelper.isPermanentlyDenied(
            activity = activity,
            permission = Manifest.permission.ACCESS_FINE_LOCATION,
            hasRequestedBefore = requestedLocationBefore
        )
        val coarseDeniedForever = AppPermissionsHelper.isPermanentlyDenied(
            activity = activity,
            permission = Manifest.permission.ACCESS_COARSE_LOCATION,
            hasRequestedBefore = requestedLocationBefore
        )
        if (fineDeniedForever && coarseDeniedForever) {
            AppPermissionsHelper.openAppDetailsSettings(context)
        } else {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun requestNotifications() {
        statusNotice = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val runtimeGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val deniedForever = AppPermissionsHelper.isPermanentlyDenied(
                activity = activity,
                permission = Manifest.permission.POST_NOTIFICATIONS,
                hasRequestedBefore = requestedNotifBefore
            )
            if (!runtimeGranted && !deniedForever) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                AppPermissionsHelper.openNotificationSettings(context)
            }
        } else {
            AppPermissionsHelper.openNotificationSettings(context)
        }
    }

    fun requestNextMissingPermission() {
        when {
            !snapshot.hasLocation -> requestLocation()
            !snapshot.hasNotifications -> requestNotifications()
            snapshot.requiresExactAlarmSetting && !snapshot.hasExactAlarms ->
                AppPermissionsHelper.openExactAlarmSettings(context)
            snapshot.requiresFullScreenIntentSetting && !snapshot.hasFullScreenIntent ->
                AppPermissionsHelper.openFullScreenIntentSettings(context)
            snapshot.requiresBatterySetting && !snapshot.hasUnrestrictedBattery ->
                AppPermissionsHelper.openBatteryOptimizationSettings(context)
        }
    }

    val progressFraction by animateFloatAsState(
        targetValue = if (snapshot.requiredItemsCount > 0) {
            snapshot.grantedItemsCount.toFloat() / snapshot.requiredItemsCount.toFloat()
        } else {
            1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "permissionsGateProgress"
    )

    AtmosphereBackdrop(atmosphere = PrayerAtmosphere.ISHA_NIGHT) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("permissions_gate_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top bar with language switcher (zero skip button)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (snapshot.allRequiredGranted) {
                                            Icons.Filled.VerifiedUser
                                        } else {
                                            Icons.Outlined.Security
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = AppStrings.tr(lang, "প্রো মুসলিম", "Pro Muslim"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = AppStrings.tr(lang, "বাধ্যতামূলক অনুমতি সেটআপ", "Required Permissions Setup"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = onToggleLanguage,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("permissions_gate_language_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = AppStrings.tr(lang, "ভাষা পরিবর্তন", "Switch language"),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (lang == AppLanguage.BANGLA) "EN" else "বাংলা",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    // Hero summary & live confirmation meter
                    item {
                        AdaptiveDesignSurface(
                            shape = RoundedCornerShape(24.dp),
                            tone = SurfaceTone.ELEVATED,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (snapshot.allRequiredGranted) {
                                        AppStrings.tr(
                                            lang,
                                            "সব অনুমতি নিশ্চিত হয়েছে — প্রবেশ করতে প্রস্তুত",
                                            "All Permissions Granted — Ready to Enter"
                                        )
                                    } else {
                                        AppStrings.tr(
                                            lang,
                                            "অ্যাপ ব্যবহার শুরু করতে সব অনুমতি নিশ্চিত করুন",
                                            "Confirm All Permissions to Open Pro Muslim"
                                        )
                                    },
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "নির্ভুল জিপিএস নামাজের সময়, কিবলা কম্পাস, সঠিক মিনিটে লক-স্ক্রিন আজান এলার্ট এবং নিরবচ্ছিন্ন ব্যাকগ্রাউন্ড কুরআন তেলাওয়াতের জন্য নিচের প্রতিটি অনুমতি নিশ্চিত করা আবশ্যক।",
                                        "Accurate GPS prayer times, Qibla compass, exact-minute lock-screen Adhan alerts, and uninterrupted Qur'an audio require confirming every permission below before entering."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = AppStrings.digits(
                                            AppStrings.tr(
                                                lang,
                                                "নিশ্চিত হয়েছে: ${snapshot.grantedItemsCount} / ${snapshot.requiredItemsCount}",
                                                "Confirmed: ${snapshot.grantedItemsCount} / ${snapshot.requiredItemsCount}"
                                            ),
                                            useBnDigits
                                        ),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (snapshot.allRequiredGranted) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = if (snapshot.allRequiredGranted) {
                                            AppStrings.tr(lang, "১০০% সম্পন্ন", "100% Complete")
                                        } else {
                                            AppStrings.digits(
                                                AppStrings.tr(
                                                    lang,
                                                    "${snapshot.remainingCount}টি বাকি",
                                                    "${snapshot.remainingCount} remaining"
                                                ),
                                                useBnDigits
                                            )
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (snapshot.allRequiredGranted) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    strokeCap = StrokeCap.Round,
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )

                                if (!statusNotice.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = statusNotice!!,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Checklist section header
                    item {
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "প্রয়োজনীয় সিস্টেম অনুমতিসমূহ", "Required System Permissions")
                        )
                    }

                    // Build ordered list of applicable required permission rows
                    val totalCards = snapshot.requiredItemsCount
                    var cardIdx = 0

                    // 1. Location
                    val locationIndex = cardIdx++
                    item(key = "perm_location") {
                        PermissionRequirementCard(
                            index = locationIndex,
                            count = totalCards,
                            icon = Icons.Outlined.LocationOn,
                            title = AppStrings.tr(lang, "অবস্থান (GPS ও কিবলা)", "Location (GPS & Qibla)"),
                            description = AppStrings.tr(
                                lang,
                                "আপনার বর্তমান এলাকার সঠিক নামাজের ওয়াক্ত ও কিবলার দিক নির্ণয়ের জন্য প্রয়োজন।",
                                "Required to calculate exact solar prayer times and true-north Qibla bearing for your location."
                            ),
                            isGranted = snapshot.hasLocation,
                            actionLabel = AppStrings.tr(lang, "অনুমতি দিন", "Allow"),
                            tag = "perm_action_location",
                            onAction = ::requestLocation
                        )
                    }

                    // 2. Notifications
                    val notifIndex = cardIdx++
                    item(key = "perm_notifications") {
                        PermissionRequirementCard(
                            index = notifIndex,
                            count = totalCards,
                            icon = Icons.Outlined.NotificationsActive,
                            title = AppStrings.tr(lang, "নোটিফিকেশন ও মিডিয়া কন্ট্রোল", "Notifications & Audio Controls"),
                            description = AppStrings.tr(
                                lang,
                                "ওয়াক্তের আজান/এলার্ট ব্যানার এবং ব্যাকগ্রাউন্ড কুরআন প্লেয়ার কন্ট্রোলের জন্য প্রয়োজন।",
                                "Required for Prayer Waqt banners, Adhan alerts, and lock-screen Qur'an playback controls."
                            ),
                            isGranted = snapshot.hasNotifications,
                            actionLabel = AppStrings.tr(lang, "অনুমতি দিন", "Allow"),
                            tag = "perm_action_notifications",
                            onAction = ::requestNotifications
                        )
                    }

                    // 3. Exact Alarms (Android 12+)
                    if (snapshot.requiresExactAlarmSetting) {
                        val exactIndex = cardIdx++
                        item(key = "perm_exact_alarm") {
                            PermissionRequirementCard(
                                index = exactIndex,
                                count = totalCards,
                                icon = Icons.Outlined.Alarm,
                                title = AppStrings.tr(lang, "সঠিক সময়ের এলার্ম (Exact Alarm)", "Exact Prayer Alarms"),
                                description = AppStrings.tr(
                                    lang,
                                    "ফোন লক বা ডিপ ডোজ মোডে থাকলেও ঠিক ওয়াক্তের মিনিটে এলার্ট বাজানোর জন্য প্রয়োজন।",
                                    "Allows exact-minute Doze-piercing Adhan and Waqt reminders even while the phone is locked."
                                ),
                                isGranted = snapshot.hasExactAlarms,
                                actionLabel = AppStrings.tr(lang, "সেটিংস খুলুন", "Enable"),
                                tag = "perm_action_exact_alarm",
                                onAction = { AppPermissionsHelper.openExactAlarmSettings(context) }
                            )
                        }
                    }

                    // 4. Full-Screen Lock-Screen Alerts (Android 14+)
                    if (snapshot.requiresFullScreenIntentSetting) {
                        val fullScreenIndex = cardIdx++
                        item(key = "perm_full_screen") {
                            PermissionRequirementCard(
                                index = fullScreenIndex,
                                count = totalCards,
                                icon = Icons.Outlined.PhonelinkLock,
                                title = AppStrings.tr(lang, "লক-স্ক্রিন ফুল-স্ক্রিন এলার্ট", "Full-Screen Lock-Screen Alerts"),
                                description = AppStrings.tr(
                                    lang,
                                    "স্ক্রিন বন্ধ থাকা অবস্থায় নামাজের ওয়াক্ত হলে লক-স্ক্রিনে এলার্ট কার্ড দেখানোর জন্য প্রয়োজন।",
                                    "Permits waking the lock screen with a gentle prayer alert card when a prayer time arrives."
                                ),
                                isGranted = snapshot.hasFullScreenIntent,
                                actionLabel = AppStrings.tr(lang, "সেটিংস খুলুন", "Enable"),
                                tag = "perm_action_full_screen",
                                onAction = { AppPermissionsHelper.openFullScreenIntentSettings(context) }
                            )
                        }
                    }

                    // 5. Unrestricted Battery (Android 6+)
                    if (snapshot.requiresBatterySetting) {
                        val batteryIndex = cardIdx
                        item(key = "perm_battery") {
                            PermissionRequirementCard(
                                index = batteryIndex,
                                count = totalCards,
                                icon = Icons.Outlined.BatteryChargingFull,
                                title = AppStrings.tr(lang, "আনরেস্ট্রিক্টেড ব্যাটারি (ব্যাকগ্রাউন্ড)", "Unrestricted Background Battery"),
                                description = AppStrings.tr(
                                    lang,
                                    "সিস্টেম যেন ব্যাকগ্রাউন্ডে আজান এলার্ট ও কুরআন তেলাওয়াত বন্ধ না করে, তাই 'No Restrictions / Unrestricted' চালু করুন।",
                                    "Prevents Android from killing background Adhan alerts and Qur'an recitation. Select Unrestricted / No restrictions."
                                ),
                                isGranted = snapshot.hasUnrestrictedBattery,
                                actionLabel = AppStrings.tr(lang, "ব্যাটারি সেটিংস", "Configure"),
                                tag = "perm_action_battery",
                                onAction = { AppPermissionsHelper.openBatteryOptimizationSettings(context) }
                            )
                        }
                    }

                    // Optional OEM helper shortcuts on Xiaomi/HyperOS
                    if (snapshot.isXiaomiHyperOs) {
                        item(key = "perm_hyperos_tips") {
                            AdaptiveDesignSurface(
                                shape = RoundedCornerShape(20.dp),
                                tone = SurfaceTone.ELEVATED,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "Xiaomi / POCO (HyperOS) দ্রুত শর্টকাট",
                                            "Xiaomi / POCO (HyperOS) Quick Shortcuts"
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "লক স্ক্রিনে শতভাগ নিশ্চিত এলার্টের জন্য Autostart ও Show on Lock Screen চালু রাখুন।",
                                            "For 100% reliable lock-screen prayer alerts on HyperOS, also enable Autostart & Show on Lock Screen:"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { AppPermissionsHelper.openXiaomiAutostartSettings(context) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = AppStrings.tr(lang, "অটোস্টার্ট", "Autostart"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { AppPermissionsHelper.openXiaomiOtherPermissionsSettings(context) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = AppStrings.tr(lang, "লক-স্ক্রিন অনুমতি", "Other Perms"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Fallback App Settings link so user can always review all permissions directly
                    item(key = "perm_app_settings_link") {
                        OutlinedButton(
                            onClick = { AppPermissionsHelper.openAppDetailsSettings(context) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("permissions_open_app_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.tr(lang, "অ্যাপ ইনফো / সিস্টেম সেটিংস খুলুন", "Open System App Info Settings"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                // Sticky Bottom Confirmation Dock (Unskippable — disabled until all required permissions are granted)
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!snapshot.allRequiredGranted) {
                            FilledTonalButton(
                                onClick = ::requestNextMissingPermission,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("permissions_grant_next_button")
                            ) {
                                Text(
                                    text = AppStrings.digits(
                                        AppStrings.tr(
                                            lang,
                                            "পরবর্তী অনুমতি দিন (${snapshot.remainingCount}টি বাকি)",
                                            "Grant Next Required Permission (${snapshot.remainingCount} left)"
                                        ),
                                        useBnDigits
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Button(
                            onClick = onConfirmAndEnter,
                            enabled = snapshot.allRequiredGranted,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("permissions_confirm_enter_button")
                        ) {
                            Icon(
                                imageVector = if (snapshot.allRequiredGranted) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Lock
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (snapshot.allRequiredGranted) {
                                    AppStrings.tr(lang, "নিশ্চিত করুন এবং প্রো মুসলিম খুলুন", "Confirm & Enter Pro Muslim")
                                } else {
                                    AppStrings.tr(lang, "প্রবেশ করতে সব অনুমতি নিশ্চিত করুন", "Confirm All Permissions to Continue")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRequirementCard(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    tag: String,
    onAction: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val badgeBg by animateColorAsState(
        targetValue = if (isGranted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        },
        label = "permBadgeBg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (isGranted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        },
        label = "permBadgeFg"
    )

    AdaptiveGroupedCard(index = index, count = count) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Filled.CheckCircle else icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isGranted) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("${tag}_granted")
                ) {
                    Text(
                        text = AppStrings.tr(lang, "অনুমোদিত", "Granted"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(tag)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
