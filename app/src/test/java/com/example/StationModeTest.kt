package com.example

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.DatabaseSeeder
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.data.repository.QuizForgeRepository
import com.example.domain.backup.BackupBundle
import com.example.domain.backup.BackupTransferSerializer
import com.example.domain.fsrs.AnkiRating
import com.example.domain.station.ConceptMatchState
import com.example.domain.station.CsvIssueSeverity
import com.example.domain.station.StationBand
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationMatcher
import com.example.domain.station.StationScorer
import com.example.domain.station.StationStatsCalculator
import com.example.domain.station.StationSupportMode
import com.example.ui.theme.LogoFontPreset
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
class StationModeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `station matcher distinguishes good, vague, wrong, negated, and reworded fragments`() {
        val concepts = listOf(
            StationConceptEntity(
                caseId = "TEST_01",
                conceptId = "C_ADRENALINE",
                seq = 1,
                section = "Act",
                concept = "Give IM adrenaline",
                synonyms = "epinephrine|im epinephrine|1:1000",
                critical = true,
                negationProne = true,
                value = "150 mcg IM"
            ),
            StationConceptEntity(
                caseId = "TEST_01",
                conceptId = "C_GLUCOSE",
                seq = 2,
                section = "Assess",
                concept = "Check capillary glucose",
                synonyms = "bm|blood sugar|sugar",
                critical = true,
                negationProne = true,
                value = ">= 4.0 mmol/L"
            ),
            StationConceptEntity(
                caseId = "TEST_01",
                conceptId = "C_ELECTROLYTES",
                seq = 3,
                section = "Assess",
                concept = "Monitor serum electrolytes and creatinine",
                synonyms = "u&e|renal function",
                critical = false,
                negationProne = false
            ),
            StationConceptEntity(
                caseId = "TEST_01",
                conceptId = "C_STEROID",
                seq = 4,
                section = "Act",
                concept = "Oral dexamethasone",
                synonyms = "steroids|prednisolone",
                critical = false,
                negationProne = false
            )
        )

        // 1. Good + reworded UK/US synonym ("epinephrine" reordered, "sugar" reworded)
        val goodReport = StationMatcher.analyze(
            concepts = concepts,
            sectionAnswers = mapOf(
                "Assess" to "checked sugar capillary level 4.8 and serum electrolytes creatinine",
                "Act" to "administered epinephrine 150 mcg IM into thigh immediately"
            )
        )
        val byIdGood = goodReport.conceptResults.associateBy { it.concept.conceptId }
        assertEquals(ConceptMatchState.FOUND, byIdGood["C_ADRENALINE"]!!.suggestedState)
        assertEquals(ConceptMatchState.FOUND, byIdGood["C_GLUCOSE"]!!.suggestedState)
        assertEquals(ConceptMatchState.FOUND, byIdGood["C_ELECTROLYTES"]!!.suggestedState)
        assertEquals(ConceptMatchState.NOT_FOUND, byIdGood["C_STEROID"]!!.suggestedState)
        assertTrue(goodReport.highlightsBySection["Act"].orEmpty().isNotEmpty())
        assertTrue(byIdGood["C_ADRENALINE"]!!.matchedUserSnippet.orEmpty().contains("150"))

        // 2. Negated inside 3-word window flags UNSURE (not FOUND)
        val negatedReport = StationMatcher.analyze(
            concepts = concepts,
            sectionAnswers = mapOf(
                "Assess" to "did not check glucose",
                "Act" to "no adrenaline given yet"
            )
        )
        val byIdNeg = negatedReport.conceptResults.associateBy { it.concept.conceptId }
        assertEquals(ConceptMatchState.UNSURE, byIdNeg["C_ADRENALINE"]!!.suggestedState)
        assertTrue(byIdNeg["C_ADRENALINE"]!!.negationDetected)
        assertEquals(ConceptMatchState.UNSURE, byIdNeg["C_GLUCOSE"]!!.suggestedState)
        assertTrue(byIdNeg["C_GLUCOSE"]!!.negationDetected)

