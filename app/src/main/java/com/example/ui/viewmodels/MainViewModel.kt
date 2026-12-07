package com.example.ui.viewmodels

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.DailyQueueLockStore
import com.example.data.local.ErrorLogStore
import com.example.data.local.InProgressSessionSnapshot
import com.example.data.local.InProgressSessionStore
import com.example.data.local.LibrarySortMode
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.SessionRecordEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationDraftEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.local.models.StationWithConcepts
import com.example.data.repository.QuizForgeRepository
import com.example.domain.backup.BackupBundle
import com.example.domain.backup.BackupPreview
import com.example.domain.backup.BackupTransferSerializer
import com.example.domain.backup.ImportBackupResult
import com.example.domain.csv.CardCsvMultiImportPreview
import com.example.domain.csv.CardCsvRawFile
import com.example.domain.csv.CsvExporter
import com.example.domain.csv.CsvImporter
import com.example.domain.csv.ImportResult
import com.example.domain.fsrs.AnkiAnalyticsCalculator
import com.example.domain.fsrs.AnkiRating
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.fsrs.CardMaturityBreakdown
import com.example.domain.fsrs.DailyQueueBreakdown
import com.example.domain.fsrs.ForecastDayBucket
import com.example.domain.fsrs.ForecastSummary
import com.example.domain.fsrs.ResolvedDailyQueuePlan
import com.example.domain.fsrs.RetentionStats
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.FolderRollupCache
import com.example.domain.hierarchy.FolderRollupStats
import com.example.domain.hierarchy.StationFolderRollupCache
import com.example.domain.hierarchy.StationFolderRollupStats
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.domain.station.ConceptMatchState
import com.example.domain.station.StationAnalyticsSummary
import com.example.domain.station.StationCsvImportReport
import com.example.domain.station.StationCsvMultiPreview
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationCsvRawFile
import com.example.domain.station.StationMatcher
import com.example.domain.station.StationScorer
import com.example.domain.station.StationSessionPhase
import com.example.domain.station.StationSessionUiState
import com.example.domain.station.StationStatsCalculator
import com.example.domain.station.StationSupportMode
import com.example.domain.station.StationType
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import com.example.notification.DailyNotificationScheduler
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.LogoFontPreset
import com.example.ui.theme.StudyTextScale
import com.example.ui.util.CorrectSoundPreset
import com.example.ui.util.SoundEffects
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class DeckProgressInfo(
    val deckId: Long,
    val totalCards: Int,
    val dueCards: Int,
    val hasAttempted: Boolean
) {
    val duePercentage: Int?
        get() = if (hasAttempted && totalCards > 0) {
            Math.round((dueCards.toFloat() / totalCards) * 100).toInt()
        } else null
}

data class FolderProgressInfo(
    val folderId: Long,
    val deckCount: Int,
    val totalCards: Int,
    val dueCards: Int,
    val hasAttempted: Boolean
) {
    val duePercentage: Int?
        get() = if (hasAttempted && totalCards > 0) {
            Math.round((dueCards.toFloat() / totalCards) * 100).toInt()
        } else null
}

data class WeakDeckSummary(
    val deck: DeckEntity,
    val weakCardCount: Int,
    val totalLapses: Int,
    val dueCards: Int
)

data class PausedItemsSummary(
    val pausedFolders: List<FolderEntity> = emptyList(),
    val pausedDecks: List<DeckEntity> = emptyList(),
    val pausedStationFolders: List<StationFolderEntity> = emptyList(),
    val pausedStations: List<StationEntity> = emptyList()
) {
    val totalCount: Int
        get() = pausedFolders.size + pausedDecks.size + pausedStationFolders.size + pausedStations.size
}

data class UndoPromptEvent(
    val id: Long,
    val message: String
)

private sealed interface PendingUndoAction {
    data class MoveDecks(val previousLinks: Map<Long, List<Long>>) : PendingUndoAction
    data class MoveFolder(val folderId: Long, val previousParentId: Long?) : PendingUndoAction
    data class DeleteFolder(val snapshot: QuizForgeRepository.DeletedFolderUndoSnapshot) : PendingUndoAction
    data class SetDeckPaused(val deckId: Long, val prevPaused: Boolean, val prevResumeDay: Long?) : PendingUndoAction
    data class SetFolderPaused(val folderId: Long, val prevPaused: Boolean, val prevResumeDay: Long?) : PendingUndoAction
    data class MoveStations(val previousFolders: Map<String, Long?>) : PendingUndoAction
    data class MoveStationFolder(val folderId: Long, val previousParentId: Long?) : PendingUndoAction
    data class DeleteStationFolder(val snapshot: QuizForgeRepository.DeletedStationFolderUndoSnapshot) : PendingUndoAction
    data class SetStationPaused(val caseId: String, val prevPaused: Boolean, val prevResumeDay: Long?) : PendingUndoAction
    data class SetStationFolderPaused(val folderId: Long, val prevPaused: Boolean, val prevResumeDay: Long?) : PendingUndoAction
}

enum class AppTab {
    HOME,
    DECKS,
    STATIONS,
    RANDOM,
    SEARCH,
    PROFILE
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val database = QuizForgeDatabase.getInstance(application)
    val repository = QuizForgeRepository(database, application)
    val appSettings = AppSettings.getInstance(application)
    val inProgressSessionStore = InProgressSessionStore.getInstance(application)
    val dailyQueueLockStore = DailyQueueLockStore(application)
    val folderRollupCache = FolderRollupCache()
    val stationFolderRollupCache = StationFolderRollupCache()

    val resumableSession: StateFlow<InProgressSessionSnapshot?> = inProgressSessionStore.snapshot

    init {
        ErrorLogStore.ensureLoaded(application)
        DailyNotificationScheduler.syncRemindersWithSettings(application)
        SoundEffects.setVolume(appSettings.chimeVolume.value)
        SoundEffects.setPreset(appSettings.correctSoundPreset.value)
        viewModelScope.launch {
            repository.reconcileUserProfileLevel()
            val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
            repository.autoResumeExpiredPauses(todayEpochDay)
        }
    }

    fun checkAutoResumeOnForeground() {
        viewModelScope.launch {
            val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
            repository.autoResumeExpiredPauses(todayEpochDay)
        }
    }

    val isDarkMode: StateFlow<Boolean> = appSettings.isDarkMode
    val chimeVolume: StateFlow<Float> = appSettings.chimeVolume
    val gradientTheme: StateFlow<AppGradientTheme> = appSettings.gradientTheme
    val userName: StateFlow<String> = appSettings.userName
    val remindersEnabled: StateFlow<Boolean> = appSettings.remindersEnabled
    val slotMorningEnabled: StateFlow<Boolean> = appSettings.slotMorningEnabled
    val slotAfternoonEnabled: StateFlow<Boolean> = appSettings.slotAfternoonEnabled
    val slotEveningEnabled: StateFlow<Boolean> = appSettings.slotEveningEnabled
    val defaultRoundSize: StateFlow<Int> = appSettings.defaultRoundSize
    val defaultDueOnly: StateFlow<Boolean> = appSettings.defaultDueOnly
    val defaultDirectMode: StateFlow<Boolean> = appSettings.defaultDirectMode
    val librarySortMode: StateFlow<LibrarySortMode> = appSettings.librarySortMode

    // Appearance & Theme Customization
    val oledBlackMode: StateFlow<Boolean> = appSettings.oledBlackMode
    val cardContrastLevel: StateFlow<CardContrastLevel> = appSettings.cardContrastLevel
    val useCustomTheme: StateFlow<Boolean> = appSettings.useCustomTheme
    val customPrimaryHex: StateFlow<String> = appSettings.customPrimaryHex
    val customSecondaryHex: StateFlow<String> = appSettings.customSecondaryHex
    val studyTextScale: StateFlow<StudyTextScale> = appSettings.studyTextScale
    val correctSoundPreset: StateFlow<CorrectSoundPreset> = appSettings.correctSoundPreset
    val logoFontPreset: StateFlow<LogoFontPreset> = appSettings.logoFontPreset

    // Anki Scheduling Preferences
    val rolloverHour: StateFlow<Int> = appSettings.rolloverHour
    val dailyNewLimit: StateFlow<Int> = appSettings.dailyNewLimit
    val dailyReviewLimit: StateFlow<Int> = appSettings.dailyReviewLimit
    val leechThreshold: StateFlow<Int> = appSettings.leechThreshold

    // Station Mode Marking & Progression Settings
    val stationPassThreshold: StateFlow<Int> = appSettings.stationPassThreshold
    val stationBorderlineThreshold: StateFlow<Int> = appSettings.stationBorderlineThreshold
    val stationDifficultyOverride: StateFlow<Boolean> = appSettings.stationDifficultyOverride

    // Backup Reminders & Priority Order Notice
    val lastBackupTimestamp: StateFlow<Long> = appSettings.lastBackupTimestamp
    val postImportBackupPending: StateFlow<Boolean> = appSettings.postImportBackupPending
    val showPriorityOrderNotice: StateFlow<Boolean> = appSettings.showPriorityOrderNotice

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    // Active Study Session & Exit Guard
    private val _activeStudyEngine = MutableStateFlow<StudySessionEngine?>(null)
    val activeStudyEngine: StateFlow<StudySessionEngine?> = _activeStudyEngine.asStateFlow()

    private val _showStudyExitConfirmation = MutableStateFlow(false)
    val showStudyExitConfirmation: StateFlow<Boolean> = _showStudyExitConfirmation.asStateFlow()

    // Active Station Mode Session State
    private val _activeStationSession = MutableStateFlow<StationSessionUiState?>(null)
    val activeStationSession: StateFlow<StationSessionUiState?> = _activeStationSession.asStateFlow()

    private val _showStationExitConfirmation = MutableStateFlow(false)
    val showStationExitConfirmation: StateFlow<Boolean> = _showStationExitConfirmation.asStateFlow()

    private val _stationCsvImportReport = MutableStateFlow<StationCsvImportReport?>(null)
    val stationCsvImportReport: StateFlow<StationCsvImportReport?> = _stationCsvImportReport.asStateFlow()

