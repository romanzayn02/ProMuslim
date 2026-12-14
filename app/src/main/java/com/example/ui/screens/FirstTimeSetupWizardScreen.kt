package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.alarm.PrayerTonePreviewPlayer
import com.example.data.permissions.AppPermissionsHelper
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppColorPalette
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DesignStyle
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.ThemePreference
import com.example.domain.model.WidgetBackgroundStyle
import com.example.ui.components.ColorPaletteSwatchChip
import com.example.ui.components.GoogleUserAvatar
import com.example.ui.components.LocationPickerBottomSheet
import com.example.ui.components.PinPrayerWidgetCard
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.TurnOnDeviceLocationDialog
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveInfoBadgePill
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.AtmosphereBackdrop
import com.example.ui.theme.DesignStylePreviewCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.PrayerAtmosphere
import com.example.ui.theme.ProMuslimMotion
import com.example.ui.theme.SectionAccentHeader
import com.example.ui.theme.SurfaceTone
import com.example.ui.viewmodel.CloudAccountUiState
import com.example.ui.viewmodel.CloudSyncStatus
import com.example.ui.viewmodel.PrayerAlertUiCallbacks
import com.example.ui.viewmodel.PrayerDashboardUiState

private const val WIZARD_PAGE_COUNT = 4

