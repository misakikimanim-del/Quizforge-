package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.models.formatLastDoneTime
import com.example.domain.gamification.GamificationEngine
import com.example.domain.study.CurrentQuestionState
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionEngine
import com.example.ui.components.FlyingXpChipOverlay
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.InSessionComboBanner
import com.example.ui.components.QuestionTagRow
import com.example.ui.components.StudyAnsweringFeedbackStrip
import com.example.ui.components.StudyComboStreakChip
import com.example.ui.components.StudyCompletionFeedbackDock
import com.example.ui.components.StudyEdgeGlowOverlay
import com.example.ui.components.StudyFeedbackTone
import com.example.ui.components.StudyOptionCard
import com.example.ui.components.StudyRemainingPill
import com.example.ui.components.StudyRevealBottomBar
import com.example.ui.components.StudySegmentedProgressBar
import com.example.ui.components.StudySessionXpChip
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalStudyTextScale
import com.example.ui.theme.StudyTextScale
import com.example.ui.util.ForgeHaptics
import com.example.ui.util.SoundEffects
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QuestionSlotKey(
    val progressIndex: Int,
    val cardId: Long
)

private data class AnsweringStripSpec(
    val visible: Boolean,
    val tone: StudyFeedbackTone,
    val message: String
)

private fun deriveAnsweringStrip(state: CurrentQuestionState): AnsweringStripSpec {
    if (state.phase != QuestionPhase.ANSWERING) {
        return AnsweringStripSpec(visible = false, tone = StudyFeedbackTone.INFO, message = "")
    }
    if (state.selectedOptionIds.isEmpty()) {
        return AnsweringStripSpec(visible = false, tone = StudyFeedbackTone.INFO, message = "")
    }

    val isPositiveMultiPick = state.explanationMessage == "Correct option! Select all remaining correct options."
    if (isPositiveMultiPick) {
        val foundCorrect = state.selectedOptionIds.count { it in state.correctOptionIds }
        val remaining = (state.correctOptionIds.size - foundCorrect).coerceAtLeast(1)
        val msg = if (remaining == 1) {
            "Nice! 1 more correct answer to go."
        } else {
            "Nice! $remaining more correct answers to go."
        }
        return AnsweringStripSpec(visible = true, tone = StudyFeedbackTone.SUCCESS, message = msg)
    }

    if (state.incorrectAttemptsCount == 1) {
        val msg = if (state.isSingleChoice) {
            "Not quite — take another look and try once more."
        } else {
            "Not quite — 1 try left to find the remaining answers."
        }
        return AnsweringStripSpec(visible = true, tone = StudyFeedbackTone.TRY_AGAIN, message = msg)
    }

    return AnsweringStripSpec(visible = false, tone = StudyFeedbackTone.INFO, message = "")
}

