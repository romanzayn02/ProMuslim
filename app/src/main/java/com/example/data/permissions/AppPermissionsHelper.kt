package com.example.data.permissions

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

data class AppPermissionsSnapshot(
    val hasLocation: Boolean,
    val hasNotifications: Boolean,
    val hasExactAlarms: Boolean,
    val hasFullScreenIntent: Boolean,
    val hasUnrestrictedBattery: Boolean,
    val requiresExactAlarmSetting: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    val requiresFullScreenIntentSetting: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
    val requiresBatterySetting: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M,
    val isXiaomiHyperOs: Boolean = AppPermissionsHelper.isXiaomiHyperOsDevice()
) {
    val requiredItemsCount: Int
        get() = 2 +
            (if (requiresExactAlarmSetting) 1 else 0) +
            (if (requiresFullScreenIntentSetting) 1 else 0) +
            (if (requiresBatterySetting) 1 else 0)

    val grantedItemsCount: Int
        get() = (if (hasLocation) 1 else 0) +
            (if (hasNotifications) 1 else 0) +
            (if (requiresExactAlarmSetting && hasExactAlarms) 1 else 0) +
            (if (requiresFullScreenIntentSetting && hasFullScreenIntent) 1 else 0) +
            (if (requiresBatterySetting && hasUnrestrictedBattery) 1 else 0)

    val remainingCount: Int
        get() = (requiredItemsCount - grantedItemsCount).coerceAtLeast(0)

    val allRequiredGranted: Boolean
        get() = hasLocation &&
            hasNotifications &&
            (!requiresExactAlarmSetting || hasExactAlarms) &&
            (!requiresFullScreenIntentSetting || hasFullScreenIntent) &&
            (!requiresBatterySetting || hasUnrestrictedBattery)
}

object AppPermissionsHelper {

    fun snapshot(context: Context): AppPermissionsSnapshot {
        return AppPermissionsSnapshot(
            hasLocation = hasLocationPermission(context),
            hasNotifications = hasNotificationPermission(context),
            hasExactAlarms = hasExactAlarmPermission(context),
            hasFullScreenIntent = hasFullScreenIntentPermission(context),
            hasUnrestrictedBattery = hasUnrestrictedBatteryPermission(context),
            requiresExactAlarmSetting = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            requiresFullScreenIntentSetting = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            requiresBatterySetting = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M,
            isXiaomiHyperOs = isXiaomiHyperOsDevice()
        )
    }

    fun hasLocationPermission(context: Context): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    fun isDeviceLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
    }

    fun hasNotificationPermission(context: Context): Boolean {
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

    fun hasExactAlarmPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            runCatching { am?.canScheduleExactAlarms() ?: true }.getOrDefault(false)
        } else {
            true
        }
    }

    fun hasFullScreenIntentPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            runCatching { nm?.canUseFullScreenIntent() ?: true }.getOrDefault(false)
        } else {
            true
        }
    }

    fun hasUnrestrictedBatteryPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            runCatching { pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true }.getOrDefault(false)
        } else {
            true
        }
    }

    fun isXiaomiHyperOsDevice(): Boolean {
        val maker = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return maker.contains("xiaomi") || maker.contains("poco") || maker.contains("redmi") ||
            brand.contains("xiaomi") || brand.contains("poco") || brand.contains("redmi")
    }

    fun isPermanentlyDenied(
        activity: Activity?,
        permission: String,
        hasRequestedBefore: Boolean
    ): Boolean {
        if (!hasRequestedBefore || activity == null) return false
        val granted = ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
        if (granted) return false
        return !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    fun openAppDetailsSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openLocationSourceSettings(context: Context) {
        val opened = runCatching {
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) openAppDetailsSettings(context)
    }

    fun openNotificationSettings(context: Context) {
        val opened = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!opened) openAppDetailsSettings(context)
    }

    fun openExactAlarmSettings(context: Context) {
        val opened = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (!opened) openAppDetailsSettings(context)
    }

    fun openFullScreenIntentSettings(context: Context) {
        val opened = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (!opened) openAppDetailsSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        if (isXiaomiHyperOsDevice()) {
            val openedMiui = runCatching {
                val miuiIntent = Intent().apply {
                    component = ComponentName(
                        "com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                    )
                    putExtra("package_name", context.packageName)
                    putExtra("package_label", "Pro Muslim")
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(miuiIntent)
                true
            }.getOrDefault(false)
            if (openedMiui) return
        }

        val openedBatteryList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (!openedBatteryList) openAppDetailsSettings(context)
    }

    fun openXiaomiAutostartSettings(context: Context) {
        val opened = runCatching {
            val intent = Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) openBatteryOptimizationSettings(context)
    }

    fun openXiaomiOtherPermissionsSettings(context: Context) {
        val opened = runCatching {
            val intent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
                putExtra("extra_pkgname", context.packageName)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) openAppDetailsSettings(context)
    }

    tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivityOrNull()
        else -> null
    }
}
