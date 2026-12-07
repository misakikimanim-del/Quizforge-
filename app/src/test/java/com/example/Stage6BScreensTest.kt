package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.ViewModelProvider
import com.example.ui.screens.AI_MASTER_PROMPT
import com.example.ui.screens.CSV_SAMPLE_TEMPLATE
import com.example.ui.theme.AppGradientTheme
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class Stage6BScreensTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            viewModel.userProfile.value != null
        }
        viewModel.setDefaultRoundSize(10)
        viewModel.setDefaultDueOnly(false)
        viewModel.setDefaultDirectMode(false)
        runBlocking {
            withContext(Dispatchers.IO) {
                val db = viewModel.database
                db.folderDao().getAllFolders().forEach { db.folderDao().deleteFolder(it) }
                db.deckDao().getAllDecks().forEach { db.deckDao().deleteDeck(it) }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `search screen supports OR and AND tag filters, reuses library cards, and collapses matching questions by default`() {
        var folderId = 0L
        var renalDeckId = 0L
        var cardioDeckId = 0L
        var renalTagId = 0L
        var cardioTagId = 0L

        runBlocking {
            withContext(Dispatchers.IO) {
                folderId = viewModel.repository.createFolder("Renal Block", "#E91E63")
                renalDeckId = viewModel.repository.insertDeck("Electrolytes Review", colorHex = "#00BCD4")
                cardioDeckId = viewModel.repository.insertDeck("Cardiac Valves", colorHex = "#FF9800")

                viewModel.repository.addDeckToFolder(folderId, renalDeckId)

                renalTagId = viewModel.repository.getOrCreateTag("Renal").id
                cardioTagId = viewModel.repository.getOrCreateTag("Cardio").id
                viewModel.repository.addTagToDeck(renalDeckId, renalTagId)
                viewModel.repository.addTagToDeck(cardioDeckId, cardioTagId)

                viewModel.repository.saveCardWithOptions(
                    deckId = renalDeckId,
                    question = "Which electrolyte shifts extracellularly in insulin deficiency?",
                    type = "single",
                    explanation = "Insulin drives potassium into cells.",
                    options = listOf(
                        "Potassium" to true,
                        "Magnesium" to false,
                        "Sodium" to false,
                        "Chloride" to false
                    )
                )
            }
        }

        composeRule.onNodeWithTag("tab_search").performClick()
        composeRule.waitForIdle()

        // Both Folder and Deck reuse Library cards
        composeRule.onNodeWithTag("folder_card_$folderId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$renalDeckId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$cardioDeckId").assertIsDisplayed()

        // Matching Questions collapsed by default
        composeRule.onNodeWithTag("matching_questions_toggle").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(
            "Which electrolyte shifts extracellularly in insulin deficiency?"
        ).assertCountEquals(0)

        // Expanding Matching Questions reveals the card
        composeRule.onNodeWithTag("matching_questions_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            "Which electrolyte shifts extracellularly in insulin deficiency?"
        ).performScrollTo().assertIsDisplayed()

        // Filter with OR vs AND across two distinct tags
        composeRule.onNodeWithTag("search_tag_$renalTagId").performClick()
        composeRule.onNodeWithTag("search_tag_$cardioTagId").performClick()
        composeRule.waitForIdle()

        // OR mode -> shows both decks
        composeRule.onNodeWithTag("deck_card_$renalDeckId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$cardioDeckId").assertIsDisplayed()

        // AND mode -> no deck has both Renal and Cardio tags, shows empty state
        composeRule.onNodeWithTag("mode_and_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithText("No matching results").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("search_empty_state").assertIsDisplayed()

        // Back to OR mode, clear tags, search by question text
        composeRule.onNodeWithTag("mode_or_button").performClick()
        composeRule.onNodeWithTag("search_tag_$renalTagId").performClick()
        composeRule.onNodeWithTag("search_tag_$cardioTagId").performClick()
        composeRule.onNodeWithTag("search_input_field").performTextInput("insulin")
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithText("Matching Questions (1)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("matching_questions_toggle").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `random study mode displays stats and sprint chip and launches session cleanly`() {
        runBlocking {
            withContext(Dispatchers.IO) {
                val deckId = viewModel.repository.insertDeck("Board Sprint Deck", colorHex = "#651B9E")
                viewModel.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "First random sprint question?",
                    type = "single",
                    explanation = "Explanation",
                    options = listOf(
                        "Choice A" to true,
                        "Choice B" to false,
                        "Choice C" to false,
                        "Choice D" to false
                    )
                )
            }
        }

        composeRule.onNodeWithTag("tab_random").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithText("1").fetchSemanticsNodes().size >= 2 &&
                composeRule.onAllNodes(isEnabled()).fetchSemanticsNodes().any { node ->
                    node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" } == "launch_random_mode_button"
                }
        }

        composeRule.onNodeWithTag("random_dice_emblem").assertIsDisplayed()
        composeRule.onNodeWithText("10 questions - due cards first").assertIsDisplayed()
        composeRule.onNodeWithText("Active Decks").assertIsDisplayed()
        composeRule.onNodeWithText("Total Questions").assertIsDisplayed()

        composeRule.onNodeWithTag("launch_random_mode_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("exit_study_session_button").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.activeStudyEngine.value != null
        }
        assertNotNull(viewModel.activeStudyEngine.value)
    }

    @Test
    fun `settings screen switches dark mode, all 9 gradients, volume slider, and expandable about cards`() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        // All grouped section headings present
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("Gradient & Custom Theme").performScrollTo().assertIsDisplayed()

        // Toggle dark mode
        val initialDark = viewModel.isDarkMode.value
        composeRule.onNodeWithTag("dark_mode_switch").performClick()
        composeRule.waitForIdle()
        assertEquals(!initialDark, viewModel.isDarkMode.value)

        // Test all 4 gradient cards
        AppGradientTheme.entries.forEach { option ->
            composeRule.onNodeWithTag("gradient_theme_${option.id}")
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
            assertEquals(option, viewModel.gradientTheme.value)
        }

        // Sound section: slider & test button
        composeRule.onNodeWithTag("chime_volume_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chime_volume_slider").performTouchInput {
            swipeLeft()
            swipeRight()
        }
        composeRule.onNodeWithTag("test_chime_button").performClick()
        composeRule.waitForIdle()

        // About cards: only 1st card ("100% Offline-First") open by default
        composeRule.onNodeWithTag("about_row_offline").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(
            "QuizForge persists all decks, cards, folders, FSRS memory parameters, user progression, and study records locally in an encrypted Room database without external telemetry."
        ).assertCountEquals(1)

        composeRule.onNodeWithTag("about_row_fsrs").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(
            "Free Spaced Repetition Scheduler (FSRS) is applied independently to every answer option within a medical question. True Positives and True Negatives earn 'Good', while False Positives and False Negatives trigger 'Again' for rigorous board prep."
        ).assertCountEquals(0)

        composeRule.onNodeWithTag("about_row_version").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(
            "QuizForge v1.1.0 • Medical Board Study & Active Recall Engine."
        ).assertCountEquals(0)

        // Expanding FSRS reveals its body
        composeRule.onNodeWithTag("about_row_fsrs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            "Free Spaced Repetition Scheduler (FSRS) is applied independently to every answer option within a medical question. True Positives and True Negatives earn 'Good', while False Positives and False Negatives trigger 'Again' for rigorous board prep."
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `upload instructions preserves exact prompt and CSV template and morphs copy buttons`() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("upload_instructions_setting_item")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // 3-step visual header
        composeRule.onNodeWithText("1) Copy the master prompt").assertIsDisplayed()
        composeRule.onNodeWithText("2) Paste it into ChatGPT/Gemini/Claude with your notes").assertIsDisplayed()
        composeRule.onNodeWithText("3) Import the CSV in QuizForge").assertIsDisplayed()

        // Expand/collapse Master Prompt preview
        composeRule.onNodeWithTag("toggle_master_prompt_button").performScrollTo()
        composeRule.onNodeWithText("Show full prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_master_prompt_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_master_prompt_button").performScrollTo()
        composeRule.onNodeWithText("Show less").assertIsDisplayed()

        // Copy Master Prompt -> morphs to Copied & clipboard matches AI_MASTER_PROMPT byte-for-byte
        composeRule.onNodeWithTag("copy_master_prompt_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val clipboard = composeRule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copiedPrompt = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals(AI_MASTER_PROMPT, copiedPrompt)
        composeRule.onAllNodesWithText("Copied").fetchSemanticsNodes().let {
            assertTrue("Expected at least one Copied label", it.isNotEmpty())
        }

        // Copy Sample CSV Template -> morphs to Copied & clipboard matches CSV_SAMPLE_TEMPLATE byte-for-byte
        composeRule.onNodeWithTag("copy_sample_csv_template_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val copiedCsv = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals(CSV_SAMPLE_TEMPLATE, copiedCsv)

        // Formatting Tips & Rules toggles open smoothly
        composeRule.onNodeWithTag("formatting_tips_toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(
            "• Quotation marks: Any field containing commas, quotation marks, or line breaks must be enclosed in double quotes.",
            substring = true
        ).fetchSemanticsNodes().let {
            assertTrue("Expected formatting tips body to expand", it.isNotEmpty())
        }
    }
}
