package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.study.SessionOutcome
import com.example.domain.study.StudySessionEngine
import com.example.ui.screens.SessionSummaryScreen
import com.example.ui.screens.StudySessionScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class SessionSummaryCelebrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    private fun waitForText(text: String) {
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    private fun buildCard(cardId: Long, question: String, correctText: String): CardWithOptions {
        return CardWithOptions(
            card = CardEntity(
                id = cardId,
                deckId = 1L,
                question = question,
                type = "single",
                explanation = "Explanation $cardId"
            ),
            options = listOf(
                OptionEntity(
                    id = cardId * 100L + 1L,
                    cardId = cardId,
                    optionIndex = 0,
                    text = correctText,
                    isCorrect = true,
                    dueDate = System.currentTimeMillis() - 10_000L
                ),
                OptionEntity(
                    id = cardId * 100L + 2L,
                    cardId = cardId,
                    optionIndex = 1,
                    text = "Distractor $cardId",
                    isCorrect = false,
                    dueDate = System.currentTimeMillis() - 10_000L
                )
            )
        )
    }

    @Test
    fun `flawless round displays accuracy ring and tap anywhere skips to final buttons`() {
        val outcome = SessionOutcome(
            totalOriginalQuestions = 5,
            questionsRight = 5,
            questionsWrong = 0,
            totalXpGained = 150,
            newTrophiesUnlocked = emptyList(),
            isLevelUp = false,
            newLevel = 1
        )
        var newSessionClicks = 0
        var exitClicks = 0

        composeTestRule.setContent {
            QuizForgeTheme {
                SessionSummaryScreen(
                    outcome = outcome,
                    onExitSession = { exitClicks++ },
                    onNewSession = { newSessionClicks++ },
                    sessionKey = 101,
                    currentTotalXp = 150L,
                    dailyStreak = 2,
                    didDailyStreakIncreaseToday = true
                )
            }
        }

        // Wait for emblem/title and tap anywhere to skip straight to final state
        waitForText("Flawless Round!")
        composeTestRule.onNodeWithText("Flawless Round!").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("summary_accuracy_ring").assertIsDisplayed()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()
        composeTestRule.onNodeWithText("+150 XP").assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_streak_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_session_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("exit_session_button").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, newSessionClicks)
        assertEquals(1, exitClicks)
    }

    @Test
    fun `level up takeover precedes queued trophy modals and does not replay on state restoration`() {
        val trophyOne = TrophyEntity(
            id = "t_streak_3",
            code = "STREAK_3",
            title = "Hat Trick",
            description = "Get 3 correct answers in a row",
            category = "CORRECT_STREAK",
            tier = "BRONZE",
            targetValue = 3,
            currentValue = 3,
            isUnlocked = true
        )
        val trophyTwo = TrophyEntity(
            id = "t_level_2",
            code = "LEVEL_2",
            title = "Rising Scholar",
            description = "Reach Level 2",
            category = "LEVEL",
            tier = "GOLD",
            targetValue = 2,
            currentValue = 2,
            isUnlocked = true
        )
        val outcome = SessionOutcome(
            totalOriginalQuestions = 4,
            questionsRight = 3,
            questionsWrong = 1,
            totalXpGained = 120,
            newTrophiesUnlocked = listOf(trophyOne, trophyTwo),
            isLevelUp = true,
            newLevel = 2
        )

        composeTestRule.mainClock.autoAdvance = false
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent {
            QuizForgeTheme {
                // startXp = 540 - 120 = 420 (Level 1), endXp = 540 (Level 2) -> real level up!
                SessionSummaryScreen(
                    outcome = outcome,
                    onExitSession = {},
                    onNewSession = {},
                    sessionKey = 202,
                    currentTotalXp = 540L,
                    dailyStreak = 1,
                    didDailyStreakIncreaseToday = false
                )
            }
        }

        // Advance just past title reveal (280ms); Level Up modal has NOT opened yet
        composeTestRule.mainClock.advanceTimeBy(340L)
        composeTestRule.onNodeWithText("Solid Session!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("level_up_overlay").assertDoesNotExist()

        // Tap anywhere to skip choreography -> Level Up takeover opens first
        composeTestRule.onNodeWithText("Solid Session!").performClick()
        composeTestRule.mainClock.autoAdvance = true
        waitForTag("level_up_overlay")

        composeTestRule.onNodeWithText("LEVEL UP!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("trophy_unlock_overlay").assertDoesNotExist()
        // Dismiss Level Up modal
        composeTestRule.onNodeWithTag("level_up_continue_button").performClick()

        // First queued trophy modal opens
        waitForTag("trophy_unlock_overlay")
        composeTestRule.onNodeWithTag("trophy_unlock_overlay")
            .assertIsDisplayed()
            .assert(hasText("Hat Trick"))
        composeTestRule.onNodeWithText("Next Trophy (1 left)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("trophy_continue_button").performClick()
        composeTestRule.waitForIdle()

        // Second queued trophy modal opens
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodes(
                hasTestTag("trophy_unlock_overlay") and hasText("Rising Scholar")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("trophy_unlock_overlay")
            .assertIsDisplayed()
            .assert(hasText("Rising Scholar"))
        composeTestRule.onNodeWithTag("trophy_continue_button").performClick()
        composeTestRule.waitForIdle()

        // Both modals dismissed; summary trophy cards & buttons visible
        composeTestRule.onAllNodesWithTag("level_up_overlay").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("trophy_unlock_overlay").assertCountEquals(0)
        composeTestRule.onNodeWithTag("summary_trophy_card_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_trophy_card_1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_session_button").performScrollTo().assertIsDisplayed()

        // No streak card since didDailyStreakIncreaseToday = false
        composeTestRule.onAllNodesWithTag("summary_streak_card").assertCountEquals(0)

        // Simulate rotation / state restoration -> celebrations must NOT replay
        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("level_up_overlay").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("trophy_unlock_overlay").assertCountEquals(0)
        composeTestRule.onNodeWithTag("new_session_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `in-session combo tier banner triggers on 1_5x streak and never blocks Next Question`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val db = QuizForgeDatabase.getInstance(app)
        val repo = QuizForgeRepository(db, app)
        runBlocking {
            db.deckDao().insertDeck(DeckEntity(id = 1L, name = "Neuro", colorHex = "#6366F1"))
            val profile = repo.getOrCreateUserProfile()
            db.userProfileDao().updateProfile(profile.copy(currentCorrectStreak = 0))
        }
        val cards = listOf(
            buildCard(1L, "Question One?", "Answer One"),
            buildCard(2L, "Question Two?", "Answer Two"),
            buildCard(3L, "Question Three?", "Answer Three")
        )
        val engine = StudySessionEngine(
            repository = repo,
            sourceName = "Neuro",
            sourceType = "DECK",
            initialCards = cards
        )

        composeTestRule.setContent {
            QuizForgeTheme {
                StudySessionScreen(engine = engine, viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Q1 -> streak becomes 1 (1.0x, no banner)
        composeTestRule.onNodeWithTag("reveal_answers_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Answer One").performClick()
        waitForTag("next_question_button")
        composeTestRule.onNodeWithTag("next_question_button").performClick()
        composeTestRule.waitForIdle()

        // Q2 -> streak becomes 2 (1.5x -> banner triggers, and Next Question remains immediately clickable)
        composeTestRule.onNodeWithTag("reveal_answers_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithText("Answer Two").performClick()
            val deadline = System.currentTimeMillis() + 5000L
            while (
                composeTestRule.onAllNodesWithTag("combo_tier_banner").fetchSemanticsNodes().isEmpty() &&
                System.currentTimeMillis() < deadline
            ) {
                composeTestRule.mainClock.advanceTimeByFrame()
                Thread.sleep(20L)
            }
            composeTestRule.onNodeWithTag("combo_tier_banner").assertExists()
            composeTestRule.onNodeWithText("1.5x COMBO!").assertExists()

            // Immediately advance to Q3 while banner is on screen to prove non-blocking interaction
            composeTestRule.onNodeWithTag("next_question_button").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
        waitForText("Question Three?")
        composeTestRule.onNodeWithText("Question Three?").assertIsDisplayed()
    }

    @Test
    fun `reduced motion and all eight themes light and dark render summary cleanly`() {
        val outcome = SessionOutcome(
            totalOriginalQuestions = 3,
            questionsRight = 1,
            questionsWrong = 2,
            totalXpGained = 20,
            newTrophiesUnlocked = emptyList(),
            isLevelUp = false,
            newLevel = 1
        )
        var gradient by mutableStateOf(AppGradientTheme.ORIGINAL)
        var dark by mutableStateOf(false)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.4f)
            ) {
                QuizForgeTheme(darkTheme = dark, gradientTheme = gradient) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        SessionSummaryScreen(
                            outcome = outcome,
                            onExitSession = {},
                            onNewSession = {},
                            sessionKey = 303,
                            currentTotalXp = 200L,
                            dailyStreak = 3,
                            didDailyStreakIncreaseToday = true
                        )
                    }
                }
            }
        }

        for (theme in AppGradientTheme.entries) {
            for (isDark in listOf(false, true)) {
                composeTestRule.runOnUiThread {
                    gradient = theme
                    dark = isDark
                }
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithText("Session Complete").assertIsDisplayed()
                composeTestRule.onNodeWithTag("summary_accuracy_ring").assertIsDisplayed()
                composeTestRule.onNodeWithTag("new_session_button").performScrollTo().assertIsDisplayed()
            }
        }
    }
}
