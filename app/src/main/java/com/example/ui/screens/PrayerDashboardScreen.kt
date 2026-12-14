package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DailyReflectionQuote
import com.example.data.local.SurahCatalog
import com.example.data.local.UserSettingsSnapshot
import com.example.data.permissions.AppPermissionsHelper
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.DesignStyle
import com.example.domain.model.HeroCardDensity
import com.example.domain.model.HomeFeedSection
import com.example.domain.model.HomeUiCustomization
import com.example.domain.model.NaflWaqtSlot
import com.example.domain.model.ObligatoryWaqtCardModel
import com.example.domain.model.PrayerName
import com.example.ui.components.DailyAmalSummaryHomeCard
import com.example.ui.components.DateAndCalendarBottomSheet
import com.example.ui.components.HomeCustomizerBottomSheet
import com.example.ui.components.LocationPickerBottomSheet
import com.example.ui.components.PrayerAlarmsBottomSheet
import com.example.ui.components.TurnOnDeviceLocationDialog
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveHeroProgressBar
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicFontSizeSp
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SanctuaryDeepEmerald
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.rememberExpressiveGroupedShape
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.AmalTrackerUiCallbacks
import com.example.ui.viewmodel.HomeCustomizerUiCallbacks
import com.example.ui.viewmodel.PrayerAlertUiCallbacks
import com.example.ui.viewmodel.PrayerDashboardUiState
import com.example.ui.viewmodel.ScheduleLoadState

