package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.attemptAutoSignIn
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.example.data.permissions.AppPermissionsHelper
import com.example.domain.model.ThemePreference
import com.example.ui.navigation.ProMuslimAppShell
import com.example.ui.screens.AppPermissionsGateScreen
import com.example.ui.screens.FirstTimeSetupWizardScreen
import com.example.ui.theme.AtmosphereBackdrop
import com.example.ui.theme.PrayerAtmosphere
import com.example.ui.theme.ProMuslimTheme
import com.example.ui.viewmodel.AdhkarViewModel
import com.example.ui.viewmodel.CloudAccountUiState
import com.example.ui.viewmodel.CloudSyncViewModel
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.QiblaViewModel
import com.example.ui.viewmodel.QuranViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as ProMuslimApplication).container

        setContent {
            val prayerViewModel: PrayerViewModel = viewModel(
                factory = PrayerViewModel.factory(appContainer)
            )
            val quranViewModel: QuranViewModel = viewModel(
                factory = QuranViewModel.factory(appContainer)
            )
            val qiblaViewModel: QiblaViewModel = viewModel(
                factory = QiblaViewModel.factory(appContainer)
            )
            val adhkarViewModel: AdhkarViewModel = viewModel(
                factory = AdhkarViewModel.factory(appContainer)
            )

            val appSettings by prayerViewModel.settingsState.collectAsStateWithLifecycle()
            val persistedPermissionsConfirmed by prayerViewModel.permissionsConfirmedState.collectAsStateWithLifecycle()
            val persistedOnboardingCompleted by prayerViewModel.onboardingCompletedState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDarkTheme = when (appSettings.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            // Keep status & navigation bar icons crisp whenever theme or style switches
            LaunchedEffect(effectiveDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (effectiveDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (effectiveDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            // Live OS permission snapshot refreshed on every ON_RESUME so revoked permissions re-lock the app
            val lifecycleOwner = LocalLifecycleOwner.current
            var permissionsSnapshot by remember {
                mutableStateOf(AppPermissionsHelper.snapshot(this@MainActivity))
            }
            var requiresFreshConfirmation by remember {
                mutableStateOf(!permissionsSnapshot.allRequiredGranted)
            }

            fun refreshPermissionsSnapshot() {
                val latest = AppPermissionsHelper.snapshot(this@MainActivity)
                permissionsSnapshot = latest
                if (!latest.allRequiredGranted) {
                    requiresFreshConfirmation = true
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        refreshPermissionsSnapshot()
                        prayerViewModel.refreshDeviceLocationStatus(autoRetryGpsIfReEnabled = true)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val isUnlocked = permissionsSnapshot.allRequiredGranted &&
                persistedPermissionsConfirmed == true &&
                !requiresFreshConfirmation

            val credentialManager = remember(this@MainActivity) {
                CredentialManager.create(this@MainActivity)
            }
            val authScope = rememberCoroutineScope()
            var isGoogleSigningIn by remember { mutableStateOf(false) }
            var googleAuthError by remember { mutableStateOf<String?>(null) }

            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            // Non-blocking silent restore ONLY after permissions gate & setup wizard are completed
            LaunchedEffect(isUnlocked, persistedOnboardingCompleted) {
                if (isUnlocked && persistedOnboardingCompleted == true && Firebase.auth.currentUser == null) {
                    attemptAutoSignIn(
                        context = this@MainActivity,
                        credentialManager = credentialManager,
                        onAuthSuccess = { googleAuthError = null },
                        onUnauthenticated = {},
                        scope = authScope
                    )
                }
            }

            ProMuslimTheme(
                darkTheme = effectiveDarkTheme,
                designStyle = appSettings.designStyle,
                colorPalette = appSettings.colorPalette,
                liquidGlassConfig = appSettings.liquidGlassConfig,
                appLanguage = appSettings.appLanguage,
                useBanglaDigits = appSettings.useBanglaDigits,
                arabicFontSizeSp = appSettings.arabicFontSizeSp
            ) {
                when {
                    !permissionsSnapshot.allRequiredGranted ||
                        persistedPermissionsConfirmed == false ||
                        requiresFreshConfirmation -> {
                        AppPermissionsGateScreen(
                            snapshot = permissionsSnapshot,
                            onRefreshSnapshot = ::refreshPermissionsSnapshot,
                            onToggleLanguage = prayerViewModel::toggleLanguage,
                            onConfirmAndEnter = {
                                val verified = AppPermissionsHelper.snapshot(this@MainActivity)
                                permissionsSnapshot = verified
                                if (verified.allRequiredGranted) {
                                    requiresFreshConfirmation = false
                                    prayerViewModel.confirmAppPermissions()
                                }
                            }
                        )
                    }

                    persistedPermissionsConfirmed == null || persistedOnboardingCompleted == null -> {
                        // Brief cold-start frame while DataStore reads persisted gate flags
                        AtmosphereBackdrop(atmosphere = PrayerAtmosphere.ISHA_NIGHT) {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }

                    else -> {
                        val signedInUser = currentUser
                        if (signedInUser == null) {
                            val guestAccountState = CloudAccountUiState(
                                isSignedIn = false,
                                isSigningIn = isGoogleSigningIn,
                                authError = googleAuthError
                            )
                            val launchGoogleSignIn: () -> Unit = {
                                googleAuthError = null
                                isGoogleSigningIn = true
                                onGoogleSignInClicked(
                                    context = this@MainActivity,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isGoogleSigningIn = false
                                        googleAuthError = null
                                    },
                                    onAuthError = { msg ->
                                        isGoogleSigningIn = false
                                        googleAuthError = msg
                                    },
                                    scope = authScope,
                                    onAuthCancelled = {
                                        isGoogleSigningIn = false
                                    }
                                )
                            }
                            if (persistedOnboardingCompleted == false) {
                                val wizardUiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                                FirstTimeSetupWizardScreen(
                                    state = wizardUiState,
                                    cloudAccountState = guestAccountState,
                                    onSignInWithGoogle = launchGoogleSignIn,
                                    onSyncNow = {},
                                    onSignOut = {},
                                    onSetLanguage = prayerViewModel::setLanguage,
                                    onSetUseBanglaDigits = prayerViewModel::setUseBanglaDigits,
                                    onToggleLanguage = prayerViewModel::toggleLanguage,
                                    onSelectCity = prayerViewModel::selectLocation,
                                    onDetectGpsLocation = prayerViewModel::detectGpsLocation,
                                    onLocationPermissionDenied = prayerViewModel::onLocationPermissionDenied,
                                    onCitySearchQueryChange = prayerViewModel::onCitySearchQueryChange,
                                    onDismissLocationPrompt = prayerViewModel::dismissEnableLocationPrompt,
                                    onSelectCalculationMethod = prayerViewModel::selectCalculationMethod,
                                    onSelectAsrMadhab = prayerViewModel::selectAsrMadhab,
                                    onSetUse24HourFormat = prayerViewModel::setUse24HourFormat,
                                    onSetOnlyProperSalahTimes = prayerViewModel::setOnlyProperSalahTimes,
                                    alertCallbacks = prayerViewModel.alertCallbacks,
                                    onSetThemePreference = prayerViewModel::setThemePreference,
                                    onSetDesignStyle = prayerViewModel::setDesignStyle,
                                    onSetColorPalette = prayerViewModel::setColorPalette,
                                    onSetWidgetBackgroundStyle = prayerViewModel::setWidgetBackgroundStyle,
                                    onCompleteSetup = prayerViewModel::completeFirstTimeSetup
                                )
                            } else {
                                ProMuslimAppShell(
                                    prayerViewModel = prayerViewModel,
                                    quranViewModel = quranViewModel,
                                    qiblaViewModel = qiblaViewModel,
                                    adhkarViewModel = adhkarViewModel,
                                    isDarkTheme = effectiveDarkTheme,
                                    cloudAccountState = guestAccountState,
                                    onSignInWithGoogle = launchGoogleSignIn,
                                    onOpenSetupWizard = prayerViewModel::reopenFirstTimeSetup
                                )
                            }
                        } else {
                            key(signedInUser.uid) {
                                val cloudSyncViewModel: CloudSyncViewModel = viewModel(
                                    key = signedInUser.uid,
                                    factory = CloudSyncViewModel.factory(
                                        container = appContainer,
                                        currentUserId = signedInUser.uid,
                                        displayName = signedInUser.displayName.orEmpty(),
                                        email = signedInUser.email.orEmpty(),
                                        photoUrl = signedInUser.photoUrl?.toString()
                                    )
                                )
                                val cloudAccountState by cloudSyncViewModel.uiState.collectAsStateWithLifecycle()
                                val performSignOut: () -> Unit = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = authScope,
                                        onBeforeSignOut = { cloudSyncViewModel.prepareForSignOut() }
                                    )
                                }

                                if (persistedOnboardingCompleted == false) {
                                    val wizardUiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                                    FirstTimeSetupWizardScreen(
                                        state = wizardUiState,
                                        cloudAccountState = cloudAccountState,
                                        onSignInWithGoogle = {},
                                        onSyncNow = cloudSyncViewModel::syncNow,
                                        onSignOut = performSignOut,
                                        onSetLanguage = prayerViewModel::setLanguage,
                                        onSetUseBanglaDigits = prayerViewModel::setUseBanglaDigits,
                                        onToggleLanguage = prayerViewModel::toggleLanguage,
                                        onSelectCity = prayerViewModel::selectLocation,
                                        onDetectGpsLocation = prayerViewModel::detectGpsLocation,
                                        onLocationPermissionDenied = prayerViewModel::onLocationPermissionDenied,
                                        onCitySearchQueryChange = prayerViewModel::onCitySearchQueryChange,
                                        onDismissLocationPrompt = prayerViewModel::dismissEnableLocationPrompt,
                                        onSelectCalculationMethod = prayerViewModel::selectCalculationMethod,
                                        onSelectAsrMadhab = prayerViewModel::selectAsrMadhab,
                                        onSetUse24HourFormat = prayerViewModel::setUse24HourFormat,
                                        onSetOnlyProperSalahTimes = prayerViewModel::setOnlyProperSalahTimes,
                                        alertCallbacks = prayerViewModel.alertCallbacks,
                                        onSetThemePreference = prayerViewModel::setThemePreference,
                                        onSetDesignStyle = prayerViewModel::setDesignStyle,
                                        onSetColorPalette = prayerViewModel::setColorPalette,
                                        onSetWidgetBackgroundStyle = prayerViewModel::setWidgetBackgroundStyle,
                                        onCompleteSetup = prayerViewModel::completeFirstTimeSetup
                                    )
                                } else {
                                    ProMuslimAppShell(
                                        prayerViewModel = prayerViewModel,
                                        quranViewModel = quranViewModel,
                                        qiblaViewModel = qiblaViewModel,
                                        adhkarViewModel = adhkarViewModel,
                                        isDarkTheme = effectiveDarkTheme,
                                        cloudAccountState = cloudAccountState,
                                        onSyncNow = cloudSyncViewModel::syncNow,
                                        onSignOut = performSignOut,
                                        onOpenSetupWizard = prayerViewModel::reopenFirstTimeSetup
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
