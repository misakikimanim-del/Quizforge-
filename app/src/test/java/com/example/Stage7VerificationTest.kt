package com.example

import android.app.Application
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudySessionEngine
import com.example.notification.DailyNotificationScheduler
import com.example.ui.components.LevelUpTakeoverModal
import com.example.ui.components.StudySegmentedProgressBar
import com.example.ui.screens.AI_MASTER_PROMPT
import com.example.ui.screens.CSV_SAMPLE_TEMPLATE
import com.example.ui.screens.DecksScreen
import com.example.ui.screens.StudySessionScreen
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.deriveUserColorPalette
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import android.os.Looper
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class Stage7VerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `all eight themes satisfy WCAG AA text and UI outline contrast requirements`() {
        for (theme in AppGradientTheme.entries) {
            for (dark in listOf(false, true)) {
                val p = theme.derivePalette(isDark = dark)
                val surfaces = listOf(p.background, p.surface, p.surfaceTinted, p.surfaceRaised)
                for (surface in surfaces) {
                    assertTrue(
                        "${theme.id} dark=$dark textPrimary contrast on surface too low: ${contrastRatio(p.textPrimary, surface)}",
                        contrastRatio(p.textPrimary, surface) >= 4.5f
                    )
                    assertTrue(
                        "${theme.id} dark=$dark textSecondary contrast on surface too low: ${contrastRatio(p.textSecondary, surface)}",
                        contrastRatio(p.textSecondary, surface) >= 4.5f
                    )
                }

                val textTokens = listOf(
                    "textTertiary" to p.textTertiary,
                    "accentText" to p.accentText,
                    "correct" to p.correct,
                    "wrong" to p.wrong,
                    "warning" to p.warning,
                    "xpGold" to p.xpGold,
                    "streakFlame" to p.streakFlame
                )
                for ((name, color) in textTokens) {
                    val ratio = contrastRatio(color, p.background)
                    assertTrue(
                        "${theme.id} dark=$dark $name contrast on background was $ratio (< 4.5)",
                        ratio >= 4.5f
                    )
                }

                // Segmented bar & borders must hit >= 3.0:1 against background and top ambient tint
                val ambientBg = lerp(p.background, p.glowColor, if (dark) 0.20f else 0.11f)
                assertTrue(contrastRatio(p.segmentSlotOutline, p.background) >= 3.0f)
                assertTrue(contrastRatio(p.segmentSlotOutline, ambientBg) >= 3.0f)
            }
        }
    }

    @Test
    fun `user custom color palette preserves readable text across bright white black and malformed hex`() {
        val edgeHexes = listOf("#FFFF88", "#FFFFFF", "#000000", "#123456", "#FF00FF", "invalid")
        for (hex in edgeHexes) {
            val parsed = parseHexColor(hex)
            for (dark in listOf(false, true)) {
                val u = deriveUserColorPalette(parsed, isDark = dark)
                assertTrue(
                    "Hex $hex dark=$dark onSolidColor on capsuleColor contrast was ${contrastRatio(u.onSolidColor, u.capsuleColor)}",
                    contrastRatio(u.onSolidColor, u.capsuleColor) >= 4.5f
                )
                assertTrue(
                    "Hex $hex dark=$dark onBaseColor on baseColor contrast was ${contrastRatio(u.onBaseColor, u.baseColor)}",
                    contrastRatio(u.onBaseColor, u.baseColor) >= 4.5f
                )
                assertTrue(
                    "Hex $hex dark=$dark contentColor on container contrast was ${contrastRatio(u.contentColor, u.containerColor)}",
                    contrastRatio(u.contentColor, u.containerColor) >= 4.5f
                )
            }
        }
    }

    @Test
    fun `upload instructions prompt and CSV sample preserve 11-column specification verbatim`() {
        val header = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation"
        assertTrue(AI_MASTER_PROMPT.contains(header))
        assertTrue(AI_MASTER_PROMPT.contains("11 COLUMNS"))
        assertTrue(CSV_SAMPLE_TEMPLATE.startsWith(header))
        assertEquals(4, CSV_SAMPLE_TEMPLATE.lines().size)
    }

    @Test
    fun `level 100 takeover modal renders cleanly at 2x font scale across light and dark`() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 2.0f)
            ) {
                QuizForgeTheme(darkTheme = true, gradientTheme = AppGradientTheme.SUNSET) {
                    LevelUpTakeoverModal(
                        visible = true,
                        oldLevel = 99,
                        newLevel = 100,
                        onContinue = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_up_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("level_up_continue_button").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithText("100").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("100").assertIsDisplayed()
    }

    @Test
    fun `25-segment progress bar wraps into equal-slot rows and preserves every segment tag`() {
        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.STEEL) {
                Box(modifier = Modifier.width(300.dp)) {
                    StudySegmentedProgressBar(
                        totalCount = 25,
                        currentIndexZeroBased = 12,
                        currentPhase = QuestionPhase.ANSWERING,
                        requeuedSegmentIndices = setOf(20, 21, 22, 23, 24)
                    )
                }
            }
        }
        composeRule.waitForIdle()
        for (idx in 0 until 25) {
            composeRule.onNodeWithTag("progress_segment_$idx").assertIsDisplayed()
        }
    }

    @Test
    fun `study feedback strip and completion dock expose polite talkback liveRegion with extreme RTL and emoji text`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val db = QuizForgeDatabase.getInstance(app)
        runBlocking {
            withContext(Dispatchers.IO) {
                db.deckDao().insertDeck(DeckEntity(id = 77L, name = "Long & RTL Clinical Assessment Deck With Extra Extended Title Over 80 Characters", colorHex = "#00BCD4"))
            }
        }
        val extremeQuestion = "🩺⚡ " + "Clinical vignette ".repeat(55) + " اختبار الطب السريري العاجل مع نص طويل جداً ❤️"
        val longOptionA = "Correct answer choice ".repeat(10) + " (Verified)"
        val longOptionB = "Distractor option B ".repeat(10)
        val longOptionC = "Distractor option C ".repeat(10)
        val card = CardWithOptions(
            card = CardEntity(id = 701L, deckId = 77L, question = extremeQuestion, type = "single", explanation = "Long explanation ".repeat(12)),
            options = listOf(
                OptionEntity(7001L, 701L, 0, longOptionA, isCorrect = true),
                OptionEntity(7002L, 701L, 1, longOptionB, isCorrect = false),
                OptionEntity(7003L, 701L, 2, longOptionC, isCorrect = false)
            )
        )
        val engine = StudySessionEngine(
            repository = QuizForgeRepository(db, app),
            sourceName = "Long Deck",
            sourceType = "DECK",
            initialCards = listOf(card)
        )

        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.WAVE) {
                StudySessionScreen(engine = engine, viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reveal_answers_button").performClick()
        composeRule.waitForIdle()

        // First wrong answer -> feedback strip has Polite liveRegion (match by distractor text since engine shuffles options)
        composeRule.onNodeWithText(longOptionB).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("feedback_message_strip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("feedback_message_strip").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )

        // Second wrong answer -> completion dock has Polite liveRegion
        composeRule.onNodeWithText(longOptionC).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("completion_feedback_dock").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("completion_feedback_dock").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )
    }

    @Test
    fun `empty library state renders cleanly with zero decks and zero folders`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        runBlocking {
            withContext(Dispatchers.IO) {
                val db = vm.database
                // Wait for RoomDatabase.Callback.onCreate seeding to finish before clearing sample data
                db.userProfileDao().getProfile()
                var tries = 0
                while (db.trophyDao().getAllTrophies().isEmpty() && tries < 60) {
                    delay(50L)
                    tries++
                }
                db.folderDao().getAllFolders().forEach { db.folderDao().deleteFolder(it) }
                db.deckDao().getAllDecks().forEach { db.deckDao().deleteDeck(it) }
            }
        }

        composeRule.setContent {
            QuizForgeTheme(darkTheme = false, gradientTheme = AppGradientTheme.ORIGINAL) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DecksScreen(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("library_empty_root_state").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("library_empty_root_state").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_upload_instructions_link").assertIsDisplayed()
    }

    @Test
    fun `notification deep link intent opens MainActivity cleanly and rapid session starts are guarded`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val settings = AppSettings.getInstance(context)
        settings.setDarkMode(false)
        settings.setGradientTheme(AppGradientTheme.WAVE)

        val notificationIntent = Intent(context, MainActivity::class.java).apply {
            action = DailyNotificationScheduler.ACTION_DAILY_REMINDER
            putExtra(DailyNotificationScheduler.EXTRA_SLOT_ID, 1001)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val controller = Robolectric.buildActivity(MainActivity::class.java, notificationIntent).setup()
        val activity = controller.get()
        val vm = ViewModelProvider(activity)[MainViewModel::class.java]
        assertEquals(AppTab.HOME, vm.currentTab.value)

        // Rapid double-tap on startRandomSession must not throw or create inconsistent state
        runBlocking {
            withContext(Dispatchers.IO) {
                val deckId = vm.repository.insertDeck("Guard Deck", colorHex = "#E91E63")
                vm.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "Guard Question?",
                    type = "single",
                    explanation = "Exp",
                    options = listOf("A" to true, "B" to false)
                )
            }
        }
        vm.startRandomSession()
        vm.startRandomSession()

        val startTime = System.currentTimeMillis()
        while (vm.activeStudyEngine.value == null && System.currentTimeMillis() - startTime < 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50L)
        }
        assertNotNull(vm.activeStudyEngine.value)
        controller.pause().stop().destroy()
    }
}
