package com.example.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import com.example.ui.viewmodels.AppTab
import kotlinx.coroutines.flow.Flow
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private data class TabNavMeta(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val AppTabNavItems = listOf(
    TabNavMeta(
        tab = AppTab.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "tab_home"
    ),
    TabNavMeta(
        tab = AppTab.DECKS,
        label = "Library",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "tab_decks"
    ),
    TabNavMeta(
        tab = AppTab.STATIONS,
        label = "Stations",
        selectedIcon = Icons.Filled.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "tab_stations"
    ),
    TabNavMeta(
        tab = AppTab.RANDOM,
        label = "Random",
        selectedIcon = Icons.Filled.Casino,
        unselectedIcon = Icons.Outlined.Casino,
        testTag = "tab_random"
    ),
    TabNavMeta(
        tab = AppTab.SEARCH,
        label = "Search",
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "tab_search"
    ),
    TabNavMeta(
        tab = AppTab.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "tab_profile"
    )
)

/**
 * Floating rounded pill navigation bar for compact screens.
 * - Inset from screen edges and gesture bar with theme-tinted glow + hairline border.
 * - Theme gradient pill slides cleanly between tabs without clipping at the edges.
 * - Selected tab displays filled icon (with bounce) + label; unselected tabs are outlined icons only.
 * - Tapping the already-selected tab triggers scroll-to-top.
 */
@Composable
fun ForgeFloatingBottomNav(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onTabReselected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val pillShape = RoundedCornerShape(32.dp)
    val itemBounds = remember { mutableStateMapOf<AppTab, Rect>() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .forgeElevation(ForgeElevationLevel.LEVEL_3, pillShape, palette)
                .clip(pillShape)
                .background(palette.surfaceRaised.copy(alpha = 0.96f))
                .border(
                    width = 1.dp,
                    brush = palette.hairlineBorderBrush,
                    shape = pillShape
                )
                .padding(5.dp)
        ) {
            val selectedRect = itemBounds[selectedTab]
            val indicatorLeftPx by animateFloatAsState(
                targetValue = selectedRect?.left ?: 0f,
                animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                label = "BottomNavIndicatorX"
            )
            val indicatorWidthPx by animateFloatAsState(
                targetValue = selectedRect?.width ?: 0f,
                animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                label = "BottomNavIndicatorW"
            )
            val indicatorHeightPx = selectedRect?.height ?: 0f
            val density = LocalDensity.current

            if (selectedRect != null && indicatorWidthPx > 0f && indicatorHeightPx > 0f) {
                val indicatorShape = RoundedCornerShape(26.dp)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorLeftPx.roundToInt(), 0) }
                        .width(with(density) { indicatorWidthPx.toDp() })
                        .height(with(density) { indicatorHeightPx.toDp() })
                        .clip(indicatorShape)
                        .background(palette.accessibleHorizontalBrush)
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                            ),
                            shape = indicatorShape
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTabNavItems.forEach { item ->
                    val isSelected = item.tab == selectedTab
                    val bounceScale = remember { Animatable(1f) }

                    LaunchedEffect(isSelected) {
                        if (isSelected && !reducedMotion) {
                            bounceScale.snapTo(0.86f)
                            bounceScale.animateTo(
                                targetValue = 1f,
                                animationSpec = ForgeMotion.bouncySpring()
                            )
                        } else {
                            bounceScale.snapTo(1f)
                        }
                    }

                    val interactionSource = remember { MutableInteractionSource() }
                    val itemShape = RoundedCornerShape(26.dp)

                    Box(
                        modifier = Modifier
                            .then(if (isSelected) Modifier.weight(1.9f) else Modifier.weight(1f))
                            .height(48.dp)
                            .onGloballyPositioned { coords ->
                                itemBounds[item.tab] = coords.boundsInParent()
                            }
                            .clip(itemShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                ForgeHaptics.tick(view)
                                if (isSelected) {
                                    onTabReselected(item.tab)
                                } else {
                                    onSelectTab(item.tab)
                                }
                            }
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (isSelected) palette.onGradient else palette.textSecondary,
                                modifier = Modifier
                                    .size(if (isSelected) 20.dp else 22.dp)
                                    .graphicsLayer {
                                        scaleX = bounceScale.value
                                        scaleY = bounceScale.value
                                    }
                            )

                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandHorizontally(
                                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                                    expandFrom = Alignment.Start
                                ) + fadeIn(tweenFast(reducedMotion)),
                                exit = shrinkHorizontally(
                                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                                    shrinkTowards = Alignment.Start
                                ) + fadeOut(tweenFast(reducedMotion))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = item.label,
                                        color = palette.onGradient,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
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

/**
 * Adaptive NavigationRail for medium and expanded widths (tablets/foldables).
 * Mirrors the floating bottom bar's sliding gradient pill, outlined/filled bounce, and haptic tick.
 */
@Composable
fun ForgeNavigationRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onTabReselected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val itemBounds = remember { mutableStateMapOf<AppTab, Rect>() }
    val density = LocalDensity.current

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.surfaceRaised.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        Box(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val selectedRect = itemBounds[selectedTab]
                val indicatorTopPx by animateFloatAsState(
                    targetValue = selectedRect?.top ?: 0f,
                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                    label = "RailIndicatorY"
                )
                val indicatorHeightPx by animateFloatAsState(
                    targetValue = selectedRect?.height ?: 0f,
                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                    label = "RailIndicatorH"
                )

                if (selectedRect != null && indicatorHeightPx > 0f) {
                    val indicatorShape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(0, indicatorTopPx.roundToInt()) }
                            .fillMaxWidth()
                            .height(with(density) { indicatorHeightPx.toDp() })
                            .clip(indicatorShape)
                            .background(palette.accessibleLinearBrush)
                            .border(
                                width = 0.8.dp,
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                                ),
                                shape = indicatorShape
                            )
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppTabNavItems.forEach { item ->
                        val isSelected = item.tab == selectedTab
                        val bounceScale = remember { Animatable(1f) }

                        LaunchedEffect(isSelected) {
                            if (isSelected && !reducedMotion) {
                                bounceScale.snapTo(0.86f)
                                bounceScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = ForgeMotion.bouncySpring()
                                )
                            } else {
                                bounceScale.snapTo(1f)
                            }
                        }

                        val interactionSource = remember { MutableInteractionSource() }
                        val itemShape = RoundedCornerShape(18.dp)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .onGloballyPositioned { coords ->
                                    itemBounds[item.tab] = coords.boundsInParent()
                                }
                                .clip(itemShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    ForgeHaptics.tick(view)
                                    if (isSelected) {
                                        onTabReselected(item.tab)
                                    } else {
                                        onSelectTab(item.tab)
                                    }
                                }
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) palette.onGradient else palette.textSecondary,
                                    modifier = Modifier
                                        .size(23.dp)
                                        .graphicsLayer {
                                            scaleX = bounceScale.value
                                            scaleY = bounceScale.value
                                        }
                                )
                                AnimatedVisibility(visible = isSelected) {
                                    Text(
                                        text = item.label,
                                        color = palette.onGradient,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.outlineSubtle)
        )
    }
}

