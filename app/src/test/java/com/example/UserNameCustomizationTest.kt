package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppSettings
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class UserNameCustomizationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        viewModel.resetUserName()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            viewModel.userProfile.value != null
        }
    }

    @Test
    fun `edit user name from profile screen updates profile, settings, and persists`() {
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_display_name").assertIsDisplayed()
        composeRule.onNodeWithText("Medical Student").assertIsDisplayed()

        // Open editor via Profile edit icon
        composeRule.onNodeWithTag("edit_profile_name_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("edit_user_name_input").performTextReplacement("  Dr. Misaki Kimani  ")
        composeRule.onNodeWithTag("save_user_name_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        // Updated & trimmed on Profile
        assertEquals("Dr. Misaki Kimani", viewModel.userName.value)
        composeRule.onNodeWithText("Dr. Misaki Kimani").assertIsDisplayed()

        // Navigate to Home -> Settings and verify subtitle reflects updated name
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("edit_name_setting_item").assertIsDisplayed()
        composeRule.onNodeWithText("Dr. Misaki Kimani").assertIsDisplayed()
    }

    @Test
    fun `edit user name from settings validates blank input, enforces max length, and supports reset`() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("edit_name_setting_item").performClick()
        composeRule.waitForIdle()

        // Blank input disables Save and shows inline error
        composeRule.onNodeWithTag("edit_user_name_input").performTextReplacement("   ")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Please enter a name").assertIsDisplayed()
        composeRule.onNodeWithTag("save_user_name_button").assertIsNotEnabled()

        // Overly long input is capped at MAX_USER_NAME_LENGTH
        val overLongName = "A".repeat(AppSettings.MAX_USER_NAME_LENGTH + 15)
        composeRule.onNodeWithTag("edit_user_name_input").performTextReplacement(overLongName)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_user_name_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        val expectedTruncated = "A".repeat(AppSettings.MAX_USER_NAME_LENGTH)
        assertEquals(expectedTruncated, viewModel.userName.value)
        composeRule.onNodeWithText(expectedTruncated).assertIsDisplayed()

        // Reopen from Settings and reset back to default
        composeRule.onNodeWithTag("edit_name_setting_item").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reset_user_name_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_user_name_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(AppSettings.DEFAULT_USER_NAME, viewModel.userName.value)
        composeRule.onNodeWithText(AppSettings.DEFAULT_USER_NAME).assertIsDisplayed()
    }
}
