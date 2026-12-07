package com.example.domain.study

import com.example.data.local.InProgressSessionSnapshot
import com.example.data.local.SavedSlotState
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.fsrs.AnkiRating
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.gamification.GamificationEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class StudySessionEngine(
    private val repository: QuizForgeRepository,
    private val sourceName: String,
    private val sourceType: String, // "DECK", "FOLDER", "RANDOM", "DUE_QUEUE", "WEAK_SPOTS", "MISSED_REVIEW"
    initialCards: List<CardWithOptions>,
    val config: StudySessionConfig = StudySessionConfig(),
    private val rolloverHour: Int = 4,
    private val leechThreshold: Int = 8,
    startingLevel: Int = 1,
    prebuiltQueue: List<CardWithOptions>? = null,
    val sessionId: String = UUID.randomUUID().toString(),
    private val restoredSnapshot: InProgressSessionSnapshot? = null
) {
    // 1. Prepare queue according to filter mode, round size, and suspended status
    private val activeQueue: MutableList<CardWithOptions> =
        (prebuiltQueue?.filter { !it.card.isSuspended }
            ?: buildInitialQueue(initialCards, config)).toMutableList()

    private val initialQueueSnapshot: List<CardWithOptions> =
        if (restoredSnapshot != null) {
            activeQueue.take(restoredSnapshot.originalTotal.coerceIn(1, activeQueue.size.coerceAtLeast(1)))
        } else {
            activeQueue.toList()
        }
    private val originalTotal =
        restoredSnapshot?.originalTotal?.coerceIn(1, activeQueue.size.coerceAtLeast(1))
            ?: activeQueue.size
    private var currentQueueIndex = 0
    private var furthestActiveIndex = 0
    private var lastNavigationDirection = 1
    private var slotLoadedAtMs = System.currentTimeMillis()
    private var questionStartTimeMs = slotLoadedAtMs
    private var preRevealDurationMs = 0L

    // Backtracking & Anki rating state per slot index
    private val historyStates = mutableMapOf<Int, CurrentQuestionState>()
    private val readOnlyPastIndices = mutableSetOf<Int>()
    private val preRatingSnapshots = mutableMapOf<Int, CardWithOptions>()
    private val committedRatingsByIndex = mutableMapOf<Int, AnkiRating>()
    private val committedPassedByIndex = mutableMapOf<Int, Boolean>()
    private val reQueuedSlots = mutableMapOf<Int, Long>()

    // Outcome tracking
    private val firstAttemptSuccessCardIds = mutableSetOf<Long>()
    private val correctedCardIds = mutableSetOf<Long>()
    private val failedCardIds = mutableSetOf<Long>()
    private val everIncorrectCardIds = mutableSetOf<Long>()
    private val firstPassSelectedOptionIdsByCardId = mutableMapOf<Long, Set<Long>>()
    private var sessionTotalXp = 0
    private val unlockedTrophiesInSession = mutableListOf<TrophyEntity>()
    private var leveledUpInSession = false
    private var latestLevel = startingLevel.coerceAtLeast(1)

    private val _currentQuestionState = MutableStateFlow<CurrentQuestionState?>(null)
    val currentQuestionState: StateFlow<CurrentQuestionState?> = _currentQuestionState.asStateFlow()

    private val _isSessionFinished = MutableStateFlow(false)
    val isSessionFinished: StateFlow<Boolean> = _isSessionFinished.asStateFlow()

    private val _sessionOutcome = MutableStateFlow<SessionOutcome?>(null)
    val sessionOutcome: StateFlow<SessionOutcome?> = _sessionOutcome.asStateFlow()

    var onSnapshotChanged: ((InProgressSessionSnapshot) -> Unit)? = null
    var onSessionCompleted: ((String) -> Unit)? = null
    @Volatile
    private var completionRecordJob: Job? = null

    suspend fun awaitCompletionRecord() {
        completionRecordJob?.join()
    }

    val isRestoredSession: Boolean get() = restoredSnapshot != null
    val currentSessionXp: Int get() = sessionTotalXp
    val initialAwardedSlotTokens: Set<String>
        get() = historyStates.entries
            .filter { it.value.awardedXp > 0 }
            .map { (idx, st) -> "${idx + 1}_${st.cardWithOptions.card.id}" }
            .toSet()

    val totalQueueSize: Int get() = activeQueue.size
    val currentProgressIndex: Int get() = (currentQueueIndex + 1).coerceAtMost(activeQueue.size)
    val furthestProgressIndexZeroBased: Int get() = furthestActiveIndex.coerceAtMost((activeQueue.size - 1).coerceAtLeast(0))
    val isLargeSessionHeaderBackEnabled: Boolean get() = activeQueue.size > 30 || furthestActiveIndex > 30
    val minHeaderBackIndex: Int get() = (furthestActiveIndex - 20).coerceAtLeast(0)

    init {
        if (restoredSnapshot != null) {
            restoreFromSnapshot(restoredSnapshot)
        } else {
            loadQuestionAtCurrentIndex()
        }
    }

    private fun publishState(state: CurrentQuestionState) {
        _currentQuestionState.value = state
        if (!_isSessionFinished.value) {
            onSnapshotChanged?.invoke(exportSnapshot())
        }
    }

    private fun loadQuestionAtCurrentIndex() {
        if (currentQueueIndex >= activeQueue.size) {
            finishSession()
            return
        }

        val canHeaderBack = isLargeSessionHeaderBackEnabled && currentQueueIndex > minHeaderBackIndex
        val cached = historyStates[currentQueueIndex]
        if (cached != null) {
            val isPast = currentQueueIndex < furthestActiveIndex
            val restored = cached.copy(
                isReviewingPastCard = isPast,
                isReadOnlyPastInspection = isPast && (currentQueueIndex in readOnlyPastIndices),
                canGoPrevious = currentQueueIndex > 0,
                canStepBackHeaderArrow = canHeaderBack,
                canGoNextToCurrent = isPast,
                navigationDirection = lastNavigationDirection
            )
            historyStates[currentQueueIndex] = restored
            publishState(restored)
            return
        }

        val card = activeQueue[currentQueueIndex]
        val randomizedDisplayOptions = card.options
            .shuffled()
            .mapIndexed { index, optionEntity ->
                DisplayOption(displayIndex = index, optionEntity = optionEntity)
            }

        val initialPhase = if (config.directAnswerMode) {
            QuestionPhase.ANSWERING
        } else {
            QuestionPhase.AWAITING_REVEAL
        }

        slotLoadedAtMs = System.currentTimeMillis()
        questionStartTimeMs = slotLoadedAtMs
        preRevealDurationMs = 0L
        val state = CurrentQuestionState(
            cardWithOptions = card,
            displayOptions = randomizedDisplayOptions,
            phase = initialPhase,
            isDueAtStart = card.isDueAt(questionStartTimeMs, rolloverHour),
            isReviewingPastCard = false,
            isReadOnlyPastInspection = false,
            canGoPrevious = currentQueueIndex > 0,
            canStepBackHeaderArrow = canHeaderBack,
            canGoNextToCurrent = false,
            navigationDirection = lastNavigationDirection
        )
        historyStates[currentQueueIndex] = state
        publishState(state)
    }

    fun revealAnswers() {
        val current = _currentQuestionState.value ?: return
        if (current.isReviewingPastCard) return
        if (current.phase == QuestionPhase.AWAITING_REVEAL) {
            val now = System.currentTimeMillis()
            preRevealDurationMs = (now - slotLoadedAtMs).coerceAtLeast(0L)
            questionStartTimeMs = now
            val updated = current.copy(phase = QuestionPhase.ANSWERING)
            historyStates[currentQueueIndex] = updated
            publishState(updated)
        }
    }

    /**
     * Handles user tapping an option. Ignored on already-completed or past revisited cards.
     */
    suspend fun onOptionSelected(optionId: Long) {
        val current = _currentQuestionState.value ?: return
        if (current.isReviewingPastCard || current.phase != QuestionPhase.ANSWERING) return

        val clickedOption = current.cardWithOptions.options.find { it.id == optionId } ?: return
        val cardId = current.cardWithOptions.card.id
        if (currentQueueIndex < originalTotal) {
            firstPassSelectedOptionIdsByCardId[cardId] = current.selectedOptionIds + clickedOption.id
        }

        if (current.isSingleChoice) {
            handleSingleChoiceSelection(current, clickedOption, cardId)
        } else {
            handleMultiChoiceSelection(current, clickedOption, cardId)
        }
    }

    /**
     * Applies or overrides the Anki rating (Again / Hard / Good / Easy) on the currently displayed
     * completed card (including when revisiting a past card via Previous).
     */
    suspend fun rateCurrentCard(rating: AnkiRating) {
        val current = _currentQuestionState.value ?: return
        if (!current.isCompleted) return

        val snapshot = preRatingSnapshots[currentQueueIndex] ?: current.cardWithOptions
        val now = System.currentTimeMillis()
        val previousRating = committedRatingsByIndex[currentQueueIndex]
        val isFirstCommit = previousRating == null
        val previousCountedAsLapse = previousRating == AnkiRating.AGAIN &&
            snapshot.card.queueState == com.example.data.local.entities.CardEntity.QUEUE_REVIEW
        val passed = committedPassedByIndex[currentQueueIndex]
            ?: (current.phase != QuestionPhase.COMPLETED_WRONG)

        val result = AnkiScheduler.applyAnkiReview(
            cardWithOptions = snapshot,
            rating = rating,
            leechThreshold = leechThreshold,
            now = now,
            rolloverHour = rolloverHour
        )
        val studyDay = AnkiScheduler.currentStudyDay(now, rolloverHour)
        repository.applyAnkiCardSchedule(
            result = result,
            studyDay = studyDay,
            isFirstCommitForSlot = isFirstCommit,
            previousCountedAsLapse = previousCountedAsLapse,
            passed = passed
        )
        committedRatingsByIndex[currentQueueIndex] = rating

        val updatedCardWithOptions = snapshot.copy(
            card = result.updatedCard,
            options = result.updatedOptions
        )

        if (result.isIntraSessionRequeue && !reQueuedSlots.containsKey(currentQueueIndex)) {
            activeQueue.add(updatedCardWithOptions)
            reQueuedSlots[currentQueueIndex] = updatedCardWithOptions.card.id
        } else if (!result.isIntraSessionRequeue && reQueuedSlots.containsKey(currentQueueIndex)) {
            val queuedCardId = reQueuedSlots.remove(currentQueueIndex)
            if (queuedCardId != null) {
                val minUnvisited = maxOf(currentQueueIndex + 1, furthestActiveIndex)
                for (idx in activeQueue.lastIndex downTo minUnvisited) {
                    if (activeQueue[idx].card.id == queuedCardId && !historyStates.containsKey(idx)) {
                        activeQueue.removeAt(idx)
                        break
                    }
                }
            }
        }

        val updatedState = current.copy(
            cardWithOptions = updatedCardWithOptions,
            selectedAnkiRating = rating
        )
        historyStates[currentQueueIndex] = updatedState
        publishState(updatedState)
    }

    /**
     * Advance forward (commits pending suggested rating if needed, or walks forward through
     * previously completed history until reaching the furthest active slot).
     */
    fun nextQuestion() {
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        currentQueueIndex++
        lastNavigationDirection = 1
        if (currentQueueIndex > furthestActiveIndex) {
            furthestActiveIndex = currentQueueIndex
        }
        loadQuestionAtCurrentIndex()
    }

    /**
     * Step backward via header arrow (only enabled on >30-card sessions, max 20 steps back).
     * Opens past card in read-only inspection mode first until "Undo my rating" is tapped.
     */
    fun goBackWithHeaderArrow() {
        if (!isLargeSessionHeaderBackEnabled) return
        if (currentQueueIndex <= minHeaderBackIndex) return
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        val target = currentQueueIndex - 1
        readOnlyPastIndices.add(target)
        currentQueueIndex = target
        lastNavigationDirection = -1
        loadQuestionAtCurrentIndex()
    }

    /**
     * Unlocks rating changes on a past card opened via the header back-arrow.
     */
    fun unlockPastCardRating() {
        readOnlyPastIndices.remove(currentQueueIndex)
        val current = _currentQuestionState.value ?: return
        if (current.isReadOnlyPastInspection) {
            val unlocked = current.copy(isReadOnlyPastInspection = false)
            historyStates[currentQueueIndex] = unlocked
            publishState(unlocked)
        }
    }

    /**
     * Step backward to inspect a completed question, its choices/explanation, or update its Anki rating.
     * Does not re-award XP or modify streaks.
     */
    fun goToPreviousQuestion() {
        if (currentQueueIndex <= 0) return
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        currentQueueIndex--
        lastNavigationDirection = -1
        loadQuestionAtCurrentIndex()
    }

    /**
     * Jump directly to any previously reached/completed question bubble (up to furthestActiveIndex).
     * Does not re-award XP or modify streaks.
     */
    fun jumpToQuestion(targetIndex: Int) {
        val maxTarget = furthestActiveIndex.coerceAtMost(activeQueue.lastIndex)
        if (targetIndex !in 0..maxTarget) return
        if (targetIndex == currentQueueIndex) return
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        readOnlyPastIndices.remove(targetIndex)
        lastNavigationDirection = if (targetIndex > currentQueueIndex) 1 else -1
        currentQueueIndex = targetIndex
        loadQuestionAtCurrentIndex()
    }

    /**
     * Jump straight back to the furthest active question after reviewing earlier cards.
     */
    fun jumpToCurrentQuestion() {
        if (currentQueueIndex >= furthestActiveIndex) return
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        currentQueueIndex = furthestActiveIndex
        lastNavigationDirection = 1
        loadQuestionAtCurrentIndex()
    }

    /**
     * Suspends the current card in Room so it stays out of future due queues and removes any
     * remaining uncompleted instances from this session.
     */
    suspend fun suspendCurrentCard() {
        val current = _currentQuestionState.value ?: return
        val cardId = current.cardWithOptions.card.id
        repository.setCardSuspended(cardId, true)

        // Remove any future unvisited slots for this same card
        for (idx in activeQueue.lastIndex downTo currentQueueIndex + 1) {
            if (activeQueue[idx].card.id == cardId && idx >= furthestActiveIndex) {
                activeQueue.removeAt(idx)
            }
        }

        if (!current.isCompleted && !current.isReviewingPastCard) {
            removeCurrentCardFromSession()
        } else {
            val updatedCard = current.cardWithOptions.copy(
                card = current.cardWithOptions.card.copy(isSuspended = true)
            )
            if (currentQueueIndex < activeQueue.size) {
                activeQueue[currentQueueIndex] = updatedCard
            }
            val updatedState = current.copy(cardWithOptions = updatedCard)
            historyStates[currentQueueIndex] = updatedState
            publishState(updatedState)
        }
    }

    /**
     * Toggles the bookmark/flag state on the current card and keeps session caches in sync.
     */
    suspend fun toggleFlagCurrentCard() {
        val current = _currentQuestionState.value ?: return
        val cardId = current.cardWithOptions.card.id
        val newFlagged = !current.cardWithOptions.card.isFlagged
        repository.setCardFlagged(cardId, newFlagged)

        for (i in activeQueue.indices) {
            if (activeQueue[i].card.id == cardId) {
                activeQueue[i] = activeQueue[i].copy(
                    card = activeQueue[i].card.copy(isFlagged = newFlagged)
                )
            }
        }
        preRatingSnapshots.entries.forEach { (idx, snap) ->
            if (snap.card.id == cardId) {
                preRatingSnapshots[idx] = snap.copy(
                    card = snap.card.copy(isFlagged = newFlagged)
                )
            }
        }
        historyStates.entries.forEach { (idx, hist) ->
            if (hist.cardWithOptions.card.id == cardId) {
                historyStates[idx] = hist.copy(
                    cardWithOptions = hist.cardWithOptions.copy(
                        card = hist.cardWithOptions.card.copy(isFlagged = newFlagged)
                    )
                )
            }
        }

        val updatedState = historyStates[currentQueueIndex] ?: current.copy(
            cardWithOptions = current.cardWithOptions.copy(
                card = current.cardWithOptions.card.copy(isFlagged = newFlagged)
            )
        )
        publishState(updatedState)
    }

    /**
     * Allows user to edit or delete a card while in a session.
     */
    fun removeCurrentCardFromSession() {
        if (currentQueueIndex < activeQueue.size) {
            activeQueue.removeAt(currentQueueIndex)
            shiftSlotMapsAfterRemoval(currentQueueIndex)
            furthestActiveIndex = furthestActiveIndex
                .coerceAtMost((activeQueue.size - 1).coerceAtLeast(0))
            if (currentQueueIndex > furthestActiveIndex && activeQueue.isNotEmpty()) {
                currentQueueIndex = furthestActiveIndex
            }
            loadQuestionAtCurrentIndex()
        }
    }

    /**
     * Allows updating the current card and its options in-place while in an active session.
     */
    fun updateCurrentCardInSession(updatedCard: CardWithOptions) {
        if (currentQueueIndex < activeQueue.size) {
            activeQueue[currentQueueIndex] = updatedCard
            val current = _currentQuestionState.value
            if (current != null && current.isCompleted) {
                preRatingSnapshots[currentQueueIndex] = updatedCard
                val updatedDisplay = current.displayOptions.map { disp ->
                    val freshOpt = updatedCard.options.find { it.id == disp.id } ?: disp.optionEntity
                    disp.copy(optionEntity = freshOpt)
                }
                val refreshed = current.copy(
                    cardWithOptions = updatedCard,
                    displayOptions = updatedDisplay
                )
                historyStates[currentQueueIndex] = refreshed
                publishState(refreshed)
            } else {
                historyStates.remove(currentQueueIndex)
                loadQuestionAtCurrentIndex()
            }
        }
    }

    private fun shiftSlotMapsAfterRemoval(removedIndex: Int) {
        fun <T> shiftMap(source: MutableMap<Int, T>) {
            val shifted = source.entries
                .filter { it.key != removedIndex }
                .associate { (k, v) -> (if (k > removedIndex) k - 1 else k) to v }
            source.clear()
            source.putAll(shifted)
        }
        shiftMap(historyStates)
        shiftMap(preRatingSnapshots)
        shiftMap(committedRatingsByIndex)
        shiftMap(committedPassedByIndex)
        shiftMap(reQueuedSlots)
    }

    companion object {
        fun filterCards(
            cards: List<CardWithOptions>,
            filterMode: StudyFilterMode
        ): List<CardWithOptions> {
            val active = cards.filter { !it.card.isSuspended }
            val dueCards = active.filter { it.isDue }
            val nonDueCards = active.filter { !it.isDue }
            return when (filterMode) {
                StudyFilterMode.ALL_DUE_FIRST -> dueCards + nonDueCards
                StudyFilterMode.DUE_ONLY -> dueCards
                StudyFilterMode.WEAK_LAPSES -> active
                    .filter { it.totalLapses > 0 }
                    .sortedWith(
                        compareByDescending<CardWithOptions> { it.totalLapses }
                            .thenBy { it.effectiveDueDate }
                    )
                StudyFilterMode.FLAGGED -> {
                    val flagged = active.filter { it.card.isFlagged }
                    flagged.filter { it.isDue } + flagged.filter { !it.isDue }
                }
            }
        }

        fun buildInitialQueue(
            cards: List<CardWithOptions>,
            config: StudySessionConfig
        ): List<CardWithOptions> {
            val filtered = filterCards(cards, config.filterMode)
            val limit = config.roundSize?.takeIf { it > 0 }
            return if (limit != null) filtered.take(limit) else filtered
        }

        fun fromSnapshot(
            repository: QuizForgeRepository,
            snapshot: InProgressSessionSnapshot,
            liveCardsById: Map<Long, CardWithOptions>,
            rolloverHour: Int,
            leechThreshold: Int,
            startingLevel: Int
        ): StudySessionEngine? {
            val rebuiltQueue = snapshot.queueCardIds.mapNotNull { id ->
                liveCardsById[id]?.takeIf { !it.card.isSuspended }
            }
            if (rebuiltQueue.isEmpty()) return null
            return StudySessionEngine(
                repository = repository,
                sourceName = snapshot.sourceName,
                sourceType = snapshot.sourceType,
                initialCards = rebuiltQueue,
                config = snapshot.config,
                rolloverHour = rolloverHour,
                leechThreshold = leechThreshold,
                startingLevel = startingLevel,
                prebuiltQueue = rebuiltQueue,
                sessionId = snapshot.sessionId,
                restoredSnapshot = snapshot
            )
        }
    }

    fun exportSnapshot(): InProgressSessionSnapshot {
        _currentQuestionState.value?.let { historyStates[currentQueueIndex] = it }
        val savedSlots = historyStates.mapValues { (_, st) ->
            SavedSlotState(
                displayOptionIds = st.displayOptions.map { it.id },
                selectedOptionIds = st.selectedOptionIds,
                incorrectAttemptsCount = st.incorrectAttemptsCount,
                phase = st.phase,
                awardedXp = st.awardedXp,
                explanationMessage = st.explanationMessage,
                isDueAtStart = st.isDueAtStart,
                selectedAnkiRating = st.selectedAnkiRating,
                suggestedAnkiRating = st.suggestedAnkiRating,
                autoRatingReason = st.autoRatingReason
            )
        }
        return InProgressSessionSnapshot(
            sessionId = sessionId,
            sourceName = sourceName,
            sourceType = sourceType,
            savedAtMs = System.currentTimeMillis(),
            config = config,
            queueCardIds = activeQueue.map { it.card.id },
            originalTotal = originalTotal,
            currentQueueIndex = currentQueueIndex.coerceIn(0, (activeQueue.size - 1).coerceAtLeast(0)),
            furthestActiveIndex = furthestActiveIndex.coerceIn(0, (activeQueue.size - 1).coerceAtLeast(0)),
            sessionTotalXp = sessionTotalXp,
            latestLevel = latestLevel,
            leveledUpInSession = leveledUpInSession,
            firstAttemptSuccessCardIds = firstAttemptSuccessCardIds.toSet(),
            correctedCardIds = correctedCardIds.toSet(),
            failedCardIds = failedCardIds.toSet(),
            everIncorrectCardIds = everIncorrectCardIds.toSet(),
            firstPassSelectedOptionIdsByCardId = firstPassSelectedOptionIdsByCardId.mapValues { it.value.toSet() },
            committedRatingsByIndex = committedRatingsByIndex.toMap(),
            committedPassedByIndex = committedPassedByIndex.toMap(),
            reQueuedSlots = reQueuedSlots.toMap(),
            slotStates = savedSlots
        )
    }

    private fun restoreFromSnapshot(snapshot: InProgressSessionSnapshot) {
        if (activeQueue.isEmpty()) {
            finishSession()
            return
        }
        val maxValidIdx = activeQueue.lastIndex
        currentQueueIndex = snapshot.currentQueueIndex.coerceIn(0, maxValidIdx)
        furthestActiveIndex = snapshot.furthestActiveIndex.coerceIn(currentQueueIndex, maxValidIdx)
        sessionTotalXp = snapshot.sessionTotalXp
        latestLevel = maxOf(latestLevel, snapshot.latestLevel)
        leveledUpInSession = snapshot.leveledUpInSession

        firstAttemptSuccessCardIds.addAll(snapshot.firstAttemptSuccessCardIds)
        correctedCardIds.addAll(snapshot.correctedCardIds)
        failedCardIds.addAll(snapshot.failedCardIds)
        everIncorrectCardIds.addAll(snapshot.everIncorrectCardIds)
        firstPassSelectedOptionIdsByCardId.putAll(snapshot.firstPassSelectedOptionIdsByCardId)
        committedRatingsByIndex.putAll(snapshot.committedRatingsByIndex.filterKeys { it in 0..maxValidIdx })
        committedPassedByIndex.putAll(snapshot.committedPassedByIndex.filterKeys { it in 0..maxValidIdx })
        reQueuedSlots.putAll(snapshot.reQueuedSlots.filterKeys { it in 0..maxValidIdx })

        val now = System.currentTimeMillis()
        snapshot.slotStates.forEach { (idx, saved) ->
            if (idx !in 0..maxValidIdx) return@forEach
            val card = activeQueue[idx]
            val optionById = card.options.associateBy { it.id }
            val orderedOptions = buildList {
                saved.displayOptionIds.forEach { optId ->
                    optionById[optId]?.let { add(it) }
                }
                card.options.forEach { opt ->
                    if (none { it.id == opt.id }) add(opt)
                }
            }
            val displayOptions = orderedOptions.mapIndexed { dispIdx, opt ->
                DisplayOption(displayIndex = dispIdx, optionEntity = opt)
            }
            val validSelected = saved.selectedOptionIds.filter { optionById.containsKey(it) }.toSet()
            val isCompletedPhase = saved.phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                saved.phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
                saved.phase == QuestionPhase.COMPLETED_WRONG
            val previews = if (isCompletedPhase) {
                AnkiScheduler.previewIntervals(card, now = now, rolloverHour = rolloverHour)
            } else {
                emptyMap()
            }
            if (isCompletedPhase) {
                preRatingSnapshots[idx] = card
            }
            val isPast = idx < furthestActiveIndex
            historyStates[idx] = CurrentQuestionState(
                cardWithOptions = card,
                displayOptions = displayOptions,
                phase = saved.phase,
                selectedOptionIds = validSelected,
                incorrectAttemptsCount = saved.incorrectAttemptsCount,
                isDueAtStart = saved.isDueAtStart,
                awardedXp = saved.awardedXp,
                explanationMessage = saved.explanationMessage,
                ratingPreviews = previews,
                selectedAnkiRating = saved.selectedAnkiRating,
                suggestedAnkiRating = saved.suggestedAnkiRating,
                autoRatingReason = saved.autoRatingReason,
                isReviewingPastCard = isPast,
                canGoPrevious = idx > 0,
                canGoNextToCurrent = isPast,
                navigationDirection = 1
            )
        }
        loadQuestionAtCurrentIndex()
    }

    private suspend fun handleSingleChoiceSelection(
        current: CurrentQuestionState,
        clickedOption: OptionEntity,
        cardId: Long
    ) {
        val newSelected = current.selectedOptionIds + clickedOption.id
        val profile = repository.getOrCreateUserProfile()

        if (clickedOption.isCorrect) {
            val isFirstAttempt = (current.incorrectAttemptsCount == 0)
            val xpResult = GamificationEngine.calculateXp(
                isFirstAttemptSuccess = isFirstAttempt,
                isSecondAttemptSuccess = !isFirstAttempt,
                currentCorrectStreak = profile.currentCorrectStreak,
                isDueReview = current.isDueAtStart
            )
            sessionTotalXp += xpResult.totalXpAwarded

            val (updatedProfile, newTrophies) = repository.recordQuestionOutcome(
                xpAwarded = xpResult.totalXpAwarded,
                isFirstAttemptSuccess = isFirstAttempt,
                isCorrectedSecondAttempt = !isFirstAttempt,
                isUltimatelyWrong = false
            )

            if (updatedProfile.currentLevel > latestLevel) {
                leveledUpInSession = true
                latestLevel = updatedProfile.currentLevel
            } else {
                latestLevel = maxOf(latestLevel, updatedProfile.currentLevel)
            }
            unlockedTrophiesInSession.addAll(newTrophies)

            if (isFirstAttempt) {
                firstAttemptSuccessCardIds.add(cardId)
            } else {
                correctedCardIds.add(cardId)
            }

            val nextPhase = if (isFirstAttempt) {
                QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT
            } else {
                QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT
            }

            finalizeCompletedSlot(
                current = current,
                newSelected = newSelected,
                nextPhase = nextPhase,
                awardedXp = xpResult.totalXpAwarded,
                incorrectCount = current.incorrectAttemptsCount,
                explanationMessage = current.explanationMessage,
                isFirstAttemptClean = isFirstAttempt,
                isSecondAttemptClean = !isFirstAttempt
            )
        } else {
            everIncorrectCardIds.add(cardId)
            if (current.incorrectAttemptsCount == 0) {
                repository.recordQuestionOutcome(
                    xpAwarded = 0,
                    isFirstAttemptSuccess = false,
                    isCorrectedSecondAttempt = false,
                    isUltimatelyWrong = false
                )
                val updated = current.copy(
                    selectedOptionIds = newSelected,
                    incorrectAttemptsCount = 1,
                    explanationMessage = "Incorrect. Try once more!"
                )
                historyStates[currentQueueIndex] = updated
                publishState(updated)
            } else {
                failedCardIds.add(cardId)
                repository.recordQuestionOutcome(
                    xpAwarded = 0,
                    isFirstAttemptSuccess = false,
                    isCorrectedSecondAttempt = false,
                    isUltimatelyWrong = true
                )

                activeQueue.add(current.cardWithOptions)
                reQueuedSlots[currentQueueIndex] = current.cardWithOptions.card.id

                finalizeCompletedSlot(
                    current = current,
                    newSelected = newSelected,
                    nextPhase = QuestionPhase.COMPLETED_WRONG,
                    awardedXp = 0,
                    incorrectCount = 2,
                    explanationMessage = "Incorrect. Added to the end of the session.",
                    isFirstAttemptClean = false,
                    isSecondAttemptClean = false
                )
            }
        }
    }

    private suspend fun handleMultiChoiceSelection(
        current: CurrentQuestionState,
        clickedOption: OptionEntity,
        cardId: Long
    ) {
        val newSelected = current.selectedOptionIds + clickedOption.id
        val profile = repository.getOrCreateUserProfile()

        if (clickedOption.isCorrect) {
            val allCorrectFound = newSelected.containsAll(current.correctOptionIds)
            if (allCorrectFound) {
                val isFirstAttemptClean = (current.incorrectAttemptsCount == 0)
                val xpResult = GamificationEngine.calculateXp(
                    isFirstAttemptSuccess = isFirstAttemptClean,
                    isSecondAttemptSuccess = !isFirstAttemptClean,
                    currentCorrectStreak = profile.currentCorrectStreak,
                    isDueReview = current.isDueAtStart
                )
                sessionTotalXp += xpResult.totalXpAwarded

                val (updatedProfile, newTrophies) = repository.recordQuestionOutcome(
                    xpAwarded = xpResult.totalXpAwarded,
                    isFirstAttemptSuccess = isFirstAttemptClean,
                    isCorrectedSecondAttempt = !isFirstAttemptClean,
                    isUltimatelyWrong = false
                )

                if (updatedProfile.currentLevel > latestLevel) {
                    leveledUpInSession = true
                    latestLevel = updatedProfile.currentLevel
                } else {
                    latestLevel = maxOf(latestLevel, updatedProfile.currentLevel)
                }
                unlockedTrophiesInSession.addAll(newTrophies)

                if (isFirstAttemptClean) {
                    firstAttemptSuccessCardIds.add(cardId)
                } else {
                    correctedCardIds.add(cardId)
                }

                val nextPhase = if (isFirstAttemptClean) {
                    QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT
                } else {
                    QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT
                }

                finalizeCompletedSlot(
                    current = current,
                    newSelected = newSelected,
                    nextPhase = nextPhase,
                    awardedXp = xpResult.totalXpAwarded,
                    incorrectCount = current.incorrectAttemptsCount,
                    explanationMessage = current.explanationMessage,
                    isFirstAttemptClean = isFirstAttemptClean,
                    isSecondAttemptClean = !isFirstAttemptClean
                )
            } else {
                val updated = current.copy(
                    selectedOptionIds = newSelected,
                    explanationMessage = "Correct option! Select all remaining correct options."
                )
                historyStates[currentQueueIndex] = updated
                publishState(updated)
            }
        } else {
            everIncorrectCardIds.add(cardId)
            if (current.incorrectAttemptsCount == 0) {
                repository.recordQuestionOutcome(
                    xpAwarded = 0,
                    isFirstAttemptSuccess = false,
                    isCorrectedSecondAttempt = false,
                    isUltimatelyWrong = false
                )
                val updated = current.copy(
                    selectedOptionIds = newSelected,
                    incorrectAttemptsCount = 1,
                    explanationMessage = "Incorrect selection. You have one more opportunity to find the remaining answers."
                )
                historyStates[currentQueueIndex] = updated
                publishState(updated)
            } else {
                failedCardIds.add(cardId)
                repository.recordQuestionOutcome(
                    xpAwarded = 0,
                    isFirstAttemptSuccess = false,
                    isCorrectedSecondAttempt = false,
                    isUltimatelyWrong = true
                )

                activeQueue.add(current.cardWithOptions)
                reQueuedSlots[currentQueueIndex] = current.cardWithOptions.card.id

                finalizeCompletedSlot(
                    current = current,
                    newSelected = newSelected,
                    nextPhase = QuestionPhase.COMPLETED_WRONG,
                    awardedXp = 0,
                    incorrectCount = 2,
                    explanationMessage = "Second mistake. Added to the end of the session.",
                    isFirstAttemptClean = false,
                    isSecondAttemptClean = false
                )
            }
        }
    }

    private suspend fun finalizeCompletedSlot(
        current: CurrentQuestionState,
        newSelected: Set<Long>,
        nextPhase: QuestionPhase,
        awardedXp: Int,
        incorrectCount: Int,
        explanationMessage: String?,
        isFirstAttemptClean: Boolean,
        isSecondAttemptClean: Boolean
    ) {
        repository.applyFsrsReview(current.cardWithOptions, newSelected)
        val dbSnapshot = repository.getCardWithOptions(current.cardWithOptions.card.id)
        val postFsrsSnapshot = if (
            dbSnapshot != null &&
            dbSnapshot.card.question == current.cardWithOptions.card.question
        ) {
            dbSnapshot
        } else {
            current.cardWithOptions
        }
        preRatingSnapshots[currentQueueIndex] = postFsrsSnapshot

        val now = System.currentTimeMillis()
        val elapsedMs = (now - questionStartTimeMs).coerceAtLeast(1L)
        val autoDecision = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = isFirstAttemptClean,
            isSecondTryCorrect = isSecondAttemptClean,
            elapsedMs = elapsedMs,
            isDirectAnswerMode = config.directAnswerMode,
            preRevealThinkMs = preRevealDurationMs
        )
        val suggested = autoDecision.rating
        val previews = AnkiScheduler.previewIntervals(
            cardWithOptions = postFsrsSnapshot,
            now = now,
            rolloverHour = rolloverHour
        )
        val passed = nextPhase != QuestionPhase.COMPLETED_WRONG
        committedPassedByIndex[currentQueueIndex] = passed
        committedRatingsByIndex[currentQueueIndex] = suggested

        val scheduleResult = AnkiScheduler.applyAnkiReview(
            cardWithOptions = postFsrsSnapshot,
            rating = suggested,
            leechThreshold = leechThreshold,
            now = now,
            rolloverHour = rolloverHour
        ).let { rawRes ->
            val updatedOutcomes = AnkiScheduler.appendRecentOutcome(
                existing = rawRes.updatedCard.recentOutcomes,
                passed = passed
            )
            rawRes.copy(updatedCard = rawRes.updatedCard.copy(recentOutcomes = updatedOutcomes))
        }
        val studyDay = AnkiScheduler.currentStudyDay(now, rolloverHour)
        repository.applyAnkiCardSchedule(
            result = scheduleResult,
            studyDay = studyDay,
            isFirstCommitForSlot = true,
            previousCountedAsLapse = false,
            passed = passed
        )

        val scheduledCard = postFsrsSnapshot.copy(
            card = scheduleResult.updatedCard,
            options = scheduleResult.updatedOptions
        )
        if (scheduleResult.isIntraSessionRequeue && !reQueuedSlots.containsKey(currentQueueIndex)) {
            activeQueue.add(scheduledCard)
            reQueuedSlots[currentQueueIndex] = scheduledCard.card.id
        }
        val completedState = current.copy(
            cardWithOptions = scheduledCard,
            selectedOptionIds = newSelected,
            incorrectAttemptsCount = incorrectCount,
            phase = nextPhase,
            awardedXp = awardedXp,
            explanationMessage = explanationMessage,
            ratingPreviews = previews,
            selectedAnkiRating = suggested,
            suggestedAnkiRating = suggested,
            autoRatingReason = autoDecision.reason
        )
        historyStates[currentQueueIndex] = completedState
        publishState(completedState)
    }

    private fun finishSession() {
        _isSessionFinished.value = true
        onSessionCompleted?.invoke(sessionId)
        val cleanSuccessIds = firstAttemptSuccessCardIds - everIncorrectCardIds
        val questionsRight = cleanSuccessIds.size.coerceAtMost(originalTotal)
        val questionsWrong = (originalTotal - questionsRight).coerceAtLeast(0)

        val missedCards = initialQueueSnapshot.filter { card ->
            val cid = card.card.id
            cid !in cleanSuccessIds && (cid in everIncorrectCardIds || cid in failedCardIds)
        }
        val questionBreakdowns = initialQueueSnapshot.map { card ->
            val cid = card.card.id
            val isClean = cid in cleanSuccessIds
            val isCorrected = !isClean && cid in correctedCardIds
            SessionQuestionBreakdownItem(
                cardWithOptions = card,
                wasCorrectFirstAttempt = isClean,
                wasCorrectedSecondAttempt = isCorrected,
                selectedOptionIds = firstPassSelectedOptionIdsByCardId[cid].orEmpty()
            )
        }

        val outcome = SessionOutcome(
            totalOriginalQuestions = originalTotal,
            questionsRight = questionsRight,
            questionsWrong = questionsWrong,
            totalXpGained = sessionTotalXp,
            newTrophiesUnlocked = unlockedTrophiesInSession.distinctBy { it.id },
            isLevelUp = leveledUpInSession,
            newLevel = latestLevel,
            missedCards = missedCards,
            questionBreakdowns = questionBreakdowns,
            appliedConfig = config
        )
        _sessionOutcome.value = outcome

        completionRecordJob = CoroutineScope(Dispatchers.IO).launch {
            repository.recordSessionCompletion(
                sourceType = sourceType,
                sourceName = sourceName,
                questionsAttempted = originalTotal,
                questionsCorrect = questionsRight,
                questionsWrong = questionsWrong,
                xpGained = sessionTotalXp
            )
        }
    }
}
