package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.ui.components.ForgeCollapsibleHeader
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeRollingNumber
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.StudyOptionsBottomSheet
import com.example.ui.components.rememberHeaderCollapseFraction
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgeStaggeredEntrance
import com.example.ui.util.ForgeHaptics
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun RandomModeScreen(
    viewModel: MainViewModel,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val allDecks by viewModel.allDecks.collectAsState()
    val deckCardCounts by viewModel.deckCardCounts.collectAsState()
    val allCardsWithOptions by viewModel.allCardsWithOptions.collectAsState()
    val defaultRoundSize by viewModel.defaultRoundSize.collectAsState()
    val defaultDueOnly by viewModel.defaultDueOnly.collectAsState()
    val defaultDirectMode by viewModel.defaultDirectMode.collectAsState()

    var directQuestionCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(allDecks, deckCardCounts) {
        directQuestionCount = viewModel.repository.getAllCardsWithOptions().size
    }
    val totalQuestionsCount = maxOf(deckCardCounts.values.sum(), directQuestionCount)
    var isLaunching by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val activeDefaultConfig = remember(defaultRoundSize, defaultDueOnly, defaultDirectMode) {
        StudySessionConfig(
            roundSize = defaultRoundSize.takeIf { it > 0 },
            filterMode = if (defaultDueOnly) StudyFilterMode.DUE_ONLY else StudyFilterMode.ALL_DUE_FIRST,
            directAnswerMode = defaultDirectMode
        )
    }

    val scrollState = rememberScrollState()
    val collapseFraction by rememberHeaderCollapseFraction(scrollState)
    val reducedMotion = LocalReducedMotion.current
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val widthClass = ForgeTheme.widthClass
    val bottomClearance = ForgeTheme.bottomBarClearance
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val diceSpin = remember { Animatable(0f) }
    val diceBounce = remember { Animatable(1f) }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (reducedMotion) scrollState.scrollTo(0) else scrollState.animateScrollTo(0)
        }
    }

    val triggerLaunchWithConfig: (StudySessionConfig) -> Unit = { config ->
        if (!isLaunching && totalQuestionsCount > 0) {
            ForgeHaptics.confirm(view)
            if (reducedMotion) {
                viewModel.startRandomSession(config)
            } else {
                isLaunching = true
                scope.launch {
                    val spinJob = launch {
                        diceSpin.snapTo(0f)
                        diceSpin.animateTo(
                            targetValue = 360f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        diceBounce.snapTo(1f)
                        diceBounce.animateTo(
                            targetValue = 1.18f,
                            animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                        )
                        diceBounce.animateTo(
                            targetValue = 1f,
                            animationSpec = ForgeMotion.bouncySpring()
                        )
                    }
                    spinJob.join()
                    viewModel.startRandomSession(config)
                    isLaunching = false
                    diceSpin.snapTo(0f)
                    diceBounce.snapTo(1f)
                }
            }
        }
    }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.selectTab(AppTab.HOME) },
        screenTag = "random_mode"
    ) {
    ForgeScreenBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            ForgeCollapsibleHeader(
                title = "Random",
                collapseFraction = collapseFraction
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val viewportHeight = maxHeight
                val isWide = widthClass != ForgeWidthClass.COMPACT && maxWidth >= 600.dp

                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 920.dp else 640.dp)
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = (viewportHeight - bottomClearance - spacing.lg).coerceAtLeast(0.dp)),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    RandomDiceHero(
                                        spinAngle = diceSpin.value,
                                        bounceScale = diceBounce.value,
                                        isRolling = isLaunching,
                                        reducedMotion = reducedMotion,
                                        sprintSummary = activeDefaultConfig.summaryLabel()
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(spacing.lg),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    RandomStatsAndLaunchPanel(
                                        activeDecksCount = allDecks.size,
                                        totalQuestionsCount = totalQuestionsCount,
                                        isLaunching = isLaunching,
                                        onLaunchClick = { triggerLaunchWithConfig(activeDefaultConfig) },
                                        onCustomizeClick = { showCustomizeSheet = true },
                                        onOpenStationMode = { viewModel.openStationsHub() }
                                    )
                                }
                            }
                        } else {
                            RandomDiceHero(
                                spinAngle = diceSpin.value,
                                bounceScale = diceBounce.value,
                                isRolling = isLaunching,
                                reducedMotion = reducedMotion,
                                sprintSummary = activeDefaultConfig.summaryLabel()
                            )

                            Spacer(modifier = Modifier.height(spacing.xl))

                            RandomStatsAndLaunchPanel(
                                activeDecksCount = allDecks.size,
                                totalQuestionsCount = totalQuestionsCount,
                                isLaunching = isLaunching,
                                onLaunchClick = { triggerLaunchWithConfig(activeDefaultConfig) },
                                onCustomizeClick = { showCustomizeSheet = true },
                                onOpenStationMode = { viewModel.openStationsHub() }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(bottomClearance))
                }
            }
        }

        if (showCustomizeSheet) {
            StudyOptionsBottomSheet(
                title = "Customize Random Sprint",
                availableCards = allCardsWithOptions,
                initialConfig = activeDefaultConfig,
                onDismiss = { showCustomizeSheet = false },
                onStartSession = { config, saveAsDefault ->
                    if (saveAsDefault) {
                        viewModel.saveStudyConfigAsDefaults(config)
                    }
                    showCustomizeSheet = false
                    triggerLaunchWithConfig(config)
                }
            )
        }
    }
    }
}

