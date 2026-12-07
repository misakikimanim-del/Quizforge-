package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// QuizForge Primary Brand Colors (preserved for compatibility across existing screens)
val ForgePurple = Color(0xFF651B9E)
val ForgeDarkPurple = Color(0xFF4A1078)
val ForgePink = Color(0xFFE91E63)
val ForgeDarkPink = Color(0xFFC2185B)
val ForgeMagenta = Color(0xFFD81B60)

// Legacy Accent Constants (preserved for compatibility; Stage 1+ uses ForgeTheme.palette semantic colors)
val ForgeGold = Color(0xFFFFB300)
val ForgeSparkYellow = Color(0xFFFFD54F)
val ForgeGreen = Color(0xFF00C853)
val ForgeRed = Color(0xFFFF1744)
val ForgeLightPink = Color(0xFFFCE4EC)

// Legacy Neutral Constants (preserved for compatibility)
val LightBackground = Color(0xFFF5F6F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9ECF2)
val LightTextPrimary = Color(0xFF111827)
val LightTextSecondary = Color(0xFF6B7280)
val LightOutline = Color(0xFFE2E5EB)

val DarkBackground = Color(0xFF121018)
val DarkSurface = Color(0xFF1C1827)
val DarkSurfaceVariant = Color(0xFF282337)
val DarkTextPrimary = Color(0xFFF5F3FB)
val DarkTextSecondary = Color(0xFFA59FB7)
val DarkOutline = Color(0xFF38324C)

// Default / fallback Gradients (preserved for compatibility)
val ForgePrimaryGradient = Brush.horizontalGradient(
    colors = listOf(ForgePink, ForgePurple)
)

val ForgeSparkGradient = Brush.linearGradient(
    colors = listOf(ForgeDarkPink, ForgePurple)
)

val ForgeGoldGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFFFF8F00), ForgeGold)
)

val ForgeSuccessGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00B0FF), ForgeGreen)
)

enum class CardContrastLevel(val id: String, val label: String) {
    SOFT("soft", "Soft"),
    BALANCED("balanced", "Balanced"),
    HIGH("high", "High");

    companion object {
        fun fromId(id: String?): CardContrastLevel =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BALANCED
    }
}

@Immutable
data class ForgeThemeCustomization(
    val oledBlackMode: Boolean = false,
    val cardContrastLevel: CardContrastLevel = CardContrastLevel.BALANCED,
    val useCustomTheme: Boolean = false,
    val customStartHex: String = "#E91E63",
    val customEndHex: String = "#8B3DFF"
)

/**
 * Signature gradient themes for QuizForge.
 * Note: startColor, endColor, mainColorLight, mainColorDark, and getMainColor()
 * for ORIGINAL, WAVE, SUNSET, and STEEL are verified by QuizForgeCoreTests and must remain exact.
 */