private fun tweenFast(reducedMotion: Boolean) = androidx.compose.animation.core.tween<Float>(
    durationMillis = if (reducedMotion) ForgeMotion.DurationReducedFade else ForgeMotion.DurationFast,
    easing = ForgeMotion.EasingStandard
)

/**
 * Apple-style large title header that smoothly shrinks into a compact title bar on scroll.
 */
@Composable
fun ForgeCollapsibleHeader(
    title: String,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val fraction = collapseFraction.coerceIn(0f, 1f)
    val headerHeight = lerpDp(74.dp, 52.dp, fraction)
    val titleScale = 1f - (0.24f * fraction)
    val bgAlpha = fraction * 0.92f
    val dividerAlpha = ((fraction - 0.35f) / 0.65f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface.copy(alpha = bgAlpha))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .padding(horizontal = ForgeTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        scaleX = titleScale
                        scaleY = titleScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
                )
                if (!subtitle.isNullOrBlank() && fraction < 0.85f) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha((1f - fraction * 1.6f).coerceIn(0f, 1f))
                    )
                }
            }

            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = trailingContent
                )
            }
        }

        if (dividerAlpha > 0.01f) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outline.copy(alpha = dividerAlpha * 0.45f)
            )
        }
    }
}

@Composable
fun rememberHeaderCollapseFraction(scrollState: ScrollState): State<Float> {
    val collapsePx = with(LocalDensity.current) { 72.dp.toPx() }
    return remember(scrollState, collapsePx) {
        derivedStateOf {
            (scrollState.value / collapsePx).coerceIn(0f, 1f)
        }
    }
}

@Composable
fun rememberHeaderCollapseFraction(listState: LazyListState): State<Float> {
    val collapsePx = with(LocalDensity.current) { 72.dp.toPx() }
    return remember(listState, collapsePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / collapsePx).coerceIn(0f, 1f)
        }
    }
}

@Composable
fun rememberHeaderCollapseFraction(gridState: LazyGridState): State<Float> {
    val collapsePx = with(LocalDensity.current) { 72.dp.toPx() }
    return remember(gridState, collapsePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset / collapsePx).coerceIn(0f, 1f)
        }
    }
}

