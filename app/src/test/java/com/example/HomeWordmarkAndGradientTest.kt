package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.theme.contrastRatio
import com.example.ui.viewmodels.MainViewModel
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
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class HomeWordmarkAndGradientTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun toHex(color: Color): String {
        return String.format("#%06X", color.toArgb() and 0xFFFFFF)
    }

    private fun extractTextLayout(tag: String): TextLayoutResult {
        val node = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode()
        val action = node.config[SemanticsActions.GetTextLayoutResult]
        val list = mutableListOf<TextLayoutResult>()
        action.action?.invoke(list)
        return list.first()
    }

    @Test
    fun `dark mode text gradient stops meet WCAG AA contrast across all 4 themes`() {
        AppGradientTheme.entries.forEach { theme ->
            val darkPalette = theme.derivePalette(isDark = true)
            assertEquals(3, darkPalette.textGradientColors.size)
            darkPalette.textGradientColors.forEachIndexed { index, stop ->
                val bgRatio = contrastRatio(stop, darkPalette.background)
                val raisedRatio = contrastRatio(stop, darkPalette.surfaceRaised)
                println(
                    "THEME=${theme.id} stop[$index]=${toHex(stop)} " +
                        "bgRatio=$bgRatio raisedRatio=$raisedRatio"
                )
                assertTrue(
                    "${theme.id} dark stop[$index] (${toHex(stop)}) failed background contrast: $bgRatio",
                    bgRatio >= 4.5f
                )
                assertTrue(
                    "${theme.id} dark stop[$index] (${toHex(stop)}) failed raised-card contrast: $raisedRatio",
                    raisedRatio >= 4.5f
                )
            }

            val lightPalette = theme.derivePalette(isDark = false)
            assertEquals(3, lightPalette.textGradientColors.size)
            lightPalette.textGradientColors.forEachIndexed { index, stop ->
                val bgRatio = contrastRatio(stop, lightPalette.background)
                val raisedRatio = contrastRatio(stop, lightPalette.surfaceRaised)
                assertTrue(
                    "${theme.id} light stop[$index] (${toHex(stop)}) failed background contrast: $bgRatio",
                    bgRatio >= 3.1f
                )
                assertTrue(
                    "${theme.id} light stop[$index] (${toHex(stop)}) failed raised-card contrast: $raisedRatio",
                    raisedRatio >= 3.1f
                )
            }
        }
    }

    @Test
    fun `home wordmark renders single line with spacing lineHeight and room on Pixel8 and narrow width`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        composeTestRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.SUNSET) {
                Box(modifier = Modifier.width(412.dp)) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }

        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithTag("home_wordmark").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_button").assertIsDisplayed()

        val layoutStandard = extractTextLayout("home_wordmark")
        val fontSizeSp = layoutStandard.layoutInput.style.fontSize.value
        val lineHeightSp = layoutStandard.layoutInput.style.lineHeight.value
        val letterSpacingEm = layoutStandard.layoutInput.style.letterSpacing.value
        println(
            "PIXEL8_WORDMARK fontSize=${fontSizeSp}sp lineHeight=${lineHeightSp}sp " +
                "letterSpacing=${letterSpacingEm}em width=${layoutStandard.size.width}px " +
                "mpWidth=${layoutStandard.multiParagraph.width} " +
                "lineLeft=${layoutStandard.getLineLeft(0)} lineRight=${layoutStandard.getLineRight(0)} " +
                "height=${layoutStandard.size.height}px lines=${layoutStandard.lineCount} " +
                "overflowW=${layoutStandard.didOverflowWidth} overflowH=${layoutStandard.didOverflowHeight}"
        )

        assertEquals(1, layoutStandard.lineCount)
        assertFalse(layoutStandard.didOverflowHeight)
        assertTrue(
            "Expected rendered lineRight (${layoutStandard.getLineRight(0)}) <= box width (${layoutStandard.size.width})",
            layoutStandard.getLineRight(0) <= layoutStandard.size.width + 1f
        )
        assertTrue("Expected fontSize 26..28sp on 412dp width, got $fontSizeSp", fontSizeSp in 26f..28f)
        assertTrue("Expected lineHeight >= 1.2x fontSize", lineHeightSp >= fontSizeSp * 1.2f)
        assertTrue("Expected positive letterSpacing >= 0.04em", letterSpacingEm >= 0.04f)

        val wordmarkBounds = composeTestRule.onNodeWithTag("home_wordmark").getUnclippedBoundsInRoot()
        val settingsBounds = composeTestRule.onNodeWithTag("settings_button").getUnclippedBoundsInRoot()
        val gapDp = settingsBounds.left - wordmarkBounds.right
        val wordmarkCenterY = (wordmarkBounds.top.value + wordmarkBounds.bottom.value) / 2f
        val settingsCenterY = (settingsBounds.top.value + settingsBounds.bottom.value) / 2f
        println(
            "PIXEL8_BOUNDS leftMargin=${wordmarkBounds.left} gap=${gapDp} " +
                "wordmark=[${wordmarkBounds.top}..${wordmarkBounds.bottom}] " +
                "settings=[${settingsBounds.top}..${settingsBounds.bottom}]"
        )
        assertTrue("Expected >= 20dp left margin, got ${wordmarkBounds.left}", wordmarkBounds.left >= 19.5.dp)
        assertTrue("Expected >= 16dp gap to gear, got $gapDp", gapDp >= 15.5.dp)
        assertTrue(
            "Expected wordmark vertically centered with settings gear ($wordmarkCenterY vs $settingsCenterY)",
            kotlin.math.abs(wordmarkCenterY - settingsCenterY) <= 4f
        )
    }

    @Test
    fun `home wordmark shrinks cleanly on narrow 320dp width without wrapping or touching gear`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        composeTestRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.WAVE) {
                Box(modifier = Modifier.width(320.dp)) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }

        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithTag("home_wordmark").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        val layoutNarrow = extractTextLayout("home_wordmark")
        val fontSizeSp = layoutNarrow.layoutInput.style.fontSize.value
        val lineHeightSp = layoutNarrow.layoutInput.style.lineHeight.value
        println(
            "NARROW_320DP_WORDMARK fontSize=${fontSizeSp}sp lineHeight=${lineHeightSp}sp " +
                "width=${layoutNarrow.size.width}px lineRight=${layoutNarrow.getLineRight(0)} " +
                "lines=${layoutNarrow.lineCount} overflowH=${layoutNarrow.didOverflowHeight}"
        )

        assertEquals(1, layoutNarrow.lineCount)
        assertFalse(layoutNarrow.didOverflowHeight)
        assertTrue(
            "Expected rendered lineRight (${layoutNarrow.getLineRight(0)}) <= box width (${layoutNarrow.size.width})",
            layoutNarrow.getLineRight(0) <= layoutNarrow.size.width + 1f
        )
        assertTrue("Expected narrow fontSize < 28sp and >= 18sp, got $fontSizeSp", fontSizeSp in 18f..27f)
        assertTrue("Expected lineHeight >= 1.2x fontSize", lineHeightSp >= fontSizeSp * 1.2f)

        val wordmarkBounds = composeTestRule.onNodeWithTag("home_wordmark").getUnclippedBoundsInRoot()
        val settingsBounds = composeTestRule.onNodeWithTag("settings_button").getUnclippedBoundsInRoot()
        val gapDp = settingsBounds.left - wordmarkBounds.right
        println("NARROW_320DP_BOUNDS leftMargin=${wordmarkBounds.left} gap=$gapDp")
        assertTrue("Expected >= 16dp gap even on 320dp width, got $gapDp", gapDp >= 15.5.dp)
    }
}
