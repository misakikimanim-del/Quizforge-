package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalAppGradient = staticCompositionLocalOf { AppGradientTheme.ORIGINAL }
val LocalForgePalette = staticCompositionLocalOf { AppGradientTheme.ORIGINAL.derivePalette(isDark = false) }
val LocalForgeCustomization = staticCompositionLocalOf { ForgeThemeCustomization() }
val LocalForgeSpacing = staticCompositionLocalOf { ForgeSpacing }
val LocalForgeRadii = staticCompositionLocalOf { ForgeRadii }
val LocalForgeWidthClass = staticCompositionLocalOf { ForgeWidthClass.COMPACT }
val LocalBottomBarClearance = staticCompositionLocalOf { 16.dp }
val LocalStudyTextScale = staticCompositionLocalOf { StudyTextScale.COMFORTABLE }

object ForgeTheme {
    val palette: ForgeThemePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalForgePalette.current

    val customization: ForgeThemeCustomization
        @Composable
        @ReadOnlyComposable
        get() = LocalForgeCustomization.current

    val spacing: ForgeSpacingScale
        @Composable
        @ReadOnlyComposable
        get() = LocalForgeSpacing.current

    val radii: ForgeRadiiScale
        @Composable
        @ReadOnlyComposable
        get() = LocalForgeRadii.current

    val widthClass: ForgeWidthClass
        @Composable
        @ReadOnlyComposable
        get() = LocalForgeWidthClass.current

    val bottomBarClearance: Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalBottomBarClearance.current

    val extendedTypography: ForgeExtendedTypography
        get() = ForgeTypography
}

@Composable
private fun rememberAnimatedPalette(
    target: ForgeThemePalette,
    reducedMotion: Boolean
): ForgeThemePalette {
    val spec = tween<Color>(
        durationMillis = if (reducedMotion) ForgeMotion.DurationReducedFade else ForgeMotion.DurationMedium,
        easing = ForgeMotion.EasingStandard
    )

    val gradStart by animateColorAsState(target.gradientStart, spec, label = "ThemeGradStart")
    val gradMid by animateColorAsState(target.gradientMid, spec, label = "ThemeGradMid")
    val gradEnd by animateColorAsState(target.gradientEnd, spec, label = "ThemeGradEnd")
    val accStart by animateColorAsState(target.accessibleGradientColors[0], spec, label = "ThemeAccStart")
    val accMid by animateColorAsState(target.accessibleGradientColors[1], spec, label = "ThemeAccMid")
    val accEnd by animateColorAsState(target.accessibleGradientColors[2], spec, label = "ThemeAccEnd")
    val textGradStart by animateColorAsState(target.textGradientColors[0], spec, label = "ThemeTextGradStart")
    val textGradMid by animateColorAsState(target.textGradientColors[1], spec, label = "ThemeTextGradMid")
    val textGradEnd by animateColorAsState(target.textGradientColors[2], spec, label = "ThemeTextGradEnd")
    val primarySolid by animateColorAsState(target.primarySolid, spec, label = "ThemePrimarySolid")
    val onPrimarySolid by animateColorAsState(target.onPrimarySolid, spec, label = "ThemeOnPrimarySolid")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "ThemePrimaryCont")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "ThemeOnPrimaryCont")
    val accentText by animateColorAsState(target.accentText, spec, label = "ThemeAccentText")
    val glowColor by animateColorAsState(target.glowColor, spec, label = "ThemeGlow")
    val background by animateColorAsState(target.background, spec, label = "ThemeBg")
    val surface by animateColorAsState(target.surface, spec, label = "ThemeSurface")
    val surfaceRaised by animateColorAsState(target.surfaceRaised, spec, label = "ThemeSurfaceRaised")
    val surfaceTinted by animateColorAsState(target.surfaceTinted, spec, label = "ThemeSurfaceTinted")
    val segmentSlotFill by animateColorAsState(target.segmentSlotFill, spec, label = "ThemeSegmentSlotFill")
    val segmentSlotOutline by animateColorAsState(target.segmentSlotOutline, spec, label = "ThemeSegmentSlotOutline")
    val textPrimary by animateColorAsState(target.textPrimary, spec, label = "ThemeTextPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, spec, label = "ThemeTextSecondary")
    val textTertiary by animateColorAsState(target.textTertiary, spec, label = "ThemeTextTertiary")
    val outline by animateColorAsState(target.outline, spec, label = "ThemeOutline")
    val outlineSubtle by animateColorAsState(target.outlineSubtle, spec, label = "ThemeOutlineSubtle")
    val innerHighlight by animateColorAsState(target.innerHighlight, spec, label = "ThemeInnerHighlight")
    val ambientGlowTop by animateColorAsState(target.ambientGlowTop, spec, label = "ThemeAmbientTop")
    val ambientGlowSecondary by animateColorAsState(target.ambientGlowSecondary, spec, label = "ThemeAmbientSec")
    val correct by animateColorAsState(target.correct, spec, label = "ThemeCorrect")
    val correctContainer by animateColorAsState(target.correctContainer, spec, label = "ThemeCorrectCont")
    val wrong by animateColorAsState(target.wrong, spec, label = "ThemeWrong")
    val wrongContainer by animateColorAsState(target.wrongContainer, spec, label = "ThemeWrongCont")
    val warning by animateColorAsState(target.warning, spec, label = "ThemeWarning")
    val warningContainer by animateColorAsState(target.warningContainer, spec, label = "ThemeWarningCont")
    val xpGold by animateColorAsState(target.xpGold, spec, label = "ThemeXpGold")
    val xpGoldContainer by animateColorAsState(target.xpGoldContainer, spec, label = "ThemeXpGoldCont")
    val streakFlame by animateColorAsState(target.streakFlame, spec, label = "ThemeStreak")
    val streakFlameContainer by animateColorAsState(target.streakFlameContainer, spec, label = "ThemeStreakCont")

    return target.copy(
        gradientStart = gradStart,
        gradientMid = gradMid,
        gradientEnd = gradEnd,
        gradientColors = listOf(gradStart, gradMid, gradEnd),
        accessibleGradientColors = listOf(accStart, accMid, accEnd),
        textGradientColors = listOf(textGradStart, textGradMid, textGradEnd),
        primarySolid = primarySolid,
        onPrimarySolid = onPrimarySolid,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        accentText = accentText,
        glowColor = glowColor,
        background = background,
        surface = surface,
        surfaceRaised = surfaceRaised,
        surfaceTinted = surfaceTinted,
        segmentSlotFill = segmentSlotFill,
        segmentSlotOutline = segmentSlotOutline,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
        outline = outline,
        outlineSubtle = outlineSubtle,
        innerHighlight = innerHighlight,
        ambientGlowTop = ambientGlowTop,
        ambientGlowSecondary = ambientGlowSecondary,
        correct = correct,
        correctContainer = correctContainer,
        wrong = wrong,
        wrongContainer = wrongContainer,
        warning = warning,
        warningContainer = warningContainer,
        xpGold = xpGold,
        xpGoldContainer = xpGoldContainer,
        streakFlame = streakFlame,
        streakFlameContainer = streakFlameContainer
    )
}

