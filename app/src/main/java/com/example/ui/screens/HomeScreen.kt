package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.InProgressSessionSnapshot
import com.example.domain.fsrs.DailyQueueBreakdown
import com.example.domain.gamification.GamificationEngine
import com.example.domain.study.StudyFilterMode
import com.example.ui.components.BackupTransferDialog
import com.example.ui.components.CardCsvImportPreviewDialog
import com.example.ui.components.ForgeDarkFab
import com.example.ui.components.ForgeDialogShell
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFlameSize
import com.example.ui.components.ForgeGoldTrophyShowcase
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeProgressBar
import com.example.ui.components.ForgeQuietTextButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.components.ForgeSectionHeader
import com.example.ui.components.ForgeSessionDisplayCache
import com.example.ui.components.ForgeStreakFlame
import com.example.ui.components.HomeQuickDeckCard
import com.example.ui.components.SessionRingProgress
import com.example.ui.components.SessionRollingNumber
import com.example.ui.components.SessionRollingNumberLong
import com.example.ui.components.StreakSevenDayStrip
import com.example.ui.components.StudyOptionsBottomSheet
import com.example.ui.components.UserLevelDisplay
import com.example.ui.components.forgeDashboardEntrance
import com.example.ui.components.formatNumber
import com.example.ui.components.rememberHeaderCollapseFraction
import com.example.ui.components.rememberScrollFabExpanded
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LogoFontPreset
import com.example.ui.util.ForgeHaptics
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.PausedItemsSummary

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val todayStat by viewModel.todayStat.collectAsState()
    val allDecks by viewModel.allDecks.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val dueUrgentDecks by viewModel.dueUrgentDecks.collectAsState()
    val allCardsWithOptions by viewModel.allCardsWithOptions.collectAsState()
    val dailyQueuePlan by viewModel.dailyQueuePlan.collectAsState()
    val dailyQueueBreakdown by viewModel.dailyQueueBreakdown.collectAsState()
    val totalDueCardsCount by viewModel.totalDueCardsCount.collectAsState()
    val deckCardCounts by viewModel.deckCardCounts.collectAsState()
    val deckProgressMap by viewModel.deckProgressMap.collectAsState()
    val allTrophies by viewModel.allTrophies.collectAsState()
    val isImporting by viewModel.isImporting.collectAsState()
    val importResults by viewModel.importResults.collectAsState()
    val pendingCardCsvPreview by viewModel.pendingCardCsvPreview.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val defaultRoundSize by viewModel.defaultRoundSize.collectAsState()
    val defaultDueOnly by viewModel.defaultDueOnly.collectAsState()
    val defaultDirectMode by viewModel.defaultDirectMode.collectAsState()
    val resumableSession by viewModel.resumableSession.collectAsState()
    val logoFontPreset by viewModel.logoFontPreset.collectAsState()
    val dueStationsCount by viewModel.dueStationsCount.collectAsState()
    val allStations by viewModel.allStationsWithConcepts.collectAsState()
    val pausedItemsSummary by viewModel.pausedItemsSummary.collectAsState()
    val showPriorityOrderNotice by viewModel.showPriorityOrderNotice.collectAsState()
    val showBackupReminderBanner by viewModel.showBackupReminderBanner.collectAsState()

    var showDueCustomizeSheet by remember { mutableStateOf(false) }
    var showLogoFontDialog by remember { mutableStateOf(false) }
    var showBacklogPickerDialog by remember { mutableStateOf(false) }
    var showPausedItemsDialog by remember { mutableStateOf(false) }
    var showBackupTransferDialog by remember { mutableStateOf(false) }

    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current
    val widthClass = ForgeTheme.widthClass
    val bottomClearance = ForgeTheme.bottomBarClearance

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.prepareCardCsvImportPreview(uris, destinationFolderId = null)
        }
    }

    val isLoaded = userProfile != null
    val totalXp = userProfile?.totalXp ?: 0L
    val levelInfo = GamificationEngine.getLevelInfo(totalXp)
    val dailyStreak = userProfile?.dailyStreak ?: 0
    val correctStreak = userProfile?.currentCorrectStreak ?: 0
    val questionsToday = todayStat?.questionsCompleted ?: 0
    val xpToday = todayStat?.xpEarned ?: 0

    val nextDailyQuestionsGoal = remember(allTrophies) {
        allTrophies
            .filter { it.category == "DAILY_QUESTIONS" && !it.isUnlocked }
            .minByOrNull { it.targetValue }
            ?.targetValue
    }

    val scrollState = rememberScrollState()
    val collapseFraction by rememberHeaderCollapseFraction(scrollState)
    val fabVisible by rememberScrollFabExpanded(scrollState)

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (reducedMotion) scrollState.scrollTo(0) else scrollState.animateScrollTo(0)
        }
    }

    val horizontalMargin = if (widthClass == ForgeWidthClass.COMPACT) spacing.lg else spacing.xl

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { },
        screenTag = "home",
        modifier = modifier
    ) {
        ForgeScreenBackground(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .displayCutoutPadding()
            ) {
                // Pinned Collapsible Header: QUIZFORGE wordmark (tap to pick artistic font) + Settings gear
                HomeTopHeader(
                    collapseFraction = collapseFraction,
                    horizontalMargin = horizontalMargin,
                    logoFontPreset = logoFontPreset,
                    onLogoClick = { showLogoFontDialog = true },
                    onOpenSettings = { viewModel.openSettings() }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val maxContainerWidth = if (widthClass == ForgeWidthClass.EXPANDED) 1140.dp else 720.dp

                    Column(
                        modifier = Modifier
                            .widthIn(max = maxContainerWidth)
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                start = horizontalMargin,
                                end = horizontalMargin,
                                top = spacing.xs,
                                bottom = spacing.md
                            )
                    ) {
                        val statusColumnContent: @Composable (Modifier) -> Unit = { colModifier ->
                            Column(
                                modifier = colModifier,
                                verticalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                // 1. Compact Level + Streak Strip
                                HomeCompactLevelStreakStrip(
                                    level = levelInfo.currentLevel,
                                    totalXp = totalXp,
                                    xpToday = xpToday,
                                    progressXp = levelInfo.currentLevelProgressXp,
                                    neededXp = (levelInfo.nextLevelRequiredXp - levelInfo.currentLevelBaseXp).coerceAtLeast(1L),
                                    progressFraction = levelInfo.progressFraction,
                                    dailyStreak = dailyStreak,
                                    questionsToday = questionsToday,
                                    dailyGoal = nextDailyQuestionsGoal,
                                    correctStreak = correctStreak,
                                    isLoaded = isLoaded,
                                    isDarkMode = isDarkMode,
                                    modifier = Modifier.forgeDashboardEntrance(index = 0)
                                )

                                // Optional paused items summary pill
                                if (pausedItemsSummary.totalCount > 0) {
                                    HomePausedItemsPillCard(
                                        count = pausedItemsSummary.totalCount,
                                        onClick = { showPausedItemsDialog = true }
                                    )
                                }

                                // 2. Auto-saved Resume Quiz Card (if unfinished session exists)
                                resumableSession?.let { savedSession ->
                                    HomeResumeQuizCard(
                                        snapshot = savedSession,
                                        onResume = { viewModel.resumeSavedSession() },
                                        onDiscard = { viewModel.discardResumableSession() },
                                        modifier = Modifier.forgeDashboardEntrance(index = 1)
                                    )
                                }

                                // 3. Smart Due Queue Quick-Start Card (always above the fold)
                                if (allCardsWithOptions.isNotEmpty()) {
                                    HomeDueQueueCard(
                                        totalDueCount = totalDueCardsCount,
                                        totalCardsCount = allCardsWithOptions.size,
                                        breakdown = dailyQueueBreakdown,
                                        backlogCount = dailyQueuePlan.backlogQueue.size,
                                        estimatedBacklogDays = dailyQueuePlan.estimatedBacklogDays,
                                        onStartDueNow = {
                                            if (totalDueCardsCount > 0) {
                                                viewModel.startDueQueueSession()
                                            } else {
                                                viewModel.startDueQueueSession(
                                                    viewModel.defaultStudyConfig().copy(
                                                        filterMode = StudyFilterMode.ALL_DUE_FIRST
                                                    )
                                                )
                                            }
                                        },
                                        onKeepGoingClick = { showBacklogPickerDialog = true },
                                        onCustomizeClick = { showDueCustomizeSheet = true },
                                        modifier = Modifier.forgeDashboardEntrance(index = 1)
                                    )
                                }

                                // Optional dismissible priority queue notice
                                if (showPriorityOrderNotice && totalDueCardsCount > 0) {
                                    HomePriorityOrderNoticeCard(
                                        onDismiss = { viewModel.dismissPriorityOrderNotice() }
                                    )
                                }

                                // Optional dismissible backup reminder banner
                                if (showBackupReminderBanner) {
                                    HomeBackupReminderCard(
                                        onExportBackup = { showBackupTransferDialog = true },
                                        onDismiss = { viewModel.dismissBackupReminder() }
                                    )
                                }

                                // 4. Dedicated Station Mode Quick-Start Card
                                if (allStations.isNotEmpty()) {
                                    HomeStationModeCard(
                                        dueStationsCount = dueStationsCount,
                                        totalStationsCount = allStations.size,
                                        onStartNext = { viewModel.startNextDueStation() },
                                        onOpenHub = { viewModel.openStationsHub() }
                                    )
                                }
                            }
                        }

                    val studyDecksSectionContent: @Composable (Modifier) -> Unit = { deckModifier ->
                        Column(modifier = deckModifier) {
                            ForgeSectionHeader(
                                title = "Study Decks",
                                actionLabel = "View All (${formatNumber(allDecks.size)})",
                                onActionClick = { viewModel.selectTab(AppTab.DECKS) }
                            )

                            Spacer(modifier = Modifier.height(spacing.xs))

                            if (allDecks.isEmpty()) {
                                ForgeEmptyState(
                                    icon = Icons.Default.Style,
                                    title = "No Decks Yet",
                                    description = "Import a CSV deck or create your own flashcards to begin studying.",
                                    actionText = "Import CSV",
                                    onActionClick = {
                                        csvPickerLauncher.launch(
                                            arrayOf("text/*", "text/comma-separated-values", "application/csv", "*/*")
                                        )
                                    },
                                    illustrationRes = R.drawable.img_empty_library,
                                    modifier = Modifier.forgeDashboardEntrance(index = 4)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val prioritizedDecks = remember(dueUrgentDecks, allDecks) {
                                        if (dueUrgentDecks.isNotEmpty()) dueUrgentDecks else allDecks
                                    }
                                    prioritizedDecks.take(3).forEachIndexed { index, deck ->
                                        HomeQuickDeckCard(
                                            deck = deck,
                                            cardCount = deckCardCounts[deck.id] ?: 0,
                                            duePercentage = deckProgressMap[deck.id]?.duePercentage,
                                            onCardClick = { viewModel.openDeckDetail(deck) },
                                            onPlayClick = { viewModel.startDeckSession(deck) },
                                            modifier = Modifier.forgeDashboardEntrance(index = index + 4)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (widthClass == ForgeWidthClass.EXPANDED) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_expanded_two_column"),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                            verticalAlignment = Alignment.Top
                        ) {
                            statusColumnContent(Modifier.weight(1.06f))
                            studyDecksSectionContent(Modifier.weight(0.94f))
                        }
                    } else {
                        statusColumnContent(Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(spacing.xl))
                        studyDecksSectionContent(Modifier.fillMaxWidth())
                    }

                    // Bottom clearance so last card scrolls above floating nav + CSV FAB
                    Spacer(modifier = Modifier.height(bottomClearance + 76.dp))
                }
            }
        }

        // Floating CSV Import button
        AnimatedVisibility(
            visible = fabVisible,
            enter = if (reducedMotion) {
                fadeIn(ForgeMotion.reducedMotionTween())
            } else {
                scaleIn(ForgeMotion.snappySpring()) + fadeIn(tween(ForgeMotion.DurationFast))
            },
            exit = if (reducedMotion) {
                fadeOut(ForgeMotion.reducedMotionTween())
            } else {
                scaleOut(ForgeMotion.snappySpring()) + fadeOut(tween(ForgeMotion.DurationFast))
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = spacing.lg,
                    bottom = if (widthClass == ForgeWidthClass.COMPACT) 88.dp else spacing.lg
                )
        ) {
            ForgeDarkFab(
                onClick = {
                    csvPickerLauncher.launch(
                        arrayOf("text/*", "text/comma-separated-values", "application/csv", "*/*")
                    )
                },
                testTag = "upload_csv_button"
            )
        }

        if (isImporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                ForgeElevatedCard(
                    modifier = Modifier.padding(spacing.xxl),
                    elevationLevel = ForgeElevationLevel.LEVEL_3
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = palette.primarySolid)
                        Spacer(modifier = Modifier.height(spacing.md))
                        Text(
                            text = "Importing CSV Deck...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Parsing questions and options",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }

    pendingCardCsvPreview?.let { preview ->
        CardCsvImportPreviewDialog(
            preview = preview,
            allFolders = allFolders,
            onChangeDestination = { viewModel.changeCardCsvPreviewDestination(it) },
            onConfirmImport = { viewModel.confirmCardCsvPreviewImport() },
            onDismiss = { viewModel.dismissCardCsvPreview() }
        )
    }

    importResults?.let { results ->
        com.example.ui.components.CsvImportSummaryDialog(
            results = results,
            onDismiss = { viewModel.clearImportSummary() },
            onOpenLibrary = {
                viewModel.clearImportSummary()
                viewModel.selectTab(AppTab.DECKS)
            },
            deckColorsByName = allDecks.associate { it.name to it.colorHex }
        )
    }

    if (showDueCustomizeSheet) {
        val initialConfig = remember(defaultRoundSize, defaultDueOnly, defaultDirectMode) {
            viewModel.defaultStudyConfig()
        }
        StudyOptionsBottomSheet(
            title = "Customize Review Queue",
            availableCards = allCardsWithOptions,
            initialConfig = initialConfig,
            onDismiss = { showDueCustomizeSheet = false },
            onStartSession = { config, saveAsDefault ->
                if (saveAsDefault) {
                    viewModel.saveStudyConfigAsDefaults(config)
                }
                showDueCustomizeSheet = false
                viewModel.startDueQueueSession(config)
            }
        )
    }

    if (showBacklogPickerDialog && dailyQueuePlan.backlogQueue.isNotEmpty()) {
        HomeBacklogPickerDialog(
            backlogCount = dailyQueuePlan.backlogQueue.size,
            estimatedDays = dailyQueuePlan.estimatedBacklogDays,
            onPickCount = { limit ->
                showBacklogPickerDialog = false
                viewModel.startKeepGoingBacklogSession(maxCards = limit)
            },
            onDismiss = { showBacklogPickerDialog = false }
        )
    }

    if (showPausedItemsDialog) {
        HomePausedItemsDialog(
            summary = pausedItemsSummary,
            onResumeFolder = { viewModel.setFolderPaused(it, paused = false) },
            onResumeDeck = { viewModel.setDeckPaused(it, paused = false) },
            onResumeStationFolder = { viewModel.setStationFolderPaused(it, paused = false) },
            onResumeStation = { viewModel.setStationPaused(it, paused = false) },
            onDismiss = { showPausedItemsDialog = false }
        )
    }

    if (showBackupTransferDialog) {
        BackupTransferDialog(
            viewModel = viewModel,
            decks = allDecks,
            onDismiss = { showBackupTransferDialog = false }
        )
    }

    if (showLogoFontDialog) {
        LogoFontPickerDialog(
            currentPreset = logoFontPreset,
            onSelect = { preset ->
                viewModel.setLogoFontPreset(preset)
            },
            onDismiss = { showLogoFontDialog = false }
        )
    }
    } // end ForgeErrorBoundary
}

@Composable
private fun HomeResumeQuizCard(
    snapshot: InProgressSessionSnapshot,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_resume_quiz_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_2,
        borderColor = palette.xpGold.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.xpGoldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = palette.xpGold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Resume Quiz",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.xpGold
                )
                Text(
                    text = snapshot.sourceName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Question ${snapshot.displayQuestionNumber} of ${snapshot.displayTotalQuestions}" +
                        if (snapshot.sessionTotalXp > 0) " • +${formatNumber(snapshot.sessionTotalXp)} XP" else "",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ForgeIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Discard saved quiz",
                onClick = onDiscard,
                size = 48.dp,
                iconSize = 18.dp,
                testTag = "discard_resume_quiz_button"
            )

            ForgeGradientButton(
                text = "Resume",
                onClick = onResume,
                testTag = "resume_quiz_button"
            )
        }
    }
}

