package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.repository.QuizForgeRepository
import com.example.domain.fsrs.AnkiRating
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import com.example.ui.screens.StudySessionScreen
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
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class StudyBacktrackingUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tapping progress bubble revisits completed card without double xp and allows 1-tap rating override`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val db = QuizForgeDatabase.getInstance(app)
        val repo = QuizForgeRepository(db, app)

        runBlocking {
            db.userProfileDao().insertProfile(UserProfileEntity(id = 1))
            val deckId = repo.insertDeck("Pharmacology", colorHex = "#651B9E")
            repo.saveCardWithOptions(
                deckId = deckId,
                question = "First-line antidote for acetaminophen overdose?",
                type = "single",
                options = listOf("N-acetylcysteine" to true, "Flumazenil" to false),
                explanation = "Replenishes hepatic glutathione."
            )
            repo.saveCardWithOptions(
                deckId = deckId,
                question = "Antidote for heparin overdose?",
                type = "single",
                options = listOf("Protamine sulfate" to true, "Vitamin K" to false),
                explanation = "Binds heparin ionically."
            )
        }

        val cards = runBlocking { repo.getAllCardsWithOptions().takeLast(2) }
        val engine = StudySessionEngine(
            repository = repo,
            sourceName = "Pharmacology",
            sourceType = "DECK",
            initialCards = cards,
            config = StudySessionConfig(directAnswerMode = true)
        )

        composeRule.setContent {
            QuizForgeTheme {
                StudySessionScreen(engine = engine, viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // Previous backward arrow button is removed; progress bubbles handle navigation
        assertEquals(0, composeRule.onAllNodesWithTag("previous_question_button").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("progress_segment_0").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_segment_1").assertIsDisplayed()

        // Answer Q1 cleanly
        composeRule.onNodeWithText("N-acetylcysteine").performClick()
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("completion_feedback_dock").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Auto-rating status and 4 rating buttons appear
        composeRule.onNodeWithTag("anki_auto_status_label").assertIsDisplayed()
        composeRule.onNodeWithTag("anki_rate_easy").assertIsDisplayed()
        composeRule.onNodeWithTag("anki_rate_good").assertIsDisplayed()
        composeRule.onNodeWithTag("anki_rate_hard").assertIsDisplayed()
        composeRule.onNodeWithTag("anki_rate_again").assertIsDisplayed()

        val xpAfterQ1 = engine.currentQuestionState.value!!.awardedXp
        val totalProfileXpAfterQ1 = runBlocking { repo.getOrCreateUserProfile().totalXp }

        // Advance to Q2
        composeRule.onNodeWithTag("next_question_button").performClick()
        composeRule.waitForIdle()

        // Tap progress_segment_0 bubble directly under "Question 2 of 2" to inspect Q1
        composeRule.onNodeWithTag("progress_segment_0").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reviewing_past_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("jump_to_current_button").assertIsDisplayed()
        assertEquals(true, engine.currentQuestionState.value!!.isReviewingPastCard)

        // Override Q1 rating to Hard in 1 tap while reviewing past card
        composeRule.onNodeWithTag("anki_rate_hard").performClick()
        composeRule.waitUntil(5000L) {
            engine.currentQuestionState.value?.selectedAnkiRating == AnkiRating.HARD
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Override: Hard").assertIsDisplayed()

        // XP must NOT be double-awarded on revisit
        assertEquals(xpAfterQ1, engine.currentQuestionState.value!!.awardedXp)
        assertEquals(totalProfileXpAfterQ1, runBlocking { repo.getOrCreateUserProfile().totalXp })

        // Tap active Q2 bubble to jump straight back to Q2
        composeRule.onNodeWithTag("progress_segment_1").performClick()
        composeRule.waitForIdle()
        assertEquals(false, engine.currentQuestionState.value!!.isReviewingPastCard)
    }
}
