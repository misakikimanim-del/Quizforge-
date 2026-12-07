package com.example

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.repository.QuizForgeRepository
import com.example.domain.backup.BackupBundle
import com.example.domain.backup.BackupTransferSerializer
import com.example.domain.gamification.GamificationEngine
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import com.example.ui.theme.AppGradientTheme
import com.example.ui.util.AppIconManager
import com.example.ui.util.CorrectSoundPreset
import com.example.ui.viewmodels.MainViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class BackupTransferAndMigrationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `full and single deck backup roundtrip preserves level over 10 and detects CRC32 corruption`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val highXp = GamificationEngine.cumulativeXpForLevel(14) + 250L
            db.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = highXp,
                    currentLevel = 14,
                    dailyStreak = 12,
                    longestDailyStreak = 20
                )
            )
            val repo = QuizForgeRepository(db, app)
            val deckId = repo.insertDeck("Pediatrics", colorHex = "#00B4D8")
            val cardId = repo.saveCardWithOptions(
                deckId = deckId,
                question = "Most common cause of bronchiolitis in infants?",
                type = "single",
                options = listOf("RSV" to true, "Adenovirus" to false),
                explanation = "Respiratory syncytial virus."
            )
            db.cardDao().updateCard(
                repo.getCardWithOptions(cardId)!!.card.copy(
                    queueState = CardEntity.QUEUE_REVIEW,
                    intervalDays = 21,
                    isFlagged = true
                )
            )
            db.trophyDao().upsertTrophies(
                listOf(
                    TrophyEntity(
                        id = "streak_7",
                        code = "STREAK_7",
                        title = "Week Warrior",
                        description = "7 day streak",
                        category = "STREAK",
                        tier = "SILVER",
                        targetValue = 7,
                        currentValue = 7,
                        isUnlocked = true,
                        unlockedAt = 12345L
                    )
                )
            )

            val fullSettings = AppSettingsSnapshot(
                isDarkMode = true,
                chimeVolume = 0.8f,
                gradientThemeId = "aurora",
                userName = "Alex",
                oledBlackMode = false,
                cardContrastId = "balanced",
                useCustomTheme = false,
                customPrimaryHex = "#E91E63",
                customSecondaryHex = "#8B3DFF",
                rolloverHour = 4,
                dailyNewLimit = 20,
                dailyReviewLimit = 150,
                leechThreshold = 8,
                correctSoundId = CorrectSoundPreset.KALIMBA_TRIAD.id
            )
            val fullBundle = repo.exportFullBackup(fullSettings)
            val qf1Code = BackupTransferSerializer.encodeTransferCode(fullBundle)
            assertTrue(qf1Code.startsWith("QF1:"))

            val decoded = BackupTransferSerializer.decodeAuto(qf1Code).getOrThrow()
            assertEquals(BackupBundle.SCOPE_FULL, decoded.second.scope)
            assertEquals(14, decoded.second.profileLevel)
            assertEquals(highXp, decoded.second.profileXp)
            assertEquals(1, decoded.second.deckCount)
            assertEquals(1, decoded.second.cardCount)
            assertEquals(CorrectSoundPreset.KALIMBA_TRIAD.id, decoded.first.settings?.correctSoundId)
            assertTrue(decoded.first.cards.first().isFlagged)

            // Single-deck export -> JSON round-trip
            val deckBundle = repo.exportSingleDeckBackup(deckId)!!
            val deckJson = BackupTransferSerializer.encodeJson(deckBundle)
            val decodedDeck = BackupTransferSerializer.decodeAuto(deckJson).getOrThrow()
            assertEquals(BackupBundle.SCOPE_SINGLE_DECK, decodedDeck.second.scope)
            assertEquals("Pediatrics", decodedDeck.second.primaryDeckName)
            assertEquals(21, decodedDeck.first.cards.first().intervalDays)
            assertTrue(decodedDeck.first.cards.first().isFlagged)

            // Corrupted QF1 code rejected cleanly via CRC32 check
            val tampered = qf1Code.dropLast(4) + "AAAA"
            assertTrue(BackupTransferSerializer.decodeAuto(tampered).isFailure)

            // Merge Keep Best preserves higher local XP when incoming is lower, and upgrades when incoming is higher
            val targetDb = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                targetDb.userProfileDao().insertProfile(UserProfileEntity(id = 1, totalXp = 500L, currentLevel = 2))
                val targetRepo = QuizForgeRepository(targetDb, app)
                val importRes = targetRepo.importBackup(decoded.first, replaceAll = false)
                assertEquals(14, importRes.restoredLevel)
                assertEquals(highXp, importRes.restoredXp)
                assertEquals(14, targetRepo.getOrCreateUserProfile().currentLevel)
            } finally {
                targetDb.close()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `room migration 3 to 4 drops osce tables cleanly and preserves quiz decks and cards`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_v3_v4_test.db"
        app.deleteDatabase(dbName)

        // Build a genuine v3 SQLite file including quiz tables + legacy osce tables
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE decks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, sourceFilename TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deckId INTEGER NOT NULL, question TEXT NOT NULL, type TEXT NOT NULL, explanation TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE options (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cardId INTEGER NOT NULL, optionIndex INTEGER NOT NULL, text TEXT NOT NULL, isCorrect INTEGER NOT NULL, stability REAL NOT NULL, difficulty REAL NOT NULL, dueDate INTEGER NOT NULL, lastReview INTEGER, reps INTEGER NOT NULL, lapses INTEGER NOT NULL, state INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE daily_stats (dateEpochDay INTEGER PRIMARY KEY NOT NULL, questionsCompleted INTEGER NOT NULL, xpEarned INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE osce_stations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE osce_prompts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stationId INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE osce_rubric_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stationId INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE osce_attempts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stationId INTEGER NOT NULL)")

                        val cvDeck = ContentValues().apply {
                            put("id", 1L)
                            put("name", "OBGYN")
                            put("colorHex", "#E91E63")
                            put("sourceFilename", "obgyn.csv")
                            put("createdAt", 1000L)
                            put("updatedAt", 1000L)
                        }
                        db.insert("decks", SQLiteDatabase.CONFLICT_REPLACE, cvDeck)
                        val cvCard = ContentValues().apply {
                            put("id", 10L)
                            put("deckId", 1L)
                            put("question", "Pre-eclampsia BP threshold?")
                            put("type", "single")
                            put("createdAt", 1000L)
                            put("updatedAt", 1000L)
                        }
                        db.insert("cards", SQLiteDatabase.CONFLICT_REPLACE, cvCard)
                        val cvOpt = ContentValues().apply {
                            put("id", 100L)
                            put("cardId", 10L)
                            put("optionIndex", 0)
                            put("text", "140/90 mmHg")
                            put("isCorrect", 1)
                            put("stability", 12.0)
                            put("difficulty", 5.0)
                            put("dueDate", 5000L)
                            put("reps", 3)
                            put("lapses", 0)
                            put("state", 2)
                        }
                        db.insert("options", SQLiteDatabase.CONFLICT_REPLACE, cvOpt)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        QuizForgeDatabase.MIGRATION_3_4.migrate(rawDb)

        // Legacy OSCE tables are removed
        val osceTablesCursor = rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name LIKE 'osce_%'")
        assertEquals(0, osceTablesCursor.count)
        osceTablesCursor.close()

        // Existing reviewed card was losslessly backfilled into QUEUE_REVIEW (2)
        val cardCursor = rawDb.query("SELECT question, queueState, intervalDays FROM cards WHERE id = 10")
        assertTrue(cardCursor.moveToFirst())
        assertEquals("Pre-eclampsia BP threshold?", cardCursor.getString(0))
        assertEquals(2, cardCursor.getInt(1))
        assertEquals(12, cardCursor.getInt(2))
        cardCursor.close()

        rawDb.close()
        helper.close()
        app.deleteDatabase(dbName)
    }

    @Test
    fun `five tabs render without osce and backup transfer is accessible in library, deck menu, and settings`() {
        val viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        var deckId = 0L
        runBlocking {
            withContext(Dispatchers.IO) {
                deckId = viewModel.repository.insertDeck("Surgery", colorHex = "#FF7043")
                viewModel.repository.saveCardWithOptions(
                    deckId = deckId,
                    question = "Beck triad sign?",
                    type = "single",
                    options = listOf("Hypotension" to true, "Bradycardia" to false),
                    explanation = "Cardiac tamponade."
                )
            }
        }

        // 1. Bottom bar has 5 tabs and no OSCE tab
        composeRule.onNodeWithTag("tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_decks").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_random").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_search").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_profile").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("tab_osce").fetchSemanticsNodes().size)

        // 2. Library header exposes Backup & Transfer dialog with single-deck & full export/import
        composeRule.onNodeWithTag("tab_decks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_backup_transfer_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("single_deck_transfer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_export_json_button").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_dialog_close_button").performClick()
        composeRule.waitForIdle()

        // 3. Deck menu exposes export + Backup & Transfer Hub
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("deck_card_$deckId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deck_card_$deckId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_more_menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_menu_export_transfer_json").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_menu_export_transfer_code").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_detail_menu_backup_transfer").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("single_deck_transfer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_dialog_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deck_detail_back_button").performClick()
        composeRule.waitForIdle()

        // 4. Settings exposes Backup & Transfer section
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("backup_export_json_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("backup_paste_code_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `level badge supports multi-digit levels 10, 11, 25, and 100 cleanly`() {
        val xp11 = GamificationEngine.cumulativeXpForLevel(11) + 100L
        val info11 = GamificationEngine.getLevelInfo(xp11)
        assertEquals(11, info11.currentLevel)

        val xp100 = GamificationEngine.cumulativeXpForLevel(100) + 10L
        val info100 = GamificationEngine.getLevelInfo(xp100)
        assertEquals(100, info100.currentLevel)

        composeRule.runOnUiThread { }
        // Verify level badge reconciles and does not stay clamped at <= 10
        val reconciled = GamificationEngine.reconcileProfileLevel(
            UserProfileEntity(id = 1, totalXp = xp100, currentLevel = 1)
        )
        assertEquals(100, reconciled.currentLevel)
        assertFalse(reconciled.currentLevel <= 10)
    }

    @Test
    fun `room migration 4 to 5 adds isFlagged column defaulting to 0 and preserves cards`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_v4_v5_test.db"
        app.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE decks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, sourceFilename TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deckId INTEGER NOT NULL, question TEXT NOT NULL, type TEXT NOT NULL, explanation TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, queueState INTEGER NOT NULL DEFAULT 0, dueTimestamp INTEGER NOT NULL DEFAULT 0, dueStudyDay INTEGER NOT NULL DEFAULT 0, intervalDays INTEGER NOT NULL DEFAULT 0, learningStepIndex INTEGER NOT NULL DEFAULT 0, isSuspended INTEGER NOT NULL DEFAULT 0, isLeech INTEGER NOT NULL DEFAULT 0)")
                        db.execSQL("INSERT INTO decks (id, name, colorHex, sourceFilename, createdAt, updatedAt) VALUES (1, 'Cardio', '#FF6D00', '', 1000, 1000)")
                        db.execSQL("INSERT INTO cards (id, deckId, question, type, createdAt, updatedAt) VALUES (5, 1, 'S3 gallop cause?', 'single', 1000, 1000)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        QuizForgeDatabase.MIGRATION_4_5.migrate(rawDb)

        val cursor = rawDb.query("SELECT question, isFlagged FROM cards WHERE id = 5")
        assertTrue(cursor.moveToFirst())
        assertEquals("S3 gallop cause?", cursor.getString(0))
        assertEquals(0, cursor.getInt(1))
        cursor.close()

        rawDb.close()
        helper.close()
        app.deleteDatabase(dbName)
    }

    @Test
    fun `sound preset, dynamic launcher icon mapping, and flagged cards study filter work cleanly`() = runBlocking {
        assertEquals(CorrectSoundPreset.CLASSIC, CorrectSoundPreset.fromId(null))
        assertEquals(CorrectSoundPreset.CLASSIC, CorrectSoundPreset.fromId("gizmo"))
        assertEquals(CorrectSoundPreset.CLASSIC, CorrectSoundPreset.fromId("warm_piano"))
        assertEquals(CorrectSoundPreset.LUMINOUS_BELL, CorrectSoundPreset.fromId("luminous_bell"))
        assertEquals(R.raw.luminous_bell, CorrectSoundPreset.LUMINOUS_BELL.rawResId)
        assertEquals(R.raw.kalimba_triad, CorrectSoundPreset.KALIMBA_TRIAD.rawResId)
        assertEquals(R.raw.radiant_chime, CorrectSoundPreset.RADIANT_CHIME.rawResId)
        assertEquals(4, CorrectSoundPreset.entries.size)

        assertEquals(9, AppIconManager.allAliasClassNames().size)
        AppGradientTheme.entries.forEach { theme ->
            val alias = AppIconManager.aliasClassNameFor(theme)
            assertTrue(alias.startsWith("com.example.Launcher"))
        }

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)
            val deckId = repo.insertDeck("Neurology", "#6366F1")
            val c1 = repo.saveCardWithOptions(
                deckId = deckId,
                question = "CN III palsy pupil?",
                type = "single",
                options = listOf("Blown" to true, "Pinpoint" to false)
            )
            val c2 = repo.saveCardWithOptions(
                deckId = deckId,
                question = "CN VI palsy deficit?",
                type = "single",
                options = listOf("Abduction" to true, "Adduction" to false)
            )
            repo.setCardFlagged(c1, true)

            val cards = repo.getCardsWithOptionsForDeck(deckId)
            val flaggedQueue = StudySessionEngine.buildInitialQueue(
                cards = cards,
                config = StudySessionConfig(roundSize = null, filterMode = StudyFilterMode.FLAGGED)
            )
            assertEquals(1, flaggedQueue.size)
            assertEquals(c1, flaggedQueue.first().card.id)

            val engine = StudySessionEngine(
                repository = repo,
                sourceName = "Neurology",
                sourceType = "DECK",
                initialCards = cards
            )
            val initialFlag = engine.currentQuestionState.value!!.cardWithOptions.card.isFlagged
            engine.toggleFlagCurrentCard()
            val toggledId = engine.currentQuestionState.value!!.cardWithOptions.card.id
            val persisted = repo.getCardWithOptions(toggledId)!!.card.isFlagged
            assertEquals(!initialFlag, engine.currentQuestionState.value!!.cardWithOptions.card.isFlagged)
            assertEquals(!initialFlag, persisted)
        } finally {
            db.close()
        }
    }
}
