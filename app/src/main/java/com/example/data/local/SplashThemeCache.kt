package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.ForgeThemeCustomization
import com.example.ui.theme.ForgeThemePalette
import com.example.ui.theme.deriveForgePalette

data class CachedSplashTheme(
    val hasSavedTheme: Boolean,
    val gradientTheme: AppGradientTheme,
    val isDarkMode: Boolean,
    val oledBlackMode: Boolean,
    val cardContrastLevel: CardContrastLevel,
    val useCustomTheme: Boolean,
    val customPrimaryHex: String,
    val customSecondaryHex: String,
    val startColorArgb: Int,
    val midColorArgb: Int,
    val endColorArgb: Int,
    val accentColorArgb: Int
) {
    fun toPalette(): ForgeThemePalette = deriveForgePalette(
        theme = gradientTheme,
        isDark = isDarkMode,
        customization = ForgeThemeCustomization(
            oledBlackMode = oledBlackMode,
            cardContrastLevel = cardContrastLevel,
            useCustomTheme = useCustomTheme,
            customStartHex = customPrimaryHex,
            customEndHex = customSecondaryHex
        )
    )
}

/**
 * Lightweight key-value cache (separate from Room) holding the active theme's resolved
 * gradient & accent colors so the cold-launch splash renders the right theme immediately
 * before the card/station database loads.
 */
object SplashThemeCache {
    private const val PREFS_NAME = "quizforge_splash_theme_cache"
    private const val KEY_HAS_SAVED = "has_saved_theme"
    private const val KEY_THEME_ID = "theme_id"
    private const val KEY_IS_DARK = "is_dark"
    private const val KEY_OLED_BLACK = "oled_black"
    private const val KEY_CONTRAST_ID = "contrast_id"
    private const val KEY_USE_CUSTOM = "use_custom"
    private const val KEY_CUSTOM_START_HEX = "custom_start_hex"
    private const val KEY_CUSTOM_END_HEX = "custom_end_hex"
    private const val KEY_START_ARGB = "start_argb"
    private const val KEY_MID_ARGB = "mid_argb"
    private const val KEY_END_ARGB = "end_argb"
    private const val KEY_ACCENT_ARGB = "accent_argb"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(context: Context): CachedSplashTheme {
        val p = prefs(context)
        val hasSaved = p.getBoolean(KEY_HAS_SAVED, false)
        val theme = AppGradientTheme.fromId(p.getString(KEY_THEME_ID, AppGradientTheme.ORIGINAL.id))
        val isDark = p.getBoolean(KEY_IS_DARK, false)
        val oledBlack = p.getBoolean(KEY_OLED_BLACK, false)
        val contrast = CardContrastLevel.fromId(p.getString(KEY_CONTRAST_ID, CardContrastLevel.BALANCED.id))
        val useCustom = p.getBoolean(KEY_USE_CUSTOM, false)
        val customPrimary = p.getString(KEY_CUSTOM_START_HEX, AppSettings.DEFAULT_CUSTOM_PRIMARY_HEX)
            ?: AppSettings.DEFAULT_CUSTOM_PRIMARY_HEX
        val customSecondary = p.getString(KEY_CUSTOM_END_HEX, AppSettings.DEFAULT_CUSTOM_SECONDARY_HEX)
            ?: AppSettings.DEFAULT_CUSTOM_SECONDARY_HEX

        if (!hasSaved) {
            val defaultPalette = AppGradientTheme.ORIGINAL.derivePalette(isDark = false)
            return CachedSplashTheme(
                hasSavedTheme = false,
                gradientTheme = AppGradientTheme.ORIGINAL,
                isDarkMode = false,
                oledBlackMode = false,
                cardContrastLevel = CardContrastLevel.BALANCED,
                useCustomTheme = false,
                customPrimaryHex = AppSettings.DEFAULT_CUSTOM_PRIMARY_HEX,
                customSecondaryHex = AppSettings.DEFAULT_CUSTOM_SECONDARY_HEX,
                startColorArgb = defaultPalette.gradientStart.toArgb(),
                midColorArgb = defaultPalette.gradientMid.toArgb(),
                endColorArgb = defaultPalette.gradientEnd.toArgb(),
                accentColorArgb = defaultPalette.primarySolid.toArgb()
            )
        }

        val resolved = deriveForgePalette(
            theme = theme,
            isDark = isDark,
            customization = ForgeThemeCustomization(
                oledBlackMode = oledBlack,
                cardContrastLevel = contrast,
                useCustomTheme = useCustom,
                customStartHex = customPrimary,
                customEndHex = customSecondary
            )
        )

        return CachedSplashTheme(
            hasSavedTheme = true,
            gradientTheme = theme,
            isDarkMode = isDark,
            oledBlackMode = oledBlack,
            cardContrastLevel = contrast,
            useCustomTheme = useCustom,
            customPrimaryHex = customPrimary,
            customSecondaryHex = customSecondary,
            startColorArgb = p.getInt(KEY_START_ARGB, resolved.gradientStart.toArgb()),
            midColorArgb = p.getInt(KEY_MID_ARGB, resolved.gradientMid.toArgb()),
            endColorArgb = p.getInt(KEY_END_ARGB, resolved.gradientEnd.toArgb()),
            accentColorArgb = p.getInt(KEY_ACCENT_ARGB, resolved.primarySolid.toArgb())
        )
    }

    fun write(
        context: Context,
        gradientTheme: AppGradientTheme,
        isDarkMode: Boolean,
        oledBlackMode: Boolean,
        cardContrastLevel: CardContrastLevel,
        useCustomTheme: Boolean,
        customPrimaryHex: String,
        customSecondaryHex: String
    ) {
        val palette = deriveForgePalette(
            theme = gradientTheme,
            isDark = isDarkMode,
            customization = ForgeThemeCustomization(
                oledBlackMode = oledBlackMode,
                cardContrastLevel = cardContrastLevel,
                useCustomTheme = useCustomTheme,
                customStartHex = customPrimaryHex,
                customEndHex = customSecondaryHex
            )
        )
        prefs(context).edit()
            .putBoolean(KEY_HAS_SAVED, true)
            .putString(KEY_THEME_ID, gradientTheme.id)
            .putBoolean(KEY_IS_DARK, isDarkMode)
            .putBoolean(KEY_OLED_BLACK, oledBlackMode)
            .putString(KEY_CONTRAST_ID, cardContrastLevel.id)
            .putBoolean(KEY_USE_CUSTOM, useCustomTheme)
            .putString(KEY_CUSTOM_START_HEX, customPrimaryHex)
            .putString(KEY_CUSTOM_END_HEX, customSecondaryHex)
            .putInt(KEY_START_ARGB, palette.gradientStart.toArgb())
            .putInt(KEY_MID_ARGB, palette.gradientMid.toArgb())
            .putInt(KEY_END_ARGB, palette.gradientEnd.toArgb())
            .putInt(KEY_ACCENT_ARGB, palette.primarySolid.toArgb())
            .apply()
    }

    fun clearForTest(context: Context) {
        prefs(context).edit().clear().commit()
    }
}