@Composable
private fun HomeDueQueueCard(
    totalDueCount: Int,
    totalCardsCount: Int,
    breakdown: DailyQueueBreakdown,
    backlogCount: Int,
    estimatedBacklogDays: Int,
    onStartDueNow: () -> Unit,
    onKeepGoingClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val hasDue = totalDueCount > 0

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_due_queue_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_2,
        borderColor = if (hasDue) {
            palette.primarySolid.copy(alpha = 0.40f)
        } else {
            Color(0xFFD99B16).copy(alpha = 0.46f)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (hasDue) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        ForgeGoldTrophyShowcase(
                            boxSize = 52.dp,
                            trophySize = 34.dp,
                            modifier = Modifier.testTag("home_caught_up_trophy")
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (hasDue) "Today's Review Queue" else "All Caught Up",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (hasDue) {
                                "${formatNumber(totalDueCount)} in Today Queue"
                            } else {
                                "0 cards due • ${formatNumber(totalCardsCount)} ready for practice ahead"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(ForgeTheme.radii.pill),
                    color = if (hasDue) palette.primaryContainer else palette.correctContainer,
                    modifier = Modifier.testTag("home_due_queue_count")
                ) {
                    Text(
                        text = if (hasDue) "${formatNumber(totalDueCount)} Due" else "0 Due",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasDue) palette.onPrimaryContainer else palette.correct,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Anki New / Learning / Review Queue Breakdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_due_breakdown_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DueQueuePill(
                    label = "${formatNumber(breakdown.newDue)} New",
                    containerColor = palette.primaryContainer,
                    contentColor = palette.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                DueQueuePill(
                    label = "${formatNumber(breakdown.learningDue)} Learn",
                    containerColor = palette.warningContainer,
                    contentColor = palette.warning,
                    modifier = Modifier.weight(1f)
                )
                DueQueuePill(
                    label = "${formatNumber(breakdown.reviewDue)} Due",
                    containerColor = palette.correctContainer,
                    contentColor = palette.correct,
                    modifier = Modifier.weight(1f)
                )
            }

            if (backlogCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceTinted)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Backlog: ${formatNumber(backlogCount)}, about $estimatedBacklogDays ${if (estimatedBacklogDays == 1) "day" else "days"} to clear",
                        style = ForgeTheme.extendedTypography.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ForgeSecondaryButton(
                        text = "Keep going",
                        onClick = onKeepGoingClick,
                        testTag = "home_keep_going_button"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasDue) {
                    ForgeGradientButton(
                        text = "Review Due",
                        onClick = onStartDueNow,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = palette.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "home_review_due_button"
                    )
                } else {
                    ForgeSecondaryButton(
                        text = "Practice Ahead",
                        onClick = onStartDueNow,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1f),
                        testTag = "home_practice_ahead_button"
                    )
                }

                ForgeIconButton(
                    icon = Icons.Default.Tune,
                    contentDescription = "Customize Study Queue",
                    onClick = onCustomizeClick,
                    testTag = "home_due_customize_button"
                )
            }
        }
    }
}

