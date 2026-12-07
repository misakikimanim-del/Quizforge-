package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.domain.study.QuestionPhase
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.forgeElevation

/**
 * Right-aligned remaining counter pill shown alongside "Question X of Y".
 */
@Composable
fun StudyRemainingPill(
    remainingAfterCurrent: Int,
    requeuedCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val safeRemaining = remainingAfterCurrent.coerceAtLeast(0)
    val isLastQuestion = safeRemaining == 0
    val label = if (isLastQuestion) "Last question!" else "$safeRemaining to go"

    val bgColor by animateColorAsState(
        targetValue = if (isLastQuestion) palette.primaryContainer else palette.surfaceTinted,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "RemainingPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isLastQuestion) {
            lerp(palette.primaryContainer, palette.onPrimaryContainer, 0.32f)
        } else {
            palette.segmentSlotOutline.copy(alpha = 0.65f)
        },
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "RemainingPillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (isLastQuestion) palette.onPrimaryContainer else palette.textSecondary,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "RemainingPillFg"
    )

    val accessibilityLabel = buildString {
        append(label)
        if (requeuedCount > 0) {
            append(", ")
            append(if (requeuedCount == 1) "1 retry queued" else "$requeuedCount retries queued")
        }
    }

    Surface(
        modifier = modifier
            .semantics { contentDescription = accessibilityLabel }
            .testTag("question_remaining_pill"),
        shape = RoundedCornerShape(ForgeTheme.radii.pill),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                        fadeOut(ForgeMotion.reducedMotionTween())
                } else {
                    (scaleIn(ForgeMotion.snappySpring(), initialScale = 0.88f) + fadeIn()) togetherWith
                        (scaleOut(targetScale = 0.9f) + fadeOut())
                }
            },
            label = "RemainingPillText"
        ) { targetLabel ->
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = if (isLastQuestion) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Segmented study session progress bar with >= 3:1 theme-derived slot outlines and 4 clear states:
 * 1. Done: solid theme gradient with animated sweep + tiny check when room allows.
 * 2. Current: theme gradient outline + soft halo glow + gentle pulse.
 * 3. Upcoming: 1.5dp >= 3:1 theme outline + tinted empty slot fill.
 * 4. Re-queued retry: warm amber 1.5dp outline + retry icon + slide/grow entry animation.
 */
@Composable
fun StudySegmentedProgressBar(
    totalCount: Int,
    currentIndexZeroBased: Int,
    currentPhase: QuestionPhase,
    requeuedSegmentIndices: Set<Int> = emptySet(),
    furthestReachedIndexZeroBased: Int = currentIndexZeroBased,
    onSegmentClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val safeTotal = totalCount.coerceAtLeast(1)
    val gapDp = when {
        safeTotal <= 10 -> 6.dp
        safeTotal <= 16 -> 4.dp
        safeTotal <= 24 -> 2.dp
        else -> 1.5.dp
    }

    var lastObservedTotal by remember { mutableIntStateOf(safeTotal) }
    var newlyAddedStartIndex by remember { mutableIntStateOf(-1) }
    val requeueFlash = remember { Animatable(0f) }

    LaunchedEffect(safeTotal, reducedMotion) {
        if (safeTotal > lastObservedTotal) {
            newlyAddedStartIndex = lastObservedTotal
            if (!reducedMotion) {
                requeueFlash.snapTo(1f)
                requeueFlash.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 850, easing = ForgeMotion.EasingDecelerate)
                )
            } else {
                requeueFlash.snapTo(0f)
            }
            newlyAddedStartIndex = -1
        }
        lastObservedTotal = safeTotal
    }

    val currentPulse = if (!reducedMotion && !isLowRam && isForeground) {
        val infiniteTransition = rememberInfiniteTransition(label = "CurrentSegmentPulse")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = ForgeMotion.EasingStandard),
                repeatMode = RepeatMode.Reverse
            ),
            label = "CurrentSegmentPulseValue"
        )
        value
    } else {
        0.5f
    }

    val currentOutlineBrush = remember(palette.isDark, palette.textGradientColors, palette.accessibleGradientColors) {
        Brush.horizontalGradient(
            if (palette.isDark) palette.textGradientColors else palette.accessibleGradientColors
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("segmented_progress_bar")
    ) {
        val totalGapDp = gapDp * (safeTotal - 1).coerceAtLeast(0)
        val singleRowSegmentWidth = ((maxWidth - totalGapDp) / safeTotal).coerceAtLeast(0.dp)
        val needsMultiRow = safeTotal > 10 && singleRowSegmentWidth < 8.dp
        val maxPerRow = if (needsMultiRow) {
            (((maxWidth + gapDp) / (10.dp + gapDp)).toInt()).coerceIn(6, 22)
        } else {
            safeTotal
        }
        val effectiveSegmentWidth = if (needsMultiRow) {
            val rowGap = gapDp * (maxPerRow - 1).coerceAtLeast(0)
            ((maxWidth - rowGap) / maxPerRow).coerceAtLeast(0.dp)
        } else {
            singleRowSegmentWidth
        }
        val rowHeightDp = if (needsMultiRow) 9.dp else 12.dp
        val hasRoomForDoneCheck = effectiveSegmentWidth >= 16.dp
        val hasRoomForRetryIcon = effectiveSegmentWidth >= 14.dp

        val rows = (0 until safeTotal).chunked(maxPerRow)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows.forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gapDp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowIndices.forEach { idx ->
                        val isCurrent = idx == currentIndexZeroBased
                        val isPast = idx < currentIndexZeroBased
                        val isCurrentCompleted = isCurrent && (
                            currentPhase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                                currentPhase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
                                currentPhase == QuestionPhase.COMPLETED_WRONG
                            )
                        val isEarlierDoneWhileInspecting = !isCurrent && idx < furthestReachedIndexZeroBased
                        val isDone = isPast || isCurrentCompleted || isEarlierDoneWhileInspecting
                        val isActiveFrontier = !isCurrent && idx == furthestReachedIndexZeroBased &&
                            furthestReachedIndexZeroBased > currentIndexZeroBased
                        val isRequeuedRetry = !isDone && !isCurrent && (idx in requeuedSegmentIndices)
                        val canJump = onSegmentClick != null &&
                            idx <= furthestReachedIndexZeroBased &&
                            idx != currentIndexZeroBased

                        val stateLabel = when {
                            isDone -> "done"
                            isCurrent -> "current"
                            isActiveFrontier -> "active"
                            isRequeuedRetry -> "requeued"
                            else -> "upcoming"
                        }

                        val doneSweep by animateFloatAsState(
                            targetValue = if (isDone) 1f else 0f,
                            animationSpec = if (reducedMotion) {
                                ForgeMotion.reducedMotionTween()
                            } else {
                                ForgeMotion.smoothSpring()
                            },
                            label = "SegmentDoneSweep_$idx"
                        )

                        val isJustAppended = newlyAddedStartIndex >= 0 && idx >= newlyAddedStartIndex
                        val entryWeight = remember(idx) {
                            Animatable(if (isJustAppended && !reducedMotion) 0.05f else 1f)
                        }
                        LaunchedEffect(isJustAppended, reducedMotion) {
                            if (isJustAppended && !reducedMotion) {
                                entryWeight.animateTo(1f, ForgeMotion.bouncySpring())
                            } else {
                                entryWeight.snapTo(1f)
                            }
                        }

                        val slotFill = when {
                            isRequeuedRetry -> {
                                val flashFactor = if (isJustAppended) requeueFlash.value else 0f
                                lerp(
                                    palette.warningContainer.copy(alpha = if (palette.isDark) 0.72f else 0.90f),
                                    palette.warning.copy(alpha = 0.28f),
                                    flashFactor
                                )
                            }
                            isCurrent -> lerp(
                                palette.segmentSlotFill,
                                palette.primaryContainer,
                                0.45f + 0.35f * currentPulse
                            )
                            isActiveFrontier -> palette.primaryContainer.copy(alpha = 0.55f)
                            else -> palette.segmentSlotFill
                        }

                        val glowAlpha = if (isCurrent) {
                            (if (palette.isDark) 0.24f else 0.16f) + 0.16f * currentPulse
                        } else if (isRequeuedRetry && isJustAppended && requeueFlash.value > 0.02f) {
                            0.26f * requeueFlash.value
                        } else {
                            0f
                        }

                        val borderModifier = when {
                            isDone -> Modifier.border(
                                width = 1.5.dp,
                                color = palette.primarySolid.copy(alpha = if (palette.isDark) 0.65f else 0.45f),
                                shape = CircleShape
                            )
                            isCurrent -> Modifier.border(
                                width = 1.75.dp,
                                brush = currentOutlineBrush,
                                shape = CircleShape
                            )
                            isActiveFrontier -> Modifier.border(
                                width = 1.5.dp,
                                color = palette.primarySolid.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                            isRequeuedRetry -> Modifier.border(
                                width = 1.5.dp,
                                color = palette.warning,
                                shape = CircleShape
                            )
                            else -> Modifier.border(
                                width = 1.5.dp,
                                color = palette.segmentSlotOutline,
                                shape = CircleShape
                            )
                        }

                        val glowColor = if (isRequeuedRetry) palette.warning else palette.glowColor

                        Box(
                            modifier = Modifier
                                .weight(entryWeight.value.coerceAtLeast(0.05f))
                                .heightIn(min = if (needsMultiRow) 24.dp else 32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (canJump) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                            onClickLabel = "Jump to question ${idx + 1}",
                                            onClick = { onSegmentClick?.invoke(idx) }
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics { contentDescription = "Segment ${idx + 1}: $stateLabel" }
                                .testTag("progress_segment_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeightDp)
                                    .drawBehind {
                                        if (glowAlpha > 0.01f) {
                                            val expand = 2.5.dp.toPx()
                                            drawRoundRect(
                                                color = glowColor.copy(alpha = glowAlpha),
                                                topLeft = Offset(-expand, -expand),
                                                size = Size(size.width + expand * 2f, size.height + expand * 2f),
                                                cornerRadius = CornerRadius(size.height, size.height)
                                            )
                                        }
                                    }
                                    .clip(CircleShape)
                                    .background(slotFill)
                                    .then(borderModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                // Done state: solid theme gradient sweep + optional tiny check
                                if (doneSweep > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .fillMaxHeight()
                                            .fillMaxWidth(doneSweep)
                                            .clip(CircleShape)
                                            .background(palette.accessibleHorizontalBrush)
                                    )
                                }

                                if (isDone && hasRoomForDoneCheck && doneSweep > 0.7f) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = palette.onGradient,
                                        modifier = Modifier.size(8.5.dp)
                                    )
                                } else if (isRequeuedRetry && hasRoomForRetryIcon) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier.size(8.5.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (needsMultiRow) {
                        val missingSlots = maxPerRow - rowIndices.size
                        for (emptyIdx in 0 until missingSlots) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

enum class QuestionTagTone {
    NEW,
    DUE,
    TYPE,
    NEUTRAL
}

/**
 * Derives a compact UI label from [formatLastDoneTime] output without changing repository/engine text.
 */
fun shortenLastDoneLabel(rawLastDoneText: String): String {
    val trimmed = rawLastDoneText.trim()
    if (trimmed.equals("never done", ignoreCase = true)) {
        return "Not done yet"
    }
    val withoutPrefix = if (trimmed.startsWith("last done ", ignoreCase = true)) {
        trimmed.substring("last done ".length).trim()
    } else {
        trimmed
    }
    return when {
        withoutPrefix.equals("just now", ignoreCase = true) -> "Just now"
        else -> withoutPrefix
            .replace(" minutes", " min")
            .replace(" minute", " min")
            .replace(" hours", " hrs")
            .replace(" hour", " hr")
    }
}

private val QuestionTagTextStyle = TextStyle(
    fontFamily = PlusJakartaSansFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.1.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

/**
 * Unified QuestionTag chip used for status (New / Due · 2x XP), question type (Select all / Single choice),
 * and last done timestamp. Identical 28dp height, pill shape, 16dp icon, 1dp hue-matched border, and 12sp semibold body typography.
 */
@Composable
fun QuestionTag(
    label: String,
    icon: ImageVector,
    tone: QuestionTagTone,
    accessibilityText: String,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = false,
    enableShimmer: Boolean = true,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val density = LocalDensity.current

    val fillColor: Color
    val contentColor: Color
    val borderColor: Color
    when (tone) {
        QuestionTagTone.NEW -> {
            fillColor = palette.correctContainer
            contentColor = palette.correct
            borderColor = lerp(fillColor, contentColor, if (palette.isDark) 0.45f else 0.36f)
        }
        QuestionTagTone.DUE -> {
            fillColor = palette.xpGoldContainer
            contentColor = palette.xpGold
            borderColor = lerp(fillColor, contentColor, if (palette.isDark) 0.48f else 0.38f)
        }
        QuestionTagTone.TYPE -> {
            fillColor = palette.primaryContainer
            contentColor = palette.onPrimaryContainer
            borderColor = lerp(fillColor, contentColor, if (palette.isDark) 0.42f else 0.30f)
        }
        QuestionTagTone.NEUTRAL -> {
            fillColor = palette.surfaceTinted
            contentColor = palette.textSecondary
            borderColor = lerp(fillColor, contentColor, if (palette.isDark) 0.34f else 0.28f)
        }
    }

    val shimmerPhase = if (tone == QuestionTagTone.DUE && enableShimmer && !reducedMotion && !isLowRam && isForeground) {
        val infiniteTransition = rememberInfiniteTransition(label = "DueTagShimmer")
        val value by infiniteTransition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "DueTagShimmerPhase"
        )
        value
    } else {
        -1f
    }

    var showTooltip by remember(iconOnly, label) { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = 28.dp)
                .then(if (iconOnly) Modifier.widthIn(min = 28.dp) else Modifier)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
                .semantics { contentDescription = accessibilityText }
                .clip(CircleShape)
                .background(fillColor)
                .drawWithContent {
                    drawContent()
                    if (tone == QuestionTagTone.DUE && shimmerPhase >= -0.4f) {
                        val cx = size.width * shimmerPhase
                        val bw = (size.width * 0.35f).coerceAtLeast(24f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.36f),
                                    Color.Transparent
                                ),
                                startX = cx - bw,
                                endX = cx + bw
                            )
                        )
                    }
                }
                .border(width = 1.dp, color = borderColor, shape = CircleShape)
                .then(
                    if (iconOnly) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = accessibilityText
                        ) {
                            showTooltip = !showTooltip
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = if (iconOnly) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            if (!iconOnly) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = QuestionTagTextStyle,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (iconOnly && showTooltip) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -with(density) { 36.dp.roundToPx() }),
                onDismissRequest = { showTooltip = false },
                properties = PopupProperties(focusable = true)
            ) {
                val tooltipShape = RoundedCornerShape(ForgeTheme.radii.medium)
                Surface(
                    shape = tooltipShape,
                    color = palette.surfaceRaised,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .forgeElevation(ForgeElevationLevel.LEVEL_2, tooltipShape, palette)
                        .testTag("question_tag_tooltip")
                ) {
                    Text(
                        text = accessibilityText,
                        style = QuestionTagTextStyle,
                        color = palette.textPrimary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Renders the 3 question tags strictly on ONE line with no wrapping and no scrolling.
 * Automatically collapses lowest-priority tags first (Last done -> icon-only, then Type -> icon-only)
 * if available width or large accessibility font scale requires it.
 */
@Composable
fun QuestionTagRow(
    isDueAtStart: Boolean,
    isMultiChoice: Boolean,
    rawLastDoneText: String,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val textMeasurer = rememberTextMeasurer()

    val statusLabel = if (isDueAtStart) "Due · 2x XP" else "New"
    val statusIcon = if (isDueAtStart) Icons.Default.Bolt else Icons.Default.Spa
    val statusTone = if (isDueAtStart) QuestionTagTone.DUE else QuestionTagTone.NEW
    val statusA11y = if (isDueAtStart) "Due Review (2x XP)" else "New question"

    val typeLabel = if (isMultiChoice) "Select all" else "Single choice"
    val typeIcon = if (isMultiChoice) Icons.Default.Checklist else Icons.Default.RadioButtonChecked
    val typeA11y = if (isMultiChoice) "Select all correct answers" else "Single choice"

    val lastDoneShort = remember(rawLastDoneText) { shortenLastDoneLabel(rawLastDoneText) }
    val lastDoneA11y = remember(rawLastDoneText) {
        if (rawLastDoneText.equals("never done", ignoreCase = true)) {
            "Not done yet"
        } else {
            rawLastDoneText.replaceFirstChar { it.uppercaseChar() }
        }
    }

    val chipWidthsPx = remember(
        statusLabel,
        typeLabel,
        lastDoneShort,
        density,
        fontFamilyResolver,
        textMeasurer
    ) {
        val chromePx = with(density) { (10.dp + 16.dp + 5.dp + 10.dp + 2.dp).roundToPx() }
        val statusW = textMeasurer.measure(
            text = statusLabel,
            style = QuestionTagTextStyle,
            maxLines = 1,
            softWrap = false
        ).size.width + chromePx
        val typeW = textMeasurer.measure(
            text = typeLabel,
            style = QuestionTagTextStyle,
            maxLines = 1,
            softWrap = false
        ).size.width + chromePx
        val lastW = textMeasurer.measure(
            text = lastDoneShort,
            style = QuestionTagTextStyle,
            maxLines = 1,
            softWrap = false
        ).size.width + chromePx
        Triple(statusW, typeW, lastW)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxW = constraints.maxWidth
        val gapPx = with(density) { 6.dp.roundToPx() }
        val iconOnlyPx = with(density) { 28.dp.roundToPx() }
        val (statusFullPx, typeFullPx, lastFullPx) = chipWidthsPx

        val tier0Width = statusFullPx + gapPx + typeFullPx + gapPx + lastFullPx
        val tier1Width = statusFullPx + gapPx + typeFullPx + gapPx + iconOnlyPx

        val collapseLast = tier0Width > maxW
        val collapseType = collapseLast && (tier1Width > maxW)
        val statusMaxDp = if (collapseType) {
            with(density) {
                (maxW - gapPx * 2 - iconOnlyPx * 2).coerceAtLeast(0).toDp()
            }
        } else {
            null
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .testTag("question_tags_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuestionTag(
                label = statusLabel,
                icon = statusIcon,
                tone = statusTone,
                accessibilityText = statusA11y,
                enableShimmer = true,
                modifier = Modifier
                    .fillMaxHeight()
                    .then(if (statusMaxDp != null) Modifier.widthIn(max = statusMaxDp) else Modifier),
                testTag = "tag_question_status"
            )
            QuestionTag(
                label = typeLabel,
                icon = typeIcon,
                tone = QuestionTagTone.TYPE,
                accessibilityText = typeA11y,
                iconOnly = collapseType,
                enableShimmer = false,
                modifier = Modifier.fillMaxHeight(),
                testTag = "tag_question_type"
            )
            QuestionTag(
                label = lastDoneShort,
                icon = Icons.Default.Schedule,
                tone = QuestionTagTone.NEUTRAL,
                accessibilityText = lastDoneA11y,
                iconOnly = collapseLast,
                enableShimmer = false,
                modifier = Modifier.fillMaxHeight(),
                testTag = "tag_question_last_done"
            )
        }
    }
}
