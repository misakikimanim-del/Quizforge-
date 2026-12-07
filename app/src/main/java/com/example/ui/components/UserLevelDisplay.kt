package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntonioFontFamily
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppGradient
import com.example.ui.theme.LocalForgeCustomization
import com.example.ui.theme.deriveForgePalette

/**
 * UserLevelDisplay renders the user's level with:
 * - "LEVEL" in the Antonio font, all caps and bold
 * - The level number in the Antonio font with heavy font weight and dynamic app gradient
 * Safely fits 2-digit and 3+ digit levels without wrapping or clipping.
 */
@Composable
fun UserLevelDisplay(
    level: Int,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    isDarkMode: Boolean = ForgeTheme.palette.isDark
) {
    val palette = ForgeTheme.palette
    val activeTheme = LocalAppGradient.current
    val customization = LocalForgeCustomization.current
    val currentGradient = if (isDarkMode == palette.isDark) {
        palette.textGradientBrush
    } else {
        Brush.horizontalGradient(
            deriveForgePalette(
                theme = activeTheme,
                isDark = isDarkMode,
                customization = customization
            ).textGradientColors
        )
    }
    val adjustedFontSize = when {
        level >= 1000 -> (fontSize.value * 0.84f).sp
        level >= 100 -> (fontSize.value * 0.90f).sp
        else -> fontSize
    }
    val safeLineHeight = (adjustedFontSize.value * 1.22f).sp
    val fontPaddingStyle = PlatformTextStyle(includeFontPadding = true)
    val lineHeightBehavior = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "LEVEL",
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            style = TextStyle(
                fontFamily = AntonioFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = adjustedFontSize,
                lineHeight = safeLineHeight,
                platformStyle = fontPaddingStyle,
                lineHeightStyle = lineHeightBehavior,
                color = palette.textPrimary
            )
        )
        Spacer(modifier = Modifier.width(if (level >= 100) 4.dp else 6.dp))
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$level",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                style = TextStyle(
                    fontFamily = AntonioFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = adjustedFontSize,
                    lineHeight = safeLineHeight,
                    platformStyle = fontPaddingStyle,
                    lineHeightStyle = lineHeightBehavior,
                    brush = currentGradient,
                    drawStyle = Stroke(
                        width = (adjustedFontSize.value * 0.09f).coerceAtLeast(1.8f),
                        join = StrokeJoin.Round
                    )
                )
            )
            Text(
                text = "$level",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                style = TextStyle(
                    fontFamily = AntonioFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = adjustedFontSize,
                    lineHeight = safeLineHeight,
                    platformStyle = fontPaddingStyle,
                    lineHeightStyle = lineHeightBehavior,
                    brush = currentGradient,
                    drawStyle = Fill
                )
            )
        }
    }
}
