package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.ui.components.QuizForgeLaunchOverlay
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QuizForgeTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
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
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class LaunchOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `launch overlay displays Q crest and letter-by-letter wordmark and completes in ~520ms`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.ORIGINAL) {
                CompositionLocalProvider(LocalReducedMotion provides false) {
                    QuizForgeLaunchOverlay(
                        visible = true,
                        onFinished = { finished = true }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("quizforge_launch_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_q_crest").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_wordmark_row").assertIsDisplayed()
        assertFalse(finished)

        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun `launch overlay finishes immediately when reduced motion is active`() {
        var finished = false
        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    QuizForgeLaunchOverlay(
                        visible = true,
                        onFinished = { finished = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(finished)
    }
}
