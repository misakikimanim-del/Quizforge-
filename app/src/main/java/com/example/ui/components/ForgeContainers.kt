package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.theme.forgeScreenGlow
import com.example.ui.util.ForgeHaptics

/**
 * Full-screen canvas wrapper applying the theme's tinted background and subtle ambient top glow.
 */
@Composable
fun ForgeScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = ForgeTheme.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .forgeScreenGlow(palette),
        content = content
    )
}

/**
 * Layered card container with theme-tinted elevation shadow and hairline gradient/highlight border.
 */
@Composable
fun ForgeElevatedCard(
    modifier: Modifier = Modifier,
    elevationLevel: ForgeElevationLevel = ForgeElevationLevel.LEVEL_1,
    shape: Shape = RoundedCornerShape(ForgeTheme.radii.large),
    backgroundColor: Color? = null,
    borderBrush: Brush? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = ForgeTheme.palette
    val resolvedBg = backgroundColor ?: when (elevationLevel) {
        ForgeElevationLevel.LEVEL_0 -> palette.surfaceTinted
        ForgeElevationLevel.LEVEL_1 -> palette.surface
        ForgeElevationLevel.LEVEL_2, ForgeElevationLevel.LEVEL_3 -> palette.surfaceRaised
    }

    val resolvedBorder = when {
        borderBrush != null -> BorderStroke(1.dp, borderBrush)
        borderColor != null -> BorderStroke(1.dp, borderColor)
        elevationLevel == ForgeElevationLevel.LEVEL_2 -> BorderStroke(1.dp, palette.hairlineBorderBrush)
        else -> BorderStroke(1.dp, palette.outline.copy(alpha = if (palette.isDark) 0.7f else 0.75f))
    }

    Surface(
        modifier = modifier
            .forgeElevation(elevationLevel, shape, palette)
            .clip(shape),
        shape = shape,
        color = resolvedBg,
        border = resolvedBorder,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                drawContent()
                // Crisp subtle inner top highlight on elevated cards
                if (elevationLevel != ForgeElevationLevel.LEVEL_0) {
                    drawLine(
                        color = palette.innerHighlight,
                        start = Offset(20f, 1.5f),
                        end = Offset(size.width - 20f, 1.5f),
                        strokeWidth = 1.5f
                    )
                }
            }
        ) {
            content()
        }
    }
}

/**
 * Interactive card with spring press physics, haptic tap, and optional selected highlight state.
 */
@Composable
fun ForgeTappableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    elevationLevel: ForgeElevationLevel = ForgeElevationLevel.LEVEL_1,
    shape: Shape = RoundedCornerShape(ForgeTheme.radii.large),
    backgroundColor: Color? = null,
    testTag: String = "",
    content: @Composable () -> Unit
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current

    val resolvedBg = backgroundColor ?: when {
        selected -> palette.primaryContainer.copy(alpha = if (palette.isDark) 0.55f else 0.45f)
        elevationLevel == ForgeElevationLevel.LEVEL_2 -> palette.surfaceRaised
        else -> palette.surface
    }
    val resolvedBorderBrush = if (selected) {
        palette.accessibleLinearBrush
    } else if (elevationLevel == ForgeElevationLevel.LEVEL_2) {
        palette.hairlineBorderBrush
    } else {
        null
    }

    ForgeElevatedCard(
        modifier = modifier
            .forgePressFeedback(
                enabled = enabled,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        elevationLevel = if (selected) ForgeElevationLevel.LEVEL_2 else elevationLevel,
        shape = shape,
        backgroundColor = resolvedBg,
        borderBrush = resolvedBorderBrush,
        content = content
    )
}

/**
 * Structured list item with optional leading slot, title/subtitle, trailing slot, and 48dp+ touch comfort.
 */
@Composable
fun ForgeListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current

    val rowModifier = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp)
        .then(
            if (onClick != null) {
                Modifier.forgePressFeedback(
                    enabled = enabled,
                    onClick = {
                        ForgeHaptics.tap(view)
                        onClick()
                    }
                )
            } else {
                Modifier
            }
        )
        .padding(horizontal = ForgeTheme.spacing.md, vertical = ForgeTheme.spacing.sm)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(ForgeTheme.spacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) palette.textPrimary else palette.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(ForgeTheme.spacing.sm))
            trailing()
        }
    }
}

/**
 * Theme-aware composable helper that derives a WCAG AA contrast-safe palette from a user-chosen hex color.
 */
@Composable
fun rememberUserColorPalette(colorHex: String): com.example.ui.theme.UserColorPalette {
    val palette = ForgeTheme.palette
    return androidx.compose.runtime.remember(colorHex, palette.isDark, palette.surface) {
        com.example.ui.theme.deriveUserColorPalette(
            baseColor = parseHexColor(colorHex),
            isDark = palette.isDark,
            surfaceReference = palette.surface
        )
    }
}

/**
 * AA-contrast badge using hex string (compatible with existing Deck/Tag badges).
 */
@Composable
fun ForgeBadge(
    text: String,
    modifier: Modifier = Modifier,
    colorHex: String = "#8B3DFF"
) {
    ForgeBadge(
        text = text,
        accentColor = parseHexColor(colorHex),
        modifier = modifier
    )
}

/**
 * AA-contrast pill badge with optional leading icon.
 * Guarantees >= 4.5:1 contrast even for pale user-picked colours like #FFFF88.
 */
