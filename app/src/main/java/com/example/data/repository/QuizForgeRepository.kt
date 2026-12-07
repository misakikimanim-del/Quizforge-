package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.DatabaseSeeder
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.CardTagCrossRef
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.DeckTagCrossRef
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.FolderTagCrossRef
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.SessionRecordEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationDraftEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.local.models.StationWithConcepts
import com.example.domain.backup.BackupBundle
import com.example.domain.backup.ImportBackupResult
import com.example.domain.csv.CsvImporter
import com.example.domain.csv.ImportResult
import com.example.domain.fsrs.AnkiRating
import com.example.domain.fsrs.AnkiScheduleResult
import com.example.domain.fsrs.FsrsEngine
import com.example.domain.gamification.GamificationEngine
import com.example.domain.station.ConceptMatchState
import com.example.domain.station.StationCsvImportReport
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationScorer
import com.example.domain.station.StationStatsCalculator
import com.example.domain.station.StationSupportMode
import com.example.notification.DailyNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

import com.example.data.local.ErrorLogStore
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.domain.csv.CardCsvMultiImportPreview
import com.example.domain.csv.CsvFileMatchKind
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.domain.station.StationCsvMultiPreview

class QuizForgeRepository(
    private val database: QuizForgeDatabase,
    private val context: Context? = null
) {

    private val deckDao = database.deckDao()
    private val folderDao = database.folderDao()
    private val cardDao = database.cardDao()
    private val optionDao = database.optionDao()
    private val tagDao = database.tagDao()
    private val userProfileDao = database.userProfileDao()
    private val dailyStatDao = database.dailyStatDao()
    private val trophyDao = database.trophyDao()
    private val sessionRecordDao = database.sessionRecordDao()
    private val stationDao = database.stationDao()
    private val stationFolderDao = database.stationFolderDao()
    private val savedFilterGroupDao = database.savedFilterGroupDao()

    private suspend inline fun <T> runSafeWrite(
        location: String,
        crossinline block: suspend () -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (t: Throwable) {
            ErrorLogStore.record(context, location, t)
            Result.failure(t)
        }
    }

    // -------------------------------------------------------------
    // User Profile & Gamification
    // -------------------------------------------------------------
    fun getUserProfileFlow(): Flow<UserProfileEntity?> = userProfileDao.getProfileFlow()

    suspend fun getOrCreateUserProfile(): UserProfileEntity = withContext(Dispatchers.IO) {
        val existing = userProfileDao.getProfile()
        if (existing != null) {
            val reconciled = GamificationEngine.reconcileProfileLevel(existing)
            if (reconciled != existing) {
                userProfileDao.updateProfile(reconciled)
            }
            reconciled
        } else {
            val initial = UserProfileEntity()
            userProfileDao.insertProfile(initial)
            initial
        }
    }

    suspend fun reconcileUserProfileLevel(): UserProfileEntity = withContext(Dispatchers.IO) {
        getOrCreateUserProfile()
    }

    fun getAllTrophiesFlow(): Flow<List<TrophyEntity>> = trophyDao.getAllTrophiesFlow()

    fun getAllSessionsFlow(): Flow<List<SessionRecordEntity>> = sessionRecordDao.getAllSessionsFlow()

    fun getDailyStatsFlow(): Flow<List<DailyStatEntity>> = dailyStatDao.getAllStatsFlow()

    fun getTodayStatFlow(): Flow<DailyStatEntity?> {
        val today = System.currentTimeMillis() / (24L * 60 * 60 * 1000)
        return dailyStatDao.getStatForDayFlow(today)
    }

    suspend fun recordSessionCompletion(
        sourceType: String,
        sourceName: String,
        questionsAttempted: Int,
        questionsCorrect: Int,
        questionsWrong: Int,
        xpGained: Int
    ) = withContext(Dispatchers.IO) {
        val record = SessionRecordEntity(
            sourceType = sourceType,
            sourceName = sourceName,
            questionsAttempted = questionsAttempted,
            questionsCorrect = questionsCorrect,
            questionsWrong = questionsWrong,
            xpGained = xpGained,
            startTimestamp = System.currentTimeMillis() - 60000,
            endTimestamp = System.currentTimeMillis()
        )
        sessionRecordDao.insertSession(record)
        context?.let { ctx ->
            DailyNotificationScheduler.cancelRemainingNotificationsForToday(ctx)
        }
    }

    /**
     * Atomically records question completion: awards XP, updates streaks, checks level up,
     * and evaluates trophies.
     */
    suspend fun recordQuestionOutcome(
        xpAwarded: Int,
        isFirstAttemptSuccess: Boolean,
        isCorrectedSecondAttempt: Boolean,
        isUltimatelyWrong: Boolean
    ): Pair<UserProfileEntity, List<TrophyEntity>> = withContext(Dispatchers.IO) {
        val currentProfile = getOrCreateUserProfile()
        val todayEpochDay = System.currentTimeMillis() / (24L * 60 * 60 * 1000)

        // 1. Update Daily Stat
        val todayStat = dailyStatDao.getStatForDay(todayEpochDay) ?: DailyStatEntity(dateEpochDay = todayEpochDay)
        val updatedQuestionsCompletedToday = todayStat.questionsCompleted + 1
        val updatedTodayStat = todayStat.copy(
            questionsCompleted = updatedQuestionsCompletedToday,
            xpEarned = todayStat.xpEarned + xpAwarded
        )
        dailyStatDao.insertOrUpdateStat(updatedTodayStat)

        // 2. Update Daily Streak
        val (newDailyStreak, newLongestDailyStreak) = GamificationEngine.updateDailyStreak(
            currentDailyStreak = currentProfile.dailyStreak,
            longestDailyStreak = currentProfile.longestDailyStreak,
            lastActiveEpochDay = currentProfile.lastActiveEpochDay,
            todayEpochDay = todayEpochDay
        )

        // 3. Update Correct Streak
        val newCorrectStreak: Int
        val newHighestCorrectStreak: Int
        if (isFirstAttemptSuccess) {
            newCorrectStreak = currentProfile.currentCorrectStreak + 1
            newHighestCorrectStreak = maxOf(currentProfile.highestCorrectStreak, newCorrectStreak)
        } else {
            // First failure broke the streak
            newCorrectStreak = 0
            newHighestCorrectStreak = currentProfile.highestCorrectStreak
        }

        // 4. Update Level & Total XP
        val newTotalXp = currentProfile.totalXp + xpAwarded
        val levelInfo = GamificationEngine.getLevelInfo(newTotalXp)

        val updatedProfile = currentProfile.copy(
            totalXp = newTotalXp,
            currentLevel = levelInfo.currentLevel,
            dailyStreak = newDailyStreak,
            longestDailyStreak = newLongestDailyStreak,
            currentCorrectStreak = newCorrectStreak,
            highestCorrectStreak = newHighestCorrectStreak,
            lastActiveEpochDay = todayEpochDay,
            totalQuestionsAnswered = currentProfile.totalQuestionsAnswered + 1,
            totalCorrectQuestions = currentProfile.totalCorrectQuestions + if (isFirstAttemptSuccess || isCorrectedSecondAttempt) 1 else 0,
            totalWrongQuestions = currentProfile.totalWrongQuestions + if (isUltimatelyWrong) 1 else 0
        )
        userProfileDao.updateProfile(updatedProfile)

        // 5. Evaluate Trophies
        val allTrophies = trophyDao.getAllTrophies()
        val (updatedTrophies, newlyUnlocked) = GamificationEngine.evaluateTrophies(
            trophies = allTrophies,
            profile = updatedProfile,
            questionsCompletedToday = updatedQuestionsCompletedToday
        )
        trophyDao.updateTrophies(updatedTrophies)

        Pair(updatedProfile, newlyUnlocked)
    }

    // -------------------------------------------------------------
    // FSRS Option-Level Updates
    // -------------------------------------------------------------
    suspend fun applyFsrsReview(cardWithOptions: CardWithOptions, selectedOptionIds: Set<Long>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updatedOptions = cardWithOptions.options.map { option ->
            val isSelected = selectedOptionIds.contains(option.id)
            val rating = FsrsEngine.evaluateOptionRating(isSelected = isSelected, isCorrect = option.isCorrect)
            FsrsEngine.updateOptionFsrs(option = option, rating = rating, reviewTimestamp = now)
        }
        optionDao.updateOptions(updatedOptions)
    }

    // -------------------------------------------------------------
    // Anki-Style Card Scheduling, Suspend & Leech Management
    // -------------------------------------------------------------
    suspend fun applyAnkiCardSchedule(
        result: AnkiScheduleResult,
        studyDay: Long,
        isFirstCommitForSlot: Boolean,
        previousCountedAsLapse: Boolean,
        passed: Boolean
    ) = withContext(Dispatchers.IO) {
        cardDao.updateCard(result.updatedCard)
        optionDao.updateOptions(result.updatedOptions)

        val currentStat = dailyStatDao.getStatForDay(studyDay) ?: DailyStatEntity(dateEpochDay = studyDay)
        val newDelta = if (isFirstCommitForSlot && result.countedAsNew) 1 else 0
        val reviewDelta = if (isFirstCommitForSlot && result.countedAsReview) 1 else 0
        val correctDelta = if (isFirstCommitForSlot && result.countedAsReview && passed) 1 else 0
        val lapseDelta = when {
            isFirstCommitForSlot -> if (result.countedAsLapse) 1 else 0
            !previousCountedAsLapse && result.countedAsLapse -> 1
            previousCountedAsLapse && !result.countedAsLapse -> -1
            else -> 0
        }

        if (newDelta != 0 || reviewDelta != 0 || correctDelta != 0 || lapseDelta != 0) {
            dailyStatDao.insertOrUpdateStat(
                currentStat.copy(
                    newCardsStudied = (currentStat.newCardsStudied + newDelta).coerceAtLeast(0),
                    reviewsCompleted = (currentStat.reviewsCompleted + reviewDelta).coerceAtLeast(0),
                    reviewedCorrect = (currentStat.reviewedCorrect + correctDelta).coerceAtLeast(0),
                    lapsesCount = (currentStat.lapsesCount + lapseDelta).coerceAtLeast(0)
                )
            )
        }
    }

    suspend fun setCardSuspended(cardId: Long, suspended: Boolean) = withContext(Dispatchers.IO) {
        cardDao.setCardSuspended(cardId, suspended, System.currentTimeMillis())
    }

    suspend fun setCardFlagged(cardId: Long, flagged: Boolean) = withContext(Dispatchers.IO) {
        cardDao.setCardFlagged(cardId, flagged, System.currentTimeMillis())
    }

    suspend fun clearCardLeech(cardId: Long) = withContext(Dispatchers.IO) {
        cardDao.clearLeechFlag(cardId, System.currentTimeMillis())
    }

    suspend fun resetDeckProgress(deckId: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            cardDao.resetCardsInDeck(deckId, now)
            optionDao.resetOptionsForDeck(deckId, now)
        }
    }

    // -------------------------------------------------------------
    // Decks
    // -------------------------------------------------------------
    fun getAllDecksFlow(): Flow<List<DeckEntity>> = deckDao.getAllDecksFlow()

    suspend fun getDeckById(deckId: Long): DeckEntity? = withContext(Dispatchers.IO) {
        deckDao.getDeckById(deckId)
    }

    suspend fun getDeckBySourceFilename(filename: String): DeckEntity? = withContext(Dispatchers.IO) {
        deckDao.getDeckBySourceFilename(filename)
    }

    suspend fun insertDeck(name: String, colorHex: String, sourceFilename: String = ""): Long = withContext(Dispatchers.IO) {
        deckDao.insertDeck(
            DeckEntity(
                name = name,
                colorHex = colorHex,
                sourceFilename = sourceFilename
            )
        )
    }

    suspend fun updateDeck(deck: DeckEntity) = withContext(Dispatchers.IO) {
        deckDao.updateDeck(deck.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteDeck(deckId: Long) = withContext(Dispatchers.IO) {
        deckDao.deleteDeckById(deckId)
    }

    /**
     * Merges a source deck into a target deck:
     * 1. Moves all cards from sourceDeck to targetDeck.
     * 2. Transfers all tags from sourceDeck to targetDeck.
     * 3. Transfers all folder memberships from sourceDeck to targetDeck.
     * 4. Updates targetDeck timestamp.
     * 5. Deletes the sourceDeck.
     */
    suspend fun mergeDecks(sourceDeckId: Long, targetDeckId: Long) = withContext(Dispatchers.IO) {
        if (sourceDeckId == targetDeckId) return@withContext
        val sourceDeck = deckDao.getDeckById(sourceDeckId) ?: return@withContext
        val targetDeck = deckDao.getDeckById(targetDeckId) ?: return@withContext

        // 1. Move cards
        cardDao.moveAllCardsToDeck(sourceDeckId = sourceDeckId, targetDeckId = targetDeckId, updatedAt = System.currentTimeMillis())

        // 2. Transfer deck tags
        val sourceTags = tagDao.getTagsForDeck(sourceDeckId)
        for (tag in sourceTags) {
            tagDao.addTagToDeck(DeckTagCrossRef(deckId = targetDeckId, tagId = tag.id))
        }

        // 3. Transfer folder associations
        val sourceFolders = folderDao.getFoldersForDeck(sourceDeckId)
        for (folder in sourceFolders) {
            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = folder.id, deckId = targetDeckId))
        }

        // 4. Update target deck timestamp
        deckDao.updateDeck(targetDeck.copy(updatedAt = System.currentTimeMillis()))

        // 5. Delete source deck
        deckDao.deleteDeckById(sourceDeckId)
    }

    suspend fun batchUpdateDeckColor(deckIds: List<Long>, colorHex: String) = withContext(Dispatchers.IO) {
        for (id in deckIds) {
            val deck = deckDao.getDeckById(id)
            if (deck != null) {
                deckDao.updateDeck(deck.copy(colorHex = colorHex, updatedAt = System.currentTimeMillis()))
            }
        }
    }

    suspend fun batchAddTagToDecks(deckIds: List<Long>, tagId: Long) = withContext(Dispatchers.IO) {
        for (deckId in deckIds) {
            tagDao.addTagToDeck(DeckTagCrossRef(deckId = deckId, tagId = tagId))
        }
    }

    // -------------------------------------------------------------
    // Folders (4-Level Hierarchy, Pause, Exam Date, Undo Support)
    // -------------------------------------------------------------
    fun getAllFoldersFlow(): Flow<List<FolderEntity>> = folderDao.getAllFoldersFlow()

    suspend fun getAllFolders(): List<FolderEntity> = withContext(Dispatchers.IO) {
        folderDao.getAllFolders()
    }

    suspend fun getAllDecks(): List<DeckEntity> = withContext(Dispatchers.IO) {
        deckDao.getAllDecks()
    }

    suspend fun getAllFolderDeckCrossRefs(): List<FolderDeckCrossRef> = withContext(Dispatchers.IO) {
        folderDao.getAllFolderDeckCrossRefs()
    }

    suspend fun getFolderById(id: Long): FolderEntity? = withContext(Dispatchers.IO) {
        folderDao.getFolderById(id)
    }

    suspend fun createFolder(
        name: String,
        colorHex: String,
        parentId: Long? = null,
        inheritParentColor: Boolean = true,
        examDateEpochDay: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        try {
            val all = folderDao.getAllFolders().map { it.toHierarchyFolder() }
            val byId = FolderHierarchyHelper.byId(all)
            if (!FolderHierarchyHelper.canCreateChildIn(parentId, byId)) {
                throw IllegalStateException("Maximum folder nesting depth of ${FolderHierarchyHelper.MAX_DEPTH} reached.")
            }
            val now = System.currentTimeMillis()
            folderDao.insertFolder(
                FolderEntity(
                    name = name.trim(),
                    colorHex = colorHex,
                    parentId = parentId?.takeIf { byId.containsKey(it) },
                    inheritParentColor = inheritParentColor,
                    examDateEpochDay = examDateEpochDay,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.createFolder", t)
            throw t
        }
    }

    suspend fun updateFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        try {
            folderDao.updateFolder(folder.copy(updatedAt = System.currentTimeMillis()))
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.updateFolder", t)
            throw t
        }
    }

    data class DeletedFolderUndoSnapshot(
        val folder: FolderEntity,
        val childOldParentIds: Map<Long, Long?>,
        val directDeckIds: List<Long>
    )

    suspend fun deleteFolderMoveChildrenToParent(folderId: Long): DeletedFolderUndoSnapshot? =
        withContext(Dispatchers.IO) {
            try {
                database.withTransaction {
                    val target = folderDao.getFolderById(folderId) ?: return@withTransaction null
                    val allFolders = folderDao.getAllFolders()
                    val directChildren = allFolders.filter { it.parentId == folderId }
                    val childOldParents = directChildren.associate { it.id to it.parentId }
                    val directDecks = folderDao.getDecksForFolder(folderId)
                    val directDeckIds = directDecks.map { it.id }

                    val now = System.currentTimeMillis()
                    directChildren.forEach { child ->
                        folderDao.updateFolder(child.copy(parentId = target.parentId, updatedAt = now))
                    }
                    directDecks.forEach { deck ->
                        folderDao.removeDeckFromFolder(folderId, deck.id)
                        if (target.parentId != null) {
                            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = target.parentId, deckId = deck.id))
                        }
                    }
                    folderDao.deleteFolder(target)
                    DeletedFolderUndoSnapshot(
                        folder = target,
                        childOldParentIds = childOldParents,
                        directDeckIds = directDeckIds
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(context, "QuizForgeRepository.deleteFolderMoveChildrenToParent", t)
                null
            }
        }

    suspend fun restoreDeletedFolder(snapshot: DeletedFolderUndoSnapshot) = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val restoredId = folderDao.insertFolder(snapshot.folder)
                val now = System.currentTimeMillis()
                snapshot.childOldParentIds.keys.forEach { childId ->
                    folderDao.getFolderById(childId)?.let { child ->
                        folderDao.updateFolder(child.copy(parentId = restoredId, updatedAt = now))
                    }
                }
                snapshot.directDeckIds.forEach { deckId ->
                    if (snapshot.folder.parentId != null) {
                        folderDao.removeDeckFromFolder(snapshot.folder.parentId, deckId)
                    }
                    folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = restoredId, deckId = deckId))
                }
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.restoreDeletedFolder", t)
        }
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        deleteFolderMoveChildrenToParent(folderId)
    }

    suspend fun moveFolderToParent(folderId: Long, newParentId: Long?): Pair<Long, Long?>? =
        withContext(Dispatchers.IO) {
            try {
                database.withTransaction {
                    val existing = folderDao.getFolderById(folderId) ?: return@withTransaction null
                    val byId = FolderHierarchyHelper.byId(folderDao.getAllFolders().map { it.toHierarchyFolder() })
                    if (!FolderHierarchyHelper.canMoveFolder(folderId, newParentId, byId)) {
                        throw IllegalArgumentException("Invalid folder move: creates cycle or exceeds max depth of 4.")
                    }
                    val oldParent = existing.parentId
                    folderDao.updateFolder(existing.copy(parentId = newParentId, updatedAt = System.currentTimeMillis()))
                    folderId to oldParent
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(context, "QuizForgeRepository.moveFolderToParent", t)
                null
            }
        }

    /**
     * Moves [deckIds] into [targetFolderId] (or Unfiled if null), returning previous folderIds per deck for Undo.
     */
    suspend fun moveDecksToFolderHierarchy(
        deckIds: List<Long>,
        targetFolderId: Long?
    ): Map<Long, List<Long>> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val crossRefs = folderDao.getAllFolderDeckCrossRefs()
                val oldMap = deckIds.associateWith { did ->
                    crossRefs.filter { it.deckId == did }.map { it.folderId }
                }
                for (deckId in deckIds) {
                    oldMap[deckId].orEmpty().forEach { oldFid ->
                        folderDao.removeDeckFromFolder(oldFid, deckId)
                    }
                    if (targetFolderId != null) {
                        folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = targetFolderId, deckId = deckId))
                    }
                }
                oldMap
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.moveDecksToFolderHierarchy", t)
            emptyMap()
        }
    }

    suspend fun restoreDeckFolderLinks(previousLinksByDeckId: Map<Long, List<Long>>) = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val allRefs = folderDao.getAllFolderDeckCrossRefs()
                for ((deckId, prevFolderIds) in previousLinksByDeckId) {
                    allRefs.filter { it.deckId == deckId }.forEach { ref ->
                        folderDao.removeDeckFromFolder(ref.folderId, deckId)
                    }
                    prevFolderIds.forEach { fid ->
                        folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = fid, deckId = deckId))
                    }
                }
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.restoreDeckFolderLinks", t)
        }
    }

    suspend fun setFolderPaused(
        folderId: Long,
        paused: Boolean,
        resumeOnEpochDay: Long? = null
    ) = runSafeWrite("QuizForgeRepository.setFolderPaused") {
        val existing = folderDao.getFolderById(folderId) ?: return@runSafeWrite
        folderDao.updateFolder(
            existing.copy(
                isPaused = paused,
                resumeOnEpochDay = if (paused) resumeOnEpochDay else null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setDeckPaused(
        deckId: Long,
        paused: Boolean,
        resumeOnEpochDay: Long? = null
    ) = runSafeWrite("QuizForgeRepository.setDeckPaused") {
        val existing = deckDao.getDeckById(deckId) ?: return@runSafeWrite
        deckDao.updateDeck(
            existing.copy(
                isPaused = paused,
                resumeOnEpochDay = if (paused) resumeOnEpochDay else null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setFolderExamDate(
        folderId: Long,
        examDateEpochDay: Long?
    ) = runSafeWrite("QuizForgeRepository.setFolderExamDate") {
        val existing = folderDao.getFolderById(folderId) ?: return@runSafeWrite
        folderDao.updateFolder(
            existing.copy(
                examDateEpochDay = examDateEpochDay,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun autoResumeExpiredPauses(todayEpochDay: Long) =
        runSafeWrite("QuizForgeRepository.autoResumeExpiredPauses") {
            val now = System.currentTimeMillis()
            database.withTransaction {
                folderDao.getAllFolders().forEach { f ->
                    val resumeDay = f.resumeOnEpochDay
                    if (f.isPaused && resumeDay != null && resumeDay <= todayEpochDay) {
                        folderDao.updateFolder(f.copy(isPaused = false, resumeOnEpochDay = null, updatedAt = now))
                    }
                }
                deckDao.getAllDecks().forEach { d ->
                    val resumeDay = d.resumeOnEpochDay
                    if (d.isPaused && resumeDay != null && resumeDay <= todayEpochDay) {
                        deckDao.updateDeck(d.copy(isPaused = false, resumeOnEpochDay = null, updatedAt = now))
                    }
                }
                stationFolderDao.getAllStationFolders().forEach { sf ->
                    val resumeDay = sf.resumeOnEpochDay
                    if (sf.isPaused && resumeDay != null && resumeDay <= todayEpochDay) {
                        stationFolderDao.updateStationFolder(sf.copy(isPaused = false, resumeOnEpochDay = null, updatedAt = now))
                    }
                }
                stationDao.getAllStations().forEach { s ->
                    val resumeDay = s.resumeOnEpochDay
                    if (s.isPaused && resumeDay != null && resumeDay <= todayEpochDay) {
                        stationDao.updateStation(s.copy(isPaused = false, resumeOnEpochDay = null, updatedAt = now))
                    }
                }
            }
        }

    suspend fun getCardsForFolderSubtree(
        folderId: Long,
        todayEpochDay: Long = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
    ): List<CardWithOptions> = withContext(Dispatchers.IO) {
        val folders = folderDao.getAllFolders()
        val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val children = FolderHierarchyHelper.childrenMap(hById)
        val subtreeIds = FolderHierarchyHelper.descendantsAndSelf(folderId, children)
        val crossRefs = folderDao.getAllFolderDeckCrossRefs()
        val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })
        val subtreeDeckIds = crossRefs.filter { it.folderId in subtreeIds }.map { it.deckId }.distinct()
        if (subtreeDeckIds.isEmpty()) return@withContext emptyList()
        val decksById = deckDao.getAllDecks().associateBy { it.id }
        val activeDeckIds = subtreeDeckIds.filter { did ->
            val deck = decksById[did] ?: return@filter false
            !FolderHierarchyHelper.isDeckEffectivelyPaused(
                deck = deck,
                linkedFolderIds = folderIdsByDeck[did].orEmpty(),
                foldersById = hById,
                todayEpochDay = todayEpochDay
            )
        }
        val targetDeckIds = activeDeckIds.ifEmpty { subtreeDeckIds }
        cardDao.getCardsWithOptionsForDecks(targetDeckIds)
    }

    /**
     * Merges a source folder into a target folder:
     * 1. Adds all decks in sourceFolder to targetFolder.
     * 2. Moves any direct child folders of sourceFolder into targetFolder if depth allows (else source parent).
     * 3. Adds all tags on sourceFolder to targetFolder.
     * 4. Updates targetFolder timestamp.
     * 5. Deletes the sourceFolder.
     */
    suspend fun mergeFolders(sourceFolderId: Long, targetFolderId: Long) = withContext(Dispatchers.IO) {
        if (sourceFolderId == targetFolderId) return@withContext
        val sourceFolder = folderDao.getFolderById(sourceFolderId) ?: return@withContext
        val targetFolder = folderDao.getFolderById(targetFolderId) ?: return@withContext

        // 1. Move decks
        val sourceDecks = folderDao.getDecksForFolder(sourceFolderId)
        for (deck in sourceDecks) {
            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = targetFolderId, deckId = deck.id))
        }

        // 2. Reparent direct child folders cleanly without cycles or >4 depth
        val allFolders = folderDao.getAllFolders()
        val hById = FolderHierarchyHelper.byId(allFolders.map { it.toHierarchyFolder() })
        allFolders.filter { it.parentId == sourceFolderId }.forEach { child ->
            val targetParent = if (FolderHierarchyHelper.canMoveFolder(child.id, targetFolderId, hById)) {
                targetFolderId
            } else {
                sourceFolder.parentId
            }
            folderDao.updateFolder(child.copy(parentId = targetParent, updatedAt = System.currentTimeMillis()))
        }

        // 3. Move tags
        val sourceTags = tagDao.getTagsForFolder(sourceFolderId)
        for (tag in sourceTags) {
            tagDao.addTagToFolder(FolderTagCrossRef(folderId = targetFolderId, tagId = tag.id))
        }

        // 4. Update target folder timestamp
        folderDao.updateFolder(targetFolder.copy(updatedAt = System.currentTimeMillis()))

        // 5. Delete source folder
        folderDao.deleteFolder(sourceFolder)
    }

    fun getDecksForFolderFlow(folderId: Long): Flow<List<DeckEntity>> = folderDao.getDecksForFolderFlow(folderId)

    suspend fun getDecksForFolder(folderId: Long): List<DeckEntity> = withContext(Dispatchers.IO) {
        folderDao.getDecksForFolder(folderId)
    }

    suspend fun addDeckToFolder(folderId: Long, deckId: Long) = withContext(Dispatchers.IO) {
        folderDao.addDeckToFolder(FolderDeckCrossRef(folderId, deckId))
    }

    suspend fun removeDeckFromFolder(folderId: Long, deckId: Long) = withContext(Dispatchers.IO) {
        folderDao.removeDeckFromFolder(folderId, deckId)
    }

    fun getAllFolderDeckCrossRefsFlow(): Flow<List<FolderDeckCrossRef>> = folderDao.getAllFolderDeckCrossRefsFlow()

    // -------------------------------------------------------------
    // Station Folders & Saved Filter Groups (Stages B5, B6, F6)
    // -------------------------------------------------------------
    fun getAllStationFoldersFlow(): Flow<List<StationFolderEntity>> =
        stationFolderDao.getAllStationFoldersFlow()

    suspend fun getAllStationFolders(): List<StationFolderEntity> = withContext(Dispatchers.IO) {
        stationFolderDao.getAllStationFolders()
    }

    suspend fun createStationFolder(
        name: String,
        colorHex: String = "#0EA5E9",
        parentId: Long? = null,
        inheritParentColor: Boolean = true,
        examDateEpochDay: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        try {
            val all = stationFolderDao.getAllStationFolders().map { it.toHierarchyFolder() }
            val byId = FolderHierarchyHelper.byId(all)
            if (!FolderHierarchyHelper.canCreateChildIn(parentId, byId)) {
                throw IllegalStateException("Maximum station folder depth of ${FolderHierarchyHelper.MAX_DEPTH} reached.")
            }
            val now = System.currentTimeMillis()
            stationFolderDao.insertStationFolder(
                StationFolderEntity(
                    name = name.trim(),
                    colorHex = colorHex,
                    parentId = parentId?.takeIf { byId.containsKey(it) },
                    inheritParentColor = inheritParentColor,
                    examDateEpochDay = examDateEpochDay,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.createStationFolder", t)
            throw t
        }
    }

    suspend fun updateStationFolder(folder: StationFolderEntity) =
        runSafeWrite("QuizForgeRepository.updateStationFolder") {
            stationFolderDao.updateStationFolder(folder.copy(updatedAt = System.currentTimeMillis()))
        }

    suspend fun moveStationFolderToParent(folderId: Long, newParentId: Long?): Pair<Long, Long?>? =
        withContext(Dispatchers.IO) {
            try {
                database.withTransaction {
                    val existing = stationFolderDao.getStationFolderById(folderId) ?: return@withTransaction null
                    val byId = FolderHierarchyHelper.byId(stationFolderDao.getAllStationFolders().map { it.toHierarchyFolder() })
                    if (!FolderHierarchyHelper.canMoveFolder(folderId, newParentId, byId)) {
                        throw IllegalArgumentException("Invalid station folder move: cycle or max depth exceeded.")
                    }
                    val oldParent = existing.parentId
                    stationFolderDao.updateStationFolder(
                        existing.copy(parentId = newParentId, updatedAt = System.currentTimeMillis())
                    )
                    folderId to oldParent
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(context, "QuizForgeRepository.moveStationFolderToParent", t)
                null
            }
        }

    data class DeletedStationFolderUndoSnapshot(
        val folder: StationFolderEntity,
        val childIds: List<Long>,
        val directStationCaseIds: List<String>
    )

    suspend fun deleteStationFolderMoveChildrenToParent(folderId: Long): DeletedStationFolderUndoSnapshot? =
        withContext(Dispatchers.IO) {
            try {
                database.withTransaction {
                    val target = stationFolderDao.getStationFolderById(folderId) ?: return@withTransaction null
                    val allFolders = stationFolderDao.getAllStationFolders()
                    val directChildren = allFolders.filter { it.parentId == folderId }
                    val directStations = stationDao.getAllStations().filter { it.folderId == folderId }
                    val now = System.currentTimeMillis()
                    directChildren.forEach { child ->
                        stationFolderDao.updateStationFolder(child.copy(parentId = target.parentId, updatedAt = now))
                    }
                    directStations.forEach { st ->
                        stationDao.updateStation(st.copy(folderId = target.parentId, updatedAt = now))
                    }
                    stationFolderDao.deleteStationFolder(target)
                    DeletedStationFolderUndoSnapshot(
                        folder = target,
                        childIds = directChildren.map { it.id },
                        directStationCaseIds = directStations.map { it.caseId }
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(context, "QuizForgeRepository.deleteStationFolderMoveChildrenToParent", t)
                null
            }
        }

    suspend fun restoreDeletedStationFolder(snapshot: DeletedStationFolderUndoSnapshot) =
        runSafeWrite("QuizForgeRepository.restoreDeletedStationFolder") {
            database.withTransaction {
                val restoredId = stationFolderDao.insertStationFolder(snapshot.folder)
                val now = System.currentTimeMillis()
                snapshot.childIds.forEach { cid ->
                    stationFolderDao.getStationFolderById(cid)?.let { child ->
                        stationFolderDao.updateStationFolder(child.copy(parentId = restoredId, updatedAt = now))
                    }
                }
                snapshot.directStationCaseIds.forEach { caseId ->
                    stationDao.getStationById(caseId)?.let { st ->
                        stationDao.updateStation(st.copy(folderId = restoredId, updatedAt = now))
                    }
                }
            }
        }

    suspend fun moveStationsToFolder(
        caseIds: List<String>,
        targetFolderId: Long?
    ): Map<String, Long?> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val oldMap = linkedMapOf<String, Long?>()
                for (caseId in caseIds) {
                    val existing = stationDao.getStationById(caseId) ?: continue
                    oldMap[caseId] = existing.folderId
                    stationDao.updateStation(existing.copy(folderId = targetFolderId, updatedAt = now))
                }
                oldMap
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.moveStationsToFolder", t)
            emptyMap()
        }
    }

    suspend fun restoreStationFolders(oldFolderByCaseId: Map<String, Long?>) =
        runSafeWrite("QuizForgeRepository.restoreStationFolders") {
            database.withTransaction {
                val now = System.currentTimeMillis()
                for ((caseId, prevFolderId) in oldFolderByCaseId) {
                    val existing = stationDao.getStationById(caseId) ?: continue
                    stationDao.updateStation(existing.copy(folderId = prevFolderId, updatedAt = now))
                }
            }
        }

    suspend fun setStationPaused(caseId: String, paused: Boolean, resumeOnEpochDay: Long? = null) =
        runSafeWrite("QuizForgeRepository.setStationPaused") {
            val existing = stationDao.getStationById(caseId) ?: return@runSafeWrite
            stationDao.updateStation(
                existing.copy(
                    isPaused = paused,
                    resumeOnEpochDay = if (paused) resumeOnEpochDay else null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun setStationFolderPaused(folderId: Long, paused: Boolean, resumeOnEpochDay: Long? = null) =
        runSafeWrite("QuizForgeRepository.setStationFolderPaused") {
            val existing = stationFolderDao.getStationFolderById(folderId) ?: return@runSafeWrite
            stationFolderDao.updateStationFolder(
                existing.copy(
                    isPaused = paused,
                    resumeOnEpochDay = if (paused) resumeOnEpochDay else null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    fun getSavedFilterGroupsFlow(scope: String): Flow<List<SavedFilterGroupEntity>> =
        savedFilterGroupDao.getFilterGroupsByScopeFlow(scope)

    suspend fun saveFilterGroup(group: SavedFilterGroupEntity): Long = withContext(Dispatchers.IO) {
        try {
            savedFilterGroupDao.insertFilterGroup(group)
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.saveFilterGroup", t)
            -1L
        }
    }

    suspend fun deleteSavedFilterGroup(id: Long) =
        runSafeWrite("QuizForgeRepository.deleteSavedFilterGroup") {
            savedFilterGroupDao.deleteFilterGroupById(id)
        }

    // -------------------------------------------------------------
    // Cards & Options
    // -------------------------------------------------------------
    fun getAllCardsWithOptionsFlow(): Flow<List<CardWithOptions>> = cardDao.getAllCardsWithOptionsFlow()

    fun getDeckCardCountsFlow(): Flow<Map<Long, Int>> =
        cardDao.getDeckCardCountsFlow().map { list ->
            list.associate { it.deckId to it.cardCount }
        }

    fun getCardsWithOptionsForDeckFlow(deckId: Long): Flow<List<CardWithOptions>> =
        cardDao.getCardsWithOptionsForDeckFlow(deckId)

    suspend fun getCardsWithOptionsForDeck(deckId: Long): List<CardWithOptions> = withContext(Dispatchers.IO) {
        cardDao.getCardsWithOptionsForDeck(deckId)
    }

    suspend fun getCardsWithOptionsForDecks(deckIds: List<Long>): List<CardWithOptions> = withContext(Dispatchers.IO) {
        cardDao.getCardsWithOptionsForDecks(deckIds)
    }

    suspend fun getAllCardsWithOptions(): List<CardWithOptions> = withContext(Dispatchers.IO) {
        cardDao.getAllCardsWithOptions()
    }

    suspend fun getCardWithOptions(cardId: Long): CardWithOptions? = withContext(Dispatchers.IO) {
        cardDao.getCardWithOptions(cardId)
    }

    suspend fun saveCardWithOptions(
        cardId: Long = 0,
        deckId: Long,
        question: String,
        type: String,
        options: List<Pair<String, Boolean>>, // (Text, IsCorrect)
        tagIds: List<Long> = emptyList(),
        explanation: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val sanitizedExplanation = explanation?.trim()?.takeIf { it.isNotBlank() }
        val cardEntity = if (cardId > 0) {
            val existing = cardDao.getCardWithOptions(cardId)?.card
            (existing ?: CardEntity(deckId = deckId, question = question, type = type, explanation = sanitizedExplanation))
                .copy(
                    question = question,
                    type = type,
                    explanation = sanitizedExplanation,
                    updatedAt = System.currentTimeMillis()
                )
        } else {
            CardEntity(
                deckId = deckId,
                question = question,
                type = type,
                explanation = sanitizedExplanation
            )
        }

        val targetCardId = if (cardId > 0) {
            cardDao.updateCard(cardEntity)
            cardId
        } else {
            cardDao.insertCard(cardEntity)
        }

        // Delete existing options if updating
        if (cardId > 0) {
            optionDao.deleteOptionsForCard(cardId)
        }

        // Insert new options
        val optionEntities = options.mapIndexed { index, pair ->
            OptionEntity(
                cardId = targetCardId,
                optionIndex = index,
                text = pair.first,
                isCorrect = pair.second,
                stability = 0.0,
                difficulty = 0.0,
                dueDate = System.currentTimeMillis()
            )
        }
        optionDao.insertOptions(optionEntities)

        // Assign tags
        for (tagId in tagIds) {
            tagDao.addTagToCard(CardTagCrossRef(targetCardId, tagId))
        }

        targetCardId
    }

    suspend fun deleteCard(cardId: Long) = withContext(Dispatchers.IO) {
        cardDao.deleteCardById(cardId)
    }

    suspend fun moveCardToDeck(cardId: Long, targetDeckId: Long) = withContext(Dispatchers.IO) {
        cardDao.moveCardToDeck(cardId, targetDeckId, System.currentTimeMillis())
        deckDao.getDeckById(targetDeckId)?.let { targetDeck ->
            deckDao.updateDeck(targetDeck.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun moveCardsToDeck(cardIds: List<Long>, targetDeckId: Long) = withContext(Dispatchers.IO) {
        if (cardIds.isEmpty()) return@withContext
        cardDao.moveCardsToDeck(cardIds, targetDeckId, System.currentTimeMillis())
        deckDao.getDeckById(targetDeckId)?.let { targetDeck ->
            deckDao.updateDeck(targetDeck.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    // -------------------------------------------------------------
    // CSV Import Pipeline
    // -------------------------------------------------------------
    suspend fun importCsv(
        csvContent: String,
        filename: String,
        targetDeckId: Long? = null,
        targetColorHex: String = "#8B3DFF"
    ): ImportResult = withContext(Dispatchers.IO) {
        val result = CsvImporter.parseCsvContent(csvContent, filename)

        if (result.parsedCards.isNotEmpty()) {
            val deckId = if (targetDeckId != null && targetDeckId > 0) {
                targetDeckId
            } else {
                deckDao.insertDeck(
                    DeckEntity(
                        name = result.deckName,
                        colorHex = targetColorHex,
                        sourceFilename = filename
                    )
                )
            }

            for (parsedCard in result.parsedCards) {
                val cardId = cardDao.insertCard(
                    CardEntity(
                        deckId = deckId,
                        question = parsedCard.question,
                        type = parsedCard.type,
                        explanation = parsedCard.explanation
                    )
                )
                val options = parsedCard.options.mapIndexed { index, optText ->
                    OptionEntity(
                        cardId = cardId,
                        optionIndex = index,
                        text = optText,
                        isCorrect = parsedCard.correctIndices.contains(index),
                        stability = 0.0,
                        difficulty = 0.0,
                        dueDate = System.currentTimeMillis() // Due immediately for initial study
                    )
                }
                optionDao.insertOptions(options)
            }
        }

        result
    }

    /**
     * Stage B3a/B3b/B3c: Commits validated multi-CSV preview into [preview.destinationFolderId]
     * (and nested sub-folders from optional `folder` column up to depth 4).
     * Re-importing an existing deck (by sourceFilename or same name in folder) updates it in-place
     * without moving folders or erasing existing card schedules.
     */
    suspend fun commitCardCsvPreview(
        preview: CardCsvMultiImportPreview,
        defaultColorHex: String = "#8B3DFF"
    ): List<ImportResult> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val existingFolders = folderDao.getAllFolders().toMutableList()
                val existingById = FolderHierarchyHelper.byId(existingFolders.map { it.toHierarchyFolder() }).toMutableMap()
                val now = System.currentTimeMillis()

                suspend fun resolveFolderChain(baseFolderId: Long?, folderPath: String?): Long? {
                    if (folderPath.isNullOrBlank()) return baseFolderId
                    val baseDepth = if (baseFolderId != null && existingById.containsKey(baseFolderId)) {
                        FolderHierarchyHelper.depthOf(baseFolderId, existingById)
                    } else {
                        0
                    }
                    val budget = (FolderHierarchyHelper.MAX_DEPTH - baseDepth).coerceAtLeast(0)
                    val segments = FolderHierarchyHelper.parseFolderPathSegments(folderPath, budget)
                    var cursorParentId = baseFolderId
                    for (seg in segments) {
                        val existing = existingFolders.firstOrNull { f ->
                            FolderHierarchyHelper.sanitizedParentId(f.id, f.parentId, existingById) == cursorParentId &&
                                f.name.trim().equals(seg, ignoreCase = true)
                        }
                        cursorParentId = if (existing != null) {
                            existing.id
                        } else {
                            val parentColor = cursorParentId?.let { existingById[it]?.colorHex } ?: "#9C27B0"
                            val created = FolderEntity(
                                name = seg,
                                colorHex = parentColor,
                                parentId = cursorParentId,
                                inheritParentColor = true,
                                createdAt = now,
                                updatedAt = now
                            )
                            val newId = folderDao.insertFolder(created)
                            val saved = created.copy(id = newId)
                            existingFolders.add(saved)
                            existingById[newId] = saved.toHierarchyFolder()
                            newId
                        }
                    }
                    return cursorParentId
                }

                val results = mutableListOf<ImportResult>()
                for (filePreview in preview.files) {
                    val parsed = filePreview.parseResult
                    if (filePreview.matchKind == CsvFileMatchKind.FAILED || parsed == null || parsed.parsedCards.isEmpty()) {
                        if (parsed != null) results.add(parsed)
                        continue
                    }

                    val rawFolderPath = parsed.detectedFolderPaths.firstOrNull()
                    if (filePreview.matchKind == CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE && filePreview.matchedDeckId != null) {
                        val targetDeckId = filePreview.matchedDeckId
                        val existingCards = cardDao.getCardsWithOptionsForDeck(targetDeckId)
                        val existingQuestionSet = existingCards.associateBy { it.card.question.trim().lowercase() }
                        var addedCount = 0
                        for (parsedCard in parsed.parsedCards) {
                            val key = parsedCard.question.trim().lowercase()
                            val existingCard = existingQuestionSet[key]
                            if (existingCard != null) {
                                // Only enrich missing explanation; preserve all scheduling/options intact
                                if (existingCard.card.explanation.isNullOrBlank() && !parsedCard.explanation.isNullOrBlank()) {
                                    cardDao.updateCard(
                                        existingCard.card.copy(
                                            explanation = parsedCard.explanation,
                                            updatedAt = now
                                        )
                                    )
                                }
                                continue
                            }
                            val cardId = cardDao.insertCard(
                                CardEntity(
                                    deckId = targetDeckId,
                                    question = parsedCard.question,
                                    type = parsedCard.type,
                                    explanation = parsedCard.explanation,
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                            val options = parsedCard.options.mapIndexed { index, optText ->
                                OptionEntity(
                                    cardId = cardId,
                                    optionIndex = index,
                                    text = optText,
                                    isCorrect = parsedCard.correctIndices.contains(index),
                                    dueDate = now
                                )
                            }
                            optionDao.insertOptions(options)
                            addedCount++
                        }
                        deckDao.getDeckById(targetDeckId)?.let { d ->
                            deckDao.updateDeck(
                                d.copy(
                                    sourceFilename = d.sourceFilename.ifBlank { parsed.sourceFilename },
                                    updatedAt = now
                                )
                            )
                        }
                        results.add(parsed.copy(importedCardsCount = addedCount))
                    } else {
                        val targetFolderId = resolveFolderChain(preview.destinationFolderId, rawFolderPath)
                        val folderColor = targetFolderId?.let { fid ->
                            existingById[fid]?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, existingById) }
                        } ?: defaultColorHex

                        val newDeckId = deckDao.insertDeck(
                            DeckEntity(
                                name = parsed.deckName,
                                colorHex = folderColor,
                                sourceFilename = parsed.sourceFilename,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                        if (targetFolderId != null) {
                            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = targetFolderId, deckId = newDeckId))
                        }
                        for (parsedCard in parsed.parsedCards) {
                            val cardId = cardDao.insertCard(
                                CardEntity(
                                    deckId = newDeckId,
                                    question = parsedCard.question,
                                    type = parsedCard.type,
                                    explanation = parsedCard.explanation,
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                            val options = parsedCard.options.mapIndexed { index, optText ->
                                OptionEntity(
                                    cardId = cardId,
                                    optionIndex = index,
                                    text = optText,
                                    isCorrect = parsedCard.correctIndices.contains(index),
                                    dueDate = now
                                )
                            }
                            optionDao.insertOptions(options)
                        }
                        results.add(parsed)
                    }
                }
                results
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.commitCardCsvPreview", t)
            emptyList()
        }
    }

    // -------------------------------------------------------------
    // Tags & Search with Inheritance
    // -------------------------------------------------------------
    fun getAllTagsFlow(): Flow<List<TagEntity>> = tagDao.getAllTagsFlow()

    suspend fun getAllTags(): List<TagEntity> = withContext(Dispatchers.IO) {
        tagDao.getAllTags()
    }

    suspend fun getOrCreateTag(name: String): TagEntity = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        val existing = tagDao.getTagByName(trimmed)
        if (existing != null) {
            existing
        } else {
            val id = tagDao.insertTag(TagEntity(name = trimmed))
            TagEntity(id = id, name = trimmed)
        }
    }

    suspend fun getTagsForDeck(deckId: Long): List<TagEntity> = withContext(Dispatchers.IO) {
        tagDao.getTagsForDeck(deckId)
    }

    fun getTagsForDeckFlow(deckId: Long): Flow<List<TagEntity>> = tagDao.getTagsForDeckFlow(deckId)

    suspend fun addTagToDeck(deckId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.addTagToDeck(DeckTagCrossRef(deckId, tagId))
    }

    suspend fun removeTagFromDeck(deckId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.removeTagFromDeck(deckId, tagId)
    }

    suspend fun getTagsForFolder(folderId: Long): List<TagEntity> = withContext(Dispatchers.IO) {
        tagDao.getTagsForFolder(folderId)
    }

    fun getTagsForFolderFlow(folderId: Long): Flow<List<TagEntity>> = tagDao.getTagsForFolderFlow(folderId)

    suspend fun addTagToFolder(folderId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.addTagToFolder(FolderTagCrossRef(folderId, tagId))
    }

    suspend fun removeTagFromFolder(folderId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.removeTagFromFolder(folderId, tagId)
    }

    suspend fun getDirectTagsForCard(cardId: Long): List<TagEntity> = withContext(Dispatchers.IO) {
        tagDao.getDirectTagsForCard(cardId)
    }

    suspend fun addTagToCard(cardId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.addTagToCard(CardTagCrossRef(cardId, tagId))
    }

    suspend fun removeTagFromCard(cardId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        tagDao.removeTagFromCard(cardId, tagId)
    }

    /**
     * Resolves all tags for a card, including inherited tags from its deck and parent folders!
     */
    suspend fun getEffectiveTagsForCard(cardId: Long, deckId: Long): Set<Long> = withContext(Dispatchers.IO) {
        val directCardTagIds = tagDao.getTagIdsForCard(cardId).toSet()
        val deckTagIds = tagDao.getTagIdsForDeck(deckId).toSet()
        val parentFolders = folderDao.getFoldersForDeck(deckId)
        val folderTagIds = parentFolders.flatMap { tagDao.getTagIdsForFolder(it.id) }.toSet()
        directCardTagIds + deckTagIds + folderTagIds
    }

    /**
     * Performs tag and keyword search supporting AND / OR modes.
     * Output order:
     * 1. Relevant Folders
     * 2. Relevant Decks
     * 3. Relevant Cards
     */
    suspend fun searchEntities(
        query: String,
        selectedTagIds: Set<Long>,
        isAndMode: Boolean
    ): SearchResults = withContext(Dispatchers.IO) {
        val lowerQuery = query.trim().lowercase()

        val allFolders = folderDao.getAllFolders()
        val rawDecks = deckDao.getAllDecks()

        // Filter Folders
        val matchingFolders = allFolders.filter { folder ->
            val matchesQuery = lowerQuery.isEmpty() || folder.name.lowercase().contains(lowerQuery)
            val folderTagIds = tagDao.getTagIdsForFolder(folder.id).toSet()
            val matchesTags = if (selectedTagIds.isEmpty()) {
                true
            } else if (isAndMode) {
                folderTagIds.containsAll(selectedTagIds)
            } else {
                folderTagIds.any { selectedTagIds.contains(it) }
            }
            matchesQuery && matchesTags
        }

        // Filter Decks (with tag inheritance from folder)
        val matchingDecks = rawDecks.filter { deck ->
            val matchesQuery = lowerQuery.isEmpty() || deck.name.lowercase().contains(lowerQuery)
            val deckTagIds = tagDao.getTagIdsForDeck(deck.id).toSet()
            val parentFolders = folderDao.getFoldersForDeck(deck.id)
            val inheritedTagIds = deckTagIds + parentFolders.flatMap { tagDao.getTagIdsForFolder(it.id) }

            val matchesTags = if (selectedTagIds.isEmpty()) {
                true
            } else if (isAndMode) {
                inheritedTagIds.containsAll(selectedTagIds)
            } else {
                inheritedTagIds.any { selectedTagIds.contains(it) }
            }
            matchesQuery && matchesTags
        }

        // Filter Cards (with tag inheritance from deck and folder)
        val allCards = cardDao.getAllCardsWithOptions()
        val matchingCards = allCards.filter { cardWithOptions ->
            val card = cardWithOptions.card
            val matchesQuery = lowerQuery.isEmpty() ||
                    card.question.lowercase().contains(lowerQuery) ||
                    cardWithOptions.options.any { it.text.lowercase().contains(lowerQuery) }

            val effectiveTags = getEffectiveTagsForCard(card.id, card.deckId)
            val matchesTags = if (selectedTagIds.isEmpty()) {
                true
            } else if (isAndMode) {
                effectiveTags.containsAll(selectedTagIds)
            } else {
                effectiveTags.any { selectedTagIds.contains(it) }
            }
            matchesQuery && matchesTags
        }

        SearchResults(
            folders = matchingFolders,
            decks = matchingDecks,
            cards = matchingCards
        )
    }

    data class SearchResults(
        val folders: List<FolderEntity>,
        val decks: List<DeckEntity>,
        val cards: List<CardWithOptions>
    )

    // -------------------------------------------------------------
    // Full Library, Progress & Single-Deck Transfer Backup
    // -------------------------------------------------------------
    suspend fun exportFullBackup(settingsSnapshot: AppSettingsSnapshot? = null): BackupBundle =
        withContext(Dispatchers.IO) {
            val decks = deckDao.getAllDecks()
            val folders = folderDao.getAllFolders()
            val folderDecks = folderDao.getAllFolderDeckCrossRefs()
            val cardsWithOptions = cardDao.getAllCardsWithOptions()
            val cards = cardsWithOptions.map { it.card }
            val options = cardsWithOptions.flatMap { it.options }
            val tags = tagDao.getAllTags()
            val cardTags = tagDao.getAllCardTagCrossRefs()
            val deckTags = tagDao.getAllDeckTagCrossRefs()
            val folderTags = tagDao.getAllFolderTagCrossRefs()
            val profile = getOrCreateUserProfile()
            val stats = dailyStatDao.getAllStats()
            val trophies = trophyDao.getAllTrophies()
            val sessions = sessionRecordDao.getAllSessions()

            val stations = stationDao.getAllStations()
            val stationConcepts = stationDao.getAllConcepts()
            val stationAttempts = stationDao.getAllAttempts()
            val stationFolders = stationFolderDao.getAllStationFolders()
            val savedFilterGroups = savedFilterGroupDao.getAllFilterGroups()

            BackupBundle(
                schemaVersion = 3,
                scope = BackupBundle.SCOPE_FULL,
                exportedAt = System.currentTimeMillis(),
                appVersion = "1.5",
                decks = decks,
                folders = folders,
                folderDeckCrossRefs = folderDecks,
                cards = cards,
                options = options,
                tags = tags,
                cardTagCrossRefs = cardTags,
                deckTagCrossRefs = deckTags,
                folderTagCrossRefs = folderTags,
                userProfile = profile,
                dailyStats = stats,
                trophies = trophies,
                sessionRecords = sessions,
                stations = stations,
                stationConcepts = stationConcepts,
                stationAttempts = stationAttempts,
                stationFolders = stationFolders,
                savedFilterGroups = savedFilterGroups,
                settings = settingsSnapshot
            )
        }

    suspend fun exportSingleDeckBackup(deckId: Long): BackupBundle? =
        withContext(Dispatchers.IO) {
            val deck = deckDao.getDeckById(deckId) ?: return@withContext null
            val cardsWithOptions = cardDao.getCardsWithOptionsForDeck(deckId)
            val cards = cardsWithOptions.map { it.card }
            val options = cardsWithOptions.flatMap { it.options }
            val cardIds = cards.map { it.id }.toSet()
            val deckTags = tagDao.getAllDeckTagCrossRefs().filter { it.deckId == deckId }
            val cardTags = tagDao.getAllCardTagCrossRefs().filter { it.cardId in cardIds }
            val usedTagIds = (deckTags.map { it.tagId } + cardTags.map { it.tagId }).toSet()
            val tags = tagDao.getAllTags().filter { it.id in usedTagIds }

            BackupBundle(
                schemaVersion = 1,
                scope = BackupBundle.SCOPE_SINGLE_DECK,
                exportedAt = System.currentTimeMillis(),
                appVersion = "1.1",
                decks = listOf(deck),
                cards = cards,
                options = options,
                tags = tags,
                cardTagCrossRefs = cardTags,
                deckTagCrossRefs = deckTags
            )
        }

    suspend fun importBackup(
        bundle: BackupBundle,
        replaceAll: Boolean,
        applySettings: (AppSettingsSnapshot) -> Unit = {}
    ): ImportBackupResult = withContext(Dispatchers.IO) {
        val useReplace = replaceAll && bundle.scope == BackupBundle.SCOPE_FULL

        val result = database.withTransaction {
            if (useReplace) {
                importReplaceAllTx(bundle)
            } else {
                importMergeTx(bundle)
            }
        }

        if (useReplace && bundle.settings != null) {
            applySettings(bundle.settings)
        }
        result
    }

    private suspend fun importReplaceAllTx(bundle: BackupBundle): ImportBackupResult {
        savedFilterGroupDao.deleteAllFilterGroups()
        stationFolderDao.deleteAllStationFolders()
        cardDao.deleteAllCards()
        folderDao.deleteAllFolderDeckCrossRefs()
        deckDao.deleteAllDecks()
        folderDao.deleteAllFolders()
        tagDao.deleteAllTags()
        sessionRecordDao.deleteAllSessions()
        dailyStatDao.deleteAllStats()
        trophyDao.deleteAllTrophies()

        val tagIdMap = mutableMapOf<Long, Long>()
        for (tag in bundle.tags) {
            val cleanName = tag.name.trim()
            if (cleanName.isBlank()) continue
            val existing = tagDao.getTagByName(cleanName)
            val newId = existing?.id ?: tagDao.insertTag(TagEntity(name = cleanName))
            tagIdMap[tag.id] = newId
        }

        val folderIdMap = mutableMapOf<Long, Long>()
        for (folder in bundle.folders) {
            val newId = folderDao.insertFolder(folder.copy(id = 0, parentId = null))
            folderIdMap[folder.id] = newId
        }
        // Remap parentId in a second pass after all folders exist
        for (folder in bundle.folders) {
            val oldParent = folder.parentId ?: continue
            val mappedSelf = folderIdMap[folder.id] ?: continue
            val mappedParent = folderIdMap[oldParent] ?: continue
            folderDao.getFolderById(mappedSelf)?.let { inserted ->
                folderDao.updateFolder(inserted.copy(parentId = mappedParent))
            }
        }

        val deckIdMap = mutableMapOf<Long, Long>()
        for (deck in bundle.decks) {
            val newId = deckDao.insertDeck(deck.copy(id = 0))
            deckIdMap[deck.id] = newId
        }

        for (ref in bundle.folderDeckCrossRefs) {
            val newFolderId = folderIdMap[ref.folderId] ?: continue
            val newDeckId = deckIdMap[ref.deckId] ?: continue
            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = newFolderId, deckId = newDeckId))
        }

        val optionsByOldCardId = bundle.options.groupBy { it.cardId }
        val cardIdMap = mutableMapOf<Long, Long>()
        var importedCardsCount = 0
        for (card in bundle.cards) {
            val newDeckId = deckIdMap[card.deckId] ?: continue
            val newCardId = cardDao.insertCard(card.copy(id = 0, deckId = newDeckId))
            cardIdMap[card.id] = newCardId
            importedCardsCount++

            val cardOptions = optionsByOldCardId[card.id].orEmpty().map { opt ->
                opt.copy(id = 0, cardId = newCardId)
            }
            if (cardOptions.isNotEmpty()) {
                optionDao.insertOptions(cardOptions)
            }
        }

        for (ref in bundle.cardTagCrossRefs) {
            val newCardId = cardIdMap[ref.cardId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToCard(CardTagCrossRef(cardId = newCardId, tagId = newTagId))
        }
        for (ref in bundle.deckTagCrossRefs) {
            val newDeckId = deckIdMap[ref.deckId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToDeck(DeckTagCrossRef(deckId = newDeckId, tagId = newTagId))
        }
        for (ref in bundle.folderTagCrossRefs) {
            val newFolderId = folderIdMap[ref.folderId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToFolder(FolderTagCrossRef(folderId = newFolderId, tagId = newTagId))
        }

        for (stat in bundle.dailyStats) {
            dailyStatDao.insertOrUpdateStat(stat)
        }

        for (session in bundle.sessionRecords) {
            sessionRecordDao.insertSession(session.copy(id = 0))
        }

        val restoredProfile = bundle.userProfile?.let { incoming ->
            val reconciled = GamificationEngine.reconcileProfileLevel(incoming.copy(id = 1))
            userProfileDao.insertProfile(reconciled)
            reconciled
        } ?: getOrCreateUserProfile()

        val defaultsById = DatabaseSeeder.defaultTrophies().associateBy { it.id }
        val incomingById = bundle.trophies.associateBy { it.id }
        val mergedTrophies = (defaultsById.keys + incomingById.keys).mapNotNull { id ->
            val base = defaultsById[id]
            val imp = incomingById[id]
            when {
                base != null && imp != null -> base.copy(
                    currentValue = maxOf(base.currentValue, imp.currentValue),
                    isUnlocked = imp.isUnlocked,
                    unlockedAt = imp.unlockedAt
                )
                imp != null -> imp
                else -> base
            }
        }
        trophyDao.upsertTrophies(mergedTrophies)

        val stationFolderIdMap = mutableMapOf<Long, Long>()
        for (sf in bundle.stationFolders) {
            val newId = stationFolderDao.insertStationFolder(sf.copy(id = 0, parentId = null))
            stationFolderIdMap[sf.id] = newId
        }
        for (sf in bundle.stationFolders) {
            val oldParent = sf.parentId ?: continue
            val mappedSelf = stationFolderIdMap[sf.id] ?: continue
            val mappedParent = stationFolderIdMap[oldParent] ?: continue
            stationFolderDao.getStationFolderById(mappedSelf)?.let { inserted ->
                stationFolderDao.updateStationFolder(inserted.copy(parentId = mappedParent))
            }
        }

        stationDao.deleteAllDrafts()
        stationDao.deleteAllAttempts()
        stationDao.deleteAllStations()
        for (station in bundle.stations) {
            val mappedFolder = station.folderId?.let { stationFolderIdMap[it] }
            stationDao.insertStationIgnore(station.copy(folderId = mappedFolder))
        }
        val conceptsByStation = bundle.stationConcepts.groupBy { it.caseId }
        for ((caseId, list) in conceptsByStation) {
            if (bundle.stations.any { it.caseId == caseId }) {
                stationDao.insertConcepts(list.map { it.copy(id = 0) })
            }
        }
        for (attempt in bundle.stationAttempts) {
            if (bundle.stations.any { it.caseId == attempt.caseId }) {
                stationDao.insertAttempt(attempt.copy(id = 0))
            }
        }
        for (fg in bundle.savedFilterGroups) {
            val mappedFolder = fg.folderId?.let { fid ->
                if (fg.scope == SavedFilterGroupEntity.SCOPE_STATIONS) stationFolderIdMap[fid] else folderIdMap[fid]
            }
            savedFilterGroupDao.insertFilterGroup(fg.copy(id = 0, folderId = mappedFolder))
        }

        return ImportBackupResult(
            decksImported = bundle.decks.size,
            cardsImported = importedCardsCount,
            mergedWithExisting = false,
            restoredLevel = restoredProfile.currentLevel,
            restoredXp = restoredProfile.totalXp,
            stationsImported = bundle.stations.size
        )
    }

    private suspend fun importMergeTx(bundle: BackupBundle): ImportBackupResult {
        val existingTags = tagDao.getAllTags().associateBy { it.name.trim().lowercase() }.toMutableMap()
        val tagIdMap = mutableMapOf<Long, Long>()
        for (tag in bundle.tags) {
            val clean = tag.name.trim()
            if (clean.isBlank()) continue
            val key = clean.lowercase()
            val resolvedId = existingTags[key]?.id ?: run {
                val id = tagDao.insertTag(TagEntity(name = clean))
                existingTags[key] = TagEntity(id = id, name = clean)
                id
            }
            tagIdMap[tag.id] = resolvedId
        }

        val existingFolders = folderDao.getAllFolders().associateBy { it.name.trim().lowercase() }.toMutableMap()
        val folderIdMap = mutableMapOf<Long, Long>()
        for (folder in bundle.folders) {
            val key = folder.name.trim().lowercase()
            val resolvedId = existingFolders[key]?.id ?: run {
                val id = folderDao.insertFolder(folder.copy(id = 0, parentId = null))
                existingFolders[key] = folder.copy(id = id, parentId = null)
                id
            }
            folderIdMap[folder.id] = resolvedId
        }
        for (folder in bundle.folders) {
            val oldParent = folder.parentId ?: continue
            val mappedSelf = folderIdMap[folder.id] ?: continue
            val mappedParent = folderIdMap[oldParent] ?: continue
            if (mappedSelf == mappedParent) continue
            folderDao.getFolderById(mappedSelf)?.let { inserted ->
                if (inserted.parentId == null) {
                    folderDao.updateFolder(inserted.copy(parentId = mappedParent))
                }
            }
        }

        val existingDecks = deckDao.getAllDecks().associateBy { it.name.trim().lowercase() }.toMutableMap()
        val deckIdMap = mutableMapOf<Long, Long>()
        val existingCardsByDeck = cardDao.getAllCardsWithOptions().groupBy { it.card.deckId }

        for (deck in bundle.decks) {
            val key = deck.name.trim().lowercase()
            val existing = existingDecks[key]
            val resolvedDeckId = if (existing != null) {
                existing.id
            } else {
                val id = deckDao.insertDeck(deck.copy(id = 0))
                existingDecks[key] = deck.copy(id = id)
                id
            }
            deckIdMap[deck.id] = resolvedDeckId
        }

        for (ref in bundle.folderDeckCrossRefs) {
            val newFolderId = folderIdMap[ref.folderId] ?: continue
            val newDeckId = deckIdMap[ref.deckId] ?: continue
            folderDao.addDeckToFolder(FolderDeckCrossRef(folderId = newFolderId, deckId = newDeckId))
        }

        val optionsByOldCardId = bundle.options.groupBy { it.cardId }
        val cardIdMap = mutableMapOf<Long, Long>()
        var cardsImportedCount = 0

        for (card in bundle.cards) {
            val targetDeckId = deckIdMap[card.deckId] ?: continue
            val existingDeckCards = existingCardsByDeck[targetDeckId].orEmpty()
            val matchingExisting = existingDeckCards.firstOrNull {
                it.card.question.trim().equals(card.question.trim(), ignoreCase = true)
            }
            val incomingOptions = optionsByOldCardId[card.id].orEmpty()

            if (matchingExisting != null) {
                cardIdMap[card.id] = matchingExisting.card.id
                val existingReps = matchingExisting.options.sumOf { it.reps }
                val incomingReps = incomingOptions.sumOf { it.reps }
                val incomingProgressSuperior = incomingReps > existingReps ||
                    (incomingReps == existingReps && card.updatedAt > matchingExisting.card.updatedAt)

                if (incomingProgressSuperior && incomingOptions.isNotEmpty()) {
                    cardDao.updateCard(
                        card.copy(
                            id = matchingExisting.card.id,
                            deckId = targetDeckId
                        )
                    )
                    optionDao.deleteOptionsForCard(matchingExisting.card.id)
                    optionDao.insertOptions(
                        incomingOptions.map { it.copy(id = 0, cardId = matchingExisting.card.id) }
                    )
                    cardsImportedCount++
                }
            } else {
                val newCardId = cardDao.insertCard(card.copy(id = 0, deckId = targetDeckId))
                cardIdMap[card.id] = newCardId
                cardsImportedCount++
                if (incomingOptions.isNotEmpty()) {
                    optionDao.insertOptions(
                        incomingOptions.map { it.copy(id = 0, cardId = newCardId) }
                    )
                }
            }
        }

        for (ref in bundle.cardTagCrossRefs) {
            val newCardId = cardIdMap[ref.cardId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToCard(CardTagCrossRef(cardId = newCardId, tagId = newTagId))
        }
        for (ref in bundle.deckTagCrossRefs) {
            val newDeckId = deckIdMap[ref.deckId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToDeck(DeckTagCrossRef(deckId = newDeckId, tagId = newTagId))
        }
        for (ref in bundle.folderTagCrossRefs) {
            val newFolderId = folderIdMap[ref.folderId] ?: continue
            val newTagId = tagIdMap[ref.tagId] ?: continue
            tagDao.addTagToFolder(FolderTagCrossRef(folderId = newFolderId, tagId = newTagId))
        }

        var mergedProfile: UserProfileEntity? = null
        bundle.userProfile?.let { imp ->
            val current = getOrCreateUserProfile()
            val mergedXp = maxOf(current.totalXp, imp.totalXp)
            val reconciled = GamificationEngine.reconcileProfileLevel(
                current.copy(
                    totalXp = mergedXp,
                    dailyStreak = maxOf(current.dailyStreak, imp.dailyStreak),
                    longestDailyStreak = maxOf(current.longestDailyStreak, imp.longestDailyStreak),
                    currentCorrectStreak = maxOf(current.currentCorrectStreak, imp.currentCorrectStreak),
                    highestCorrectStreak = maxOf(current.highestCorrectStreak, imp.highestCorrectStreak),
                    lastActiveEpochDay = maxOf(current.lastActiveEpochDay, imp.lastActiveEpochDay),
                    totalQuestionsAnswered = maxOf(current.totalQuestionsAnswered, imp.totalQuestionsAnswered),
                    totalCorrectQuestions = maxOf(current.totalCorrectQuestions, imp.totalCorrectQuestions),
                    totalWrongQuestions = maxOf(current.totalWrongQuestions, imp.totalWrongQuestions),
                    totalStudySessions = maxOf(current.totalStudySessions, imp.totalStudySessions)
                )
            )
            userProfileDao.updateProfile(reconciled)
            mergedProfile = reconciled
        }

        for (stat in bundle.dailyStats) {
            val existing = dailyStatDao.getStatForDay(stat.dateEpochDay)
            if (existing == null) {
                dailyStatDao.insertOrUpdateStat(stat)
            } else {
                dailyStatDao.insertOrUpdateStat(
                    existing.copy(
                        questionsCompleted = maxOf(existing.questionsCompleted, stat.questionsCompleted),
                        xpEarned = maxOf(existing.xpEarned, stat.xpEarned),
                        newCardsStudied = maxOf(existing.newCardsStudied, stat.newCardsStudied),
                        reviewsCompleted = maxOf(existing.reviewsCompleted, stat.reviewsCompleted),
                        reviewedCorrect = maxOf(existing.reviewedCorrect, stat.reviewedCorrect),
                        lapsesCount = maxOf(existing.lapsesCount, stat.lapsesCount)
                    )
                )
            }
        }

        if (bundle.trophies.isNotEmpty()) {
            trophyDao.insertTrophies(DatabaseSeeder.defaultTrophies())
            val existingTrophies = trophyDao.getAllTrophies().associateBy { it.id }
            val mergedTrophies = bundle.trophies.mapNotNull { imp ->
                val cur = existingTrophies[imp.id] ?: return@mapNotNull imp
                cur.copy(
                    currentValue = maxOf(cur.currentValue, imp.currentValue),
                    isUnlocked = cur.isUnlocked || imp.isUnlocked,
                    unlockedAt = cur.unlockedAt ?: imp.unlockedAt
                )
            }
            if (mergedTrophies.isNotEmpty()) {
                trophyDao.upsertTrophies(mergedTrophies)
            }
        }

        if (bundle.sessionRecords.isNotEmpty()) {
            val existingKeys = sessionRecordDao.getAllSessions()
                .map { "${it.startTimestamp}_${it.endTimestamp}_${it.sourceName}_${it.xpGained}" }
                .toSet()
            for (session in bundle.sessionRecords) {
                val key = "${session.startTimestamp}_${session.endTimestamp}_${session.sourceName}_${session.xpGained}"
                if (key !in existingKeys) {
                    sessionRecordDao.insertSession(session.copy(id = 0))
                }
            }
        }

        var mergedStationsCount = 0
        if (bundle.stations.isNotEmpty()) {
            val existingStationsMap = stationDao.getAllStations().associateBy { it.caseId }
            val existingConceptsByCase = stationDao.getAllConcepts().groupBy { it.caseId }
            val conceptsByCase = bundle.stationConcepts.groupBy { it.caseId }

            for (incomingStation in bundle.stations) {
                val existing = existingStationsMap[incomingStation.caseId]
                if (existing == null) {
                    stationDao.insertStationIgnore(incomingStation)
                    val incomingConcepts = conceptsByCase[incomingStation.caseId].orEmpty()
                    if (incomingConcepts.isNotEmpty()) {
                        stationDao.insertConcepts(incomingConcepts.map { it.copy(id = 0) })
                    }
                    mergedStationsCount++
                } else {
                    val incomingBetter = incomingStation.reps > existing.reps ||
                        (incomingStation.reps == existing.reps && incomingStation.updatedAt > existing.updatedAt)
                    if (incomingBetter) {
                        stationDao.updateStation(incomingStation)
                        val incomingConcepts = conceptsByCase[incomingStation.caseId].orEmpty()
                        if (incomingConcepts.isNotEmpty() && existingConceptsByCase[incomingStation.caseId].isNullOrEmpty()) {
                            stationDao.insertConcepts(incomingConcepts.map { it.copy(id = 0) })
                        }
                        mergedStationsCount++
                    }
                }
            }

            val existingAttemptKeys = stationDao.getAllAttempts()
                .map { "${it.caseId}_${it.completedAt}_${it.confirmedScorePercent}" }
                .toSet()
            for (attempt in bundle.stationAttempts) {
                val key = "${attempt.caseId}_${attempt.completedAt}_${attempt.confirmedScorePercent}"
                if (key !in existingAttemptKeys) {
                    stationDao.insertAttempt(attempt.copy(id = 0))
                }
            }
        }

        return ImportBackupResult(
            decksImported = bundle.decks.size,
            cardsImported = cardsImportedCount,
            mergedWithExisting = true,
            restoredLevel = mergedProfile?.currentLevel,
            restoredXp = mergedProfile?.totalXp,
            stationsImported = mergedStationsCount
        )
    }

    // -------------------------------------------------------------
    // Station Mode (Offline OSCE Free Recall Simulator)
    // -------------------------------------------------------------
    fun getAllStationsWithConceptsFlow(): Flow<List<StationWithConcepts>> =
        stationDao.getAllStationsWithConceptsFlow()

    fun getAllStationAttemptsFlow(): Flow<List<StationAttemptEntity>> =
        stationDao.getAllAttemptsFlow()

    fun getAllStationDraftsFlow(): Flow<List<StationDraftEntity>> =
        stationDao.getAllDraftsFlow()

    suspend fun getAllStationsWithConcepts(): List<StationWithConcepts> = withContext(Dispatchers.IO) {
        stationDao.getAllStationsWithConcepts()
    }

    suspend fun getStationWithConcepts(caseId: String): StationWithConcepts? = withContext(Dispatchers.IO) {
        stationDao.getStationWithConcepts(caseId)
    }

    suspend fun getStationDraft(caseId: String): StationDraftEntity? = withContext(Dispatchers.IO) {
        stationDao.getDraftForStation(caseId)
    }

    suspend fun upsertStationDraft(
        caseId: String,
        supportMode: StationSupportMode,
        sectionAnswers: Map<String, String>,
        remainingSeconds: Int,
        twistShown: Boolean
    ) = withContext(Dispatchers.IO) {
        val existingStation = stationDao.getStationById(caseId) ?: return@withContext
        stationDao.upsertDraft(
            StationDraftEntity(
                caseId = existingStation.caseId,
                supportMode = supportMode.id,
                stage = "PERFORM",
                sectionAnswersJson = StationStatsCalculator.encodeStringMap(sectionAnswers),
                remainingSeconds = remainingSeconds.coerceAtLeast(0),
                twistTriggered = twistShown,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteStationDraft(caseId: String) = withContext(Dispatchers.IO) {
        stationDao.deleteDraftForStation(caseId)
    }

    suspend fun saveStationAndConcepts(
        station: StationEntity,
        concepts: List<StationConceptEntity>
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = stationDao.getStationById(station.caseId)
            val now = System.currentTimeMillis()
            if (existing == null) {
                stationDao.insertStationIgnore(station.copy(updatedAt = now))
            } else {
                stationDao.updateStation(
                    station.copy(
                        createdAt = existing.createdAt,
                        updatedAt = now,
                        queueState = existing.queueState,
                        dueTimestamp = existing.dueTimestamp,
                        dueStudyDay = existing.dueStudyDay,
                        intervalDays = existing.intervalDays,
                        learningStepIndex = existing.learningStepIndex,
                        reps = existing.reps,
                        lapses = existing.lapses,
                        stability = existing.stability,
                        difficulty = existing.difficulty,
                        lastReview = existing.lastReview
                    )
                )
            }
            stationDao.deleteConceptsForStation(station.caseId)
            if (concepts.isNotEmpty()) {
                stationDao.insertConcepts(
                    concepts.mapIndexed { idx, c ->
                        c.copy(
                            id = 0,
                            caseId = station.caseId,
                            seq = if (c.seq > 0) c.seq else idx + 1
                        )
                    }
                )
            }
        }
    }

    suspend fun deleteStation(caseId: String) = withContext(Dispatchers.IO) {
        stationDao.deleteStationById(caseId)
    }

    suspend fun importStationCsvBundle(
        stationsCsv: String?,
        conceptsCsv: String?,
        destinationFolderId: Long? = null
    ): StationCsvImportReport = withContext(Dispatchers.IO) {
        val existingStations = stationDao.getAllStations()
        val existingById = existingStations.associateBy { it.caseId }
        val existingCardTexts = cardDao.getAllCardsWithOptions().map { it.card.question }

        val report = StationCsvParser.parseCsvPair(
            stationsCsv = stationsCsv,
            conceptsCsv = conceptsCsv,
            existingCaseIds = existingById.keys,
            existingStationModelAnswers = existingStations.associate { it.caseId to it.modelAnswer },
            existingCardTexts = existingCardTexts
        )

        try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val existingStationFolders = stationFolderDao.getAllStationFolders().toMutableList()
                val existingByIdMap = FolderHierarchyHelper.byId(existingStationFolders.map { it.toHierarchyFolder() }).toMutableMap()

                suspend fun resolveStationFolderChain(baseId: Long?, folderPath: String?): Long? {
                    if (folderPath.isNullOrBlank()) return baseId
                    val baseDepth = if (baseId != null && existingByIdMap.containsKey(baseId)) {
                        FolderHierarchyHelper.depthOf(baseId, existingByIdMap)
                    } else 0
                    val budget = (FolderHierarchyHelper.MAX_DEPTH - baseDepth).coerceAtLeast(0)
                    val segs = FolderHierarchyHelper.parseFolderPathSegments(folderPath, budget)
                    var cursor = baseId
                    for (seg in segs) {
                        val existing = existingStationFolders.firstOrNull { sf ->
                            FolderHierarchyHelper.sanitizedParentId(sf.id, sf.parentId, existingByIdMap) == cursor &&
                                sf.name.trim().equals(seg, ignoreCase = true)
                        }
                        cursor = if (existing != null) {
                            existing.id
                        } else {
                            val color = cursor?.let { existingByIdMap[it]?.colorHex } ?: "#0EA5E9"
                            val created = StationFolderEntity(
                                name = seg,
                                colorHex = color,
                                parentId = cursor,
                                inheritParentColor = true,
                                createdAt = now,
                                updatedAt = now
                            )
                            val newId = stationFolderDao.insertStationFolder(created)
                            val saved = created.copy(id = newId)
                            existingStationFolders.add(saved)
                            existingByIdMap[newId] = saved.toHierarchyFolder()
                            newId
                        }
                    }
                    return cursor
                }

                for (incoming in report.parsedStations) {
                    val existing = existingById[incoming.caseId]
                    val csvFolderPath = report.folderPathByCaseId[incoming.caseId]
                    val resolvedFolderId = if (!csvFolderPath.isNullOrBlank()) {
                        resolveStationFolderChain(destinationFolderId, csvFolderPath)
                    } else {
                        existing?.folderId ?: destinationFolderId
                    }
                    if (existing == null) {
                        stationDao.insertStationIgnore(
                            incoming.copy(
                                folderId = resolvedFolderId,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    } else {
                        // Preserve user FSRS schedule, attempts, pause, and drafts across content CSV re-imports
                        stationDao.updateStation(
                            incoming.copy(
                                folderId = resolvedFolderId,
                                isPaused = existing.isPaused,
                                resumeOnEpochDay = existing.resumeOnEpochDay,
                                createdAt = existing.createdAt,
                                updatedAt = now,
                                queueState = existing.queueState,
                                dueTimestamp = existing.dueTimestamp,
                                dueStudyDay = existing.dueStudyDay,
                                intervalDays = existing.intervalDays,
                                learningStepIndex = existing.learningStepIndex,
                                reps = existing.reps,
                                lapses = existing.lapses,
                                stability = existing.stability,
                                difficulty = existing.difficulty,
                                lastReview = existing.lastReview
                            )
                        )
                    }
                }

                val conceptsByCase = report.parsedConcepts.groupBy { it.caseId }
                for ((caseId, list) in conceptsByCase) {
                    stationDao.deleteConceptsForStation(caseId)
                    stationDao.insertConcepts(list.map { it.copy(id = 0) })
                }
            }
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "QuizForgeRepository.importStationCsvBundle", t)
            throw t
        }

        report
    }

    suspend fun commitStationCsvPreview(preview: StationCsvMultiPreview): StationCsvImportReport =
        importStationCsvBundle(
            stationsCsv = preview.mergedStationsCsv,
            conceptsCsv = preview.mergedConceptsCsv,
            destinationFolderId = preview.destinationFolderId
        )

    data class StationDebriefOutcome(
        val attemptId: Long,
        val createdMissCardIds: List<Long>,
        val xpGained: Int,
        val scheduleIntervalLabel: String
    )

    suspend fun completeStationDebrief(
        stationWithConcepts: StationWithConcepts,
        supportMode: StationSupportMode,
        sectionAnswers: Map<String, String>,
        confirmedStates: Map<String, ConceptMatchState>,
        rating: AnkiRating,
        elapsedSeconds: Int,
        passThreshold: Int,
        borderlineThreshold: Int,
        rolloverHour: Int,
        createMissCards: Boolean
    ): StationDebriefOutcome = withContext(Dispatchers.IO) {
        val orderedConcepts = stationWithConcepts.orderedConcepts()
        val station = stationWithConcepts.station
        val now = System.currentTimeMillis()

        val score = StationScorer.evaluateConfirmedScore(
            concepts = orderedConcepts,
            confirmedStates = confirmedStates,
            passThreshold = passThreshold,
            borderlineThreshold = borderlineThreshold
        )
        val scheduleOutcome = StationScorer.scheduleStationReview(
            station = station,
            rating = rating,
            nowMillis = now,
            rolloverHour = rolloverHour
        )

        val foundIds = orderedConcepts
            .filter { (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.FOUND }
            .map { it.conceptId }
        val unsureIds = orderedConcepts
            .filter { confirmedStates[it.conceptId] == ConceptMatchState.UNSURE }
            .map { it.conceptId }
        // Only user-confirmed misses (NOT_FOUND) create recall cards
        val confirmedMissedConcepts = orderedConcepts.filter {
            (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.NOT_FOUND
        }

        var createdCardIds: List<Long> = emptyList()
        var xpGained = 25 + (score.confirmedFoundCount * 5)

        val attemptId = database.withTransaction {
            if (createMissCards && confirmedMissedConcepts.isNotEmpty()) {
                createdCardIds = createMissRecallCardsTx(
                    station = station,
                    allConcepts = orderedConcepts,
                    missedConcepts = confirmedMissedConcepts,
                    nowMillis = now
                )
            }

            stationDao.updateStation(scheduleOutcome.updatedStation)
            stationDao.deleteDraftForStation(station.caseId)

            val insertedAttemptId = stationDao.insertAttempt(
                StationAttemptEntity(
                    caseId = station.caseId,
                    stationTitle = station.title,
                    stationType = station.stationType,
                    topicGroup = station.topicGroup,
                    contentLevel = station.level,
                    supportMode = supportMode.id,
                    confirmedScorePercent = score.overallPercent,
                    band = score.band.id,
                    criticalMissedCount = score.criticalMissedCount,
                    cappedByCritical = score.cappedByCritical,
                    rating = rating.name,
                    sectionScoresJson = StationStatsCalculator.encodeIntMap(score.sectionPercentages),
                    confirmedFoundIdsJson = StationStatsCalculator.encodeStringList(foundIds),
                    confirmedMissedIdsJson = StationStatsCalculator.encodeStringList(confirmedMissedConcepts.map { it.conceptId }),
                    confirmedUnsureIdsJson = StationStatsCalculator.encodeStringList(unsureIds),
                    userAnswerSectionsJson = StationStatsCalculator.encodeStringMap(sectionAnswers),
                    createdMissCardIdsJson = StationStatsCalculator.encodeStringList(createdCardIds.map { it.toString() }),
                    elapsedSeconds = elapsedSeconds,
                    completedAt = now
                )
            )

            // Update daily stats, profile XP & session history
            val todayEpochDay = now / (24L * 60 * 60 * 1000)
            val currentProfile = userProfileDao.getProfile() ?: UserProfileEntity().also {
                userProfileDao.insertProfile(it)
            }
            val todayStat = dailyStatDao.getStatForDay(todayEpochDay) ?: DailyStatEntity(dateEpochDay = todayEpochDay)
            dailyStatDao.insertOrUpdateStat(
                todayStat.copy(
                    questionsCompleted = todayStat.questionsCompleted + score.totalConcepts,
                    xpEarned = todayStat.xpEarned + xpGained
                )
            )

            val (newDailyStreak, newLongestDailyStreak) = GamificationEngine.updateDailyStreak(
                currentDailyStreak = currentProfile.dailyStreak,
                longestDailyStreak = currentProfile.longestDailyStreak,
                lastActiveEpochDay = currentProfile.lastActiveEpochDay,
                todayEpochDay = todayEpochDay
            )
            val newTotalXp = currentProfile.totalXp + xpGained
            val newLevel = GamificationEngine.getLevelInfo(newTotalXp).currentLevel
            userProfileDao.updateProfile(
                currentProfile.copy(
                    totalXp = newTotalXp,
                    currentLevel = newLevel,
                    dailyStreak = newDailyStreak,
                    longestDailyStreak = newLongestDailyStreak,
                    lastActiveEpochDay = todayEpochDay,
                    totalStudySessions = currentProfile.totalStudySessions + 1
                )
            )

            sessionRecordDao.insertSession(
                SessionRecordEntity(
                    sourceType = "STATION",
                    sourceName = station.title,
                    questionsAttempted = score.totalConcepts,
                    questionsCorrect = score.confirmedFoundCount,
                    questionsWrong = score.confirmedMissedCount,
                    xpGained = xpGained,
                    startTimestamp = (now - (elapsedSeconds * 1000L)).coerceAtMost(now),
                    endTimestamp = now
                )
            )

            insertedAttemptId
        }

        context?.let { ctx ->
            DailyNotificationScheduler.cancelRemainingNotificationsForToday(ctx)
        }

        StationDebriefOutcome(
            attemptId = attemptId,
            createdMissCardIds = createdCardIds,
            xpGained = xpGained,
            scheduleIntervalLabel = scheduleOutcome.intervalLabel
        )
    }

    private suspend fun createMissRecallCardsTx(
        station: StationEntity,
        allConcepts: List<StationConceptEntity>,
        missedConcepts: List<StationConceptEntity>,
        nowMillis: Long
    ): List<Long> {
        val missesDeck = deckDao.getDeckBySourceFilename(STATION_MISSES_SOURCE_FILENAME) ?: run {
            val deckId = deckDao.insertDeck(
                DeckEntity(
                    name = STATION_MISSES_DECK_NAME,
                    colorHex = "#E11D48",
                    sourceFilename = STATION_MISSES_SOURCE_FILENAME,
                    createdAt = nowMillis,
                    updatedAt = nowMillis
                )
            )
            deckDao.getDeckById(deckId)!!
        }

        val existingCards = cardDao.getCardsWithOptionsForDeck(missesDeck.id)
        val fallbackDistractors = listOf(
            "Defer assessment for routine outpatient clinic review",
            "Administer empirical oral therapy only without monitoring",
            "Reassure and discharge immediately without further workup"
        )
        val createdIds = mutableListOf<Long>()

        for (missed in missedConcepts) {
            val valueSuffix = if (missed.value.isNotBlank()) " (${missed.value})" else ""
            val questionText = "[${station.title} • ${missed.section}] Key OSCE step: Which priority action/point must not be missed?"
            val cleanPrompt = if (missed.whyItMatters.isNotBlank()) {
                "[${station.title}] For '${missed.concept}$valueSuffix', why or how is this critical under ${missed.section}?"
            } else {
                questionText
            }
            val correctAnswer = buildString {
                append(missed.concept)
                if (missed.value.isNotBlank()) append(" — ${missed.value}")
            }

            // Avoid duplicating identical card in Station Misses deck; re-queue if already exists
            val existingDuplicate = existingCards.firstOrNull {
                it.card.question.equals(cleanPrompt, ignoreCase = true) ||
                    (it.card.question.contains(station.title, ignoreCase = true) &&
                        it.options.any { opt -> opt.isCorrect && opt.text.contains(missed.concept, ignoreCase = true) })
            }
            if (existingDuplicate != null) {
                cardDao.updateCard(
                    existingDuplicate.card.copy(
                        queueState = CardEntity.QUEUE_NEW,
                        dueTimestamp = nowMillis,
                        isSuspended = false,
                        updatedAt = nowMillis
                    )
                )
                createdIds.add(existingDuplicate.card.id)
                continue
            }

            val siblingDistractors = allConcepts
                .filter { it.conceptId != missed.conceptId }
                .map { sib ->
                    if (sib.commonMistake.isNotBlank()) sib.commonMistake
                    else "Substitute only with ${sib.concept}"
                }
                .distinct()

            val wrongPool = (listOfNotNull(
                missed.commonMistake.takeIf { it.isNotBlank() }?.let { "Trap: $it" }
            ) + siblingDistractors + fallbackDistractors)
                .filter { !it.equals(correctAnswer, ignoreCase = true) }
                .distinct()
                .take(3)

            val explanationText = buildString {
                if (missed.whyItMatters.isNotBlank()) append(missed.whyItMatters)
                if (missed.commonMistake.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append("Common mistake: ${missed.commonMistake}")
                }
                if (missed.alternatives.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append("Also acceptable: ${missed.alternatives}")
                }
            }.ifBlank { station.modelAnswer.take(240) }

            val newCardId = cardDao.insertCard(
                CardEntity(
                    deckId = missesDeck.id,
                    question = cleanPrompt,
                    type = "single",
                    explanation = explanationText,
                    createdAt = nowMillis,
                    updatedAt = nowMillis,
                    queueState = CardEntity.QUEUE_NEW,
                    dueTimestamp = nowMillis
                )
            )
            val allOptions = (listOf(correctAnswer to true) + wrongPool.map { it to false }).shuffled()
            optionDao.insertOptions(
                allOptions.mapIndexed { idx, (optText, isCorrect) ->
                    OptionEntity(
                        cardId = newCardId,
                        optionIndex = idx,
                        text = optText,
                        isCorrect = isCorrect,
                        dueDate = nowMillis
                    )
                }
            )
            createdIds.add(newCardId)
        }

        deckDao.updateDeck(missesDeck.copy(updatedAt = nowMillis))
        return createdIds
    }

    companion object {
        const val STATION_MISSES_DECK_NAME = "Station Misses"
        const val STATION_MISSES_SOURCE_FILENAME = "station_misses.csv"
    }
}