    // 10-second Undo Snackbar state (Stage F3)
    private val _undoPrompt = MutableStateFlow<UndoPromptEvent?>(null)
    val undoPrompt: StateFlow<UndoPromptEvent?> = _undoPrompt.asStateFlow()
    private var pendingUndoAction: PendingUndoAction? = null
    private var undoSequence = 0L
    private var undoDismissJob: Job? = null

    private var stationTimerJob: Job? = null
    private var stationDraftSaveJob: Job? = null
    private var lastCompletedStationCaseId: String? = null

    // Target deck or folder for detail view
    private val _selectedDeck = MutableStateFlow<DeckEntity?>(null)
    val selectedDeck: StateFlow<DeckEntity?> = _selectedDeck.asStateFlow()

    private val _selectedFolder = MutableStateFlow<FolderEntity?>(null)
    val selectedFolder: StateFlow<FolderEntity?> = _selectedFolder.asStateFlow()

    private val _isShowingSettings = MutableStateFlow(false)
    val isShowingSettings: StateFlow<Boolean> = _isShowingSettings.asStateFlow()

    // Reactive Profile, Decks, Folders, Today Stats
    val userProfile: StateFlow<UserProfileEntity?> = repository.getUserProfileFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayStat: StateFlow<DailyStatEntity?> = repository.getTodayStatFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allDailyStats: StateFlow<List<DailyStatEntity>> = repository.getDailyStatsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDecks: StateFlow<List<DeckEntity>> = repository.getAllDecksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deckCardCounts: StateFlow<Map<Long, Int>> = repository.getDeckCardCountsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allFolders: StateFlow<List<FolderEntity>> = repository.getAllFoldersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folderDeckCrossRefs: StateFlow<List<FolderDeckCrossRef>> =
        repository.getAllFolderDeckCrossRefsFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<TagEntity>> = repository.getAllTagsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTrophies: StateFlow<List<TrophyEntity>> = repository.getAllTrophiesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCardsWithOptions: StateFlow<List<CardWithOptions>> = repository.getAllCardsWithOptionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<SessionRecordEntity>> = repository.getAllSessionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStationsWithConcepts: StateFlow<List<StationWithConcepts>> = repository.getAllStationsWithConceptsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStationFolders: StateFlow<List<StationFolderEntity>> = repository.getAllStationFoldersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val librarySavedFilters: StateFlow<List<SavedFilterGroupEntity>> =
        repository.getSavedFilterGroupsFlow(SavedFilterGroupEntity.SCOPE_LIBRARY)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stationSavedFilters: StateFlow<List<SavedFilterGroupEntity>> =
        repository.getSavedFilterGroupsFlow(SavedFilterGroupEntity.SCOPE_STATIONS)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStationAttempts: StateFlow<List<StationAttemptEntity>> = repository.getAllStationAttemptsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStationDrafts: StateFlow<List<StationDraftEntity>> = repository.getAllStationDraftsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stationFolderRollupMap: StateFlow<Map<Long, StationFolderRollupStats>> = combine(
        allStationFolders,
        allStationsWithConcepts,
        rolloverHour
    ) { folders, stations, rollHour ->
        val now = System.currentTimeMillis()
        val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY
        stationFolderRollupCache.rebuildAll(
            folders = folders,
            stations = stations,
            nowMillis = now,
            rolloverHour = rollHour,
            todayEpochDay = todayEpochDay
        )
        stationFolderRollupCache.snapshot()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val dueStationsCount: StateFlow<Int> = combine(
        allStationsWithConcepts,
        allStationFolders,
        rolloverHour
    ) { stations, sFolders, rollHour ->
        val now = System.currentTimeMillis()
        val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY
        val sfById = FolderHierarchyHelper.byId(sFolders.map { it.toHierarchyFolder() })
        stations.count { swc ->
            !FolderHierarchyHelper.isStationEffectivelyPaused(swc.station, sfById, todayEpochDay) &&
                swc.isDueAt(now, rollHour)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val stationAnalytics: StateFlow<StationAnalyticsSummary> = combine(
        allStationsWithConcepts,
        allStationAttempts
    ) { stations, attempts ->
        StationStatsCalculator.computeAnalytics(stations, attempts)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StationAnalyticsSummary(0, false, emptyList(), emptyList(), emptyList())
    )

    val pausedItemsSummary: StateFlow<PausedItemsSummary> = combine(
        allFolders,
        allDecks,
        allStationFolders,
        allStationsWithConcepts
    ) { folders, decks, sFolders, stations ->
        val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
        PausedItemsSummary(
            pausedFolders = folders.filter { FolderHierarchyHelper.isSelfPausedAt(it.isPaused, it.resumeOnEpochDay, todayEpochDay) },
            pausedDecks = decks.filter { FolderHierarchyHelper.isSelfPausedAt(it.isPaused, it.resumeOnEpochDay, todayEpochDay) },
            pausedStationFolders = sFolders.filter { FolderHierarchyHelper.isSelfPausedAt(it.isPaused, it.resumeOnEpochDay, todayEpochDay) },
            pausedStations = stations.map { it.station }.filter {
                FolderHierarchyHelper.isSelfPausedAt(it.isPaused, it.resumeOnEpochDay, todayEpochDay)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PausedItemsSummary())

    val showBackupReminderBanner: StateFlow<Boolean> = combine(
        postImportBackupPending,
        lastBackupTimestamp,
        appSettings.backupReminderDismissedAt,
        allCardsWithOptions
    ) { postImport, lastBackup, dismissedAt, cards ->
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val mostRecentAck = maxOf(lastBackup, dismissedAt)
        postImport || (cards.isNotEmpty() && (now - mostRecentAck) >= sevenDaysMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val deckProgressMap: StateFlow<Map<Long, DeckProgressInfo>> = combine(
        repository.getAllDecksFlow(),
        repository.getAllCardsWithOptionsFlow(),
        repository.getAllSessionsFlow(),
        rolloverHour
    ) { decks, allCards, allSessions, rollHour ->
        val cardsByDeck = allCards.groupBy { it.card.deckId }
        val sessionDeckNames = allSessions.filter { it.sourceType == "DECK" }.map { it.sourceName }.toSet()
        val now = System.currentTimeMillis()

        decks.associate { deck ->
            val deckCards = cardsByDeck[deck.id] ?: emptyList()
            val total = deckCards.size
            val dueCount = deckCards.count { card ->
                !card.card.isSuspended && card.isDueAt(now, rollHour)
            }
            val hasCardAttempted = deckCards.any { card ->
                card.options.any { it.lastReview != null || it.reps > 0 }
            }
            val hasAttempted = hasCardAttempted || sessionDeckNames.contains(deck.name)

            deck.id to DeckProgressInfo(
                deckId = deck.id,
                totalCards = total,
                dueCards = dueCount,
                hasAttempted = hasAttempted
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val folderRollupMap: StateFlow<Map<Long, FolderRollupStats>> = combine(
        allFolders,
        allDecks,
        folderDeckCrossRefs,
        allCardsWithOptions,
        rolloverHour
    ) { folders, decks, crossRefs, cards, rollHour ->
        val now = System.currentTimeMillis()
        val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY
        folderRollupCache.rebuildAll(
            folders = folders.map { it.toHierarchyFolder() },
            decks = decks,
            crossRefs = crossRefs,
            allCards = cards,
            nowMillis = now,
            rolloverHour = rollHour,
            todayEpochDay = todayEpochDay
        )
        folderRollupCache.snapshot()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val folderProgressMap: StateFlow<Map<Long, FolderProgressInfo>> = combine(
        allFolders,
        folderRollupMap,
        folderDeckCrossRefs,
        deckProgressMap,
        allSessions
    ) { folders, rollupMap, crossRefs, deckStats, allSessions ->
        val sessionFolderNames = allSessions.filter { it.sourceType == "FOLDER" }.map { it.sourceName }.toSet()
        val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val children = FolderHierarchyHelper.childrenMap(hById)
        val folderToDeckIds = crossRefs.groupBy({ it.folderId }, { it.deckId })

        folders.associate { folder ->
            val rollup = rollupMap[folder.id] ?: FolderRollupStats()
            val subtreeIds = FolderHierarchyHelper.descendantsAndSelf(folder.id, children)
            val subtreeDeckIds = subtreeIds.flatMap { folderToDeckIds[it].orEmpty() }.distinct()
            val hasAttempted = subtreeDeckIds.any { did -> deckStats[did]?.hasAttempted == true } ||
                sessionFolderNames.contains(folder.name)

            folder.id to FolderProgressInfo(
                folderId = folder.id,
                deckCount = rollup.recursiveDecksCount,
                totalCards = rollup.recursiveTotalCards,
                dueCards = rollup.recursiveDueCards,
                hasAttempted = hasAttempted
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val dailyQueuePlan: StateFlow<ResolvedDailyQueuePlan> = combine(
        allCardsWithOptions,
        allDecks,
        allFolders,
        folderDeckCrossRefs,
        allDailyStats,
        dailyNewLimit,
        dailyReviewLimit,
        rolloverHour
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cards = values[0] as List<CardWithOptions>
        @Suppress("UNCHECKED_CAST")
        val decks = values[1] as List<DeckEntity>
        @Suppress("UNCHECKED_CAST")
        val folders = values[2] as List<FolderEntity>
        @Suppress("UNCHECKED_CAST")
        val crossRefs = values[3] as List<FolderDeckCrossRef>
        @Suppress("UNCHECKED_CAST")
        val stats = values[4] as List<DailyStatEntity>
        val newLimit = values[5] as Int
        val reviewLimit = values[6] as Int
        val rollHour = values[7] as Int

        val now = System.currentTimeMillis()
        val studyDay = AnkiScheduler.currentStudyDay(now, rollHour)
        val todayAnkiStat = stats.firstOrNull { it.dateEpochDay == studyDay }
        val existingLocked = if (cards.isNotEmpty()) dailyQueueLockStore.getLockedCardIdsForDay(studyDay) else null
        val plan = AnkiScheduler.resolveLockedDailyQueuePlan(
            cards = cards,
            decksById = decks.associateBy { it.id },
            foldersById = folders.associateBy { it.id },
            folderDeckCrossRefs = crossRefs,
            todayStat = todayAnkiStat,
            dailyNewLimit = newLimit,
            dailyReviewLimit = reviewLimit,
            existingLockedIdsForToday = existingLocked,
            now = now,
            rolloverHour = rollHour
        )
        if (cards.isNotEmpty() && plan.newlyLockedIdsToPersist != null) {
            dailyQueueLockStore.saveLockForDay(studyDay, plan.newlyLockedIdsToPersist)
        }
        plan
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ResolvedDailyQueuePlan(emptyList(), emptyList(), null, 0, 0)
    )

    val dailyQueueBreakdown: StateFlow<DailyQueueBreakdown> = combine(
        allCardsWithOptions,
        dailyQueuePlan
    ) { cards, plan ->
        val suspendedCount = cards.count { it.card.isSuspended }
        val leechCount = cards.count { it.card.isLeech }
        val newDue = plan.todayQueue.count { it.isNewCard }
        val learningDue = plan.todayQueue.count { it.isLearningCard }
        val reviewDue = plan.todayQueue.count { it.isReviewCard }
        DailyQueueBreakdown(
            newDue = newDue,
            learningDue = learningDue,
            reviewDue = reviewDue,
            suspendedCount = suspendedCount,
            leechCount = leechCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyQueueBreakdown())

    val totalDueCardsCount: StateFlow<Int> = dailyQueueBreakdown
        .map { it.totalDue }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val cardMaturityBreakdown: StateFlow<CardMaturityBreakdown> = allCardsWithOptions
        .map { AnkiAnalyticsCalculator.computeMaturityBreakdown(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CardMaturityBreakdown())

    val forecastSummary: StateFlow<ForecastSummary> = combine(
        allCardsWithOptions,
        allDecks,
        allFolders,
        folderDeckCrossRefs,
        dailyQueuePlan,
        rolloverHour
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cards = values[0] as List<CardWithOptions>
        @Suppress("UNCHECKED_CAST")
        val decks = values[1] as List<DeckEntity>
        @Suppress("UNCHECKED_CAST")
        val folders = values[2] as List<FolderEntity>
        @Suppress("UNCHECKED_CAST")
        val crossRefs = values[3] as List<FolderDeckCrossRef>
        val plan = values[4] as ResolvedDailyQueuePlan
        val rollHour = values[5] as Int

        AnkiAnalyticsCalculator.computeForecastWithHierarchy(
            cards = cards,
            decksById = decks.associateBy { it.id },
            foldersById = folders.associateBy { it.id },
            crossRefs = crossRefs,
            todayQueueCountOverride = plan.todayQueue.size,
            todayBacklogCountOverride = plan.backlogQueue.size,
            days = 14,
            now = System.currentTimeMillis(),
            rolloverHour = rollHour
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ForecastSummary(emptyList()))

    val forecast14Days: StateFlow<List<ForecastDayBucket>> = forecastSummary
        .map { it.buckets }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trueRetentionStats: StateFlow<RetentionStats> = combine(
        allDailyStats,
        allCardsWithOptions
    ) { stats, cards ->
        AnkiAnalyticsCalculator.computeTrueRetention(dailyStats = stats, cards = cards)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RetentionStats())

    val dueUrgentDecks: StateFlow<List<DeckEntity>> = combine(
        allDecks,
        deckProgressMap
    ) { decks, progressMap ->
        decks.sortedWith(
            compareByDescending<DeckEntity> { progressMap[it.id]?.dueCards ?: 0 }
                .thenByDescending { progressMap[it.id]?.duePercentage ?: -1 }
                .thenByDescending { progressMap[it.id]?.totalCards ?: 0 }
                .thenBy { it.name.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakestCards: StateFlow<List<CardWithOptions>> = combine(
        allCardsWithOptions,
        allDecks,
        allFolders,
        folderDeckCrossRefs
    ) { cards, decks, folders, crossRefs ->
        val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
        val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val decksById = decks.associateBy { it.id }
        val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })
        cards.filter { cwo ->
            val deck = decksById[cwo.card.deckId]
            val isPaused = deck != null && FolderHierarchyHelper.isDeckEffectivelyPaused(
                deck, folderIdsByDeck[deck.id].orEmpty(), hById, todayEpochDay
            )
            !isPaused && !cwo.card.isSuspended && cwo.totalLapses > 0
        }.sortedWith(
            compareByDescending<CardWithOptions> { it.totalLapses }
                .thenBy { it.effectiveDueDate }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakestDecks: StateFlow<List<WeakDeckSummary>> = combine(
        allDecks,
        allFolders,
        folderDeckCrossRefs,
        allCardsWithOptions,
        deckProgressMap
    ) { decks, folders, crossRefs, cards, progressMap ->
        val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
        val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })
        val cardsByDeck = cards.groupBy { it.card.deckId }
        decks.mapNotNull { deck ->
            val isPaused = FolderHierarchyHelper.isDeckEffectivelyPaused(
                deck, folderIdsByDeck[deck.id].orEmpty(), hById, todayEpochDay
            )
            if (isPaused) return@mapNotNull null
            val deckCards = cardsByDeck[deck.id].orEmpty()
            val weakCount = deckCards.count { !it.card.isSuspended && it.totalLapses > 0 }
            val lapses = deckCards.sumOf { it.totalLapses }
            if (weakCount > 0 && lapses > 0) {
                WeakDeckSummary(
                    deck = deck,
                    weakCardCount = weakCount,
                    totalLapses = lapses,
                    dueCards = progressMap[deck.id]?.dueCards ?: 0
                )
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<WeakDeckSummary> { it.totalLapses }
                .thenByDescending { it.weakCardCount }
                .thenByDescending { it.dueCards }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // CSV Import & Dry-Run Preview State
    private val _importResults = MutableStateFlow<List<ImportResult>?>(null)
    val importResults: StateFlow<List<ImportResult>?> = _importResults.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _pendingCardCsvPreview = MutableStateFlow<CardCsvMultiImportPreview?>(null)
    val pendingCardCsvPreview: StateFlow<CardCsvMultiImportPreview?> = _pendingCardCsvPreview.asStateFlow()
    private var pendingCardCsvRawFiles: List<CardCsvRawFile> = emptyList()

    private val _pendingStationCsvPreview = MutableStateFlow<StationCsvMultiPreview?>(null)
    val pendingStationCsvPreview: StateFlow<StationCsvMultiPreview?> = _pendingStationCsvPreview.asStateFlow()
    private var pendingStationCsvRawFiles: List<StationCsvRawFile> = emptyList()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openDeckDetail(deck: DeckEntity) {
        _selectedDeck.value = deck
    }

    fun closeDeckDetail() {
        _selectedDeck.value = null
    }

    fun openFolderDetail(folder: FolderEntity) {
        _selectedFolder.value = folder
        _currentTab.value = AppTab.DECKS
    }

    fun closeFolderDetail() {
        val current = _selectedFolder.value ?: return
        val folders = allFolders.value
        val byId = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val parentId = FolderHierarchyHelper.sanitizedParentId(current.id, current.parentId, byId)
        _selectedFolder.value = if (parentId != null) {
            folders.firstOrNull { it.id == parentId }
        } else {
            null
        }
    }

    fun closeAllFoldersToRoot() {
        _selectedFolder.value = null
    }

    fun openSettings() {
        _isShowingSettings.value = true
    }

    fun closeSettings() {
        _isShowingSettings.value = false
    }

    fun toggleDarkMode(enabled: Boolean) {
        appSettings.setDarkMode(enabled)
    }

    fun setGradientTheme(theme: AppGradientTheme) {
        appSettings.setGradientTheme(theme)
    }

    fun setOledBlackMode(enabled: Boolean) {
        appSettings.setOledBlackMode(enabled)
    }

    fun setCardContrastLevel(level: CardContrastLevel) {
        appSettings.setCardContrastLevel(level)
    }

    fun setCustomTheme(enabled: Boolean, primaryHex: String? = null, secondaryHex: String? = null) {
        appSettings.setCustomTheme(enabled, primaryHex, secondaryHex)
    }

    fun setStudyTextScale(scale: StudyTextScale) {
        appSettings.setStudyTextScale(scale)
    }

    fun setRolloverHour(hour: Int) {
        appSettings.setRolloverHour(hour)
    }

    fun setDailyNewLimit(limit: Int) {
        appSettings.setDailyNewLimit(limit)
    }

    fun setDailyReviewLimit(limit: Int) {
        appSettings.setDailyReviewLimit(limit)
    }

    fun setLeechThreshold(threshold: Int) {
        appSettings.setLeechThreshold(threshold)
    }

    fun setUserName(name: String) {
        appSettings.setUserName(name)
    }

    fun resetUserName() {
        appSettings.resetUserName()
    }

    fun setRemindersEnabled(enabled: Boolean) {
        appSettings.setRemindersEnabled(enabled)
        DailyNotificationScheduler.syncRemindersWithSettings(getApplication())
    }

    fun setSlotMorningEnabled(enabled: Boolean) {
        appSettings.setSlotMorningEnabled(enabled)
        DailyNotificationScheduler.syncRemindersWithSettings(getApplication())
    }

    fun setSlotAfternoonEnabled(enabled: Boolean) {
        appSettings.setSlotAfternoonEnabled(enabled)
        DailyNotificationScheduler.syncRemindersWithSettings(getApplication())
    }

    fun setSlotEveningEnabled(enabled: Boolean) {
        appSettings.setSlotEveningEnabled(enabled)
        DailyNotificationScheduler.syncRemindersWithSettings(getApplication())
    }

    fun setDefaultRoundSize(size: Int) {
        appSettings.setDefaultRoundSize(size)
    }

    fun setDefaultDueOnly(dueOnly: Boolean) {
        appSettings.setDefaultDueOnly(dueOnly)
    }

    fun setDefaultDirectMode(directMode: Boolean) {
        appSettings.setDefaultDirectMode(directMode)
    }

    fun setLibrarySortMode(mode: LibrarySortMode) {
        appSettings.setLibrarySortMode(mode)
    }

    fun defaultStudyConfig(): StudySessionConfig {
        val roundSize = appSettings.defaultRoundSize.value.takeIf { it > 0 }
        val filterMode = if (appSettings.defaultDueOnly.value) {
            StudyFilterMode.DUE_ONLY
        } else {
            StudyFilterMode.ALL_DUE_FIRST
        }
        return StudySessionConfig(
            roundSize = roundSize,
            filterMode = filterMode,
            directAnswerMode = appSettings.defaultDirectMode.value
        )
    }

    fun saveStudyConfigAsDefaults(config: StudySessionConfig) {
        appSettings.setDefaultRoundSize(config.roundSize ?: 0)
        appSettings.setDefaultDueOnly(config.filterMode == StudyFilterMode.DUE_ONLY)
        appSettings.setDefaultDirectMode(config.directAnswerMode)
    }

    fun setChimeVolume(volume: Float) {
        appSettings.setChimeVolume(volume)
        SoundEffects.setVolume(volume)
    }

    fun setCorrectSoundPreset(preset: CorrectSoundPreset) {
        appSettings.setCorrectSoundPreset(preset)
        SoundEffects.setPreset(preset)
    }

    fun setLogoFontPreset(preset: LogoFontPreset) {
        appSettings.setLogoFontPreset(preset)
    }

    fun setStationThresholds(passPercent: Int, borderlinePercent: Int) {
        appSettings.setStationThresholds(passPercent, borderlinePercent)
    }

    fun setStationDifficultyOverride(enabled: Boolean) {
        appSettings.setStationDifficultyOverride(enabled)
    }

    fun playTestChime() {
        SoundEffects.playCorrectChime(getApplication())
    }

    fun clearImportSummary() {
        _importResults.value = null
    }

    fun setCardSuspended(cardId: Long, suspended: Boolean) {
        viewModelScope.launch {
            repository.setCardSuspended(cardId, suspended)
        }
    }

    fun setCardFlagged(cardId: Long, flagged: Boolean) {
        viewModelScope.launch {
            repository.setCardFlagged(cardId, flagged)
        }
    }

    fun clearCardLeech(cardId: Long) {
        viewModelScope.launch {
            repository.clearCardLeech(cardId)
        }
    }

    fun dismissPriorityOrderNotice() {
        appSettings.dismissPriorityOrderNotice()
    }

    fun dismissBackupReminder() {
        appSettings.dismissBackupReminder()
    }

    fun markBackupCompleted() {
        appSettings.markBackupCompleted()
    }

    fun resetDeckProgress(deckId: Long) {
        viewModelScope.launch {
            repository.resetDeckProgress(deckId)
        }
    }

    // -------------------------------------------------------------
    // 10-Second Undo Stack (Stage F3)
    // -------------------------------------------------------------
    private fun registerUndo(message: String, action: PendingUndoAction) {
        pendingUndoAction = action
        val nextId = ++undoSequence
        _undoPrompt.value = UndoPromptEvent(id = nextId, message = message)
        undoDismissJob?.cancel()
        undoDismissJob = viewModelScope.launch {
            delay(10_000L)
            if (_undoPrompt.value?.id == nextId) {
                _undoPrompt.value = null
                pendingUndoAction = null
            }
        }
    }

    fun dismissUndoPrompt() {
        undoDismissJob?.cancel()
        _undoPrompt.value = null
        pendingUndoAction = null
    }

    fun undoLastAction() {
        val action = pendingUndoAction ?: return
        dismissUndoPrompt()
        viewModelScope.launch {
            when (action) {
                is PendingUndoAction.MoveDecks -> {
                    repository.restoreDeckFolderLinks(action.previousLinks)
                }
                is PendingUndoAction.MoveFolder -> {
                    repository.moveFolderToParent(action.folderId, action.previousParentId)
                }
                is PendingUndoAction.DeleteFolder -> {
                    repository.restoreDeletedFolder(action.snapshot)
                }
                is PendingUndoAction.SetDeckPaused -> {
                    repository.setDeckPaused(action.deckId, action.prevPaused, action.prevResumeDay)
                }
                is PendingUndoAction.SetFolderPaused -> {
                    repository.setFolderPaused(action.folderId, action.prevPaused, action.prevResumeDay)
                }
                is PendingUndoAction.MoveStations -> {
                    repository.restoreStationFolders(action.previousFolders)
                }
                is PendingUndoAction.MoveStationFolder -> {
                    repository.moveStationFolderToParent(action.folderId, action.previousParentId)
                }
                is PendingUndoAction.DeleteStationFolder -> {
                    repository.restoreDeletedStationFolder(action.snapshot)
                }
                is PendingUndoAction.SetStationPaused -> {
                    repository.setStationPaused(action.caseId, action.prevPaused, action.prevResumeDay)
                }
                is PendingUndoAction.SetStationFolderPaused -> {
                    repository.setStationFolderPaused(action.folderId, action.prevPaused, action.prevResumeDay)
                }
            }
        }
    }

    // -------------------------------------------------------------
    // Library Hierarchy, Pause, Exam Date & Saved Filter Actions
    // -------------------------------------------------------------
    fun createFolder(
        name: String,
        colorHex: String,
        parentId: Long? = null,
        inheritParentColor: Boolean = true,
        examDateEpochDay: Long? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching {
                repository.createFolder(
                    name = name,
                    colorHex = colorHex,
                    parentId = parentId,
                    inheritParentColor = inheritParentColor,
                    examDateEpochDay = examDateEpochDay
                )
            }
        }
    }

    fun moveFolderToParent(folderId: Long, newParentId: Long?) {
        viewModelScope.launch {
            val moved = repository.moveFolderToParent(folderId, newParentId)
            if (moved != null) {
                registerUndo("Folder moved", PendingUndoAction.MoveFolder(moved.first, moved.second))
            }
        }
    }

    fun moveDecksToFolderHierarchy(deckIds: List<Long>, targetFolderId: Long?) {
        if (deckIds.isEmpty()) return
        viewModelScope.launch {
            val prev = repository.moveDecksToFolderHierarchy(deckIds, targetFolderId)
            if (prev.isNotEmpty()) {
                val label = if (deckIds.size == 1) "Moved deck" else "Moved ${deckIds.size} decks"
                registerUndo(label, PendingUndoAction.MoveDecks(prev))
            }
        }
    }

    fun deleteFolderWithUndo(folderId: Long) {
        viewModelScope.launch {
            val snapshot = repository.deleteFolderMoveChildrenToParent(folderId)
            if (snapshot != null) {
                registerUndo(
                    "Deleted '${snapshot.folder.name}'",
                    PendingUndoAction.DeleteFolder(snapshot)
                )
            }
        }
    }

    fun setFolderPaused(folderId: Long, paused: Boolean, resumeOnEpochDay: Long? = null) {
        viewModelScope.launch {
            val existing = allFolders.value.firstOrNull { it.id == folderId }
            val prevPaused = existing?.isPaused ?: !paused
            val prevDay = existing?.resumeOnEpochDay
            repository.setFolderPaused(folderId, paused, resumeOnEpochDay)
            registerUndo(
                if (paused) "Folder paused" else "Folder resumed",
                PendingUndoAction.SetFolderPaused(folderId, prevPaused, prevDay)
            )
        }
    }

    fun setDeckPaused(deckId: Long, paused: Boolean, resumeOnEpochDay: Long? = null) {
        viewModelScope.launch {
            val existing = allDecks.value.firstOrNull { it.id == deckId }
            val prevPaused = existing?.isPaused ?: !paused
            val prevDay = existing?.resumeOnEpochDay
            repository.setDeckPaused(deckId, paused, resumeOnEpochDay)
            registerUndo(
                if (paused) "Deck paused" else "Deck resumed",
                PendingUndoAction.SetDeckPaused(deckId, prevPaused, prevDay)
            )
        }
    }

    fun setFolderExamDate(folderId: Long, examDateEpochDay: Long?) {
        viewModelScope.launch {
            repository.setFolderExamDate(folderId, examDateEpochDay)
        }
    }

    fun createStationFolder(
        name: String,
        colorHex: String = "#0EA5E9",
        parentId: Long? = null,
        inheritParentColor: Boolean = true
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching {
                repository.createStationFolder(
                    name = name,
                    colorHex = colorHex,
                    parentId = parentId,
                    inheritParentColor = inheritParentColor
                )
            }
        }
    }

    fun moveStationFolderToParent(folderId: Long, newParentId: Long?) {
        viewModelScope.launch {
            val moved = repository.moveStationFolderToParent(folderId, newParentId)
            if (moved != null) {
                registerUndo(
                    "Station folder moved",
                    PendingUndoAction.MoveStationFolder(moved.first, moved.second)
                )
            }
        }
    }

    fun deleteStationFolderWithUndo(folderId: Long) {
        viewModelScope.launch {
            val snapshot = repository.deleteStationFolderMoveChildrenToParent(folderId)
            if (snapshot != null) {
                registerUndo(
                    "Deleted '${snapshot.folder.name}'",
                    PendingUndoAction.DeleteStationFolder(snapshot)
                )
            }
        }
    }

    fun moveStationsToFolder(caseIds: List<String>, targetFolderId: Long?) {
        if (caseIds.isEmpty()) return
        viewModelScope.launch {
            val prev = repository.moveStationsToFolder(caseIds, targetFolderId)
            if (prev.isNotEmpty()) {
                val label = if (caseIds.size == 1) "Moved station" else "Moved ${caseIds.size} stations"
                registerUndo(label, PendingUndoAction.MoveStations(prev))
            }
        }
    }

    fun setStationPaused(caseId: String, paused: Boolean, resumeOnEpochDay: Long? = null) {
        viewModelScope.launch {
            val existing = allStationsWithConcepts.value.firstOrNull { it.station.caseId == caseId }?.station
            val prevPaused = existing?.isPaused ?: !paused
            val prevDay = existing?.resumeOnEpochDay
            repository.setStationPaused(caseId, paused, resumeOnEpochDay)
            registerUndo(
                if (paused) "Station paused" else "Station resumed",
                PendingUndoAction.SetStationPaused(caseId, prevPaused, prevDay)
            )
        }
    }

    fun setStationFolderPaused(folderId: Long, paused: Boolean, resumeOnEpochDay: Long? = null) {
        viewModelScope.launch {
            val existing = allStationFolders.value.firstOrNull { it.id == folderId }
            val prevPaused = existing?.isPaused ?: !paused
            val prevDay = existing?.resumeOnEpochDay
            repository.setStationFolderPaused(folderId, paused, resumeOnEpochDay)
            registerUndo(
                if (paused) "Station folder paused" else "Station folder resumed",
                PendingUndoAction.SetStationFolderPaused(folderId, prevPaused, prevDay)
            )
        }
    }

    fun saveFilterGroup(group: SavedFilterGroupEntity) {
        viewModelScope.launch {
            repository.saveFilterGroup(group)
        }
    }

    fun deleteSavedFilterGroup(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedFilterGroup(id)
        }
    }

    // -------------------------------------------------------------
    // Session Launchers
    // -------------------------------------------------------------
    private var isLaunchingSession = false
    private var lastSessionLauncher: (() -> Unit)? = null

    private fun currentEngineParams(): Triple<Int, Int, Int> {
        val roll = appSettings.rolloverHour.value
        val leech = appSettings.leechThreshold.value
        val level = userProfile.value?.currentLevel ?: 1
        return Triple(roll, leech, level)
    }

    private fun attachSessionPersistence(engine: StudySessionEngine) {
        _showStudyExitConfirmation.value = false
        engine.onSnapshotChanged = { snap ->
            inProgressSessionStore.save(snap)
        }
        engine.onSessionCompleted = {
            _showStudyExitConfirmation.value = false
            inProgressSessionStore.clear()
        }
        if (!engine.isSessionFinished.value) {
            inProgressSessionStore.save(engine.exportSnapshot())
        }
        _activeStudyEngine.value = engine
    }

    fun startDeckSession(
        deck: DeckEntity,
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startDeckSession(deck, config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val cards = repository.getCardsWithOptionsForDeck(deck.id)
                val queue = StudySessionEngine.buildInitialQueue(cards, config)
                if (queue.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = deck.name,
                            sourceType = "DECK",
                            initialCards = cards,
                            config = config,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel
                        )
                    )
                }
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startFolderSession(
        folder: FolderEntity,
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        startFolderSubtreeSession(folder, config)
    }

    fun startFolderSubtreeSession(
        folder: FolderEntity,
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startFolderSubtreeSession(folder, config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
                val cards = repository.getCardsForFolderSubtree(folder.id, todayEpochDay)
                val queue = StudySessionEngine.buildInitialQueue(cards, config)
                if (queue.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = folder.name,
                            sourceType = "FOLDER",
                            initialCards = cards,
                            config = config,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startFolderSubtreeSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startSavedLibraryFilterSession(
        group: SavedFilterGroupEntity,
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startSavedLibraryFilterSession(group, config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val selectedTagIds = group.tagFilters.split(",")
                    .mapNotNull { it.trim().toLongOrNull() }
                    .toSet()
                val results = repository.searchEntities(
                    query = group.query,
                    selectedTagIds = selectedTagIds,
                    isAndMode = group.matchAllTags
                )
                val filteredByDue = if (group.dueOnly) {
                    val now = System.currentTimeMillis()
                    results.cards.filter { !it.card.isSuspended && it.isDueAt(now, roll) }
                } else {
                    results.cards.filter { !it.card.isSuspended }
                }
                val finalPool = if (group.folderId != null) {
                    val folders = repository.getAllFolders()
                    val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
                    val subtree = FolderHierarchyHelper.descendantsAndSelf(
                        group.folderId,
                        FolderHierarchyHelper.childrenMap(hById)
                    )
                    val deckIdsInSubtree = repository.getAllFolderDeckCrossRefs()
                        .filter { it.folderId in subtree }
                        .map { it.deckId }
                        .toSet()
                    filteredByDue.filter { it.card.deckId in deckIdsInSubtree }
                } else {
                    filteredByDue
                }
                if (finalPool.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = group.name,
                            sourceType = "FILTER_GROUP",
                            initialCards = finalPool,
                            config = config,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startSavedLibraryFilterSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startRandomSession(
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startRandomSession(config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val now = System.currentTimeMillis()
                val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY
                val foldersById = FolderHierarchyHelper.byId(repository.getAllFolders().map { it.toHierarchyFolder() })
                val decksById = repository.getAllDecks().associateBy { it.id }
                val folderIdsByDeck = repository.getAllFolderDeckCrossRefs().groupBy({ it.deckId }, { it.folderId })

                val allCards = repository.getAllCardsWithOptions().filter { cwo ->
                    val deck = decksById[cwo.card.deckId]
                    deck == null || !FolderHierarchyHelper.isDeckEffectivelyPaused(
                        deck = deck,
                        linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                        foldersById = foldersById,
                        todayEpochDay = todayEpochDay
                    )
                }.shuffled()
                val queue = StudySessionEngine.buildInitialQueue(allCards, config)
                if (queue.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = "Random Mode",
                            sourceType = "RANDOM",
                            initialCards = allCards,
                            config = config,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startRandomSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startDueQueueSession(
        config: StudySessionConfig = defaultStudyConfig()
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startDueQueueSession(config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val now = System.currentTimeMillis()
                val allCards = repository.getAllCardsWithOptions()
                val decksById = repository.getAllDecks().associateBy { it.id }
                val folders = repository.getAllFolders()
                val foldersById = folders.associateBy { it.id }
                val hierarchyById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
                val crossRefs = repository.getAllFolderDeckCrossRefs()
                val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })
                val todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY

                val activeCards = allCards.filter { cwo ->
                    val deck = decksById[cwo.card.deckId]
                    deck == null || !FolderHierarchyHelper.isDeckEffectivelyPaused(
                        deck = deck,
                        linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                        foldersById = hierarchyById,
                        todayEpochDay = todayEpochDay
                    )
                }

                val studyDay = AnkiScheduler.currentStudyDay(now, roll)
                val todayAnkiStat = allDailyStats.value.firstOrNull { it.dateEpochDay == studyDay }

                val prebuiltQueue: List<CardWithOptions>? =
                    when (config.filterMode) {
                        StudyFilterMode.WEAK_LAPSES -> null
                        StudyFilterMode.FLAGGED -> {
                            val flagged = activeCards.filter { !it.card.isSuspended && it.card.isFlagged }
                            val sortedFlagged = flagged.filter { it.isDueAt(now, roll) } +
                                flagged.filter { !it.isDueAt(now, roll) }
                            val limit = config.roundSize?.takeIf { it > 0 }
                            if (limit != null) sortedFlagged.take(limit) else sortedFlagged
                        }
                        StudyFilterMode.DUE_ONLY, StudyFilterMode.ALL_DUE_FIRST -> {
                            val lockedIds = dailyQueueLockStore.getLockedCardIdsForDay(studyDay)
                            val plan = AnkiScheduler.resolveLockedDailyQueuePlan(
                                cards = allCards,
                                decksById = decksById,
                                foldersById = foldersById,
                                folderDeckCrossRefs = crossRefs,
                                todayStat = todayAnkiStat,
                                dailyNewLimit = appSettings.dailyNewLimit.value,
                                dailyReviewLimit = appSettings.dailyReviewLimit.value,
                                existingLockedIdsForToday = lockedIds,
                                now = now,
                                rolloverHour = roll,
                                todayEpochDay = todayEpochDay
                            )
                            if (plan.newlyLockedIdsToPersist != null && allCards.isNotEmpty()) {
                                dailyQueueLockStore.saveLockForDay(studyDay, plan.newlyLockedIdsToPersist)
                            }
                            val dailyAnki = plan.todayQueue
                            val limit = config.roundSize?.takeIf { it > 0 }
                            val combined = if (config.filterMode == StudyFilterMode.DUE_ONLY) {
                                dailyAnki
                            } else {
                                val ankiIds = dailyAnki.map { it.card.id }.toSet()
                                val rest = activeCards.filter { !it.card.isSuspended && it.card.id !in ankiIds }
                                dailyAnki + rest
                            }
                            if (limit != null) combined.take(limit) else combined
                        }
                    }

                val effectiveQueue = prebuiltQueue ?: StudySessionEngine.buildInitialQueue(activeCards, config)
                if (effectiveQueue.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = "Daily Review Queue",
                            sourceType = "DUE_QUEUE",
                            initialCards = activeCards,
                            config = config,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel,
                            prebuiltQueue = prebuiltQueue
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startDueQueueSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startKeepGoingBacklogSession(
        maxCards: Int? = null,
        directAnswerMode: Boolean = appSettings.defaultDirectMode.value
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startKeepGoingBacklogSession(maxCards, directAnswerMode) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val backlog = dailyQueuePlan.value.backlogQueue
                val chosen = if (maxCards != null && maxCards > 0) backlog.take(maxCards) else backlog
                if (chosen.isNotEmpty()) {
                    val cfg = StudySessionConfig(
                        roundSize = maxCards,
                        filterMode = StudyFilterMode.DUE_ONLY,
                        directAnswerMode = directAnswerMode
                    )
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = "Backlog Catch-Up",
                            sourceType = "DUE_QUEUE",
                            initialCards = chosen,
                            config = cfg,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel,
                            prebuiltQueue = chosen
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startKeepGoingBacklogSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startWeakestCardsSession(
        config: StudySessionConfig = StudySessionConfig(
            roundSize = appSettings.defaultRoundSize.value.takeIf { it > 0 } ?: 10,
            filterMode = StudyFilterMode.WEAK_LAPSES,
            directAnswerMode = appSettings.defaultDirectMode.value
        )
    ) {
        if (isLaunchingSession) return
        isLaunchingSession = true
        lastSessionLauncher = { startWeakestCardsSession(config) }
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val todayEpochDay = System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY
                val foldersById = FolderHierarchyHelper.byId(repository.getAllFolders().map { it.toHierarchyFolder() })
                val decksById = repository.getAllDecks().associateBy { it.id }
                val folderIdsByDeck = repository.getAllFolderDeckCrossRefs().groupBy({ it.deckId }, { it.folderId })

                val activeCards = repository.getAllCardsWithOptions().filter { cwo ->
                    val deck = decksById[cwo.card.deckId]
                    deck == null || !FolderHierarchyHelper.isDeckEffectivelyPaused(
                        deck = deck,
                        linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                        foldersById = foldersById,
                        todayEpochDay = todayEpochDay
                    )
                }
                val weakConfig = config.copy(filterMode = StudyFilterMode.WEAK_LAPSES)
                val queue = StudySessionEngine.buildInitialQueue(activeCards, weakConfig)
                if (queue.isNotEmpty()) {
                    attachSessionPersistence(
                        StudySessionEngine(
                            repository = repository,
                            sourceName = "Weakest Concepts",
                            sourceType = "WEAK_SPOTS",
                            initialCards = activeCards,
                            config = weakConfig,
                            rolloverHour = roll,
                            leechThreshold = leech,
                            startingLevel = startLevel
                        )
                    )
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.startWeakestCardsSession", t)
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun startMissedReviewSession(
        missedCards: List<CardWithOptions>,
        sourceName: String = "Missed Review",
        directAnswerMode: Boolean = appSettings.defaultDirectMode.value
    ) {
        if (isLaunchingSession || missedCards.isEmpty()) return
        isLaunchingSession = true
        val reviewConfig = StudySessionConfig(
            roundSize = null,
            filterMode = StudyFilterMode.ALL_DUE_FIRST,
            directAnswerMode = directAnswerMode
        )
        lastSessionLauncher = { startMissedReviewSession(missedCards, sourceName, directAnswerMode) }
        try {
            val (roll, leech, startLevel) = currentEngineParams()
            attachSessionPersistence(
                StudySessionEngine(
                    repository = repository,
                    sourceName = sourceName,
                    sourceType = "MISSED_REVIEW",
                    initialCards = missedCards,
                    config = reviewConfig,
                    rolloverHour = roll,
                    leechThreshold = leech,
                    startingLevel = startLevel
                )
            )
        } finally {
            isLaunchingSession = false
        }
    }

    fun resumeSavedSession() {
        val snap = inProgressSessionStore.snapshot.value ?: inProgressSessionStore.reload() ?: return
        if (isLaunchingSession) return
        isLaunchingSession = true
        viewModelScope.launch {
            try {
                val (roll, leech, startLevel) = currentEngineParams()
                val liveById = repository.getAllCardsWithOptions().associateBy { it.card.id }
                val restored = StudySessionEngine.fromSnapshot(
                    repository = repository,
                    snapshot = snap,
                    liveCardsById = liveById,
                    rolloverHour = roll,
                    leechThreshold = leech,
                    startingLevel = startLevel
                )
                if (restored != null) {
                    attachSessionPersistence(restored)
                } else {
                    inProgressSessionStore.clear()
                }
            } finally {
                isLaunchingSession = false
            }
        }
    }

    fun discardResumableSession() {
        inProgressSessionStore.clear()
    }

    fun flushActiveSessionSnapshot() {
        val engine = _activeStudyEngine.value
        if (engine != null && !engine.isSessionFinished.value) {
            inProgressSessionStore.save(engine.exportSnapshot())
        }
        val stState = _activeStationSession.value
        if (stState != null && stState.phase == StationSessionPhase.PERFORM) {
            viewModelScope.launch {
                repository.upsertStationDraft(
                    caseId = stState.stationWithConcepts.station.caseId,
                    supportMode = stState.supportMode,
                    sectionAnswers = stState.sectionAnswers,
                    remainingSeconds = stState.remainingSec,
                    twistShown = stState.twistTriggered
                )
            }
        }
    }

    fun requestExitStudySession() {
        val engine = _activeStudyEngine.value ?: return
        if (engine.isSessionFinished.value) {
            exitStudySession()
        } else {
            flushActiveSessionSnapshot()
            _showStudyExitConfirmation.value = true
        }
    }

    fun dismissStudyExitConfirmation() {
        _showStudyExitConfirmation.value = false
    }

    fun confirmSaveAndExitStudySession() {
        flushActiveSessionSnapshot()
        _showStudyExitConfirmation.value = false
        exitStudySession(clearSavedSnapshot = false)
    }

    fun exitStudySession(toLibrary: Boolean = false, clearSavedSnapshot: Boolean = false) {
        if (clearSavedSnapshot || _activeStudyEngine.value?.isSessionFinished?.value == true) {
            inProgressSessionStore.clear()
        }
        _showStudyExitConfirmation.value = false
        _activeStudyEngine.value = null
        _selectedDeck.value = null
        _selectedFolder.value = null
        _isShowingSettings.value = false
        _currentTab.value = if (toLibrary) AppTab.DECKS else AppTab.HOME
    }

    fun restartStudySession() {
        _activeStudyEngine.value ?: return
        inProgressSessionStore.clear()
        val relauncher = lastSessionLauncher
        if (relauncher != null) {
            relauncher()
            return
        }
        when {
            _selectedDeck.value != null -> startDeckSession(_selectedDeck.value!!)
            _selectedFolder.value != null -> startFolderSession(_selectedFolder.value!!)
            else -> startRandomSession()
        }
    }

    // -------------------------------------------------------------
    // Offline Progress & Library Backup / Transfer
    // -------------------------------------------------------------
    suspend fun generateFullBackupJson(): String {
        val bundle = repository.exportFullBackup(appSettings.exportSnapshot())
        appSettings.markBackupCompleted()
        return BackupTransferSerializer.encodeJson(bundle, pretty = true)
    }

    suspend fun generateFullTransferCode(): String {
        val bundle = repository.exportFullBackup(appSettings.exportSnapshot())
        appSettings.markBackupCompleted()
        return BackupTransferSerializer.encodeTransferCode(bundle)
    }

    suspend fun exportSingleDeckJson(deckId: Long): String? {
        val bundle = repository.exportSingleDeckBackup(deckId) ?: return null
        return BackupTransferSerializer.encodeJson(bundle, pretty = true)
    }

    suspend fun exportSingleDeckCode(deckId: Long): String? {
        val bundle = repository.exportSingleDeckBackup(deckId) ?: return null
        return BackupTransferSerializer.encodeTransferCode(bundle)
    }

    fun previewBackupInput(rawInput: String): Result<Pair<BackupBundle, BackupPreview>> {
        return BackupTransferSerializer.decodeAuto(rawInput)
    }

    suspend fun previewBackupUri(uri: Uri): Result<Pair<BackupBundle, BackupPreview>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val contentResolver = getApplication<Application>().contentResolver
                val text = contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                } ?: throw IllegalArgumentException("Could not open selected file.")
                BackupTransferSerializer.decodeAuto(text).getOrThrow()
            }
        }

    suspend fun commitBackupImport(
        bundle: BackupBundle,
        replaceAll: Boolean
    ): ImportBackupResult {
        return repository.importBackup(
            bundle = bundle,
            replaceAll = replaceAll,
            applySettings = { snapshot ->
                appSettings.applySnapshot(snapshot)
                SoundEffects.setVolume(snapshot.chimeVolume)
                SoundEffects.setPreset(CorrectSoundPreset.fromId(snapshot.correctSoundId))
            }
        )
    }

    // -------------------------------------------------------------
    // CSV & Text Export Helpers
    // -------------------------------------------------------------
    fun sanitizeCsvFilename(deckName: String): String = CsvExporter.sanitizeFilename(deckName)

    private suspend fun buildDeckFolderPathMap(): Map<Long, String> {
        val folders = repository.getAllFolders()
        val hById = FolderHierarchyHelper.byId(folders.map { it.toHierarchyFolder() })
        val crossRefs = repository.getAllFolderDeckCrossRefs()
        return crossRefs.mapNotNull { ref ->
            val path = FolderHierarchyHelper.pathString(ref.folderId, hById)
            if (path.isNotBlank()) ref.deckId to path else null
        }.toMap()
    }

    suspend fun buildDeckCsvContent(deckId: Long): String {
        val cards = repository.getCardsWithOptionsForDeck(deckId)
        val paths = buildDeckFolderPathMap()
        return CsvExporter.exportCardsToCsv(cards, folderPathByDeckId = paths)
    }

    suspend fun buildAllDecksCsvContent(): String {
        val cards = repository.getAllCardsWithOptions()
        val paths = buildDeckFolderPathMap()
        return CsvExporter.exportCardsToCsv(cards, folderPathByDeckId = paths)
    }

    suspend fun writeCsvToUri(uri: Uri, csvContent: String): Boolean = writeTextToUri(uri, csvContent)

    suspend fun writeTextToUri(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val contentResolver = getApplication<Application>().contentResolver
            contentResolver.openOutputStream(uri)?.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            } ?: return@withContext false
            true
        } catch (e: Exception) {
            ErrorLogStore.record(getApplication(), "MainViewModel.writeTextToUri", e)
            false
        }
    }

    // -------------------------------------------------------------
    // CSV Import from System File Picker (Direct + Dry-Run Preview)
    // -------------------------------------------------------------
    fun handleCsvUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        prepareCardCsvImportPreview(uris, destinationFolderId = null)
    }

    fun prepareCardCsvImportPreview(uris: List<Uri>, destinationFolderId: Long? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val rawFiles = readRawCardCsvFiles(uris)
                pendingCardCsvRawFiles = rawFiles
                val folders = repository.getAllFolders()
                val decks = repository.getAllDecks()
                val crossRefs = repository.getAllFolderDeckCrossRefs()
                _pendingCardCsvPreview.value = CsvImporter.analyzeCardCsvFiles(
                    rawFiles = rawFiles,
                    destinationFolderId = destinationFolderId,
                    existingFolders = folders,
                    existingDecks = decks,
                    existingCrossRefs = crossRefs
                )
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.prepareCardCsvImportPreview", t)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun changeCardCsvPreviewDestination(newFolderId: Long?) {
        val rawFiles = pendingCardCsvRawFiles
        if (rawFiles.isEmpty()) return
        viewModelScope.launch {
            val folders = repository.getAllFolders()
            val decks = repository.getAllDecks()
            val crossRefs = repository.getAllFolderDeckCrossRefs()
            _pendingCardCsvPreview.value = CsvImporter.analyzeCardCsvFiles(
                rawFiles = rawFiles,
                destinationFolderId = newFolderId,
                existingFolders = folders,
                existingDecks = decks,
                existingCrossRefs = crossRefs
            )
        }
    }

    fun confirmCardCsvPreviewImport() {
        val preview = _pendingCardCsvPreview.value ?: return
        _pendingCardCsvPreview.value = null
        pendingCardCsvRawFiles = emptyList()
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val results = repository.commitCardCsvPreview(preview)
                _importResults.value = results
                if (results.sumOf { it.importedCardsCount } > 0) {
                    appSettings.markPostImportBackupPending()
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.confirmCardCsvPreviewImport", t)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun dismissCardCsvPreview() {
        _pendingCardCsvPreview.value = null
        pendingCardCsvRawFiles = emptyList()
    }

    private suspend fun readRawCardCsvFiles(uris: List<Uri>): List<CardCsvRawFile> = withContext(Dispatchers.IO) {
        val contentResolver = getApplication<Application>().contentResolver
        uris.map { uri ->
            var fileName = "Imported_Deck.csv"
            runCatching {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                }
            }
            try {
                val content = contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                if (content == null) {
                    CardCsvRawFile(uri.toString(), fileName, null, "Could not open file.")
                } else {
                    CardCsvRawFile(uri.toString(), fileName, content, null)
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.readRawCardCsvFiles", t)
                CardCsvRawFile(uri.toString(), fileName, null, t.message ?: "Failed to read file.")
            }
        }
    }

    // -------------------------------------------------------------
    // Station Mode Controller (Offline 5-Min OSCE Recall)
    // -------------------------------------------------------------
    fun openStationsHub() {
        _isShowingSettings.value = false
        _selectedDeck.value = null
        _currentTab.value = AppTab.STATIONS
    }

    fun closeStationsHub() {
        if (_currentTab.value == AppTab.STATIONS) {
            _currentTab.value = AppTab.HOME
        }
    }

    fun startNextDueStation() {
        viewModelScope.launch {
            val stations = repository.getAllStationsWithConcepts()
            val sFoldersById = FolderHierarchyHelper.byId(
                repository.getAllStationFolders().map { it.toHierarchyFolder() }
            )
            val now = System.currentTimeMillis()
            val next = StationStatsCalculator.pickNextDueStation(
                stations = stations,
                lastCompletedCaseId = lastCompletedStationCaseId,
                nowMillis = now,
                rolloverHour = appSettings.rolloverHour.value,
                stationFoldersById = sFoldersById,
                todayEpochDay = now / AnkiScheduler.MILLIS_PER_DAY
            ) ?: return@launch
            startStationSession(next, resumeDraft = true)
        }
    }

    fun startStationSession(
        stationWithConcepts: StationWithConcepts,
        resumeDraft: Boolean = true,
        initialSupportMode: StationSupportMode = StationSupportMode.STANDARD
    ) {
        viewModelScope.launch {
            val draft = if (resumeDraft) repository.getStationDraft(stationWithConcepts.station.caseId) else null
            if (draft != null) {
                val restoredMode = StationSupportMode.fromId(draft.supportMode)
                val duration = restoredMode.durationSecondsFor(stationWithConcepts.station)
                val restoredAnswers = StationStatsCalculator.decodeStringMap(draft.sectionAnswersJson)
                val keys = if (restoredMode == StationSupportMode.EXAM) {
                    listOf(StationSupportMode.SINGLE_BOX_KEY)
                } else {
                    StationType.sectionsFor(stationWithConcepts.station)
                }
                val normalizedAnswers = keys.associateWith { restoredAnswers[it].orEmpty() }

                _activeStationSession.value = StationSessionUiState(
                    stationWithConcepts = stationWithConcepts,
                    phase = StationSessionPhase.PERFORM,
                    supportMode = restoredMode,
                    briefRemainingSec = 0,
                    totalDurationSec = duration,
                    remainingSec = draft.remainingSeconds.coerceIn(0, duration),
                    isTimerLocked = draft.remainingSeconds <= 0,
                    oneMinuteWarningShown = draft.remainingSeconds <= 60,
                    twistTriggered = draft.twistTriggered,
                    sectionAnswers = normalizedAnswers
                )
                _showStationExitConfirmation.value = false
                startStationTicker()
            } else {
                val duration = initialSupportMode.durationSecondsFor(stationWithConcepts.station)
                val keys = if (initialSupportMode == StationSupportMode.EXAM) {
                    listOf(StationSupportMode.SINGLE_BOX_KEY)
                } else {
                    StationType.sectionsFor(stationWithConcepts.station)
                }
                _activeStationSession.value = StationSessionUiState(
                    stationWithConcepts = stationWithConcepts,
                    phase = StationSessionPhase.BRIEF,
                    supportMode = initialSupportMode,
                    briefRemainingSec = 60,
                    totalDurationSec = duration,
                    remainingSec = duration,
                    sectionAnswers = keys.associateWith { "" }
                )
                _showStationExitConfirmation.value = false
                startStationTicker()
            }
        }
    }

    fun selectStationSupportMode(mode: StationSupportMode) {
        val current = _activeStationSession.value ?: return
        if (current.phase != StationSessionPhase.BRIEF) return
        val newDuration = mode.durationSecondsFor(current.stationWithConcepts.station)
        val keys = if (mode == StationSupportMode.EXAM) {
            listOf(StationSupportMode.SINGLE_BOX_KEY)
        } else {
            StationType.sectionsFor(current.stationWithConcepts.station)
        }
        _activeStationSession.value = current.copy(
            supportMode = mode,
            totalDurationSec = newDuration,
            remainingSec = newDuration,
            sectionAnswers = keys.associateWith { "" }
        )
    }

    fun beginPerformFromBrief() {
        val current = _activeStationSession.value ?: return
        if (current.phase != StationSessionPhase.BRIEF) return
        _activeStationSession.value = current.copy(
            phase = StationSessionPhase.PERFORM,
            briefRemainingSec = 0
        )
        startStationTicker()
    }

    fun updateStationSectionAnswer(sectionKey: String, text: String) {
        val current = _activeStationSession.value ?: return
        if (current.phase != StationSessionPhase.PERFORM || current.isTimerLocked) return
        val updatedMap = current.sectionAnswers.toMutableMap().apply {
            this[sectionKey] = text
        }
        _activeStationSession.value = current.copy(sectionAnswers = updatedMap)

        stationDraftSaveJob?.cancel()
        stationDraftSaveJob = viewModelScope.launch {
            delay(450L)
            val snap = _activeStationSession.value ?: return@launch
            if (snap.phase == StationSessionPhase.PERFORM) {
                repository.upsertStationDraft(
                    caseId = snap.stationWithConcepts.station.caseId,
                    supportMode = snap.supportMode,
                    sectionAnswers = snap.sectionAnswers,
                    remainingSeconds = snap.remainingSec,
                    twistShown = snap.twistTriggered
                )
            }
        }
    }

    fun finishPerformEarly() {
        val current = _activeStationSession.value ?: return
        if (current.phase != StationSessionPhase.PERFORM) return
        stationTimerJob?.cancel()
        stationDraftSaveJob?.cancel()

        viewModelScope.launch {
            val orderedConcepts = current.stationWithConcepts.orderedConcepts()
            val report = StationMatcher.analyze(
                concepts = orderedConcepts,
                sectionAnswers = current.sectionAnswers
            )
            val preConfirmed = report.conceptResults.associate {
                it.concept.conceptId to it.suggestedState
            }

            // Resolve linked QuizForge cards for any concept carrying a linkedNodeId
            val allCards = allCardsWithOptions.value.ifEmpty { repository.getAllCardsWithOptions() }
            val resolvedLinks = mutableMapOf<String, CardWithOptions>()
            for (c in orderedConcepts) {
                val link = c.linkedNodeId.trim()
                if (link.isNotBlank()) {
                    val match = allCards.firstOrNull { card ->
                        card.card.question.contains(link, ignoreCase = true) ||
                            (card.card.explanation?.contains(link, ignoreCase = true) == true) ||
                            card.options.any { o -> o.text.contains(link, ignoreCase = true) }
                    }
                    if (match != null) {
                        resolvedLinks[c.conceptId] = match
                    }
                }
            }

            _activeStationSession.value = current.copy(
                phase = StationSessionPhase.REVEAL,
                matchReport = report,
                confirmedStates = preConfirmed,
                resolvedDecideCards = resolvedLinks
            )
        }
    }

    fun cycleConceptConfirmedState(conceptId: String) {
        val current = _activeStationSession.value ?: return
        val existing = current.confirmedStates[conceptId] ?: ConceptMatchState.NOT_FOUND
        val updated = current.confirmedStates.toMutableMap().apply {
            this[conceptId] = existing.nextCycled()
        }
        _activeStationSession.value = current.copy(confirmedStates = updated)
    }

    fun setConceptConfirmedState(conceptId: String, state: ConceptMatchState) {
        val current = _activeStationSession.value ?: return
        val updated = current.confirmedStates.toMutableMap().apply {
            this[conceptId] = state
        }
        _activeStationSession.value = current.copy(confirmedStates = updated)
    }

    fun proceedFromReveal() {
        val current = _activeStationSession.value ?: return
        if (current.phase != StationSessionPhase.REVEAL) return
        val linkedMisses = current.confirmedMissedLinkedConcepts()
        if (linkedMisses.isNotEmpty()) {
            _activeStationSession.value = current.copy(phase = StationSessionPhase.DECIDE)
        } else {
            proceedToDebrief()
        }
    }

    fun selectDecideOption(conceptId: String, optionId: Long, isMulti: Boolean) {
        val current = _activeStationSession.value ?: return
        if (conceptId in current.submittedDecideConceptIds) return
        val existing = current.selectedDecideOptions[conceptId].orEmpty()
        val updated = if (isMulti) {
            if (optionId in existing) existing - optionId else existing + optionId
        } else {
            setOf(optionId)
        }
        _activeStationSession.value = current.copy(
            selectedDecideOptions = current.selectedDecideOptions + (conceptId to updated)
        )
    }

    fun submitDecideConceptAnswer(conceptId: String) {
        val current = _activeStationSession.value ?: return
        val card = current.resolvedDecideCards[conceptId] ?: return
        val picked = current.selectedDecideOptions[conceptId].orEmpty()
        if (picked.isEmpty()) return
        _activeStationSession.value = current.copy(
            submittedDecideConceptIds = current.submittedDecideConceptIds + conceptId
        )
        val correctIds = card.options.filter { it.isCorrect }.map { it.id }.toSet()
        if (picked == correctIds) {
            SoundEffects.playCorrectChime(getApplication())
        }
    }

    fun proceedToDebrief() {
        val current = _activeStationSession.value ?: return
        val score = current.evaluateCurrentScore(
            passThreshold = stationPassThreshold.value,
            borderlineThreshold = stationBorderlineThreshold.value
        )
        _activeStationSession.value = current.copy(
            phase = StationSessionPhase.DEBRIEF,
            selectedRating = score.suggestedRating
        )
    }

    fun setDebriefRating(rating: AnkiRating) {
        val current = _activeStationSession.value ?: return
        _activeStationSession.value = current.copy(selectedRating = rating)
    }

    fun setCreateMissCardsOnDebrief(enabled: Boolean) {
        val current = _activeStationSession.value ?: return
        _activeStationSession.value = current.copy(createMissCardsOnDebrief = enabled)
    }

    fun commitStationDebrief() {
        val current = _activeStationSession.value ?: return
        if (current.isSubmittingDebrief || current.phase != StationSessionPhase.DEBRIEF) return
        _activeStationSession.value = current.copy(isSubmittingDebrief = true)

        viewModelScope.launch {
            try {
                val outcome = repository.completeStationDebrief(
                    stationWithConcepts = current.stationWithConcepts,
                    supportMode = current.supportMode,
                    sectionAnswers = current.sectionAnswers,
                    confirmedStates = current.confirmedStates,
                    rating = current.selectedRating,
                    elapsedSeconds = current.elapsedSeconds,
                    passThreshold = stationPassThreshold.value,
                    borderlineThreshold = stationBorderlineThreshold.value,
                    rolloverHour = appSettings.rolloverHour.value,
                    createMissCards = current.createMissCardsOnDebrief
                )
                lastCompletedStationCaseId = current.stationWithConcepts.station.caseId
                _activeStationSession.value = current.copy(
                    phase = StationSessionPhase.COMPLETED,
                    isSubmittingDebrief = false,
                    debriefOutcome = outcome
                )
            } catch (e: Exception) {
                e.printStackTrace()
                _activeStationSession.value = current.copy(isSubmittingDebrief = false)
            }
        }
    }

    fun requestExitStationSession() {
        val current = _activeStationSession.value ?: return
        when (current.phase) {
            StationSessionPhase.BRIEF, StationSessionPhase.COMPLETED -> exitStationSessionDirectly()
            else -> _showStationExitConfirmation.value = true
        }
    }

    fun dismissStationExitConfirmation() {
        _showStationExitConfirmation.value = false
    }

    fun confirmSaveDraftAndExitStation() {
        val current = _activeStationSession.value
        stationTimerJob?.cancel()
        stationDraftSaveJob?.cancel()
        _showStationExitConfirmation.value = false
        viewModelScope.launch {
            if (current != null && (current.phase == StationSessionPhase.PERFORM || current.phase == StationSessionPhase.REVEAL)) {
                repository.upsertStationDraft(
                    caseId = current.stationWithConcepts.station.caseId,
                    supportMode = current.supportMode,
                    sectionAnswers = current.sectionAnswers,
                    remainingSeconds = current.remainingSec,
                    twistShown = current.twistTriggered
                )
            }
            _activeStationSession.value = null
        }
    }

    fun exitStationSessionDirectly(discardDraft: Boolean = false) {
        val caseId = _activeStationSession.value?.stationWithConcepts?.station?.caseId
        stationTimerJob?.cancel()
        stationDraftSaveJob?.cancel()
        _showStationExitConfirmation.value = false
        _activeStationSession.value = null
        if (discardDraft && caseId != null) {
            viewModelScope.launch {
                repository.deleteStationDraft(caseId)
            }
        }
    }

    fun deleteStationDraft(caseId: String) {
        viewModelScope.launch {
            repository.deleteStationDraft(caseId)
        }
    }

    private fun startStationTicker() {
        stationTimerJob?.cancel()
        stationTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeStationSession.value ?: break
                when (current.phase) {
                    StationSessionPhase.BRIEF -> {
                        val nextBrief = current.briefRemainingSec - 1
                        if (nextBrief <= 0) {
                            _activeStationSession.value = current.copy(
                                phase = StationSessionPhase.PERFORM,
                                briefRemainingSec = 0
                            )
                        } else {
                            _activeStationSession.value = current.copy(briefRemainingSec = nextBrief)
                        }
                    }
                    StationSessionPhase.PERFORM -> {
                        if (current.isTimerLocked) break
                        val nextRem = (current.remainingSec - 1).coerceAtLeast(0)
                        val elapsed = current.totalDurationSec - nextRem
                        val warningNow = nextRem in 1..60
                        val shouldChime = warningNow && !current.oneMinuteWarningShown && appSettings.chimeVolume.value > 0f
                        if (shouldChime) {
                            SoundEffects.playCorrectChime(getApplication())
                        }

                        val station = current.stationWithConcepts.station
                        val twistActive = current.supportMode == StationSupportMode.PRESSURE &&
                            !station.twistText.isNullOrBlank() &&
                            elapsed >= station.twistTimeSec

                        val lockedNow = nextRem <= 0
                        _activeStationSession.value = current.copy(
                            remainingSec = nextRem,
                            oneMinuteWarningShown = current.oneMinuteWarningShown || warningNow,
                            twistTriggered = current.twistTriggered || twistActive,
                            isTimerLocked = lockedNow
                        )
                        if (lockedNow) {
                            repository.upsertStationDraft(
                                caseId = station.caseId,
                                supportMode = current.supportMode,
                                sectionAnswers = current.sectionAnswers,
                                remainingSeconds = 0,
                                twistShown = current.twistTriggered || twistActive
                            )
                            break
                        }
                    }
                    else -> break
                }
            }
        }
    }

    fun importStationCsvUris(uris: List<Uri>, destinationFolderId: Long? = null) {
        if (uris.isEmpty()) return
        prepareStationCsvImportPreview(uris, destinationFolderId)
    }

    fun prepareStationCsvImportPreview(uris: List<Uri>, destinationFolderId: Long? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val rawFiles = readRawStationCsvFiles(uris)
                pendingStationCsvRawFiles = rawFiles
                val folders = repository.getAllStationFolders()
                val stations = repository.getAllStationsWithConcepts().map { it.station }
                val cardTexts = repository.getAllCardsWithOptions().map { it.card.question }
                _pendingStationCsvPreview.value = StationCsvParser.analyzeStationCsvFiles(
                    rawFiles = rawFiles,
                    destinationFolderId = destinationFolderId,
                    existingFolders = folders,
                    existingStations = stations,
                    existingCardTexts = cardTexts
                )
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.prepareStationCsvImportPreview", t)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun changeStationCsvPreviewDestination(newFolderId: Long?) {
        val rawFiles = pendingStationCsvRawFiles
        if (rawFiles.isEmpty()) return
        viewModelScope.launch {
            val folders = repository.getAllStationFolders()
            val stations = repository.getAllStationsWithConcepts().map { it.station }
            val cardTexts = repository.getAllCardsWithOptions().map { it.card.question }
            _pendingStationCsvPreview.value = StationCsvParser.analyzeStationCsvFiles(
                rawFiles = rawFiles,
                destinationFolderId = newFolderId,
                existingFolders = folders,
                existingStations = stations,
                existingCardTexts = cardTexts
            )
        }
    }

    fun confirmStationCsvPreviewImport() {
        val preview = _pendingStationCsvPreview.value ?: return
        _pendingStationCsvPreview.value = null
        pendingStationCsvRawFiles = emptyList()
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val report = repository.commitStationCsvPreview(preview)
                _stationCsvImportReport.value = report
                if (report.stationsImported > 0 || report.stationsUpdated > 0) {
                    appSettings.markPostImportBackupPending()
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.confirmStationCsvPreviewImport", t)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun dismissStationCsvPreview() {
        _pendingStationCsvPreview.value = null
        pendingStationCsvRawFiles = emptyList()
    }

    private suspend fun readRawStationCsvFiles(uris: List<Uri>): List<StationCsvRawFile> = withContext(Dispatchers.IO) {
        val contentResolver = getApplication<Application>().contentResolver
        uris.map { uri ->
            var fileName = "stations.csv"
            runCatching {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                }
            }
            try {
                val content = contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                if (content == null) {
                    StationCsvRawFile(uri.toString(), fileName, null, "Could not open file.")
                } else {
                    StationCsvRawFile(uri.toString(), fileName, content, null)
                }
            } catch (t: Throwable) {
                ErrorLogStore.record(getApplication(), "MainViewModel.readRawStationCsvFiles", t)
                StationCsvRawFile(uri.toString(), fileName, null, t.message ?: "Failed to read file.")
            }
        }
    }

    fun clearStationCsvImportReport() {
        _stationCsvImportReport.value = null
    }

    suspend fun buildStationsCsvContent(): String {
        val stations = repository.getAllStationsWithConcepts().map { it.station }
        val hFolders = FolderHierarchyHelper.byId(repository.getAllStationFolders().map { it.toHierarchyFolder() })
        val pathMap = stations.mapNotNull { st ->
            val p = FolderHierarchyHelper.pathString(st.folderId, hFolders)
            if (p.isNotBlank()) st.caseId to p else null
        }.toMap()
        return StationCsvParser.exportStationsToCsv(stations, folderPathByCaseId = pathMap)
    }

    suspend fun buildStationConceptsCsvContent(): String {
        val list = repository.getAllStationsWithConcepts().flatMap { it.orderedConcepts() }
        return StationCsvParser.exportConceptsToCsv(list)
    }

    fun saveStationAndConcepts(station: StationEntity, concepts: List<StationConceptEntity>) {
        viewModelScope.launch {
            runCatching {
                repository.saveStationAndConcepts(station, concepts)
            }.onFailure { t ->
                ErrorLogStore.record(getApplication(), "MainViewModel.saveStationAndConcepts", t)
            }
        }
    }

    fun deleteStation(caseId: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteStation(caseId)
            }.onFailure { t ->
                ErrorLogStore.record(getApplication(), "MainViewModel.deleteStation", t)
            }
        }
    }
}
