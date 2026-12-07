package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.NotificationSuspendPreset
import com.example.domain.model.WidgetBackgroundStyle
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AdaptiveSheetDragHandle
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.adaptiveSheetContainerColor
import com.example.widget.PinWidgetResult
import com.example.widget.PrayerWidgetProvider

/**
 * Tactile 1-tap master notification suspend toggle.
 * - Single tap: immediately suspends or resumes all prayer notifications without erasing individual toggles.
 * - Long-press (or trailing timer icon tap): opens quick timed-pause duration presets.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationSuspendCard(
    settings: UserSettingsSnapshot,
    onToggleSuspend: () -> Unit,
    onSuspendWithPreset: (NotificationSuspendPreset) -> Unit,
    onResumeNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "notification_suspend"
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val haptics = LocalHapticFeedback.current
    val alerts = settings.prayerAlerts
    val nowMs = System.currentTimeMillis()
    val isSuspended = alerts.isEffectivelySuspended(nowMs)
    val isTimed = alerts.isTimedSuspendActive(nowMs)

    var showTimerSheet by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = if (isSuspended) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
        },
        animationSpec = spring(stiffness = 380f),
        label = "suspend_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSuspended) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        },
        animationSpec = spring(stiffness = 380f),
        label = "suspend_card_border"
    )
    val badgeBgColor by animateColorAsState(
        targetValue = if (isSuspended) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = spring(stiffness = 380f),
        label = "suspend_badge_bg"
    )
    val badgeFgColor by animateColorAsState(
        targetValue = if (isSuspended) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = spring(stiffness = 380f),
        label = "suspend_badge_fg"
    )
    val contentColor = if (isSuspended) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    val titleText = when {
        isSuspended && isTimed -> {
            val resumeTime = AppStrings.digits(
                PrayerAlertScheduler.formatResumeClockTime(
                    epochMs = alerts.suspendedUntilEpochMs,
                    settings = settings,
                    nowMillis = nowMs
                ),
                useBnDigits
            )
            AppStrings.tr(lang, "$resumeTime পর্যন্ত স্থগিত", "Suspended until $resumeTime")
        }
        isSuspended -> AppStrings.tr(lang, "সব নোটিফিকেশন স্থগিত", "Notifications Suspended")
        else -> AppStrings.tr(lang, "১-ট্যাপে নোটিফিকেশন স্থগিত", "1-Tap Suspend Notifications")
    }

    val subtitleText = when {
        isSuspended && isTimed -> AppStrings.tr(
            lang,
            "সময় হলে স্বয়ংক্রিয় চালু হবে • ট্যাপে এখনই চালু, ধরে রাখলে সময় বদলান",
            "Auto-resumes on time • Tap to resume now, hold to change timer"
        )
        isSuspended -> AppStrings.tr(
            lang,
            "সব ওয়াক্তের এলার্ট বন্ধ (সেটিংস সুরক্ষিত) • ট্যাপে চালু, ধরে রাখলে টাইমার",
            "All alerts muted (toggles saved) • Tap to resume, hold for timer"
        )
        else -> AppStrings.tr(
            lang,
            "ট্যাপ করলে সব এলার্ট মিউট হবে • ধরে রাখলে নির্দিষ্ট সময়ের জন্য স্থগিত",
            "Tap to mute all alerts • Hold for timed pause (1h, 3h, Fajr)"
        )
    }

    val statusPillLabel = if (isSuspended) {
        AppStrings.tr(lang, "চালু করুন", "Resume")
    } else {
        AppStrings.tr(lang, "স্থগিত", "Suspend")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClickLabel = if (isSuspended) {
                    AppStrings.tr(lang, "নোটিফিকেশন পুনরায় চালু করুন", "Resume notifications")
                } else {
                    AppStrings.tr(lang, "সব নোটিফিকেশন স্থগিত করুন", "Suspend all notifications")
                },
                onLongClickLabel = AppStrings.tr(lang, "সময় নির্ধারণ করে স্থগিত করুন", "Choose timed pause duration"),
                onClick = onToggleSuspend,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    showTimerSheet = true
                }
            )
            .testTag("${testTagPrefix}_toggle_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSuspended) {
                        Icons.Filled.NotificationsOff
                    } else {
                        Icons.Filled.NotificationsActive
                    },
                    contentDescription = null,
                    tint = badgeFgColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBgColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = statusPillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { showTimerSheet = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_timer_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = AppStrings.tr(
                        lang,
                        "নির্দিষ্ট সময়ের জন্য স্থগিত করুন",
                        "Set timed pause duration"
                    ),
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showTimerSheet) {
        TimedSuspendDurationSheet(
            settings = settings,
            isCurrentlySuspended = isSuspended,
            onSelectPreset = { preset ->
                showTimerSheet = false
                onSuspendWithPreset(preset)
            },
            onResumeNow = {
                showTimerSheet = false
                onResumeNotifications()
            },
            onDismiss = { showTimerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimedSuspendDurationSheet(
    settings: UserSettingsSnapshot,
    isCurrentlySuspended: Boolean,
    onSelectPreset: (NotificationSuspendPreset) -> Unit,
    onResumeNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowMs = remember { System.currentTimeMillis() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { AdaptiveSheetDragHandle() },
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp)
                .testTag("timed_suspend_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = AppStrings.tr(lang, "কতক্ষণ নোটিফিকেশন স্থগিত রাখবেন?", "Pause Prayer Notifications"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "সময় শেষ হলে আপনার সব এলার্ট স্বয়ংক্রিয়ভাবে চালু হয়ে যাবে।",
                            "Your individual prayer toggles stay saved and auto-resume when time is up."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isCurrentlySuspended) {
                FilledTonalButton(
                    onClick = onResumeNow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("timed_suspend_resume_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.tr(lang, "এখনই সব নোটিফিকেশন চালু করুন", "Resume Notifications Now"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            NotificationSuspendPreset.entries.forEach { preset ->
                val targetMs = remember(preset, settings, nowMs) {
                    PrayerAlertScheduler.computePresetResumeEpochMillis(preset, settings, nowMs)
                }
                val badgeText = if (targetMs > 0L) {
                    AppStrings.digits(
                        PrayerAlertScheduler.formatResumeClockTime(targetMs, settings, nowMs),
                        useBnDigits
                    )
                } else {
                    AppStrings.tr(lang, "ম্যানুয়াল", "Manual")
                }
                val presetIcon = when (preset) {
                    NotificationSuspendPreset.ONE_HOUR,
                    NotificationSuspendPreset.THREE_HOURS -> Icons.Outlined.Schedule
                    NotificationSuspendPreset.UNTIL_NEXT_FAJR -> Icons.Outlined.WbTwilight
                    NotificationSuspendPreset.UNTIL_TOMORROW_8AM -> Icons.Outlined.Bedtime
                    NotificationSuspendPreset.INDEFINITE -> Icons.Outlined.DoNotDisturbOn
                }

                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timed_suspend_preset_${preset.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = presetIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = preset.title(lang),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = preset.subtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One-tap action in Settings to pin the Next Prayer + 1-Tap Mute widget onto the Android home screen.
 */