@Composable
private fun RandomDiceHero(
    spinAngle: Float,
    bounceScale: Float,
    isRolling: Boolean,
    reducedMotion: Boolean,
    sprintSummary: String
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val density = LocalDensity.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current

    val idleFloatPx = if (!reducedMotion && !isRolling && !isLowRam && isForeground) {
        val transition = rememberInfiniteTransition(label = "DiceIdleFloat")
        val floatDp by transition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DiceFloatDp"
        )
        with(density) { floatDp.dp.toPx() }
    } else {
        0f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.forgeStaggeredEntrance(index = 0)
    ) {
        // Outer ambient halo + Floating Hero Dice Emblem
        Box(
            modifier = Modifier
                .size(134.dp)
                .graphicsLayer {
                    translationY = idleFloatPx
                    scaleX = bounceScale
                    scaleY = bounceScale
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.glowColor.copy(alpha = if (palette.isDark) 0.34f else 0.22f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .forgeElevation(ForgeElevationLevel.LEVEL_3, CircleShape, palette)
                    .clip(CircleShape)
                    .background(palette.accessibleLinearBrush)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.50f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
                    .testTag("random_dice_emblem"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = "Random Study",
                    tint = palette.onGradient,
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer { rotationZ = spinAngle }
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.md))

        Text(
            text = "Random Study Mode",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(spacing.xs))

        Text(
            text = "Challenge your recall across all active decks in one brisk randomized sprint.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = spacing.sm)
        )

        Spacer(modifier = Modifier.height(spacing.md))

        // Session rule chip
        Surface(
            shape = RoundedCornerShape(ForgeTheme.radii.pill),
            color = palette.primaryContainer,
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.testTag("random_sprint_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = palette.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = sprintSummary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun RandomStatsAndLaunchPanel(
    activeDecksCount: Int,
    totalQuestionsCount: Int,
    isLaunching: Boolean,
    onLaunchClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onOpenStationMode: () -> Unit
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val ctaShape = RoundedCornerShape(ForgeTheme.radii.pill)

    ForgeElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .forgeStaggeredEntrance(index = 1),
        elevationLevel = ForgeElevationLevel.LEVEL_2
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                ForgeRollingNumber(
                    targetValue = activeDecksCount,
                    style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 28.sp),
                    color = palette.accentText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Active Decks",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .height(58.dp)
                    .width(1.dp)
                    .background(palette.outline)
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.xpGoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        tint = palette.xpGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                ForgeRollingNumber(
                    targetValue = totalQuestionsCount,
                    style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 28.sp),
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Total Questions",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(spacing.md))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .forgeStaggeredEntrance(index = 2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (totalQuestionsCount > 0) {
                        Modifier.forgeElevation(ForgeElevationLevel.LEVEL_3, ctaShape, palette)
                    } else {
                        Modifier
                    }
                )
        ) {
            ForgeGradientButton(
                text = "Launch Random Sprint",
                enabled = totalQuestionsCount > 0 && !isLaunching,
                onClick = onLaunchClick,
                icon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (totalQuestionsCount > 0) palette.onGradient else palette.textTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "launch_random_mode_button"
            )
        }

        ForgeIconButton(
            icon = Icons.Default.Tune,
            contentDescription = "Customize Random Mode",
            enabled = totalQuestionsCount > 0 && !isLaunching,
            onClick = onCustomizeClick,
            testTag = "random_customize_button"
        )
    }

    Spacer(modifier = Modifier.height(spacing.md))

    com.example.ui.components.ForgeTappableCard(
        onClick = onOpenStationMode,
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        modifier = Modifier.fillMaxWidth(),
        testTag = "random_station_mode_button"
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
                    .size(38.dp)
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
                    text = "OSCE Station Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "5-minute timed free-recall simulation",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Open Station Mode",
                tint = palette.accentText
            )
        }
    }
}
