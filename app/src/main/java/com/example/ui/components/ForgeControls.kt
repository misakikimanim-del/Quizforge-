package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import kotlin.math.abs

/**
 * Signature primary gradient CTA with spring press feedback, AA-calibrated gradient contrast,
 * subtle top inner highlight, and theme-glow shadow.
 */
@Composable
fun ForgeGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ForgeTheme.radii.pill,
    brush: Brush? = null,
    icon: @Composable (() -> Unit)? = null,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }

    val activeBrush = if (enabled) {
        brush ?: palette.accessibleHorizontalBrush
    } else {
        Brush.horizontalGradient(
            listOf(
                palette.surfaceTinted,
                palette.outline.copy(alpha = 0.7f)
            )
        )
    }

    val contentColor = if (enabled) palette.onGradient else palette.textTertiary

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (enabled) {
                    Modifier.forgeElevation(ForgeElevationLevel.LEVEL_2, shape, palette)
                } else {
                    Modifier
                }
            )
            .forgePressFeedback(
                enabled = enabled,
                interactionSource = interactionSource,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .clip(shape)
            .background(activeBrush)
            .then(
                if (enabled) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.40f),
                                Color.Transparent
                            )
                        ),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = ForgeTheme.spacing.xl, vertical = 13.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(ForgeTheme.spacing.xs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Calm tonal secondary button with subtle border and spring press physics.
 */
@Composable
fun ForgeSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    cornerRadius: Dp = ForgeTheme.radii.pill,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val shape = RoundedCornerShape(cornerRadius)

    val containerColor = when {
        !enabled -> palette.surfaceTinted.copy(alpha = 0.6f)
        selected -> palette.primaryContainer
        else -> palette.surfaceRaised
    }
    val textColor = when {
        !enabled -> palette.textTertiary
        selected -> palette.onPrimaryContainer
        else -> palette.accentText
    }
    val borderColor = when {
        !enabled -> palette.outline.copy(alpha = 0.4f)
        selected -> palette.primarySolid.copy(alpha = 0.5f)
        else -> palette.outline
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .forgePressFeedback(
                enabled = enabled,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ForgeTheme.spacing.md, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(ForgeTheme.spacing.xs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile 48dp minimum touch-target icon button with optional selection ring and spring press.
 */
@Composable
fun ForgeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val resolvedSize = size.coerceAtLeast(48.dp)

    val resolvedBg = containerColor ?: when {
        selected -> palette.primaryContainer
        else -> palette.surfaceRaised
    }
    val resolvedFg = contentColor ?: when {
        !enabled -> palette.textTertiary
        selected -> palette.onPrimaryContainer
        else -> palette.textPrimary
    }
    val borderBrush = if (selected) {
        palette.primaryBrush
    } else {
        Brush.linearGradient(listOf(palette.outline, palette.outline))
    }

    Box(
        modifier = modifier
            .size(resolvedSize)
            .forgePressFeedback(
                enabled = enabled,
                pressedScale = 0.92f,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .clip(CircleShape)
            .background(resolvedBg)
            .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedFg,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Elevated pill filter chip with smooth color transition, haptic tick, and >= 48dp min height.
 */
@Composable
fun ForgeFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val shape = RoundedCornerShape(ForgeTheme.radii.pill)

    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.surfaceTinted.copy(alpha = 0.5f)
            selected -> palette.primaryContainer
            else -> palette.surfaceRaised
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "ChipBg"
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.textTertiary
            selected -> palette.onPrimaryContainer
            else -> palette.textSecondary
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "ChipFg"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .forgePressFeedback(
                enabled = enabled,
                onClick = {
                    ForgeHaptics.tick(view)
                    onClick()
                }
            )
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.primarySolid else palette.outline,
                shape = shape
            )
            .padding(horizontal = ForgeTheme.spacing.md, vertical = 10.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Apple-inspired segmented control with a smooth spring-sliding active pill indicator.
 */
@Composable
fun <T> ForgeSegmentedControl(
    items: List<T>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemIcon: ((T) -> ImageVector)? = null,
    itemTestTag: ((Int) -> String)? = null
) {
    if (items.isEmpty()) return
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val outerShape = RoundedCornerShape(ForgeTheme.radii.pill)
    val safeSelected = selectedIndex.coerceIn(0, items.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(outerShape)
            .background(palette.surfaceTinted)
            .border(1.dp, palette.outline, outerShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeSelected,
            animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
            label = "SegmentedIndicatorOffset"
        )

        // Sliding gradient pill
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .forgeElevation(ForgeElevationLevel.LEVEL_1, outerShape, palette)
                .clip(outerShape)
                .background(palette.accessibleHorizontalBrush)
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == safeSelected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.onGradient else palette.textSecondary,
                    animationSpec = ForgeMotion.snappySpring(),
                    label = "SegmentTextColor"
                )
                val segTag = itemTestTag?.invoke(index)
                val iconVector = itemIcon?.invoke(item)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(outerShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (index != safeSelected) {
                                ForgeHaptics.tick(view)
                                onItemSelected(index)
                            }
                        }
                        .then(
                            if (!segTag.isNullOrBlank()) Modifier.testTag(segTag) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        if (iconVector != null) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = if (enabled) textColor else palette.textTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = itemLabel(item),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (enabled) textColor else palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom pill switch with signature gradient fill, spring-animated thumb, and 48dp accessible hit area.
 */
@Composable
fun ForgeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "SwitchThumbOffset"
    )

    val trackBrush = if (checked && enabled) {
        palette.accessibleHorizontalBrush
    } else {
        val disabledOrOff = if (enabled) palette.surfaceTinted else palette.surfaceTinted.copy(alpha = 0.5f)
        Brush.horizontalGradient(listOf(disabledOrOff, disabledOrOff))
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { next ->
                    ForgeHaptics.tick(view)
                    onCheckedChange(next)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(CircleShape)
                .background(trackBrush)
                .border(
                    width = 1.dp,
                    color = if (checked) Color.Transparent else palette.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(28.dp)
                    .forgeElevation(ForgeElevationLevel.LEVEL_1, CircleShape, palette)
                    .clip(CircleShape)
                    .background(if (enabled) palette.onGradient else palette.textTertiary)
            )
        }
    }
}

/**
 * Gradient-tracked slider backed by Material 3 Slider for full accessibility & drag precision,
 * with a large tactile thumb and subtle haptic ticks when crossing 10% increments.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ForgeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val initialFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var lastHapticStep by remember {
        mutableFloatStateOf(kotlin.math.round(initialFraction * 10f))
    }

    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        // Inactive track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(palette.surfaceTinted)
                .border(0.75.dp, palette.outline, CircleShape)
        ) {
            // Gradient active track
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (enabled) palette.accessibleHorizontalBrush
                            else Brush.horizontalGradient(listOf(palette.textTertiary, palette.textTertiary))
                        )
                )
            }
        }

        Slider(
            value = value,
            onValueChange = { next ->
                val nextFraction = ((next - valueRange.start) / span).coerceIn(0f, 1f)
                val step = kotlin.math.round(nextFraction * 10f)
                if (abs(step - lastHapticStep) >= 1f) {
                    lastHapticStep = step
                    ForgeHaptics.tick(view)
                }
                onValueChange(next)
            },
            enabled = enabled,
            valueRange = valueRange,
            thumb = {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .then(
                            if (enabled) Modifier.forgeElevation(ForgeElevationLevel.LEVEL_2, CircleShape, palette)
                            else Modifier
                        )
                        .clip(CircleShape)
                        .background(if (enabled) palette.surfaceRaised else palette.surfaceTinted)
                        .border(
                            width = 3.dp,
                            brush = if (enabled) palette.accessibleLinearBrush
                            else Brush.linearGradient(listOf(palette.textTertiary, palette.textTertiary)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (enabled) palette.primarySolid else palette.textTertiary)
                    )
                }
            },
            track = {
                // Track is drawn below the Slider using palette.accessibleHorizontalBrush
                Spacer(modifier = Modifier.fillMaxWidth().height(10.dp))
            },
            colors = SliderDefaults.colors(
                thumbColor = if (enabled) palette.primarySolid else palette.textTertiary,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                disabledThumbColor = palette.textTertiary,
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