enum class AppGradientTheme(
    val id: String,
    val displayName: String,
    val startColor: Color,
    val endColor: Color,
    val mainColorLight: Color,
    val mainColorDark: Color,
    val description: String
) {
    ORIGINAL(
        id = "original",
        displayName = "Original",
        startColor = Color(0xFFE91E63),
        endColor = Color(0xFF8B3DFF),
        mainColorLight = Color(0xFF651B9E),
        mainColorDark = Color(0xFFDF2BFF),
        description = "Signature Purple & Pink (#E91E63 → #8B3DFF)"
    ),
    WAVE(
        id = "wave",
        displayName = "Wave",
        startColor = Color(0xFF5CDB95),
        endColor = Color(0xFF05386B),
        mainColorLight = Color(0xFF05386B),
        mainColorDark = Color(0xFF5CDB95),
        description = "Mint to Ocean Deep (#5CDB95 → #05386B)"
    ),
    SUNSET(
        id = "sunset",
        displayName = "Sunset",
        startColor = Color(0xFFCC5333),
        endColor = Color(0xFF23074D),
        mainColorLight = Color(0xFF23074D),
        mainColorDark = Color(0xFFCC5333),
        description = "Amber to Midnight Plum (#CC5333 → #23074D)"
    ),
    STEEL(
        id = "steel",
        displayName = "Steel",
        startColor = Color(0xFFCBCAA5),
        endColor = Color(0xFF334D50),
        mainColorLight = Color(0xFF334D50),
        mainColorDark = Color(0xFFCBCAA5),
        description = "Warm Sand to Slate Teal (#CBCAA5 → #334D50)"
    ),
    EMBER(
        id = "ember",
        displayName = "Solar Amber",
        startColor = Color(0xFFFF8F00),
        endColor = Color(0xFFD84315),
        mainColorLight = Color(0xFFBF360C),
        mainColorDark = Color(0xFFFFAB40),
        description = "Blazing Amber to Copper Ember (#FF8F00 → #D84315)"
    ),
    AURORA(
        id = "aurora",
        displayName = "Aurora Cyan",
        startColor = Color(0xFF00E5FF),
        endColor = Color(0xFF006D77),
        mainColorLight = Color(0xFF005F73),
        mainColorDark = Color(0xFF48E5FF),
        description = "Arctic Cyan to Deep Lagoon (#00E5FF → #006D77)"
    ),
    BOTANIC(
        id = "botanic",
        displayName = "Botanic Lime",
        startColor = Color(0xFF84CC16),
        endColor = Color(0xFF14532D),
        mainColorLight = Color(0xFF166534),
        mainColorDark = Color(0xFFA3E635),
        description = "Vibrant Leaf Lime to Forest (#84CC16 → #14532D)"
    ),
    MIDNIGHT(
        id = "midnight",
        displayName = "Royal Indigo",
        startColor = Color(0xFF6366F1),
        endColor = Color(0xFF1E1B4B),
        mainColorLight = Color(0xFF3730A3),
        mainColorDark = Color(0xFF818CF8),
        description = "Electric Indigo to Starry Navy (#6366F1 → #1E1B4B)"
    ),
    ROSEGOLD(
        id = "rosegold",
        displayName = "Rose Gold",
        startColor = Color(0xFFF4A29E),
        endColor = Color(0xFF8D3F52),
        mainColorLight = Color(0xFF8D3F52),
        mainColorDark = Color(0xFFF7B7B3),
        description = "Champagne Coral to Burnished Rose (#F4A29E → #8D3F52)"
    );

    val midColor: Color
        get() = lerp(startColor, endColor, 0.5f)

    val mainColor: Color
        get() = mainColorLight

    fun getMainColor(isDarkMode: Boolean): Color = if (isDarkMode) mainColorDark else mainColorLight

    val brush: Brush
        get() = Brush.horizontalGradient(listOf(startColor, endColor))

    val linearBrush: Brush
        get() = Brush.linearGradient(listOf(startColor, endColor))

    val verticalBrush: Brush
        get() = Brush.verticalGradient(listOf(startColor, endColor))

    /**
     * Derives the full theme-aware palette for light or dark mode directly from this gradient.
     */
    fun derivePalette(isDark: Boolean): ForgeThemePalette =
        deriveForgePalette(
            theme = this,
            isDark = isDark,
            customization = ForgeThemeCustomization()
        )

    fun deriveTextGradientColors(
        isDark: Boolean,
        referenceSurface: Color = if (isDark) lerp(Color(0xFF211E30), endColor, 0.17f) else Color(0xFFFFFFFF)
    ): List<Color> = deriveGradientTextStops(
        startColor = startColor,
        endColor = endColor,
        isDark = isDark,
        referenceSurface = referenceSurface
    )

    companion object {
        fun fromId(id: String?): AppGradientTheme {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: ORIGINAL
        }
    }
}

