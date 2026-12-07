package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.UserProfileEntity
import com.example.domain.gamification.GamificationEngine
import com.example.ui.components.ForgeSessionDisplayCache
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.theme.StudyTextScale
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class RankTierAndReadingComfortTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: QuizForgeDatabase
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        ForgeSessionDisplayCache.reset()
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("quizforge_settings", Context.MODE_PRIVATE).edit().clear().commit()
        db = QuizForgeDatabase.getInstance(app)
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().getProfile()
        }
        viewModel = MainViewModel(app)
    }

    @Test
    fun noRankUiShownOnHomeWhileCompactLevelAndStreakStripDisplaysLevel() {
        val xpForLv14 = GamificationEngine.cumulativeXpForLevel(14) + 500L
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = xpForLv14,
                    currentLevel = 14
                )
            )
        }

        composeTestRule.setContent {
            QuizForgeTheme {
                HomeScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithTag("home_level_streak_strip").fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("14").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("home_level_streak_strip").assertIsDisplayed()
        composeTestRule.onNodeWithText("LEVEL").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("14")[0].assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("home_header_rank_pill").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("rank_ladder_bottom_sheet").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("home_hero_rank_label").fetchSemanticsNodes().size)
    }

    @Test
    fun studyTextScalePersistsAcrossAppSettingsAndLegacySnapshotDefaultsToComfortable() {
        val settings = AppSettings.getInstance(app)
        assertEquals(StudyTextScale.COMFORTABLE, settings.studyTextScale.value)

        settings.setStudyTextScale(StudyTextScale.LARGE)
        assertEquals(StudyTextScale.LARGE, settings.studyTextScale.value)
        assertEquals("large", settings.exportSnapshot().studyTextScaleId)

        val compactSnapshot = settings.exportSnapshot().copy(studyTextScaleId = StudyTextScale.COMPACT.id)
        settings.applySnapshot(compactSnapshot)
        assertEquals(StudyTextScale.COMPACT, settings.studyTextScale.value)

        // Legacy backup snapshot without explicit studyTextScaleId falls back gracefully to COMFORTABLE
        assertEquals(StudyTextScale.COMFORTABLE, StudyTextScale.fromId(null))
        assertEquals(StudyTextScale.COMFORTABLE, StudyTextScale.fromId("unknown_scale"))
        assertEquals(0.90f, StudyTextScale.COMPACT.multiplier, 0.001f)
        assertEquals(1.0f, StudyTextScale.COMFORTABLE.multiplier, 0.001f)
        assertEquals(1.16f, StudyTextScale.LARGE.multiplier, 0.001f)
        val defaultSnapshot = AppSettingsSnapshot(
            isDarkMode = false,
            chimeVolume = 1f,
            gradientThemeId = "original",
            userName = "Student",
            oledBlackMode = false,
            cardContrastId = "balanced",
            useCustomTheme = false,
            customPrimaryHex = "#E91E63",
            customSecondaryHex = "#8B3DFF",
            rolloverHour = 4,
            dailyNewLimit = 20,
            dailyReviewLimit = 150,
            leechThreshold = 8
        )
        assertEquals(StudyTextScale.COMFORTABLE.id, defaultSnapshot.studyTextScaleId)
        settings.applySnapshot(defaultSnapshot)
        assertEquals(StudyTextScale.COMFORTABLE, settings.studyTextScale.value)
    }

    // Removed rank ladder test since rank system was removed per user request

    @Test
    fun settingsReadingSizeChipsUpdateViewModelStudyTextScale() {
        composeTestRule.setContent {
            QuizForgeTheme(studyTextScale = viewModel.studyTextScale.value) {
                SettingsScreen(viewModel = viewModel, onBack = {})
            }
        }

        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithTag("study_text_scale_large").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("study_text_scale_large").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(StudyTextScale.LARGE, viewModel.studyTextScale.value)

        composeTestRule.onNodeWithTag("study_text_scale_compact").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(StudyTextScale.COMPACT, viewModel.studyTextScale.value)
    }
}