/**
 * Consistent scroll-aware FAB expansion state:
 * - Visible/expanded at top or when scrolling up.
 * - Hidden/collapsed when scrolling down.
 */
@Composable
fun rememberScrollFabExpanded(scrollState: ScrollState): State<Boolean> {
    val expanded = remember(scrollState) { mutableStateOf(true) }
    var lastOffset by remember(scrollState) { mutableIntStateOf(scrollState.value) }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }.collect { offset ->
            if (offset <= 8) {
                expanded.value = true
            } else if (offset > lastOffset + 12) {
                expanded.value = false
            } else if (offset < lastOffset - 12) {
                expanded.value = true
            }
            lastOffset = offset
        }
    }
    return expanded
}

@Composable
fun rememberScrollFabExpanded(listState: LazyListState): State<Boolean> {
    val expanded = remember(listState) { mutableStateOf(true) }
    var lastIndex by remember(listState) { mutableIntStateOf(listState.firstVisibleItemIndex) }
    var lastOffset by remember(listState) { mutableIntStateOf(listState.firstVisibleItemScrollOffset) }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 12) {
                expanded.value = true
            } else if (index > lastIndex || (index == lastIndex && offset > lastOffset + 12)) {
                expanded.value = false
            } else if (index < lastIndex || (index == lastIndex && offset < lastOffset - 12)) {
                expanded.value = true
            }
            lastIndex = index
            lastOffset = offset
        }
    }
    return expanded
}

@Composable
fun rememberScrollFabExpanded(gridState: LazyGridState): State<Boolean> {
    val expanded = remember(gridState) { mutableStateOf(true) }
    var lastIndex by remember(gridState) { mutableIntStateOf(gridState.firstVisibleItemIndex) }
    var lastOffset by remember(gridState) { mutableIntStateOf(gridState.firstVisibleItemScrollOffset) }

    LaunchedEffect(gridState) {
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 12) {
                expanded.value = true
            } else if (index > lastIndex || (index == lastIndex && offset > lastOffset + 12)) {
                expanded.value = false
            } else if (index < lastIndex || (index == lastIndex && offset < lastOffset - 12)) {
                expanded.value = true
            }
            lastIndex = index
            lastOffset = offset
        }
    }
    return expanded
}

/**
 * Extended FAB that smoothly collapses into a circular/squircle icon-only FAB on scroll down
 * and expands back out on scroll up.
 */
@Composable
fun ForgeCollapsibleExtendedFab(
    text: String,
    icon: ImageVector,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(56.dp)
            .widthIn(min = 56.dp)
            .forgeElevation(ForgeElevationLevel.LEVEL_3, shape, palette)
            .forgePressFeedback(
                pressedScale = 0.94f,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .clip(shape)
            .background(palette.accessibleLinearBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                ),
                shape = shape
            )
            .padding(horizontal = if (expanded) 18.dp else 16.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = palette.onGradient,
                modifier = Modifier.size(22.dp)
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandHorizontally(
                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                    expandFrom = Alignment.Start
                ) + fadeIn(tweenFast(reducedMotion)),
                exit = shrinkHorizontally(
                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                    shrinkTowards = Alignment.Start
                ) + fadeOut(tweenFast(reducedMotion))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onGradient,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Real-time predictive back visual wrapper driven by PredictiveBackHandler.
 * Scales down smoothly, shifts horizontally away from the swipe edge, rounds corners,
 * and snaps/cancels gracefully without breaking Back-priority behavior.
 */
@Composable
fun ForgePredictiveBackContainer(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var backProgress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    val animatedProgress by animateFloatAsState(
        targetValue = backProgress,
        animationSpec = if (backProgress == 0f) ForgeMotion.snappySpring() else androidx.compose.animation.core.snap(),
        label = "PredictiveBackProgress"
    )

    PredictiveBackHandler(enabled = enabled) { progressFlow: Flow<BackEventCompat> ->
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
                swipeEdge = backEvent.swipeEdge
            }
            backProgress = 0f
            onBack()
        } catch (e: CancellationException) {
            backProgress = 0f
            throw e
        }
    }

    val effectiveProgress = if (enabled) animatedProgress else 0f

    Box(
        modifier = modifier.graphicsLayer {
            if (effectiveProgress > 0.001f) {
                if (reducedMotion) {
                    alpha = 1f - (0.18f * effectiveProgress)
                } else {
                    val scale = 1f - (0.08f * effectiveProgress)
                    val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    scaleX = scale
                    scaleY = scale
                    translationX = direction * 28.dp.toPx() * effectiveProgress
                    shape = RoundedCornerShape((28f * effectiveProgress).dp)
                    clip = true
                }
            }
        }
    ) {
        content()
    }
}