@Composable
fun PinPrayerWidgetCard(
    widgetBackgroundStyle: WidgetBackgroundStyle = WidgetBackgroundStyle.SOLID,
    onSelectWidgetStyle: (WidgetBackgroundStyle) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var pinFeedback by remember { mutableStateOf<PinWidgetResult?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = {
                pinFeedback = PrayerWidgetProvider.requestPinWidget(context)
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_pin_prayer_widget_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.AddToHomeScreen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "হোম স্ক্রিনে নামাজ ও মিউট উইজেট যোগ করুন",
                            "Add Next-Prayer & Mute Widget"
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "হোম স্ক্রিনেই পরবর্তী নামাজের সময় এবং ১-ট্যাপে নোটিফিকেশন মিউট বাটন",
                            "See the next prayer time and mute/resume alerts in 1 tap from your home screen"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                    )
                }
            }
        }

        when (pinFeedback) {
            PinWidgetResult.REQUESTED -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "হোম স্ক্রিনে উইজেট যোগ করার পপ-আপ খোলা হয়েছে।",
                            "Widget pin prompt sent — confirm on your launcher to place it."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            PinWidgetResult.UNSUPPORTED_LAUNCHER -> {
                Text(
                    text = AppStrings.tr(
                        lang,
                        "আপনার লঞ্চার থেকে সরাসরি পিন করা যাচ্ছে না — হোম স্ক্রিনে চেপে ধরে Widgets → Pro Muslim যোগ করুন।",
                        "Long-press an empty space on your home screen → Widgets → Pro Muslim to add it."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            null -> Unit
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = AppStrings.tr(lang, "উইজেট ব্যাকগ্রাউন্ড স্টাইল", "Widget Background Style"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            val styles = WidgetBackgroundStyle.entries
            AdaptiveSegmentedControl(
                items = styles.map { it.label(lang) },
                selectedIndex = styles.indexOf(widgetBackgroundStyle).coerceAtLeast(0),
                onSelect = { idx -> onSelectWidgetStyle(styles[idx]) },
                testTagPrefix = "widget_bg_style"
            )
        }
    }
}
