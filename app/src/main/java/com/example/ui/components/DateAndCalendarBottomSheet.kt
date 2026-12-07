package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.RamadanDayScheduleItem
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.adaptiveSheetContainerColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateAndCalendarBottomSheet(
    schedule: DailyPrayerSchedule,
    todayDateIso: String,
    hijriDayOffset: Int,
    ramadanHijriYear: Int,
    ramadanSchedule: List<RamadanDayScheduleItem>,
    onSelectDateIso: (String?) -> Unit,
    onUpdateHijriOffset: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cityTz = remember(schedule.location) { schedule.location.resolveTimeZone() }

    val initialParts = schedule.dateIso.split("-")
    val initYear = initialParts.getOrNull(0)?.toIntOrNull() ?: 2026
    val initMonth0 = (initialParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1

    var displayedYear by rememberSaveable(schedule.dateIso) { mutableIntStateOf(initYear) }
    var displayedMonth0 by rememberSaveable(schedule.dateIso) { mutableIntStateOf(initMonth0) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        val headerBlock: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.tr(lang, "ক্যালেন্ডার ও রমজান", "Calendar & Ramadan"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AdaptiveSheetCloseButton(onClick = onDismiss)
                }

                // 1. All 3 Dates Card (Hijri + Gregorian + Bangla Ponjika + Ramadan Status)
                AllThreeDatesCard(
                    schedule = schedule,
                    hijriDayOffset = hijriDayOffset,
                    onUpdateHijriOffset = onUpdateHijriOffset,
                    onJumpToRamadanTab = { activeTab = 1 }
                )

                // 2. Mode Switcher: Monthly Calendar vs Ramadan 30-Day Timetable
                SecondaryTabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = AppStrings.tr(lang, "ক্যালেন্ডার ও ওয়াক্ত", "Calendar & Times"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        },
                        modifier = Modifier.testTag("calendar_sheet_tab_monthly")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NightsStay,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = AppStrings.tr(lang, "মাহে রমজান সূচি", "Ramadan Schedule"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        },
                        modifier = Modifier.testTag("calendar_sheet_tab_ramadan")
                    )
                }
            }
        }

        if (activeTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                headerBlock()

                MonthlyInteractiveCalendar(
                    year = displayedYear,
                    month0 = displayedMonth0,
                    selectedDateIso = schedule.dateIso,
                    todayDateIso = todayDateIso,
                    hijriDayOffset = hijriDayOffset,
                    cityTimeZone = cityTz,
                    onPrevMonth = {
                        if (displayedMonth0 == 0) {
                            displayedMonth0 = 11
                            displayedYear -= 1
                        } else {
                            displayedMonth0 -= 1
                        }
                    },
                    onNextMonth = {
                        if (displayedMonth0 == 11) {
                            displayedMonth0 = 0
                            displayedYear += 1
                        } else {
                            displayedMonth0 += 1
                        }
                    },
                    onJumpToday = {
                        val parts = todayDateIso.split("-")
                        parts.getOrNull(0)?.toIntOrNull()?.let { displayedYear = it }
                        parts.getOrNull(1)?.toIntOrNull()?.let { displayedMonth0 = it - 1 }
                        onSelectDateIso(null)
                    },
                    onPickDateIso = { pickedIso ->
                        onSelectDateIso(pickedIso)
                    }
                )

                // Inline Selected Date Prayer Timings Preview
                SelectedDatePrayerSummaryCard(
                    schedule = schedule,
                    onResetToday = { onSelectDateIso(null) },
                    onApplyAndClose = onDismiss
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                headerBlock()

                RamadanTimetableSection(
                    ramadanHijriYear = ramadanHijriYear,
                    ramadanSchedule = ramadanSchedule,
                    lang = lang,
                    useBnDigits = useBnDigits,
                    onSelectRamadanDate = { iso ->
                        onSelectDateIso(iso)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun AllThreeDatesCard(
    schedule: DailyPrayerSchedule,
    hijriDayOffset: Int,
    onUpdateHijriOffset: (Int) -> Unit,
    onJumpToRamadanTab: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("all_dates_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.tr(lang, "হিজরি • ইংরেজি • বাংলা তারিখ", "Hijri • Gregorian • Bangla Date"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    onClick = onJumpToRamadanTab,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                ) {
                    val badgeText = if (schedule.hijriComponents.isRamadan) {
                        AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "রমজান রোজা #${schedule.hijriComponents.day}",
                                "Ramadan Fast #${schedule.hijriComponents.day}"
                            ),
                            useBnDigits
                        )
                    } else {
                        AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "রমজান আর ${schedule.daysUntilRamadan} দিন বাকি",
                                "Ramadan in ${schedule.daysUntilRamadan}d"
                            ),
                            useBnDigits
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NightsStay,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 1. Hijri Date
            Text(
                text = AppStrings.digits(
                    if (lang == AppLanguage.BANGLA) {
                        schedule.hijriComponents.formattedBn()
                    } else {
                        schedule.hijriComponents.formattedEn()
                    },
                    useBnDigits
                ),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 2. Gregorian Date
            Text(
                text = AppStrings.localizeGregorianDate(schedule.gregorianDateLabel, lang, useBnDigits),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 3. Bangla Ponjika Date (বঙ্গাব্দ)
            Text(
                text = AppStrings.digits(
                    if (lang == AppLanguage.BANGLA) schedule.banglaDateLabelBn else schedule.banglaDateLabelEn,
                    useBnDigits
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary
            )

            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Quick Hijri Moon-Sighting Adjustment (-2..+2)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = AppStrings.tr(
                        lang,
                        "চাঁদ দেখার সমন্বয় (হিজরি):",
                        "Moon Sighting (Hijri):"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val cs = MaterialTheme.colorScheme
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-2, -1, 0, 1, 2).forEach { delta ->
                        val selected = hijriDayOffset == delta
                        val label = if (delta > 0) "+$delta" else "$delta"
                        Surface(
                            onClick = { onUpdateHijriOffset(delta) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) cs.primary else cs.surface.copy(alpha = 0.55f),
                            border = if (selected) null else BorderStroke(0.8.dp, cs.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = AppStrings.digits(label, useBnDigits),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyInteractiveCalendar(
    year: Int,
    month0: Int,
    selectedDateIso: String,
    todayDateIso: String,
    hijriDayOffset: Int,
    cityTimeZone: java.util.TimeZone,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onPickDateIso: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    val monthCal = remember(year, month0, cityTimeZone) {
        Calendar.getInstance(cityTimeZone).apply {
            set(year, month0, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val monthTitleEn = remember(year, month0, cityTimeZone) {
        SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = cityTimeZone }.format(monthCal.time)
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Calendar.SUNDAY == 1 -> 0..6 offset
    val leadingEmptyCells = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)

    val weekHeaders = if (lang == AppLanguage.BANGLA) {
        listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
    } else {
        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = AppStrings.tr(lang, "পূর্ববর্তী মাস", "Previous Month")
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = AppStrings.localizeGregorianDate(monthTitleEn, lang, useBnDigits),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDateIso != todayDateIso) {
                        Surface(
                            onClick = onJumpToday,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "আজ", "Today"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = AppStrings.tr(lang, "পরবর্তী মাস", "Next Month")
                        )
                    }
                }
            }

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 5) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            val totalCells = leadingEmptyCells + daysInMonth
            val rows = (totalCells + 6) / 7

            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - leadingEmptyCells + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellIso = String.format(Locale.US, "%04d-%02d-%02d", year, month0 + 1, dayNum)
                            val dayCal = (monthCal.clone() as Calendar).apply {
                                set(Calendar.DAY_OF_MONTH, dayNum)
                            }
                            val hijri = SolarPrayerCalculator.calculateHijriComponents(dayCal, hijriDayOffset)
                            val isSelected = cellIso == selectedDateIso
                            val isToday = cellIso == todayDateIso
                            val isRamadanDay = hijri.isRamadan

                            val bgColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isRamadanDay -> SanctuaryLuminousGold.copy(alpha = 0.18f)
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else -> Color.Transparent
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(
                                                1.2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(10.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onPickDateIso(cellIso) }
                                    .testTag("calendar_day_$cellIso"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = AppStrings.number(dayNum, useBnDigits),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = AppStrings.number(hijri.day, useBnDigits),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            isRamadanDay -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(44.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDatePrayerSummaryCard(
    schedule: DailyPrayerSchedule,
    onResetToday: () -> Unit,
    onApplyAndClose: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.digits(
                        AppStrings.tr(
                            lang,
                            "${schedule.compactDatePillBn}-এর নামাজ ও সাহরী-ইফতার",
                            "Timings for ${schedule.compactDatePillEn}"
                        ),
                        useBnDigits
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = AppStrings.digits(
                        AppStrings.tr(
                            lang,
                            "সাহরী ${schedule.sahriEndFormatted} • ইফতার ${schedule.iftarStartFormatted}",
                            "Sahri ${schedule.sahriEndFormatted} • Iftar ${schedule.iftarStartFormatted}"
                        ),
                        useBnDigits
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            schedule.obligatoryWaqts.forEach { w ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = w.prayer.title(lang),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = AppStrings.digits("${w.startFormatted} – ${w.endFormatted}", useBnDigits),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!schedule.isViewingToday) {
                    OutlinedButton(
                        onClick = onResetToday,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppStrings.tr(lang, "আজকের তারিখ", "Back to Today"))
                    }
                }
                Button(
                    onClick = onApplyAndClose,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(AppStrings.tr(lang, "হোমপেজে দেখুন", "View on Home"))
                }
            }
        }
    }
}

@Composable
private fun RamadanTimetableSection(
    ramadanHijriYear: Int,
    ramadanSchedule: List<RamadanDayScheduleItem>,
    lang: AppLanguage,
    useBnDigits: Boolean,
    onSelectRamadanDate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp)
            .testTag("ramadan_30day_list"),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Authentic Sahri & Iftar Dua Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "মাহে রমজান $ramadanHijriYear হিজরি • ইফতারের সুন্নাহ দোয়া",
                                "Ramadan $ramadanHijriYear AH • Authentic Iftar Dua"
                            ),
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ",
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 32.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "উচ্চারণ: যাহাবায যামাউ ওয়াবতাল্লাতিল উরূকু ওয়া সাবাতাল আজরু ইনশাআল্লাহ।\nঅর্থ: পিপাসা দূর হলো, শিরা-উপশিরা সিক্ত হলো এবং আল্লাহ চান তো সওয়াব নির্ধারিত হলো। (আবু দাউদ ২৩৫৭)",
                            "Meaning: Thirst has gone, the veins are moistened, and the reward is assured, if Allah wills. (Abu Dawud 2357)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Table Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = AppStrings.tr(lang, "রোজা ও তারিখ", "Fast & Date"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(0.36f)
                )
                Text(
                    text = AppStrings.tr(lang, "সাহরীর শেষ", "Sahri End"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.32f)
                )
                Text(
                    text = AppStrings.tr(lang, "ইফতার", "Iftar"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.32f)
                )
            }
        }

        items(
            items = ramadanSchedule,
            key = { it.rozaNumber }
        ) { row ->
            val ashraNote = when (row.rozaNumber) {
                1 -> AppStrings.tr(lang, "রহমতের ১০ দিন শুরু", "1st Ashra: Mercy (Rahmat)")
                11 -> AppStrings.tr(lang, "মাগফিরাতের ১০ দিন শুরু", "2nd Ashra: Forgiveness (Maghfirat)")
                21 -> AppStrings.tr(lang, "নাজাতের ১০ দিন ও লাইলাতুল কদর অনুসন্ধান", "3rd Ashra: Salvation & Laylatul Qadr")
                else -> null
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (ashraNote != null) {
                    Text(
                        text = ashraNote,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    )
                }

                Card(
                    onClick = { onSelectRamadanDate(row.dateIso) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (row.isToday) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        }
                    ),
                    border = if (row.isToday) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(0.38f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = AppStrings.number(row.rozaNumber, useBnDigits),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = AppStrings.digits(
                                        if (lang == AppLanguage.BANGLA) row.gregorianShortBn else row.gregorianShortEn,
                                        useBnDigits
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (lang == AppLanguage.BANGLA) row.weekdayShortBn else row.weekdayShortEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = AppStrings.digits(row.sahriEndFormatted, useBnDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.31f)
                        )

                        Text(
                            text = AppStrings.digits(row.iftarFormatted, useBnDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.End,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(0.31f)
                        )
                    }
                }
            }
        }
    }
}
