package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entities.TrophyEntity
import com.example.domain.gamification.GamificationEngine
import com.example.ui.components.CardMaturityBreakdownCard
import com.example.ui.components.CorrectWrongSplitBar
import com.example.ui.components.CrownRecordIcon
import com.example.ui.components.DashboardTrophyCard
import com.example.ui.components.EditUserNameDialog
import com.example.ui.components.ForgeCollapsibleHeader
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFlameSize
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeProgressBar
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSegmentedControl
import com.example.ui.components.ForgeStreakFlame
import com.example.ui.components.PersonalBestBadge
import com.example.ui.components.ReviewForecastChartCard
import com.example.ui.components.SessionRingProgress
import com.example.ui.components.SessionRollingNumber
import com.example.ui.components.SessionRollingNumberLong
import com.example.ui.components.SevenDayActivityChart
import com.example.ui.components.TrophyDetailBottomSheet
import com.example.ui.components.TrophySummaryHeaderCard
import com.example.ui.components.TrophyTierFilterRow
import com.example.ui.components.TrueRetentionCard
import com.example.ui.components.UserLevelDisplay
import com.example.ui.components.forgeDashboardEntrance
import com.example.ui.components.formatNumber
import com.example.ui.components.rememberHeaderCollapseFraction
import com.example.ui.theme.AntonioFontFamily
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.util.ForgeHaptics
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val allTrophies by viewModel.allTrophies.collectAsState()
    val allDecks by viewModel.allDecks.collectAsState()
    val allSessions by viewModel.allSessions.collectAsState()
    val weakestCards by viewModel.weakestCards.collectAsState()
    val weakestDecks by viewModel.weakestDecks.collectAsState()
    val dailyStats by viewModel.repository.getDailyStatsFlow().collectAsState(initial = emptyList())
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val cardMaturityBreakdown by viewModel.cardMaturityBreakdown.collectAsState()
    val forecastSummary by viewModel.forecastSummary.collectAsState()
    val forecast14Days = forecastSummary.buckets
    val trueRetentionStats by viewModel.trueRetentionStats.collectAsState()

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Statistics, 1 = Trophies, 2 = History
    var selectedTierFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedTrophyDetail by remember { mutableStateOf<TrophyEntity?>(null) }
    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }

    val statsListState = rememberLazyListState()
    val trophyListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val statsCollapse by rememberHeaderCollapseFraction(statsListState)
    val trophyCollapse by rememberHeaderCollapseFraction(trophyListState)
    val historyCollapse by rememberHeaderCollapseFraction(historyListState)
    val collapseFraction = when (selectedSubTab) {
        0 -> statsCollapse
        1 -> trophyCollapse
        else -> historyCollapse
    }

    val reducedMotion = LocalReducedMotion.current
    val bottomClearance = ForgeTheme.bottomBarClearance
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            val targetState = when (selectedSubTab) {
                0 -> statsListState
                1 -> trophyListState
                else -> historyListState
            }
            if (reducedMotion) targetState.scrollToItem(0) else targetState.animateScrollToItem(0)
        }
    }

    val isProfileLoaded = userProfile != null
    val isTrophiesLoaded = allTrophies.isNotEmpty() || isProfileLoaded
    val totalXp = userProfile?.totalXp ?: 0L
    val levelInfo = GamificationEngine.getLevelInfo(totalXp)
    val totalAnswered = userProfile?.totalQuestionsAnswered ?: 0
    val totalCorrect = userProfile?.totalCorrectQuestions ?: 0
    val totalWrong = userProfile?.totalWrongQuestions ?: 0
    val accuracy = if (totalAnswered > 0) ((totalCorrect.toDouble() / totalAnswered) * 100).toInt() else 100

    val dailyStreak = userProfile?.dailyStreak ?: 0
    val longestDailyStreak = userProfile?.longestDailyStreak ?: 0
    val currentCorrectStreak = userProfile?.currentCorrectStreak ?: 0
    val highestCorrectStreak = userProfile?.highestCorrectStreak ?: 0
    val unlockedCount = allTrophies.count { it.isUnlocked }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.selectTab(com.example.ui.viewmodels.AppTab.HOME) },
        screenTag = "profile"
    ) {
    ForgeScreenBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            ForgeCollapsibleHeader(
                title = "Profile",
                collapseFraction = collapseFraction
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .padding(horizontal = spacing.lg)
                ) {
                    // User Profile Identity Header with 68dp avatar + level ring + overlapping LVL pill
                    ProfileIdentityHeader(
                        userName = userName,
                        level = levelInfo.currentLevel,
                        totalXp = totalXp,
                        progressFraction = levelInfo.progressFraction,
                        isLoaded = isProfileLoaded,
                        isDarkMode = isDarkMode,
                        onEditNameClick = { showEditNameDialog = true }
                    )

                    Spacer(modifier = Modifier.height(spacing.md))

                    ForgeSegmentedControl(
                        items = listOf(0, 1, 2),
                        selectedIndex = selectedSubTab,
                        onItemSelected = { selectedSubTab = it },
                        itemLabel = { idx ->
                            when (idx) {
                                0 -> "Statistics"
                                1 -> "Trophies ($unlockedCount/${allTrophies.size})"
                                else -> "History"
                            }
                        },
                        itemTestTag = { idx ->
                            when (idx) {
                                0 -> "profile_tab_stats"
                                1 -> "profile_tab_trophies"
                                else -> "profile_tab_history"
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(spacing.md))

                    AnimatedContent(
                        targetState = selectedSubTab,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade)) togetherWith
                                    fadeOut(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                val forward = targetState > initialState
                                (slideInHorizontally(
                                    animationSpec = ForgeMotion.snappySpring(),
                                    initialOffsetX = { w -> if (forward) w / 4 else -w / 4 }
                                ) + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = ForgeMotion.snappySpring(),
                                        targetOffsetX = { w -> if (forward) -w / 4 else w / 4 }
                                    ) + fadeOut(tween(140)))
                            }
                        },
                        label = "ProfileSubTabContent",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { tab ->
                        if (tab == 0) {
                            LazyColumn(
                                state = statsListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("profile_stats_list"),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "level_progression") {
                                    ProfileLevelProgressionCard(
                                        levelInfo = levelInfo,
                                        isLoaded = isProfileLoaded,
                                        modifier = Modifier.forgeDashboardEntrance(index = 0)
                                    )
                                }

                                item(key = "streak_metrics") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max)
                                            .forgeDashboardEntrance(index = 1),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ProfileDailyStreakCard(
                                            dailyStreak = dailyStreak,
                                            longestDailyStreak = longestDailyStreak,
                                            isLoaded = isProfileLoaded,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )

                                        ProfileCorrectStreakCard(
                                            currentCorrectStreak = currentCorrectStreak,
                                            highestCorrectStreak = highestCorrectStreak,
                                            isLoaded = isProfileLoaded,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }

                                item(key = "question_accuracy_metrics") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max)
                                            .forgeDashboardEntrance(index = 2),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ProfileQuestionsCard(
                                            totalAnswered = totalAnswered,
                                            totalCorrect = totalCorrect,
                                            totalWrong = totalWrong,
                                            isLoaded = isProfileLoaded,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )

                                        ProfileAccuracyCard(
                                            accuracy = accuracy,
                                            totalWrong = totalWrong,
                                            isLoaded = isProfileLoaded,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }

                                if (dailyStats.isNotEmpty()) {
                                    item(key = "seven_day_chart") {
                                        SevenDayActivityChart(
                                            dailyStats = dailyStats,
                                            modifier = Modifier.forgeDashboardEntrance(index = 3)
                                        )
                                    }
                                }

                                item(key = "anki_true_retention") {
                                    TrueRetentionCard(
                                        stats = trueRetentionStats,
                                        modifier = Modifier.forgeDashboardEntrance(index = 3)
                                    )
                                }

                                if (cardMaturityBreakdown.totalCount > 0) {
                                    item(key = "anki_card_maturity") {
                                        CardMaturityBreakdownCard(
                                            maturity = cardMaturityBreakdown,
                                            modifier = Modifier.forgeDashboardEntrance(index = 4)
                                        )
                                    }
                                }

                                if (forecast14Days.isNotEmpty()) {
                                    item(key = "anki_review_forecast") {
                                        ReviewForecastChartCard(
                                            forecast = forecast14Days,
                                            pausedDueCardsCount = forecastSummary.pausedDueCardsCount,
                                            modifier = Modifier.forgeDashboardEntrance(index = 4)
                                        )
                                    }
                                }

                                item(key = "decks_loaded") {
                                    ForgeElevatedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .forgeDashboardEntrance(index = 4),
                                        elevationLevel = ForgeElevationLevel.LEVEL_1
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(ForgeTheme.spacing.md),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Style,
                                                        contentDescription = null,
                                                        tint = palette.onPrimaryContainer,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = "Total Decks Loaded",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary
                                                )
                                            }
                                            SessionRollingNumber(
                                                cacheKey = "stats_decks_count",
                                                targetValue = allDecks.size,
                                                isLoaded = true,
                                                style = ForgeTheme.extendedTypography.numericMedium,
                                                color = palette.accentText
                                            )
                                        }
                                    }
                                }

                                item(key = "stats_bottom_spacer") {
                                    Spacer(modifier = Modifier.height(bottomClearance))
                                }
                            }
                        } else if (tab == 1) {
                            val filteredTrophies = remember(allTrophies, selectedTierFilter) {
                                allTrophies.filter {
                                    selectedTierFilter == "ALL" ||
                                        it.tier.equals(selectedTierFilter, ignoreCase = true)
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("profile_trophy_room")
                            ) {
                                TrophySummaryHeaderCard(
                                    allTrophies = allTrophies,
                                    isLoaded = isTrophiesLoaded,
                                    modifier = Modifier.forgeDashboardEntrance(index = 0)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                TrophyTierFilterRow(
                                    selectedTier = selectedTierFilter,
                                    onSelectTier = { selectedTierFilter = it }
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                LazyColumn(
                                    state = trophyListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .testTag("trophy_list"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (filteredTrophies.isEmpty()) {
                                        item(key = "trophy_empty") {
                                            ForgeEmptyState(
                                                icon = Icons.Default.Person,
                                                title = "No Trophies in Filter",
                                                description = "Try selecting another tier filter to view all trophies.",
                                                illustrationRes = R.drawable.img_caught_up
                                            )
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = filteredTrophies,
                                            key = { _, trophy -> trophy.id }
                                        ) { index, trophy ->
                                            DashboardTrophyCard(
                                                trophy = trophy,
                                                onClick = { selectedTrophyDetail = trophy },
                                                modifier = Modifier
                                                    .animateItem()
                                                    .forgeDashboardEntrance(index = index.coerceAtMost(5))
                                            )
                                        }
                                    }
                                    item(key = "trophy_bottom_spacer") {
                                        Spacer(modifier = Modifier.height(bottomClearance))
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = historyListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("profile_history_list"),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "weak_spots_card") {
                                    ForgeElevatedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_weak_spots_card"),
                                        elevationLevel = ForgeElevationLevel.LEVEL_2,
                                        borderColor = if (weakestCards.isNotEmpty()) {
                                            palette.wrong.copy(alpha = 0.35f)
                                        } else null
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (weakestCards.isNotEmpty()) palette.wrongContainer
                                                                else palette.correctContainer
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (weakestCards.isNotEmpty()) {
                                                                Icons.Default.Warning
                                                            } else {
                                                                Icons.Default.CheckCircle
                                                            },
                                                            contentDescription = null,
                                                            tint = if (weakestCards.isNotEmpty()) palette.wrong else palette.correct,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            text = "Weakest Concepts",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary
                                                        )
                                                        Text(
                                                            text = if (weakestCards.isNotEmpty()) {
                                                                "${weakestCards.size} high-lapse ${if (weakestCards.size == 1) "card" else "cards"} need reinforcement"
                                                            } else {
                                                                "No missed or high-lapse cards yet"
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                }
                                            }

                                            if (weakestDecks.isNotEmpty()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    weakestDecks.take(3).forEach { summary ->
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = palette.surfaceTinted,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = summary.deck.name,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = palette.textPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                Text(
                                                                    text = "${summary.totalLapses} ${if (summary.totalLapses == 1) "lapse" else "lapses"} • ${summary.dueCards} due",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.wrong
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            ForgeGradientButton(
                                                text = if (weakestCards.isNotEmpty()) {
                                                    "Drill Weakest (${minOf(weakestCards.size, 10)})"
                                                } else {
                                                    "No Weak Cards to Drill"
                                                },
                                                onClick = { viewModel.startWeakestCardsSession() },
                                                enabled = weakestCards.isNotEmpty(),
                                                icon = {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = if (weakestCards.isNotEmpty()) palette.onGradient else palette.textTertiary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "drill_weakest_button"
                                            )
                                        }
                                    }
                                }

                                item(key = "history_section_header") {
                                    Text(
                                        text = "Recent Sessions (${allSessions.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                if (allSessions.isEmpty()) {
                                    item(key = "history_empty") {
                                        ForgeEmptyState(
                                            icon = Icons.Default.History,
                                            title = "No Sessions Logged Yet",
                                            description = "Complete a study round to inspect your accuracy, timestamps, and XP history.",
                                            illustrationRes = R.drawable.img_empty_history
                                        )
                                    }
                                } else {
                                    items(
                                        items = allSessions,
                                        key = { it.id }
                                    ) { session ->
                                        val accPct = if (session.questionsAttempted > 0) {
                                            ((session.questionsCorrect.toFloat() / session.questionsAttempted) * 100f).toInt()
                                        } else 100
                                        val sourceLabel = when (session.sourceType) {
                                            "DECK" -> "Deck"
                                            "FOLDER" -> "Folder"
                                            "RANDOM" -> "Random"
                                            "DUE_QUEUE" -> "Due Queue"
                                            "WEAK_SPOTS" -> "Weak Spots"
                                            "MISSED_REVIEW" -> "Missed Review"
                                            else -> session.sourceType
                                        }
                                        val relativeTime = DateUtils.getRelativeTimeSpanString(
                                            session.endTimestamp,
                                            System.currentTimeMillis(),
                                            DateUtils.MINUTE_IN_MILLIS
                                        ).toString()

                                        ForgeElevatedCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("session_history_item_${session.id}"),
                                            elevationLevel = ForgeElevationLevel.LEVEL_1
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = palette.primaryContainer
                                                        ) {
                                                            Text(
                                                                text = sourceLabel,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = palette.accentText,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = relativeTime,
                                                            style = ForgeTheme.extendedTypography.caption,
                                                            color = palette.textTertiary
                                                        )
                                                    }
                                                    Text(
                                                        text = session.sourceName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${session.questionsCorrect}/${session.questionsAttempted} correct ($accPct%)",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = palette.xpGoldContainer
                                                ) {
                                                    Text(
                                                        text = "+${session.xpGained} XP",
                                                        style = ForgeTheme.extendedTypography.numericSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = palette.xpGold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "history_bottom_spacer") {
                                    Spacer(modifier = Modifier.height(bottomClearance))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTrophyDetail?.let { trophy ->
        TrophyDetailBottomSheet(
            trophy = trophy,
            onDismiss = { selectedTrophyDetail = null }
        )
    }

    if (showEditNameDialog) {
        EditUserNameDialog(
            currentName = userName,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                viewModel.setUserName(newName)
                showEditNameDialog = false
            }
        )
    }
    }
}

@Composable
private fun ProfileIdentityHeader(
    userName: String,
    level: Int,
    totalXp: Long,
    progressFraction: Float,
    isLoaded: Boolean,
    isDarkMode: Boolean,
    onEditNameClick: () -> Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val avatarScale = remember { Animatable(1f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .graphicsLayer {
                    scaleX = avatarScale.value
                    scaleY = avatarScale.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    ForgeHaptics.tick(view)
                    if (!reducedMotion) {
                        scope.launch {
                            avatarScale.snapTo(0.88f)
                            avatarScale.animateTo(1f, ForgeMotion.bouncySpring())
                        }
                    }
                }
                .testTag("profile_avatar_badge"),
            contentAlignment = Alignment.Center
        ) {
            SessionRingProgress(
                cacheKey = "profile_avatar_ring",
                progress = progressFraction,
                isLoaded = isLoaded,
                size = 82.dp,
                strokeWidth = 5.5.dp
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(palette.accessibleLinearBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile Avatar",
                        tint = palette.onGradient,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Overlapping LVL pill at bottom center
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 2.dp)
                    .widthIn(min = 42.dp)
                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                    .background(palette.surfaceRaised)
                    .border(1.dp, palette.primarySolid.copy(alpha = 0.55f), RoundedCornerShape(ForgeTheme.radii.pill))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("profile_avatar_level_pill"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LVL $level",
                    style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accentText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.width(ForgeTheme.spacing.md))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            ForgeHaptics.tap(view)
                            onEditNameClick()
                        }
                        .padding(vertical = 2.dp)
                        .testTag("profile_display_name")
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            ForgeHaptics.tap(view)
                            onEditNameClick()
                        }
                        .semantics { contentDescription = "Edit display name" }
                        .testTag("edit_profile_name_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceTinted)
                            .border(1.dp, palette.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                UserLevelDisplay(
                    level = level,
                    fontSize = 16.sp,
                    isDarkMode = isDarkMode
                )
                Text(
                    text = "• ${formatNumber(totalXp)} Total XP",
                    style = ForgeTheme.extendedTypography.numericSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("profile_header_total_xp")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileLevelProgressionCard(
    levelInfo: com.example.domain.gamification.LevelInfo,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val neededXp = (levelInfo.nextLevelRequiredXp - levelInfo.currentLevelBaseXp).coerceAtLeast(1L)

    ForgeElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevationLevel = ForgeElevationLevel.LEVEL_2
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accessibleLinearBrush)
                        .testTag("profile_level_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.onGradient,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Level Progression",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatNumber(neededXp - levelInfo.currentLevelProgressXp)} XP until Level ${levelInfo.currentLevel + 1}",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UserLevelDisplay(
                    level = levelInfo.currentLevel,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            ForgeProgressBar(
                progress = levelInfo.progressFraction,
                height = 11.dp
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SessionRollingNumberLong(
                        cacheKey = "stats_level_progress_xp",
                        targetValue = levelInfo.currentLevelProgressXp,
                        isLoaded = isLoaded,
                        style = ForgeTheme.extendedTypography.numericSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = " / ${formatNumber(neededXp)} XP",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "to ",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "LEVEL ${levelInfo.currentLevel + 1}",
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            fontFamily = AntonioFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            brush = palette.textGradientBrush
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileDailyStreakCard(
    dailyStreak: Int,
    longestDailyStreak: Int,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val isPersonalBest = dailyStreak > 0 && dailyStreak == longestDailyStreak

    ForgeElevatedCard(
        modifier = modifier.testTag("stats_daily_streak_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = if (isPersonalBest) palette.xpGold.copy(alpha = 0.55f) else null
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Streak",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                ForgeStreakFlame(
                    size = ForgeFlameSize.SMALL,
                    intensity = when {
                        dailyStreak >= 7 -> 3
                        dailyStreak > 0 -> 2
                        else -> 0
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            SessionRollingNumber(
                cacheKey = "stats_daily_streak",
                targetValue = dailyStreak,
                isLoaded = isLoaded,
                suffix = if (dailyStreak == 1) " Day" else " Days",
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 21.sp),
                color = palette.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CrownRecordIcon(tint = palette.xpGold)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Record: ${formatNumber(longestDailyStreak)} days",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPersonalBest) {
                Spacer(modifier = Modifier.height(6.dp))
                PersonalBestBadge(modifier = Modifier.testTag("daily_streak_personal_best"))
            }
        }
    }
}

@Composable
private fun ProfileCorrectStreakCard(
    currentCorrectStreak: Int,
    highestCorrectStreak: Int,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val isPersonalBest = currentCorrectStreak > 0 && currentCorrectStreak == highestCorrectStreak

    ForgeElevatedCard(
        modifier = modifier.testTag("stats_correct_streak_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = if (isPersonalBest) palette.xpGold.copy(alpha = 0.55f) else null
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Correct Streak",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            SessionRollingNumber(
                cacheKey = "stats_correct_streak",
                targetValue = currentCorrectStreak,
                isLoaded = isLoaded,
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 21.sp),
                color = palette.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CrownRecordIcon(tint = palette.xpGold)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Record: ${formatNumber(highestCorrectStreak)}",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPersonalBest) {
                Spacer(modifier = Modifier.height(6.dp))
                PersonalBestBadge(modifier = Modifier.testTag("correct_streak_personal_best"))
            }
        }
    }
}

@Composable
private fun ProfileQuestionsCard(
    totalAnswered: Int,
    totalCorrect: Int,
    totalWrong: Int,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = modifier.testTag("stats_questions_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Questions",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(palette.correctContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = palette.correct,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            SessionRollingNumber(
                cacheKey = "stats_total_answered",
                targetValue = totalAnswered,
                isLoaded = isLoaded,
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 21.sp),
                color = palette.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${formatNumber(totalCorrect)} Correct",
                style = ForgeTheme.extendedTypography.caption,
                color = palette.textSecondary
            )

            if (totalAnswered > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                CorrectWrongSplitBar(
                    correctCount = totalCorrect,
                    wrongCount = totalWrong
                )
            }
        }
    }
}

@Composable
private fun ProfileAccuracyCard(
    accuracy: Int,
    totalWrong: Int,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = modifier.testTag("stats_accuracy_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Text(
                text = "Study Accuracy",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                SessionRingProgress(
                    cacheKey = "stats_accuracy_ring",
                    progress = (accuracy / 100f).coerceIn(0f, 1f),
                    isLoaded = isLoaded,
                    size = 48.dp,
                    strokeWidth = 5.dp,
                    sweepColors = listOf(palette.xpGold, palette.correct)
                ) {
                    SessionRollingNumber(
                        cacheKey = "stats_accuracy_pct",
                        targetValue = accuracy,
                        isLoaded = isLoaded,
                        suffix = "%",
                        style = ForgeTheme.extendedTypography.numericSmall.copy(fontSize = 12.sp),
                        color = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "${formatNumber(totalWrong)} Mistakes",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
