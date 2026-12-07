package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [33, 36])
class MainActivityLaunchTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches and navigates across all tabs cleanly`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_decks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_stations").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stations_start_due_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_random").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_mode_switch").assertIsDisplayed()
    }
}