fun parseColorHex(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    val value = cleaned.toLongOrNull(16) ?: return fallback
    return when (cleaned.length) {
        6 -> Color((0xFF000000L or value).toInt())
        8 -> Color(value.toInt())
        else -> fallback
    }
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun deriveGradientTextStops(
    startColor: Color,
    endColor: Color,
    isDark: Boolean,
    referenceSurface: Color = if (isDark) lerp(Color(0xFF211E30), endColor, 0.17f) else Color(0xFFFFFFFF)
): List<Color> {
    val midColor = lerp(startColor, endColor, 0.5f)
    if (!isDark) {
        return listOf(
            ensureMinimumContrast(startColor, listOf(referenceSurface), Color(0xFF121624), 3.7f),
            ensureMinimumContrast(midColor, listOf(referenceSurface), Color(0xFF121624), 3.7f),
            ensureMinimumContrast(endColor, listOf(referenceSurface), Color(0xFF121624), 3.7f)
        )
    }
    val textStart = ensureDarkTextContrast(startColor, referenceSurface, minRatio = 4.8f)
    val textEnd = ensureDarkTextContrast(endColor, referenceSurface, minRatio = 4.8f)
    val textMid = ensureDarkTextContrast(lerp(textStart, textEnd, 0.5f), referenceSurface, minRatio = 4.8f)
    return listOf(textStart, textMid, textEnd)
}

fun deriveForgePalette(
    theme: AppGradientTheme,
    isDark: Boolean,
    customization: ForgeThemeCustomization = ForgeThemeCustomization()
): ForgeThemePalette {
    val activeStart = if (customization.useCustomTheme) {
        parseColorHex(customization.customStartHex, theme.startColor)
    } else {
        theme.startColor
    }
    val activeEnd = if (customization.useCustomTheme) {
        parseColorHex(customization.customEndHex, theme.endColor)
    } else {
        theme.endColor
    }
    val activeMid = lerp(activeStart, activeEnd, 0.5f)

    val computedMainLight = if (customization.useCustomTheme) {
        val deeper = if (activeEnd.luminance() <= activeStart.luminance()) activeEnd else activeStart
        ensureContrastOnWhite(deeper, lerp(deeper, Color(0xFF101422), 0.72f), minRatio = 4.6f)
    } else {
        theme.mainColorLight
    }
    val computedMainDark = if (customization.useCustomTheme) {
        val brighter = if (activeStart.luminance() >= activeEnd.luminance()) activeStart else activeEnd
        ensureDarkTextContrast(brighter, Color(0xFF121218), minRatio = 5.0f)
    } else {
        theme.mainColorDark
    }

    val anchorDark = lerp(activeEnd, Color(0xFF0E1117), 0.35f)
    val rawStops = listOf(activeStart, activeMid, activeEnd)

    val accessibleStart = ensureContrastOnWhite(activeStart, anchorDark, minRatio = 4.6f)
    val accessibleMid = ensureContrastOnWhite(activeMid, anchorDark, minRatio = 4.6f)
    val accessibleEnd = ensureContrastOnWhite(activeEnd, anchorDark, minRatio = 4.6f)
    val accessibleStops = listOf(accessibleStart, accessibleMid, accessibleEnd)

    val rawPrimary = if (isDark) computedMainDark else computedMainLight
    val isOled = isDark && customization.oledBlackMode
    val contrast = customization.cardContrastLevel

    val baseBackground = when {
        isOled -> Color(0xFF000000)
        isDark -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFF15131E), activeEnd, 0.14f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFF100F17), activeEnd, 0.16f)
            CardContrastLevel.HIGH -> lerp(Color(0xFF09090E), activeEnd, 0.10f)
        }
        else -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFFF9FAFC), computedMainLight, 0.025f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFFF6F7FB), computedMainLight, 0.045f)
            CardContrastLevel.HIGH -> lerp(Color(0xFFE9ECF4), computedMainLight, 0.065f)
        }
    }

    val surfaceLevel1 = when {
        isOled -> when (contrast) {
            CardContrastLevel.SOFT -> Color(0xFF060609)
            CardContrastLevel.BALANCED -> Color(0xFF09090D)
            CardContrastLevel.HIGH -> Color(0xFF0E0E14)
        }
        isDark -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFF191726), activeEnd, 0.13f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFF181624), activeEnd, 0.15f)
            CardContrastLevel.HIGH -> lerp(Color(0xFF161422), activeEnd, 0.16f)
        }
        else -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFFFCFDFF), computedMainLight, 0.01f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFFFBFCFF), computedMainLight, 0.015f)
            CardContrastLevel.HIGH -> lerp(Color(0xFFF6F8FC), computedMainLight, 0.022f)
        }
    }

    val surfaceLevel2 = when {
        isOled -> when (contrast) {
            CardContrastLevel.SOFT -> Color(0xFF0D0D12)
            CardContrastLevel.BALANCED -> Color(0xFF121219)
            CardContrastLevel.HIGH -> Color(0xFF171721)
        }
        isDark -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFF1E1C2D), activeEnd, 0.14f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFF211E30), activeEnd, 0.17f)
            CardContrastLevel.HIGH -> lerp(Color(0xFF262339), activeEnd, 0.18f)
        }
        else -> Color(0xFFFFFFFF)
    }

    val surfaceLevel3 = when {
        isOled -> when (contrast) {
            CardContrastLevel.SOFT -> Color(0xFF14141D)
            CardContrastLevel.BALANCED -> Color(0xFF1B1B26)
            CardContrastLevel.HIGH -> Color(0xFF222230)
        }
        isDark -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFF252236), activeStart, 0.08f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFF2A263D), activeStart, 0.10f)
            CardContrastLevel.HIGH -> lerp(Color(0xFF312C48), activeStart, 0.12f)
        }
        else -> when (contrast) {
            CardContrastLevel.SOFT -> lerp(Color(0xFFF2F4FA), computedMainLight, 0.05f)
            CardContrastLevel.BALANCED -> lerp(Color(0xFFEDF0F7), computedMainLight, 0.08f)
            CardContrastLevel.HIGH -> lerp(Color(0xFFE1E6F2), computedMainLight, 0.11f)
        }
    }

    val textPrimary = if (isDark) Color(0xFFF2EFFA) else Color(0xFF121624)
    val allSurfaces = listOf(baseBackground, surfaceLevel1, surfaceLevel2, surfaceLevel3)
    val textSecondary = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFFA9A2BE) else Color(0xFF525B70),
        backgrounds = allSurfaces,
        target = textPrimary,
        minRatio = 4.6f
    )
    val textTertiary = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFF938CAE) else Color(0xFF5C657A),
        backgrounds = allSurfaces,
        target = textPrimary,
        minRatio = 4.6f
    )

    val accentText = ensureMinimumContrast(
        candidate = rawPrimary,
        backgrounds = allSurfaces,
        target = textPrimary,
        minRatio = 4.6f
    )

    val onPrimarySolid = if (rawPrimary.luminance() > 0.36f) {
        Color(0xFF0A141A)
    } else {
        Color(0xFFFDFCFE)
    }

    val glowColor = if (isDark) {
        lerp(activeStart, activeEnd, 0.35f)
    } else {
        lerp(computedMainLight, activeStart, 0.45f)
    }

    val primaryContainer = if (isDark) {
        lerp(surfaceLevel2, activeStart, 0.24f)
    } else {
        lerp(Color.White, computedMainLight, 0.11f)
    }

    val onPrimaryContainer = if (isDark) {
        Color(0xFFF2EFFA)
    } else {
        ensureReadableAccent(computedMainLight, primaryContainer, isDark = false, minRatio = 4.8f)
    }

    val textStops = deriveGradientTextStops(
        startColor = activeStart,
        endColor = activeEnd,
        isDark = isDark,
        referenceSurface = surfaceLevel2
    )

    val topAmbientBg = lerp(baseBackground, glowColor, if (isOled) 0.12f else if (isDark) 0.20f else 0.11f)
    val segmentSlotFill = if (isDark) {
        lerp(surfaceLevel1, activeStart, 0.10f)
    } else {
        lerp(baseBackground, computedMainLight, 0.085f)
    }
    val segmentOutlineCandidate = if (isDark) {
        lerp(surfaceLevel3, activeStart, 0.30f)
    } else {
        lerp(surfaceLevel3, computedMainLight, 0.45f)
    }
    val segmentOutlineTarget = if (isDark) {
        lerp(activeStart, Color(0xFFEDEAF8), 0.55f)
    } else {
        lerp(computedMainLight, Color(0xFF121624), 0.35f)
    }
    val segmentSlotOutline = ensureMinimumContrast(
        candidate = segmentOutlineCandidate,
        backgrounds = listOf(baseBackground, topAmbientBg, surfaceLevel1),
        target = segmentOutlineTarget,
        minRatio = 3.15f
    )

    val baseOutline = if (isDark) {
        lerp(Color(0xFF3A3452), activeStart, 0.12f)
    } else {
        lerp(Color(0xFFDCE1EC), computedMainLight, 0.08f)
    }
    val outline = when (contrast) {
        CardContrastLevel.SOFT -> lerp(surfaceLevel2, baseOutline, if (isOled) 0.72f else 0.58f)
        CardContrastLevel.BALANCED -> if (isOled) lerp(baseOutline, Color(0xFF5D577A), 0.25f) else baseOutline
        CardContrastLevel.HIGH -> lerp(baseOutline, textPrimary, if (isDark) 0.28f else 0.22f)
    }
    val outlineSubtle = when (contrast) {
        CardContrastLevel.SOFT -> if (isDark) Color.White.copy(alpha = 0.05f) else computedMainLight.copy(alpha = 0.06f)
        CardContrastLevel.BALANCED -> if (isDark) Color.White.copy(alpha = if (isOled) 0.12f else 0.08f) else computedMainLight.copy(alpha = 0.10f)
        CardContrastLevel.HIGH -> if (isDark) Color.White.copy(alpha = 0.22f) else computedMainLight.copy(alpha = 0.20f)
    }

    val correctContainer = if (isDark) Color(0xFF0F2E24) else Color(0xFFE6F7F0)
    val correct = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
        backgrounds = allSurfaces + correctContainer,
        target = textPrimary,
        minRatio = 4.6f
    )
    val wrongContainer = if (isDark) Color(0xFF34181E) else Color(0xFFFDECEF)
    val wrong = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFFF87171) else Color(0xFFC81E32),
        backgrounds = allSurfaces + wrongContainer,
        target = textPrimary,
        minRatio = 4.6f
    )
    val warningContainer = if (isDark) Color(0xFF332712) else Color(0xFFFEF5E2)
    val warning = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFFFBBF24) else Color(0xFF9C4706),
        backgrounds = allSurfaces + warningContainer,
        target = textPrimary,
        minRatio = 4.6f
    )
    val xpGoldContainer = if (isDark) Color(0xFF342913) else Color(0xFFFFF3D6)
    val xpGold = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFFFFCA3A) else Color(0xFF8B5200),
        backgrounds = allSurfaces + xpGoldContainer,
        target = textPrimary,
        minRatio = 4.6f
    )
    val streakFlameContainer = if (isDark) Color(0xFF361D17) else Color(0xFFFFEDE5)
    val streakFlame = ensureMinimumContrast(
        candidate = if (isDark) Color(0xFFFF7A45) else Color(0xFFB53B0A),
        backgrounds = allSurfaces + streakFlameContainer,
        target = textPrimary,
        minRatio = 4.6f
    )

    return ForgeThemePalette(
        theme = theme,
        isDark = isDark,
        gradientStart = activeStart,
        gradientMid = activeMid,
        gradientEnd = activeEnd,
        gradientColors = rawStops,
        accessibleGradientColors = accessibleStops,
        textGradientColors = textStops,
        primarySolid = rawPrimary,
        onPrimarySolid = onPrimarySolid,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        accentText = accentText,
        glowColor = glowColor,
        onGradient = Color(0xFFFDFCFE),
        onGradientMuted = Color(0xFFE6EBF5),
        background = baseBackground,
        surface = surfaceLevel1,
        surfaceRaised = surfaceLevel2,
        surfaceTinted = surfaceLevel3,
        segmentSlotFill = segmentSlotFill,
        segmentSlotOutline = segmentSlotOutline,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
        outline = outline,
        outlineSubtle = outlineSubtle,
        innerHighlight = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f),
        ambientGlowTop = glowColor.copy(alpha = if (isOled) 0.11f else if (isDark) 0.20f else 0.11f),
        ambientGlowSecondary = activeEnd.copy(alpha = if (isOled) 0.08f else if (isDark) 0.14f else 0.07f),
        correct = correct,
        onCorrect = if (isDark) Color(0xFF052E1E) else Color(0xFFFFFFFF),
        correctContainer = correctContainer,
        wrong = wrong,
        onWrong = if (isDark) Color(0xFF310B0E) else Color(0xFFFFFFFF),
        wrongContainer = wrongContainer,
        warning = warning,
        onWarning = if (isDark) Color(0xFF2B1A03) else Color(0xFFFFFFFF),
        warningContainer = warningContainer,
        xpGold = xpGold,
        xpGoldContainer = xpGoldContainer,
        streakFlame = streakFlame,
        streakFlameContainer = streakFlameContainer
    )
}

