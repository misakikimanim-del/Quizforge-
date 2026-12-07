package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.models.CardWithOptions
import com.example.domain.gamification.GamificationEngine
import com.example.domain.study.SessionOutcome
import com.example.ui.components.ForgeConfetti
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeFlameSize
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeProgressBar
import com.example.ui.components.ForgeRingProgress
import com.example.ui.components.ForgeRollingNumber
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.components.ForgeStreakFlame
import com.example.ui.components.ForgeTierBadge
import com.example.ui.components.LevelUpTakeoverModal
import com.example.ui.components.TrophyUnlockModal
import com.example.ui.components.UserLevelDisplay
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SessionSummaryScreen(
    outcome: SessionOutcome,
    onExitSession: () -> Unit,
    onNewSession: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = System.identityHashCode(outcome),
    currentTotalXp: Long = outcome.totalXpGained.toLong(),
    dailyStreak: Int = 0,
    didDailyStreakIncreaseToday: Boolean = false,
    onReviewMissed: ((List<CardWithOptions>) -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    var showBreakdown by rememberSaveable(inputs = arrayOf(sessionKey)) { mutableStateOf(false) }

    // Accuracy & performance copy (uses existing clean-first-attempt rule unchanged)
    val totalQuestions = outcome.totalOriginalQuestions
    val accuracyFraction = if (totalQuestions > 0) {
        (outcome.questionsRight.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val accuracyPercent = (accuracyFraction * 100f).roundToInt()
    val isFlawless = totalQuestions > 0 && outcome.questionsWrong == 0

    // Level start -> end calculations derived purely via GamificationEngine
    val endXp = currentTotalXp.coerceAtLeast(outcome.totalXpGained.toLong())
    val startXp = (endXp - outcome.totalXpGained.toLong()).coerceAtLeast(0L)
    val startLevelInfo = remember(startXp) { GamificationEngine.getLevelInfo(startXp) }
    val endLevelInfo = remember(endXp) { GamificationEngine.getLevelInfo(endXp) }
    val isRealLevelUp = outcome.isLevelUp && outcome.newLevel > startLevelInfo.currentLevel

    // One-time celebration guards surviving rotation/recomposition
    var hasFinishedChoreography by rememberSaveable(inputs = arrayOf(sessionKey)) { mutableStateOf(false) }
    var hasPlayedMainConfetti by rememberSaveable(inputs = arrayOf(sessionKey)) { mutableStateOf(false) }
    var hasHandledLevelUp by rememberSaveable(inputs = arrayOf(sessionKey)) { mutableStateOf(false) }
    var acknowledgedTrophyCount by rememberSaveable(inputs = arrayOf(sessionKey)) { mutableIntStateOf(0) }

    // Choreographed visibility flags
    var skipRequested by remember { mutableStateOf(false) }
    var showEmblem by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showTitle by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showAccuracyRing by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showXpCard by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showRightTile by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showWrongTile by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showLevelCard by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showStreakCard by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showTrophyCards by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }
    var showButtons by remember { mutableStateOf(hasFinishedChoreography || reducedMotion) }

    // Level progress bar animated state
    var barDisplayedLevel by remember(sessionKey) {
        mutableIntStateOf(
            if (hasFinishedChoreography || reducedMotion) endLevelInfo.currentLevel
            else startLevelInfo.currentLevel
        )
    }
    var barProgressTarget by remember(sessionKey) {
        mutableFloatStateOf(
            if (hasFinishedChoreography || reducedMotion) endLevelInfo.progressFraction
            else startLevelInfo.progressFraction
        )
    }
    val barFlashAlpha = remember { Animatable(0f) }

    // Overlay modal states
    var showLevelUpModal by remember { mutableStateOf(false) }
    var showConfettiBurst by remember(sessionKey) { mutableStateOf(false) }

    // Emblem drop & ring burst animatables
    val emblemScale = remember(sessionKey) {
        Animatable(if (hasFinishedChoreography || reducedMotion) 1f else 0f)
    }
    val ringBurstProgress = remember(sessionKey) {
        Animatable(if (hasFinishedChoreography || reducedMotion) 1f else 0f)
    }

    // Streak bounce animatable + 7-day staggered flame ignition
    val streakBounce = remember(sessionKey) { Animatable(1f) }
    var litStreakDaysCount by remember(sessionKey) {
        mutableIntStateOf(
            if (hasFinishedChoreography || reducedMotion) minOf(dailyStreak, 7) else 0
        )
    }

    // Main choreography timeline (~3s, skippable with tap anywhere)
    LaunchedEffect(sessionKey, skipRequested) {
        val instantEnd = hasFinishedChoreography || skipRequested || reducedMotion

        val shouldBurstConfetti = isFlawless || outcome.totalXpGained > 0 ||
            isRealLevelUp || outcome.newTrophiesUnlocked.isNotEmpty()

        if (!hasPlayedMainConfetti && shouldBurstConfetti) {
            hasPlayedMainConfetti = true
            showConfettiBurst = true
        }

        if (instantEnd) {
            showEmblem = true
            showTitle = true
            showAccuracyRing = true
            showXpCard = true
            showRightTile = true
            showWrongTile = true
            showLevelCard = true
            showStreakCard = true
            showTrophyCards = true
            showButtons = true

            emblemScale.snapTo(1f)
            ringBurstProgress.snapTo(1f)
            barDisplayedLevel = endLevelInfo.currentLevel
            barProgressTarget = endLevelInfo.progressFraction
            litStreakDaysCount = minOf(dailyStreak, 7)
            hasFinishedChoreography = true

            if (isRealLevelUp && !hasHandledLevelUp) {
                ForgeHaptics.confirm(view)
                showLevelUpModal = true
            }
            return@LaunchedEffect
        }

        // a. Emblem drops in with bounce & ring burst
        showEmblem = true
        launch {
            emblemScale.snapTo(0.25f)
            emblemScale.animateTo(1f, ForgeMotion.bouncySpring())
        }
        launch {
            ringBurstProgress.snapTo(0f)
            ringBurstProgress.animateTo(1f, tween(durationMillis = 680, easing = ForgeMotion.EasingDecelerate))
        }

        // b. Title & encouraging message
        delay(280L)
        showTitle = true

        // c. Accuracy ring sweeps to value with center count-up
        delay(280L)
        showAccuracyRing = true

        // d. XP Earned + staggered Correct & Wrong tiles
        delay(420L)
        showXpCard = true
        delay(180L)
        showRightTile = true
        delay(130L)
        showWrongTile = true

        // e. Level progress bar fills; hands over to Level Up modal if crossed
        delay(350L)
        showLevelCard = true
        delay(120L)
        if (isRealLevelUp && !hasHandledLevelUp) {
            barProgressTarget = 1f
            delay(460L)
            barFlashAlpha.snapTo(0.9f)
            barFlashAlpha.animateTo(0f, tween(340))
            ForgeHaptics.confirm(view)
            showLevelUpModal = true
            // Pause choreography while user enjoys the Level Up takeover
            snapshotFlow { !showLevelUpModal }.first { it }
            barDisplayedLevel = endLevelInfo.currentLevel
            barProgressTarget = 0f
            delay(80L)
            barProgressTarget = endLevelInfo.progressFraction
        } else {
            barDisplayedLevel = endLevelInfo.currentLevel
            barProgressTarget = endLevelInfo.progressFraction
        }

        // f. Daily streak card & sequential 7-day flames
        if (didDailyStreakIncreaseToday && dailyStreak > 0) {
            delay(360L)
            showStreakCard = true
            val daysToLight = minOf(dailyStreak, 7)
            for (d in 1..daysToLight) {
                delay(85L)
                litStreakDaysCount = d
            }
            streakBounce.snapTo(1f)
            streakBounce.animateTo(1.20f, ForgeMotion.snappySpring())
            streakBounce.animateTo(1f, ForgeMotion.bouncySpring())
        } else {
            showStreakCard = true
        }

        // g. Newly unlocked trophy cards
        if (outcome.newTrophiesUnlocked.isNotEmpty()) {
            delay(280L)
        }
        showTrophyCards = true

        // h. Action buttons appear last
        delay(280L)
        showButtons = true
        hasFinishedChoreography = true
    }

    // Performance headline & non-shaming supportive message
    val (heroTitle, heroSubtitle) = when {
        isFlawless -> "Flawless Round!" to "Every card nailed cleanly on your first try."
        accuracyPercent >= 80 -> "Round Complete!" to "Sharp recall and strong accuracy across the set."
        accuracyPercent >= 50 -> "Solid Session!" to "Good active recall reps — every review strengthens memory."
        else -> "Session Complete" to "Tough cards conquered — retries are where deep learning sticks."
    }

    val trophyModalVisible = !showLevelUpModal &&
        (hasHandledLevelUp || !isRealLevelUp) &&
        showTrophyCards &&
        acknowledgedTrophyCount < outcome.newTrophiesUnlocked.size

    val currentModalTrophy = outcome.newTrophiesUnlocked.getOrNull(acknowledgedTrophyCount)

    ForgeScreenBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                val minHeightDp = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .then(
                            if (!hasFinishedChoreography) {
                                Modifier.pointerInput(sessionKey) {
                                    detectTapGestures {
                                        skipRequested = true
                                        hasFinishedChoreography = true
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 700.dp)
                            .fillMaxWidth()
                            .heightIn(min = minHeightDp)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))

                        // 3a. Hero Emblem with Bounce + Expanding Ring Burst
                        if (showEmblem) {
                            Box(
                                modifier = Modifier.size(104.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val burstP = ringBurstProgress.value
                                if (burstP in 0.01f..0.99f && !reducedMotion) {
                                    val ringColor = palette.xpGold
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = (size.minDimension * 0.36f) * (1f + burstP * 0.9f)
                                        drawCircle(
                                            color = ringColor.copy(alpha = (1f - burstP) * 0.55f),
                                            radius = r,
                                            style = Stroke(width = 4.dp.toPx() * (1f - burstP * 0.5f))
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .graphicsLayer {
                                            scaleX = emblemScale.value
                                            scaleY = emblemScale.value
                                        }
                                        .clip(CircleShape)
                                        .background(palette.accessibleLinearBrush)
                                        .border(2.dp, palette.xpGold.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Session Complete",
                                        tint = palette.onGradient,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3b. Title & Performance Message
                        AnimatedVisibility(
                            visible = showTitle,
                            enter = if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                fadeIn(tween(300)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                            }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = heroTitle,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = heroSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 3c & 3d. Accuracy Ring + XP Earned + Correct / Wrong Metrics
                        AnimatedVisibility(
                            visible = showAccuracyRing,
                            enter = if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                fadeIn(tween(320)) + scaleIn(initialScale = 0.92f, animationSpec = ForgeMotion.smoothSpring())
                            }
                        ) {
                            ForgeRingProgress(
                                progress = accuracyFraction,
                                size = 132.dp,
                                strokeWidth = 12.dp,
                                sweepColors = when {
                                    accuracyPercent >= 80 -> listOf(palette.correct, palette.gradientStart, palette.correct)
                                    accuracyPercent >= 50 -> palette.accessibleGradientColors
                                    else -> listOf(palette.warning, palette.gradientStart, palette.warning)
                                },
                                instant = skipRequested || hasFinishedChoreography,
                                modifier = Modifier.testTag("summary_accuracy_ring")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ForgeRollingNumber(
                                        targetValue = accuracyPercent,
                                        suffix = "%",
                                        instant = skipRequested || hasFinishedChoreography,
                                        style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 26.sp),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Accuracy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // XP Earned Card with gold glow
                        AnimatedVisibility(
                            visible = showXpCard,
                            enter = if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                fadeIn(tween(300)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                            }
                        ) {
                            val xpGlowAlpha = if (outcome.totalXpGained > 0) {
                                if (palette.isDark) 0.16f else 0.12f
                            } else {
                                0f
                            }
                            ForgeElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                elevationLevel = ForgeElevationLevel.LEVEL_2,
                                borderColor = palette.xpGold.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .drawBehind {
                                            if (xpGlowAlpha > 0f) {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            palette.xpGold.copy(alpha = xpGlowAlpha),
                                                            Color.Transparent
                                                        ),
                                                        center = Offset(size.width * 0.85f, size.height * 0.5f),
                                                        radius = size.width * 0.45f
                                                    ),
                                                    radius = size.width * 0.45f,
                                                    center = Offset(size.width * 0.85f, size.height * 0.5f)
                                                )
                                            }
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(palette.xpGoldContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bolt,
                                                contentDescription = null,
                                                tint = palette.xpGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "XP Earned",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                    }

                                    ForgeRollingNumber(
                                        targetValue = outcome.totalXpGained,
                                        prefix = "+",
                                        suffix = " XP",
                                        instant = skipRequested || hasFinishedChoreography,
                                        style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 22.sp),
                                        color = palette.xpGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Staggered Correct & Wrong Tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showRightTile,
                                    enter = if (reducedMotion) {
                                        fadeIn(tween(ForgeMotion.DurationReducedFade))
                                    } else {
                                        fadeIn(tween(260)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 2 }
                                    }
                                ) {
                                    SummaryMetricTile(
                                        label = "Correct",
                                        value = outcome.questionsRight,
                                        icon = Icons.Default.CheckCircle,
                                        accent = palette.correct,
                                        container = palette.correctContainer,
                                        instant = skipRequested || hasFinishedChoreography
                                    )
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showWrongTile,
                                    enter = if (reducedMotion) {
                                        fadeIn(tween(ForgeMotion.DurationReducedFade))
                                    } else {
                                        fadeIn(tween(260)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 2 }
                                    }
                                ) {
                                    SummaryMetricTile(
                                        label = "Wrong",
                                        value = outcome.questionsWrong,
                                        icon = Icons.Default.Cancel,
                                        accent = palette.wrong,
                                        container = palette.wrongContainer,
                                        instant = skipRequested || hasFinishedChoreography
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 3e. Level Progress Bar
                        AnimatedVisibility(
                            visible = showLevelCard,
                            enter = if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                fadeIn(tween(280)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                            }
                        ) {
                            val activeLevelInfo = if (barDisplayedLevel == endLevelInfo.currentLevel) {
                                endLevelInfo
                            } else {
                                startLevelInfo
                            }
                            val levelSpan = (activeLevelInfo.nextLevelRequiredXp - activeLevelInfo.currentLevelBaseXp)
                                .coerceAtLeast(1L)

                            ForgeElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("summary_level_progress"),
                                elevationLevel = ForgeElevationLevel.LEVEL_1
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserLevelDisplay(
                                            level = barDisplayedLevel,
                                            fontSize = 18.sp
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = "${com.example.ui.components.formatNumber(activeLevelInfo.currentLevelProgressXp)} / ${com.example.ui.components.formatNumber(levelSpan)} XP",
                                            style = ForgeTheme.extendedTypography.numericSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        ForgeProgressBar(
                                            progress = barProgressTarget,
                                            height = 12.dp
                                        )
                                        if (barFlashAlpha.value > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .clip(CircleShape)
                                                    .background(palette.xpGold.copy(alpha = barFlashAlpha.value * 0.65f))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3f. Daily Streak Card (shown when today's daily streak just increased)
                        if (didDailyStreakIncreaseToday && dailyStreak > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AnimatedVisibility(
                                visible = showStreakCard,
                                enter = if (reducedMotion) {
                                    fadeIn(tween(ForgeMotion.DurationReducedFade))
                                } else {
                                    fadeIn(tween(300)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                                }
                            ) {
                                ForgeElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("summary_streak_card"),
                                    elevationLevel = ForgeElevationLevel.LEVEL_1,
                                    borderColor = palette.streakFlame.copy(alpha = 0.42f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ForgeStreakFlame(
                                                size = ForgeFlameSize.MEDIUM,
                                                intensity = if (dailyStreak >= 7) 3 else 2,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = streakBounce.value
                                                    scaleY = streakBounce.value
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    ForgeRollingNumber(
                                                        targetValue = dailyStreak,
                                                        startValue = (dailyStreak - 1).coerceAtLeast(0),
                                                        instant = skipRequested || hasFinishedChoreography,
                                                        style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 22.sp),
                                                        color = palette.streakFlame,
                                                        modifier = Modifier.graphicsLayer {
                                                            scaleX = streakBounce.value
                                                            scaleY = streakBounce.value
                                                        }
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = if (dailyStreak == 1) "Day Streak Started!" else "Day Streak!",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                                Text(
                                                    text = "Daily consistency builds lasting recall",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // 7-day strip where last min(streak, 7) days fill with flames one by one
                                        val targetLit = minOf(dailyStreak, 7)
                                        val firstLitSlot = 7 - targetLit
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            for (slot in 0 until 7) {
                                                val isActiveSlot = slot >= firstLitSlot
                                                val orderWithinLit = (slot - firstLitSlot) + 1
                                                val isIgnited = isActiveSlot && litStreakDaysCount >= orderWithinLit
                                                val isToday = slot == 6

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(42.dp)
                                                        .clip(RoundedCornerShape(ForgeTheme.radii.small))
                                                        .background(
                                                            if (isIgnited) palette.streakFlameContainer
                                                            else palette.surfaceTinted
                                                        )
                                                        .border(
                                                            width = if (isToday && isIgnited) 1.5.dp else 0.75.dp,
                                                            color = if (isIgnited) {
                                                                palette.streakFlame.copy(alpha = 0.55f)
                                                            } else {
                                                                palette.outline.copy(alpha = 0.45f)
                                                            },
                                                            shape = RoundedCornerShape(ForgeTheme.radii.small)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    ForgeStreakFlame(
                                                        size = ForgeFlameSize.SMALL,
                                                        intensity = if (isIgnited) (if (isToday) 3 else 2) else 0
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3g. Newly Unlocked Trophies Cards
                        if (outcome.newTrophiesUnlocked.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AnimatedVisibility(
                                visible = showTrophyCards,
                                enter = if (reducedMotion) {
                                    fadeIn(tween(ForgeMotion.DurationReducedFade))
                                } else {
                                    fadeIn(tween(300)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    outcome.newTrophiesUnlocked.forEachIndexed { idx, trophy ->
                                        ForgeElevatedCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("summary_trophy_card_$idx"),
                                            elevationLevel = ForgeElevationLevel.LEVEL_2,
                                            borderColor = palette.xpGold.copy(alpha = 0.45f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ForgeTierBadge(
                                                    tier = trophy.tier,
                                                    size = 54.dp
                                                )
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = trophy.title,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = palette.textPrimary
                                                        )
                                                        Text(
                                                            text = trophy.tier.uppercase(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.xpGold
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = trophy.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3g-bis. Collapsible Question Breakdown
                        if (outcome.questionBreakdowns.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AnimatedVisibility(
                                visible = showButtons,
                                enter = if (reducedMotion) {
                                    fadeIn(tween(ForgeMotion.DurationReducedFade))
                                } else {
                                    fadeIn(tween(280)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 3 }
                                }
                            ) {
                                ForgeElevatedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    elevationLevel = ForgeElevationLevel.LEVEL_1
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable { showBreakdown = !showBreakdown }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                .testTag("summary_breakdown_toggle"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Question Breakdown (${outcome.questionBreakdowns.size})",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = if (showBreakdown) "Tap to collapse" else "Review answers & explanations",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showBreakdown) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (showBreakdown) "Collapse Breakdown" else "Expand Breakdown",
                                                tint = palette.textSecondary
                                            )
                                        }

                                        if (showBreakdown) {
                                            HorizontalDivider(color = palette.outlineSubtle)
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp)
                                                    .testTag("summary_breakdown_list"),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                outcome.questionBreakdowns.forEachIndexed { idx, entry ->
                                                    val (statusLabel, statusColor, statusBg) = when {
                                                        entry.wasCorrectFirstAttempt -> Triple("First Try", palette.correct, palette.correctContainer)
                                                        entry.wasCorrectedSecondAttempt -> Triple("2nd Try", palette.warning, palette.warningContainer)
                                                        else -> Triple("Missed", palette.wrong, palette.wrongContainer)
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = palette.surfaceTinted,
                                                        border = BorderStroke(0.75.dp, palette.outlineSubtle),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "Q${idx + 1}",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = palette.textSecondary
                                                                )
                                                                Surface(
                                                                    shape = RoundedCornerShape(999.dp),
                                                                    color = statusBg
                                                                ) {
                                                                    Text(
                                                                        text = statusLabel,
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        color = statusColor,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                            Text(
                                                                text = entry.cardWithOptions.card.question,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.textPrimary
                                                            )
                                                            val correctTexts = entry.cardWithOptions.options
                                                                .filter { it.isCorrect }
                                                                .joinToString(", ") { it.text }
                                                            Text(
                                                                text = "Correct: $correctTexts",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.correct
                                                            )
                                                            if (entry.selectedOptionIds.isNotEmpty() && !entry.wasCorrectFirstAttempt) {
                                                                val pickedTexts = entry.cardWithOptions.options
                                                                    .filter { it.id in entry.selectedOptionIds }
                                                                    .joinToString(", ") { it.text }
                                                                if (pickedTexts.isNotEmpty()) {
                                                                    Text(
                                                                        text = "Your pick: $pickedTexts",
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = palette.wrong
                                                                    )
                                                                }
                                                            }
                                                            val exp = entry.cardWithOptions.card.explanation?.trim()
                                                            if (!exp.isNullOrEmpty()) {
                                                                Text(
                                                                    text = exp,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = palette.textSecondary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Flexible spacer keeps buttons balanced near bottom with zero large dead void
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 20.dp)
                        )

                        // 3h. Action Buttons (appear last; New Session has subtle pulse)
                        AnimatedVisibility(
                            visible = showButtons,
                            enter = if (reducedMotion) {
                                fadeIn(tween(ForgeMotion.DurationReducedFade))
                            } else {
                                fadeIn(tween(320)) + slideInVertically(ForgeMotion.smoothSpring()) { it / 2 }
                            }
                        ) {
                            val buttonPulse = if (!reducedMotion && showButtons && !LocalLowRamMode.current && LocalAppForeground.current) {
                                val inf = rememberInfiniteTransition(label = "NewSessionPulse")
                                val p by inf.animateFloat(
                                    initialValue = 1f,
                                    targetValue = 1.022f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 1500, easing = ForgeMotion.EasingStandard),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "NewSessionPulseVal"
                                )
                                p
                            } else {
                                1f
                            }

                            val newSessionLabel = when (val roundCount = outcome.appliedConfig.roundSize) {
                                null -> "New Session (All Questions)"
                                1 -> "New Session (1 Question)"
                                else -> "New Session ($roundCount Questions)"
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (outcome.missedCards.isNotEmpty() && onReviewMissed != null) {
                                    ForgeGradientButton(
                                        text = "Review Missed (${outcome.missedCards.size})",
                                        onClick = { onReviewMissed(outcome.missedCards) },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Default.Replay,
                                                contentDescription = null,
                                                tint = palette.onGradient,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                scaleX = buttonPulse
                                                scaleY = buttonPulse
                                            },
                                        testTag = "review_missed_button"
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    ForgeSecondaryButton(
                                        text = newSessionLabel,
                                        onClick = onNewSession,
                                        icon = Icons.Default.Replay,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "new_session_button"
                                    )
                                } else {
                                    ForgeGradientButton(
                                        text = newSessionLabel,
                                        onClick = onNewSession,
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Default.Replay,
                                                contentDescription = null,
                                                tint = palette.onGradient,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                scaleX = buttonPulse
                                                scaleY = buttonPulse
                                            },
                                        testTag = "new_session_button"
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                ForgeSecondaryButton(
                                    text = "Exit to Library",
                                    onClick = onExitSession,
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "exit_session_button"
                                )
                            }
                        }
                    }
                }
            }

            // Scaled physics confetti (80 particles on flawless / level-up, 42 modest otherwise)
            if (showConfettiBurst) {
                val count = if (isFlawless || isRealLevelUp) 80 else 42
                ForgeConfetti(
                    particleCount = count,
                    durationMs = 2500,
                    originYFraction = 0.20f,
                    triggerKey = sessionKey,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 4. Full-Screen Level Up Takeover (only on real level change, once)
            LevelUpTakeoverModal(
                visible = showLevelUpModal,
                oldLevel = startLevelInfo.currentLevel,
                newLevel = outcome.newLevel,
                onContinue = {
                    showLevelUpModal = false
                    hasHandledLevelUp = true
                }
            )

            // 5. Queued Trophy Unlock Modal (one card per trophy)
            TrophyUnlockModal(
                visible = trophyModalVisible && currentModalTrophy != null,
                title = currentModalTrophy?.title.orEmpty(),
                description = currentModalTrophy?.description.orEmpty(),
                tier = currentModalTrophy?.tier.orEmpty(),
                remainingInQueue = (outcome.newTrophiesUnlocked.size - acknowledgedTrophyCount - 1).coerceAtLeast(0),
                onContinue = {
                    acknowledgedTrophyCount++
                }
            )
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    container: Color,
    instant: Boolean
) {
    val palette = ForgeTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ForgeTheme.radii.large),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            ForgeRollingNumber(
                targetValue = value,
                instant = instant,
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 22.sp),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary
            )
        }
    }
}