@Composable
fun StudySessionScreen(
    engine: StudySessionEngine,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val palette = ForgeTheme.palette
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val studyTextScale = LocalStudyTextScale.current
    val textScaleMultiplier = studyTextScale.multiplier

    LaunchedEffect(Unit) {
        SoundEffects.init(context)
    }

    val currentQuestionState by engine.currentQuestionState.collectAsState()
    val isSessionFinished by engine.isSessionFinished.collectAsState()
    val sessionOutcome by engine.sessionOutcome.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val showExitConfirmation by viewModel.showStudyExitConfirmation.collectAsState()

    val engineKey = System.identityHashCode(engine)
    var lastChimedSlotToken by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableStateOf<String?>(
            if (engine.isRestoredSession && engine.currentQuestionState.value?.isCompleted == true) {
                "${engine.currentProgressIndex}_${engine.currentQuestionState.value?.cardWithOptions?.card?.id}"
            } else {
                null
            }
        )
    }

    // Play chime ONLY once when a card transitions into completed correct in the active slot
    LaunchedEffect(
        engine.currentProgressIndex,
        currentQuestionState?.cardWithOptions?.card?.id,
        currentQuestionState?.phase,
        currentQuestionState?.isReviewingPastCard
    ) {
        val st = currentQuestionState ?: return@LaunchedEffect
        val phase = st.phase
        val slotToken = "${engine.currentProgressIndex}_${st.cardWithOptions.card.id}"
        if (!st.isReviewingPastCard &&
            (phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT) &&
            lastChimedSlotToken != slotToken
        ) {
            lastChimedSlotToken = slotToken
            SoundEffects.playCorrectChime(context)
        }
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditCardDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Session XP counter derived reliably from awardedXp completion events without double counting
    var runningSessionXp by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableIntStateOf(engine.currentSessionXp)
    }
    var displayedSessionXp by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableIntStateOf(engine.currentSessionXp)
    }
    var awardedSlotTokens by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableStateOf<List<String>>(engine.initialAwardedSlotTokens.toList())
    }

    // Track re-queued segment indices & count for segmented progress bar
    var lastTrackedQueueSize by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableIntStateOf(engine.totalQueueSize)
    }
    var requeuedIndicesList by rememberSaveable(inputs = arrayOf(engineKey)) {
        mutableStateOf<List<Int>>(emptyList())
    }
    var requeuedCount by rememberSaveable(inputs = arrayOf(engineKey)) { mutableIntStateOf(0) }
    var requeuedSlotTokens by rememberSaveable(inputs = arrayOf(engineKey)) { mutableStateOf<List<String>>(emptyList()) }

    // Snapshot streak before option selection so multiplier breakdown chips match StudySessionEngine exactly
    var streakAtQuestionStart by remember(engine) { mutableIntStateOf(userProfile?.currentCorrectStreak ?: 0) }

    // Visual effects coordination state (edge glow + flying +XP chip)
    var edgeGlowKey by remember(engine) { mutableIntStateOf(0) }
    var edgeGlowIsSuccess by remember(engine) { mutableStateOf(true) }
    var previousIncorrectCount by remember(engine) { mutableIntStateOf(0) }
    var previousPhaseForGlow by remember(engine) { mutableStateOf<QuestionPhase?>(null) }

    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var xpHeaderCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var xpDockOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var xpFlightId by remember(engine) { mutableIntStateOf(0) }
    var flyingXpAmount by remember(engine) { mutableIntStateOf(0) }

    // Start-of-session streak snapshot (captured once before any question mutates Room DB)
    var sessionStartCaptured by rememberSaveable(inputs = arrayOf(engineKey)) { mutableStateOf(false) }
    var initialDailyStreak by rememberSaveable(inputs = arrayOf(engineKey)) { mutableIntStateOf(0) }
    var initialLastActiveDay by rememberSaveable(inputs = arrayOf(engineKey)) { mutableLongStateOf(0L) }

    // Non-blocking in-session combo multiplier tier-up banner state (survives rotation without replay)
    var lastObservedStreakForBanner by rememberSaveable(inputs = arrayOf(engineKey)) { mutableIntStateOf(-1) }
    var comboBannerSeq by rememberSaveable(inputs = arrayOf(engineKey)) { mutableIntStateOf(0) }
    var lastShownBannerSeq by rememberSaveable(inputs = arrayOf(engineKey)) { mutableIntStateOf(0) }
    var comboBannerTitle by rememberSaveable(inputs = arrayOf(engineKey)) { mutableStateOf("") }
    var comboBannerSubtitle by rememberSaveable(inputs = arrayOf(engineKey)) { mutableStateOf("") }
    var comboBannerMultiplier by rememberSaveable(inputs = arrayOf(engineKey)) { mutableDoubleStateOf(1.0) }
    var showComboTierBanner by remember { mutableStateOf(false) }

    LaunchedEffect(engineKey, userProfile) {
        val profile = userProfile ?: return@LaunchedEffect
        if (!sessionStartCaptured) {
            initialDailyStreak = profile.dailyStreak
            initialLastActiveDay = profile.lastActiveEpochDay
            sessionStartCaptured = true
        }
        val newStreak = profile.currentCorrectStreak
        if (lastObservedStreakForBanner < 0) {
            lastObservedStreakForBanner = newStreak
        } else if (newStreak != lastObservedStreakForBanner) {
            val prevMult = GamificationEngine.getStreakMultiplier(lastObservedStreakForBanner)
            val newMult = GamificationEngine.getStreakMultiplier(newStreak)
            lastObservedStreakForBanner = newStreak
            if (newStreak > 0 && newMult > prevMult && newMult >= 1.5 && !(isSessionFinished && sessionOutcome != null)) {
                val (title, subtitle) = when {
                    newMult >= 6.0 -> "UNSTOPPABLE 6x!" to "$newStreak streak"
                    newMult >= 3.0 -> "3x HOT STREAK!" to "$newStreak in a row"
                    newMult >= 2.0 -> "ON FIRE 2x!" to "$newStreak in a row"
                    else -> "1.5x COMBO!" to "$newStreak in a row"
                }
                comboBannerTitle = title
                comboBannerSubtitle = subtitle
                comboBannerMultiplier = newMult
                comboBannerSeq++
            }
        }
    }

    LaunchedEffect(comboBannerSeq) {
        if (comboBannerSeq > lastShownBannerSeq) {
            lastShownBannerSeq = comboBannerSeq
            showComboTierBanner = true
            delay(if (reducedMotion) 900L else 1000L)
            showComboTierBanner = false
        }
    }

    val currentDailyStreak = userProfile?.dailyStreak ?: initialDailyStreak
    val currentLastActiveDay = userProfile?.lastActiveEpochDay ?: initialLastActiveDay
    val didDailyStreakIncreaseToday = sessionStartCaptured &&
        currentDailyStreak > 0 &&
        (currentDailyStreak > initialDailyStreak || currentLastActiveDay != initialLastActiveDay)

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.exitStudySession() },
        screenTag = "study_session"
    ) {
    ForgeScreenBackground(modifier = modifier) {
        AnimatedContent(
            targetState = isSessionFinished && sessionOutcome != null,
            transitionSpec = {
                val dur = if (reducedMotion) ForgeMotion.DurationReducedFade else ForgeMotion.DurationMedium
                fadeIn(tween(dur, easing = ForgeMotion.EasingStandard)) togetherWith
                    fadeOut(tween(dur, easing = ForgeMotion.EasingStandard))
            },
            label = "StudyToSummaryCrossfade"
        ) { showingSummary ->
            val outcome = sessionOutcome
            if (showingSummary && outcome != null) {
                SessionSummaryScreen(
                    outcome = outcome,
                    onExitSession = { viewModel.exitStudySession() },
                    onNewSession = { viewModel.restartStudySession() },
                    onReviewMissed = { missedCards ->
                        viewModel.startMissedReviewSession(
                            missedCards = missedCards,
                            sourceName = "Missed Review"
                        )
                    },
                    sessionKey = engineKey,
                    currentTotalXp = userProfile?.totalXp ?: outcome.totalXpGained.toLong(),
                    dailyStreak = currentDailyStreak,
                    didDailyStreakIncreaseToday = didDailyStreakIncreaseToday
                )
            } else {
                val state = currentQuestionState
                if (state == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .displayCutoutPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading question...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    val isCompleted = state.phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                        state.phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
                        state.phase == QuestionPhase.COMPLETED_WRONG

                    val progressIndex = engine.currentProgressIndex
                    val totalQueueSize = engine.totalQueueSize
                    val currentSlotKey = QuestionSlotKey(
                        progressIndex = progressIndex,
                        cardId = state.cardWithOptions.card.id
                    )

                    // Cache latest state per slot so exiting question card keeps displaying old content cleanly
                    val slotStateCache = remember(engine) { mutableMapOf<QuestionSlotKey, CurrentQuestionState>() }
                    slotStateCache[currentSlotKey] = state

                    // Keep requeued segment indices synchronized whenever queue expands or shrinks
                    LaunchedEffect(totalQueueSize, progressIndex) {
                        if (totalQueueSize > lastTrackedQueueSize) {
                            val newIndices = (lastTrackedQueueSize until totalQueueSize).toList()
                            requeuedIndicesList = (requeuedIndicesList + newIndices).distinct()
                            lastTrackedQueueSize = totalQueueSize
                        } else if (totalQueueSize < lastTrackedQueueSize) {
                            val removedIndex = (progressIndex - 1).coerceAtLeast(0)
                            val delta = lastTrackedQueueSize - totalQueueSize
                            requeuedIndicesList = requeuedIndicesList
                                .filter { it != removedIndex }
                                .map { idx -> if (idx > removedIndex) (idx - delta).coerceAtLeast(0) else idx }
                            lastTrackedQueueSize = totalQueueSize
                        }
                    }

                    val isUntouchedStartState = state.phase == QuestionPhase.AWAITING_REVEAL ||
                        (state.phase == QuestionPhase.ANSWERING &&
                            state.selectedOptionIds.isEmpty() &&
                            state.incorrectAttemptsCount == 0 &&
                            state.awardedXp == 0)

                    var initializedSlotKey by remember(engine) { mutableStateOf<QuestionSlotKey?>(null) }

                    // Keep streak snapshot up-to-date before user starts answering this card (supports Direct Mode too)
                    LaunchedEffect(
                        currentSlotKey,
                        isUntouchedStartState,
                        userProfile?.currentCorrectStreak
                    ) {
                        if (isUntouchedStartState) {
                            userProfile?.currentCorrectStreak?.let { streakAtQuestionStart = it }
                        }
                    }

                    // Coordinate XP landing, flying +XP chip, segment color sweep, and edge glows
                    LaunchedEffect(
                        currentSlotKey,
                        state.phase,
                        state.awardedXp,
                        state.incorrectAttemptsCount,
                        state.isReviewingPastCard
                    ) {
                        val slotToken = "${progressIndex}_${state.cardWithOptions.card.id}"
                        if (initializedSlotKey != currentSlotKey) {
                            initializedSlotKey = currentSlotKey
                            previousIncorrectCount = 0
                            previousPhaseForGlow = null
                        }
                        if (state.isReviewingPastCard) {
                            previousIncorrectCount = state.incorrectAttemptsCount
                            previousPhaseForGlow = state.phase
                            return@LaunchedEffect
                        }
                        if (state.phase == QuestionPhase.AWAITING_REVEAL) {
                            previousIncorrectCount = 0
                        } else if (state.phase == QuestionPhase.ANSWERING) {
                            if (state.incorrectAttemptsCount > previousIncorrectCount) {
                                edgeGlowIsSuccess = false
                                edgeGlowKey++
                            }
                            previousIncorrectCount = state.incorrectAttemptsCount
                        } else if (isCompleted) {
                            val isSuccessOutcome = state.phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                                state.phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT

                            if (previousPhaseForGlow != state.phase || state.incorrectAttemptsCount > previousIncorrectCount) {
                                edgeGlowIsSuccess = isSuccessOutcome
                                edgeGlowKey++
                            }
                            previousIncorrectCount = state.incorrectAttemptsCount

                            if (state.phase == QuestionPhase.COMPLETED_WRONG) {
                                if (!requeuedSlotTokens.contains(slotToken)) {
                                    requeuedSlotTokens = requeuedSlotTokens + slotToken
                                    requeuedCount++
                                }
                            }

                            if (state.awardedXp > 0 && !awardedSlotTokens.contains(slotToken)) {
                                awardedSlotTokens = awardedSlotTokens + slotToken
                                val earned = state.awardedXp
                                runningSessionXp += earned
                                if (!reducedMotion) {
                                    flyingXpAmount = earned
                                    xpFlightId++
                                    // Delay counter bump briefly so tick-up lands as chip arrives
                                    delay(300L)
                                }
                                displayedSessionXp = runningSessionXp
                            }
                        }
                        previousPhaseForGlow = state.phase
                    }

                    // Guarantee displayedSessionXp catches up if student advances before flight delay finishes
                    LaunchedEffect(runningSessionXp, currentSlotKey, isUntouchedStartState) {
                        if (isUntouchedStartState && displayedSessionXp != runningSessionXp) {
                            displayedSessionXp = runningSessionXp
                        }
                    }

                    val liveStreak = userProfile?.currentCorrectStreak ?: 0

                    var revealDockHeightPx by remember { mutableIntStateOf(0) }
                    var completionDockHeightPx by remember { mutableIntStateOf(0) }
                    val bottomReservedDp = when {
                        state.phase == QuestionPhase.AWAITING_REVEAL ->
                            with(density) { revealDockHeightPx.toDp() } + 16.dp
                        isCompleted ->
                            with(density) { completionDockHeightPx.toDp() } + 16.dp
                        else -> 24.dp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { coords ->
                                rootOriginInRoot = coords.positionInRoot()
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .displayCutoutPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top Header & Progress (centered within max tablet reading width)
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ForgeIconButton(
                                            icon = Icons.Default.Close,
                                            contentDescription = "Exit Session",
                                            onClick = { viewModel.requestExitStudySession() },
                                            size = 48.dp,
                                            iconSize = 20.dp,
                                            testTag = "exit_study_session_button"
                                        )
                                        if (engine.isLargeSessionHeaderBackEnabled && state.canStepBackHeaderArrow) {
                                            ForgeIconButton(
                                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Previous Question",
                                                onClick = {
                                                    ForgeHaptics.tap(view)
                                                    engine.goBackWithHeaderArrow()
                                                },
                                                size = 48.dp,
                                                iconSize = 20.dp,
                                                testTag = "previous_question_button"
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StudyComboStreakChip(streak = liveStreak)
                                        StudySessionXpChip(
                                            sessionXp = displayedSessionXp,
                                            onCenterPositioned = { xpHeaderCenterInRoot = it }
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val isFlagged = state.cardWithOptions.card.isFlagged
                                        ForgeIconButton(
                                            icon = if (isFlagged) Icons.Default.Flag else Icons.Outlined.Flag,
                                            contentDescription = if (isFlagged) "Unflag Card" else "Flag Card",
                                            onClick = {
                                                ForgeHaptics.tap(view)
                                                coroutineScope.launch {
                                                    engine.toggleFlagCurrentCard()
                                                }
                                            },
                                            selected = isFlagged,
                                            containerColor = if (isFlagged) palette.xpGoldContainer else null,
                                            contentColor = if (isFlagged) palette.xpGold else null,
                                            size = 48.dp,
                                            iconSize = 20.dp,
                                            testTag = "flag_card_button"
                                        )

                                        Box {
                                            ForgeIconButton(
                                                icon = Icons.Default.MoreHoriz,
                                                contentDescription = "Card Options",
                                                onClick = { showOverflowMenu = true },
                                                size = 48.dp,
                                                iconSize = 20.dp,
                                                testTag = "session_more_options_button"
                                            )

                                            DropdownMenu(
                                                expanded = showOverflowMenu,
                                                onDismissRequest = { showOverflowMenu = false },
                                                modifier = Modifier.background(palette.surfaceRaised)
                                            ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Edit Card",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.textPrimary
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = null,
                                                        tint = palette.accentText
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showEditCardDialog = true
                                                },
                                                modifier = Modifier.testTag("menu_edit_card")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Suspend Card",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.warning
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.VisibilityOff,
                                                        contentDescription = null,
                                                        tint = palette.warning
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    coroutineScope.launch {
                                                        engine.suspendCurrentCard()
                                                    }
                                                },
                                                modifier = Modifier.testTag("menu_suspend_card")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Delete Card",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.wrong
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = null,
                                                        tint = palette.wrong
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showDeleteConfirmDialog = true
                                                },
                                                modifier = Modifier.testTag("menu_delete_card")
                                            )
                                            HorizontalDivider(color = palette.outlineSubtle)
                                            Text(
                                                text = "Reading Size",
                                                style = ForgeTheme.extendedTypography.caption,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textTertiary,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                            )
                                            StudyTextScale.entries.forEach { scale ->
                                                val isSelected = studyTextScale == scale
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = scale.label,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) palette.accentText else palette.textPrimary
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = if (isSelected) Icons.Default.Check else Icons.Default.FormatSize,
                                                            contentDescription = null,
                                                            tint = if (isSelected) palette.accentText else palette.textSecondary
                                                        )
                                                    },
                                                    onClick = {
                                                        viewModel.setStudyTextScale(scale)
                                                        showOverflowMenu = false
                                                    },
                                                    modifier = Modifier.testTag("menu_text_scale_${scale.id}")
                                                )
                                            }
                                        }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Question $progressIndex of $totalQueueSize",
                                            style = ForgeTheme.extendedTypography.numericSmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.textPrimary
                                        )
                                        val modeTagText = buildList {
                                            if (engine.config.directAnswerMode) add("Direct")
                                            when (engine.config.filterMode) {
                                                StudyFilterMode.DUE_ONLY -> add("Due Only")
                                                StudyFilterMode.WEAK_LAPSES -> add("Weakest")
                                                StudyFilterMode.FLAGGED -> add("Flagged")
                                                StudyFilterMode.ALL_DUE_FIRST -> Unit
                                            }
                                        }.joinToString(" • ")
                                        if (modeTagText.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = palette.primaryContainer,
                                                border = BorderStroke(0.75.dp, palette.primarySolid.copy(alpha = 0.35f)),
                                                modifier = Modifier.testTag("study_session_mode_badge")
                                            ) {
                                                Text(
                                                    text = modeTagText,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.accentText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (state.isReviewingPastCard) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = palette.xpGoldContainer,
                                                border = BorderStroke(0.75.dp, palette.xpGold.copy(alpha = 0.45f)),
                                                modifier = Modifier.testTag("reviewing_past_badge")
                                            ) {
                                                Text(
                                                    text = "Past Card",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.xpGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    StudyRemainingPill(
                                        remainingAfterCurrent = (totalQueueSize - progressIndex).coerceAtLeast(0),
                                        requeuedCount = requeuedCount
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                StudySegmentedProgressBar(
                                    totalCount = totalQueueSize,
                                    currentIndexZeroBased = (progressIndex - 1).coerceAtLeast(0),
                                    currentPhase = state.phase,
                                    requeuedSegmentIndices = requeuedIndicesList.toSet(),
                                    furthestReachedIndexZeroBased = engine.furthestProgressIndexZeroBased,
                                    onSegmentClick = { targetIdx ->
                                        ForgeHaptics.tap(view)
                                        engine.jumpToQuestion(targetIdx)
                                    }
                                )
                            }

                            // Direction-aware question transition (forward: enter right, exit left; backward: enter left, exit right)
                            val slideBackward = state.navigationDirection < 0
                            AnimatedContent(
                                targetState = currentSlotKey,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(ForgeMotion.DurationReducedFade)) togetherWith
                                            fadeOut(tween(ForgeMotion.DurationReducedFade))
                                    } else {
                                        val dirSign = if (slideBackward) -1 else 1
                                        (slideInHorizontally(
                                            animationSpec = ForgeMotion.smoothSpring(),
                                            initialOffsetX = { fullWidth -> (fullWidth * 0.36f * dirSign).toInt() }
                                        ) + fadeIn(
                                            tween(
                                                durationMillis = ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingDecelerate
                                            )
                                        )) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = ForgeMotion.smoothSpring(),
                                                targetOffsetX = { fullWidth -> -(fullWidth * 0.28f * dirSign).toInt() }
                                            ) + fadeOut(
                                                tween(
                                                    durationMillis = ForgeMotion.DurationFast,
                                                    easing = ForgeMotion.EasingAccelerate
                                                )
                                            ))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                label = "QuestionTransition"
                            ) { slotKey ->
                                val slotState = if (slotKey == currentSlotKey) {
                                    state
                                } else {
                                    slotStateCache[slotKey] ?: state
                                }
                                val slotIsCompleted = slotState.phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                                    slotState.phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
                                    slotState.phase == QuestionPhase.COMPLETED_WRONG

                                val scrollState = rememberScrollState()
                                var viewportBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
                                var explanationBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

                                LaunchedEffect(slotKey) {
                                    scrollState.scrollTo(0)
                                }

                                val explanationText = slotState.cardWithOptions.card.explanation?.trim()
                                // Nudge-scroll smoothly if completed explanation card opens below visible viewport
                                LaunchedEffect(slotIsCompleted, explanationText, viewportBoundsInRoot, explanationBoundsInRoot) {
                                    if (slotIsCompleted && !explanationText.isNullOrBlank()) {
                                        delay(190L)
                                        val vp = viewportBoundsInRoot
                                        val exp = explanationBoundsInRoot
                                        if (vp != null && exp != null) {
                                            val thresholdBottom = vp.bottom - with(density) { 96.dp.toPx() }
                                            if (exp.top > thresholdBottom) {
                                                val desiredTop = vp.top + vp.height * 0.42f
                                                val delta = (exp.top - desiredTop).coerceAtLeast(0f)
                                                val target = (scrollState.value + delta.toInt())
                                                    .coerceAtMost(scrollState.maxValue)
                                                if (reducedMotion) {
                                                    scrollState.scrollTo(target)
                                                } else {
                                                    scrollState.animateScrollTo(
                                                        value = target,
                                                        animationSpec = ForgeMotion.smoothSpring()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onGloballyPositioned { coords ->
                                            viewportBoundsInRoot = coords.boundsInRoot()
                                        },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 720.dp)
                                            .fillMaxSize()
                                            .verticalScroll(scrollState)
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .then(
                                                if (slotState.phase == QuestionPhase.ANSWERING) {
                                                    Modifier.navigationBarsPadding()
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        // Hero Question Card
                                        ForgeElevatedCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            elevationLevel = ForgeElevationLevel.LEVEL_2,
                                            shape = RoundedCornerShape(ForgeTheme.radii.extraLarge)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 18.dp, vertical = 22.dp)
                                            ) {
                                                QuestionTagRow(
                                                    isDueAtStart = slotState.isDueAtStart,
                                                    isMultiChoice = slotState.isMultiChoice,
                                                    rawLastDoneText = formatLastDoneTime(slotState.cardWithOptions.lastReviewedAt)
                                                )

                                                Spacer(modifier = Modifier.height(16.dp))

                                                Text(
                                                    text = slotState.cardWithOptions.card.question,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontSize = (20f * textScaleMultiplier).sp,
                                                        lineHeight = (29f * textScaleMultiplier).sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }

                                        // Answering-phase slim feedback strip above options
                                        val stripSpec = deriveAnsweringStrip(slotState)
                                        if (slotState.phase != QuestionPhase.AWAITING_REVEAL) {
                                            Spacer(modifier = Modifier.height(14.dp))
                                            StudyAnsweringFeedbackStrip(
                                                visible = stripSpec.visible,
                                                tone = stripSpec.tone,
                                                message = stripSpec.message,
                                                incorrectAttemptsCount = slotState.incorrectAttemptsCount
                                            )
                                            if (stripSpec.visible) {
                                                Spacer(modifier = Modifier.height(12.dp))
                                            }

                                            // Staggered rank map for missed true options revealed on completion
                                            val missedOrderMap = remember(slotState.displayOptions, slotState.selectedOptionIds, slotIsCompleted) {
                                                var rank = 0
                                                buildMap {
                                                    slotState.displayOptions.forEach { opt ->
                                                        if (slotIsCompleted && opt.isCorrect && !slotState.selectedOptionIds.contains(opt.id)) {
                                                            put(opt.id, rank++)
                                                        }
                                                    }
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                slotState.displayOptions.forEachIndexed { index, displayOption ->
                                                    StudyOptionCard(
                                                        displayOption = displayOption,
                                                        optionIndex = index,
                                                        isSelected = slotState.selectedOptionIds.contains(displayOption.id),
                                                        isCompleted = slotIsCompleted,
                                                        missedRevealRank = missedOrderMap[displayOption.id] ?: 0,
                                                        staggerEnterIndex = index,
                                                        onSelect = {
                                                            if (slotKey == currentSlotKey) {
                                                                coroutineScope.launch {
                                                                    engine.onOptionSelected(displayOption.id)
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                            // Smoothly expanding Explanation Card below options
                                            AnimatedVisibility(
                                                visible = slotIsCompleted && !explanationText.isNullOrBlank(),
                                                enter = if (reducedMotion) {
                                                    fadeIn(tween(ForgeMotion.DurationReducedFade))
                                                } else {
                                                    expandVertically(ForgeMotion.smoothSpring()) + fadeIn(tween(240))
                                                },
                                                exit = if (reducedMotion) {
                                                    fadeOut(tween(ForgeMotion.DurationReducedFade))
                                                } else {
                                                    shrinkVertically(ForgeMotion.snappySpring()) + fadeOut(tween(150))
                                                }
                                            ) {
                                                Column {
                                                    Spacer(modifier = Modifier.height(16.dp))
                                                    ForgeElevatedCard(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onGloballyPositioned { coords ->
                                                                explanationBoundsInRoot = coords.boundsInRoot()
                                                            }
                                                            .testTag("question_explanation_card"),
                                                        elevationLevel = ForgeElevationLevel.LEVEL_1,
                                                        borderColor = palette.primarySolid.copy(alpha = 0.35f)
                                                    ) {
                                                        Column(modifier = Modifier.padding(18.dp)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(30.dp)
                                                                        .clip(CircleShape)
                                                                        .background(palette.primaryContainer),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Lightbulb,
                                                                        contentDescription = null,
                                                                        tint = palette.accentText,
                                                                        modifier = Modifier.size(17.dp)
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.width(10.dp))
                                                                Text(
                                                                    text = "Explanation",
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.accentText
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(10.dp))
                                                            Text(
                                                                text = explanationText.orEmpty(),
                                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                                    fontSize = (15f * textScaleMultiplier).sp,
                                                                    lineHeight = (23f * textScaleMultiplier).sp
                                                                ),
                                                                color = palette.textPrimary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Reserved bottom padding so pinned docks never cover content
                                        Spacer(modifier = Modifier.height(bottomReservedDp))
                                    }
                                }
                            }
                        }

                        // Pinned Bottom Reveal Dock (Phase: AWAITING_REVEAL)
                        AnimatedVisibility(
                            visible = state.phase == QuestionPhase.AWAITING_REVEAL,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(140)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { revealDockHeightPx = it.height }
                        ) {
                            StudyRevealBottomBar(
                                onRevealClick = { engine.revealAnswers() }
                            )
                        }

                        // Pinned Completion Feedback Dock (Phases: COMPLETED_*)
                        StudyCompletionFeedbackDock(
                            visible = isCompleted,
                            phase = state.phase,
                            awardedXp = state.awardedXp,
                            streakAtAttempt = streakAtQuestionStart,
                            isDueAtStart = state.isDueAtStart,
                            onNextQuestion = { engine.nextQuestion() },
                            onXpOriginPositioned = { xpDockOriginInRoot = it },
                            onDockMeasuredHeight = { completionDockHeightPx = it },
                            modifier = Modifier.align(Alignment.BottomCenter),
                            isReviewingPastCard = state.isReviewingPastCard,
                            canGoNextToCurrent = state.canGoNextToCurrent,
                            ratingPreviews = state.ratingPreviews,
                            selectedAnkiRating = state.selectedAnkiRating,
                            suggestedAnkiRating = state.suggestedAnkiRating,
                            autoRatingReason = state.autoRatingReason,
                            onRateCard = { rating ->
                                coroutineScope.launch {
                                    engine.rateCurrentCard(rating)
                                }
                            },
                            onJumpToCurrent = { engine.jumpToCurrentQuestion() },
                            isRateLocked = state.isReadOnlyPastInspection,
                            onUnlockRating = { engine.unlockPastCardRating() }
                        )

                        // Brief soft screen-edge glow (correct green / wrong warm red)
                        StudyEdgeGlowOverlay(
                            triggerKey = edgeGlowKey,
                            isSuccess = edgeGlowIsSuccess
                        )

                        // Flying "+XP" chip from feedback dock into session XP header counter
                        FlyingXpChipOverlay(
                            flightId = xpFlightId,
                            xpAmount = flyingXpAmount,
                            startInRoot = xpDockOriginInRoot,
                            endInRoot = xpHeaderCenterInRoot,
                            rootOriginInRoot = rootOriginInRoot
                        )

                        // Non-blocking top drop-in banner when multiplier tier rises (1.5x / 2x / 3x / 6x)
                        InSessionComboBanner(
                            visible = showComboTierBanner,
                            title = comboBannerTitle,
                            subtitle = comboBannerSubtitle,
                            multiplier = comboBannerMultiplier,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                        )
                    }

                    if (showEditCardDialog) {
                        StudyEditCardDialog(
                            cardWithOptions = state.cardWithOptions,
                            engine = engine,
                            viewModel = viewModel,
                            onDismiss = { showEditCardDialog = false }
                        )
                    }

                    if (showDeleteConfirmDialog) {
                        StudyDeleteCardDialog(
                            cardId = state.cardWithOptions.card.id,
                            engine = engine,
                            viewModel = viewModel,
                            onDismiss = { showDeleteConfirmDialog = false }
                        )
                    }

                    if (showExitConfirmation) {
                        StudyExitConfirmDialog(
                            questionNumber = progressIndex,
                            totalQuestions = totalQueueSize,
                            sessionXp = runningSessionXp,
                            onKeepStudying = { viewModel.dismissStudyExitConfirmation() },
                            onSaveAndExit = { viewModel.confirmSaveAndExitStudySession() }
                        )
                    }
                }
            }
        }
    }
    }
}
