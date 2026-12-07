package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized 4/8dp spacing scale for QuizForge.
 */
@Immutable
data class ForgeSpacingScale(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp
)

val ForgeSpacing = ForgeSpacingScale()

/**
 * Defined corner-radius scale for QuizForge.
 */
@Immutable
data class ForgeRadiiScale(
    val extraSmall: Dp = 8.dp,
    val small: Dp = 12.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 22.dp,
    val extraLarge: Dp = 28.dp,
    val pill: Dp = 50.dp
)

val ForgeRadii = ForgeRadiiScale()

val ForgeM3Shapes = Shapes(
    extraSmall = RoundedCornerShape(ForgeRadii.extraSmall),
    small = RoundedCornerShape(ForgeRadii.small),
    medium = RoundedCornerShape(ForgeRadii.medium),
    large = RoundedCornerShape(ForgeRadii.large),
    extraLarge = RoundedCornerShape(ForgeRadii.extraLarge)
)

/**
 * 4-level elevation hierarchy:
 * - LEVEL_0: recessed or flat containers (no shadow, subtle border)
 * - LEVEL_1: standard content cards (subtle theme-tinted shadow in light mode; elevated tonal surface in dark)
 * - LEVEL_2: interactive/hero cards (medium theme-tinted glow shadow)
 * - LEVEL_3: floating action buttons, overlays, dialogs (strong theme-tinted glow shadow)
 */
enum class ForgeElevationLevel {
    LEVEL_0,
    LEVEL_1,
    LEVEL_2,
    LEVEL_3
}

fun Modifier.forgeElevation(
    level: ForgeElevationLevel,
    shape: Shape,
    palette: ForgeThemePalette
): Modifier {
    val elevationDp = when (level) {
        ForgeElevationLevel.LEVEL_0 -> 0.dp
        ForgeElevationLevel.LEVEL_1 -> if (palette.isDark) 3.dp else 4.dp
        ForgeElevationLevel.LEVEL_2 -> if (palette.isDark) 8.dp else 10.dp
        ForgeElevationLevel.LEVEL_3 -> if (palette.isDark) 14.dp else 16.dp
    }
    if (elevationDp == 0.dp) return this

    val ambientColor = if (palette.isDark) {
        palette.glowColor.copy(alpha = 0.28f)
    } else {
        palette.glowColor.copy(alpha = 0.16f)
    }
    val spotColor = if (palette.isDark) {
        palette.glowColor.copy(alpha = 0.42f)
    } else {
        palette.glowColor.copy(alpha = 0.24f)
    }

    return this.shadow(
        elevation = elevationDp,
        shape = shape,
        ambientColor = ambientColor,
        spotColor = spotColor
    )
}

/**
 * Paints a subtle, GPU-friendly ambient radial glow near the top of screens
 * so surfaces never feel like a flat grey sheet.
 */
fun Modifier.forgeScreenGlow(palette: ForgeThemePalette): Modifier = this.drawBehind {
    drawRect(color = palette.background)
    val topRadius = size.width * 0.95f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.ambientGlowTop,
                palette.ambientGlowSecondary,
                Color.Transparent
            ),
            center = Offset(size.width * 0.82f, size.width * 0.08f),
            radius = topRadius
        ),
        radius = topRadius,
        center = Offset(size.width * 0.82f, size.width * 0.08f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.ambientGlowSecondary,
                Color.Transparent
            ),
            center = Offset(size.width * 0.14f, size.width * 0.18f),
            radius = size.width * 0.7f
        ),
        radius = size.width * 0.7f,
        center = Offset(size.width * 0.14f, size.width * 0.18f)
    )
}

/**
 * Material 3 adaptive window width classes derived from available container width.
 */
enum class ForgeWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun fromWidth(width: Dp): ForgeWidthClass = when {
            width < 600.dp -> COMPACT
            width < 840.dp -> MEDIUM
            else -> EXPANDED
        }
    }
}