@Immutable
data class ForgeThemePalette(
    val theme: AppGradientTheme,
    val isDark: Boolean,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val gradientColors: List<Color>,
    val accessibleGradientColors: List<Color>,
    val textGradientColors: List<Color>,
    val primarySolid: Color,
    val onPrimarySolid: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val accentText: Color,
    val glowColor: Color,
    val onGradient: Color,
    val onGradientMuted: Color,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceTinted: Color,
    val segmentSlotFill: Color,
    val segmentSlotOutline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val outline: Color,
    val outlineSubtle: Color,
    val innerHighlight: Color,
    val ambientGlowTop: Color,
    val ambientGlowSecondary: Color,
    val correct: Color,
    val onCorrect: Color,
    val correctContainer: Color,
    val wrong: Color,
    val onWrong: Color,
    val wrongContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val xpGold: Color,
    val xpGoldContainer: Color,
    val streakFlame: Color,
    val streakFlameContainer: Color
) {
    val primaryBrush: Brush
        get() = Brush.horizontalGradient(gradientColors)

    val verticalBrush: Brush
        get() = Brush.verticalGradient(gradientColors)

    val linearBrush: Brush
        get() = Brush.linearGradient(gradientColors)

    val accessibleHorizontalBrush: Brush
        get() = Brush.horizontalGradient(accessibleGradientColors)

    val accessibleLinearBrush: Brush
        get() = Brush.linearGradient(accessibleGradientColors)

    val textGradientBrush: Brush
        get() = Brush.horizontalGradient(textGradientColors)

    val hairlineBorderBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                gradientStart.copy(alpha = if (isDark) 0.42f else 0.28f),
                outline,
                gradientEnd.copy(alpha = if (isDark) 0.36f else 0.24f)
            )
        )
}

