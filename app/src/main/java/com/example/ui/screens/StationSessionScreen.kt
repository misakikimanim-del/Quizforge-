package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.StationConceptEntity
import com.example.domain.fsrs.AnkiRating
import com.example.domain.station.ConceptMatchState
import com.example.domain.station.ConceptSuggestionResult
import com.example.domain.station.StationBand
import com.example.domain.station.StationScorer
import com.example.domain.station.StationSessionPhase
import com.example.domain.station.StationSessionUiState
import com.example.domain.station.StationSupportMode
import com.example.domain.station.StationType
import com.example.domain.station.TextHighlightRange
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilledTextField
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeProgressBar
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.components.ForgeSegmentedControl
import com.example.ui.components.ForgeSwitch
import com.example.ui.components.ForgeTappableCard
import com.example.ui.components.StationExitDraftDialog
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalForgeWidthClass
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun StationSessionScreen(
    viewModel: MainViewModel
) {
    val session by viewModel.activeStationSession.collectAsState()
    val showExitConfirm by viewModel.showStationExitConfirmation.collectAsState()
    val attempts by viewModel.allStationAttempts.collectAsState()
    val passThreshold by viewModel.stationPassThreshold.collectAsState()
    val borderlineThreshold by viewModel.stationBorderlineThreshold.collectAsState()
    val difficultyOverride by viewModel.stationDifficultyOverride.collectAsState()

    val currentSession = session ?: return

    BackHandler {
        viewModel.requestExitStationSession()
    }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.exitStationSessionDirectly(discardDraft = false) },
        screenTag = "station_session"
    ) {
    ForgeScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
        ) {
            when (currentSession.phase) {
                StationSessionPhase.BRIEF -> BriefPhaseContent(
                    session = currentSession,
                    pressureUnlocked = StationScorer.isSupportModeUnlocked(
                        mode = StationSupportMode.PRESSURE,
                        attempts = attempts,
                        manualOverride = difficultyOverride
                    ),
                    onSelectSupportMode = { viewModel.selectStationSupportMode(it) },
                    onStartPerform = { viewModel.beginPerformFromBrief() },
                    onExit = { viewModel.requestExitStationSession() }
                )

                StationSessionPhase.PERFORM -> PerformPhaseContent(
                    session = currentSession,
                    onUpdateSection = { key, txt -> viewModel.updateStationSectionAnswer(key, txt) },
                    onFinishEarly = { viewModel.finishPerformEarly() },
                    onExit = { viewModel.requestExitStationSession() }
                )

                StationSessionPhase.REVEAL -> RevealPhaseContent(
                    session = currentSession,
                    passThreshold = passThreshold,
                    borderlineThreshold = borderlineThreshold,
                    onCycleConceptState = { cid -> viewModel.cycleConceptConfirmedState(cid) },
                    onSetConceptState = { cid, st -> viewModel.setConceptConfirmedState(cid, st) },
                    onContinue = { viewModel.proceedFromReveal() },
                    onExit = { viewModel.requestExitStationSession() }
                )

                StationSessionPhase.DECIDE -> DecidePhaseContent(
                    session = currentSession,
                    onSelectOption = { cid, optId, multi -> viewModel.selectDecideOption(cid, optId, multi) },
                    onSubmitCard = { cid -> viewModel.submitDecideConceptAnswer(cid) },
                    onContinueToDebrief = { viewModel.proceedToDebrief() },
                    onExit = { viewModel.requestExitStationSession() }
                )

                StationSessionPhase.DEBRIEF -> DebriefPhaseContent(
                    session = currentSession,
                    passThreshold = passThreshold,
                    borderlineThreshold = borderlineThreshold,
                    onSelectRating = { viewModel.setDebriefRating(it) },
                    onToggleCreateMissCards = { viewModel.setCreateMissCardsOnDebrief(it) },
                    onCommit = { viewModel.commitStationDebrief() },
                    onExit = { viewModel.requestExitStationSession() }
                )

                StationSessionPhase.COMPLETED -> CompletedPhaseContent(
                    session = currentSession,
                    passThreshold = passThreshold,
                    borderlineThreshold = borderlineThreshold,
                    onDone = { viewModel.exitStationSessionDirectly(discardDraft = false) }
                )
            }
        }
    }

    if (showExitConfirm) {
        StationExitDraftDialog(
            canSaveDraft = currentSession.phase == StationSessionPhase.PERFORM ||
                currentSession.phase == StationSessionPhase.REVEAL,
            onSaveDraftAndExit = { viewModel.confirmSaveDraftAndExitStation() },
            onDiscardAndExit = { viewModel.exitStationSessionDirectly(discardDraft = true) },
            onStay = { viewModel.dismissStationExitConfirmation() }
        )
    }
    }
}

