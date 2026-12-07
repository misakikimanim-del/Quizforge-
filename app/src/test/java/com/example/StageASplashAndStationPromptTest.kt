package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.SplashThemeCache
import com.example.ui.components.QuizForgeLaunchOverlay
import com.example.ui.screens.STATION_GENERATOR_PROMPT
import com.example.ui.screens.STATION_PROMPT_INPUT_NOTE
import com.example.ui.screens.StationPromptScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QuizForgeTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [33])
class StageASplashAndStationPromptTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `splash theme cache falls back to default and persists preset and custom themes without Room`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        SplashThemeCache.clearForTest(context)

        val defaultCached = SplashThemeCache.read(context)
        assertFalse(defaultCached.hasSavedTheme)
        assertEquals(AppGradientTheme.ORIGINAL, defaultCached.gradientTheme)
        assertEquals(AppGradientTheme.ORIGINAL.startColor.toArgb(), defaultCached.startColorArgb)

        val settings = AppSettings(context)
        settings.setGradientTheme(AppGradientTheme.WAVE)
        settings.setDarkMode(true)
        val waveCached = SplashThemeCache.read(context)
        assertTrue(waveCached.hasSavedTheme)
        assertEquals(AppGradientTheme.WAVE, waveCached.gradientTheme)
        assertTrue(waveCached.isDarkMode)
        assertEquals(AppGradientTheme.WAVE.startColor.toArgb(), waveCached.startColorArgb)
        assertEquals(AppGradientTheme.WAVE.endColor.toArgb(), waveCached.endColorArgb)

        settings.setCustomTheme(enabled = true, primaryHex = "#12AB89", secondaryHex = "#243B55")
        val customCached = SplashThemeCache.read(context)
        assertTrue(customCached.useCustomTheme)
        assertEquals(Color(0xFF12AB89).toArgb(), customCached.startColorArgb)
        assertEquals(Color(0xFF243B55).toArgb(), customCached.endColorArgb)
        assertEquals(CardContrastLevel.BALANCED, customCached.cardContrastLevel)
    }

    @Test
    fun `launch overlay renders themed Q crest and completes cleanly with cached palette`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SplashThemeCache.write(
            context = context,
            gradientTheme = AppGradientTheme.AURORA,
            isDarkMode = true,
            oledBlackMode = false,
            cardContrastLevel = CardContrastLevel.BALANCED,
            useCustomTheme = false,
            customPrimaryHex = "#E91E63",
            customSecondaryHex = "#8B3DFF"
        )
        val cached = SplashThemeCache.read(context)
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            QuizForgeTheme(darkTheme = cached.isDarkMode, gradientTheme = cached.gradientTheme) {
                CompositionLocalProvider(LocalReducedMotion provides false) {
                    QuizForgeLaunchOverlay(
                        visible = true,
                        cachedSplashTheme = cached,
                        onFinished = { finished = true }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithTag("launch_q_crest").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_wordmark_row").assertIsDisplayed()
        assertFalse(finished)

        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun `station prompt screen displays verbatim prompt, note, 2s Copy-Copied state, and error boundary`() {
        assertTrue(STATION_GENERATOR_PROMPT.contains("University of Nairobi standard"))
        assertTrue(STATION_GENERATOR_PROMPT.contains("Topic:[]"))
        assertTrue(STATION_GENERATOR_PROMPT.contains("stations.csv header:\ncase_id,title,station_type"))

        var backTapped = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                StationPromptScreen(onBack = { backTapped = true })
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithText("Station Prompt").assertIsDisplayed()
        composeRule.onNodeWithText(STATION_PROMPT_INPUT_NOTE).assertIsDisplayed()
        composeRule.onNodeWithTag("station_prompt_scroll_box").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").assertIsDisplayed()

        composeRule.onNodeWithTag("station_prompt_copy_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithText("Copied").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(2100L)
        composeRule.onNodeWithText("Copy").assertIsDisplayed()

        composeRule.onNodeWithTag("station_prompt_back").performClick()
        assertTrue(backTapped)
    }

    @Test
    fun `station prompt error boundary renders safe recovery screen`() {
        var backedOut = false
        composeRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.MIDNIGHT) {
                StationPromptScreen(
                    onBack = { backedOut = true },
                    forcedError = "Simulated prompt load error"
                )
            }
        }
        composeRule.onNodeWithText("Something went wrong, go back").assertIsDisplayed()
        composeRule.onNodeWithTag("station_prompt_go_back_button").performClick()
        assertTrue(backedOut)
    }
}