/**
 * WCAG 2.1 contrast ratio helper.
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Darkens bright gradient stops just enough toward [anchorDark] so white text maintains WCAG AA contrast.
 */
private fun ensureContrastOnWhite(color: Color, anchorDark: Color, minRatio: Float): Color {
    val white = Color(0xFFFDFCFE)
    if (contrastRatio(white, color) >= minRatio) return color
    var candidate = color
    for (step in 1..20) {
        val fraction = step / 20f
        candidate = lerp(color, anchorDark, fraction)
        if (contrastRatio(white, candidate) >= minRatio) return candidate
    }
    return anchorDark
}

/**
 * Adjusts an accent color against [background] so small text and icons maintain WCAG AA contrast.
 */
private fun ensureReadableAccent(
    candidate: Color,
    background: Color,
    isDark: Boolean,
    minRatio: Float
): Color {
    if (contrastRatio(candidate, background) >= minRatio) return candidate
    val target = if (isDark) Color(0xFFF3F0FA) else Color(0xFF101422)
    var adjusted = candidate
    for (step in 1..20) {
        adjusted = lerp(candidate, target, step / 20f)
        if (contrastRatio(adjusted, background) >= minRatio) return adjusted
    }
    return target
}

/**
 * Nudges [candidate] toward [target] along the theme palette until it clears [minRatio]
 * against all provided reference [backgrounds] (e.g., base background, surface, top glow).
 */
