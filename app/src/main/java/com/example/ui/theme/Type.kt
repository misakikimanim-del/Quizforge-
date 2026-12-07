package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Signature brand display fonts (preserved for QUIZFORGE wordmark, LEVEL, and celebration banners)
val DelaGothicOne = FontFamily(
    Font(R.font.dela_gothic_one, FontWeight.Normal)
)

val AntonFontFamily = FontFamily(
    Font(R.font.anton, FontWeight.Normal)
)

val UnboundedFontFamily = FontFamily(
    Font(R.font.unbounded, FontWeight.Normal)
)

val SyneFontFamily = FontFamily(
    Font(R.font.syne, FontWeight.Normal)
)

val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal)
)

val RighteousFontFamily = FontFamily(
    Font(R.font.righteous, FontWeight.Normal)
)

val AbrilFatfaceFontFamily = FontFamily(
    Font(R.font.abril_fatface, FontWeight.Normal)
)

val BebasNeueFontFamily = FontFamily(
    Font(R.font.bebas_neue, FontWeight.Normal)
)

enum class LogoFontPreset(
    val id: String,
    val label: String,
    val styleTag: String,
    val fontFamily: FontFamily,
    val letterSpacingEm: Float,
    val maxSp: Float
) {
    CLASSIC(
        id = "dela_gothic",
        label = "Forge Classic",
        styleTag = "Heavy Poster",
        fontFamily = DelaGothicOne,
        letterSpacingEm = 0.05f,
        maxSp = 28f
    ),
    UNBOUNDED(
        id = "unbounded",
        label = "Unbounded",
        styleTag = "Futuristic Wide",
        fontFamily = UnboundedFontFamily,
        letterSpacingEm = 0.03f,
        maxSp = 25f
    ),
    SYNE(
        id = "syne",
        label = "Syne Atelier",
        styleTag = "Avant-Garde",
        fontFamily = SyneFontFamily,
        letterSpacingEm = 0.04f,
        maxSp = 27f
    ),
    CINZEL(
        id = "cinzel",
        label = "Cinzel Crest",
        styleTag = "Engraved Serif",
        fontFamily = CinzelFontFamily,
        letterSpacingEm = 0.08f,
        maxSp = 27f
    ),
    RIGHTEOUS(
        id = "righteous",
        label = "Righteous",
        styleTag = "Retro Deco",
        fontFamily = RighteousFontFamily,
        letterSpacingEm = 0.06f,
        maxSp = 28f
    ),
    ABRIL(
        id = "abril",
        label = "Abril Fatface",
        styleTag = "Editorial Serif",
        fontFamily = AbrilFatfaceFontFamily,
        letterSpacingEm = 0.04f,
        maxSp = 28f
    ),
    BEBAS(
        id = "bebas",
        label = "Bebas Poster",
        styleTag = "Tall Condensed",
        fontFamily = BebasNeueFontFamily,
        letterSpacingEm = 0.10f,
        maxSp = 32f
    ),
    ANTON(
        id = "anton",
        label = "Anton Block",
        styleTag = "Bold Headline",
        fontFamily = AntonFontFamily,
        letterSpacingEm = 0.07f,
        maxSp = 30f
    );

    companion object {
        fun fromId(id: String?): LogoFontPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC
    }
}

val RobotoFontFamily = FontFamily(
    Font(R.font.roboto, FontWeight.Normal),
    Font(R.font.roboto_italic, FontWeight.Normal, FontStyle.Italic)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val AntonioFontFamily = FontFamily(
    Font(
        R.font.antonio,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        R.font.antonio,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        R.font.antonio,
        FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        R.font.antonio,
        FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        R.font.antonio,
        FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        R.font.antonio,
        FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        R.font.antonio,
        FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        R.font.antonio,
        FontWeight.Medium,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        R.font.antonio,
        FontWeight.SemiBold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        R.font.antonio,
        FontWeight.Bold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.1).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp
    )
)

/**
 * Extended QuizForge text tokens including caption & tabular numeric styles.
 */
@Immutable
data class ForgeExtendedTypography(
    val caption: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp
    ),
    val numericLarge: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    val numericMedium: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    ),
    val numericSmall: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

val ForgeTypography = ForgeExtendedTypography()

enum class StudyTextScale(
    val id: String,
    val label: String,
    val multiplier: Float
) {
    COMPACT("compact", "Compact", 0.90f),
    COMFORTABLE("comfortable", "Comfortable", 1.0f),
    LARGE("large", "Large", 1.16f);

    companion object {
        fun fromId(id: String?): StudyTextScale =
            entries.firstOrNull { it.id == id } ?: COMFORTABLE
    }
}

