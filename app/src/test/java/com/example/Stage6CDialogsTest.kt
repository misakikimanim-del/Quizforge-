package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import com.example.domain.csv.ImportResult
import com.example.domain.csv.ImportRowError
import com.example.ui.components.CURATED_DECK_COLORS
import com.example.ui.components.CreateOrEditItemDialog
import com.example.ui.components.CsvImportSummaryDialog
import com.example.ui.components.EditDeckCardDialog
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalForgeWidthClass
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
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class Stage6CDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `csv import summary clean single file shows green Import complete and Open Library button`() {
        var openLibraryClicked = false
        var dismissed = false
        val results = listOf(
            ImportResult(
                deckName = "Cardiology Finals",
                sourceFilename = "cardiology_finals.csv",
                totalRowsProcessed = 12,
                importedCardsCount = 12,
                skippedCardsCount = 0,
                errors = emptyList(),
                parsedCards = emptyList()
            )
        )

        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                CsvImportSummaryDialog(
                    results = results,
                    onDismiss = { dismissed = true },
                    onOpenLibrary = { openLibraryClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Import complete").assertIsDisplayed()
        composeRule.onNodeWithText("12 of 12 imported").assertIsDisplayed()
        composeRule.onNodeWithTag("csv_summary_open_library_button").assertIsDisplayed().performClick()
        assertTrue(openLibraryClicked)

        composeRule.onNodeWithTag("csv_summary_done_button").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `csv import summary with skipped rows warns, auto-expands bad rows, and hides Open Library when absent`() {
        val results = listOf(
            ImportResult(
                deckName = "Clean Deck",
                sourceFilename = "clean.csv",
                totalRowsProcessed = 5,
                importedCardsCount = 5,
                skippedCardsCount = 0,
                errors = emptyList(),
                parsedCards = emptyList()
            ),
            ImportResult(
                deckName = "Broken Electrolytes",
                sourceFilename = "broken_electrolytes.csv",
                totalRowsProcessed = 6,
                importedCardsCount = 4,
                skippedCardsCount = 2,
                errors = listOf(
                    ImportRowError(3, "bad row", "Too few columns"),
                    ImportRowError(6, "bad index", "Invalid correct_answers index")
                ),
                parsedCards = emptyList()
            )
        )

        composeRule.setContent {
            QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.SUNSET) {
                CsvImportSummaryDialog(
                    results = results,
                    onDismiss = {},
                    onOpenLibrary = null
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Import finished with warnings").assertIsDisplayed()
        // Open Library hidden when already in Library (callback null)
        composeRule.onAllNodesWithTag("csv_summary_open_library_button").assertCountEquals(0)
        // Broken deck starts expanded and reveals monospace Row error chips immediately
        composeRule.onNodeWithText("Row 3: Too few columns").assertIsDisplayed()
        composeRule.onNodeWithText("Row 6: Invalid correct_answers index").assertIsDisplayed()

        // Tapping deck card collapses its error rows cleanly
        composeRule.onNodeWithTag("toggle_csv_errors_1").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Row 3: Too few columns").assertCountEquals(0)
    }

    @Test
    fun `item editor shows live preview, 12 curated swatches, custom wheel expand, morphing copy pill, light hint, and discard guard`() {
        var clipboardManager: ClipboardManager? = null
        var confirmedName = ""
        var confirmedHex = ""
        var dismissed = false

        composeRule.setContent {
            clipboardManager = LocalContext.current.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.WAVE) {
                CreateOrEditItemDialog(
                    title = "Edit Deck",
                    isFolder = false,
                    initialName = "Renal",
                    initialColorHex = CURATED_DECK_COLORS.first(),
                    confirmText = "Save",
                    onDismiss = { dismissed = true },
                    onConfirm = { name, hex ->
                        confirmedName = name
                        confirmedHex = hex
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Live preview visible
        composeRule.onNodeWithTag("dialog_live_preview_card").assertIsDisplayed()

        // All 12 curated swatches rendered; Custom wheel starts collapsed when preset matches
        assertEquals(12, CURATED_DECK_COLORS.size)
        composeRule.onNodeWithTag("color_swatch_11").assertIsDisplayed()
        composeRule.onAllNodesWithText("Saturation").assertCountEquals(0)

        // Expand custom wheel smoothly
        composeRule.onNodeWithTag("custom_color_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Saturation").assertIsDisplayed()

        // Copy hex pill updates clipboard and morphs to Copied state
        composeRule.onNodeWithTag("copy_hex_pill").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copied").assertIsDisplayed()
        val copiedClip = clipboardManager?.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals(CURATED_DECK_COLORS.first().uppercase(), copiedClip)

        // Type new name -> attempts Cancel -> triggers "Discard changes?" guard
        composeRule.onNodeWithTag("deck_name_input").performScrollTo().performTextReplacement("Renal Acid-Base")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cancel_item_dialog_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()

        // Keep editing keeps dialog open; Save emits updated values
        composeRule.onNodeWithTag("discard_changes_cancel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_deck_dialog_button").performClick()
        assertEquals("Renal Acid-Base", confirmedName)
        assertEquals(CURATED_DECK_COLORS.first(), confirmedHex)
        assertFalse(dismissed)
    }

    @Test
    fun `item editor shows non-blocking light color readability warning without disabling save`() {
        var savedHex = ""
        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.STEEL) {
                CreateOrEditItemDialog(
                    title = "Edit Folder",
                    isFolder = true,
                    initialName = "Neuro",
                    initialColorHex = "#FFFF88",
                    confirmText = "Save",
                    onDismiss = {},
                    onConfirm = { _, hex -> savedHex = hex }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("color_readability_hint").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_folder_dialog_button").assertIsEnabled().performClick()
        assertEquals("#FFFF88", savedHex)
    }

    @Test
    fun `question editor validates options, switches single to multi choice, adds and removes options, and guards unsaved edits`() {
        var savedQuestion = ""
        var savedType = ""
        var savedOptions: List<Pair<String, Boolean>> = emptyList()
        var closedWithoutEdits = false

        composeRule.setContent {
            CompositionLocalProvider(LocalForgeWidthClass provides ForgeWidthClass.COMPACT) {
                QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                    EditDeckCardDialog(
                        title = "New question",
                        initialQuestion = "",
                        initialType = "single",
                        initialExplanation = "",
                        initialOptions = listOf("" to true, "" to false),
                        onDismiss = { closedWithoutEdits = true },
                        onSave = { q, t, _, opts ->
                            savedQuestion = q
                            savedType = t
                            savedOptions = opts
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Phone uses full-screen sheet layout & Cancel with no edits closes immediately
        composeRule.onNodeWithTag("question_editor_phone_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("save_deck_question_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("question_save_disabled_reason").assertIsDisplayed()

        composeRule.onNodeWithTag("question_editor_cancel_button").performClick()
        assertTrue(closedWithoutEdits)

        // Fill question & 2 options, switch to multi-choice, add a 3rd option, mark 2 correct, and save
        composeRule.onNodeWithTag("question_prompt_input").performTextInput("First-line treatment for anaphylaxis?")
        composeRule.onNodeWithTag("option_text_input_0").performScrollTo().performTextInput("IM Epinephrine")
        composeRule.onNodeWithTag("option_text_input_1").performScrollTo().performTextInput("IV Normal Saline")

        // Switch to Multi Choice -> helper text updates
        composeRule.onNodeWithTag("answer_type_multi").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Students must find every correct answer").assertIsDisplayed()

        // Add 3rd option and toggle option 1 as also correct
        composeRule.onNodeWithTag("add_option_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("option_text_input_2").performScrollTo().performTextInput("Oral Cetirizine")
        composeRule.onNodeWithTag("option_correct_toggle_1").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Try closing while dirty -> Discard changes dialog opens
        composeRule.onNodeWithTag("question_editor_cancel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithTag("discard_changes_cancel_button").performClick()
        composeRule.waitForIdle()

        // Save
        composeRule.onNodeWithTag("save_deck_question_button").assertIsEnabled().performClick()
        assertEquals("First-line treatment for anaphylaxis?", savedQuestion)
        assertEquals("multi", savedType)
        assertEquals(3, savedOptions.size)
        assertEquals(2, savedOptions.count { it.second })
    }

    @Test
    fun `question editor uses centered tablet dialog on expanded screens and supports all 8 themes with large font scale`() {
        var activeTheme by mutableStateOf(AppGradientTheme.ORIGINAL)
        var isDark by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalForgeWidthClass provides ForgeWidthClass.EXPANDED,
                LocalDensity provides Density(density = LocalDensity.current.density, fontScale = 1.6f)
            ) {
                QuizForgeTheme(darkTheme = isDark, gradientTheme = activeTheme) {
                    EditDeckCardDialog(
                        title = "Edit question",
                        initialQuestion = "Which valve separates left atrium and left ventricle?",
                        initialType = "single",
                        initialExplanation = "Bicuspid / Mitral valve.",
                        initialOptions = listOf(
                            "Mitral valve" to true,
                            "Tricuspid valve" to false,
                            "Pulmonic valve" to false
                        ),
                        onDismiss = {},
                        onSave = { _, _, _, _ -> }
                    )
                }
            }
        }

        // Verify across all 8 theme combinations at 1.6x font scale
        AppGradientTheme.entries.forEach { theme ->
            listOf(false, true).forEach { dark ->
                activeTheme = theme
                isDark = dark
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("question_editor_tablet_dialog").assertIsDisplayed()
                composeRule.onNodeWithTag("save_deck_question_button").assertIsDisplayed().assertIsEnabled()
            }
        }
    }
}