private fun ensureMinimumContrast(
    candidate: Color,
    backgrounds: List<Color>,
    target: Color,
    minRatio: Float
): Color {
    if (backgrounds.all { contrastRatio(candidate, it) >= minRatio }) return candidate
    for (step in 1..30) {
        val adjusted = lerp(candidate, target, step / 30f)
        if (backgrounds.all { contrastRatio(adjusted, it) >= minRatio }) return adjusted
    }
    val highContrastFallback = if (backgrounds.first().luminance() < 0.5f) {
        Color(0xFFEDEAF8)
    } else {
        Color(0xFF121624)
    }
    for (step in 1..20) {
        val adjusted = lerp(target, highContrastFallback, step / 20f)
        if (backgrounds.all { contrastRatio(adjusted, it) >= minRatio }) return adjusted
    }
    return highContrastFallback
}

/**
 * Lightens a gradient stop along its own HSL hue so gradient text stays vibrant and meets WCAG AA
 * readability across dark mode surfaces (including deep ends such as Sunset #23074D or Wave #05386B).
 */
private fun ensureDarkTextContrast(
    color: Color,
    referenceBackground: Color,
    minRatio: Float = 4.8f
): Color {
    if (contrastRatio(color, referenceBackground) >= minRatio) return color
    val (h, s, l) = rgbToHsl(color)
    for (step in 1..40) {
        val candidateL = l + (0.94f - l) * (step / 40f)
        val candidate = hslToColor(h = h, s = s, l = candidateL, alpha = color.alpha)
        if (contrastRatio(candidate, referenceBackground) >= minRatio) {
            return candidate
        }
    }
    return hslToColor(h = h, s = s * 0.5f, l = 0.90f, alpha = color.alpha)
}

fun rgbToHsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    if (max == min) return Triple(0f, 0f, l)
    val d = max - min
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> (g - b) / d + (if (g < b) 6f else 0f)
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } / 6f
    return Triple(h, s, l)
}