        // 3. Vague partial mention for non-critical multi-word concept flags UNSURE
        val vagueReport = StationMatcher.analyze(
            concepts = concepts,
            sectionAnswers = mapOf(
                "Assess" to "monitor electrolytes",
                "Act" to "antihistamine only"
            )
        )
        val byIdVague = vagueReport.conceptResults.associateBy { it.concept.conceptId }
        assertEquals(ConceptMatchState.UNSURE, byIdVague["C_ELECTROLYTES"]!!.suggestedState)
        assertEquals(ConceptMatchState.NOT_FOUND, byIdVague["C_ADRENALINE"]!!.suggestedState)
    }

    @Test
    fun `station scorer applies confirmed thresholds, critical miss borderline cap, and level unlock progression`() {
        val concepts = listOf(
            StationConceptEntity(caseId = "S1", conceptId = "C1", seq = 1, section = "Assess", concept = "Check glucose", critical = true),
            StationConceptEntity(caseId = "S1", conceptId = "C2", seq = 2, section = "Act", concept = "Give O2", critical = false),
            StationConceptEntity(caseId = "S1", conceptId = "C3", seq = 3, section = "Act", concept = "IV fluids", critical = false),
            StationConceptEntity(caseId = "S1", conceptId = "C4", seq = 4, section = "Escalate/Explain", concept = "Call senior", critical = false)
        )

        // 3/4 = 75% (>=70% pass), BUT C1 critical is NOT_FOUND -> capped at BORDERLINE
        val cappedScore = StationScorer.evaluateConfirmedScore(
            concepts = concepts,
            confirmedStates = mapOf(
                "C1" to ConceptMatchState.NOT_FOUND,
                "C2" to ConceptMatchState.FOUND,
                "C3" to ConceptMatchState.FOUND,
                "C4" to ConceptMatchState.FOUND
            ),
            passThreshold = 70,
            borderlineThreshold = 50
        )
        assertEquals(75, cappedScore.overallPercent)
        assertTrue(cappedScore.cappedByCritical)
        assertEquals(StationBand.BORDERLINE, cappedScore.band)
        assertEquals(0, cappedScore.sectionPercentages["Assess"])
        assertEquals(100, cappedScore.sectionPercentages["Act"])

        // Progression gating: Level 2 locked until 2 attempts >=70% on Level 1, or manual override
        val oneAttempt = listOf(
            StationAttemptEntity(
                caseId = "S1", stationTitle = "S1", stationType = "Emergency", topicGroup = "Resus",
                contentLevel = 1, supportMode = "STANDARD", confirmedScorePercent = 80,
                band = "PASS", criticalMissedCount = 0, cappedByCritical = false, rating = "GOOD",
                sectionScoresJson = "{}", confirmedFoundIdsJson = "[]", confirmedMissedIdsJson = "[]",
                confirmedUnsureIdsJson = "[]", userAnswerSectionsJson = "{}", elapsedSeconds = 200
            )
        )
        assertFalse(StationScorer.isContentLevelUnlocked(2, oneAttempt, manualOverride = false))
        assertTrue(StationScorer.isContentLevelUnlocked(2, oneAttempt, manualOverride = true))

        val twoAttempts = oneAttempt + oneAttempt.first().copy(confirmedScorePercent = 72)
        assertTrue(StationScorer.isContentLevelUnlocked(2, twoAttempts, manualOverride = false))
        assertTrue(StationScorer.isSupportModeUnlocked(StationSupportMode.PRESSURE, twoAttempts, manualOverride = false))
    }

    @Test
    fun `dual csv import validates row issues and re-import preserves fsrs schedule and attempts`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)
            val stationsCsv = """
                case_id,title,station_type,level,topic_group,stem,candidate_instructions,time_limit_min,model_answer,verified
                CSV_01,Acute Asthma,Emergency,1,Respiratory,Wheeze and hypoxia.,Treat immediately.,5,Assess ABCDE and give high-flow oxygen and salbutamol.,true
                CSV_BAD,Broken Level,Emergency,9,Respiratory,Stem,Inst,5,Model,true
            """.trimIndent()
            val conceptsCsv = """
                case_id,concept_id,seq,section,concept,synonyms,critical,negation_prone,value
                CSV_01,C1,1,Assess,ABCDE assessment,abc,true,true,Rapid primary survey
                CSV_01,C2,2,Act,High-flow oxygen,oxygen,true,true,15L NRB
                UNKNOWN_CASE,C9,1,Act,Orphan concept,,false,false,
            """.trimIndent()

            val firstReport = repo.importStationCsvBundle(stationsCsv, conceptsCsv)
            assertEquals(1, firstReport.stationsImported)
            assertEquals(2, firstReport.conceptsImported)
            assertTrue(firstReport.issues.any { it.severity == CsvIssueSeverity.ERROR && it.message.contains("Invalid level") })
            assertTrue(firstReport.issues.any { it.severity == CsvIssueSeverity.ERROR && it.message.contains("unknown case_id") })

            // Simulate scheduling state + attempt on CSV_01
            val stationLoaded = repo.getAllStationsWithConcepts().first { it.station.caseId == "CSV_01" }
            val debriefOutcome = repo.completeStationDebrief(
                stationWithConcepts = stationLoaded,
                supportMode = StationSupportMode.STANDARD,
                sectionAnswers = mapOf("Assess" to "ABCDE"),
                confirmedStates = mapOf(
                    "C1" to ConceptMatchState.FOUND,
                    "C2" to ConceptMatchState.NOT_FOUND
                ),
                rating = AnkiRating.GOOD,
                elapsedSeconds = 180,
                passThreshold = 70,
                borderlineThreshold = 50,
                rolloverHour = 4,
                createMissCards = true
            )
            assertEquals(1, debriefOutcome.createdMissCardIds.size)

            // Verify confirmed-only rule: if C2 is confirmed FOUND despite matcher output, ZERO cards created
            val secondLoaded = repo.getAllStationsWithConcepts().first { it.station.caseId == "CSV_01" }
            val noMissOutcome = repo.completeStationDebrief(
                stationWithConcepts = secondLoaded,
                supportMode = StationSupportMode.STANDARD,
                sectionAnswers = emptyMap(),
                confirmedStates = mapOf(
                    "C1" to ConceptMatchState.FOUND,
                    "C2" to ConceptMatchState.FOUND
                ),
                rating = AnkiRating.EASY,
                elapsedSeconds = 120,
                passThreshold = 70,
                borderlineThreshold = 50,
                rolloverHour = 4,
                createMissCards = true
            )
            assertEquals(0, noMissOutcome.createdMissCardIds.size)

            // Re-import updated stationsCsv wording — FSRS reps & attempt history MUST survive!
            val updatedStationsCsv = """
                case_id,title,station_type,level,topic_group,stem,candidate_instructions,time_limit_min,model_answer,verified
                CSV_01,Acute Severe Asthma (Updated),Emergency,1,Respiratory,Updated stem.,Treat immediately.,5,Assess ABCDE and give high-flow oxygen and salbutamol.,true
            """.trimIndent()
            val secondReport = repo.importStationCsvBundle(updatedStationsCsv, conceptsCsv)
            assertEquals(0, secondReport.stationsImported)
            assertEquals(1, secondReport.stationsUpdated)

            val preservedStation = db.stationDao().getStationWithConcepts("CSV_01")!!
            assertEquals("Acute Severe Asthma (Updated)", preservedStation.station.title)
            assertEquals(2, preservedStation.station.reps)
            assertEquals(2, db.stationDao().getAllAttempts().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 5 to 6 preserves cards and creates station tables plus backup v2 preserves logo font and station data`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_v5_v6_test.db"
        app.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE decks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, sourceFilename TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deckId INTEGER NOT NULL, question TEXT NOT NULL, type TEXT NOT NULL, explanation TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, queueState INTEGER NOT NULL DEFAULT 0, dueTimestamp INTEGER NOT NULL DEFAULT 0, dueStudyDay INTEGER NOT NULL DEFAULT 0, intervalDays INTEGER NOT NULL DEFAULT 0, learningStepIndex INTEGER NOT NULL DEFAULT 0, isSuspended INTEGER NOT NULL DEFAULT 0, isLeech INTEGER NOT NULL DEFAULT 0, isFlagged INTEGER NOT NULL DEFAULT 0)")
                        db.insert("decks", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("id", 1L)
                            put("name", "Cardiology")
                            put("colorHex", "#3B82F6")
                            put("sourceFilename", "cardio.csv")
                            put("createdAt", 100L)
                            put("updatedAt", 100L)
                        })
                        db.insert("cards", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("id", 7L)
                            put("deckId", 1L)
                            put("question", "First-line for VT with pulse?")
                            put("type", "single")
                            put("createdAt", 100L)
                            put("updatedAt", 100L)
                            put("isFlagged", 1)
                        })
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        QuizForgeDatabase.MIGRATION_5_6.migrate(rawDb)

        val stationTableCheck = rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('stations','station_concepts','station_attempts','station_drafts')")
        assertEquals(4, stationTableCheck.count)
        stationTableCheck.close()

        val cardCheck = rawDb.query("SELECT question, isFlagged FROM cards WHERE id = 7")
        assertTrue(cardCheck.moveToFirst())
        assertEquals("First-line for VT with pulse?", cardCheck.getString(0))
        assertEquals(1, cardCheck.getInt(1))
        cardCheck.close()
        rawDb.close()
        helper.close()
        app.deleteDatabase(dbName)

        // Backup v2 roundtrip with logoFontId + station settings + stations
        val memDb = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            DatabaseSeeder.seedInitialData(memDb)
            val repo = QuizForgeRepository(memDb, app)
            val snapshot = AppSettingsSnapshot(
                isDarkMode = false,
                chimeVolume = 1.0f,
                gradientThemeId = "original",
                userName = "Candidate",
                oledBlackMode = false,
                cardContrastId = "balanced",
                useCustomTheme = false,
                customPrimaryHex = "#6366F1",
                customSecondaryHex = "#8B5CF6",
                rolloverHour = 4,
                dailyNewLimit = 20,
                dailyReviewLimit = 150,
                leechThreshold = 8,
                logoFontId = LogoFontPreset.CINZEL.id,
                stationPassThreshold = 75,
                stationBorderlineThreshold = 55,
                stationDifficultyOverride = true
            )
            val bundle = repo.exportFullBackup(snapshot)
            assertEquals(3, bundle.schemaVersion)
            assertTrue(bundle.stations.isNotEmpty())
            val qf1 = BackupTransferSerializer.encodeTransferCode(bundle)
            val decoded = BackupTransferSerializer.decodeAuto(qf1).getOrThrow().first
            assertEquals(LogoFontPreset.CINZEL.id, decoded.settings?.logoFontId)
            assertEquals(75, decoded.settings?.stationPassThreshold)
            assertEquals(55, decoded.settings?.stationBorderlineThreshold)
            assertTrue(decoded.settings?.stationDifficultyOverride == true)
            assertEquals(bundle.stations.size, decoded.stations.size)
        } finally {
            memDb.close()
        }
    }

    @Test
    fun `station hub and full perform-reveal-debrief flow works offline end to end`() {
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("tab_stations").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_station_mode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_stations").performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(5000L) {
            composeRule.onAllNodes(hasTestTag("stations_start_due_button") and isEnabled())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("stations_start_due_button").performClick()
        composeRule.waitForIdle()

        // Brief -> Start Perform
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("station_start_perform_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("station_start_perform_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Perform -> type recall fragments -> Finish Early
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("station_input_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("station_input_0").performTextInput("ABCDE airway stridor check glucose")
        composeRule.onNodeWithTag("station_finish_early_button").performClick()
        composeRule.waitForIdle()

        // Reveal -> Continue (skips or goes through Decide -> Debrief)
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("station_reveal_score_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("station_reveal_continue_button").performClick()
        composeRule.waitForIdle()

        if (composeRule.onAllNodesWithTag("station_decide_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("station_decide_skip_button").performClick()
            composeRule.waitForIdle()
        }

        // Debrief -> Complete & Schedule
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("station_commit_debrief_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("station_commit_debrief_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithTag("station_completed_summary_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("station_completed_summary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("station_completed_done_button").performClick()
        composeRule.waitForIdle()

        // Returned cleanly to Stations Hub
        composeRule.onNodeWithTag("stations_start_due_button").assertIsDisplayed()
    }
}
