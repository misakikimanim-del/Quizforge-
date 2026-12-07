package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.domain.gamification.GamificationEngine
import com.example.ui.components.ForgeSessionDisplayCache
import com.example.ui.components.formatNumber
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalForgeWidthClass
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class Stage5DashboardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: QuizForgeDatabase
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        ForgeSessionDisplayCache.reset()
        app = ApplicationProvider.getApplicationContext()
        db = QuizForgeDatabase.getInstance(app)
        runBlocking(Dispatchers.IO) {
            // Trigger database creation and wait for RoomDatabase.Callback.onCreate seeding to finish cleanly
            db.userProfileDao().getProfile()
            var attempts = 0
            while (db.trophyDao().getAllTrophies().size < 19 && attempts < 60) {
                delay(50L)
                attempts++
            }
            if (db.trophyDao().getAllTrophies().isEmpty()) {
                com.example.data.local.DatabaseSeeder.seedInitialData(db)
            } else {
                // Reset trophies and daily stats to clean baseline without racing onCreate foreign keys
                val resetTrophies = db.trophyDao().getAllTrophies().map {
                    it.copy(isUnlocked = false, currentValue = 0, unlockedAt = null)
                }
                db.trophyDao().updateTrophies(resetTrophies)
                db.openHelper.writableDatabase.execSQL("DELETE FROM daily_stats")
            }
            db.userProfileDao().insertProfile(UserProfileEntity(id = 1))
        }
        viewModel = MainViewModel(app)
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun home_displays_level_hero_safe_streak_daily_goal_combo_and_decks() {
        val totalXp = 25_440L
        val levelInfo = GamificationEngine.getLevelInfo(totalXp)
        val today = System.currentTimeMillis() / (24L * 60 * 60 * 1000)

        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = totalXp,
                    currentLevel = levelInfo.currentLevel,
                    dailyStreak = 5,
                    longestDailyStreak = 5,
                    currentCorrectStreak = 3,
                    highestCorrectStreak = 8,
                    lastActiveEpochDay = today,
                    totalQuestionsAnswered = 120,
                    totalCorrectQuestions = 108,
                    totalWrongQuestions = 12,
                    totalStudySessions = 6
                )
            )
            db.dailyStatDao().insertOrUpdateStat(
                DailyStatEntity(dateEpochDay = today, questionsCompleted = 10, xpEarned = 240)
            )
        }

        composeTestRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                HomeScreen(viewModel = viewModel)
            }
        }

        waitForTag("home_level_streak_strip")
        composeTestRule.onNodeWithText("25,440 Total XP").assertIsDisplayed()
        composeTestRule.onNodeWithText("+240 XP Today").assertIsDisplayed()

        val expectedFraction = "${formatNumber(levelInfo.currentLevelProgressXp)} / " +
            "${formatNumber(levelInfo.nextLevelRequiredXp - levelInfo.currentLevelBaseXp)} XP"
        composeTestRule.onNodeWithTag("home_level_xp_fraction").assertIsDisplayed()
        composeTestRule.onNodeWithText(expectedFraction).assertIsDisplayed()

        // Active streak studied today -> green safe message & slot 6 lit
        composeTestRule.onNodeWithText("Streak safe today").assertIsDisplayed()
        val todayDesc = composeTestRule.onNodeWithTag("streak_day_6")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue("Expected today streak active, got: $todayDesc", todayDesc.contains("Today, streak active"))

        // Daily questions goal ring & Combo tier meter hint
        composeTestRule.onNodeWithTag("home_daily_q_goal_ring").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next trophy: 10 / 25").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 more for 2x").assertIsDisplayed()

        // Settings gear click opens settings
        composeTestRule.onNodeWithTag("settings_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.isShowingSettings.value)
    }

    @Test
    fun home_streak_shows_amber_warning_when_unstudied_today_and_handles_zero_streak() {
        val today = System.currentTimeMillis() / (24L * 60 * 60 * 1000)

        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = 1200L,
                    currentLevel = 2,
                    dailyStreak = 4,
                    longestDailyStreak = 6,
                    currentCorrectStreak = 12,
                    highestCorrectStreak = 12,
                    lastActiveEpochDay = today - 1
                )
            )
        }

        composeTestRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.SUNSET) {
                HomeScreen(viewModel = viewModel)
            }
        }

        waitForTag("home_streak_status_pill")
        composeTestRule.onNodeWithText("Study today to keep your streak alive").assertIsDisplayed()
        val yesterdayDesc = composeTestRule.onNodeWithTag("streak_day_5")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        val todayDesc = composeTestRule.onNodeWithTag("streak_day_6")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(yesterdayDesc.contains("Past day, streak active"))
        assertTrue(todayDesc.contains("Today, pending study"))

        // Combo maxed at 6x (streak == 12)
        composeTestRule.onNodeWithText("Max 6x combo!").assertIsDisplayed()

        // Switch to broken / 0 streak
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = 1200L,
                    currentLevel = 2,
                    dailyStreak = 0,
                    longestDailyStreak = 6,
                    currentCorrectStreak = 0,
                    highestCorrectStreak = 12,
                    lastActiveEpochDay = today - 3
                )
            )
        }
        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithText("Study 1 question today to ignite your streak")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Study 1 question today to ignite your streak").assertIsDisplayed()
    }

    @Test
    fun home_expanded_width_uses_two_side_by_side_columns() {
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(UserProfileEntity(id = 1, totalXp = 5000L, currentLevel = 4))
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalForgeWidthClass provides ForgeWidthClass.EXPANDED) {
                QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.WAVE) {
                    Box(modifier = Modifier.width(1024.dp)) {
                        HomeScreen(viewModel = viewModel)
                    }
                }
            }
        }

        waitForTag("home_expanded_two_column")
        composeTestRule.onNodeWithTag("home_expanded_two_column").assertIsDisplayed()
        val heroBounds = composeTestRule.onNodeWithTag("home_level_streak_strip").getUnclippedBoundsInRoot()
        val decksHeaderBounds = composeTestRule.onNodeWithText("Study Decks").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected Study Decks column (${decksHeaderBounds.left}) to sit to the right of status hero (${heroBounds.right})",
            decksHeaderBounds.left >= heroBounds.right
        )
    }

    @Test
    fun rolling_numbers_do_not_reroll_on_tab_revisit() {
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(id = 1, totalXp = 12_500L, currentLevel = 5, dailyStreak = 3)
            )
        }

        var showHome by mutableStateOf(true)
        composeTestRule.setContent {
            QuizForgeTheme {
                if (showHome) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }

        waitForTag("home_total_xp_text")
        composeTestRule.onNodeWithText("12,500 Total XP").assertIsDisplayed()

        // Dispose Home (simulate switching to another tab) and come back with clock paused
        showHome = false
        composeTestRule.waitForIdle()

        assertEquals(12_500L, ForgeSessionDisplayCache.getLastLong("home_total_xp"))

        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.runOnUiThread { showHome = true }
            var frames = 0
            while (composeTestRule.onAllNodesWithTag("home_total_xp_text").fetchSemanticsNodes().isEmpty() && frames < 6) {
                composeTestRule.mainClock.advanceTimeByFrame()
                frames++
            }
            // Exact target value must already be present within initial frame(s) without rolling from 0 (650ms duration)
            composeTestRule.onNodeWithTag("home_total_xp_text").assertExists()
            val textProp = composeTestRule.onNodeWithTag("home_total_xp_text")
                .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
            assertEquals("12,500 Total XP", textProp)
            // After entrance fade (~160ms), it is visible on screen and still equals 12,500 Total XP
            composeTestRule.mainClock.advanceTimeBy(160L)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("12,500 Total XP").assertIsDisplayed()
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun profile_statistics_and_trophy_room_filters_states_and_detail_sheet() {
        val today = System.currentTimeMillis() / (24L * 60 * 60 * 1000)
        runBlocking(Dispatchers.IO) {
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = 25_440L,
                    currentLevel = 7,
                    dailyStreak = 5,
                    longestDailyStreak = 5,
                    currentCorrectStreak = 3,
                    highestCorrectStreak = 12,
                    totalQuestionsAnswered = 80,
                    totalCorrectQuestions = 72,
                    totalWrongQuestions = 8
                )
            )
            db.dailyStatDao().insertOrUpdateStat(
                DailyStatEntity(dateEpochDay = today - 1, questionsCompleted = 15, xpEarned = 310)
            )
            db.dailyStatDao().insertOrUpdateStat(
                DailyStatEntity(dateEpochDay = today, questionsCompleted = 10, xpEarned = 240)
            )

            val allTrophies = db.trophyDao().getAllTrophies()
            val bronzeUnlocked = allTrophies.first { it.id == "streak_7" }
                .copy(isUnlocked = true, currentValue = 7, unlockedAt = System.currentTimeMillis())
            val silverInProgress = allTrophies.first { it.id == "streak_30" }
                .copy(isUnlocked = false, currentValue = 12)
            db.trophyDao().updateTrophy(bronzeUnlocked)
            db.trophyDao().updateTrophy(silverInProgress)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.STEEL) {
                    ProfileScreen(viewModel = viewModel)
                }
            }
        }

        waitForTag("profile_avatar_badge")
        composeTestRule.onNodeWithText("Medical Student").assertIsDisplayed()
        composeTestRule.onNodeWithText("LVL 7").assertIsDisplayed()
        composeTestRule.onNodeWithText("• 25,440 Total XP").assertIsDisplayed()

        // Statistics: Personal best! shown for Daily Streak (5 == 5 > 0) and 7-day chart rendered
        composeTestRule.onNodeWithTag("daily_streak_personal_best").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_7day_chart").performScrollTo().assertIsDisplayed()

        // Switch to Trophy Room
        composeTestRule.onNodeWithTag("profile_tab_trophies").performClick()
        composeTestRule.waitForIdle()
        waitForTag("trophy_summary_header")
        composeTestRule.onNodeWithText("1 / 19 unlocked").assertIsDisplayed()

        // Verify all 5 filter chips are on ONE horizontal row (same top coordinate)
        val filterTags = listOf(
            "tier_filter_all",
            "tier_filter_bronze",
            "tier_filter_silver",
            "tier_filter_gold",
            "tier_filter_platinum"
        )
        val tops = filterTags.map {
            composeTestRule.onNodeWithTag(it).getUnclippedBoundsInRoot().top.value
        }
        assertTrue(
            "Expected single-row tier filters, got top coordinates: $tops",
            tops.max() - tops.min() <= 2f
        )

        // Verify 3 distinct trophy card states via stateDescription (scroll LazyColumn cleanly)
        val unlockedState = composeTestRule.onNodeWithTag("trophy_card_streak_7")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        composeTestRule.onNodeWithTag("trophy_list").performScrollToNode(hasTestTag("trophy_card_streak_30"))
        val inProgressState = composeTestRule.onNodeWithTag("trophy_card_streak_30")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        composeTestRule.onNodeWithTag("trophy_list").performScrollToNode(hasTestTag("trophy_card_streak_100"))
        val untouchedState = composeTestRule.onNodeWithTag("trophy_card_streak_100")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Unlocked", unlockedState)
        assertEquals("In progress", inProgressState)
        assertEquals("Locked", untouchedState)

        // Filter to GOLD and confirm bronze unlocked card is excluded while gold card is shown
        composeTestRule.onNodeWithTag("tier_filter_gold").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("trophy_card_streak_7").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("trophy_card_streak_100").assertIsDisplayed()

        // Tap a trophy -> opens TrophyDetailBottomSheet
        composeTestRule.onNodeWithTag("trophy_card_streak_100").performClick()
        composeTestRule.waitForIdle()
        waitForTag("trophy_detail_sheet")
        composeTestRule.onNodeWithTag("trophy_detail_sheet").assertIsDisplayed()
    }
}