@Composable
fun FirstTimeSetupWizardScreen(
    state: PrayerDashboardUiState,
    cloudAccountState: CloudAccountUiState,
    onSignInWithGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetUseBanglaDigits: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDetectGpsLocation: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onCitySearchQueryChange: (String) -> Unit,
    onDismissLocationPrompt: () -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectAsrMadhab: (AsrMadhab) -> Unit,
    onSetUse24HourFormat: (Boolean) -> Unit,
    onSetOnlyProperSalahTimes: (Boolean) -> Unit,
    alertCallbacks: PrayerAlertUiCallbacks,
    onSetThemePreference: (ThemePreference) -> Unit,
    onSetDesignStyle: (DesignStyle) -> Unit,
    onSetColorPalette: (AppColorPalette) -> Unit,
    onSetWidgetBackgroundStyle: (WidgetBackgroundStyle) -> Unit,
    onCompleteSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = state.settings
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var showLocationSheet by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            alertCallbacks.onStopPreview()
        }
    }

    BackHandler(enabled = currentPage > 0) {
        alertCallbacks.onStopPreview()
        currentPage = (currentPage - 1).coerceAtLeast(0)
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

    val totalDisplayStep = currentPage + 2 // Step 1 was Permissions Gate; Steps 2..5 are Wizard
    val stepFraction by animateFloatAsState(
        targetValue = totalDisplayStep / 5f,
        animationSpec = tween(durationMillis = 280),
        label = "setupStepProgress"
    )

    AtmosphereBackdrop(
        atmosphere = PrayerAtmosphere.FAJR_DAWN,
        modifier = modifier
            .fillMaxSize()
            .testTag("first_time_setup_wizard_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Header: Step Progress + Language Switch
                SetupWizardHeader(
                    currentStepIndex = currentPage,
                    totalDisplayStep = totalDisplayStep,
                    stepFraction = stepFraction,
                    lang = lang,
                    useBnDigits = useBnDigits,
                    onToggleLanguage = onToggleLanguage
                )

                // Wizard Pages
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = currentPage,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally(ProMuslimMotion.intOffsetExpressive) { width ->
                                if (forward) (width * 0.28f).toInt() else -(width * 0.28f).toInt()
                            } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(ProMuslimMotion.intOffsetExpressive) { width ->
                                if (forward) -(width * 0.22f).toInt() else (width * 0.22f).toInt()
                            } + fadeOut(tween(150)))
                        },
                        label = "setupWizardPageTransition"
                    ) { page ->
                        when (page) {
                            0 -> GoogleSignInSetupPage(
                                settings = settings,
                                cloudAccountState = cloudAccountState,
                                onSetLanguage = onSetLanguage,
                                onSetUseBanglaDigits = onSetUseBanglaDigits,
                                onSignInWithGoogle = onSignInWithGoogle,
                                onSyncNow = onSyncNow,
                                onSignOut = onSignOut,
                                onSkipAsGuest = { currentPage = 1 },
                                onQuickEnterAfterRestore = onCompleteSetup
                            )

                            1 -> LocationAndFiqhSetupPage(
                                state = state,
                                onDetectGpsLocation = onDetectGpsLocation,
                                onOpenCityPicker = { showLocationSheet = true },
                                onSelectAsrMadhab = onSelectAsrMadhab,
                                onSelectCalculationMethod = onSelectCalculationMethod,
                                onSetUse24HourFormat = onSetUse24HourFormat,
                                onSetOnlyProperSalahTimes = onSetOnlyProperSalahTimes
                            )

                            2 -> AlertsAndMakruhSetupPage(
                                settings = settings,
                                alertCallbacks = alertCallbacks
                            )

                            else -> ThemeAndWidgetSetupPage(
                                settings = settings,
                                onSetThemePreference = onSetThemePreference,
                                onSetDesignStyle = onSetDesignStyle,
                                onSetColorPalette = onSetColorPalette,
                                onSetWidgetBackgroundStyle = onSetWidgetBackgroundStyle
                            )
                        }
                    }
                }

                // Persistent Bottom Bar
                SetupWizardBottomBar(
                    currentPage = currentPage,
                    lang = lang,
                    onBack = {
                        alertCallbacks.onStopPreview()
                        currentPage = (currentPage - 1).coerceAtLeast(0)
                    },
                    onSkip = {
                        alertCallbacks.onStopPreview()
                        if (currentPage < WIZARD_PAGE_COUNT - 1) {
                            currentPage += 1
                        } else {
                            onCompleteSetup()
                        }
                    },
                    onNext = {
                        alertCallbacks.onStopPreview()
                        if (currentPage < WIZARD_PAGE_COUNT - 1) {
                            currentPage += 1
                        } else {
                            onCompleteSetup()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SetupWizardHeader(
    currentStepIndex: Int,
    totalDisplayStep: Int,
    stepFraction: Float,
    lang: AppLanguage,
    useBnDigits: Boolean,
    onToggleLanguage: () -> Unit
) {
    val stepTitle = when (currentStepIndex) {
        0 -> AppStrings.tr(lang, "ভাষা ও গুগল ব্যাকআপ", "Language & Cloud Restore")
        1 -> AppStrings.tr(lang, "লোকেশন ও ফিকহ নির্ধারণ", "Location & Prayer Fiqh")
        2 -> AppStrings.tr(lang, "সালাত ও ৪ মাকরূহ এলার্ট", "Salah & 4 Makruh Alerts")
        else -> AppStrings.tr(lang, "থিম, ডিজাইন ও উইজেট", "Theme, Style & Widget")
    }
    val stepLabel = AppStrings.digits(
        AppStrings.tr(lang, "ধাপ $totalDisplayStep / ৫", "Step $totalDisplayStep of 5"),
        useBnDigits
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("setup_language_toggle")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (lang == AppLanguage.BANGLA) "EN" else "বাং",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LinearProgressIndicator(
            progress = { stepFraction },
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until 5) {
                val active = i <= totalDisplayStep - 1
                val dotColor by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    label = "wizardStepDot_$i"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun GoogleSignInSetupPage(
    settings: com.example.data.local.UserSettingsSnapshot,
    cloudAccountState: CloudAccountUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetUseBanglaDigits: (Boolean) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onSkipAsGuest: () -> Unit,
    onQuickEnterAfterRestore: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionAccentHeader(
                        title = AppStrings.tr(lang, "অ্যাপের ভাষা ও সংখ্যা", "App Language & Numerals")
                    )
                    val languages = AppLanguage.entries
                    AdaptiveSegmentedControl(
                        items = languages.map { it.nativeLabel },
                        selectedIndex = languages.indexOf(settings.appLanguage).coerceAtLeast(0),
                        onSelect = { idx -> onSetLanguage(languages[idx]) },
                        testTagPrefix = "setup_lang"
                    )
                    SettingsSwitchRow(
                        title = AppStrings.tr(lang, "বাংলা সংখ্যা ব্যবহার করুন (০-৯)", "Use Bangla Numerals (০-৯)"),
                        subtitle = AppStrings.tr(
                            lang,
                            "ওয়াক্ত, কাউন্টডাউন ও হিজরি তারিখে বাংলা সংখ্যা দেখান",
                            "Show Bangla digits in prayer times and countdowns"
                        ),
                        checked = settings.useBanglaDigits,
                        onCheckedChange = onSetUseBanglaDigits,
                        testTag = "setup_switch_bangla_digits"
                    )
                }
            }
        }

        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(24.dp),
                tone = SurfaceTone.ELEVATED,
                accentBorderColor = if (cloudAccountState.isSignedIn) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!cloudAccountState.isSignedIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "আগের ব্যাকআপ রিস্টোর ও ক্লাউড সিঙ্ক",
                                        "Restore Cloud Backup & Sync"
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "ঐচ্ছিক — সাইন ইন ছাড়াই ব্যবহার করা যাবে",
                                        "Optional — skip anytime and use offline"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            text = AppStrings.tr(
                                lang,
                                "আগে Google দিয়ে সাইন-ইন করে থাকলে এখনই আপনার নামাজ-আমল স্ট্রিক, বুকমার্ক, লোকেশন ও সব সেটিংস স্বয়ংক্রিয়ভাবে রিস্টোর হবে।",
                                "Sign in with Google to automatically restore your saved location, Salah & Amal streaks, Qur'an bookmarks, alerts, and theme across devices."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!cloudAccountState.authError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = cloudAccountState.authError,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !cloudAccountState.isSigningIn,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("setup_google_sign_in_button")
                        ) {
                            if (cloudAccountState.isSigningIn) {
                                AdaptiveLoadingIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AppStrings.tr(lang, "Google সাইন-ইন হচ্ছে…", "Signing in with Google…"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AppStrings.tr(lang, "Google দিয়ে সাইন-ইন করুন", "Sign in with Google"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSkipAsGuest,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("setup_skip_google_button")
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "গেস্ট হিসেবে চালিয়ে যান", "Continue as Guest"),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GoogleUserAvatar(
                                photoUrl = cloudAccountState.photoUrl,
                                displayName = cloudAccountState.displayName,
                                size = 50.dp,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                borderWidth = 1.6.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cloudAccountState.displayName.ifBlank {
                                        AppStrings.tr(lang, "প্রো মুসলিম ব্যবহারকারী", "Pro Muslim User")
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cloudAccountState.email.isNotBlank()) {
                                    Text(
                                        text = cloudAccountState.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        when (val status = cloudAccountState.status) {
                            CloudSyncStatus.Syncing -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AdaptiveLoadingIndicator(modifier = Modifier.size(18.dp))
                                        Text(
                                            text = AppStrings.tr(
                                                lang,
                                                "Google ক্লাউড থেকে ব্যাকআপ রিস্টোর হচ্ছে…",
                                                "Restoring settings & streaks from Google Cloud…"
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }

                            is CloudSyncStatus.Synced -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = AppStrings.digits(
                                                AppStrings.tr(
                                                    lang,
                                                    "ক্লাউড সিঙ্ক সম্পন্ন • ${status.syncedLogsCount} দিন আমল • ${status.syncedBookmarksCount} বুকমার্ক",
                                                    "Cloud Synced • ${status.syncedLogsCount} days logged • ${status.syncedBookmarksCount} bookmarks"
                                                ),
                                                useBnDigits
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }

                            is CloudSyncStatus.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = status.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppStrings.tr(lang, "এখনই সিঙ্ক", "Sync Now"))
                            }
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(AppStrings.tr(lang, "সাইন-আউট", "Sign Out"))
                            }
                        }

                        Button(
                            onClick = onQuickEnterAfterRestore,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("setup_quick_enter_restored_button")
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "রিস্টোর করা অবস্থায় সরাসরি প্রবেশ করুন", "Enter App With Restored Setup"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationAndFiqhSetupPage(
    state: PrayerDashboardUiState,
    onDetectGpsLocation: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onSelectAsrMadhab: (AsrMadhab) -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSetUse24HourFormat: (Boolean) -> Unit,
    onSetOnlyProperSalahTimes: (Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val settings = state.settings
    val featuredMethods = listOf(
        CalculationMethod.KARACHI,
        CalculationMethod.ISLAMIC_FOUNDATION_BD,
        CalculationMethod.MWL,
        CalculationMethod.UMM_AL_QURA,
        CalculationMethod.ISNA
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Location Card
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.ELEVATED,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionAccentHeader(
                        title = AppStrings.tr(lang, "আপনার অবস্থান (লোকেশন)", "Your Prayer Location")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (settings.location.isGpsDetected) Icons.Outlined.GpsFixed else Icons.Outlined.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.location.displayLabel(lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.digits(
                                    "${settings.location.formattedPreciseCoords()} • ${settings.location.resolveTimeZone().id}",
                                    useBnDigits
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.locationMessage.isNullOrBlank()) {
                        Text(
                            text = AppStrings.digits(state.locationMessage, useBnDigits),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onDetectGpsLocation,
                            enabled = !state.isDetectingGps,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_detect_gps_button")
                        ) {
                            if (state.isDetectingGps) {
                                AdaptiveLoadingIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.tr(lang, "অটো GPS", "Auto GPS"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenCityPicker,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_pick_city_button")
                        ) {
                            Icon(Icons.Outlined.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.tr(lang, "জেলা বাছাই", "Pick City"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Asr Madhab + Calculation Authority
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionAccentHeader(
                        title = AppStrings.tr(lang, "আসরের মাজহাব ও গণনা পদ্ধতি", "Asr Madhab & Calculation Authority")
                    )

                    val madhabs = AsrMadhab.entries
                    AdaptiveSegmentedControl(
                        items = madhabs.map { AppStrings.tr(lang, it.titleBn, it.titleEn) },
                        selectedIndex = madhabs.indexOf(settings.asrMadhab).coerceAtLeast(0),
                        onSelect = { idx -> onSelectAsrMadhab(madhabs[idx]) },
                        testTagPrefix = "setup_madhab"
                    )
                    Text(
                        text = AppStrings.tr(lang, settings.asrMadhab.subtitleBn, settings.asrMadhab.subtitleEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    featuredMethods.forEach { method ->
                        val selected = settings.calculationMethod == method
                        AdaptiveDesignSurface(
                            onClick = { onSelectCalculationMethod(method) },
                            shape = RoundedCornerShape(16.dp),
                            tone = if (selected) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.SUBTLE,
                            accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_method_${method.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectCalculationMethod(method) }
                                )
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SettingsSwitchRow(
                        title = AppStrings.tr(lang, "শুধুমাত্র মাকরূহমুক্ত (উত্তম) ওয়াক্ত দেখান", "Only Proper Salah Times (Exclude Makruh)"),
                        subtitle = AppStrings.tr(
                            lang,
                            "আসর ও ইশার কার্ডে মাকরূহ সময় বাদ দিয়ে শুধুমাত্র উত্তম শেষ সময় দেখান",
                            "Show only Makruh-free end times for Asr and Isha cards"
                        ),
                        checked = settings.onlyProperSalahTimes,
                        onCheckedChange = onSetOnlyProperSalahTimes,
                        testTag = "setup_switch_proper_only"
                    )

                    SettingsSwitchRow(
                        title = AppStrings.tr(lang, "২৪-ঘণ্টা সময় ফরম্যাট", "24-Hour Clock Format"),
                        subtitle = AppStrings.tr(
                            lang,
                            "AM/PM এর বদলে ২৪ ঘণ্টার সময় প্রদর্শন",
                            "Display prayer timings in 24-hour format instead of AM/PM"
                        ),
                        checked = settings.use24HourFormat,
                        onCheckedChange = onSetUse24HourFormat,
                        testTag = "setup_switch_24h"
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertsAndMakruhSetupPage(
    settings: com.example.data.local.UserSettingsSnapshot,
    alertCallbacks: PrayerAlertUiCallbacks
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val alerts = settings.prayerAlerts
    val isPreviewPlaying by PrayerTonePreviewPlayer.isPreviewPlaying.collectAsStateWithLifecycle()

    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            alertCallbacks.onImportCustomAudioUri(uri)
        }
    }

    val fardAndOptionalTargets = listOf(
        PrayerAlertTarget.FAJR,
        PrayerAlertTarget.FAJR_END,
        PrayerAlertTarget.DHUHR,
        PrayerAlertTarget.ASR,
        PrayerAlertTarget.MAGHRIB,
        PrayerAlertTarget.ISHA
    )
    val makruhTargets = PrayerAlertTarget.fourMakruh

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "৫ ওয়াক্ত ফরজ সালাত এবং ৪টি নিষিদ্ধ (মাকরূহ) সময়ের রিমাইন্ডার ডিফল্টভাবে চালু রাখা হয়েছে — প্রয়োজনমতো পরিবর্তন করুন।",
                            "All 5 Daily Fard prayers and all 4 Makruh/Forbidden alerts are pre-enabled by default — customize freely below."
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        }

        // Master Toggles: 5 Fard & 4 Makruh
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.ELEVATED,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val allFiveOn = alerts.activeFardCount == 5
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(lang, "সকল ৫ ওয়াক্ত ফরজ নামাজের এলার্ট", "All 5 Daily Fard Salah Alerts"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.digits(
                                    AppStrings.tr(lang, "সক্রিয়: ${alerts.activeFardCount}/৫ ওয়াক্ত", "Active: ${alerts.activeFardCount}/5 prayers"),
                                    useBnDigits
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        AdaptiveSwitch(
                            checked = allFiveOn,
                            onCheckedChange = alertCallbacks.onSetAllFiveFardAlerts,
                            modifier = Modifier.testTag("setup_switch_all_5_fard")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    val allFourMakruhOn = alerts.activeMakruhCount == 4
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(lang, "সকল ৪টি মাকরূহ / নিষিদ্ধ সময়", "All 4 Makruh / Forbidden Windows"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = AppStrings.digits(
                                    AppStrings.tr(
                                        lang,
                                        "সক্রিয়: ${alerts.activeMakruhCount}/৪ (সূর্যোদয়, যাওয়াল, সূর্যাস্ত, মধ্যরাত)",
                                        "Active: ${alerts.activeMakruhCount}/4 (Sunrise, Zawal, Sunset, Midnight)"
                                    ),
                                    useBnDigits
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = allFourMakruhOn,
                            onCheckedChange = alertCallbacks.onSetAllFourMakruhAlerts,
                            modifier = Modifier.testTag("setup_switch_all_4_makruh")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.tr(lang, "রমজানে সাহরীর এলার্ট স্বয়ংক্রিয় চালু", "Auto-Enable Sahri Alert in Ramadan"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "রমজান শুরু হলে সাহরীর সতর্কতা স্বয়ংক্রিয়ভাবে চালু থাকবে",
                                    "Automatically arms Sahri alerts during Ramadan (off the rest of the year)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = alerts.autoEnableSahriInRamadan,
                            onCheckedChange = alertCallbacks.onSetAutoEnableSahriInRamadan,
                            modifier = Modifier.testTag("setup_switch_auto_sahri_ramadan")
                        )
                    }
                }
            }
        }

        // Individual 4 Makruh Toggles Card
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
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
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = AppStrings.tr(lang, "৪টি নিষিদ্ধ ও মাকরূহ সময়ের তালিকা", "4 Makruh & Forbidden Time Alerts"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    makruhTargets.forEachIndexed { idx, target ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        val subtitle = when (target) {
                            PrayerAlertTarget.SUNRISE_MAKRUH -> AppStrings.tr(
                                lang,
                                "সূর্যোদয়ের নিষিদ্ধ সময় শুরু হলে সতর্কতা",
                                "Alert when Sunrise forbidden window starts"
                            )
                            PrayerAlertTarget.ZAWAL_MAKRUH -> AppStrings.tr(
                                lang,
                                "দ্বিপ্রহর যাওয়ালের নিষিদ্ধ সময় শুরু হলে সতর্কতা",
                                "Alert when Midday Zawal forbidden window starts"
                            )
                            PrayerAlertTarget.ASR_MAKRUH -> AppStrings.tr(
                                lang,
                                "সূর্যাস্তের পূর্ববর্তী আসর মাকরূহ শুরুতে",
                                "Alert when pre-sunset Asr Makruh window begins"
                            )
                            PrayerAlertTarget.ISHA_MAKRUH -> AppStrings.tr(
                                lang,
                                "ইসলামি মধ্যরাত (ইশা মাকরূহ) শুরুতে",
                                "Alert at Islamic Midnight (Isha Makruh start)"
                            )
                            else -> ""
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                Text(
                                    text = "${target.title(lang)}  •  ${target.arabicTitle}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AdaptiveSwitch(
                                checked = alerts.isEnabled(target),
                                onCheckedChange = { enabled -> alertCallbacks.onSetTargetEnabled(target, enabled) },
                                modifier = Modifier.testTag("setup_alert_${target.id.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Individual Fard Prayer Toggles Card
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionAccentHeader(
                        title = AppStrings.tr(lang, "ওয়াক্ত শুরুর রিমাইন্ডার", "Waqt Prayer Reminders")
                    )

                    fardAndOptionalTargets.forEachIndexed { idx, target ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                Text(
                                    text = "${target.title(lang)}  •  ${target.arabicTitle}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (target == PrayerAlertTarget.FAJR_END) {
                                        AppStrings.tr(lang, "ঐচ্ছিক — ফজর শেষের ১৫ মিনিট আগে সতর্কতা", "Optional — 15 min before Fajr ends")
                                    } else {
                                        AppStrings.tr(lang, "ওয়াক্ত শুরু হওয়ার সাথে সাথে এলার্ট", "Alert right when waqt enters")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AdaptiveSwitch(
                                checked = alerts.isEnabled(target),
                                onCheckedChange = { enabled -> alertCallbacks.onSetTargetEnabled(target, enabled) },
                                modifier = Modifier.testTag("setup_alert_${target.id.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Sound Picker + Preview Card
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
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
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = AppStrings.tr(lang, "এলার্ট সাউন্ড ও ভয়েস", "Alert Sound & Voice"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                if (isPreviewPlaying) alertCallbacks.onStopPreview() else alertCallbacks.onPreviewSound()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("setup_preview_sound_button")
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPreviewPlaying) {
                                    AppStrings.tr(lang, "থামান", "Stop")
                                } else {
                                    AppStrings.tr(lang, "শুনুন", "Preview")
                                }
                            )
                        }
                    }

                    PrayerAlertSoundOption.entries.forEach { option ->
                        val selected = alerts.soundOption == option
                        AdaptiveDesignSurface(
                            onClick = {
                                if (option == PrayerAlertSoundOption.CUSTOM_FILE && alerts.customAudioPath.isBlank()) {
                                    customAudioLauncher.launch(arrayOf("audio/*"))
                                } else {
                                    alertCallbacks.onSelectSoundOption(option)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            tone = if (selected) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.SUBTLE,
                            accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_sound_${option.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.title(lang),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = option.subtitle(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (option == PrayerAlertSoundOption.CUSTOM_FILE && alerts.customAudioName.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AudioFile,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = alerts.customAudioName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                if (option == PrayerAlertSoundOption.CUSTOM_FILE) {
                                    OutlinedButton(
                                        onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(AppStrings.tr(lang, "ফাইল", "Pick"))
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
private fun ThemeAndWidgetSetupPage(
    settings: com.example.data.local.UserSettingsSnapshot,
    onSetThemePreference: (ThemePreference) -> Unit,
    onSetDesignStyle: (DesignStyle) -> Unit,
    onSetColorPalette: (AppColorPalette) -> Unit,
    onSetWidgetBackgroundStyle: (WidgetBackgroundStyle) -> Unit
) {
    val lang = LocalAppLanguage.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "থিম, ডিজাইন ও রঙ", "Theme, Design & Colors")
                        )
                    }

                    Text(
                        text = AppStrings.tr(lang, "কালার মোড (লাইট / ডার্ক)", "Color Mode"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val themePrefs = ThemePreference.entries
                    AdaptiveSegmentedControl(
                        items = themePrefs.map { AppStrings.tr(lang, it.labelBn, it.labelEn) },
                        selectedIndex = themePrefs.indexOf(settings.themePreference).coerceAtLeast(0),
                        onSelect = { idx -> onSetThemePreference(themePrefs[idx]) },
                        testTagPrefix = "setup_theme"
                    )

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
                }
            }
        }

        // Home Screen Widget Setup Card
        item {
            AdaptiveDesignSurface(
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.ELEVATED,
                modifier = Modifier.fillMaxWidth()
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
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "হোম স্ক্রিন উইজেট", "Home Screen Widget")
                        )
                        AdaptiveInfoBadgePill(
                            text = AppStrings.tr(lang, "১-ট্যাপ পিন", "1-Tap Pin")
                        )
                    }

                    PinPrayerWidgetCard(
                        widgetBackgroundStyle = settings.widgetBackgroundStyle,
                        onSelectWidgetStyle = onSetWidgetBackgroundStyle
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupWizardBottomBar(
    currentPage: Int,
    lang: AppLanguage,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val isLastPage = currentPage >= WIZARD_PAGE_COUNT - 1
    Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPage > 0) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("setup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(AppStrings.tr(lang, "পূর্ববর্তী", "Back"))
                }
            } else {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("setup_skip_step_button")
                ) {
                    Text(AppStrings.tr(lang, "এখন নয়", "Skip"))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (!isLastPage && currentPage > 0) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("setup_skip_step_button")
                ) {
                    Text(AppStrings.tr(lang, "এড়িয়ে যান", "Skip"))
                }
            }

            Button(
                onClick = onNext,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(if (isLastPage) "setup_finish_button" else "setup_next_button")
            ) {
                if (isLastPage) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.tr(lang, "সম্পন্ন করুন ও প্রবেশ করুন", "Finish & Open Pro Muslim"),
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = AppStrings.tr(lang, "পরবর্তী", "Next"),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
