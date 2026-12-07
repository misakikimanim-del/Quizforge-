package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.deriveUserColorPalette
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class Stage6ALibraryAndDeckDetailTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            viewModel.userProfile.value != null
        }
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
    fun `bottom nav second tab is renamed to Library and segmented switcher is removed`() {
        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()

        // Selected 2nd tab displays "Library"
        composeRule.onAllNodesWithText("Library").fetchSemanticsNodes().let {
            assertTrue("Expected Library label to be visible", it.isNotEmpty())
        }
        // Old Decks / Folders segmented switcher is completely removed
        composeRule.onAllNodesWithText("My Decks").assertCountEquals(0)
    }

    @Test
    fun `root shows folders and only unfiled decks while filed decks appear inside their folders`() {
        var folderAId = 0L
        var folderBId = 0L
        var unfiledDeckId = 0L
        var filedDeckId = 0L
        var multiFolderDeckId = 0L

        runBlocking {
            withContext(Dispatchers.IO) {
                folderAId = viewModel.repository.createFolder("Pediatrics", "#E91E63")
                folderBId = viewModel.repository.createFolder("Nephrology", "#00BCD4")
                unfiledDeckId = viewModel.repository.insertDeck("General Anatomy", colorHex = "#8B3DFF")
                filedDeckId = viewModel.repository.insertDeck("Peds Renal", colorHex = "#00C853")
                multiFolderDeckId = viewModel.repository.insertDeck("Electrolytes", colorHex = "#FF9800")

                viewModel.repository.addDeckToFolder(folderAId, filedDeckId)
                viewModel.repository.addDeckToFolder(folderAId, multiFolderDeckId)
                viewModel.repository.addDeckToFolder(folderBId, multiFolderDeckId)
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("folder_card_$folderAId").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("deck_card_$unfiledDeckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Root shows both folders and the unfiled deck
        composeRule.onNodeWithTag("folder_card_$folderAId").assertIsDisplayed()
        composeRule.onNodeWithTag("folder_card_$folderBId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$unfiledDeckId").assertIsDisplayed()

        // Filed decks are NOT shown at root
        composeRule.onAllNodesWithTag("deck_card_$filedDeckId").assertCountEquals(0)
        composeRule.onAllNodesWithTag("deck_card_$multiFolderDeckId").assertCountEquals(0)

        // Open Folder A -> shows filedDeck and multiFolderDeck; bottom nav stays visible
        composeRule.onNodeWithTag("folder_card_$folderAId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_decks").assertIsDisplayed()
        composeRule.onNodeWithTag("folder_breadcrumb_current").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$filedDeckId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_card_$multiFolderDeckId").assertIsDisplayed()
        composeRule.onAllNodesWithTag("deck_card_$unfiledDeckId").assertCountEquals(0)

        // Return to root via breadcrumb and open Folder B -> multiFolderDeck also appears in Folder B
        composeRule.onNodeWithTag("folder_breadcrumb_root").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_card_$folderBId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("deck_card_$multiFolderDeckId").assertIsDisplayed()
        composeRule.onAllNodesWithTag("deck_card_$filedDeckId").assertCountEquals(0)
    }

    @Test
    fun `back navigation priority goes Deck Detail to Folder to Library root to Home`() {
        var folderId = 0L
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                folderId = viewModel.repository.createFolder("Cardiology", "#E91E63")
                deckId = viewModel.repository.insertDeck("ECG Mastery", colorHex = "#8B3DFF")
                viewModel.repository.addDeckToFolder(folderId, deckId)
            }
        }

        // 1. Go to Library root
        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()
        assertEquals(AppTab.DECKS, viewModel.currentTab.value)
        assertNull(viewModel.selectedFolder.value)

        // 2. Open Folder -> bottom nav stays visible with Library selected
        composeRule.onNodeWithTag("folder_card_$folderId").performClick()
        composeRule.waitForIdle()
        assertEquals(folderId, viewModel.selectedFolder.value?.id)
        composeRule.onNodeWithTag("tab_decks").assertIsDisplayed()

        // 3. Open Deck Detail (full-screen overlay hides bottom nav)
        composeRule.onNodeWithTag("deck_card_$deckId").performClick()
        composeRule.waitForIdle()
        assertEquals(deckId, viewModel.selectedDeck.value?.id)
        composeRule.onAllNodesWithTag("tab_decks").assertCountEquals(0)

        // 4. Back #1: Deck Detail -> Folder
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertNull(viewModel.selectedDeck.value)
        assertEquals(folderId, viewModel.selectedFolder.value?.id)
        composeRule.onNodeWithTag("tab_decks").assertIsDisplayed()

        // 5. Back #2: Folder -> Library root
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertNull(viewModel.selectedFolder.value)
        assertEquals(AppTab.DECKS, viewModel.currentTab.value)

        // 6. Back #3: Library root -> Home
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(AppTab.HOME, viewModel.currentTab.value)
    }

    @Test
    fun `move to folder from root and inside folder updates links and remove from folder supports undo`() {
        var folderAId = 0L
        var folderBId = 0L
        var deckId = 0L

        runBlocking {
            withContext(Dispatchers.IO) {
                folderAId = viewModel.repository.createFolder("Folder Alpha", "#8B3DFF")
                folderBId = viewModel.repository.createFolder("Folder Beta", "#00C853")
                deckId = viewModel.repository.insertDeck("Neuro Pharm", colorHex = "#E91E63")
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()

        // Deck starts at root
        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()

        // Move from root into Folder Alpha via ⋯ > Move to folder...
        composeRule.onNodeWithTag("deck_menu_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_move_deck_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("move_target_folder_$folderAId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isEmpty()
        }

        // Deck is no longer at root
        composeRule.onAllNodesWithTag("deck_card_$deckId").assertCountEquals(0)

        // Open Folder Alpha -> Deck is inside
        composeRule.onNodeWithTag("folder_card_$folderAId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()

        // Move from Folder Alpha to Folder Beta -> unlinks Alpha and links Beta
        composeRule.onNodeWithTag("deck_menu_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_move_deck_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("move_target_folder_$folderBId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isEmpty()
        }

        // Gone from Folder Alpha
        composeRule.onAllNodesWithTag("deck_card_$deckId").assertCountEquals(0)

        // Go to Folder Beta -> Deck is inside Folder Beta
        composeRule.onNodeWithTag("folder_breadcrumb_root").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_card_$folderBId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()

        // Remove from Folder Beta -> unlinks only, shows Undo snackbar, deck reappears at root
        composeRule.onNodeWithTag("deck_menu_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_remove_from_folder_$deckId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithText("Removed from Folder Beta").assertIsDisplayed()
        composeRule.onAllNodesWithTag("deck_card_$deckId").assertCountEquals(0)

        // Tap Undo on snackbar -> deck is re-linked to Folder Beta
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()
    }

    @Test
    fun `flat library search finds decks inside folders and displays in Folder badge`() {
        var folderId = 0L
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                folderId = viewModel.repository.createFolder("Pediatrics Renal", "#00BCD4")
                deckId = viewModel.repository.insertDeck("Nephrotic Syndrome", colorHex = "#8B3DFF")
                viewModel.repository.addDeckToFolder(folderId, deckId)
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()

        // Open Library search and type query
        composeRule.onNodeWithTag("library_search_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_search_input").performTextInput("Nephrotic")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_in_folder_badge_$deckId", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("in Pediatrics Renal", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `deleting folder keeps its decks while deleting deck removes deck and cards`() {
        var folderId = 0L
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                folderId = viewModel.repository.createFolder("Temporary Folder", "#E91E63")
                deckId = viewModel.repository.insertDeck("Persistent Deck", colorHex = "#00C853")
                viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "What is the preload hormone?",
                    type = "single",
                    options = listOf("ANP" to true, "Renin" to false),
                    explanation = "ANP/BNP"
                )
                viewModel.repository.addDeckToFolder(folderId, deckId)
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("folder_card_$folderId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Open folder and delete the folder via header menu
        composeRule.onNodeWithTag("folder_card_$folderId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inside_folder_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Folder").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_destructive_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("confirm_destructive_button").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("deck_menu_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Folder is deleted, back at root, and Persistent Deck reappears at root!
        composeRule.onNodeWithTag("deck_card_$deckId").assertIsDisplayed()

        // Now delete the deck -> deck and its cards are removed
        composeRule.onNodeWithTag("deck_menu_$deckId").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("menu_delete_deck_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("menu_delete_deck_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_destructive_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("deck_card_$deckId").assertCountEquals(0)
        runBlocking {
            val remainingCards = withContext(Dispatchers.IO) {
                viewModel.repository.getCardsWithOptionsForDeck(deckId)
            }
            assertTrue(remainingCards.isEmpty())
        }
    }

    @Test
    fun `pale yellow and extreme user picked colours guarantee WCAG AA contrast in light and dark modes`() {
        val trickyColors = listOf(
            Color(0xFFFFFF88), // Pale yellow
            Color(0xFFFFFF99), // Very pale yellow
            Color(0xFFCBCAA5), // Warm sand
            Color(0xFF80FFEA), // Bright cyan
            Color(0xFF140926)  // Deep midnight purple
        )

        trickyColors.forEach { base ->
            val lightSurface = Color(0xFFFFFFFF)
            val darkSurface = Color(0xFF1C1827)

            val lightPalette = deriveUserColorPalette(base, isDark = false, surfaceReference = lightSurface)
            val darkPalette = deriveUserColorPalette(base, isDark = true, surfaceReference = darkSurface)

            val lightContainerRatio = contrastRatio(lightPalette.contentColor, lightPalette.containerColor)
            val lightSurfaceRatio = contrastRatio(lightPalette.contentColor, lightSurface)
            val darkContainerRatio = contrastRatio(darkPalette.contentColor, darkPalette.containerColor)
            val darkSurfaceRatio = contrastRatio(darkPalette.contentColor, darkSurface)

            assertTrue(
                "Light container contrast $lightContainerRatio < 4.5 for $base",
                lightContainerRatio >= 4.5f
            )
            assertTrue(
                "Light surface contrast $lightSurfaceRatio < 4.5 for $base",
                lightSurfaceRatio >= 4.5f
            )
            assertTrue(
                "Dark container contrast $darkContainerRatio < 4.5 for $base",
                darkContainerRatio >= 4.5f
            )
            assertTrue(
                "Dark surface contrast $darkSurfaceRatio < 4.5 for $base",
                darkSurfaceRatio >= 4.5f
            )
        }
    }

    @Test
    fun `deck detail shows overview hero due ring more menu and select mode action bar`() {
        var deckId = 0L
        var cardId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                deckId = viewModel.repository.insertDeck("Pharmacology Finals", colorHex = "#FFFF88")
                cardId = viewModel.repository.saveCardWithOptions(
                    cardId = 0L,
                    deckId = deckId,
                    question = "Which beta blocker is cardioselective?",
                    type = "single",
                    options = listOf("Metoprolol" to true, "Propranolol" to false),
                    explanation = "Metoprolol is beta-1 selective."
                )
            }
        }

        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_card_$deckId").performClick()
        composeRule.waitForIdle()

        // Overview hero, due ring, and Start Quiz button are displayed
        composeRule.onNodeWithTag("deck_detail_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_due_ring").assertIsDisplayed()
        composeRule.onNodeWithTag("start_quiz_button").assertIsDisplayed()
        composeRule.onNodeWithTag("question_card_$cardId").assertIsDisplayed()

        // Top ⋯ menu contains Edit, Tags, Merge, and Delete
        composeRule.onNodeWithTag("deck_detail_more_menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_menu_edit").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_menu_tags").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_menu_merge").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_menu_delete").assertIsDisplayed()

        // Dismiss menu and toggle Select mode -> bottom selection bar slides in
        composeRule.onNodeWithTag("deck_detail_select_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_selection_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_select_all_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
    }
}
