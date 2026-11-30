package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.audio.AudioPlaybackState
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.model.AppColorPalette
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.domain.model.LiquidGlassConfig
import com.example.domain.model.ThemePreference
import com.example.ui.components.QuranBackgroundMiniPlayer
import com.example.ui.screens.LiquidGlassStudioScreen
import com.example.ui.screens.PrayerDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AtmosphereBackdrop
import com.example.ui.theme.LocalLiquidGlassContentBackdrop
import com.example.ui.theme.ProMuslimTheme
import com.example.ui.theme.captureLiquidGlassBackdrop
import com.example.ui.theme.rememberLiquidGlassBackdropState
import com.example.ui.viewmodel.PrayerDashboardUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiquidGlassSwitchRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `switching from M3 Expressive to Liquid Glass across Settings, Studio, MiniPlayer and Prayer Dashboard never crashes`() {
        var currentStyle by mutableStateOf(DesignStyle.M3_EXPRESSIVE)
        var currentDark by mutableStateOf(false)
        var currentPalette by mutableStateOf(AppColorPalette.DYNAMIC_MATERIAL_YOU)
        var currentGlassConfig by mutableStateOf(LiquidGlassConfig(frost = 0.80f, optics = 0.65f, specularEnabled = true))
        var activeView by mutableStateOf("settings")

        composeTestRule.setContent {
            val snapshot = UserSettingsSnapshot(
                appLanguage = AppLanguage.ENGLISH,
                useBanglaDigits = false,
                themePreference = if (currentDark) ThemePreference.DARK else ThemePreference.LIGHT,
                designStyle = currentStyle,
                colorPalette = currentPalette,
                liquidGlassConfig = currentGlassConfig
            )
            val uiState = PrayerDashboardUiState(settings = snapshot)

            ProMuslimTheme(
                darkTheme = currentDark,
                designStyle = currentStyle,
                colorPalette = currentPalette,
                liquidGlassConfig = currentGlassConfig,
                appLanguage = AppLanguage.ENGLISH,
                useBanglaDigits = false
            ) {
                AtmosphereBackdrop {
                    val contentBackdrop = rememberLiquidGlassBackdropState()
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalLiquidGlassContentBackdrop provides contentBackdrop
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .captureLiquidGlassBackdrop(
                                        state = contentBackdrop,
                                        enabled = currentStyle == DesignStyle.LIQUID_GLASS
                                    )
                            ) {
                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalLiquidGlassContentBackdrop provides null
                                ) {
                                    when (activeView) {
                                        "settings" -> SettingsScreen(
                                            state = uiState,
                                            onSetLanguage = {},
                                            onSetUseBanglaDigits = {},
                                            onSelectCity = {},
                                            onDetectGpsLocation = {},
                                            onLocationPermissionDenied = {},
                                            onCitySearchQueryChange = {},
                                            onApplyBangladeshPreset = {},
                                            onSelectCalculationMethod = {},
                                            onSelectAsrMadhab = {},
                                            onSelectHighLatitudeRule = {},
                                            onUpdateCustomAngles = { _, _ -> },
                                            onUpdateHijriOffset = {},
                                            onUpdateSahriWarningMinutes = {},
                                            onUpdateForbiddenBufferMinutes = {},
                                            onUpdatePrayerMinuteOffset = { _, _ -> },
                                            onResetAllMinuteOffsets = {},
                                            onSetThemePreference = {},
                                            onSetDesignStyle = { currentStyle = it },
                                            onSetColorPalette = { currentPalette = it },
                                            onOpenLiquidGlassStudio = { activeView = "studio" },
                                            onSetQuranCrossfadeMs = {},
                                            onSetEnableTabSlideTransition = {},
                                            onSetUse24HourFormat = {},
                                            onSetOnlyProperSalahTimes = {},
                                            onSetShowNaflOnHome = {},
                                            onSetShowTrackerOnHome = {},
                                            onSetArabicFontSize = {}
                                        )

                                        "studio" -> LiquidGlassStudioScreen(
                                            designStyle = currentStyle,
                                            glassConfig = currentGlassConfig,
                                            onSetDesignStyle = { currentStyle = it },
                                            onSetFrost = { currentGlassConfig = currentGlassConfig.copy(frost = it) },
                                            onSetOptics = { currentGlassConfig = currentGlassConfig.copy(optics = it) },
                                            onSetSpecularEnabled = {
                                                currentGlassConfig = currentGlassConfig.copy(specularEnabled = it)
                                            },
                                            onBack = { activeView = "settings" }
                                        )

                                        else -> PrayerDashboardScreen(
                                            state = uiState,
                                            isDarkTheme = currentDark,
                                            onToggleDarkTheme = { currentDark = !currentDark },
                                            onToggleLanguage = {},
                                            onTogglePrayerCompleted = { _, _ -> },
                                            onSelectCity = {},
                                            onSelectCalculationMethod = {},
                                            onSelectCalendarDate = {},
                                            onUpdateHijriOffset = {},
                                            onDetectGpsLocation = {},
                                            onLocationPermissionDenied = {},
                                            onCitySearchQueryChange = {},
                                            onContinueReadingQuran = { _, _ -> }
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                QuranBackgroundMiniPlayer(
                                    audioState = AudioPlaybackState(
                                        isPlaying = true,
                                        activeSurahNumber = 1,
                                        activeSurahName = "Al-Fatihah",
                                        activeAyahNumber = 1,
                                        totalAyahsInQueue = 7,
                                        canSkipNext = true
                                    ),
                                    onOpenActiveSurah = { _, _ -> },
                                    onTogglePauseResume = {},
                                    onSkipPrevious = {},
                                    onSkipNext = {},
                                    onStop = {}
                                )
                                AdaptiveSegmentedControl(
                                    items = listOf("Light", "Dark"),
                                    selectedIndex = if (currentDark) 1 else 0,
                                    onSelect = { currentDark = it == 1 }
                                )
                            }
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        // 1. Switch from M3 Expressive to Liquid Glass on Settings screen (Light mode)
        composeTestRule.onNodeWithTag("design_style_card_liquid_glass").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DesignStyle.LIQUID_GLASS, currentStyle)

        // 2. Toggle Dark mode while in Liquid Glass
        composeTestRule.runOnIdle {
            currentDark = true
            currentPalette = AppColorPalette.MIDNIGHT_PLUM
        }
        composeTestRule.waitForIdle()

        // 3. Open Liquid Glass Studio and tune Frost/Optics + toggle off/on
        composeTestRule.runOnIdle { activeView = "studio" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_live_preview_stage").assertIsDisplayed()

        composeTestRule.runOnIdle {
            currentGlassConfig = LiquidGlassConfig(frost = 0.25f, optics = 1.0f, specularEnabled = false)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("studio_liquid_glass_toggle").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DesignStyle.M3_EXPRESSIVE, currentStyle)

        composeTestRule.onNodeWithTag("studio_liquid_glass_toggle").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DesignStyle.LIQUID_GLASS, currentStyle)

        // 4. Switch to Prayer Dashboard in Liquid Glass mode
        composeTestRule.runOnIdle { activeView = "prayer" }
        composeTestRule.waitForIdle()
    }
}