@Composable
private fun HomeStationModeCard(
    dueStationsCount: Int,
    totalStationsCount: Int,
    onStartNext: () -> Unit,
    onOpenHub: () -> Unit
) {
    val palette = ForgeTheme.palette
    val hasDue = dueStationsCount > 0
    ForgeElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_station_mode_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = if (hasDue) palette.primarySolid.copy(alpha = 0.35f) else palette.outline
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ForgeTheme.spacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = palette.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Stations: ${formatNumber(dueStationsCount)} due",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "${formatNumber(totalStationsCount)} OSCE scenarios • 5-min free recall",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ForgeQuietTextButton(
                text = "Open Hub",
                onClick = onOpenHub,
                testTag = "home_station_hub_button"
            )
            ForgeGradientButton(
                text = "Start",
                onClick = onStartNext,
                testTag = "home_station_start_button"
            )
        }
    }
}

@Composable
private fun HomePausedItemsPillCard(
    count: Int,
    onClick: () -> Unit
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.warningContainer.copy(alpha = if (palette.isDark) 0.38f else 0.55f),
        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("home_paused_items_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PauseCircleOutline,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$count paused item${if (count == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.warning
                )
            }
            Text(
                text = "Manage / Resume",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun HomePriorityOrderNoticeCard(onDismiss: () -> Unit) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.primaryContainer.copy(alpha = if (palette.isDark) 0.45f else 0.65f),
        border = BorderStroke(1.dp, palette.primarySolid.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_priority_order_notice")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Today's queue is ordered by lapsed cards, overdue ratio, recent misses, and exam deadlines.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            ForgeQuietTextButton(
                text = "OK",
                onClick = onDismiss,
                testTag = "dismiss_priority_notice_button"
            )
        }
    }
}

