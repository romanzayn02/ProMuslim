package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.permissions.AppPermissionsHelper
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppColorPalette
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DesignStyle
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.NavBarHideMode
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerName
import com.example.domain.model.ThemePreference
import com.example.domain.model.WidgetBackgroundStyle
import com.example.ui.components.AmalCatalogManagerSection
import com.example.ui.components.ColorPaletteSwatchChip
import com.example.ui.components.ExpandableSettingsCategoryCard
import com.example.ui.components.GoogleAccountCloudSyncCard
import com.example.ui.components.HomeHeroCardControls
import com.example.ui.components.HomeLayoutPresetsRow
import com.example.ui.components.HomePrayerCardsAndGeometryControls
import com.example.ui.components.HomeTopBarAndNavControls
import com.example.ui.components.LocationPickerBottomSheet
import com.example.ui.components.PrayerAlarmsBottomSheet
import com.example.ui.components.ReorderableHomeFeedSectionsList
import com.example.ui.components.SettingsStepperRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.StreakBareMinimumGoalCard
import com.example.ui.components.TurnOnDeviceLocationDialog
import com.example.ui.components.isHomeSectionVisible
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveInfoBadgePill
import com.example.ui.theme.AdaptiveSearchField
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.DesignStylePreviewCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SurfaceTone
import com.example.ui.viewmodel.AmalTrackerUiCallbacks
import com.example.ui.viewmodel.CloudAccountUiState
import com.example.ui.viewmodel.HomeCustomizerUiCallbacks
import com.example.ui.viewmodel.PrayerAlertUiCallbacks
import com.example.ui.viewmodel.PrayerDashboardUiState
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsSectionId {
    APPEARANCE_NAV,
    HOME_LAYOUT,
    ALERTS,
    LOCATION_CALC,
    TIME_OFFSETS,
    AMAL_STREAK,
    QURAN_AUDIO,
    LANGUAGE
}

