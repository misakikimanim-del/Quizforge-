package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.STATION_PROMPT_INPUT_NOTE
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [33])
class StageASettingsStationPromptNavTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `settings content section lists Station Prompt below Upload Instructions and opens it`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("upload_instructions_setting_item")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("station_prompt_setting_item")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("AI prompt for generating station CSVs").assertIsDisplayed()

        composeRule.onNodeWithTag("station_prompt_setting_item").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(STATION_PROMPT_INPUT_NOTE).assertIsDisplayed()
        composeRule.onNodeWithTag("station_prompt_copy_button").assertIsDisplayed()
    }
}