@Composable
fun QuizForgeTheme(
    darkTheme: Boolean = false,
    gradientTheme: AppGradientTheme = AppGradientTheme.ORIGINAL,
    customization: ForgeThemeCustomization = ForgeThemeCustomization(),
    studyTextScale: StudyTextScale = StudyTextScale.COMFORTABLE,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val isAppForeground = rememberAppForeground()
    val isLowRamMode = rememberLowRamDevice()
    val rawPalette = deriveForgePalette(
        theme = gradientTheme,
        isDark = darkTheme,
        customization = customization
    )
    val palette = rememberAnimatedPalette(target = rawPalette, reducedMotion = reducedMotion)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primarySolid,
            onPrimary = palette.onPrimarySolid,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.gradientStart,
            onSecondary = palette.onGradient,
            secondaryContainer = palette.surfaceTinted,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.xpGold,
            onTertiary = palette.onWarning,
            tertiaryContainer = palette.xpGoldContainer,
            onTertiaryContainer = palette.xpGold,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceTinted,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceRaised,
            surfaceContainerHighest = palette.surfaceTinted,
            outline = palette.outline,
            outlineVariant = palette.outlineSubtle,
            error = palette.wrong,
            onError = palette.onWrong,
            errorContainer = palette.wrongContainer,
            onErrorContainer = palette.wrong
        )
    } else {
        lightColorScheme(
            primary = palette.primarySolid,
            onPrimary = palette.onPrimarySolid,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.gradientStart,
            onSecondary = palette.onGradient,
            secondaryContainer = palette.surfaceTinted,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.xpGold,
            onTertiary = palette.onWarning,
            tertiaryContainer = palette.xpGoldContainer,
            onTertiaryContainer = palette.xpGold,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceTinted,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceRaised,
            surfaceContainerHighest = palette.surfaceTinted,
            outline = palette.outline,
            outlineVariant = palette.outlineSubtle,
            error = palette.wrong,
            onError = palette.onWrong,
            errorContainer = palette.wrongContainer,
            onErrorContainer = palette.wrong
        )
    }

    CompositionLocalProvider(
        LocalAppGradient provides gradientTheme,
        LocalForgePalette provides palette,
        LocalForgeCustomization provides customization,
        LocalForgeSpacing provides ForgeSpacing,
        LocalForgeRadii provides ForgeRadii,
        LocalReducedMotion provides reducedMotion,
        LocalAppForeground provides isAppForeground,
        LocalLowRamMode provides isLowRamMode,
        LocalStudyTextScale provides studyTextScale
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ForgeM3Shapes,
            content = content
        )
    }
}