@Composable
fun SettingsScreen(
    state: PrayerDashboardUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetUseBanglaDigits: (Boolean) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDetectGpsLocation: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onCitySearchQueryChange: (String) -> Unit,
    onApplyBangladeshPreset: () -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectAsrMadhab: (AsrMadhab) -> Unit,
    onSelectHighLatitudeRule: (HighLatitudeRule) -> Unit,
    onUpdateCustomAngles: (Double, Double) -> Unit,
    onUpdateHijriOffset: (Int) -> Unit,
    onUpdateSahriWarningMinutes: (Int) -> Unit,
    onUpdateForbiddenBufferMinutes: (Int) -> Unit,
    onUpdatePrayerMinuteOffset: (PrayerName, Int) -> Unit,
    onResetAllMinuteOffsets: () -> Unit,
    onSetThemePreference: (ThemePreference) -> Unit,
    onSetDesignStyle: (DesignStyle) -> Unit,
    onSetWidgetBackgroundStyle: (WidgetBackgroundStyle) -> Unit = {},
    onSetColorPalette: (AppColorPalette) -> Unit = {},
    onOpenLiquidGlassStudio: () -> Unit = {},
    onOpenQiblaCompass: () -> Unit = {},
    onDismissLocationPrompt: () -> Unit = {},
    onSetQuranCrossfadeMs: (Int) -> Unit = {},
    onSetEnableTabSlideTransition: (Boolean) -> Unit,
    onSetUse24HourFormat: (Boolean) -> Unit,
    onSetOnlyProperSalahTimes: (Boolean) -> Unit,
    onSetShowNaflOnHome: (Boolean) -> Unit,
    onSetShowTrackerOnHome: (Boolean) -> Unit,
    onSetArabicFontSize: (Float) -> Unit,
    alertCallbacks: PrayerAlertUiCallbacks = PrayerAlertUiCallbacks(),
    amalTrackerCallbacks: AmalTrackerUiCallbacks = AmalTrackerUiCallbacks(),
    homeCustomizerCallbacks: HomeCustomizerUiCallbacks = HomeCustomizerUiCallbacks(),
    cloudAccountState: CloudAccountUiState? = null,
    onSignInWithGoogle: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenSetupWizard: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = state.settings
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    var showAlarmsSheet by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedSectionName by rememberSaveable { mutableStateOf<String?>(SettingsSectionId.APPEARANCE_NAV.name) }

    val normalizedQuery = searchQuery.trim().lowercase()
    val isSearching = normalizedQuery.isNotEmpty()

    fun matches(vararg keywords: String): Boolean {
        if (!isSearching) return true
        return keywords.any { it.lowercase().contains(normalizedQuery) }
    }

    fun isSectionExpanded(id: SettingsSectionId): Boolean =
        isSearching || expandedSectionName == id.name

    fun toggleSection(id: SettingsSectionId) {
        expandedSectionName = if (expandedSectionName == id.name) null else id.name
    }

    if (showLocationSheet) {
        LocationPickerBottomSheet(
            currentLocation = settings.location,
            currentMethod = settings.calculationMethod,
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

    if (showAlarmsSheet) {
        PrayerAlarmsBottomSheet(
            settingsSnapshot = settings,
            alertsSettings = settings.prayerAlerts,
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("settings_screen"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 126.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Instant Settings Search
            item(key = "settings_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = AppStrings.tr(lang, "সেটিংস", "Settings"),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "সব অ্যাপ কাস্টমাইজেশন, নামাজ গণনা, এলার্ট, আমল ও ক্লাউড ব্যাকআপ এক জায়গায়।",
                                "Every preference, layout control, alert, custom amal & cloud sync organized in one place."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AdaptiveSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = AppStrings.tr(
                            lang,
                            "যেকোনো সেটিং খুঁজুন (কিবলা, থিম, এলার্ট, আমল, মাজহাব)...",
                            "Search settings (Qibla, theme, nav bar, alerts, amals)..."
                        ),
                        testTagName = "settings_search_field"
                    )
                }
            }

            // Google Account & Cloud Sync Card
            if (cloudAccountState != null && matches("google account cloud sync backup login sign in out profile photo গুগল অ্যাকাউন্ট ক্লাউড সিঙ্ক ব্যাকআপ লগইন সাইন ইন আউট প্রোফাইল")) {
                item(key = "settings_google_account") {
                    GoogleAccountCloudSyncCard(
                        account = cloudAccountState,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onSyncNow = onSyncNow,
                        onSignOut = onSignOut
                    )
                }
            }

            // 1. Appearance, Theme & Navigation
            if (matches("appearance theme design style liquid glass studio m3 expressive color palette dark light swipe transition navigation bar floating dock hide collapse scroll চেহারা থিম ডিজাইন স্টাইল লিকুইড গ্লাস কালার ডার্ক লাইট সোয়াইপ নেভিগেশন ডক")) {
                item(key = "cat_appearance_nav") {
                    val styleName = if (settings.designStyle == DesignStyle.LIQUID_GLASS) {
                        AppStrings.tr(lang, "লিকুইড গ্লাস", "Liquid Glass")
                    } else {
                        AppStrings.tr(lang, "M3 এক্সপ্রেসিভ", "M3 Expressive")
                    }
                    val paletteName = AppStrings.tr(lang, settings.colorPalette.labelBn, settings.colorPalette.labelEn)
                    val navModeLabel = settings.homeUi.navBarHideMode.label(lang)

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "ডিজাইন, থিম ও নেভিগেশন", "Appearance, Theme & Navigation"),
                        summarySubtitle = "$styleName • $paletteName • $navModeLabel",
                        icon = Icons.Outlined.Palette,
                        expanded = isSectionExpanded(SettingsSectionId.APPEARANCE_NAV),
                        onToggleExpanded = { toggleSection(SettingsSectionId.APPEARANCE_NAV) },
                        testTag = "settings_cat_appearance"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DesignStylePreviewCard(
                                styleOption = DesignStyle.M3_EXPRESSIVE,
                                selected = settings.designStyle == DesignStyle.M3_EXPRESSIVE,
                                title = AppStrings.tr(lang, "M3 এক্সপ্রেসিভ", "M3 Expressive"),
                                subtitle = AppStrings.tr(lang, "টোনাল শেপ ও স্প্রিং মোশন", "Tonal depth & spring physics"),
                                onClick = { onSetDesignStyle(DesignStyle.M3_EXPRESSIVE) },
                                modifier = Modifier.weight(1f)
                            )
                            DesignStylePreviewCard(
                                styleOption = DesignStyle.LIQUID_GLASS,
                                selected = settings.designStyle == DesignStyle.LIQUID_GLASS,
                                title = AppStrings.tr(lang, "লিকুইড গ্লাস", "Liquid Glass"),
                                subtitle = AppStrings.tr(lang, "ফ্রস্টেড ব্লার ও অপটিক্স", "Refractive blur & specular rim"),
                                onClick = { onSetDesignStyle(DesignStyle.LIQUID_GLASS) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Dedicated Liquid Glass Studio Entry
                        AdaptiveDesignSurface(
                            onClick = onOpenLiquidGlassStudio,
                            shape = RoundedCornerShape(18.dp),
                            tone = if (settings.designStyle == DesignStyle.LIQUID_GLASS) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.SUBTLE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_liquid_glass_studio_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = AppStrings.tr(lang, "লিকুইড গ্লাস স্টুডিও", "Liquid Glass Studio"),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            AdaptiveInfoBadgePill(
                                                text = AppStrings.tr(lang, "এক্সপেরিমেন্টাল", "Experimental")
                                            )
                                        }
                                        val frostPct = (settings.liquidGlassConfig.frost * 100f).roundToInt()
                                        val opticsPct = (settings.liquidGlassConfig.optics * 100f).roundToInt()
                                        Text(
                                            text = AppStrings.digits(
                                                AppStrings.tr(
                                                    lang,
                                                    "ফ্রস্ট $frostPct% • অপটিক্স $opticsPct% — লাইভ টিউন করুন",
                                                    "Frost $frostPct% • Optics $opticsPct% — Tune live"
                                                ),
                                                useBnDigits
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Color Palette Swatches
                        Text(
                            text = AppStrings.tr(lang, "অ্যাডাপ্টিভ কালার প্যালেট", "Adaptive Color Palette"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(AppColorPalette.entries, key = { it.name }) { palette ->
                                ColorPaletteSwatchChip(
                                    palette = palette,
                                    selected = settings.colorPalette == palette,
                                    onClick = { onSetColorPalette(palette) }
                                )
                            }
                        }

                        // Light / Dark Mode
                        Text(
                            text = AppStrings.tr(lang, "কালার মোড (লাইট / ডার্ক)", "Color Mode (Light / Dark)"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val themePrefs = ThemePreference.entries
                        AdaptiveSegmentedControl(
                            items = themePrefs.map { AppStrings.tr(lang, it.labelBn, it.labelEn) },
                            selectedIndex = themePrefs.indexOf(settings.themePreference).coerceAtLeast(0),
                            onSelect = { idx -> onSetThemePreference(themePrefs[idx]) },
                            testTagPrefix = "theme_pref"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "সোয়াইপ পেজ ও ট্যাব ট্রানজিশন", "Swipe Page & Tab Transitions"),
                            subtitle = AppStrings.tr(
                                lang,
                                "১২০fps হরাইজন্টাল সোয়াইপ ও স্প্রিং স্লাইড অ্যানিমেশন চালু রাখুন",
                                "Enable fluid 120fps horizontal swipe paging and spring tab transitions"
                            ),
                            checked = settings.enableTabSlideTransition,
                            onCheckedChange = onSetEnableTabSlideTransition,
                            testTag = "switch_tab_slide_transition"
                        )

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "ফ্লোটিং ক্যাপসুল নেভিগেশন বার", "Floating Capsule Navigation Bar"),
                            subtitle = AppStrings.tr(
                                lang,
                                "বন্ধ করলে ক্লাসিক ডকড নেভিগেশন বার দেখাবে",
                                "Turn off to use the classic full-width docked bottom bar"
                            ),
                            checked = settings.homeUi.useFloatingNavBar,
                            onCheckedChange = { checked ->
                                homeCustomizerCallbacks.onUpdateHomeUi { it.copy(useFloatingNavBar = checked) }
                            },
                            testTag = "settings_switch_floating_nav"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = AppStrings.tr(lang, "নেভিগেশন বার লুকানোর ধরন", "Navigation Bar Hiding"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val hideModes = NavBarHideMode.entries
                            AdaptiveSegmentedControl(
                                items = hideModes.map { it.label(lang) },
                                selectedIndex = hideModes.indexOf(settings.homeUi.navBarHideMode).coerceAtLeast(0),
                                onSelect = { idx ->
                                    homeCustomizerCallbacks.onUpdateHomeUi { it.copy(navBarHideMode = hideModes[idx]) }
                                },
                                testTagPrefix = "settings_nav_hide_mode"
                            )
                            Text(
                                text = when (settings.homeUi.navBarHideMode) {
                                    NavBarHideMode.AUTO_COLLAPSE -> AppStrings.tr(
                                        lang,
                                        "নিচে স্ক্রল করলে নেভ বার ছোট কোণার বৃত্তে সংকুচিত হবে।",
                                        "Collapses into a compact corner pill while scrolling down."
                                    )
                                    NavBarHideMode.AUTO_HIDE -> AppStrings.tr(
                                        lang,
                                        "নিচে স্ক্রল করলে নেভ বার পুরোপুরি লুকিয়ে যাবে এবং উপরে স্ক্রল করলে ফিরে আসবে।",
                                        "Completely hides while scrolling down and reappears when scrolling up."
                                    )
                                    NavBarHideMode.ALWAYS_VISIBLE -> AppStrings.tr(
                                        lang,
                                        "স্ক্রল করলেও নেভিগেশন বার সবসময় দৃশ্যমান থাকবে।",
                                        "Keeps the navigation bar permanently visible while scrolling."
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (settings.designStyle == DesignStyle.LIQUID_GLASS) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("liquid_glass_gpu_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (settings.designStyle == DesignStyle.LIQUID_GLASS) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "টিপস: লিকুইড গ্লাস ফ্ল্যাগশিপ GPU-তে সেরা কাজ করে। লো-এন্ড ফোনে M3 এক্সপ্রেসিভ বেছে নিন।",
                                        "Note: Liquid Glass renders real-time GPU blur & refraction. Use M3 Expressive on budget devices for maximum battery efficiency."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Home Screen Layout, Drag-to-Reorder Sections (incl. Qibla) & Display Geometry
            if (matches("home layout reorder drag sections qibla compass prayer card hero top bar 24 hour format nafl tracker preset corner radius spacing font scale হোম লেআউট সাজান কিবলা কম্পাস নামাজের কার্ড হিরো টপ বার নফল ট্র্যাকার প্রিসেট কর্নার ফন্ট")) {
                item(key = "cat_home_layout") {
                    val visibleCount = settings.homeUi.sectionOrder.count { isHomeSectionVisible(it, settings) }
                    val totalCount = settings.homeUi.sectionOrder.size

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "হোম লেআউট, সেকশন ও ড্র্যাগ রিঅর্ডার", "Home Layout & Drag-to-Reorder"),
                        summarySubtitle = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "$visibleCount/$totalCount সেকশন সক্রিয় • চেপে ধরে সাজান",
                                "$visibleCount/$totalCount sections active • Hold & drag to reorder"
                            ),
                            useBnDigits
                        ),
                        icon = Icons.Outlined.DashboardCustomize,
                        expanded = isSectionExpanded(SettingsSectionId.HOME_LAYOUT),
                        onToggleExpanded = { toggleSection(SettingsSectionId.HOME_LAYOUT) },
                        testTag = "settings_cat_home_layout"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "দ্রুত লেআউট প্রিসেট", "Quick Layout Presets"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = homeCustomizerCallbacks.onResetDefaults,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("settings_reset_home_ui_button")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppStrings.tr(lang, "রিসেট", "Reset"))
                            }
                        }

                        HomeLayoutPresetsRow(
                            callbacks = homeCustomizerCallbacks,
                            currentHomeUi = settings.homeUi
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "হোম সেকশন ক্রম ও দৃশ্যমানতা", "Home Feed Sections Order & Visibility"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        ReorderableHomeFeedSectionsList(
                            settings = settings,
                            callbacks = homeCustomizerCallbacks,
                            testTagPrefix = "settings_section"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "২৪-ঘণ্টা সময় ফরম্যাট", "24-Hour Time Format"),
                            subtitle = AppStrings.tr(
                                lang,
                                "১২-ঘণ্টা (AM/PM)-এর পরিবর্তে ২৪-ঘণ্টা ফরম্যাটে সময় দেখান",
                                "Show 17:45 instead of 5:45 PM"
                            ),
                            checked = settings.use24HourFormat,
                            onCheckedChange = onSetUse24HourFormat,
                            testTag = "switch_24h_format"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "টপ বার এলিমেন্টসমূহ", "Top Bar Elements"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HomeTopBarAndNavControls(
                            settings = settings,
                            callbacks = homeCustomizerCallbacks,
                            includeNavigationControls = false
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "হিরো লাইভ ওয়াক্ত কার্ড", "Hero Live Waqt Card"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HomeHeroCardControls(
                            settings = settings,
                            callbacks = homeCustomizerCallbacks
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "নামাজের কার্ড ও আকার", "Prayer Cards & Layout Geometry"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HomePrayerCardsAndGeometryControls(
                            settings = settings,
                            callbacks = homeCustomizerCallbacks
                        )
                    }
                }
            }

            // 3. Prayer Waqt Alerts & Custom Sound
            if (matches("prayer alert alarm notification sound adhan azan wake screen vibrate silent mode suspend mute pause widget home screen transparent frosted solid নামাজ এলার্ট এলার্ম নোটিফিকেশন সাউন্ড আযান ভাইব্রেট মিউট স্থগিত উইজেট স্বচ্ছ ফ্রস্টেড সলিড")) {
                item(key = "cat_prayer_alerts") {
                    val alerts = settings.prayerAlerts
                    val activeTotal = alerts.totalActiveCount
                    val soundLabel = if (
                        alerts.soundOption == PrayerAlertSoundOption.CUSTOM_FILE &&
                        alerts.customAudioName.isNotBlank()
                    ) {
                        alerts.customAudioName
                    } else {
                        alerts.soundOption.title(lang)
                    }

                    val nowMs = System.currentTimeMillis()
                    val isSuspended = alerts.isEffectivelySuspended(nowMs)
                    val summarySubtitleText = if (isSuspended) {
                        if (alerts.isTimedSuspendActive(nowMs)) {
                            val resumeTime = com.example.data.alarm.PrayerAlertScheduler.formatResumeClockTime(
                                epochMs = alerts.suspendedUntilEpochMs,
                                settings = settings,
                                nowMillis = nowMs
                            )
                            AppStrings.digits(
                                AppStrings.tr(lang, "স্থগিত • চালু হবে $resumeTime", "Suspended • Resumes $resumeTime"),
                                useBnDigits
                            )
                        } else {
                            AppStrings.tr(lang, "সব নোটিফিকেশন স্থগিত • ট্যাপে চালু করুন", "Notifications Suspended • Tap to resume")
                        }
                    } else {
                        AppStrings.digits(
                            AppStrings.tr(lang, "$activeTotal টি সক্রিয় • $soundLabel", "$activeTotal active • $soundLabel"),
                            useBnDigits
                        )
                    }

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "নামাজের ওয়াক্ত এলার্ট ও সাউন্ড", "Prayer Alerts & Custom Sound"),
                        summarySubtitle = summarySubtitleText,
                        icon = if (isSuspended) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                        expanded = isSectionExpanded(SettingsSectionId.ALERTS),
                        onToggleExpanded = { toggleSection(SettingsSectionId.ALERTS) },
                        testTag = "settings_cat_alerts"
                    ) {
                        com.example.ui.components.NotificationSuspendCard(
                            settings = settings,
                            onToggleSuspend = alertCallbacks.onToggleSuspendNotifications,
                            onSuspendWithPreset = alertCallbacks.onSuspendNotificationsWithPreset,
                            onResumeNotifications = alertCallbacks.onResumeNotifications,
                            testTagPrefix = "settings_suspend"
                        )

                        com.example.ui.components.PinPrayerWidgetCard(
                            widgetBackgroundStyle = settings.widgetBackgroundStyle,
                            onSelectWidgetStyle = onSetWidgetBackgroundStyle
                        )

                        if (!state.nextScheduledAlertSummary.isNullOrBlank() && !isSuspended) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = AppStrings.digits(state.nextScheduledAlertSummary, useBnDigits),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        val allFiveFardOn = alerts.fajrEnabled &&
                            alerts.dhuhrEnabled &&
                            alerts.asrEnabled &&
                            alerts.maghribEnabled &&
                            alerts.ishaEnabled
                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "৫ ওয়াক্ত ফরজ নামাজের এলার্ট", "All 5 Obligatory (Fard) Alerts"),
                            subtitle = AppStrings.tr(lang, "ফজর, যোহর, আসর, মাগরিব ও ইশার এলার্ট একসাথে চালু/বন্ধ", "Quickly enable or mute all 5 daily Fard alerts"),
                            checked = allFiveFardOn,
                            onCheckedChange = alertCallbacks.onSetAllFiveFardAlerts,
                            testTag = "settings_alert_all_fard"
                        )
                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "স্ক্রিন বন্ধ থাকলে ফুল-স্ক্রিন কার্ড", "Wake Screen on Lock Screen"),
                            subtitle = AppStrings.tr(lang, "ওয়াক্ত শুরু হলে লক-স্ক্রিনে ওয়াক্ত কার্ড দেখান", "Show full-screen waqt reminder when screen is locked"),
                            checked = alerts.wakeScreenWhenOff,
                            onCheckedChange = alertCallbacks.onSetWakeScreenWhenOff,
                            testTag = "settings_alert_wake_screen"
                        )
                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "ভাইব্রেশন চালু রাখুন", "Vibrate on Alert"),
                            subtitle = AppStrings.tr(lang, "এলার্টের সময় ফোন ভাইব্রেট করবে", "Haptic vibration alongside waqt alert"),
                            checked = alerts.vibrateOnAlert,
                            onCheckedChange = alertCallbacks.onSetVibrateOnAlert,
                            testTag = "settings_alert_vibrate"
                        )
                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "সাইলেন্ট মোড মান্য করুন", "Respect Device Silent Mode"),
                            subtitle = AppStrings.tr(lang, "ফোন সাইলেন্ট থাকলে সাউন্ড বাজবে না", "Suppress alert audio when phone ringer is silent"),
                            checked = alerts.respectSilentMode,
                            onCheckedChange = alertCallbacks.onSetRespectSilentMode,
                            testTag = "settings_alert_respect_silent"
                        )
                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "অ্যালার্ম অডিও চ্যানেল ব্যবহার", "Use Alarm Audio Channel"),
                            subtitle = AppStrings.tr(lang, "মিডিয়া ভলিউমের বদলে অ্যালার্ম ভলিউমে বাজবে", "Play alert tone via Alarm volume stream"),
                            checked = alerts.useAlarmAudioStream,
                            onCheckedChange = alertCallbacks.onSetUseAlarmAudioStream,
                            testTag = "settings_alert_alarm_stream"
                        )

                        Button(
                            onClick = { showAlarmsSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_prayer_alarms_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "প্রতি ওয়াক্তের অফসেট, কাস্টম আযান ও টেস্ট এলার্ট",
                                    "Per-Waqt Offsets, Custom Adhan & Test Alert"
                                )
                            )
                        }
                    }
                }
            }

            // 4. Location, Qibla & Calculation Method
            if (matches("location gps city district bangladesh qibla compass calculation method madhab hanafi shafi karachi mwl makruh high latitude fajr isha angle লোকেশন জিপিএস শহর জেলা বাংলাদেশ কিবলা কম্পাস গণনা পদ্ধতি মাজহাব হানাফি শাফেঈ মাকরূহ ফজর ইশা")) {
                item(key = "cat_location_calc") {
                    val locName = settings.location.displayLabel(lang)
                    val madhabName = AppStrings.tr(lang, settings.asrMadhab.titleBn, settings.asrMadhab.titleEn)

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "লোকেশন, কিবলা ও গণনা পদ্ধতি", "Location, Qibla & Calculation"),
                        summarySubtitle = "$locName • $madhabName",
                        icon = Icons.Outlined.Calculate,
                        expanded = isSectionExpanded(SettingsSectionId.LOCATION_CALC),
                        onToggleExpanded = { toggleSection(SettingsSectionId.LOCATION_CALC) },
                        testTag = "settings_cat_location_calc"
                    ) {
                        val tzId = settings.location.resolveTimeZone().id
                        val accText = if (settings.location.isGpsDetected && settings.location.accuracyMeters > 0f) {
                            " • GPS ±${settings.location.accuracyMeters.toInt()}m"
                        } else ""
                        val altText = if (settings.location.altitudeMeters > 0.5) {
                            " • ${settings.location.altitudeMeters.toInt()}m"
                        } else ""
                        val coordsStr = AppStrings.digits(
                            "${settings.location.formattedPreciseCoords()} • $tzId$accText$altText",
                            useBnDigits
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = locName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = coordsStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showLocationSheet = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_change_location_button")
                            ) {
                                Text(AppStrings.tr(lang, "পরিবর্তন", "Change"))
                            }
                        }

                        FilledTonalButton(
                            onClick = onOpenQiblaCompass,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_open_qibla_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Explore,
                                contentDescription = AppStrings.tr(lang, "কিবলা কম্পাস", "Qibla Compass"),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppStrings.tr(lang, "লাইভ কিবলা কম্পাস খুলুন", "Open Live Qibla Compass"))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        val isBangladeshStandard = settings.calculationMethod == CalculationMethod.KARACHI &&
                            settings.asrMadhab == AsrMadhab.HANAFI &&
                            settings.forbiddenBufferMinutes == 15

                        Button(
                            onClick = onApplyBangladeshPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_bd_preset_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isBangladeshStandard) Icons.Filled.CheckCircle else Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBangladeshStandard) {
                                    AppStrings.tr(lang, "বাংলাদেশ স্ট্যান্ডার্ড (ই.ফা.বা.) সক্রিয়", "Bangladesh Standard (IFB / Hanafi) Active")
                                } else {
                                    AppStrings.tr(lang, "বাংলাদেশ স্ট্যান্ডার্ড (ই.ফা.বা.) সেট করুন", "Apply Bangladesh Standard (IFB / Hanafi)")
                                }
                            )
                        }

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "শুধুমাত্র মাকরূহমুক্ত (উত্তম) ওয়াক্ত দেখান", "Only Show Proper Salah Times (Exclude Makruh)"),
                            subtitle = AppStrings.tr(
                                lang,
                                "আসর ও ইশার কার্ডে মাকরূহ সময় বাদ দিয়ে শুধুমাত্র উত্তম শেষ সময় দেখান",
                                "Show only Makruh-free end times for Asr and Isha"
                            ),
                            checked = settings.onlyProperSalahTimes,
                            onCheckedChange = onSetOnlyProperSalahTimes,
                            testTag = "switch_only_proper_salah_times"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "আসরের ওয়াক্ত গণনা (মাজহাব)", "Asr Juristic Method (Madhab)"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        AsrMadhab.entries.forEach { madhab ->
                            val selected = settings.asrMadhab == madhab
                            AdaptiveDesignSurface(
                                onClick = { onSelectAsrMadhab(madhab) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("madhab_option_${madhab.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                tone = if (selected) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.SUBTLE,
                                accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { onSelectAsrMadhab(madhab) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AppStrings.tr(lang, madhab.titleBn, madhab.titleEn),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = AppStrings.tr(lang, madhab.subtitleBn, madhab.subtitleEn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "ফজর ও ইশার কোণ নির্ধারণ কর্তৃপক্ষ", "Fajr & Isha Calculation Authority"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        CalculationMethod.entries.forEach { method ->
                            val selected = settings.calculationMethod == method
                            AdaptiveDesignSurface(
                                onClick = { onSelectCalculationMethod(method) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("method_option_${method.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                tone = if (selected) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.SUBTLE,
                                accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { onSelectCalculationMethod(method) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = method.title(lang),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = AppStrings.digits(method.subtitle(lang), useBnDigits),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (settings.calculationMethod == CalculationMethod.CUSTOM) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val fajrLabel = AppStrings.digits(String.format(Locale.US, "%.1f°", settings.customFajrAngle), useBnDigits)
                                Text(
                                    text = AppStrings.tr(lang, "কাস্টম ফজর কোণ: $fajrLabel", "Custom Fajr Angle: $fajrLabel"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                AdaptiveSlider(
                                    value = settings.customFajrAngle.toFloat(),
                                    onValueChange = { v ->
                                        val rounded = (v * 2f).roundToInt() / 2.0
                                        onUpdateCustomAngles(rounded, settings.customIshaAngle)
                                    },
                                    valueRange = 12f..22f,
                                    steps = 19
                                )
                                val ishaLabel = AppStrings.digits(String.format(Locale.US, "%.1f°", settings.customIshaAngle), useBnDigits)
                                Text(
                                    text = AppStrings.tr(lang, "কাস্টম ইশা কোণ: $ishaLabel", "Custom Isha Angle: $ishaLabel"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                AdaptiveSlider(
                                    value = settings.customIshaAngle.toFloat(),
                                    onValueChange = { v ->
                                        val rounded = (v * 2f).roundToInt() / 2.0
                                        onUpdateCustomAngles(settings.customFajrAngle, rounded)
                                    },
                                    valueRange = 12f..22f,
                                    steps = 19
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = AppStrings.tr(lang, "উচ্চ অক্ষাংশ নিয়ম (High Latitude Rule)", "High Latitude Rule"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HighLatitudeRule.entries.forEach { rule ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.highLatitudeRule == rule,
                                    onClick = { onSelectHighLatitudeRule(rule) }
                                )
                                Text(
                                    text = AppStrings.tr(lang, rule.titleBn, rule.titleEn),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // 5. Time Adjustments, Hijri & Buffers
            if (matches("time adjustment offset hijri moon sahri forbidden buffer minute fajr dhuhr asr maghrib isha সময় সমন্বয় অফসেট হিজরি চাঁদ সাহরি নিষিদ্ধ মিনিট ফজর যোহর আসর মাগরিব ইশা")) {
                item(key = "cat_time_offsets") {
                    val hijriStr = if (settings.hijriDayOffset > 0) "+${settings.hijriDayOffset}" else "${settings.hijriDayOffset}"

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "সময় সমন্বয় ও সতর্কতামূলক ব্যবধান", "Time Adjustments & Buffers"),
                        summarySubtitle = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "হিজরি $hijriStr দিন • সাহরী ${settings.sahriWarningMinutes}মি • নিষিদ্ধ ${settings.forbiddenBufferMinutes}মি",
                                "Hijri ${hijriStr}d • Sahri ${settings.sahriWarningMinutes}m • Forbidden ${settings.forbiddenBufferMinutes}m"
                            ),
                            useBnDigits
                        ),
                        icon = Icons.Outlined.Tune,
                        expanded = isSectionExpanded(SettingsSectionId.TIME_OFFSETS),
                        onToggleExpanded = { toggleSection(SettingsSectionId.TIME_OFFSETS) },
                        testTag = "settings_cat_time_offsets"
                    ) {
                        SettingsStepperRow(
                            title = AppStrings.tr(lang, "হিজরি তারিখ সমন্বয় (চাঁদ দেখা)", "Hijri Date Offset (Moon Sighting)"),
                            subtitle = AppStrings.tr(lang, "-২ থেকে +২ দিন পর্যন্ত সমন্বয়", "Adjust Hijri date from -2 to +2 days"),
                            valueText = AppStrings.digits(hijriStr, useBnDigits) + " " + AppStrings.tr(lang, "দিন", "d"),
                            onDecrement = { onUpdateHijriOffset(settings.hijriDayOffset - 1) },
                            onIncrement = { onUpdateHijriOffset(settings.hijriDayOffset + 1) },
                            testTagPrefix = "stepper_hijri"
                        )

                        SettingsStepperRow(
                            title = AppStrings.tr(lang, "সাহরীর সতর্কতামূলক ব্যবধান", "Sahri Precaution Margin"),
                            subtitle = AppStrings.tr(
                                lang,
                                "সুবহে সাদিকের কত মিনিট আগে সাহরীর শেষ সময় দেখাবে",
                                "Minutes before Fajr to display as Sahri Last Time"
                            ),
                            valueText = "${AppStrings.number(settings.sahriWarningMinutes, useBnDigits)} ${AppStrings.tr(lang, "মি.", "min")}",
                            onDecrement = { onUpdateSahriWarningMinutes(settings.sahriWarningMinutes - 1) },
                            onIncrement = { onUpdateSahriWarningMinutes(settings.sahriWarningMinutes + 1) },
                            testTagPrefix = "stepper_sahri"
                        )

                        SettingsStepperRow(
                            title = AppStrings.tr(lang, "সূর্যোদয় ও সূর্যাস্তের নিষিদ্ধ সময়কাল", "Sunrise & Sunset Forbidden Duration"),
                            subtitle = AppStrings.tr(lang, "বাংলাদেশের স্ট্যান্ডার্ড হলো ১৫ মিনিট", "Standard duration in Bangladesh is 15 minutes"),
                            valueText = "${AppStrings.number(settings.forbiddenBufferMinutes, useBnDigits)} ${AppStrings.tr(lang, "মি.", "min")}",
                            onDecrement = { onUpdateForbiddenBufferMinutes(settings.forbiddenBufferMinutes - 1) },
                            onIncrement = { onUpdateForbiddenBufferMinutes(settings.forbiddenBufferMinutes + 1) },
                            testTagPrefix = "stepper_forbidden"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "প্রতি ওয়াক্তের ম্যানুয়াল মিনিট সমন্বয়", "Per-Waqt Minute Offsets (-15 to +15m)"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onResetAllMinuteOffsets,
                                modifier = Modifier.testTag("reset_minute_offsets_button")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppStrings.tr(lang, "রিসেট", "Reset"))
                            }
                        }

                        PrayerName.entries.forEach { prayer ->
                            val curOffset = settings.waqtOffsets.forPrayer(prayer)
                            val signStr = if (curOffset > 0) "+$curOffset" else "$curOffset"
                            SettingsStepperRow(
                                title = "${prayer.title(lang)} (${prayer.arabicTitle})",
                                subtitle = null,
                                valueText = "${AppStrings.digits(signStr, useBnDigits)} ${AppStrings.tr(lang, "মি.", "m")}",
                                onDecrement = { onUpdatePrayerMinuteOffset(prayer, curOffset - 1) },
                                onIncrement = { onUpdatePrayerMinuteOffset(prayer, curOffset + 1) },
                                testTagPrefix = "offset_${prayer.id.lowercase()}"
                            )
                        }
                    }
                }
            }

            // 6. Amal Tracker, Streak Goals, Period Mode & Custom Amals Manager
            if (matches("amal tracker streak goal minimum fard period excused hayd custom add edit delete deeds adhkar আমল ট্র্যাকার স্ট্রিক লক্ষ্য ফরজ পিরিয়ড কাস্টম যিকির নেক আমল")) {
                item(key = "cat_amal_tracker") {
                    val catalogSize = settings.amalsCatalog.size
                    val periodLabel = if (settings.isPeriodModeActive) {
                        AppStrings.tr(lang, " • পিরিয়ড মোড চালু", " • Period Mode On")
                    } else ""

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "আমল ট্র্যাকার, স্ট্রিক ও কাস্টম আমল", "Amal Tracker, Streak & Custom Amals"),
                        summarySubtitle = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "$catalogSize টি আমল • লক্ষ্য: ${settings.minFardForStreak} ফরজ + ${settings.minAmalsForStreak} আমল$periodLabel",
                                "$catalogSize Amals • Min ${settings.minFardForStreak} Fard + ${settings.minAmalsForStreak} Amal$periodLabel"
                            ),
                            useBnDigits
                        ),
                        icon = Icons.Outlined.Spa,
                        expanded = isSectionExpanded(SettingsSectionId.AMAL_STREAK),
                        onToggleExpanded = { toggleSection(SettingsSectionId.AMAL_STREAK) },
                        testTag = "settings_cat_amal"
                    ) {
                        StreakBareMinimumGoalCard(
                            summary = state.amalSummary,
                            onUpdateGoal = amalTrackerCallbacks.onUpdateStreakMinimumGoal
                        )

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "নারীদের পিরিয়ড / ওজর (মাফ) মোড", "Women's Period / Excused Mode"),
                            subtitle = AppStrings.tr(
                                lang,
                                "চালু থাকলে প্রতিদিন স্বয়ংক্রিয়ভাবে মাফ হিসেবে গণ্য হয়ে স্ট্রিক সুরক্ষিত থাকবে",
                                "Auto-marks each day excused while active so your Salah streak never breaks"
                            ),
                            checked = settings.isPeriodModeActive,
                            onCheckedChange = amalTrackerCallbacks.onSetPeriodModeActive,
                            testTag = "settings_switch_period_mode"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        AmalCatalogManagerSection(
                            catalog = settings.amalsCatalog,
                            onUpsertAmal = amalTrackerCallbacks.onUpsertAmal,
                            onDeleteAmal = amalTrackerCallbacks.onDeleteAmal,
                            onResetAmals = amalTrackerCallbacks.onResetAmals
                        )
                    }
                }
            }

            // 7. Qur'an Display & Audio Engine
            if (matches("quran arabic font script size audio exoplayer crossfade gapless verse recitation কুরআন আরবি ফন্ট সাইজ অডিও তিলাওয়াত ক্রসফেড আয়াত")) {
                item(key = "cat_quran_audio") {
                    val fontSpInt = settings.arabicFontSizeSp.roundToInt()
                    val crossfadeBadge = if (settings.quranCrossfadeMs <= 0) {
                        AppStrings.tr(lang, "গ্যাপলেস (০ms)", "Gapless (0ms)")
                    } else {
                        AppStrings.digits(
                            AppStrings.tr(lang, "ক্রসফেড ${settings.quranCrossfadeMs}ms", "Crossfade ${settings.quranCrossfadeMs}ms"),
                            useBnDigits
                        )
                    }

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "কুরআন ফন্ট ও অডিও ইঞ্জিন", "Qur'an Script & Audio Engine"),
                        summarySubtitle = AppStrings.digits(
                            AppStrings.tr(lang, "আরবি $fontSpInt sp • $crossfadeBadge", "Arabic ${fontSpInt}sp • $crossfadeBadge"),
                            useBnDigits
                        ),
                        icon = Icons.Outlined.AutoStories,
                        expanded = isSectionExpanded(SettingsSectionId.QURAN_AUDIO),
                        onToggleExpanded = { toggleSection(SettingsSectionId.QURAN_AUDIO) },
                        testTag = "settings_cat_quran_audio"
                    ) {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "কুরআন আরবি ফন্ট সাইজ: ${AppStrings.number(fontSpInt, useBnDigits)} sp",
                                "Qur'an Arabic Script Size: $fontSpInt sp"
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        AdaptiveSlider(
                            value = settings.arabicFontSizeSp,
                            onValueChange = onSetArabicFontSize,
                            valueRange = 20f..42f,
                            steps = 10,
                            modifier = Modifier.testTag("settings_arabic_font_slider")
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.tr(lang, "আয়াত ট্রানজিশন ক্রসফেড (ExoPlayer)", "Verse Transition Crossfade (ExoPlayer)"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (settings.quranCrossfadeMs <= 0) {
                                        AppStrings.tr(lang, "জিরো-ল্যাটেন্সি গ্যাপলেস প্রি-বাফারিং সক্রিয় (ডিফল্ট)।", "Zero-latency Media3 gapless pre-buffering active.")
                                    } else {
                                        AppStrings.digits(
                                            AppStrings.tr(lang, "${settings.quranCrossfadeMs}ms সম-শক্তি ক্রসফেড চালু।", "${settings.quranCrossfadeMs}ms equal-power crossfade enabled."),
                                            useBnDigits
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AdaptiveSlider(
                            value = settings.quranCrossfadeMs.toFloat(),
                            onValueChange = { raw ->
                                val snapped = (raw / 50f).roundToInt() * 50
                                onSetQuranCrossfadeMs(snapped.coerceIn(0, 800))
                            },
                            valueRange = 0f..800f,
                            steps = 15,
                            modifier = Modifier.testTag("settings_quran_crossfade_slider")
                        )
                    }
                }
            }

            // 8. Language & Numerals
            if (matches("language bangla bengali english digits numerals ভাষা বাংলা ইংরেজি সংখ্যা অঙ্ক")) {
                item(key = "cat_language") {
                    val digitsSummary = if (settings.useBanglaDigits) {
                        AppStrings.tr(lang, "বাংলা সংখ্যা (০-৯)", "Bangla Digits (০-৯)")
                    } else {
                        AppStrings.tr(lang, "ইংরেজি সংখ্যা (0-9)", "Latin Digits (0-9)")
                    }

                    ExpandableSettingsCategoryCard(
                        title = AppStrings.tr(lang, "ভাষা ও সংখ্যা (Language & Numerals)", "Language & Numerals"),
                        summarySubtitle = "${settings.appLanguage.nativeLabel} • $digitsSummary",
                        icon = Icons.Outlined.Language,
                        expanded = isSectionExpanded(SettingsSectionId.LANGUAGE),
                        onToggleExpanded = { toggleSection(SettingsSectionId.LANGUAGE) },
                        testTag = "settings_cat_language"
                    ) {
                        val languages = AppLanguage.entries
                        AdaptiveSegmentedControl(
                            items = languages.map { it.nativeLabel },
                            selectedIndex = languages.indexOf(settings.appLanguage).coerceAtLeast(0),
                            onSelect = { idx -> onSetLanguage(languages[idx]) },
                            testTagPrefix = "settings_lang"
                        )

                        SettingsSwitchRow(
                            title = AppStrings.tr(lang, "বাংলা সংখ্যা ব্যবহার করুন (০-৯)", "Use Bangla Numerals (০-৯)"),
                            subtitle = AppStrings.tr(
                                lang,
                                "নামাজের সময়, কাউন্টডাউন এবং তাসবিহ গণনায় বাংলা সংখ্যা দেখান",
                                "Display prayer timings, countdowns, and Tasbih counters in Bengali digits"
                            ),
                            checked = settings.useBanglaDigits,
                            onCheckedChange = onSetUseBanglaDigits,
                            testTag = "switch_bangla_digits"
                        )
                    }
                }
            }

            // 9. Re-run Guided Setup Wizard
            if (matches("setup wizard onboarding first time reset guide সেটআপ উইজার্ড প্রাথমিক")) {
                item(key = "cat_setup_wizard") {
                    AdaptiveDesignSurface(
                        onClick = onOpenSetupWizard,
                        shape = RoundedCornerShape(22.dp),
                        tone = SurfaceTone.SUBTLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_rerun_setup_wizard")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "প্রাথমিক সেটআপ উইজার্ড পুনরায় চালু করুন",
                                        "Re-run First-Time Setup Wizard"
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "গুগল সাইন-ইন, লোকেশন, ফিকহ, ৪ মাকরূহ এলার্ট ও থিম ধাপে ধাপে সেট করুন",
                                        "Walk through Google Sign-In, location, fiqh, 4 Makruh alerts & theme step by step"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