import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Composable
fun PrayerDashboardScreen(
    state: PrayerDashboardUiState,
    nowMillisFlow: StateFlow<Long> = MutableStateFlow(System.currentTimeMillis()),
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onTogglePrayerCompleted: (PrayerName, Boolean) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectCalendarDate: (String?) -> Unit,
    onUpdateHijriOffset: (Int) -> Unit,
    onDetectGpsLocation: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onCitySearchQueryChange: (String) -> Unit,
    onContinueReadingQuran: (Int, Int) -> Unit,
    onOpenAmalTrackerTab: () -> Unit = {},
    onOpenQiblaCompass: () -> Unit = {},
    onDismissLocationPrompt: () -> Unit = {},
    alertCallbacks: PrayerAlertUiCallbacks = PrayerAlertUiCallbacks(),
    amalTrackerCallbacks: AmalTrackerUiCallbacks = AmalTrackerUiCallbacks(),
    homeCustomizerCallbacks: HomeCustomizerUiCallbacks = HomeCustomizerUiCallbacks(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val designStyle = LocalDesignStyle.current
    val homeUi = state.settings.homeUi
    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    var showCalendarSheet by rememberSaveable { mutableStateOf(false) }
    var showAlarmsSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomizerSheet by rememberSaveable { mutableStateOf(false) }

    if (showLocationSheet) {
        LocationPickerBottomSheet(
            currentLocation = state.settings.location,
            currentMethod = state.settings.calculationMethod,
            searchQuery = state.citySearchQuery,
            searchResults = state.citySearchResults,
            isDetectingGps = state.isDetectingGps,
            isSearchingCities = state.isSearchingCities,
            locationMessage = state.locationMessage,
            isDeviceLocationOff = state.isDeviceLocationOff,
            onSearchQueryChange = onCitySearchQueryChange,
            onSelectCity = onSelectCity,
            onSelectMethod = onSelectCalculationMethod,
            onDetectGps = onDetectGpsLocation,
            onPermissionDenied = onLocationPermissionDenied,
            onDismiss = { showLocationSheet = false }
        )
    }

    if (state.shouldPromptEnableLocation) {
        TurnOnDeviceLocationDialog(
            isDeviceLocationOff = state.isDeviceLocationOff,
            onOpenLocationSettings = { AppPermissionsHelper.openLocationSourceSettings(context) },
            onRetryGps = {
                onDismissLocationPrompt()
                onDetectGpsLocation()
            },
            onChooseManually = {
                onDismissLocationPrompt()
                showLocationSheet = true
            },
            onDismiss = onDismissLocationPrompt
        )
    }

    val readySchedule = (state.scheduleState as? ScheduleLoadState.Ready)?.schedule
    if (showCalendarSheet && readySchedule != null) {
        DateAndCalendarBottomSheet(
            schedule = readySchedule,
            todayDateIso = state.todayDateIso,
            hijriDayOffset = state.settings.hijriDayOffset,
            ramadanHijriYear = state.ramadanHijriYear,
            ramadanSchedule = state.ramadanSchedule,
            onSelectDateIso = onSelectCalendarDate,
            onUpdateHijriOffset = onUpdateHijriOffset,
            onDismiss = { showCalendarSheet = false }
        )
    }

    if (showAlarmsSheet) {
        PrayerAlarmsBottomSheet(
            settingsSnapshot = state.settings,
            alertsSettings = state.settings.prayerAlerts,
            nextAlertSummary = state.nextScheduledAlertSummary,
            alertStatusMessage = state.alertStatusMessage,
            onToggleSuspendNotifications = alertCallbacks.onToggleSuspendNotifications,
            onSuspendNotificationsWithPreset = alertCallbacks.onSuspendNotificationsWithPreset,
            onResumeNotifications = alertCallbacks.onResumeNotifications,
            onSetAllFiveFardAlerts = alertCallbacks.onSetAllFiveFardAlerts,
            onSetAllFourMakruhAlerts = alertCallbacks.onSetAllFourMakruhAlerts,
            onSetAutoEnableSahriInRamadan = alertCallbacks.onSetAutoEnableSahriInRamadan,
            onSetTargetEnabled = alertCallbacks.onSetTargetEnabled,
            onSetTargetOffset = alertCallbacks.onSetTargetOffset,
            onSelectSoundOption = alertCallbacks.onSelectSoundOption,
            onImportCustomAudioUri = alertCallbacks.onImportCustomAudioUri,
            onSetWakeScreenWhenOff = alertCallbacks.onSetWakeScreenWhenOff,
            onSetRespectSilentMode = alertCallbacks.onSetRespectSilentMode,
            onSetVibrateOnAlert = alertCallbacks.onSetVibrateOnAlert,
            onSetUseAlarmAudioStream = alertCallbacks.onSetUseAlarmAudioStream,
            onPreviewSound = alertCallbacks.onPreviewSound,
            onStopPreview = alertCallbacks.onStopPreview,
            onTriggerTestAlert = alertCallbacks.onTriggerTestAlert,
            onPreviewFullScreenAlert = alertCallbacks.onPreviewFullScreenAlert,
            onScheduleTenSecondLockTest = alertCallbacks.onScheduleTenSecondLockTest,
            onRefreshSchedule = alertCallbacks.onRefreshSchedule,
            onDismiss = { showAlarmsSheet = false }
        )
    }

    if (showCustomizerSheet) {
        HomeCustomizerBottomSheet(
            settings = state.settings,
            callbacks = homeCustomizerCallbacks,
            onDismiss = { showCustomizerSheet = false }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (val loadState = state.scheduleState) {
            ScheduleLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AdaptiveLoadingIndicator(contained = true)
                }
            }

            is ScheduleLoadState.Ready -> {
                val schedule = loadState.schedule
                val anyTopControlVisible = homeUi.showDateChip ||
                    homeUi.showLocationChip ||
                    homeUi.showLanguageButton ||
                    homeUi.showThemeButton ||
                    homeUi.showAlertsButton

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val compactFactor = ((800f - maxHeight.value) / 140f).coerceIn(0f, 1f)
                    val topContentPad = lerp(8.dp, 4.dp, compactFactor)
                    val sectionGap = (homeUi.sectionSpacingDp * (1f - 0.25f * compactFactor)).dp.coerceIn(3.dp, 18.dp)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 780.dp)
                        .testTag("prayer_dashboard_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topContentPad,
                        bottom = 128.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(sectionGap)
                ) {
                    // 1. Single-Line Architectural Top Bar (Clean Light / Dark Toggle)
                    if (anyTopControlVisible) {
                        item {
                            SingleLineDashboardTopBar(
                                schedule = schedule,
                                isDarkTheme = isDarkTheme,
                                activeAlertsCount = state.settings.prayerAlerts.totalActiveCount,
                                isAlertsSuspended = state.settings.prayerAlerts.isEffectivelySuspended(System.currentTimeMillis()),
                                homeUi = homeUi,
                                onOpenCalendar = { showCalendarSheet = true },
                                onOpenLocationPicker = { showLocationSheet = true },
                                onToggleLanguage = onToggleLanguage,
                                onToggleDarkTheme = onToggleDarkTheme,
                                onOpenAlarms = { showAlarmsSheet = true }
                            )
                        }
                    }

                    // 1b. Inline Device Location OFF Warning Banner (1-tap enable GPS)
                    if (state.isDeviceLocationOff) {
                        item(key = "device_location_off_banner") {
                            AdaptiveDesignSurface(
                                onClick = { AppPermissionsHelper.openLocationSourceSettings(context) },
                                shape = RoundedCornerShape(homeUi.cardCornerRadiusDp.coerceIn(8, 28).dp),
                                tone = SurfaceTone.ELEVATED,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_turn_on_location_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = AppStrings.tr(lang, "লোকেশন বন্ধ", "Location off"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AppStrings.tr(
                                                lang,
                                                "ডিভাইসের লোকেশন (GPS) বন্ধ আছে",
                                                "Device Location (GPS) is Off"
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = AppStrings.tr(
                                                lang,
                                                "লাইভ নামাজের সময় ও কিবলার জন্য লোকেশন চালু করতে ট্যাপ করুন",
                                                "Tap to turn on Location for accurate live prayer & Qibla"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Hero Live Waqt + Tabular Countdown + Adaptive Progress + Quick Strip
                    if (homeUi.showHeroCard) {
                        item {
                            HeroLiveWaqtCard(
                                schedule = schedule,
                                countdownRaw = state.countdownFormatted,
                                nowMillisFlow = nowMillisFlow,
                                homeUi = homeUi,
                                customFajrAngle = state.settings.customFajrAngle,
                                showForbiddenOnHome = state.settings.showForbiddenOnHome,
                                compactFactor = compactFactor,
                                onResetToToday = { onSelectCalendarDate(null) },
                                onOpenCalendar = { showCalendarSheet = true }
                            )
                        }
                    }

                    // 3. Dynamically Ordered & Toggleable Feed Sections
                    homeUi.sectionOrder.forEach { section ->
                        when (section) {
                            HomeFeedSection.RAMADAN_CARD -> {
                                if (homeUi.showRamadanCard && schedule.hijriComponents.isRamadan) {
                                    item(key = "section_ramadan") {
                                        RamadanMubarakHomeCard(
                                            schedule = schedule,
                                            ramadanCountdownRaw = state.ramadanCountdownFormatted,
                                            nowMillisFlow = nowMillisFlow,
                                            cornerRadiusDp = homeUi.cardCornerRadiusDp,
                                            onOpenFullRamadanCalendar = { showCalendarSheet = true }
                                        )
                                    }
                                }
                            }

                            HomeFeedSection.PRAYER_TIMES -> {
                                if (homeUi.showPrayerTimesSection) {
                                    item(key = "section_prayers") {
                                        PrayerTimesSectionBlock(
                                            schedule = schedule,
                                            showCheckOption = state.settings.showTrackerOnHome,
                                            isPeriodExcusedDay = state.isSelectedDateExcused,
                                            homeUi = homeUi,
                                            compactFactor = compactFactor,
                                            onTogglePrayerCompleted = onTogglePrayerCompleted
                                        )
                                    }
                                }
                            }

                            HomeFeedSection.QIBLA_COMPASS -> {
                                if (homeUi.showQiblaCard) {
                                    item(key = "section_qibla") {
                                        val bearingDeg = SolarPrayerCalculator.calculateQiblaBearing(
                                            schedule.location.latitude,
                                            schedule.location.longitude
                                        ).toInt()
                                        AdaptiveDesignSurface(
                                            onClick = onOpenQiblaCompass,
                                            shape = RoundedCornerShape(homeUi.cardCornerRadiusDp.coerceIn(8, 28).dp),
                                            tone = SurfaceTone.ELEVATED,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("open_qibla_compass_button")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Explore,
                                                            contentDescription = AppStrings.tr(lang, "কিবলা কম্পাস", "Qibla Compass"),
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = AppStrings.tr(lang, "কিবলা কম্পাস", "Qibla Compass"),
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = AppStrings.digits(
                                                            AppStrings.tr(
                                                                lang,
                                                                "কাবার দিক: $bearingDeg° • লাইভ কম্পাস খুলুন",
                                                                "Kaaba Bearing: $bearingDeg° • Open live compass"
                                                            ),
                                                            useBnDigits
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HomeFeedSection.AMAL_TRACKER -> {
                                if (homeUi.showAmalTrackerCard) {
                                    item(key = "section_amal_tracker") {
                                        DailyAmalSummaryHomeCard(
                                            summary = state.amalSummary,
                                            isPeriodModeActive = state.settings.isPeriodModeActive,
                                            cornerRadiusDp = homeUi.cardCornerRadiusDp,
                                            callbacks = amalTrackerCallbacks,
                                            onOpenFullTracker = onOpenAmalTrackerTab
                                        )
                                    }
                                }
                            }

                            HomeFeedSection.NAFL_WAQTS -> {
                                if (state.settings.showNaflOnHome) {
                                    item(key = "section_nafl") {
                                        NaflWaqtsCard(
                                            naflSlots = schedule.naflSlots,
                                            islamicMidnightFormatted = schedule.islamicMidnightFormatted,
                                            cornerRadiusDp = homeUi.cardCornerRadiusDp
                                        )
                                    }
                                }
                            }

                            HomeFeedSection.CONTINUE_QURAN -> {
                                if (homeUi.showContinueQuranCard) {
                                    item(key = "section_continue_quran") {
                                        ContinueQuranQuickCard(
                                            settings = state.settings,
                                            cornerRadiusDp = homeUi.cardCornerRadiusDp,
                                            onContinue = {
                                                onContinueReadingQuran(
                                                    state.settings.lastRead.surahNumber,
                                                    state.settings.lastRead.ayahNumber
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            HomeFeedSection.DAILY_REFLECTION -> {
                                if (homeUi.showDailyReflectionCard) {
                                    item(key = "section_reflection") {
                                        DailyReflectionCard(
                                            reflection = state.reflection,
                                            cornerRadiusDp = homeUi.cardCornerRadiusDp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Compact Customize Home UI Entry Pill
                    item(key = "home_customize_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            AdaptiveDesignSurface(
                                onClick = { showCustomizerSheet = true },
                                shape = RoundedCornerShape(50),
                                tone = SurfaceTone.ELEVATED,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_home_customizer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DashboardCustomize,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = AppStrings.tr(lang, "হোম UI কাস্টমাইজ করুন", "Customize Home UI"),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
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

/**
 * Strictly 1-line compact architectural top bar:
 * [Date Pill] [Location Pill] [Lang Pill] [Light/Dark Toggle] [Alerts Icon]
 */
@Composable
private fun SingleLineDashboardTopBar(
    schedule: DailyPrayerSchedule,
    isDarkTheme: Boolean,
    activeAlertsCount: Int,
    isAlertsSuspended: Boolean = false,
    homeUi: HomeUiCustomization,
    onOpenCalendar: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenAlarms: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val haptics = LocalHapticFeedback.current
    val hasActiveAlerts = activeAlertsCount > 0

    val datePillText = AppStrings.digits(
        if (schedule.hijriComponents.isRamadan) {
            if (lang == AppLanguage.BANGLA) "${schedule.hijriComponents.day} রমজান"
            else "${schedule.hijriComponents.day} Ramadan"
        } else {
            if (lang == AppLanguage.BANGLA) schedule.compactDatePillBn else schedule.compactDatePillEn
        },
        useBnDigits
    )

    val themeIcon = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode
    val themeContentDesc = if (isDarkTheme) {
        AppStrings.tr(lang, "লাইট মোডে যান", "Switch to Light Mode")
    } else {
        AppStrings.tr(lang, "ডার্ক মোডে যান", "Switch to Dark Mode")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, if (!homeUi.showLocationChip) Alignment.End else Alignment.Start)
    ) {
        // 1. Primary Date Pill
        if (homeUi.showDateChip) {
            AdaptiveDesignSurface(
                onClick = onOpenCalendar,
                shape = RoundedCornerShape(50),
                tone = if (!schedule.isViewingToday || schedule.hijriComponents.isRamadan) {
                    SurfaceTone.SECONDARY_CONTAINER
                } else {
                    SurfaceTone.ELEVATED
                },
                useLiveContentBackdrop = false,
                isFloatingChrome = true,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("date_selector_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = datePillText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = if (!schedule.isViewingToday || schedule.hijriComponents.isRamadan) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Precise Location Pill
        if (homeUi.showLocationChip) {
            AdaptiveDesignSurface(
                onClick = onOpenLocationPicker,
                shape = RoundedCornerShape(50),
                tone = SurfaceTone.PRIMARY_CONTAINER,
                useLiveContentBackdrop = false,
                isFloatingChrome = true,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("location_selector_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (schedule.location.isGpsDetected) {
                            Icons.Outlined.GpsFixed
                        } else {
                            Icons.Outlined.LocationOn
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = schedule.location.compactHeaderLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (homeUi.showDateChip) {
            Spacer(modifier = Modifier.weight(1f))
        }

        // 3. Language Toggle Pill
        if (homeUi.showLanguageButton) {
            AdaptiveDesignSurface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(50),
                tone = SurfaceTone.SECONDARY_CONTAINER,
                useLiveContentBackdrop = false,
                isFloatingChrome = true,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("language_toggle_chip")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (lang == AppLanguage.BANGLA) "EN" else "বাং",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 4. Clean Light / Dark Theme Toggle (Liquid Glass is configured in Settings with GPU notice)
        if (homeUi.showThemeButton) {
            AdaptiveDesignSurface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleDarkTheme()
                },
                shape = CircleShape,
                tone = SurfaceTone.ELEVATED,
                useLiveContentBackdrop = false,
                isFloatingChrome = true,
                modifier = Modifier
                    .size(38.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("theme_toggle_button")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = themeContentDesc,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 5. Top-Right Alerts Button
        if (homeUi.showAlertsButton) {
            val showActiveAlertsBadge = !isAlertsSuspended && hasActiveAlerts
            AdaptiveDesignSurface(
                onClick = onOpenAlarms,
                shape = CircleShape,
                tone = if (showActiveAlertsBadge) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.ELEVATED,
                useLiveContentBackdrop = false,
                isFloatingChrome = true,
                modifier = Modifier
                    .size(38.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("open_prayer_alarms_button")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    BadgedBox(
                        badge = {
                            if (showActiveAlertsBadge) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(
                                        text = AppStrings.number(activeAlertsCount, useBnDigits),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = when {
                                isAlertsSuspended -> Icons.Outlined.NotificationsOff
                                hasActiveAlerts -> Icons.Filled.NotificationsActive
                                else -> Icons.Outlined.NotificationsNone
                            },
                            contentDescription = if (isAlertsSuspended) {
                                AppStrings.tr(lang, "এলার্ট স্থগিত আছে", "Alerts suspended")
                            } else {
                                AppStrings.tr(lang, "নামাজের এলার্ট", "Prayer Alerts")
                            },
                            tint = when {
                                isAlertsSuspended -> MaterialTheme.colorScheme.error
                                hasActiveAlerts -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroLiveWaqtCard(
    schedule: DailyPrayerSchedule,
    countdownRaw: String,
    nowMillisFlow: StateFlow<Long>,
    homeUi: HomeUiCustomization,
    customFajrAngle: Double,
    showForbiddenOnHome: Boolean = true,
    compactFactor: Float = 0f,
    onResetToToday: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val designStyle = LocalDesignStyle.current
    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS
    val isForbiddenActive = showForbiddenOnHome && schedule.activeForbiddenSlot != null && schedule.activeForbiddenSlot.id != "SUNSET"

    val activeFajrAngle = if (schedule.method == CalculationMethod.CUSTOM) {
        customFajrAngle
    } else {
        schedule.method.fajrAngle
    }
    val angleText = if (activeFajrAngle % 1.0 == 0.0) {
        "${activeFajrAngle.toInt()}°"
    } else {
        String.format(java.util.Locale.US, "%.1f°", activeFajrAngle)
    }
    val madhabLabel = if (schedule.madhab == AsrMadhab.HANAFI) {
        AppStrings.tr(lang, "হানাফি", "Hanafi")
    } else {
        AppStrings.tr(lang, "শাফেঈ", "Shafi'i")
    }

    val methodTag = if (schedule.hijriComponents.isRamadan) {
        AppStrings.digits(
            AppStrings.tr(
                lang,
                "রমজান #${schedule.hijriComponents.day}",
                "Ramadan #${schedule.hijriComponents.day}"
            ),
            useBnDigits
        )
    } else {
        AppStrings.digits("$madhabLabel • $angleText", useBnDigits)
    }

    val cs = MaterialTheme.colorScheme
    val deepTintTop = androidx.compose.ui.graphics.lerp(cs.primary, Color(0xFF071A17), 0.56f)
    val deepTintMid = androidx.compose.ui.graphics.lerp(cs.primary, Color(0xFF051314), 0.72f)
    val deepTintBot = androidx.compose.ui.graphics.lerp(cs.secondary, Color(0xFF030B0D), 0.84f)
    val gradientColors = when {
        isForbiddenActive -> listOf(
            Color(0xFF661616).copy(alpha = if (isLiquidGlass) 0.84f else 0.96f),
            Color(0xFF420D0D).copy(alpha = if (isLiquidGlass) 0.78f else 0.92f),
            Color(0xFF210606).copy(alpha = if (isLiquidGlass) 0.88f else 0.97f)
        )
        isLiquidGlass -> listOf(
            deepTintTop.copy(alpha = 0.80f),
            deepTintMid.copy(alpha = 0.74f),
            deepTintBot.copy(alpha = 0.88f)
        )
        else -> listOf(
            deepTintTop.copy(alpha = 0.95f),
            deepTintMid.copy(alpha = 0.90f),
            deepTintBot.copy(alpha = 0.97f)
        )
    }

    val baseHeroVerticalPad = when (homeUi.heroDensity) {
        HeroCardDensity.COMPACT -> 11.dp
        HeroCardDensity.STANDARD -> 16.dp
        HeroCardDensity.SPACIOUS -> 22.dp
    }
    val heroVerticalPad = (baseHeroVerticalPad * (1f - 0.22f * compactFactor)).coerceAtLeast(8.dp)
    val baseHeroInnerGap = when (homeUi.heroDensity) {
        HeroCardDensity.COMPACT -> 6.dp
        HeroCardDensity.STANDARD -> 10.dp
        HeroCardDensity.SPACIOUS -> 14.dp
    }
    val heroInnerGap = (baseHeroInnerGap * (1f - 0.22f * compactFactor)).coerceAtLeast(5.dp)
    val fontCompactScale = 1f - 0.14f * compactFactor
    val titleSp = (31f * homeUi.heroFontScale * fontCompactScale).sp
    val subtitleSp = (14.5f * homeUi.heroFontScale * fontCompactScale).sp
    val timerSp = (31f * homeUi.heroFontScale * fontCompactScale).sp
    val heroCorner = (homeUi.cardCornerRadiusDp.coerceIn(8, 28) + 4).coerceAtMost(32).dp
    val heroShape = RoundedCornerShape(heroCorner)

    val isDarkHero = LocalIsDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isDarkHero && !isLiquidGlass) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = heroShape,
                        ambientColor = Color(0xFF04261E).copy(alpha = 0.22f),
                        spotColor = Color(0xFF04261E).copy(alpha = 0.24f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(heroShape)
            .testTag("hero_live_waqt_card")
    ) {
        if (homeUi.showHeroBackgroundArt) {
            Image(
                painter = painterResource(id = R.drawable.img_mosque_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(colors = gradientColors))
        )

        // Liquid Glass Fresnel specular rim & internal sheen over hero
        if (isLiquidGlass) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent,
                                SanctuaryLuminousGold.copy(alpha = 0.08f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 700f)
                        )
                    )
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.14f),
                                SanctuaryLuminousGold.copy(alpha = 0.30f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 900f)
                        ),
                        shape = heroShape
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = heroVerticalPad),
            verticalArrangement = Arrangement.spacedBy(heroInnerGap)
        ) {
            if (!schedule.isViewingToday || isForbiddenActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!schedule.isViewingToday) {
                        Surface(
                            onClick = onResetToToday,
                            shape = RoundedCornerShape(50),
                            color = SanctuaryLuminousGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, SanctuaryLuminousGold.copy(alpha = 0.8f)),
                            modifier = Modifier.testTag("back_to_today_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = null,
                                    tint = SanctuaryLuminousGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = AppStrings.tr(lang, "আজকের লাইভ সময়ে ফিরুন", "Back to Today Live"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SanctuaryLuminousGold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFB4AB).copy(alpha = 0.22f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFB4AB).copy(alpha = 0.85f))
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "নিষিদ্ধ সময় চলমান", "Forbidden Window Active"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFFDAD6),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (homeUi.showHeroMethodBadge) {
                        HeroBadgeChip(text = methodTag, onClick = onOpenCalendar)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = AppStrings.digits(
                            if (lang == AppLanguage.BANGLA) schedule.heroStatusTitleBn else schedule.heroStatusTitleEn,
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = titleSp,
                            lineHeight = titleSp * 1.15f,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = AppStrings.digits(
                            if (lang == AppLanguage.BANGLA) schedule.heroSubtitleBn else schedule.heroSubtitleEn,
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = subtitleSp,
                            lineHeight = subtitleSp * 1.3f,
                            fontWeight = FontWeight.Medium
                        ).tabular(),
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (schedule.isViewingToday && homeUi.showHeroCountdown) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isForbiddenActive && homeUi.showHeroMethodBadge) {
                                HeroBadgeChip(text = methodTag, onClick = onOpenCalendar)
                            }
                            Text(
                                text = AppStrings.tr(lang, "বাকি সময়", "Remaining"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SanctuaryLuminousGold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        LiveHmsCountdownText(
                            targetEpochMillis = schedule.countdownTargetMillis,
                            nowMillisFlow = nowMillisFlow,
                            fallbackFormatted = countdownRaw,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = timerSp,
                                lineHeight = timerSp * 1.12f,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ).tabular(),
                            color = SanctuaryLuminousGold,
                            modifier = Modifier.testTag("hero_countdown_timer")
                        )
                    }
                } else if (schedule.isViewingToday && !isForbiddenActive && homeUi.showHeroMethodBadge) {
                    HeroBadgeChip(text = methodTag, onClick = onOpenCalendar)
                }
            }

            if (schedule.isViewingToday && homeUi.showHeroProgressBar) {
                AdaptiveHeroProgressBar(
                    progress = schedule.currentWindowProgress,
                    activeColor = if (isForbiddenActive || schedule.activeRunningWaqt?.isInMakruhNow == true) {
                        Color(0xFFFF897D)
                    } else {
                        SanctuaryLuminousGold
                    },
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }

            // Live Makruh Strip during Asr and Isha
            if (schedule.isViewingToday && homeUi.showHeroMakruhStrip && schedule.activeWaqtMakruhLabelBn != null) {
                val inMakruhNow = schedule.activeRunningWaqt?.isInMakruhNow == true
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (inMakruhNow) {
                        Color(0xFF7A1C1C).copy(alpha = 0.72f)
                    } else {
                        SanctuaryLuminousGold.copy(alpha = 0.16f)
                    },
                    border = BorderStroke(
                        0.9.dp,
                        if (inMakruhNow) Color(0xFFFFB4AB).copy(alpha = 0.8f) else SanctuaryLuminousGold.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_active_makruh_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (inMakruhNow) Color(0xFFFFDAD6) else SanctuaryLuminousGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = AppStrings.digits(
                                AppStrings.tr(
                                    lang,
                                    schedule.activeWaqtMakruhLabelBn,
                                    schedule.activeWaqtMakruhLabelEn.orEmpty()
                                ),
                                useBnDigits
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
                            color = if (inMakruhNow) Color(0xFFFFDAD6) else Color.White
                        )
                    }
                }
            }

            // Quick-Times Strip: Sahri, Iftar, Sunrise, Sunset
            if (homeUi.showHeroQuickTimesRow && homeUi.activeQuickPillsCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (homeUi.showPillSahri) {
                        HeroQuickTimePill(
                            label = AppStrings.tr(lang, "সাহরীর শেষ", "Sahri End"),
                            time = AppStrings.digits(schedule.sahriEndFormatted, useBnDigits),
                            icon = Icons.Outlined.NightsStay,
                            isLiquidGlass = isLiquidGlass,
                            compactFactor = compactFactor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (homeUi.showPillIftar) {
                        HeroQuickTimePill(
                            label = AppStrings.tr(lang, "ইফতার", "Iftar"),
                            time = AppStrings.digits(schedule.iftarStartFormatted, useBnDigits),
                            icon = Icons.Outlined.WbTwilight,
                            isLiquidGlass = isLiquidGlass,
                            compactFactor = compactFactor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (homeUi.showPillSunrise) {
                        HeroQuickTimePill(
                            label = AppStrings.tr(lang, "সূর্যোদয়", "Sunrise"),
                            time = AppStrings.digits(schedule.sunriseFormatted, useBnDigits),
                            icon = Icons.Outlined.WbSunny,
                            isLiquidGlass = isLiquidGlass,
                            compactFactor = compactFactor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (homeUi.showPillSunset) {
                        HeroQuickTimePill(
                            label = AppStrings.tr(lang, "সূর্যাস্ত", "Sunset"),
                            time = AppStrings.digits(schedule.sunsetFormatted, useBnDigits),
                            icon = Icons.Outlined.Schedule,
                            isLiquidGlass = isLiquidGlass,
                            compactFactor = compactFactor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBadgeChip(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White.copy(alpha = 0.94f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HeroQuickTimePill(
    label: String,
    time: String,
    icon: ImageVector,
    isLiquidGlass: Boolean,
    compactFactor: Float = 0f,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(if (isLiquidGlass) 16.dp else 18.dp)
    val pillVertPad = lerp(8.dp, 4.dp, compactFactor)
    val iconSize = lerp(14.dp, 12.dp, compactFactor)
    Box(
        modifier = modifier
            .clip(pillShape)
            .background(
                if (isLiquidGlass) {
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.08f))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f))
                    )
                }
            )
            .then(
                if (isLiquidGlass) {
                    Modifier.border(
                        width = 0.85.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f))
                        ),
                        shape = pillShape
                    )
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = pillVertPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SanctuaryLuminousGold,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = time,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dual-Engine 5 Daily Prayers Section:
 * - M3 Expressive: Signature connected asymmetric-corner tonal blocks where the active prayer
 *   spring-morphs into a bold rounded expressive pill container.
 * - Apple Liquid Glass: Unified translucent frosted glass plate with razor-thin inner hairlines
 *   and an inset luminous glass lens highlighting the running prayer.
 */
@Composable
private fun PrayerTimesSectionBlock(
    schedule: DailyPrayerSchedule,
    showCheckOption: Boolean,
    isPeriodExcusedDay: Boolean,
    homeUi: HomeUiCustomization,
    compactFactor: Float = 0f,
    onTogglePrayerCompleted: (PrayerName, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val designStyle = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val waqts = schedule.obligatoryWaqts

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(lerp(8.dp, 5.dp, compactFactor))
    ) {
        if (homeUi.showPrayerTimesHeading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.tr(lang, "নামাজের সময়সূচি", "Prayer Times"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                val doneCount = waqts.count { it.isCompleted }
                val useBnDigits = LocalUseBanglaDigits.current
                if (showCheckOption) {
                    Text(
                        text = if (isPeriodExcusedDay) {
                            AppStrings.tr(lang, "সুরক্ষিত দিন", "Protected")
                        } else {
                            AppStrings.digits("$doneCount/5", useBnDigits)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        val effectivePrayerGap = (homeUi.prayerCardSpacingDp * (1f - 0.35f * compactFactor)).dp.coerceIn(3.dp, 14.dp)
        val r = homeUi.cardCornerRadiusDp.coerceIn(8, 28)

        if (designStyle == DesignStyle.LIQUID_GLASS) {
            // Apple Liquid Glass unified refractive glass plate with configurable spacing / hairline dividers
            AdaptiveDesignSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(r.dp),
                tone = SurfaceTone.BASE
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(effectivePrayerGap)
                ) {
                    val showDividers = effectivePrayerGap <= 4.5.dp
                    waqts.forEachIndexed { idx, waqtCard ->
                        if (showDividers && idx > 0 && !waqtCard.isRunningNow && !waqts[idx - 1].isRunningNow) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                thickness = 0.6.dp,
                                color = if (isDark) {
                                    Color.White.copy(alpha = 0.10f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            )
                        }
                        LiquidGlassPrayerRow(
                            item = waqtCard,
                            showCheckOption = showCheckOption,
                            isPeriodExcusedDay = isPeriodExcusedDay,
                            homeUi = homeUi,
                            compactFactor = compactFactor,
                            showSubtleRowContainer = !showDividers,
                            onToggleCompleted = {
                                onTogglePrayerCompleted(waqtCard.prayer, waqtCard.isCompleted)
                            }
                        )
                    }
                }
            }
        } else {
            // Material 3 Expressive connected asymmetric-corner tonal blocks
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(effectivePrayerGap)
            ) {
                waqts.forEachIndexed { idx, waqtCard ->
                    val outerRadius = r.dp
                    val innerSeam = (r / 3).coerceIn(4, 10).dp
                    val itemShape = rememberExpressiveGroupedShape(
                        index = idx,
                        count = waqts.size,
                        isHighlighted = waqtCard.isRunningNow,
                        outerRadius = outerRadius,
                        innerRadius = innerSeam
                    )
                    val isNextHighlighted = waqtCard.isNextUpcoming && homeUi.showNextWaqtHighlight
                    val tone = when {
                        waqtCard.isRunningNow && waqtCard.isInMakruhNow -> SurfaceTone.ERROR_CONTAINER
                        waqtCard.isRunningNow -> SurfaceTone.PRIMARY_CONTAINER
                        isNextHighlighted -> SurfaceTone.SECONDARY_CONTAINER
                        else -> SurfaceTone.BASE
                    }

                    AdaptiveDesignSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fard_waqt_card_${waqtCard.prayer.id.lowercase()}"),
                        shape = itemShape,
                        tone = tone
                    ) {
                        PrayerRowInnerContent(
                            item = waqtCard,
                            showCheckOption = showCheckOption,
                            isPeriodExcusedDay = isPeriodExcusedDay,
                            homeUi = homeUi,
                            compactFactor = compactFactor,
                            onToggleCompleted = {
                                onTogglePrayerCompleted(waqtCard.prayer, waqtCard.isCompleted)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassPrayerRow(
    item: ObligatoryWaqtCardModel,
    showCheckOption: Boolean,
    isPeriodExcusedDay: Boolean,
    homeUi: HomeUiCustomization,
    compactFactor: Float = 0f,
    showSubtleRowContainer: Boolean = false,
    onToggleCompleted: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glassConfig = LocalLiquidGlassConfig.current
    val cs = MaterialTheme.colorScheme
    val isNextHighlighted = item.isNextUpcoming && homeUi.showNextWaqtHighlight
    val lensShape = RoundedCornerShape((homeUi.cardCornerRadiusDp.coerceIn(8, 28) - 4).coerceAtLeast(6).dp)
    val rimAlphaScale = if (glassConfig.specularEnabled) 1f else 0.25f

    val rowModifier = when {
        item.isRunningNow -> Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(lensShape)
            .background(
                if (item.isInMakruhNow) {
                    Brush.linearGradient(
                        listOf(
                            cs.errorContainer.copy(alpha = if (isDark) 0.52f else 0.62f),
                            cs.error.copy(alpha = if (isDark) 0.24f else 0.16f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        if (isDark) {
                            listOf(Color.White.copy(alpha = 0.14f), cs.primary.copy(alpha = 0.20f))
                        } else {
                            listOf(Color.White.copy(alpha = 0.90f), cs.primaryContainer.copy(alpha = 0.72f))
                        }
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (item.isInMakruhNow) cs.error.copy(alpha = 0.7f * rimAlphaScale) else Color.White.copy(alpha = (if (isDark) 0.36f else 0.96f) * rimAlphaScale),
                        if (item.isInMakruhNow) cs.error.copy(alpha = 0.25f * rimAlphaScale) else cs.primary.copy(alpha = 0.32f * rimAlphaScale)
                    )
                ),
                shape = lensShape
            )
        isNextHighlighted -> Modifier
            .fillMaxWidth()
            .clip(lensShape)
            .background(
                if (isDark) Color.White.copy(alpha = 0.07f) else cs.secondaryContainer.copy(alpha = 0.32f)
            )
        showSubtleRowContainer -> Modifier
            .fillMaxWidth()
            .clip(lensShape)
            .background(
                if (isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.24f)
            )
        else -> Modifier.fillMaxWidth()
    }

    Box(
        modifier = rowModifier.testTag("fard_waqt_card_${item.prayer.id.lowercase()}")
    ) {
        PrayerRowInnerContent(
            item = item,
            showCheckOption = showCheckOption,
            isPeriodExcusedDay = isPeriodExcusedDay,
            homeUi = homeUi,
            compactFactor = compactFactor,
            onToggleCompleted = onToggleCompleted
        )
    }
}

@Composable
private fun PrayerRowInnerContent(
    item: ObligatoryWaqtCardModel,
    showCheckOption: Boolean,
    isPeriodExcusedDay: Boolean,
    homeUi: HomeUiCustomization,
    compactFactor: Float = 0f,
    onToggleCompleted: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

    val showRunningMakruhLine = homeUi.showCardMakruhLine &&
        item.isRunningNow &&
        (item.prayer == PrayerName.ASR || item.prayer == PrayerName.ISHA) &&
        !item.makruhWindowFormatted.isNullOrBlank()

    val checkScale by animateFloatAsState(
        targetValue = if (item.isCompleted) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "prayerCheckScale_${item.prayer.id}"
    )

    val rowVerticalPad = if (showCheckOption && !isPeriodExcusedDay) {
        lerp(4.dp, 1.dp, compactFactor)
    } else {
        lerp(11.dp, 7.dp, compactFactor)
    }
    val checkButtonSize = lerp(44.dp, 40.dp, compactFactor)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = if (showCheckOption) 8.dp else 16.dp,
                top = rowVerticalPad,
                bottom = rowVerticalPad
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                if (item.isRunningNow && homeUi.showActiveWaqtDot) {
                    LivePulseDot(
                        color = if (item.isInMakruhNow) cs.error else cs.primary
                    )
                }
                Text(
                    text = item.prayer.title(lang),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (item.isRunningNow) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = when {
                        item.isRunningNow && item.isInMakruhNow -> cs.onErrorContainer
                        item.isRunningNow -> cs.onPrimaryContainer
                        else -> cs.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (homeUi.showPrayerArabicTitle) {
                    Text(
                        text = item.prayer.arabicTitle,
                        fontFamily = AmiriFontFamily,
                        fontSize = 15.sp,
                        color = when {
                            item.isRunningNow && item.isInMakruhNow -> cs.onErrorContainer.copy(alpha = 0.85f)
                            item.isRunningNow -> cs.onPrimaryContainer.copy(alpha = 0.85f)
                            else -> cs.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = AppStrings.digits("${item.startFormatted} – ${item.endFormatted}", useBnDigits),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (item.isRunningNow) FontWeight.Bold else FontWeight.SemiBold
                    ).tabular(),
                    color = when {
                        item.isRunningNow && item.isInMakruhNow -> cs.error
                        item.isRunningNow -> cs.primary
                        else -> cs.onSurface.copy(alpha = 0.90f)
                    },
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false
                )

                if (showCheckOption) {
                    if (isPeriodExcusedDay) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cs.tertiaryContainer,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "মাফ", "Excused"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCompleted()
                            },
                            modifier = Modifier
                                .size(checkButtonSize)
                                .testTag("toggle_prayer_done_${item.prayer.id.lowercase()}")
                        ) {
                            Icon(
                                imageVector = if (item.isCompleted) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Outlined.CheckCircleOutline
                                },
                                contentDescription = AppStrings.tr(
                                    lang,
                                    "${item.prayer.title(lang)} আদায় সম্পন্ন চিহ্নিত করুন",
                                    "Mark ${item.prayer.title(lang)} completed"
                                ),
                                tint = if (item.isCompleted) {
                                    cs.primary
                                } else {
                                    cs.onSurfaceVariant.copy(alpha = 0.65f)
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .scale(checkScale)
                            )
                        }
                    }
                }
            }
        }

        if (showRunningMakruhLine) {
            val makruhLineText = if (item.isInMakruhNow) {
                AppStrings.tr(
                    lang,
                    "মাকরূহ সময় চলছে: ${item.makruhWindowFormatted}",
                    "Makruh Time Active: ${item.makruhWindowFormatted}"
                )
            } else {
                AppStrings.tr(
                    lang,
                    "মাকরূহ সময়: ${item.makruhWindowFormatted}",
                    "Makruh Time: ${item.makruhWindowFormatted}"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, end = if (showCheckOption) 8.dp else 0.dp)
                    .testTag("active_card_makruh_${item.prayer.id.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (item.isInMakruhNow) cs.error else cs.secondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = AppStrings.digits(makruhLineText, useBnDigits),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                    color = if (item.isInMakruhNow) cs.error else cs.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LivePulseDot(color: Color) {
    val style = LocalDesignStyle.current
    val infinite = rememberInfiniteTransition(label = "liveWaqtPulse")
    val pulseAlpha = infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    if (style == DesignStyle.M3_EXPRESSIVE) {
        val pulseScale = 0.88f + (pulseAlpha.value - 0.55f) * 0.35f
        Box(
            modifier = Modifier
                .size(14.dp)
                .scale(pulseScale)
                .clip(MaterialShapes.Sunny.toShape())
                .background(color.copy(alpha = pulseAlpha.value))
        )
    } else {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(14.dp)) {
            drawCircle(
                color = color.copy(alpha = pulseAlpha.value * 0.35f),
                radius = size.minDimension * 0.5f
            )
            drawCircle(
                color = color,
                radius = size.minDimension * 0.25f
            )
        }
    }
}

@Composable
private fun RamadanMubarakHomeCard(
    schedule: DailyPrayerSchedule,
    ramadanCountdownRaw: String,
    nowMillisFlow: StateFlow<Long>,
    cornerRadiusDp: Int,
    onOpenFullRamadanCalendar: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    var showIftarDua by rememberSaveable { mutableStateOf(false) }

    val rozaNum = schedule.hijriComponents.day
    val ashraTitle = when {
        rozaNum <= 10 -> AppStrings.tr(lang, "রহমতের দশক", "Ashra of Mercy")
        rozaNum <= 20 -> AppStrings.tr(lang, "মাগফিরাতের দশক", "Ashra of Forgiveness")
        else -> AppStrings.tr(lang, "নাজাতের দশক", "Ashra of Salvation")
    }

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ramadan_home_card"),
        shape = RoundedCornerShape(cornerRadiusDp.coerceIn(8, 28).dp),
        tone = SurfaceTone.SECONDARY_CONTAINER,
        accentBorderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "মাহে রমজান • রোজা নং $rozaNum ($ashraTitle)",
                                "Ramadan Mubarak • Fast #$rozaNum ($ashraTitle)"
                            ),
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "সাহরী শেষ ${schedule.sahriEndFormatted} • ইফতার ${schedule.iftarStartFormatted}",
                                "Sahri Ends ${schedule.sahriEndFormatted} • Iftar ${schedule.iftarStartFormatted}"
                            ),
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                    )
                }

                if (schedule.isViewingToday && schedule.ramadanCountdownLabelBn != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                schedule.ramadanCountdownLabelBn,
                                schedule.ramadanCountdownLabelEn.orEmpty()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LiveHmsCountdownText(
                            targetEpochMillis = schedule.ramadanTargetEpochMillis ?: 0L,
                            nowMillisFlow = nowMillisFlow,
                            fallbackFormatted = ramadanCountdownRaw,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showIftarDua = !showIftarDua }) {
                    Text(
                        text = AppStrings.tr(
                            lang,
                            if (showIftarDua) "ইফতারের দোয়া লুকান" else "ইফতারের সুন্নাহ দোয়া দেখুন",
                            if (showIftarDua) "Hide Iftar Dua" else "Show Authentic Iftar Dua"
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onOpenFullRamadanCalendar) {
                    Text(
                        text = AppStrings.tr(lang, "৩০ দিনের সূচি", "30-Day Timetable"),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            AnimatedVisibility(visible = showIftarDua) {
                AdaptiveDesignSurface(
                    shape = RoundedCornerShape(16.dp),
                    tone = SurfaceTone.BASE,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                                "যাহাবায যামাউ ওয়াবতাল্লাতিল উরূকু ওয়া সাবাতাল আজরু ইনশাআল্লাহ — পিপাসা দূর হলো, শিরা-উপশিরা সিক্ত হলো এবং আল্লাহ চান তো সওয়াব নির্ধারিত হলো।",
                                "Thirst has gone, the veins are moistened, and the reward is assured, if Allah wills."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NaflWaqtsCard(
    naflSlots: List<NaflWaqtSlot>,
    islamicMidnightFormatted: String,
    cornerRadiusDp: Int
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nafl_waqts_card"),
        shape = RoundedCornerShape(cornerRadiusDp.coerceIn(8, 28).dp),
        tone = SurfaceTone.BASE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "নফল নামাজের সময়সূচি", "Nafl Prayer Timings"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "শরয়ী মধ্যরাত: $islamicMidnightFormatted",
                                "Islamic Midnight: $islamicMidnightFormatted"
                            ),
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                naflSlots.forEach { slot ->
                    AdaptiveDesignSurface(
                        shape = RoundedCornerShape((cornerRadiusDp.coerceIn(8, 28) - 4).coerceAtLeast(6).dp),
                        tone = if (slot.isActiveNow) SurfaceTone.TERTIARY_CONTAINER else SurfaceTone.SUBTLE,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = AppStrings.tr(lang, slot.titleBn, slot.titleEn),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (slot.isActiveNow) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (slot.isActiveNow) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.tertiary
                                    ) {
                                        Text(
                                            text = AppStrings.tr(lang, "চলমান", "Active"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = AppStrings.digits("${slot.startFormatted} – ${slot.endFormatted}", useBnDigits),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueQuranQuickCard(
    settings: UserSettingsSnapshot,
    cornerRadiusDp: Int,
    onContinue: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val surahMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == settings.lastRead.surahNumber }
    val surahName = if (lang == AppLanguage.BANGLA && surahMeta != null) {
        surahMeta.banglaName
    } else {
        settings.lastRead.surahEnglishName
    }

    AdaptiveDesignSurface(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_continue_quran_card"),
        shape = RoundedCornerShape(cornerRadiusDp.coerceIn(8, 28).dp),
        tone = SurfaceTone.PRIMARY_CONTAINER
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = AppStrings.tr(lang, "আল-কুরআন তিলাওয়াত চালিয়ে যান", "Continue Reading Al-Qur'an"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "$surahName • ${AppStrings.tr(lang, "আয়াত", "Ayah")} ${AppStrings.number(settings.lastRead.ayahNumber, useBnDigits)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DailyReflectionCard(
    reflection: DailyReflectionQuote,
    cornerRadiusDp: Int
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val arabicFontSp = LocalArabicFontSizeSp.current.coerceIn(20f, 36f)

    AdaptiveDesignSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadiusDp.coerceIn(8, 28).dp),
        tone = SurfaceTone.BASE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = AppStrings.tr(lang, "আজকের কুরআনিক অনুপ্রেরণা", "Daily Qur'anic Reflection"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = reflection.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = arabicFontSp.sp,
                lineHeight = (arabicFontSp * 1.65f).sp,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = AppStrings.tr(lang, reflection.translationBn, reflection.translationEn),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = AppStrings.digits(
                    AppStrings.tr(lang, reflection.referenceBn, reflection.referenceEn),
                    useBnDigits
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Isolated 1-second leaf countdown composable so ticking seconds NEVER trigger
 * parent recompositions on the dashboard or root shell (preserving 120fps scrolling & paging).
 */
@Composable
private fun LiveHmsCountdownText(
    targetEpochMillis: Long,
    nowMillisFlow: StateFlow<Long>,
    fallbackFormatted: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val useBnDigits = LocalUseBanglaDigits.current
    val nowMillis by nowMillisFlow.collectAsStateWithLifecycle()
    val rawFormatted = if (targetEpochMillis > 0L) {
        val diffSeconds = ((targetEpochMillis - nowMillis).coerceAtLeast(0L)) / 1000L
        val hours = diffSeconds / 3600L
        val minutes = (diffSeconds % 3600L) / 60L
        val seconds = diffSeconds % 60L
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        fallbackFormatted
    }
    Text(
        text = AppStrings.digits(rawFormatted, useBnDigits),
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

