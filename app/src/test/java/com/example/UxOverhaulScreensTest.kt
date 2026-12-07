package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.LibrarySortMode
import com.example.data.local.entities.SessionRecordEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudySessionConfig
import com.example.ui.components.ForgeSessionDisplayCache
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class UxOverhaulScreensTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetPrefs() {
        ForgeSessionDisplayCache.reset()
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("quizforge_settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun waitForActiveEngine(viewModel: MainViewModel) {
        val startTime = System.currentTimeMillis()
        while (viewModel.activeStudyEngine.value == null && System.currentTimeMillis() - startTime < 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50L)
        }
        assertNotNull(viewModel.activeStudyEngine.value)
        composeRule.waitForIdle()
    }

    @Test
    fun `home shows due queue card and opens study options bottom sheet`() {
        val viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.userProfile.value != null
        }
        runBlocking {
            withContext(Dispatchers.IO) {
                if (viewModel.repository.getAllCardsWithOptions().isEmpty()) {
                    val deckId = viewModel.repository.insertDeck("High-Yield Core", colorHex = "#E91E63")
                    for (i in 1..6) {
                        viewModel.repository.saveCardWithOptions(
                            cardId = 0L,
                            deckId = deckId,
                            question = "Sample physiology question $i?",
                            type = "single",
                            options = listOf("Correct $i" to true, "Distractor $i" to false)
                        )
                    }
                }
            }
        }
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.allCardsWithOptions.value.isNotEmpty() &&
                composeRule.onAllNodesWithTag("home_due_queue_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_due_queue_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_due_customize_button").performScrollTo().performClick()
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("study_options_bottom_sheet").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("study_options_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("study_opt_size_5").performClick()
        composeRule.onNodeWithTag("study_opt_direct_mode_switch").performClick()
        composeRule.onNodeWithTag("study_opt_start_button").performClick()

        waitForActiveEngine(viewModel)

        val engine = viewModel.activeStudyEngine.value!!
        assertEquals(5, engine.config.roundSize)
        assertTrue(engine.config.directAnswerMode)
        assertEquals(QuestionPhase.ANSWERING, engine.currentQuestionState.value?.phase)
    }

    @Test
    fun `direct mode session completes with breakdown and review missed flow`() {
        val viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.userProfile.value != null
        }
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                viewModel.database.userProfileDao().insertProfile(UserProfileEntity(id = 1))
                deckId = viewModel.repository.insertDeck("Cardiology Quick", colorHex = "#E91E63")
                viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "Which valve separates LA and LV?",
                    type = "single",
                    options = listOf(
                        "Mitral valve" to true,
                        "Tricuspid valve" to false,
                        "Pulmonic valve" to false
                    ),
                    explanation = "Mitral (bicuspid) valve sits between LA and LV."
                )
            }
        }

        val deck = runBlocking { withContext(Dispatchers.IO) { viewModel.database.deckDao().getAllDecks().first { it.id == deckId } } }
        composeRule.runOnUiThread {
            viewModel.startDeckSession(
                deck,
                StudySessionConfig(roundSize = 5, directAnswerMode = true)
            )
        }
        waitForActiveEngine(viewModel)

        // Badge indicates Direct mode and no reveal dock blocks tapping options directly
        composeRule.onNodeWithTag("study_session_mode_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Tricuspid valve").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.activeStudyEngine.value?.currentQuestionState?.value?.incorrectAttemptsCount == 1
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Pulmonic valve").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("next_question_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Advance past COMPLETED_WRONG into re-queued retry
        composeRule.onNodeWithTag("next_question_button").performClick()
        composeRule.waitForIdle()

        // Answer re-queued card cleanly
        composeRule.onNodeWithText("Mitral valve").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("next_question_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("next_question_button").performClick()

        // Summary displays breakdown & Review Missed (1)
        composeRule.waitUntil(timeoutMillis = 5000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("new_session_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("summary_breakdown_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("summary_breakdown_list").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("review_missed_button").performScrollTo().performClick()
        waitForActiveEngine(viewModel)
        assertTrue(viewModel.activeStudyEngine.value != null)
    }

    @Test
    fun `library displays sort filter strip and deck detail supports search preview and export`() {
        val viewModel = ViewModelProvider(composeRule.activity)[com.example.ui.viewmodels.MainViewModel::class.java]
        composeRule.waitUntil(timeoutMillis = 5000) {
            viewModel.userProfile.value != null
        }
        var deckId = 0L
        var cardOneId = 0L
        var cardTwoId = 0L

        runBlocking {
            withContext(Dispatchers.IO) {
                viewModel.database.userProfileDao().insertProfile(UserProfileEntity(id = 1))
                deckId = viewModel.repository.insertDeck("Renal Physiology", colorHex = "#00BCD4")
                cardOneId = viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "Where does loop diuretic act?",
                    type = "single",
                    options = listOf("Thick ascending limb" to true, "Collecting duct" to false),
                    explanation = "Blocks NKCC2 cotransporter."
                )
                cardTwoId = viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "Which hormone increases aquaporin-2?",
                    type = "single",
                    options = listOf("ADH" to true, "Aldosterone" to false),
                    explanation = "V2 receptor activation."
                )
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_sort_filter_row").assertIsDisplayed()
        composeRule.onNodeWithTag("sort_chip_alphabetical").performClick()
        composeRule.waitForIdle()
        assertEquals(LibrarySortMode.ALPHABETICAL, viewModel.librarySortMode.value)

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deck_card_$deckId").performClick()
        composeRule.waitForIdle()

        // Customize button
        composeRule.onNodeWithTag("deck_detail_customize_button").assertIsDisplayed()

        // Toggle answer preview
        composeRule.onNodeWithTag("deck_detail_preview_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("question_card_$cardOneId").performScrollTo()
        composeRule.onNodeWithTag("question_preview_$cardOneId", useUnmergedTree = true).assertIsDisplayed()

        // Search inside deck filters down to matching question
        composeRule.onNodeWithTag("deck_detail_search_input").performScrollTo().performTextInput("aquaporin")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("question_card_$cardTwoId").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("question_card_$cardOneId").fetchSemanticsNodes().isEmpty())

        // Overflow menu includes CSV Export
        composeRule.onNodeWithTag("deck_detail_more_menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_menu_export_csv").assertIsDisplayed()
    }

    @Test
    fun `profile history tab shows sessions and weak spots and settings toggles persist`() {
        val viewModel = ViewModelProvider(composeRule.activity)[com.example.ui.viewmodels.MainViewModel::class.java]
        var sessionId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                val deckId = viewModel.repository.insertDeck("Neuro Exam", colorHex = "#8B3DFF")
                val cardId = viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "Cranial nerve for pupil constriction?",
                    type = "single",
                    options = listOf("CN III" to true, "CN II" to false),
                    explanation = "Edinger-Westphal nucleus."
                )
                val card = viewModel.repository.getCardsWithOptionsForDeck(deckId).first()
                viewModel.database.optionDao().updateOption(card.options.first().copy(lapses = 3))
                sessionId = viewModel.database.sessionRecordDao().insertSession(
                    SessionRecordEntity(
                        sourceType = "DECK",
                        sourceName = "Neuro Exam",
                        questionsAttempted = 5,
                        questionsCorrect = 4,
                        questionsWrong = 1,
                        xpGained = 80
                    )
                )
                assertTrue(cardId > 0L)
            }
        }

        // Profile -> History tab
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_tab_history").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("profile_history_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_weak_spots_card").assertIsDisplayed()
        composeRule.onNodeWithTag("drill_weakest_button").assertIsDisplayed()
        composeRule.onNodeWithTag("session_history_item_$sessionId").assertIsDisplayed()

        // Navigate back to Home -> Settings -> Study & Reminders + Export All CSV
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reminders_master_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(viewModel.remindersEnabled.value)

        composeRule.onNodeWithTag("default_direct_mode_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.defaultDirectMode.value)

        composeRule.onNodeWithTag("export_all_csv_setting_item").performScrollTo().assertIsDisplayed()
    }
}
