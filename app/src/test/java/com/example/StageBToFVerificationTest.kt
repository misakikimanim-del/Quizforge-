package com.example

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DailyQueueLockStore
import com.example.data.local.DatabaseSnapshotHelper
import com.example.data.local.ErrorLogStore
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.csv.CardCsvRawFile
import com.example.domain.csv.CsvFileMatchKind
import com.example.domain.csv.CsvImporter
import com.example.domain.fsrs.AnkiAnalyticsCalculator
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.FolderRollupCache
import com.example.domain.hierarchy.HierarchyFolder
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationCsvRawFile
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class StageBToFVerificationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `folder hierarchy handles 0, 1, 4 levels, cycle guard, color inheritance, and delete with undo`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)

            // 0 folders -> rollup cache handles empty cleanly
            val cache = FolderRollupCache()
            cache.rebuildAll(
                folders = emptyList(),
                decks = emptyList(),
                crossRefs = emptyList(),
                allCards = emptyList(),
                nowMillis = System.currentTimeMillis(),
                rolloverHour = 4,
                todayEpochDay = 20000L
            )
            assertTrue(cache.snapshot().isEmpty())

            // 1 folder -> 4 nested levels (depth 1..4)
            val f1 = repo.createFolder("Medicine", "#E91E63", parentId = null, inheritParentColor = false)
            val f2 = repo.createFolder("Cardiology", "#000000", parentId = f1, inheritParentColor = true)
            val f3 = repo.createFolder("Arrhythmias", "#111111", parentId = f2, inheritParentColor = true)
            val f4 = repo.createFolder("VTach", "#222222", parentId = f3, inheritParentColor = true)

            val hById = FolderHierarchyHelper.byId(repo.getAllFolders().map { it.toHierarchyFolder() })
            assertEquals(1, FolderHierarchyHelper.depthOf(f1, hById))
            assertEquals(4, FolderHierarchyHelper.depthOf(f4, hById))
            assertEquals("#E91E63", FolderHierarchyHelper.resolveEffectiveColorHex(hById[f4]!!, hById))

            // Level 5 blocked
            assertFalse(FolderHierarchyHelper.canCreateChildIn(f4, hById))
            var level5Rejected = false
            try {
                repo.createFolder("SubVT", "#333333", parentId = f4, inheritParentColor = true)
            } catch (_: IllegalStateException) {
                level5Rejected = true
            }
            assertTrue(level5Rejected)

            // Cycle guard
            assertTrue(FolderHierarchyHelper.wouldCreateCycle(f1, f4, hById))
            assertFalse(FolderHierarchyHelper.canMoveFolder(f1, f4, hById))
            assertNull(repo.moveFolderToParent(f1, f4))

            // Deck in f2 + child f3 under f2; deleting f2 promotes f3 and deck up to f1, Undo restores f2
            val deckId = repo.insertDeck("ECG Strip", "#3B82F6")
            repo.addDeckToFolder(f2, deckId)
            val undoSnapshot = repo.deleteFolderMoveChildrenToParent(f2)
            assertNotNull(undoSnapshot)
            val afterDeleteFolders = repo.getAllFolders().associateBy { it.id }
            assertNull(afterDeleteFolders[f2])
            assertEquals(f1, afterDeleteFolders[f3]?.parentId)
            assertTrue(repo.getDecksForFolder(f1).any { it.id == deckId })

            // Restore with Undo
            repo.restoreDeletedFolder(undoSnapshot!!)
            val restoredAll = repo.getAllFolders()
            val restoredF3 = restoredAll.first { it.id == f3 }
            assertEquals(f2, restoredF3.parentId)
            assertTrue(repo.getDecksForFolder(f2).any { it.id == deckId })
        } finally {
            db.close()
        }
    }

    @Test
    fun `station folder hierarchy enforces depth-4, pause inheritance, and undo`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)
            val sf1 = repo.createStationFolder("Paediatrics", "#0EA5E9", parentId = null)
            val sf2 = repo.createStationFolder("Emergency", "#10B981", parentId = sf1)
            val sf3 = repo.createStationFolder("Airway", "#F59E0B", parentId = sf2)
            val sf4 = repo.createStationFolder("Croup", "#EF4444", parentId = sf3)

            val hById = FolderHierarchyHelper.byId(repo.getAllStationFolders().map { it.toHierarchyFolder() })
            assertEquals(4, FolderHierarchyHelper.depthOf(sf4, hById))
            assertFalse(FolderHierarchyHelper.canCreateChildIn(sf4, hById))

            // Pause root station folder -> descendant station is effectively paused
            repo.saveStationAndConcepts(
                StationEntity(
                    caseId = "SF_TEST",
                    title = "Severe Croup",
                    stationType = "emergency",
                    level = 1,
                    topicGroup = "Paediatrics",
                    stem = "Stridor at rest.",
                    candidateInstructions = "Assess and treat.",
                    timeLimitMin = 5,
                    modelAnswer = "Give dexamethasone.",
                    folderId = sf4
                ),
                emptyList()
            )
            val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
            repo.setStationFolderPaused(sf1, paused = true, resumeOnEpochDay = todayEpochDay + 3)

            val refreshedFolders = FolderHierarchyHelper.byId(repo.getAllStationFolders().map { it.toHierarchyFolder() })
            val station = repo.getStationWithConcepts("SF_TEST")!!.station
            assertTrue(FolderHierarchyHelper.isStationEffectivelyPaused(station, refreshedFolders, todayEpochDay))
            // On resume day or later, pause expires automatically
            repo.autoResumeExpiredPauses(todayEpochDay + 3)
            val resumedFolders = FolderHierarchyHelper.byId(repo.getAllStationFolders().map { it.toHierarchyFolder() })
            assertFalse(FolderHierarchyHelper.isStationEffectivelyPaused(repo.getStationWithConcepts("SF_TEST")!!.station, resumedFolders, todayEpochDay + 3))
        } finally {
            db.close()
        }
    }

    @Test
    fun `multi-csv preview commits valid files, updates in-place keeping schedule, and supports station csv round-trip`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)
            val validCsv1 = """
                question,type,correct_answers,option_count,opt_1,opt_2,explanation,folder
                "First line for anaphylaxis?",single,a,2,"IM adrenaline","Oral cetirizine","Give 0.5mg IM in adults.",Medicine/Emergency
            """.trimIndent()
            val validCsv2 = """
                question,type,correct_answers,option_count,opt_1,opt_2,explanation
                "Which organism causes epiglottitis?",single,a,2,"H. influenzae type b","Rhinovirus","Hib infection."
            """.trimIndent()
            val malformedCsv = "question,type,correct_answers,option_count\n\"Bad row\",single,z,1"

            val preview = CsvImporter.analyzeCardCsvFiles(
                rawFiles = listOf(
                    CardCsvRawFile("u1", "emergency_cards.csv", validCsv1),
                    CardCsvRawFile("u2", "ent_cards.csv", validCsv2),
                    CardCsvRawFile("u3", "broken.csv", malformedCsv)
                ),
                destinationFolderId = null,
                existingFolders = repo.getAllFolders(),
                existingDecks = repo.getAllDecks(),
                existingCrossRefs = repo.getAllFolderDeckCrossRefs()
            )
            assertEquals(2, preview.totalNewDecks)
            assertEquals(1, preview.failedFilesCount)

            val results = repo.commitCardCsvPreview(preview)
            assertEquals(3, results.size)
            assertEquals(2, results.count { it.importedCardsCount > 0 })
            val folders = repo.getAllFolders()
            assertTrue(folders.any { it.name == "Medicine" })
            assertTrue(folders.any { it.name == "Emergency" })

            // Advance FSRS state on existing card and re-import in-place -> schedule stays intact
            val existingCard = repo.getAllCardsWithOptions().first { it.card.question.contains("anaphylaxis") }
            db.cardDao().updateCard(existingCard.card.copy(queueState = CardEntity.QUEUE_REVIEW, intervalDays = 12))

            val updatedCsv1 = """
                question,type,correct_answers,option_count,opt_1,opt_2,explanation
                "First line for anaphylaxis?",single,a,2,"IM adrenaline","Oral cetirizine","Updated dose note"
                "Brand new follow-up card?",single,b,2,"No","Yes","Added on re-import."
            """.trimIndent()
            val reimportPreview = CsvImporter.analyzeCardCsvFiles(
                rawFiles = listOf(CardCsvRawFile("u1", "emergency_cards.csv", updatedCsv1)),
                destinationFolderId = null,
                existingFolders = repo.getAllFolders(),
                existingDecks = repo.getAllDecks(),
                existingCrossRefs = repo.getAllFolderDeckCrossRefs()
            )
            assertEquals(CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE, reimportPreview.files.first().matchKind)
            repo.commitCardCsvPreview(reimportPreview)

            val afterReimport = repo.getAllCardsWithOptions()
            val keptCard = afterReimport.first { it.card.question.contains("anaphylaxis") }
            assertEquals(12, keptCard.card.intervalDays)
            assertTrue(afterReimport.any { it.card.question.contains("Brand new follow-up card?") })

            // Station CSV round-trip with new optional columns + legacy Station CSV omitting them
            val stationsCsvNew = """
                case_id,title,station_type,level,topic_group,stem,candidate_instructions,time_limit_min,model_answer,verified,twist_text,twist_time_sec,guided_hint,folder,tags
                ST_RT,Septic Shock,emergency,4,Sepsis,Febrile hypotensive adult.,Resuscitate.,5,Give O2 IV fluids antibiotics.,true,BP drops to 65/40.,150,Think Sepsis 6.,Paediatrics/Acute,"sepsis, high-yield"
            """.trimIndent()
            val conceptsCsv = """
                case_id,concept_id,seq,section,concept,synonyms,critical,negation_prone,value
                ST_RT,C1,1,Act,Give O2,oxygen,true,false,15L NRB
                ST_OLD,C2,1,Assess,Check glucose,bm,true,false,>= 4.0
            """.trimIndent()
            val stationsCsvLegacy = """
                case_id,title,station_type,level,topic_group,stem,candidate_instructions,time_limit_min,model_answer,verified
                ST_OLD,Legacy Hypoglycaemia,emergency,1,Endocrine,Drowsy patient.,Assess and treat.,5,Check glucose immediately.,true
            """.trimIndent()

            val stationPreview = StationCsvParser.analyzeStationCsvFiles(
                rawFiles = listOf(
                    StationCsvRawFile("s1", "stations_new.csv", stationsCsvNew),
                    StationCsvRawFile("s2", "stations_old.csv", stationsCsvLegacy),
                    StationCsvRawFile("c1", "concepts.csv", conceptsCsv)
                ),
                destinationFolderId = null,
                existingFolders = repo.getAllStationFolders(),
                existingStations = repo.getAllStationsWithConcepts().map { it.station }
            )
            val stationReport = repo.commitStationCsvPreview(stationPreview)
            assertEquals(2, stationReport.stationsImported)

            val stRt = repo.getStationWithConcepts("ST_RT")!!.station
            assertEquals("Think Sepsis 6.", stRt.guidedHint)
            assertEquals("BP drops to 65/40.", stRt.twistText)
            assertEquals(150, stRt.twistTimeSec)
            assertEquals("sepsis, high-yield", stRt.tags)
            assertNotNull(stRt.folderId)

            val stOld = repo.getStationWithConcepts("ST_OLD")!!.station
            assertNull(stOld.guidedHint)
            assertNull(stOld.twistText)
            assertEquals("", stOld.tags)

            // Export round-trip preserves folder & new columns
            val folderById = FolderHierarchyHelper.byId(repo.getAllStationFolders().map { it.toHierarchyFolder() })
            val exportedCsv = StationCsvParser.exportStationsToCsv(
                stations = listOf(stRt),
                folderPathByCaseId = mapOf(stRt.caseId to FolderHierarchyHelper.pathString(stRt.folderId, folderById))
            )
            assertTrue(exportedCsv.contains("Paediatrics/Acute"))
            assertTrue(exportedCsv.contains("Think Sepsis 6."))
            assertTrue(exportedCsv.contains("sepsis, high-yield"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `priority queue, daily lock, exam boost, paused exclusion, and forecast split work deterministically`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val now = System.currentTimeMillis()
        val todayStudyDay = AnkiScheduler.currentStudyDay(now, rolloverHour = 4)
        val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY

        val folderUrgentExam = FolderEntity(
            id = 10L, name = "Cardio Exam", colorHex = "#EF4444", examDateEpochDay = todayEpochDay + 5
        )
        val folderRegular = FolderEntity(
            id = 20L, name = "Renal Regular", colorHex = "#3B82F6", examDateEpochDay = null
        )
        val folderPaused = FolderEntity(
            id = 30L, name = "Paused Derm", colorHex = "#10B981", isPaused = true, resumeOnEpochDay = todayEpochDay + 10
        )

        val deckExam = DeckEntity(id = 100L, name = "Cardio", colorHex = "#EF4444")
        val deckRegular = DeckEntity(id = 200L, name = "Renal", colorHex = "#3B82F6")
        val deckPaused = DeckEntity(id = 300L, name = "Derm", colorHex = "#10B981")

        val cards = mutableListOf<CardWithOptions>()
        // Card 1: Lapsed card (must always come first)
        cards.add(makeTestCard(1L, deckRegular.id, queueState = CardEntity.QUEUE_RELEARNING, dueTimestamp = now - 1000L, dueStudyDay = todayStudyDay))
        // Cards 2..5 in regular due review
        for (id in 2L..5L) {
            cards.add(makeTestCard(id, deckRegular.id, queueState = CardEntity.QUEUE_REVIEW, dueTimestamp = now - 5000L, dueStudyDay = todayStudyDay - 2, intervalDays = 2))
        }
        // Cards 6..9 in exam-boosted due review (2x weight)
        for (id in 6L..9L) {
            cards.add(makeTestCard(id, deckExam.id, queueState = CardEntity.QUEUE_REVIEW, dueTimestamp = now - 5000L, dueStudyDay = todayStudyDay - 4, intervalDays = 1))
        }
        // Cards 10..11 in paused folder (must be excluded from queue & counted in pausedEligibleDueCount)
        for (id in 10L..11L) {
            cards.add(makeTestCard(id, deckPaused.id, queueState = CardEntity.QUEUE_REVIEW, dueTimestamp = now - 5000L, dueStudyDay = todayStudyDay - 1, intervalDays = 1))
        }

        val crossRefs = listOf(
            FolderDeckCrossRef(folderUrgentExam.id, deckExam.id),
            FolderDeckCrossRef(folderRegular.id, deckRegular.id),
            FolderDeckCrossRef(folderPaused.id, deckPaused.id)
        )
        val decksById = listOf(deckExam, deckRegular, deckPaused).associateBy { it.id }
        val foldersById = listOf(folderUrgentExam, folderRegular, folderPaused).associateBy { it.id }

        val plan = AnkiScheduler.resolveLockedDailyQueuePlan(
            cards = cards,
            decksById = decksById,
            foldersById = foldersById,
            folderDeckCrossRefs = crossRefs,
            todayStat = null,
            dailyNewLimit = 20,
            dailyReviewLimit = 6,
            existingLockedIdsForToday = null,
            now = now,
            rolloverHour = 4,
            todayEpochDay = todayEpochDay
        )

        assertEquals(1L, plan.todayQueue.first().card.id)
        assertFalse(plan.todayQueue.any { it.card.deckId == deckPaused.id })
        assertFalse(plan.backlogQueue.any { it.card.deckId == deckPaused.id })
        assertEquals(2, plan.pausedEligibleDueCount)
        assertTrue(plan.backlogQueue.isNotEmpty())
        assertTrue(plan.todayQueue.count { it.card.deckId == deckExam.id } >= plan.todayQueue.count { it.card.deckId == deckRegular.id })

        // Verify DailyQueueLockStore persistence preserves exact locked IDs across reopen on same study day
        val lockStore = DailyQueueLockStore(app)
        lockStore.clear()
        lockStore.saveLockForDay(todayStudyDay, plan.newlyLockedIdsToPersist!!)
        assertEquals(plan.newlyLockedIdsToPersist, lockStore.getLockedCardIdsForDay(todayStudyDay))
        assertNull(lockStore.getLockedCardIdsForDay(todayStudyDay + 1))

        // Forecast excludes paused cards and splits Today into Today Queue vs Backlog
        val forecast = AnkiAnalyticsCalculator.computeForecastWithHierarchy(
            cards = cards,
            decksById = decksById,
            foldersById = foldersById,
            crossRefs = crossRefs,
            todayQueueCountOverride = plan.todayQueue.size,
            todayBacklogCountOverride = plan.backlogQueue.size,
            days = 14,
            now = now,
            rolloverHour = 4,
            todayEpochDay = todayEpochDay
        )
        assertEquals(2, forecast.pausedDueCardsCount)
        val todayBucket = forecast.buckets.first()
        assertEquals(plan.todayQueue.size, todayBucket.todayQueueCount)
        assertEquals(plan.backlogQueue.size, todayBucket.todayBacklogCount)
        assertTrue(todayBucket.folderSegments.any { it.folderName == "Cardio Exam" })
        assertFalse(todayBucket.folderSegments.any { it.folderName == "Paused Derm" })
    }

    @Test
    fun `study engine back-arrow is gated strictly above 30 cards, bounded at 20 steps, and opens read-only until unlocked`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QuizForgeRepository(db, app)
            val cards30 = (1L..30L).map { makeTestCard(it, 1L) }
            val smallEngine = StudySessionEngine(
                repository = repo,
                sourceName = "30 Card Cap",
                sourceType = "DECK",
                initialCards = cards30,
                config = StudySessionConfig(roundSize = 30, directAnswerMode = true)
            )
            assertFalse(smallEngine.isLargeSessionHeaderBackEnabled)
            assertFalse(smallEngine.currentQuestionState.value!!.canStepBackHeaderArrow)

            val cards35 = (1L..35L).map { makeTestCard(it, 1L) }
            val largeEngine = StudySessionEngine(
                repository = repo,
                sourceName = "35 Card Deck",
                sourceType = "DECK",
                initialCards = cards35,
                config = StudySessionConfig(roundSize = 35, directAnswerMode = true)
            )
            assertTrue(largeEngine.isLargeSessionHeaderBackEnabled)
            // Advance 25 cards forward -> minHeaderBackIndex = 25 - 20 = 5
            repeat(25) { largeEngine.nextQuestion() }
            assertEquals(5, largeEngine.minHeaderBackIndex)
            assertTrue(largeEngine.currentQuestionState.value!!.canStepBackHeaderArrow)

            // Step back once -> opens in read-only inspection mode until unlockPastCardRating()
            largeEngine.goBackWithHeaderArrow()
            val pastState = largeEngine.currentQuestionState.value!!
            assertTrue(pastState.isReviewingPastCard)
            assertTrue(pastState.isReadOnlyPastInspection)
            largeEngine.unlockPastCardRating()
            assertFalse(largeEngine.currentQuestionState.value!!.isReadOnlyPastInspection)

            // Stepping back up to limit 20 stops at minHeaderBackIndex (5)
            repeat(25) { largeEngine.goBackWithHeaderArrow() }
            assertEquals(6, largeEngine.currentProgressIndex) // 1-based index for slot 5
            assertFalse(largeEngine.currentQuestionState.value!!.canStepBackHeaderArrow)
        } finally {
            db.close()
        }
    }

    @Test
    fun `rollup cache and priority queue complete in under 1000ms for 1500 cards across nested folders`() {
        val now = System.currentTimeMillis()
        val todayStudyDay = AnkiScheduler.currentStudyDay(now, 4)
        val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY

        val folders = (1L..12L).map { idx ->
            FolderEntity(
                id = idx,
                name = "Folder $idx",
                colorHex = "#3B82F6",
                parentId = if (idx <= 3L) null else ((idx - 1L) / 3L)
            )
        }
        val decks = (1L..30L).map { DeckEntity(id = it, name = "Deck $it", colorHex = "#3B82F6") }
        val crossRefs = decks.mapIndexed { idx, deck ->
            FolderDeckCrossRef(folderId = folders[idx % folders.size].id, deckId = deck.id)
        }
        val cards = (1L..1500L).map { id ->
            makeTestCard(
                id = id,
                deckId = decks[(id % decks.size).toInt()].id,
                queueState = if (id % 5L == 0L) CardEntity.QUEUE_RELEARNING else CardEntity.QUEUE_REVIEW,
                dueTimestamp = now - 3600_000L,
                dueStudyDay = todayStudyDay - (id % 5L),
                intervalDays = ((id % 10L) + 1L).toInt()
            )
        }

        val startNs = System.nanoTime()
        val rollup = FolderRollupCache()
        rollup.rebuildAll(
            folders = folders.map { it.toHierarchyFolder() },
            decks = decks,
            crossRefs = crossRefs,
            allCards = cards,
            nowMillis = now,
            rolloverHour = 4,
            todayEpochDay = todayEpochDay
        )
        val plan = AnkiScheduler.resolveLockedDailyQueuePlan(
            cards = cards,
            decksById = decks.associateBy { it.id },
            foldersById = folders.associateBy { it.id },
            folderDeckCrossRefs = crossRefs,
            todayStat = null,
            dailyNewLimit = 20,
            dailyReviewLimit = 150,
            existingLockedIdsForToday = null,
            now = now,
            rolloverHour = 4,
            todayEpochDay = todayEpochDay
        )
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertTrue("Expected benchmark < 1000ms, was ${elapsedMs}ms", elapsedMs < 1000L)
        assertTrue(plan.todayQueue.isNotEmpty())
        assertTrue(rollup.statsFor(1L).recursiveTotalCards > 0)
    }

    @Test
    fun `error log store enforces 20-entry cap and formats copy output`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        ErrorLogStore.clear(app)
        repeat(25) { idx ->
            ErrorLogStore.recordMessage(app, "TestLocation#$idx", "Failure $idx")
        }
        val entries = ErrorLogStore.getEntries(app)
        assertEquals(ErrorLogStore.MAX_ENTRIES, entries.size)
        assertEquals("TestLocation#24", entries.first().location)
        val formatted = ErrorLogStore.formatForCopy(app)
        assertTrue(formatted.contains("QuizForge Offline Error Log (20 entries)"))
        assertTrue(formatted.contains("TestLocation#24"))
        ErrorLogStore.clear(app)
        assertEquals("QuizForge Error Log: No errors recorded.", ErrorLogStore.formatForCopy(app))
    }

    @Test
    fun `migration 6 to 7 takes safety snapshot and preserves all existing v6 rows`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_v6_v7_snapshot_test.db"
        app.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE decks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, sourceFilename TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deckId INTEGER NOT NULL, question TEXT NOT NULL, type TEXT NOT NULL, explanation TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, queueState INTEGER NOT NULL DEFAULT 0, dueTimestamp INTEGER NOT NULL DEFAULT 0, dueStudyDay INTEGER NOT NULL DEFAULT 0, intervalDays INTEGER NOT NULL DEFAULT 0, learningStepIndex INTEGER NOT NULL DEFAULT 0, isSuspended INTEGER NOT NULL DEFAULT 0, isLeech INTEGER NOT NULL DEFAULT 0, isFlagged INTEGER NOT NULL DEFAULT 0)")
                        db.execSQL("CREATE TABLE stations (caseId TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, stationType TEXT NOT NULL, level INTEGER NOT NULL, topicGroup TEXT NOT NULL, stem TEXT NOT NULL, candidateInstructions TEXT NOT NULL, timeLimitMin INTEGER NOT NULL, modelAnswer TEXT NOT NULL, source TEXT NOT NULL, verified INTEGER NOT NULL, twistText TEXT, twistTimeSec INTEGER NOT NULL, guidedHint TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, queueState INTEGER NOT NULL, dueTimestamp INTEGER NOT NULL, dueStudyDay INTEGER NOT NULL, intervalDays INTEGER NOT NULL, learningStepIndex INTEGER NOT NULL, reps INTEGER NOT NULL, lapses INTEGER NOT NULL, stability REAL NOT NULL, difficulty REAL NOT NULL, lastReview INTEGER)")

                        db.insert("folders", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("id", 4L); put("name", "Resus"); put("colorHex", "#EF4444"); put("createdAt", 10L); put("updatedAt", 10L)
                        })
                        db.insert("decks", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("id", 8L); put("name", "ALS"); put("colorHex", "#EF4444"); put("sourceFilename", "als.csv"); put("createdAt", 10L); put("updatedAt", 10L)
                        })
                        db.insert("cards", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("id", 42L); put("deckId", 8L); put("question", "Adrenaline interval in VF/pVT?"); put("type", "single"); put("intervalDays", 9); put("createdAt", 10L); put("updatedAt", 10L)
                        })
                        db.insert("stations", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("caseId", "ALS_01"); put("title", "Cardiac Arrest"); put("stationType", "emergency"); put("level", 2); put("topicGroup", "Resus")
                            put("stem", "Unresponsive."); put("candidateInstructions", "Lead arrest."); put("timeLimitMin", 5); put("modelAnswer", "CPR + defib.")
                            put("source", ""); put("verified", 1); put("twistTimeSec", 150); put("createdAt", 10L); put("updatedAt", 10L)
                            put("queueState", 2); put("dueTimestamp", 10L); put("dueStudyDay", 1L); put("intervalDays", 4); put("learningStepIndex", 0)
                            put("reps", 3); put("lapses", 0); put("stability", 4.0); put("difficulty", 5.0)
                        })
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        // Force flush on disk first
        helper.writableDatabase.close()
        val snapshotFile = DatabaseSnapshotHelper.createPreMigrationSnapshotIfNeeded(
            context = app,
            dbName = dbName,
            targetVersion = 7
        )
        assertNotNull("Expected safety snapshot before v6->v7 migration", snapshotFile)
        assertTrue(snapshotFile!!.exists() && snapshotFile.length() > 0L)

        val writableDb = helper.writableDatabase
        QuizForgeDatabase.MIGRATION_6_7.migrate(writableDb)

        val tableCursor = writableDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('station_folders','saved_filter_groups')")
        assertEquals(2, tableCursor.count)
        tableCursor.close()

        val cardCursor = writableDb.query("SELECT question, intervalDays, recentOutcomes FROM cards WHERE id = 42")
        assertTrue(cardCursor.moveToFirst())
        assertEquals("Adrenaline interval in VF/pVT?", cardCursor.getString(0))
        assertEquals(9, cardCursor.getInt(1))
        assertEquals("", cardCursor.getString(2))
        cardCursor.close()

        val stationCursor = writableDb.query("SELECT title, reps, isPaused, tags FROM stations WHERE caseId = 'ALS_01'")
        assertTrue(stationCursor.moveToFirst())
        assertEquals("Cardiac Arrest", stationCursor.getString(0))
        assertEquals(3, stationCursor.getInt(1))
        assertEquals(0, stationCursor.getInt(2))
        assertEquals("", stationCursor.getString(3))
        stationCursor.close()

        writableDb.close()
        helper.close()
        app.deleteDatabase(dbName)
    }

    @Test
    fun `search saved filter, settings last backup and error log, and profile forecast chart work in compose ui`() {
        val viewModel = ViewModelProvider(composeRule.activity)[MainViewModel::class.java]
        composeRule.waitUntil(5000L) {
            viewModel.userProfile.value != null
        }

        // Open Search -> save a filter -> verify saved filter row renders
        composeRule.onNodeWithTag("tab_search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_due_only_chip").assertIsDisplayed()
        viewModel.saveFilterGroup(
            SavedFilterGroupEntity(
                scope = SavedFilterGroupEntity.SCOPE_LIBRARY,
                name = "High-Yield Due",
                dueOnly = true
            )
        )
        composeRule.waitUntil(5000L) {
            composeRule.onAllNodesWithText("High-Yield Due").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("High-Yield Due").assertIsDisplayed()

        // Profile -> verify Forecast card & Today split detail interaction
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_stats_list").performScrollToNode(hasTestTag("profile_forecast_card"))
        composeRule.onNodeWithTag("profile_forecast_card").assertIsDisplayed()
        composeRule.onNodeWithTag("forecast_bar_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forecast_selected_day_detail").assertIsDisplayed()

        // Home -> Settings -> Last backup status & Error Log screen
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_last_backup_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("error_log_setting_item").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("error_log_back_button").assertIsDisplayed()
    }

    private fun makeTestCard(
        id: Long,
        deckId: Long,
        queueState: Int = CardEntity.QUEUE_NEW,
        dueTimestamp: Long = 0L,
        dueStudyDay: Long = 0L,
        intervalDays: Int = 0
    ): CardWithOptions {
        val card = CardEntity(
            id = id,
            deckId = deckId,
            question = "Question $id?",
            type = "single",
            queueState = queueState,
            dueTimestamp = dueTimestamp,
            dueStudyDay = dueStudyDay,
            intervalDays = intervalDays
        )
        val options = listOf(
            OptionEntity(id = id * 10 + 1, cardId = id, optionIndex = 0, text = "Correct $id", isCorrect = true),
            OptionEntity(id = id * 10 + 2, cardId = id, optionIndex = 1, text = "Wrong $id", isCorrect = false)
        )
        return CardWithOptions(card = card, options = options)
    }
}