@Composable
private fun HomeBackupReminderCard(
    onExportBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceRaised,
        border = BorderStroke(1.dp, palette.primarySolid.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_backup_reminder_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Backup,
                contentDescription = null,
                tint = palette.accentText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Keep a local safety copy of your cards & progress.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            ForgeQuietTextButton(
                text = "Later",
                onClick = onDismiss,
                testTag = "home_backup_later_button"
            )
            ForgeSecondaryButton(
                text = "Export a backup",
                onClick = onExportBackup,
                testTag = "home_backup_export_button"
            )
        }
    }
}

@Composable
private fun HomeBacklogPickerDialog(
    backlogCount: Int,
    estimatedDays: Int,
    onPickCount: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    ForgeDialogShell(
        title = "Keep Going • Backlog",
        subtitle = "$backlogCount overdue cards waiting (~$estimatedDays days at your daily limit)",
        onDismissRequest = onDismiss,
        confirmButton = {},
        headerIconVector = Icons.Default.AutoAwesome,
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(25 to "25 cards", 50 to "50 cards", 100 to "100 cards", null to "All $backlogCount cards").forEach { (limit, label) ->
                if (limit == null || backlogCount > limit) {
                    ForgeSecondaryButton(
                        text = label,
                        onClick = { onPickCount(limit) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "backlog_pick_${limit ?: "all"}"
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePausedItemsDialog(
    summary: PausedItemsSummary,
    onResumeFolder: (Long) -> Unit,
    onResumeDeck: (Long) -> Unit,
    onResumeStationFolder: (Long) -> Unit,
    onResumeStation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    ForgeDialogShell(
        title = "Paused Items (${summary.totalCount})",
        subtitle = "Paused items are hidden from Daily Queue, Random, Weakest, and Forecast until resumed.",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.PauseCircleOutline,
        headerIconTint = palette.warning,
        headerIconBg = palette.warningContainer,
        confirmButton = {
            ForgeGradientButton(text = "Done", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            summary.pausedFolders.forEach { folder ->
                PausedRowItem(title = folder.name, kind = "Folder") { onResumeFolder(folder.id) }
            }
            summary.pausedDecks.forEach { deck ->
                PausedRowItem(title = deck.name, kind = "Deck") { onResumeDeck(deck.id) }
            }
            summary.pausedStationFolders.forEach { sf ->
                PausedRowItem(title = sf.name, kind = "Station Folder") { onResumeStationFolder(sf.id) }
            }
            summary.pausedStations.forEach { st ->
                PausedRowItem(title = st.title, kind = "Station") { onResumeStation(st.caseId) }
            }
        }
    }
}

@Composable
private fun PausedRowItem(
    title: String,
    kind: String,
    onResume: () -> Unit
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = kind,
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary
                )
            }
            ForgeSecondaryButton(
                text = "Resume",
                icon = Icons.Default.PlayCircleOutline,
                onClick = onResume
            )
        }
    }
}

@Composable
private fun DueQueuePill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = ForgeTheme.extendedTypography.caption,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun HomeTopHeader(
    collapseFraction: Float,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    logoFontPreset: LogoFontPreset,
    onLogoClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    val fraction = collapseFraction.coerceIn(0f, 1f)
    val bgAlpha = fraction * 0.92f
    val topPad = lerpDp(8.dp, 4.dp, fraction)
    val bottomPad = lerpDp(6.dp, 4.dp, fraction)
    val wordmarkScale = 1f - (0.08f * fraction)

    var gearQuarterTurns by remember { mutableIntStateOf(0) }
    val gearRotationDeg by animateFloatAsState(
        targetValue = gearQuarterTurns * 90f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "SettingsGearRotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface.copy(alpha = bgAlpha))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = horizontalMargin,
                    end = horizontalMargin,
                    top = topPad,
                    bottom = bottomPad
                )
                .testTag("home_header_row"),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                val textMeasurer = rememberTextMeasurer()
                val density = LocalDensity.current
                val maxWidthPx = with(density) { maxWidth.toPx() }
                val wordmarkMetricsStyle = remember(logoFontPreset) {
                    TextStyle(
                        fontFamily = logoFontPreset.fontFamily,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = logoFontPreset.letterSpacingEm.em,
                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.None
                        )
                    )
                }
                val fittedFontSize = remember(maxWidthPx, density.fontScale, logoFontPreset) {
                    if (maxWidthPx <= 0f) {
                        logoFontPreset.maxSp.coerceAtMost(26f).sp
                    } else {
                        val maxWidthInt = maxWidthPx.toInt().coerceAtLeast(1)
                        val startSp = logoFontPreset.maxSp
                        val candidates = generateSequence(startSp) { (it - 1f).takeIf { n -> n >= 16f } }.toList()
                        candidates.firstOrNull { candidateSp ->
                            val result = textMeasurer.measure(
                                text = AnnotatedString("QUIZFORGE"),
                                style = wordmarkMetricsStyle.copy(
                                    fontSize = candidateSp.sp,
                                    lineHeight = (candidateSp * 1.45f).sp
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                constraints = Constraints(maxWidth = maxWidthInt)
                            )
                            result.lineCount == 1 &&
                                !result.didOverflowHeight &&
                                result.getLineRight(0) <= maxWidthPx
                        }?.sp ?: 16.sp
                    }
                }

                Text(
                    text = "QUIZFORGE",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    style = wordmarkMetricsStyle.copy(
                        brush = palette.textGradientBrush,
                        fontSize = fittedFontSize,
                        lineHeight = (fittedFontSize.value * 1.45f).sp
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Choose QUIZFORGE logo font"
                        ) {
                            ForgeHaptics.tick(view)
                            onLogoClick()
                        }
                        .graphicsLayer {
                            scaleX = wordmarkScale
                            scaleY = wordmarkScale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .testTag("home_wordmark")
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceRaised)
                    .border(1.dp, palette.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        ForgeHaptics.tap(view)
                        gearQuarterTurns += 1
                        onOpenSettings()
                    }
                    .testTag("settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = palette.textSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = gearRotationDeg }
                        .testTag("settings_gear_icon")
                )
            }
        }
    }
}

@Composable
private fun LogoFontPickerDialog(
    currentPreset: LogoFontPreset,
    onSelect: (LogoFontPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette

    ForgeDialogShell(
        title = "QUIZFORGE Logo Font",
        subtitle = "Choose an artistic display typeface for your home wordmark and launch crest.",
        onDismissRequest = onDismiss,
        confirmButton = {
            ForgeGradientButton(
                text = "Done",
                onClick = onDismiss,
                testTag = "home_logo_font_done_button"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogoFontPreset.entries.forEach { preset ->
                val isSelected = preset == currentPreset
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) palette.primaryContainer else palette.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.primarySolid else palette.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelect(preset)
                        }
                        .testTag("home_logo_font_${preset.id}")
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
                                text = "QUIZFORGE",
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(
                                    fontFamily = preset.fontFamily,
                                    fontSize = 18.sp,
                                    letterSpacing = preset.letterSpacingEm.em,
                                    brush = palette.textGradientBrush
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${preset.label} • ${preset.styleTag}",
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.accessibleLinearBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected font",
                                    tint = palette.onGradient,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCompactLevelStreakStrip(
    level: Int,
    totalXp: Long,
    xpToday: Int,
    progressXp: Long,
    neededXp: Long,
    progressFraction: Float,
    dailyStreak: Int,
    questionsToday: Int,
    dailyGoal: Int?,
    correctStreak: Int,
    isLoaded: Boolean,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val studiedToday = questionsToday > 0

    val heroTintBrush = Brush.linearGradient(
        colors = listOf(
            palette.primaryContainer.copy(alpha = if (palette.isDark) 0.42f else 0.60f),
            palette.surfaceRaised
        )
    )

    // Pop and shimmer "+X XP Today" chip only when XP Today increases
    val chipScale = remember { Animatable(1f) }
    val chipShimmer = remember { Animatable(-1f) }

    LaunchedEffect(xpToday, isLoaded) {
        if (!isLoaded) return@LaunchedEffect
        val stored = ForgeSessionDisplayCache.getLastInt("home_xp_today_pop")
        if (stored != null && xpToday > stored && !reducedMotion) {
            chipShimmer.snapTo(-0.4f)
            chipScale.snapTo(1f)
            chipScale.animateTo(1.14f, ForgeMotion.bouncySpring())
            chipScale.animateTo(1f, ForgeMotion.snappySpring())
            chipShimmer.animateTo(1.5f, tween(durationMillis = 650, easing = ForgeMotion.EasingStandard))
            chipShimmer.snapTo(-1f)
        }
        ForgeSessionDisplayCache.setLastInt("home_xp_today_pop", xpToday)
    }

    val currentMult = GamificationEngine.getStreakMultiplier(correctStreak)
    val nextThreshold = remember(correctStreak, currentMult) {
        ((correctStreak + 1)..(correctStreak + 100)).firstOrNull {
            GamificationEngine.getStreakMultiplier(it) > currentMult
        }
    }
    val remainingForNext = nextThreshold?.let { it - correctStreak }
    val nextMult = nextThreshold?.let { GamificationEngine.getStreakMultiplier(it) }
    val isMaxComboTier = nextThreshold == null

    val comboHintText = remember(isMaxComboTier, remainingForNext, nextMult) {
        if (isMaxComboTier) {
            "Max 6x combo!"
        } else {
            val multText = if ((nextMult ?: 1.0) % 1.0 == 0.0) {
                "${nextMult?.toInt()}x"
            } else {
                "${nextMult}x"
            }
            "${remainingForNext ?: 1} more for $multText"
        }
    }

    val currentMultLabel = remember(currentMult) {
        when {
            currentMult == 1.0 -> "1.0x"
            currentMult % 1.0 == 0.0 -> "${currentMult.toInt()}x"
            else -> "${currentMult}x"
        }
    }

    val flameIntensity = when {
        dailyStreak >= 7 -> 3
        dailyStreak > 0 -> 2
        else -> 0
    }

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_level_streak_strip"),
        elevationLevel = ForgeElevationLevel.LEVEL_2,
        borderBrush = palette.accessibleLinearBrush
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroTintBrush)
                .padding(ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Level ring + Lv. X + Total XP + "+X XP Today" gold chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SessionRingProgress(
                    cacheKey = "home_level_ring",
                    progress = progressFraction,
                    isLoaded = isLoaded,
                    size = 48.dp,
                    strokeWidth = 4.5.dp
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accessibleLinearBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.onGradient,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    UserLevelDisplay(
                        level = level,
                        fontSize = if (level >= 100) 19.sp else 21.sp,
                        isDarkMode = isDarkMode
                    )
                    SessionRollingNumberLong(
                        cacheKey = "home_total_xp",
                        targetValue = totalXp,
                        isLoaded = isLoaded,
                        suffix = " Total XP",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("home_total_xp_text")
                    )
                }

                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = chipScale.value
                            scaleY = chipScale.value
                        }
                        .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                        .background(palette.xpGoldContainer)
                        .border(
                            width = 1.dp,
                            color = palette.xpGold.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(ForgeTheme.radii.pill)
                        )
                        .drawWithContent {
                            drawContent()
                            if (chipShimmer.value >= -0.4f) {
                                val cx = size.width * chipShimmer.value
                                val band = size.width * 0.35f
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.48f),
                                            Color.Transparent
                                        ),
                                        startX = cx - band,
                                        endX = cx + band
                                    )
                                )
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("home_xp_today_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.xpGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    SessionRollingNumber(
                        cacheKey = "home_xp_today",
                        targetValue = xpToday,
                        isLoaded = isLoaded,
                        prefix = "+",
                        suffix = " XP Today",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.xpGold
                    )
                }
            }

            // Compact Level XP Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Level ${level + 1} Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatNumber(progressXp)} / ${formatNumber(neededXp)} XP",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("home_level_xp_fraction")
                    )
                }

                ForgeProgressBar(
                    progress = progressFraction,
                    modifier = Modifier.fillMaxWidth(),
                    height = 9.dp
                )
            }

            // Unified Streak + Daily Output + Combo Strip inside subtle tinted block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface.copy(alpha = if (palette.isDark) 0.52f else 0.78f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ForgeStreakFlame(
                        size = ForgeFlameSize.SMALL,
                        intensity = flameIntensity,
                        modifier = Modifier.testTag("home_streak_flame")
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SessionRollingNumber(
                            cacheKey = "home_daily_streak",
                            targetValue = dailyStreak,
                            isLoaded = isLoaded,
                            style = ForgeTheme.extendedTypography.numericMedium.copy(fontSize = 18.sp),
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("home_streak_count")
                        )
                        Text(
                            text = if (dailyStreak == 1) "day" else "days",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    val statusBg = when {
                        studiedToday -> palette.correctContainer
                        dailyStreak > 0 -> palette.warningContainer
                        else -> palette.surfaceTinted
                    }
                    val statusFg = when {
                        studiedToday -> palette.correct
                        dailyStreak > 0 -> palette.warning
                        else -> palette.textSecondary
                    }
                    val statusText = when {
                        studiedToday -> "Streak safe today"
                        dailyStreak > 0 -> "Study today to keep your streak alive"
                        else -> "Study 1 question today to ignite your streak"
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                            .background(statusBg)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("home_streak_status_pill"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (studiedToday || dailyStreak > 0) {
                            Icon(
                                imageVector = if (studiedToday) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = statusText,
                            style = ForgeTheme.extendedTypography.caption,
                            fontWeight = FontWeight.Bold,
                            color = statusFg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                StreakSevenDayStrip(
                    dailyStreak = dailyStreak,
                    questionsToday = questionsToday
                )

                // Compact Daily Questions Goal + Combo Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceTinted)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("home_questions_today_tile"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (dailyGoal != null && dailyGoal > 0) {
                            val goalFraction = (questionsToday.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
                            SessionRingProgress(
                                cacheKey = "home_daily_q_ring",
                                progress = goalFraction,
                                isLoaded = isLoaded,
                                size = 30.dp,
                                strokeWidth = 3.5.dp,
                                sweepColors = listOf(palette.correct, palette.gradientStart),
                                modifier = Modifier.testTag("home_daily_q_goal_ring")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Daily goal progress",
                                    tint = palette.correct,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.correct,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            SessionRollingNumber(
                                cacheKey = "home_questions_today",
                                targetValue = questionsToday,
                                isLoaded = isLoaded,
                                suffix = " today",
                                style = ForgeTheme.extendedTypography.numericSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (dailyGoal != null && dailyGoal > 0) {
                                    "Next trophy: ${formatNumber(questionsToday)} / ${formatNumber(dailyGoal)}"
                                } else {
                                    "Completed today"
                                },
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isMaxComboTier) palette.xpGoldContainer else palette.surfaceTinted)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("home_combo_tile"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isMaxComboTier) palette.xpGold.copy(alpha = 0.22f) else palette.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (isMaxComboTier) palette.xpGold else palette.accentText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$currentMultLabel Combo",
                                style = ForgeTheme.extendedTypography.numericSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isMaxComboTier) palette.xpGold else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = comboHintText,
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
