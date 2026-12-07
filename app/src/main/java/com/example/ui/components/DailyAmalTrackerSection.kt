package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShieldMoon
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ShieldMoon
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.localization.AppStrings
import com.example.domain.model.AmalDayRecord
import com.example.domain.model.AmalDefinition
import com.example.domain.model.AmalStreakSummary
import com.example.domain.model.PrayerName
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveLinearProgressBar
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.adaptiveSheetContainerColor
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.AmalTrackerUiCallbacks

@Composable
fun DailyAmalSummaryHomeCard(
    summary: AmalStreakSummary,
    isPeriodModeActive: Boolean,
    cornerRadiusDp: Int,
    callbacks: AmalTrackerUiCallbacks,
    onOpenFullTracker: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val today = summary.todayRecord
    val recent7 = summary.recent14Days.takeLast(7)

    val isProtected = summary.isStreakProtectedToday || isPeriodModeActive

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_amal_home_card"),
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        tone = if (isProtected) SurfaceTone.TERTIARY_CONTAINER else SurfaceTone.BASE,
        accentBorderColor = if (isProtected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Title + Streak Badge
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
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = AppStrings.tr(lang, "দৈনিক আমল ও স্ট্রিক", "Daily Amal & Streak"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (today != null) {
                        val subText = if (today.isPeriodExcused) {
                            AppStrings.tr(
                                lang,
                                "মাফ / পিরিয়ড মোড • স্ট্রিক সুরক্ষিত (${today.completedApplicableAmalsCount}/${today.applicableAmals.size} জিকির/আমল)",
                                "Period Excused • Streak Protected (${today.completedApplicableAmalsCount}/${today.applicableAmals.size} permissible amals)"
                            )
                        } else {
                            val goalSuffix = if (summary.todayMeetsStreakGoal) {
                                AppStrings.tr(lang, " • স্ট্রিক লক্ষ্য পূরণ ✓", " • Streak Goal Met ✓")
                            } else {
                                AppStrings.tr(
                                    lang,
                                    " • লক্ষ্য: ${summary.minFardForStreak} ফরজ + ${summary.minAmalsForStreak} আমল",
                                    " • Min: ${summary.minFardForStreak} Fard + ${summary.minAmalsForStreak} Amal"
                                )
                            }
                            AppStrings.tr(
                                lang,
                                "আজ: ${today.fardCompletedCount}/5 ফরজ, ${today.completedApplicableAmalsCount}/${today.applicableAmals.size} আমল$goalSuffix",
                                "Today: ${today.fardCompletedCount}/5 Fard, ${today.completedApplicableAmalsCount}/${today.applicableAmals.size} Amal$goalSuffix"
                            )
                        }
                        Text(
                            text = AppStrings.digits(subText, useBnDigits),
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                today.isPeriodExcused -> MaterialTheme.colorScheme.tertiary
                                summary.todayMeetsStreakGoal -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                // Streak Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (summary.isStreakProtectedToday) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else if (summary.currentStreakDays > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        width = 0.8.dp,
                        color = if (summary.isStreakProtectedToday) {
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier.clickable(onClick = onOpenFullTracker)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (summary.isStreakProtectedToday) {
                                Icons.Filled.ShieldMoon
                            } else {
                                Icons.Filled.LocalFireDepartment
                            },
                            contentDescription = null,
                            tint = if (summary.isStreakProtectedToday) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = AppStrings.digits(
                                AppStrings.tr(
                                    lang,
                                    "${summary.currentStreakDays} দিন",
                                    "${summary.currentStreakDays}d"
                                ),
                                useBnDigits
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (summary.isStreakProtectedToday) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            }

            // Progress bar
            if (today != null) {
                AdaptiveLinearProgressBar(
                    progress = today.progressFraction,
                    color = if (today.isPeriodExcused) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // 7-day compact streak history dots
            if (recent7.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    recent7.forEach { day ->
                        DayMiniBadge(
                            day = day,
                            minFardForStreak = summary.minFardForStreak,
                            minAmalsForStreak = summary.minAmalsForStreak,
                            onClick = onOpenFullTracker
                        )
                    }
                }
            }

            // Quick inline checklist chips for today's Amals
            if (today != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    today.applicableAmals.forEach { amal ->
                        val isDone = amal.id in today.completedAmalIds
                        FilterChip(
                            selected = isDone,
                            onClick = {
                                callbacks.onToggleAmalForDate(today.dateIso, amal.id, isDone)
                            },
                            leadingIcon = if (isDone) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = amal.title(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("quick_amal_${amal.id.lowercase()}")
                        )
                    }
                }
            }

            // Footer: Period status + Open Full Tracker CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenFullTracker,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("amal_period_mode_shortcut")
                ) {
                    Icon(
                        imageVector = if (isPeriodModeActive || summary.isStreakProtectedToday) {
                            Icons.Filled.ShieldMoon
                        } else {
                            Icons.Outlined.ShieldMoon
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isPeriodModeActive || summary.isStreakProtectedToday) {
                            AppStrings.tr(lang, "পিরিয়ড মোড চালু", "Period Mode On")
                        } else {
                            AppStrings.tr(lang, "পিরিয়ড / মাফ দিন", "Period / Excuse")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                TextButton(
                    onClick = onOpenFullTracker,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("open_full_amal_tracker_button")
                ) {
                    Text(
                        text = AppStrings.tr(lang, "বিস্তারিত ট্র্যাকার", "Full Tracker"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayMiniBadge(
    day: AmalDayRecord,
    minFardForStreak: Int,
    minAmalsForStreak: Int,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val goalMet = day.meetsStreakGoal(minFardForStreak, minAmalsForStreak)

    val circleBg = when {
        day.isPeriodExcused -> MaterialTheme.colorScheme.tertiaryContainer
        goalMet -> MaterialTheme.colorScheme.primary
        day.fardCompletedCount > 0 || day.completedApplicableAmalsCount > 0 ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    val borderColor = when {
        day.isToday -> MaterialTheme.colorScheme.primary
        day.isPeriodExcused -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Text(
            text = day.weekdayShort(lang),
            style = MaterialTheme.typography.labelSmall,
            color = if (day.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal
        )
        Surface(
            shape = CircleShape,
            color = circleBg,
            border = BorderStroke(if (day.isToday) 1.6.dp else 0.8.dp, borderColor),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    day.isPeriodExcused -> Icon(
                        imageVector = Icons.Filled.ShieldMoon,
                        contentDescription = AppStrings.tr(lang, "মাফ / পিরিয়ড দিন", "Excused Period Day"),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    goalMet -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = AppStrings.tr(lang, "স্ট্রিক লক্ষ্য সম্পন্ন", "Streak Goal Completed"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    else -> Text(
                        text = AppStrings.digits(day.dayOfMonth.toString(), useBnDigits),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyAmalTrackerBottomSheet(
    summary: AmalStreakSummary,
    isPeriodModeActive: Boolean,
    callbacks: AmalTrackerUiCallbacks,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        DailyAmalTrackerContent(
            summary = summary,
            isPeriodModeActive = isPeriodModeActive,
            callbacks = callbacks,
            showHeader = true,
            onClose = onDismiss,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_amal_tracker_sheet")
        )
    }
}

@Composable
fun DailyAmalTrackerContent(
    summary: AmalStreakSummary,
    isPeriodModeActive: Boolean,
    callbacks: AmalTrackerUiCallbacks,
    showHeader: Boolean = false,
    onClose: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(top = 2.dp, bottom = 128.dp),
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    val defaultDateIso = summary.todayRecord?.dateIso ?: summary.recent14Days.lastOrNull()?.dateIso.orEmpty()
    var selectedDateIso by rememberSaveable(defaultDateIso) { mutableStateOf(defaultDateIso) }
    var editingAmal by remember { mutableStateOf<AmalDefinition?>(null) }
    var showAddAmalDialog by remember { mutableStateOf(false) }

    val selectedDay = summary.recent14Days.firstOrNull { it.dateIso == selectedDateIso }
        ?: summary.todayRecord
        ?: summary.recent14Days.lastOrNull()

    if (showAddAmalDialog || editingAmal != null) {
        AmalEditorDialog(
            initialItem = editingAmal,
            canDelete = summary.amalsCatalog.size > 1,
            onSave = { item ->
                callbacks.onUpsertAmal(item)
                showAddAmalDialog = false
                editingAmal = null
            },
            onDelete = editingAmal?.let { target ->
                {
                    callbacks.onDeleteAmal(target.id)
                    editingAmal = null
                }
            },
            onDismiss = {
                showAddAmalDialog = false
                editingAmal = null
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_amal_tracker_content"),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Optional Header (shown in modal sheet; Adhkar tab provides its own screen title)
        if (showHeader) {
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
                                imageVector = Icons.Outlined.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = AppStrings.tr(lang, "দৈনিক আমল ও নামাজ ট্র্যাকার", "Daily Amal & Salah Tracker"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (onClose != null) {
                            AdaptiveSheetCloseButton(onClick = onClose)
                        }
                    }
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "প্রতিদিনের ৫ ওয়াক্ত নামাজ, মাসনূন জিকির ও নেক আমল ট্র্যাক করুন। নারীদের পিরিয়ডের দিনগুলোতে স্ট্রিক স্বয়ংক্রিয়ভাবে সুরক্ষিত থাকে।",
                            "Track 5 daily prayers, Sunnah adhkar, and good deeds. Women's excused period days seamlessly protect your streak."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

            // 2. Hero Streak & Best Streak Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AmalStatCard(
                        icon = if (summary.isStreakProtectedToday) Icons.Filled.ShieldMoon else Icons.Filled.LocalFireDepartment,
                        value = AppStrings.digits(
                            AppStrings.tr(lang, "${summary.currentStreakDays} দিন", "${summary.currentStreakDays}d"),
                            useBnDigits
                        ),
                        label = if (summary.isStreakProtectedToday) {
                            AppStrings.tr(lang, "স্ট্রিক (সুরক্ষিত)", "Streak (Protected)")
                        } else {
                            AppStrings.tr(lang, "বর্তমান স্ট্রিক", "Current Streak")
                        },
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                    AmalStatCard(
                        icon = Icons.Outlined.EmojiEvents,
                        value = AppStrings.digits(
                            AppStrings.tr(lang, "${summary.bestStreakDays} দিন", "${summary.bestStreakDays}d"),
                            useBnDigits
                        ),
                        label = AppStrings.tr(lang, "সর্বোচ্চ স্ট্রিক", "Best Streak"),
                        highlighted = false,
                        modifier = Modifier.weight(1f)
                    )
                    AmalStatCard(
                        icon = Icons.Outlined.ShieldMoon,
                        value = AppStrings.digits(
                            AppStrings.tr(lang, "${summary.protectedExcusedDaysInStreak} দিন", "${summary.protectedExcusedDaysInStreak}d"),
                            useBnDigits
                        ),
                        label = AppStrings.tr(lang, "মাফ / পিরিয়ড", "Excused Days"),
                        highlighted = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2b. Configurable Bare Minimum to Keep Streak Card
            item {
                StreakBareMinimumGoalCard(
                    summary = summary,
                    onUpdateGoal = callbacks.onUpdateStreakMinimumGoal
                )
            }

            // 3. Women's Period / Excused Days Protection Card
            item {
                val periodHighlighted = isPeriodModeActive || (selectedDay?.isPeriodExcused == true)
                AdaptiveDesignSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    tone = if (periodHighlighted) SurfaceTone.TERTIARY_CONTAINER else SurfaceTone.ELEVATED,
                    accentBorderColor = if (periodHighlighted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShieldMoon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "নারীদের পিরিয়ড / ওজর (মাফ) মোড",
                                            "Women's Period / Excused Mode"
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "চালু থাকলে প্রতিদিন স্বয়ংক্রিয়ভাবে মাফ হিসেবে গণ্য হয়ে নামাজের স্ট্রিক অটুট থাকবে",
                                            "Auto-marks each day excused while active so your Salah streak never breaks"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AdaptiveSwitch(
                                checked = isPeriodModeActive,
                                onCheckedChange = callbacks.onSetPeriodModeActive,
                                modifier = Modifier.testTag("switch_period_mode_active")
                            )
                        }

                        if (selectedDay != null) {
                            OutlinedButton(
                                onClick = {
                                    callbacks.onToggleExcuseDayForDate(
                                        selectedDay.dateIso,
                                        !selectedDay.isPeriodExcused
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_selected_day_excused_button")
                            ) {
                                Icon(
                                    imageVector = if (selectedDay.isPeriodExcused) {
                                        Icons.Filled.ShieldMoon
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppStrings.digits(
                                        if (selectedDay.isPeriodExcused) {
                                            AppStrings.tr(
                                                lang,
                                                "${selectedDay.dayOfMonth} তারিখ থেকে পিরিয়ড/মাফ চিহ্ন সরান",
                                                "Unmark Excused / Period for Day ${selectedDay.dayOfMonth}"
                                            )
                                        } else {
                                            AppStrings.tr(
                                                lang,
                                                "শুধু ${selectedDay.dayOfMonth} তারিখ পিরিয়ড/মাফ হিসেবে চিহ্নিত করুন",
                                                "Mark Day ${selectedDay.dayOfMonth} as Period / Excused"
                                            )
                                        },
                                        useBnDigits
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }

                        if (summary.excusedRamadanDaysCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = AppStrings.digits(
                                        AppStrings.tr(
                                            lang,
                                            "রমজানের মাফকৃত রোজা (পরে কাযা আদায়যোগ্য): ${summary.excusedRamadanDaysCount} দিন",
                                            "Excused Ramadan fasts logged (for later Qaza): ${summary.excusedRamadanDaysCount} days"
                                        ),
                                        useBnDigits
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. 14-Day Interactive History Strip
            if (summary.recent14Days.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = AppStrings.digits(
                                AppStrings.tr(lang, "গত ১৪ দিনের ইতিহাস (যেকোনো দিন ট্যাপ করুন)", "Last 14 Days History (Tap Any Day)"),
                                useBnDigits
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.recent14Days.forEach { day ->
                                val isSelected = day.dateIso == selectedDay?.dateIso
                                val dayGoalMet = day.meetsStreakGoal(
                                    summary.minFardForStreak,
                                    summary.minAmalsForStreak
                                )
                                val chipBg = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    day.isPeriodExcused -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                    dayGoalMet -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                }
                                Surface(
                                    onClick = { selectedDateIso = day.dateIso },
                                    shape = RoundedCornerShape(14.dp),
                                    color = chipBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 0.8.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else if (day.isPeriodExcused) {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier.testTag("amal_day_chip_${day.dateIso}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = day.weekdayShort(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = AppStrings.digits(day.dayOfMonth.toString(), useBnDigits),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        when {
                                            day.isPeriodExcused -> Icon(
                                                imageVector = Icons.Filled.ShieldMoon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            dayGoalMet -> Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            else -> Text(
                                                text = AppStrings.digits("${day.fardCompletedCount}/5", useBnDigits),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. 5 Fard Salah Section for Selected Day (Synced Live with Home Salat Tracker)
            if (selectedDay != null) {
                item {
                    AdaptiveDesignSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        tone = SurfaceTone.BASE
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = AppStrings.tr(lang, "৫ ওয়াক্ত ফরজ নামাজ", "5 Obligatory Prayers (Fard)"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val dateBadge = if (selectedDay.isToday) {
                                        AppStrings.tr(lang, "আজ (${selectedDay.dateIso}) • হোমের সাথে সিঙ্কড", "Today (${selectedDay.dateIso}) • Synced with Home")
                                    } else {
                                        AppStrings.tr(lang, "তারিখ: ${selectedDay.dateIso}", "Viewing: ${selectedDay.dateIso}")
                                    }
                                    Text(
                                        text = AppStrings.digits(dateBadge, useBnDigits),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!selectedDay.isToday && defaultDateIso.isNotBlank()) {
                                        Surface(
                                            onClick = { selectedDateIso = defaultDateIso },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.testTag("amal_jump_today_button")
                                        ) {
                                            Text(
                                                text = AppStrings.tr(lang, "আজ", "Today"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (selectedDay.isPeriodExcused) {
                                            AppStrings.tr(lang, "মাফ • সুরক্ষিত", "Excused • Protected")
                                        } else {
                                            AppStrings.digits("${selectedDay.fardCompletedCount}/5", useBnDigits)
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedDay.isPeriodExcused) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }

                            if (selectedDay.isPeriodExcused) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ShieldMoon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = AppStrings.tr(
                                                lang,
                                                "এই দিনটি পিরিয়ড/ওজর হিসেবে চিহ্নিত — আল্লাহর পক্ষ থেকে নামাজ মাফ এবং আপনার স্ট্রিক অটুট আছে। নিচের মাসনূন জিকির ও আমলগুলো আদায় করতে পারেন।",
                                                "This day is marked as Period / Excused — Salah is excused by Allah's mercy and your streak remains protected. You may continue the permissible remembrance amals below."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PrayerName.obligatoryList.forEach { prayer ->
                                        val isDone = prayer.id in selectedDay.completedPrayerIds
                                        FilterChip(
                                            selected = isDone,
                                            onClick = {
                                                callbacks.onTogglePrayerForDate(selectedDay.dateIso, prayer, isDone)
                                            },
                                            leadingIcon = if (isDone) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text(prayer.title(lang), fontWeight = FontWeight.SemiBold) },
                                            modifier = Modifier.testTag("amal_fard_${prayer.id.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Daily Sunnah, Adhkar & Good Deeds Checklist (Custom Add & Edit supported)
                item {
                    val catalog = summary.amalsCatalog.ifEmpty { AmalDefinition.defaultList }
                    val isCustomized = catalog != AmalDefinition.defaultList
                    val canAddMore = catalog.size < AmalDefinition.MAX_CUSTOM_AMALS

                    AdaptiveDesignSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        tone = SurfaceTone.BASE
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "দৈনিক জিকির, তিলাওয়াত ও নেক আমল",
                                        "Daily Adhkar, Qur'an & Good Deeds"
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCustomized) {
                                        IconButton(
                                            onClick = callbacks.onResetAmals,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("amal_reset_defaults_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RestartAlt,
                                                contentDescription = AppStrings.tr(lang, "ডিফল্ট আমল রিসেট", "Reset default amals"),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { showAddAmalDialog = true },
                                        enabled = canAddMore,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("amal_add_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = AppStrings.tr(lang, "যোগ", "Add"),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            catalog.forEachIndexed { index, amal ->
                                if (index > 0) HorizontalDivider()
                                val isExcusedItem = selectedDay.isPeriodExcused && amal.excusedDuringPeriod
                                val isDone = amal.id in selectedDay.completedAmalIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isExcusedItem) {
                                            callbacks.onToggleAmalForDate(selectedDay.dateIso, amal.id, isDone)
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = amal.title(lang),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isExcusedItem) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        val noteText = if (isExcusedItem) {
                                            AppStrings.tr(lang, "পিরিয়ড দিনে মাফ", "Excused during Period")
                                        } else {
                                            amal.subtitle(lang)
                                        }
                                        if (noteText.isNotBlank()) {
                                            Text(
                                                text = noteText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isExcusedItem) {
                                                    MaterialTheme.colorScheme.tertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = { editingAmal = amal },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("amal_edit_${amal.id.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = AppStrings.tr(
                                                    lang,
                                                    "${amal.title(lang)} সম্পাদনা",
                                                    "Edit ${amal.title(lang)}"
                                                ),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        if (isExcusedItem) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = AppStrings.tr(lang, "মাফ", "Excused"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    callbacks.onToggleAmalForDate(selectedDay.dateIso, amal.id, isDone)
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("amal_item_${amal.id.lowercase()}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isDone) {
                                                        Icons.Filled.CheckCircle
                                                    } else {
                                                        Icons.Outlined.CheckCircleOutline
                                                    },
                                                    contentDescription = amal.title(lang),
                                                    tint = if (isDone) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(24.dp)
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
private fun AmalStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    AdaptiveDesignSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tone = if (highlighted) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.ELEVATED,
        accentBorderColor = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StreakBareMinimumGoalCard(
    summary: AmalStreakSummary,
    onUpdateGoal: (minFard: Int, minAmals: Int) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val cs = MaterialTheme.colorScheme
    val today = summary.todayRecord

    val minFard = summary.minFardForStreak
    val minAmals = summary.minAmalsForStreak
    val todayFard = today?.fardCompletedCount ?: 0
    val todayAmals = today?.completedApplicableAmalsCount ?: 0
    val remFard = (minFard - todayFard).coerceAtLeast(0)
    val remAmals = (minAmals - todayAmals).coerceAtLeast(0)

    val statusText = when {
        today?.isPeriodExcused == true -> AppStrings.tr(lang, "সুরক্ষিত (মাফ)", "Protected")
        summary.todayMeetsStreakGoal -> AppStrings.tr(lang, "আজকের লক্ষ্য পূরণ ✓", "Goal Met ✓")
        else -> {
            val parts = buildList {
                if (remFard > 0) add(AppStrings.tr(lang, "$remFard ফরজ", "$remFard Fard"))
                if (remAmals > 0) add(AppStrings.tr(lang, "$remAmals আমল", "$remAmals Amal"))
            }
            AppStrings.tr(lang, "বাকি: ", "Need: ") + parts.joinToString(" + ")
        }
    }

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("streak_bare_minimum_goal_card"),
        shape = RoundedCornerShape(24.dp),
        tone = SurfaceTone.ELEVATED
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "স্ট্রিক ধরে রাখার ন্যূনতম লক্ষ্য",
                                "Bare Minimum to Keep Streak"
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "প্রতিদিন ন্যূনতম কতটি ফরজ ও আমল করলে স্ট্রিক বজায় থাকবে তা সেট করুন",
                                "Choose the minimum daily Fard Salah & Amals required to maintain your streak"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (summary.todayMeetsStreakGoal || today?.isPeriodExcused == true) {
                        cs.primaryContainer
                    } else {
                        cs.secondaryContainer
                    }
                ) {
                    Text(
                        text = AppStrings.digits(statusText, useBnDigits),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.todayMeetsStreakGoal || today?.isPeriodExcused == true) {
                            cs.onPrimaryContainer
                        } else {
                            cs.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider()

            // Min Fard Salah Stepper (0..5)
            StreakGoalStepperRow(
                title = AppStrings.tr(lang, "ন্যূনতম ফরজ নামাজ (০–৫)", "Minimum Fard Salah (0–5)"),
                valueText = AppStrings.digits("$minFard / 5", useBnDigits),
                canDecrement = minFard > 0 && (minFard - 1 + minAmals) >= 1,
                canIncrement = minFard < 5,
                onDecrement = { onUpdateGoal((minFard - 1).coerceAtLeast(0), minAmals) },
                onIncrement = { onUpdateGoal((minFard + 1).coerceAtMost(5), minAmals) },
                testTagPrefix = "streak_min_fard"
            )

            // Min Daily Amals Stepper (0..catalog.size)
            val maxAmals = summary.amalsCatalog.size.coerceAtLeast(1)
            val safeMinAmals = minAmals.coerceIn(0, maxAmals)
            StreakGoalStepperRow(
                title = AppStrings.digits(
                    AppStrings.tr(lang, "ন্যূনতম দৈনিক আমল (০–$maxAmals)", "Minimum Daily Amals (0–$maxAmals)"),
                    useBnDigits
                ),
                valueText = AppStrings.digits("$safeMinAmals / $maxAmals", useBnDigits),
                canDecrement = safeMinAmals > 0 && (minFard + safeMinAmals - 1) >= 1,
                canIncrement = safeMinAmals < maxAmals,
                onDecrement = { onUpdateGoal(minFard, (safeMinAmals - 1).coerceAtLeast(0)) },
                onIncrement = { onUpdateGoal(minFard, (safeMinAmals + 1).coerceAtMost(maxAmals)) },
                testTagPrefix = "streak_min_amals"
            )
        }
    }
}

@Composable
private fun StreakGoalStepperRow(
    title: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = AppStrings.tr(lang, "কমান", "Decrease"),
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                color = MaterialTheme.colorScheme.primary
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = AppStrings.tr(lang, "বাড়ান", "Increase"),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