private fun formatTimerMmSs(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

@Composable
private fun SessionHeaderBar(
    title: String,
    subtitle: String? = null,
    timerText: String? = null,
    timerUrgent: Boolean = false,
    timerTestTag: String = "",
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ForgeTheme.spacing.md, vertical = ForgeTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ForgeIconButton(
            icon = Icons.Default.Close,
            contentDescription = "Exit station",
            onClick = onClose,
            testTag = "station_session_exit_button"
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!timerText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (timerUrgent) palette.wrongContainer else palette.primaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (timerUrgent) palette.wrong else palette.primarySolid.copy(alpha = 0.4f)
                ),
                modifier = if (timerTestTag.isNotBlank()) Modifier.testTag(timerTestTag) else Modifier
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = if (timerUrgent) palette.wrong else palette.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = timerText,
                        style = ForgeTheme.extendedTypography.numericSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (timerUrgent) palette.wrong else palette.onPrimaryContainer
                    )
                }
            }
        }
        if (trailingAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingAction()
        }
    }
}

@Composable
private fun BriefPhaseContent(
    session: StationSessionUiState,
    pressureUnlocked: Boolean,
    onSelectSupportMode: (StationSupportMode) -> Unit,
    onStartPerform: () -> Unit,
    onExit: () -> Unit
) {
    val palette = ForgeTheme.palette
    val station = session.stationWithConcepts.station

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 800.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SessionHeaderBar(
            title = "Door Brief",
            subtitle = "${StationType.fromString(station.stationType).label} • Level ${station.level} • ${station.topicGroup}",
            timerText = "${session.briefRemainingSec}s",
            timerTestTag = "station_brief_timer",
            onClose = onExit
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = station.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "CLINICAL STEM",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accentText
                    )
                    Text(
                        text = station.stem,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "CANDIDATE INSTRUCTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accentText
                    )
                    Text(
                        text = station.candidateInstructions,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SUPPORT MODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )
                    StationSupportMode.entries.forEach { mode ->
                        val isLocked = mode == StationSupportMode.PRESSURE && !pressureUnlocked
                        val isSelected = session.supportMode == mode
                        ForgeTappableCard(
                            onClick = { if (!isLocked) onSelectSupportMode(mode) },
                            enabled = !isLocked,
                            selected = isSelected,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "station_support_mode_${mode.id}"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isLocked) palette.textTertiary else palette.textPrimary
                                    )
                                    Text(
                                        text = if (isLocked) "Locked • Score 70%+ on 2 runs (or enable Override)" else mode.description,
                                        style = ForgeTheme.extendedTypography.caption,
                                        color = palette.textSecondary
                                    )
                                }
                                if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = palette.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = palette.primarySolid,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ForgeGradientButton(
                text = "Start Station (${formatTimerMmSs(session.totalDurationSec)})",
                onClick = onStartPerform,
                icon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = palette.onGradient,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "station_start_perform_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PerformPhaseContent(
    session: StationSessionUiState,
    onUpdateSection: (String, String) -> Unit,
    onFinishEarly: () -> Unit,
    onExit: () -> Unit
) {
    val palette = ForgeTheme.palette
    val station = session.stationWithConcepts.station
    val type = StationType.fromString(station.stationType)
    val urgent = session.remainingSec <= 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
    ) {
        SessionHeaderBar(
            title = station.title,
            subtitle = "${session.supportMode.label} Mode • Free Recall",
            timerText = formatTimerMmSs(session.remainingSec),
            timerUrgent = urgent,
            timerTestTag = "station_perform_timer",
            onClose = onExit,
            trailingAction = {
                ForgeSecondaryButton(
                    text = if (session.isTimerLocked) "Review" else "Finish",
                    onClick = onFinishEarly,
                    testTag = "station_finish_early_button"
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ForgeTheme.spacing.md, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Brief hint strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceTinted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Write short fragments, not essays (e.g. \"ABC, glucose, IV access, 20ml/kg NaCl\"). Keyboard dictation supported.",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            AnimatedVisibility(visible = urgent && !session.isTimerLocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningContainer,
                    border = BorderStroke(1.dp, palette.warning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Under 1 minute left — capture remaining safety-netting & escalation.",
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                            color = palette.warning
                        )
                    }
                }
            }

            AnimatedVisibility(visible = session.isTimerLocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.wrongContainer,
                    border = BorderStroke(1.dp, palette.wrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Time expired — inputs locked. Tap Review Answer to continue.",
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                            color = palette.wrong,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (session.supportMode == StationSupportMode.GUIDED) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.primarySolid.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = palette.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = station.guidedHint?.takeIf { it.isNotBlank() } ?: type.defaultGuidedHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onPrimaryContainer
                        )
                    }
                }
            }

            AnimatedVisibility(visible = session.twistTriggered && !station.twistText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.wrongContainer,
                    border = BorderStroke(1.4.dp, palette.wrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("station_pressure_twist_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = palette.wrong,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "MID-STATION TWIST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.wrong
                            )
                            Text(
                                text = station.twistText.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Section Input Boxes
            session.activeSections.forEachIndexed { idx, sectionKey ->
                ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sectionKey.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentText
                        )
                        ForgeFilledTextField(
                            value = session.sectionAnswers[sectionKey].orEmpty(),
                            onValueChange = { onUpdateSection(sectionKey, it) },
                            placeholder = "Type recall points for $sectionKey...",
                            enabled = !session.isTimerLocked,
                            singleLine = false,
                            minLines = if (session.supportMode == StationSupportMode.EXAM) 8 else 3,
                            maxLines = 12,
                            showClearButton = false,
                            inputTestTag = "station_input_$idx"
                        )
                    }
                }
            }

            ForgeGradientButton(
                text = if (session.isTimerLocked) "Review & Confirm Answer" else "Finish Early & Mark",
                onClick = onFinishEarly,
                modifier = Modifier.fillMaxWidth(),
                testTag = "station_perform_done_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private enum class RevealComparisonTab(val label: String) {
    MINE("Mine"),
    MODEL("Model"),
    SIDE_BY_SIDE("Side by side")
}

@Composable
private fun RevealPhaseContent(
    session: StationSessionUiState,
    passThreshold: Int,
    borderlineThreshold: Int,
    onCycleConceptState: (String) -> Unit,
    onSetConceptState: (String, ConceptMatchState) -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit
) {
    val palette = ForgeTheme.palette
    val station = session.stationWithConcepts.station
    val report = session.matchReport
    val score = session.evaluateCurrentScore(passThreshold, borderlineThreshold)
    val pagerState = rememberPagerState(pageCount = { RevealComparisonTab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    val widthClass = LocalForgeWidthClass.current
    val orderedConcepts = session.stationWithConcepts.orderedConcepts()
    val suggestionByConceptId = remember(report) {
        report?.conceptResults?.associateBy { it.concept.conceptId }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
    ) {
        SessionHeaderBar(
            title = "Reveal & Confirm",
            subtitle = "${score.overallPercent}% • ${score.band.label}",
            onClose = onExit,
            trailingAction = {
                ForgeGradientButton(
                    text = "Continue",
                    onClick = onContinue,
                    testTag = "station_reveal_continue_button"
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ForgeTheme.spacing.md, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Honest Matcher Disclaimer
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, palette.primarySolid.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Highlights are offline word-matching suggestions only. Tap concepts below to confirm — only your confirmed states count.",
                    style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Score + Band Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when (score.band) {
                    StationBand.PASS -> palette.correctContainer
                    StationBand.BORDERLINE -> palette.warningContainer
                    StationBand.FAIL -> palette.wrongContainer
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_reveal_score_banner")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Confirmed Score: ${score.overallPercent}% (${score.confirmedFoundCount}/${score.totalConcepts})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = when (score.band) {
                                StationBand.PASS -> palette.correct
                                StationBand.BORDERLINE -> palette.warning
                                StationBand.FAIL -> palette.wrong
                            }
                        )
                        Text(
                            text = score.band.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = when (score.band) {
                                StationBand.PASS -> palette.correct
                                StationBand.BORDERLINE -> palette.warning
                                StationBand.FAIL -> palette.wrong
                            }
                        )
                    }
                    if (score.criticalMissedCount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (score.cappedByCritical) {
                                "Critical safety item missed — band capped at Borderline."
                            } else {
                                "${score.criticalMissedCount} critical item(s) not confirmed Found."
                            },
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                            color = palette.wrong,
                            modifier = Modifier.testTag("station_critical_miss_banner")
                        )
                    }
                }
            }

            // Swipeable Mine / Model / Side-by-Side Comparison
            ForgeSegmentedControl(
                items = RevealComparisonTab.entries,
                selectedIndex = pagerState.currentPage,
                onItemSelected = { idx ->
                    coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                },
                itemLabel = { it.label },
                itemTestTag = { idx -> "station_reveal_view_tab_$idx" }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                when (RevealComparisonTab.entries[page]) {
                    RevealComparisonTab.MINE -> MineAnswerCard(
                        sectionAnswers = session.sectionAnswers,
                        highlightsBySection = report?.highlightsBySection.orEmpty()
                    )
                    RevealComparisonTab.MODEL -> ModelAnswerCard(modelAnswer = station.modelAnswer)
                    RevealComparisonTab.SIDE_BY_SIDE -> {
                        if (widthClass == ForgeWidthClass.COMPACT) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MineAnswerCard(
                                    sectionAnswers = session.sectionAnswers,
                                    highlightsBySection = report?.highlightsBySection.orEmpty()
                                )
                                ModelAnswerCard(modelAnswer = station.modelAnswer)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    MineAnswerCard(
                                        sectionAnswers = session.sectionAnswers,
                                        highlightsBySection = report?.highlightsBySection.orEmpty()
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    ModelAnswerCard(modelAnswer = station.modelAnswer)
                                }
                            }
                        }
                    }
                }
            }

            // Sequence Check
            if (orderedConcepts.size >= 2) {
                ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SEQUENCE CHECK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textTertiary
                        )
                        val conceptTitleMap = orderedConcepts.associateBy { it.conceptId }
                        val userOrderLabels = report?.userSequenceConceptIds.orEmpty().mapNotNull { cid ->
                            conceptTitleMap[cid]?.let { "#${it.seq} ${it.concept}" }
                        }
                        Text(
                            text = "Exam order: ${orderedConcepts.joinToString(" -> ") { "#${it.seq} ${it.concept}" }}",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (userOrderLabels.isNotEmpty()) {
                                "Your order: ${userOrderLabels.joinToString(" -> ")}"
                            } else {
                                "Your order: No matched sequence detected"
                            },
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentText
                        )
                    }
                }
            }

            Text(
                text = "CONCEPT CONFIRMATION (TAP TO CYCLE)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textTertiary
            )

            orderedConcepts.forEach { concept ->
                val suggestion = suggestionByConceptId[concept.conceptId]
                val confirmedState = session.confirmedStates[concept.conceptId] ?: ConceptMatchState.NOT_FOUND
                ConceptConfirmCard(
                    concept = concept,
                    suggestion = suggestion,
                    confirmedState = confirmedState,
                    onCycle = { onCycleConceptState(concept.conceptId) },
                    onSelectState = { st -> onSetConceptState(concept.conceptId, st) }
                )
            }

            ForgeGradientButton(
                text = if (session.confirmedMissedLinkedConcepts().isNotEmpty()) {
                    "Continue to Linked Drills"
                } else {
                    "Continue to Debrief"
                },
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                testTag = "station_reveal_bottom_continue_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MineAnswerCard(
    sectionAnswers: Map<String, String>,
    highlightsBySection: Map<String, List<TextHighlightRange>>
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "YOUR ANSWER (MATCHER HIGHLIGHTS)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.accentText
            )
            sectionAnswers.forEach { (sec, rawText) ->
                val ranges = highlightsBySection[sec].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sec,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                    if (rawText.isBlank()) {
                        Text(
                            text = "(No response written)",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary
                        )
                    } else {
                        val highlighted = buildHighlightedText(
                            text = rawText,
                            ranges = ranges,
                            foundBg = palette.correctContainer,
                            unsureBg = palette.warningContainer
                        )
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

private fun buildHighlightedText(
    text: String,
    ranges: List<TextHighlightRange>,
    foundBg: Color,
    unsureBg: Color
): AnnotatedString {
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { r ->
            val start = r.startIndex.coerceIn(0, text.length)
            val end = r.endIndex.coerceIn(start, text.length)
            if (end > start) {
                addStyle(
                    style = SpanStyle(
                        background = if (r.isUnsure) unsureBg else foundBg,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = start,
                    end = end
                )
            }
        }
    }
}

@Composable
private fun ModelAnswerCard(modelAnswer: String) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "MODEL ANSWER (EXAM ORDER)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.correct
            )
            Text(
                text = modelAnswer,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun ConceptConfirmCard(
    concept: StationConceptEntity,
    suggestion: ConceptSuggestionResult?,
    confirmedState: ConceptMatchState,
    onCycle: () -> Unit,
    onSelectState: (ConceptMatchState) -> Unit
) {
    val palette = ForgeTheme.palette
    val stateColor = when (confirmedState) {
        ConceptMatchState.FOUND -> palette.correct
        ConceptMatchState.UNSURE -> palette.warning
        ConceptMatchState.NOT_FOUND -> palette.wrong
    }
    val stateBg = when (confirmedState) {
        ConceptMatchState.FOUND -> palette.correctContainer
        ConceptMatchState.UNSURE -> palette.warningContainer
        ConceptMatchState.NOT_FOUND -> palette.wrongContainer
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceRaised,
        border = BorderStroke(1.2.dp, stateColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCycle() }
            .testTag("station_concept_card_${concept.conceptId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#${concept.seq} ${concept.section}",
                        style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentText
                    )
                    if (concept.critical) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.wrongContainer
                        ) {
                            Text(
                                text = "CRITICAL",
                                style = ForgeTheme.extendedTypography.caption.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = palette.wrong,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (suggestion?.negationDetected == true) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.warningContainer
                        ) {
                            Text(
                                text = "NEGATION?",
                                style = ForgeTheme.extendedTypography.caption.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = palette.warning,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = stateBg,
                    modifier = Modifier.defaultMinSize(minHeight = 34.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (confirmedState) {
                                ConceptMatchState.FOUND -> Icons.Default.Check
                                ConceptMatchState.UNSURE -> Icons.Default.HelpOutline
                                ConceptMatchState.NOT_FOUND -> Icons.Default.Close
                            },
                            contentDescription = null,
                            tint = stateColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = confirmedState.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = stateColor
                        )
                    }
                }
            }

            Text(
                text = concept.concept,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            // Quick state buttons for direct one-tap override
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ConceptMatchState.entries.forEach { option ->
                    ForgeFilterChip(
                        text = option.label,
                        selected = confirmedState == option,
                        onClick = { onSelectState(option) },
                        modifier = Modifier.weight(1f),
                        testTag = "station_concept_${concept.conceptId}_state_${option.id}"
                    )
                }
            }

            if (concept.value.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceTinted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR VALUE",
                                style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                                color = palette.textTertiary
                            )
                            Text(
                                text = suggestion?.matchedUserSnippet ?: "Not detected",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TARGET VALUE",
                                style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentText
                            )
                            Text(
                                text = concept.value,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            if (concept.whyItMatters.isNotBlank()) {
                Text(
                    text = "Why it matters: ${concept.whyItMatters}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (concept.commonMistake.isNotBlank()) {
                Text(
                    text = "Common mistake: ${concept.commonMistake}",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.warning
                )
            }
            if (concept.alternatives.isNotBlank()) {
                Text(
                    text = "Also acceptable: ${concept.alternatives}",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.correct
                )
            }
        }
    }
}

@Composable
private fun DecidePhaseContent(
    session: StationSessionUiState,
    onSelectOption: (String, Long, Boolean) -> Unit,
    onSubmitCard: (String) -> Unit,
    onContinueToDebrief: () -> Unit,
    onExit: () -> Unit
) {
    val palette = ForgeTheme.palette
    val linkedMisses = session.confirmedMissedLinkedConcepts()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
    ) {
        SessionHeaderBar(
            title = "Decide — Linked Scenarios",
            subtitle = "Optional drills for confirmed misses",
            onClose = onExit,
            trailingAction = {
                ForgeSecondaryButton(
                    text = "Skip",
                    onClick = onContinueToDebrief,
                    testTag = "station_decide_skip_button"
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ForgeTheme.spacing.md, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            linkedMisses.forEach { concept ->
                val linkedCard = session.resolvedDecideCards[concept.conceptId]
                ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ForgeTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Missed Concept: ${concept.concept}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.wrong
                        )
                        if (linkedCard == null) {
                            Text(
                                text = "Linked node '${concept.linkedNodeId}' has no matching MCQ in local decks yet. Adding it on the next step will create one in 'Station Misses'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        } else {
                            val isSubmitted = concept.conceptId in session.submittedDecideConceptIds
                            val selectedIds = session.selectedDecideOptions[concept.conceptId].orEmpty()
                            val isMulti = linkedCard.card.type.equals("multi", ignoreCase = true)

                            Text(
                                text = linkedCard.card.question,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            linkedCard.options.forEach { opt ->
                                val isPicked = opt.id in selectedIds
                                val borderColor = when {
                                    isSubmitted && opt.isCorrect -> palette.correct
                                    isSubmitted && isPicked && !opt.isCorrect -> palette.wrong
                                    isPicked -> palette.primarySolid
                                    else -> palette.outline
                                }
                                val bgColor = when {
                                    isSubmitted && opt.isCorrect -> palette.correctContainer.copy(alpha = 0.5f)
                                    isSubmitted && isPicked && !opt.isCorrect -> palette.wrongContainer.copy(alpha = 0.5f)
                                    isPicked -> palette.primaryContainer.copy(alpha = 0.5f)
                                    else -> palette.surface
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.2.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable(enabled = !isSubmitted) {
                                            onSelectOption(concept.conceptId, opt.id, isMulti)
                                        }
                                ) {
                                    Text(
                                        text = opt.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            if (!isSubmitted) {
                                ForgeSecondaryButton(
                                    text = "Check Decision",
                                    enabled = selectedIds.isNotEmpty(),
                                    onClick = { onSubmitCard(concept.conceptId) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (!linkedCard.card.explanation.isNullOrBlank()) {
                                Text(
                                    text = linkedCard.card.explanation.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            ForgeGradientButton(
                text = "Continue to Debrief",
                onClick = onContinueToDebrief,
                modifier = Modifier.fillMaxWidth(),
                testTag = "station_decide_continue_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DebriefPhaseContent(
    session: StationSessionUiState,
    passThreshold: Int,
    borderlineThreshold: Int,
    onSelectRating: (AnkiRating) -> Unit,
    onToggleCreateMissCards: (Boolean) -> Unit,
    onCommit: () -> Unit,
    onExit: () -> Unit
) {
    val palette = ForgeTheme.palette
    val score = session.evaluateCurrentScore(passThreshold, borderlineThreshold)
    val confirmedNotFound = remember(session.confirmedStates, session.stationWithConcepts) {
        session.stationWithConcepts.orderedConcepts().filter {
            (session.confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.NOT_FOUND
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 800.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SessionHeaderBar(
            title = "Debrief & Schedule",
            subtitle = session.stationWithConcepts.station.title,
            onClose = onExit
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${score.overallPercent}% • ${score.band.label}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when (score.band) {
                            StationBand.PASS -> palette.correct
                            StationBand.BORDERLINE -> palette.warning
                            StationBand.FAIL -> palette.wrong
                        }
                    )
                    if (score.cappedByCritical) {
                        Text(
                            text = "Capped at Borderline due to confirmed missed critical item(s).",
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                            color = palette.wrong
                        )
                    }
                    score.sectionPercentages.forEach { (sec, pct) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(sec, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                Text("$pct%", style = ForgeTheme.extendedTypography.numericSmall, color = palette.accentText)
                            }
                            ForgeProgressBar(progress = pct / 100f, height = 7.dp)
                        }
                    }
                }
            }

            ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HOW DID THIS STATION FEEL?",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnkiRating.entries.forEach { rating ->
                            ForgeFilterChip(
                                text = rating.label,
                                selected = session.selectedRating == rating,
                                onClick = { onSelectRating(rating) },
                                modifier = Modifier.weight(1f),
                                testTag = "station_debrief_rating_${rating.name}"
                            )
                        }
                    }
                }
            }

            ForgeElevatedCard(elevationLevel = ForgeElevationLevel.LEVEL_1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Convert Confirmed Misses to Flashcards",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (confirmedNotFound.isEmpty()) {
                                    "Zero confirmed misses — no recall cards needed."
                                } else {
                                    "Creates ${confirmedNotFound.size} recall card(s) in 'Station Misses' (matcher-only misses ignored)."
                                },
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary
                            )
                        }
                        ForgeSwitch(
                            checked = session.createMissCardsOnDebrief && confirmedNotFound.isNotEmpty(),
                            enabled = confirmedNotFound.isNotEmpty(),
                            onCheckedChange = onToggleCreateMissCards
                        )
                    }
                }
            }

            ForgeGradientButton(
                text = if (session.isSubmittingDebrief) "Saving..." else "Complete & Schedule",
                enabled = !session.isSubmittingDebrief,
                onClick = onCommit,
                modifier = Modifier.fillMaxWidth(),
                testTag = "station_commit_debrief_button"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CompletedPhaseContent(
    session: StationSessionUiState,
    passThreshold: Int,
    borderlineThreshold: Int,
    onDone: () -> Unit
) {
    val palette = ForgeTheme.palette
    val outcome = session.debriefOutcome
    val score = session.evaluateCurrentScore(passThreshold, borderlineThreshold)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(ForgeTheme.spacing.lg),
        contentAlignment = Alignment.Center
    ) {
        ForgeElevatedCard(
            elevationLevel = ForgeElevationLevel.LEVEL_2,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("station_completed_summary_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ForgeTheme.spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = palette.correct,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Station Logged!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary
                )
                if (outcome != null) {
                    Text(
                        text = "${score.overallPercent}% • ${score.band.label} • +${outcome.xpGained} XP",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentText
                    )
                    Text(
                        text = "Next station review: ${outcome.scheduleIntervalLabel} • New cards added to Station Misses: ${outcome.createdMissCardIds.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                ForgeGradientButton(
                    text = "Back to Stations",
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "station_completed_done_button"
                )
            }
        }
    }
}