@Composable
fun ForgeBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color? = null
) {
    val palette = ForgeTheme.palette
    val userPalette = androidx.compose.runtime.remember(accentColor, palette.isDark, palette.surface) {
        com.example.ui.theme.deriveUserColorPalette(
            baseColor = accentColor,
            isDark = palette.isDark,
            surfaceReference = palette.surface
        )
    }
    val resolvedContainer = containerColor ?: userPalette.containerColor
    val resolvedTextColor = if (containerColor != null) {
        com.example.ui.theme.deriveUserColorPalette(
            baseColor = accentColor,
            isDark = palette.isDark,
            surfaceReference = containerColor
        ).contentColor
    } else {
        userPalette.contentColor
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
            .background(resolvedContainer)
            .border(
                width = 0.75.dp,
                color = userPalette.borderColor,
                shape = RoundedCornerShape(ForgeTheme.radii.pill)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTextColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(resolvedTextColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = resolvedTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Animated gradient progress bar with subtle moving shimmer highlight (respects reduced motion).
 */
@Composable
fun ForgeProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    brush: Brush? = null,
    backgroundColor: Color? = null,
    animated: Boolean = true,
    shimmerEnabled: Boolean = true
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val effectiveBrush = brush ?: palette.primaryBrush
    val effectiveTrack = backgroundColor ?: palette.surfaceTinted
    val clampedProgress = progress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = if (reducedMotion) {
            ForgeMotion.reducedMotionTween()
        } else {
            ForgeMotion.smoothSpring()
        },
        label = "ForgeProgressBarAnim"
    )
    val displayProgress = if (animated) animatedProgress else clampedProgress

    val shimmerOffset = if (shimmerEnabled && !reducedMotion && !isLowRam && isForeground && displayProgress > 0.04f) {
        val infiniteTransition = rememberInfiniteTransition(label = "ProgressShimmer")
        val anim by infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ShimmerPhase"
        )
        anim
    } else {
        -1f
    }

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(effectiveTrack)
            .border(0.5.dp, palette.outline.copy(alpha = 0.5f), CircleShape)
    ) {
        val density = LocalDensity.current
        val minFillPx = with(density) { height.toPx() }
        val maxWidthPx = constraints.maxWidth.toFloat()
        val effectiveFillFraction = if (displayProgress > 0f && maxWidthPx > 0f) {
            maxOf(displayProgress, (minFillPx / maxWidthPx).coerceAtMost(1f))
        } else {
            0f
        }
        if (effectiveFillFraction > 0f) {
            Box(
                modifier = Modifier
                    .height(height)
                    .fillMaxWidth(effectiveFillFraction)
                    .clip(CircleShape)
                    .background(effectiveBrush)
                    .drawWithContent {
                        drawContent()
                        if (shimmerOffset >= -0.35f) {
                            val centerX = size.width * shimmerOffset
                            val bandWidth = (size.width * 0.32f).coerceAtLeast(36f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.28f),
                                        Color.Transparent
                                    ),
                                    startX = centerX - bandWidth,
                                    endX = centerX + bandWidth
                                )
                            )
                        }
                    }
            )
        }
    }
}

/**
 * Cohesive themed dialog shell with floating card styling, layered light shadow + dark theme glow,
 * hairline gradient border, header icon badge, optional Android 12+ blur scrim, and spring entrance.
 */
@Composable
fun ForgeDialogShell(
    title: String,
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    headerIconVector: ImageVector? = null,
    headerIconTint: Color? = null,
    headerIconBg: Color? = null,
    showCloseButton: Boolean = false,
    dismissButton: (@Composable () -> Unit)? = null,
    maxWidth: Dp = 560.dp,
    dismissOnTapOutside: Boolean = true,
    content: @Composable () -> Unit
) {
    ForgeFloatingDialogFrame(
        title = title,
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        subtitle = subtitle,
        icon = icon,
        headerIconVector = headerIconVector,
        headerIconTint = headerIconTint,
        headerIconBg = headerIconBg,
        showCloseButton = showCloseButton,
        dismissButton = dismissButton,
        maxWidth = maxWidth,
        dismissOnTapOutside = dismissOnTapOutside,
        content = content
    )
}

/**
 * Cohesive themed bottom sheet shell with consistent rounded corners and drag handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgeBottomSheetShell(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = ForgeTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(
            topStart = ForgeTheme.radii.extraLarge,
            topEnd = ForgeTheme.radii.extraLarge
        ),
        containerColor = palette.surfaceRaised,
        contentColor = palette.textPrimary,
        content = content
    )
}

/**
 * Section header with confident title and optional interactive action button (48dp touch height).
 */
@Composable
fun ForgeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .forgePressFeedback(
                        onClick = {
                            ForgeHaptics.tap(view)
                            onActionClick()
                        }
                    )
                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                    .padding(horizontal = ForgeTheme.spacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentText
                )
            }
        }
    }
}

/**
 * Inviting empty-state card with tinted emblem, clear copy, and optional CTA.
 */
@Composable
fun ForgeEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    @DrawableRes illustrationRes: Int? = null
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ForgeTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (illustrationRes != null) {
                Box(
                    modifier = Modifier
                        .size(width = 148.dp, height = 110.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceTinted)
                        .border(1.5.dp, palette.outline, RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = illustrationRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(ForgeTheme.spacing.md))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionText.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(ForgeTheme.spacing.md))
                ForgeGradientButton(
                    text = actionText,
                    onClick = onActionClick
                )
            }
        }
    }
}

/**
 * Rewarding stat tile with tabular figures, semantic tinted icon well, and elevated surface depth.
 */
@Composable
fun ForgeStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val iconBg = containerColor ?: accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.13f)

    val cardContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 20.sp),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (onClick != null) {
        ForgeTappableCard(
            onClick = onClick,
            modifier = modifier,
            elevationLevel = ForgeElevationLevel.LEVEL_1,
            content = cardContent
        )
    } else {
        ForgeElevatedCard(
            modifier = modifier,
            elevationLevel = ForgeElevationLevel.LEVEL_1,
            content = cardContent
        )
    }
}
