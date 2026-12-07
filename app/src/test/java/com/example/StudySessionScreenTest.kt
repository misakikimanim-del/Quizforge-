package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.study.StudySessionEngine
import com.example.ui.components.QuestionTagRow
import com.example.ui.components.shortenLastDoneLabel
import com.example.ui.screens.StudySessionScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.theme.contrastRatio
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class StudySessionScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildCard(
        cardId: Long,
        question: String,
        type: String,
        optionsSpec: List<Pair<String, Boolean>>,
        explanation: String? = "Clinical explanation for card $cardId."
    ): CardWithOptions {
        return CardWithOptions(
            card = CardEntity(
                id = cardId,
                deckId = 1L,
                question = question,
                type = type,
                explanation = explanation
            ),
            options = optionsSpec.mapIndexed { idx, (text, correct) ->
                OptionEntity(
                    id = cardId * 100L + idx + 1L,
                    cardId = cardId,
                    optionIndex = idx,
                    text = text,
                    isCorrect = correct,
                    dueDate = System.currentTimeMillis() - 10_000L
                )
            }
        )
    }

    private fun createEngineAndViewModel(cards: List<CardWithOptions>): Pair<StudySessionEngine, MainViewModel> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val db = QuizForgeDatabase.getInstance(app)
        runBlocking {
            db.deckDao().insertDeck(DeckEntity(id = 1L, name = "Cardiology", colorHex = "#E91E63"))
        }
        val repo = QuizForgeRepository(db, app)
        val engine = StudySessionEngine(
            repository = repo,
            sourceName = "Cardiology",
            sourceType = "DECK",
            initialCards = cards
        )
        return engine to vm
    }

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

    @Test
    fun `single choice right and wrong with re-queue and explanation`() {
        val q1 = buildCard(
            cardId = 1L,
            question = "First-line treatment for anaphylaxis?",
            type = "single",
            optionsSpec = listOf(
                "Intramuscular epinephrine" to true,
                "Oral diphenhydramine" to false,
                "Inhaled salbutamol" to false
            )
        )
        val q2 = buildCard(
            cardId = 2L,
            question = "Which cranial nerve mediates the corneal reflex efferent limb?",
            type = "single",
            optionsSpec = listOf(
                "CN VII (Facial)" to true,
                "CN V1 (Ophthalmic)" to false,
                "CN III (Oculomotor)" to false
            )
        )
        val (engine, vm) = createEngineAndViewModel(listOf(q1, q2))

        composeTestRule.setContent {
            QuizForgeTheme {
                StudySessionScreen(engine = engine, viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Before Q1 completion, 1 question remains after Q1
        composeTestRule.onNodeWithText("1 to go").assertIsDisplayed()

        // Reveal Q1 and answer correctly on first attempt
        composeTestRule.onNodeWithTag("reveal_answers_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Intramuscular epinephrine").performClick()
        waitForTag("completion_feedback_dock")

        composeTestRule.onNodeWithTag("completion_feedback_dock").assertIsDisplayed()
        composeTestRule.onNodeWithText("Correct!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("next_question_button").performClick()
        composeTestRule.waitForIdle()

        // On Q2 (last of 2), remaining pill shows "Last question!"
        composeTestRule.onNodeWithText("Last question!").assertIsDisplayed()

        // Reveal Q2, make 1st mistake -> verify try-again strip + 1 left pip, then 2nd mistake -> re-queue + explanation
        composeTestRule.onNodeWithTag("reveal_answers_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("CN V1 (Ophthalmic)").performClick()
        waitForTag("feedback_message_strip")
        composeTestRule.onNodeWithTag("feedback_message_strip").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 left").assertIsDisplayed()

        composeTestRule.onNodeWithText("CN III (Oculomotor)").performClick()
        waitForText("Not quite, review the answers above")

        composeTestRule.onNodeWithText("Not quite, review the answers above").assertIsDisplayed()
        // Re-queue expands queue to 3, so remaining pill updates from "Last question!" to "1 to go"
        composeTestRule.onNodeWithText("Question 2 of 3").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 to go").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Segment 3: requeued").assertIsDisplayed()
        composeTestRule.onNodeWithTag("question_explanation_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `multi choice mistake then recovery shows positive strip and second-try completion`() {
        val multiCard = buildCard(
            cardId = 10L,
            question = "Select all triad features of Horner syndrome:",
            type = "multi",
            optionsSpec = listOf(
                "Ptosis" to true,
                "Miosis" to true,
                "Mydriasis" to false,
                "Exophthalmos" to false
            )
        )
        val (engine, vm) = createEngineAndViewModel(listOf(multiCard))

        composeTestRule.setContent {
            QuizForgeTheme {
                StudySessionScreen(engine = engine, viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Select all").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Select all correct answers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reveal_answers_button").performClick()
        composeTestRule.waitForIdle()

        // 1st tap wrong
        composeTestRule.onNodeWithText("Mydriasis").performClick()
        waitForText("1 left")
        composeTestRule.onNodeWithText("1 left").assertIsDisplayed()

        // 2nd tap correct (still more to go) -> positive guidance, NOT error copy
        composeTestRule.onNodeWithText("Ptosis").performClick()
        waitForText("Nice! 1 more correct answer to go.")
        composeTestRule.onNodeWithText("Nice! 1 more correct answer to go.").assertIsDisplayed()

        // Final correct tap completes with second-try recovery headline
        composeTestRule.onNodeWithText("Miosis").performClick()
        waitForText("Got it on the second try")
        composeTestRule.onNodeWithText("Got it on the second try").assertIsDisplayed()
    }

    @Test
    fun `ten options long vignette large font scale and all eight themes render cleanly`() {
        val longQuestion = "A 68-year-old man with a history of hypertension, type 2 diabetes mellitus, " +
            "and stage 3 chronic kidney disease presents to the emergency department with 3 hours of " +
            "crushing substernal chest pain radiating to the left jaw, diaphoresis, and dyspnea. " +
            "Vital signs show BP 92/58 mmHg, HR 112/min, RR 24/min, SpO2 91% on room air. " +
            "ECG reveals ST-segment elevations in leads II, III, and aVF."
        val tenOptions = (1..10).map { idx ->
            "Management step option #$idx involving extended clinical detail and hemodynamic assessment" to (idx == 1)
        }
        val heavyCard = buildCard(
            cardId = 99L,
            question = longQuestion,
            type = "single",
            optionsSpec = tenOptions
        )
        val (engine, vm) = createEngineAndViewModel(listOf(heavyCard))
        engine.revealAnswers()

        var activeGradient by mutableStateOf(AppGradientTheme.ORIGINAL)
        var isDark by mutableStateOf(false)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.6f)
            ) {
                QuizForgeTheme(darkTheme = isDark, gradientTheme = activeGradient) {
                    StudySessionScreen(engine = engine, viewModel = vm)
                }
            }
        }

        for (gradient in AppGradientTheme.entries) {
            for (dark in listOf(false, true)) {
                composeTestRule.runOnUiThread {
                    activeGradient = gradient
                    isDark = dark
                }
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithTag("segmented_progress_bar").assertIsDisplayed()
                composeTestRule.onNodeWithTag("session_combo_chip").assertIsDisplayed()
                composeTestRule.onNodeWithTag("session_xp_counter").assertIsDisplayed()
                composeTestRule.onNodeWithTag("answer_option_card_9").performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test
    fun `progress bar empty and requeued outlines achieve 3 to 1 contrast in all eight themes`() {
        for (theme in AppGradientTheme.entries) {
            for (dark in listOf(false, true)) {
                val palette = theme.derivePalette(isDark = dark)
                val topAmbientBg = lerp(
                    palette.background,
                    palette.glowColor,
                    if (dark) 0.20f else 0.11f
                )
                val bgContrast = contrastRatio(palette.segmentSlotOutline, palette.background)
                val ambientContrast = contrastRatio(palette.segmentSlotOutline, topAmbientBg)
                val retryContrast = contrastRatio(palette.warning, palette.background)

                assertTrue(
                    "Theme ${theme.id} dark=$dark segmentSlotOutline contrast vs background was $bgContrast (< 3.0)",
                    bgContrast >= 3.0f
                )
                assertTrue(
                    "Theme ${theme.id} dark=$dark segmentSlotOutline contrast vs ambient top was $ambientContrast (< 3.0)",
                    ambientContrast >= 3.0f
                )
                assertTrue(
                    "Theme ${theme.id} dark=$dark retry warning contrast vs background was $retryContrast (< 3.0)",
                    retryContrast >= 3.0f
                )
            }
        }
    }

    @Test
    fun `shortenLastDoneLabel derives compact UI labels while preserving semantic meaning`() {
        assertEquals("Not done yet", shortenLastDoneLabel("never done"))
        assertEquals("Just now", shortenLastDoneLabel("last done just now"))
        assertEquals("5 min ago", shortenLastDoneLabel("last done 5 minutes ago"))
        assertEquals("4 days ago", shortenLastDoneLabel("last done 4 days ago"))
        assertEquals("1 week ago", shortenLastDoneLabel("last done 1 week ago"))
    }

    @Test
    fun `question tags stay on single row with matching height across 360dp 320dp font scales 1_3x 2x and all 8 themes`() {
        var containerWidthDp by mutableStateOf(360.dp)
        var activeFontScale by mutableStateOf(1.3f)
        var activeGradient by mutableStateOf(AppGradientTheme.ORIGINAL)
        var isDark by mutableStateOf(false)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = activeFontScale)
            ) {
                QuizForgeTheme(darkTheme = isDark, gradientTheme = activeGradient) {
                    // Inner card content width matches screen width minus outer (32dp) & card (32dp) padding
                    Box(modifier = Modifier.width((containerWidthDp - 64.dp))) {
                        QuestionTagRow(
                            isDueAtStart = true,
                            isMultiChoice = true,
                            rawLastDoneText = "last done 4 days ago"
                        )
                    }
                }
            }
        }

        val matrix = listOf(
            360.dp to 1.3f,
            320.dp to 1.3f,
            320.dp to 2.0f
        )

        for ((screenWidth, scale) in matrix) {
            for (gradient in AppGradientTheme.entries) {
                for (dark in listOf(false, true)) {
                    composeTestRule.runOnUiThread {
                        containerWidthDp = screenWidth
                        activeFontScale = scale
                        activeGradient = gradient
                        isDark = dark
                    }
                    composeTestRule.waitForIdle()

                    val rowBounds = composeTestRule.onNodeWithTag("question_tags_row")
                        .fetchSemanticsNode().boundsInRoot
                    val statusBounds = composeTestRule.onNodeWithTag("tag_question_status")
                        .fetchSemanticsNode().boundsInRoot
                    val typeBounds = composeTestRule.onNodeWithTag("tag_question_type")
                        .fetchSemanticsNode().boundsInRoot
                    val lastBounds = composeTestRule.onNodeWithTag("tag_question_last_done")
                        .fetchSemanticsNode().boundsInRoot

                    // All 3 chips must align horizontally on a SINGLE row (no wrapping onto line 2)
                    assertTrue(
                        "Wrapped at $screenWidth scale=$scale theme=${gradient.id} dark=$dark: status=$statusBounds type=$typeBounds last=$lastBounds",
                        abs(statusBounds.center.y - typeBounds.center.y) <= 2f &&
                            abs(typeBounds.center.y - lastBounds.center.y) <= 2f
                    )

                    // Identical height across all 3 tags
                    assertTrue(
                        "Heights differ at $screenWidth scale=$scale: ${statusBounds.height}, ${typeBounds.height}, ${lastBounds.height}",
                        abs(statusBounds.height - typeBounds.height) <= 2f &&
                            abs(typeBounds.height - lastBounds.height) <= 2f
                    )

                    // Strict non-overlapping & stays inside row bounds
                    assertTrue(
                        "Chips overlap at $screenWidth scale=$scale: status=$statusBounds type=$typeBounds last=$lastBounds",
                        statusBounds.right < typeBounds.left &&
                            typeBounds.right < lastBounds.left &&
                            lastBounds.right <= rowBounds.right + 1f
                    )
                }
            }
        }
    }

    @Test
    fun `tapping collapsed icon-only tag reveals full text tooltip`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.STEEL) {
                    // Narrow 320dp card inner width (256dp): collapses last-done tag to icon-only
                    Box(modifier = Modifier.width(256.dp)) {
                        QuestionTagRow(
                            isDueAtStart = true,
                            isMultiChoice = true,
                            rawLastDoneText = "last done 4 days ago"
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Status remains visible, while "4 days ago" label collapsed to icon-only
        composeTestRule.onNodeWithText("Due · 2x XP").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("4 days ago").assertCountEquals(0)

        // Tap icon-only last-done tag to reveal small tooltip with full text
        composeTestRule.onNodeWithTag("tag_question_last_done").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("question_tag_tooltip").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last done 4 days ago").assertIsDisplayed()
    }
}
