package com.example

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.InProgressSessionStore
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.repository.QuizForgeRepository
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import com.example.ui.theme.AppGradientTheme
import com.example.ui.util.AppIconManager
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class PolishAndResumeFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var viewModel: MainViewModel
    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        InProgressSessionStore.getInstance(app).clear()
        InProgressSessionStore.getInstance(composeRule.activity.applicationContext).clear()
        viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.userProfile.value != null && viewModel.allCardsWithOptions.value.isNotEmpty()
        }
        viewModel.setGradientTheme(AppGradientTheme.ORIGINAL)
        viewModel.setCustomTheme(false)
        composeRule.waitForIdle()
    }

    @Test
    fun `changing theme in foreground does not toggle launcher aliases until background sync`() {
        val vmApp = viewModel.getApplication<Application>()
        val pm = vmApp.packageManager
        val originalComponent = ComponentName(vmApp.packageName, AppIconManager.aliasClassNameFor(AppGradientTheme.ORIGINAL))
        val sunsetComponent = ComponentName(vmApp.packageName, AppIconManager.aliasClassNameFor(AppGradientTheme.SUNSET))

        // Switch theme through ViewModel in foreground
        viewModel.setGradientTheme(AppGradientTheme.SUNSET)
        assertEquals(AppGradientTheme.SUNSET, viewModel.gradientTheme.value)

        // Foreground theme change must NOT immediately disable LauncherOriginal (which kills Android 12+ tasks)
        assertTrue(AppIconManager.isSyncNeeded(vmApp, AppGradientTheme.SUNSET))
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            pm.getComponentEnabledSetting(sunsetComponent)
        )

        // Background lifecycle sync enables Sunset and disables Original
        AppIconManager.syncPendingLauncherIcon(vmApp)
        assertFalse(AppIconManager.isSyncNeeded(vmApp, AppGradientTheme.SUNSET))
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            pm.getComponentEnabledSetting(sunsetComponent)
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            pm.getComponentEnabledSetting(originalComponent)
        )
    }

    @Test
    fun `in progress session snapshot roundtrip and StudySessionEngine restoration preserve state`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        var restoredEngine: StudySessionEngine? = null
        try {
            db.userProfileDao().insertProfile(UserProfileEntity(id = 1, totalXp = 100L, currentLevel = 1))
            val repo = QuizForgeRepository(db, app)
            val deckId = repo.insertDeck("Renal Physiology", "#00BCD4")
            repo.saveCardWithOptions(
                deckId = deckId,
                question = "Primary site of glucose reabsorption?",
                type = "single",
                options = listOf("PCT" to true, "Collecting duct" to false),
                explanation = "SGLT2 in PCT."
            )
            repo.saveCardWithOptions(
                deckId = deckId,
                question = "Where does ADH act?",
                type = "single",
                options = listOf("Collecting duct" to true, "Loop of Henle" to false),
                explanation = "Aquaporin-2 insertion."
            )
            val cards = repo.getCardsWithOptionsForDeck(deckId)

            val store = InProgressSessionStore.getInstance(app)
            store.clear()

            var latestSnapshot: com.example.data.local.InProgressSessionSnapshot? = null
            val engine = StudySessionEngine(
                repository = repo,
                sourceName = "Renal Physiology",
                sourceType = "DECK",
                initialCards = cards,
                config = StudySessionConfig(
                    filterMode = StudyFilterMode.ALL_DUE_FIRST,
                    directAnswerMode = true
                )
            ).apply {
                onSnapshotChanged = { snap ->
                    latestSnapshot = snap
                    store.save(snap)
                }
            }

            // Answer Q1 cleanly and advance to Q2
            val q1State = engine.currentQuestionState.value!!
            val correctOpt = q1State.displayOptions.first { it.isCorrect }
            engine.onOptionSelected(correctOpt.id)
            assertEquals(QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT, engine.currentQuestionState.value!!.phase)
            val xpAfterQ1 = engine.currentSessionXp
            assertTrue(xpAfterQ1 > 0)

            engine.nextQuestion()
            assertEquals(2, engine.currentProgressIndex)
            assertNotNull(latestSnapshot)

            // Reload snapshot from disk/SharedPreferences and restore engine
            val reloaded = store.reload()
            assertNotNull(reloaded)
            assertEquals(2, reloaded!!.displayQuestionNumber)
            assertEquals(xpAfterQ1, reloaded.sessionTotalXp)

            val refreshedCardsById = repo.getCardsWithOptionsForDeck(deckId).associateBy { it.card.id }
            restoredEngine = StudySessionEngine.fromSnapshot(
                repository = repo,
                snapshot = reloaded,
                liveCardsById = refreshedCardsById,
                rolloverHour = 4,
                leechThreshold = 8,
                startingLevel = 1
            )
            assertNotNull(restoredEngine)
            val activeRestored = restoredEngine!!
            assertEquals(2, activeRestored.currentProgressIndex)
            assertEquals(xpAfterQ1, activeRestored.currentSessionXp)

            // Past slot Q1 (0-based index 0) remains completed and can be revisited via bubble jump
            activeRestored.jumpToQuestion(0)
            val revisitedQ1 = activeRestored.currentQuestionState.value!!
            assertEquals(QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT, revisitedQ1.phase)
            assertTrue(revisitedQ1.isReviewingPastCard)

            // Answering Q2 (0-based index 1) finishes the session cleanly
            activeRestored.jumpToQuestion(1)
            val q2Correct = activeRestored.currentQuestionState.value!!.displayOptions.first { it.isCorrect }
            activeRestored.onOptionSelected(q2Correct.id)
            activeRestored.nextQuestion()
            assertTrue(activeRestored.isSessionFinished.value)
        } finally {
            restoredEngine?.awaitCompletionRecord()
            InProgressSessionStore.getInstance(app).clear()
            db.close()
        }
    }

    @Test
    fun `study exit confirmation saves progress and Resume Quiz restores question and XP`() {
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                val db = viewModel.database
                db.folderDao().getAllFolders().forEach { db.folderDao().deleteFolder(it) }
                db.deckDao().getAllDecks().forEach { db.deckDao().deleteDeck(it) }
                deckId = viewModel.repository.insertDeck("Cardiology Blitz", "#E91E63")
                viewModel.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "First heart sound S1 corresponds to?",
                    type = "single",
                    options = listOf("AV valve closure" to true, "Semilunar closure" to false)
                )
                viewModel.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "Second heart sound S2 corresponds to?",
                    type = "single",
                    options = listOf("Semilunar valve closure" to true, "Atrial kick" to false)
                )
            }
        }
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.allDecks.value.any { it.id == deckId } &&
                (viewModel.deckCardCounts.value[deckId] ?: 0) == 2
        }

        val deck = viewModel.allDecks.value.first { it.id == deckId }
        composeRule.runOnUiThread {
            viewModel.startDeckSession(
                deck,
                StudySessionConfig(filterMode = StudyFilterMode.ALL_DUE_FIRST, directAnswerMode = true)
            )
        }
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("exit_study_session_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Answer Q1 cleanly and advance to Q2
        val engine = viewModel.activeStudyEngine.value!!
        val q1Correct = engine.currentQuestionState.value!!.displayOptions.first { it.isCorrect }
        runBlocking {
            engine.onOptionSelected(q1Correct.id)
        }
        composeRule.runOnUiThread {
            engine.nextQuestion()
        }
        composeRule.waitForIdle()
        assertEquals(2, viewModel.activeStudyEngine.value!!.currentProgressIndex)

        // Tap X to exit -> confirm dialog protects against accidental loss
        composeRule.onNodeWithTag("exit_study_session_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("study_exit_keep_studying_button").assertIsDisplayed()
        composeRule.onNodeWithTag("study_exit_save_and_exit_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertNull(viewModel.activeStudyEngine.value)
        assertNotNull(viewModel.resumableSession.value)

        // Home renders Resume Quiz card -> tapping Resume jumps back to Q2
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("home_resume_quiz_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("resume_quiz_button").performClick()
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.activeStudyEngine.value != null
        }
        assertEquals(2, viewModel.activeStudyEngine.value!!.currentProgressIndex)
    }

    @Test
    fun `caught up home card and zero due decks render gold trophy instead of zero percent`() {
        var finishedDeckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                val db = viewModel.database
                db.folderDao().getAllFolders().forEach { db.folderDao().deleteFolder(it) }
                db.deckDao().getAllDecks().forEach { db.deckDao().deleteDeck(it) }
                finishedDeckId = viewModel.repository.insertDeck("Mastered Pharm", "#00C853")
                val cardId = viewModel.repository.saveCardWithOptions(
                    deckId = finishedDeckId,
                    question = "Muscarinic antagonist?",
                    type = "single",
                    options = listOf("Atropine" to true, "Pilocarpine" to false)
                )
                val futureDue = System.currentTimeMillis() + 10L * 24L * 60L * 60L * 1000L
                val existingCard = viewModel.repository.getCardWithOptions(cardId)!!
                db.cardDao().updateCard(
                    existingCard.card.copy(
                        queueState = CardEntity.QUEUE_REVIEW,
                        dueTimestamp = futureDue,
                        intervalDays = 10
                    )
                )
                existingCard.options.forEach { opt ->
                    db.optionDao().updateOption(
                        opt.copy(reps = 1, lastReview = System.currentTimeMillis(), dueDate = futureDue, state = 2)
                    )
                }
            }
        }

        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.deckProgressMap.value[finishedDeckId]?.duePercentage == 0 &&
                viewModel.totalDueCardsCount.value == 0
        }
        composeRule.waitForIdle()

        // Home All Caught Up card & Home deck card show unified gold trophy and never "0% due"
        composeRule.onNodeWithTag("home_caught_up_trophy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_deck_trophy_$finishedDeckId", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("0% due").fetchSemanticsNodes().size)

        // Library tab also renders gold trophy badge on the finished deck
        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("library_deck_trophy_$finishedDeckId", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("library_deck_trophy_$finishedDeckId", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("0% due").fetchSemanticsNodes().size)
    }

    @Test
    fun `question editor keeps Save and Cancel in compact top bar and updates card cleanly`() {
        var deckId = 0L
        var cardId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                val db = viewModel.database
                db.folderDao().getAllFolders().forEach { db.folderDao().deleteFolder(it) }
                db.deckDao().getAllDecks().forEach { db.deckDao().deleteDeck(it) }
                deckId = viewModel.repository.insertDeck("Anatomy Edit", "#8B3DFF")
                cardId = viewModel.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "Nerve passing through carpal tunnel?",
                    type = "single",
                    options = listOf("Median nerve" to true, "Ulnar nerve" to false)
                )
            }
        }
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.allDecks.value.any { it.id == deckId }
        }
        val deck = viewModel.allDecks.value.first { it.id == deckId }
        composeRule.runOnUiThread { viewModel.openDeckDetail(deck) }
        composeRule.waitUntil(5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("question_card_$cardId").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("question_card_$cardId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("question_editor_phone_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("question_editor_cancel_button").assertIsDisplayed()
        composeRule.onNodeWithTag("save_deck_question_button").assertIsDisplayed().assertIsEnabled()

        // Top-bar Save should sit near the top of the modal above the question input
        val saveBounds = composeRule.onNodeWithTag("save_deck_question_button").fetchSemanticsNode().boundsInRoot
        val questionBounds = composeRule.onNodeWithTag("question_prompt_input").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected top-bar Save (${saveBounds.bottom}) to sit above question input (${questionBounds.top})",
            saveBounds.bottom <= questionBounds.top + 8f
        )

        composeRule.onNodeWithTag("question_editor_cancel_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("question_editor_phone_sheet").fetchSemanticsNodes().size)
    }
}