fun hslToColor(h: Float, s: Float, l: Float, alpha: Float = 1f): Color {
    if (s == 0f) return Color(l, l, l, alpha)
    fun hue2rgb(p: Float, q: Float, tIn: Float): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 0.5f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }
    val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
    val p = 2f * l - q
    val r = hue2rgb(p, q, h + 1f / 3f).coerceIn(0f, 1f)
    val g = hue2rgb(p, q, h).coerceIn(0f, 1f)
    val b = hue2rgb(p, q, h - 1f / 3f).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

/**
 * Contrast-safe palette derived from any user-chosen deck or folder color (including pale yellows
 * like #FFFF88 or very dark navy/charcoal tones). Guarantees >= 4.5:1 WCAG AA contrast for text
 * and icons on both soft tinted containers and card surfaces.
 */
@Immutable
data class UserColorPalette(
    val baseColor: Color,
    val capsuleColor: Color,
    val containerColor: Color,
    val borderColor: Color,
    val contentColor: Color,
    val onSolidColor: Color,
    val onBaseColor: Color,
    val glowColor: Color
)

fun deriveUserColorPalette(
    baseColor: Color,
    isDark: Boolean,
    surfaceReference: Color = if (isDark) DarkSurface else LightSurface
): UserColorPalette {
    val containerColor = lerp(
        surfaceReference,
        baseColor,
        if (isDark) 0.22f else 0.14f
    )

    val (h, s, l) = rgbToHsl(baseColor)
    val capsuleColor = if (!isDark && contrastRatio(baseColor, surfaceReference) < 1.85f) {
        hslToColor(h = h, s = s.coerceAtLeast(0.55f), l = l.coerceAtMost(0.46f))
    } else if (isDark && contrastRatio(baseColor, surfaceReference) < 1.85f) {
        hslToColor(h = h, s = s.coerceAtLeast(0.45f), l = l.coerceAtLeast(0.62f))
    } else {
        baseColor
    }

    val minTargetRatio = 4.6f
    var contentCandidate = baseColor
    if (
        contrastRatio(contentCandidate, containerColor) < minTargetRatio ||
        contrastRatio(contentCandidate, surfaceReference) < minTargetRatio
    ) {
        val targetL = if (isDark) 0.92f else 0.14f
        val effectiveSat = if (s < 0.12f) s else s.coerceIn(0.35f, 0.88f)
        for (step in 1..40) {
            val candidateL = l + (targetL - l) * (step / 40f)
            val candidate = hslToColor(h = h, s = effectiveSat, l = candidateL)
            if (
                contrastRatio(candidate, containerColor) >= minTargetRatio &&
                contrastRatio(candidate, surfaceReference) >= minTargetRatio
            ) {
                contentCandidate = candidate
                break
            }
        }
        if (
            contrastRatio(contentCandidate, containerColor) < minTargetRatio ||
            contrastRatio(contentCandidate, surfaceReference) < minTargetRatio
        ) {
            val fallbackAnchor = if (isDark) Color(0xFFF4F1FC) else Color(0xFF141826)
            for (step in 1..25) {
                val candidate = lerp(baseColor, fallbackAnchor, step / 25f)
                if (
                    contrastRatio(candidate, containerColor) >= minTargetRatio &&
                    contrastRatio(candidate, surfaceReference) >= minTargetRatio
                ) {
                    contentCandidate = candidate
                    break
                }
            }
            if (
                contrastRatio(contentCandidate, containerColor) < minTargetRatio ||
                contrastRatio(contentCandidate, surfaceReference) < minTargetRatio
            ) {
                contentCandidate = fallbackAnchor
            }
        }
    }

    val borderColor = lerp(containerColor, contentCandidate, if (isDark) 0.36f else 0.28f)
    val onSolidColor = if (contrastRatio(Color.White, capsuleColor) >= 4.5f) {
        Color.White
    } else {
        Color(0xFF101420)
    }
    val onBaseColor = if (contrastRatio(Color.White, baseColor) >= 4.5f) {
        Color.White
    } else {
        Color(0xFF101420)
    }
    val glowColor = capsuleColor.copy(alpha = if (isDark) 0.28f else 0.18f)

    return UserColorPalette(
        baseColor = baseColor,
        capsuleColor = capsuleColor,
        containerColor = containerColor,
        borderColor = borderColor,
        contentColor = contentCandidate,
        onSolidColor = onSolidColor,
        onBaseColor = onBaseColor,
        glowColor = glowColor
    )
}
