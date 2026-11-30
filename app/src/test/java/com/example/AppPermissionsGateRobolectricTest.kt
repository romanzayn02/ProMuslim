package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.permissions.AppPermissionsSnapshot
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.ui.screens.AppPermissionsGateScreen
import com.example.ui.theme.ProMuslimTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppPermissionsGateRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `unskippable permissions gate blocks confirmation until every required permission is granted`() {
        var snapshot by mutableStateOf(
            AppPermissionsSnapshot(
                hasLocation = false,
                hasNotifications = false,
                hasExactAlarms = false,
                hasFullScreenIntent = false,
                hasUnrestrictedBattery = false,
                requiresExactAlarmSetting = true,
                requiresFullScreenIntentSetting = true,
                requiresBatterySetting = true,
                isXiaomiHyperOs = false
            )
        )
        var confirmedCount = 0

        composeTestRule.setContent {
            ProMuslimTheme(
                darkTheme = true,
                designStyle = DesignStyle.LIQUID_GLASS,
                appLanguage = AppLanguage.ENGLISH,
                useBanglaDigits = false
            ) {
                AppPermissionsGateScreen(
                    snapshot = snapshot,
                    onRefreshSnapshot = {},
                    onToggleLanguage = {},
                    onConfirmAndEnter = { confirmedCount++ }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("permissions_gate_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("permissions_grant_next_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("permissions_confirm_enter_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        // Even with 4 of 5 granted, confirmation MUST remain blocked
        composeTestRule.runOnIdle {
            snapshot = snapshot.copy(
                hasLocation = true,
                hasNotifications = true,
                hasExactAlarms = true,
                hasFullScreenIntent = true,
                hasUnrestrictedBattery = false
            )
        }
        composeTestRule.waitForIdle()
        assertFalse(snapshot.allRequiredGranted)
        assertEquals(1, snapshot.remainingCount)
        composeTestRule.onNodeWithTag("permissions_confirm_enter_button").assertIsNotEnabled()

        // Once all 5 required permissions are granted, confirmation unlocks
        composeTestRule.runOnIdle {
            snapshot = snapshot.copy(hasUnrestrictedBattery = true)
        }
        composeTestRule.waitForIdle()
        assertTrue(snapshot.allRequiredGranted)
        assertEquals(0, snapshot.remainingCount)

        composeTestRule.onNodeWithTag("permissions_confirm_enter_button")
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, confirmedCount)
    }

    @Test
    fun `permissions snapshot counts scale cleanly by Android SDK requirements`() {
        val android11Snapshot = AppPermissionsSnapshot(
            hasLocation = true,
            hasNotifications = true,
            hasExactAlarms = true,
            hasFullScreenIntent = true,
            hasUnrestrictedBattery = false,
            requiresExactAlarmSetting = false,
            requiresFullScreenIntentSetting = false,
            requiresBatterySetting = true,
            isXiaomiHyperOs = false
        )
        assertEquals(3, android11Snapshot.requiredItemsCount)
        assertEquals(2, android11Snapshot.grantedItemsCount)
        assertFalse(android11Snapshot.allRequiredGranted)

        val allGrantedAndroid11 = android11Snapshot.copy(hasUnrestrictedBattery = true)
        assertEquals(3, allGrantedAndroid11.grantedItemsCount)
        assertTrue(allGrantedAndroid11.allRequiredGranted)
    }
}
