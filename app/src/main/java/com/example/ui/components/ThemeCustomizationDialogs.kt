package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeThemeCustomization
import com.example.ui.theme.colorToHex
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.deriveForgePalette
import com.example.ui.theme.hslToColor
import com.example.ui.theme.parseColorHex
import com.example.ui.theme.rgbToHsl
import kotlin.math.roundToInt

private val QUICK_COLOR_SWATCHES = listOf(
    "#E91E63", "#8B3DFF", "#00B4D8", "#3A0CA3",
    "#D7263D", "#F46036", "#40916C", "#1B4332",
    "#0EA5E9", "#1D4ED8", "#C96480", "#F59E0B"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemePickerDialog(
    initialPrimaryHex: String,
    initialSecondaryHex: String,
    baseTheme: AppGradientTheme,
    isDarkMode: Boolean,
    oledBlackMode: Boolean,
    cardContrastLevel: CardContrastLevel,
    onDismiss: () -> Unit,
    onApply: (primaryHex: String, secondaryHex: String) -> Unit,
    onResetToPreset: () -> Unit
) {
    val palette = ForgeTheme.palette

    var editingStop by remember { mutableIntStateOf(0) } // 0 = Primary Start, 1 = Secondary End
    var primaryHex by remember(initialPrimaryHex) { mutableStateOf(initialPrimaryHex) }
    var secondaryHex by remember(initialSecondaryHex) { mutableStateOf(initialSecondaryHex) }

    val activeHex = if (editingStop == 0) primaryHex else secondaryHex
    val activeColor = remember(activeHex) {
        parseColorHex(activeHex, if (editingStop == 0) baseTheme.startColor else baseTheme.endColor)
    }
    val initialHsl = remember(editingStop, primaryHex, secondaryHex) { rgbToHsl(activeColor) }

    var hue by remember(editingStop, activeHex) { mutableFloatStateOf(initialHsl.first * 360f) }
    var sat by remember(editingStop, activeHex) { mutableFloatStateOf(initialHsl.second) }
    var light by remember(editingStop, activeHex) { mutableFloatStateOf(initialHsl.third) }

    val updateActiveFromHsl = { newH: Float, newS: Float, newL: Float ->
        val updatedHex = colorToHex(hslToColor(newH / 360f, newS, newL))
        if (editingStop == 0) primaryHex = updatedHex else secondaryHex = updatedHex
    }

    val previewCustomization = remember(oledBlackMode, cardContrastLevel, primaryHex, secondaryHex) {
        ForgeThemeCustomization(
            oledBlackMode = oledBlackMode,
            cardContrastLevel = cardContrastLevel,
            useCustomTheme = true,
            customStartHex = primaryHex,
            customEndHex = secondaryHex
        )
    }
    val previewPalette = remember(baseTheme, isDarkMode, previewCustomization) {
        deriveForgePalette(baseTheme, isDarkMode, previewCustomization)
    }
    val previewContrast = remember(previewPalette) {
        contrastRatio(previewPalette.accentText, previewPalette.surfaceRaised)
    }

    ForgeFloatingDialogFrame(
        title = "Custom Theme Studio",
        subtitle = "Craft a two-stop gradient with guaranteed readability",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.ColorLens,
        confirmButton = {
            ForgeGradientButton(
                text = "Apply Theme",
                onClick = { onApply(primaryHex, secondaryHex) },
                testTag = "custom_theme_apply_button"
            )
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ForgeQuietTextButton(
                    text = "Preset",
                    onClick = onResetToPreset,
                    testTag = "custom_theme_reset_button"
                )
                ForgeQuietTextButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    testTag = "custom_theme_cancel_button"
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = previewPalette.background,
                border = BorderStroke(1.2.dp, previewPalette.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_theme_live_preview")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        previewPalette.gradientStart,
                                        lerp(previewPalette.gradientStart, previewPalette.gradientEnd, 0.5f),
                                        previewPalette.gradientEnd
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Custom Theme Preview",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = previewPalette.surfaceRaised,
                            border = BorderStroke(1.dp, previewPalette.outline)
                        ) {
                            Text(
                                text = "Card Accent • ${"%.1f".format(previewContrast)}:1",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = previewPalette.accentText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(previewPalette.accessibleHorizontalBrush)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Study",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = previewPalette.onGradient
                            )
                        }
                    }
                }
            }

            // Stop Selector Tabs (Primary Start vs Secondary End)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Primary ($primaryHex)", 1 to "Secondary ($secondaryHex)").forEach { (idx, label) ->
                    val swatch = parseColorHex(if (idx == 0) primaryHex else secondaryHex, palette.primarySolid)
                    val selected = editingStop == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.primaryContainer else palette.surfaceTinted,
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) palette.primarySolid else palette.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { editingStop = idx }
                            .testTag("custom_theme_stop_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.onPrimaryContainer else palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Hex Input
            ForgeFilledTextField(
                value = activeHex,
                onValueChange = { input ->
                    val cleaned = input.uppercase().take(7)
                    if (editingStop == 0) primaryHex = cleaned else secondaryHex = cleaned
                },
                label = if (editingStop == 0) "Primary Hex (#RRGGBB)" else "Secondary Hex (#RRGGBB)",
                placeholder = "#E91E63",
                singleLine = true,
                showClearButton = false,
                inputTestTag = "custom_theme_hex_input"
            )

            // HSL Sliders
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Hue (${hue.roundToInt()}°)",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                ForgeSlider(
                    value = hue / 360f,
                    onValueChange = { frac ->
                        hue = (frac * 360f).coerceIn(0f, 360f)
                        updateActiveFromHsl(hue, sat, light)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("custom_theme_hue_slider")
                )

                Text(
                    text = "Saturation (${(sat * 100f).roundToInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                ForgeSlider(
                    value = sat,
                    onValueChange = { s ->
                        sat = s.coerceIn(0f, 1f)
                        updateActiveFromHsl(hue, sat, light)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("custom_theme_sat_slider")
                )

                Text(
                    text = "Lightness (${(light * 100f).roundToInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                ForgeSlider(
                    value = light,
                    onValueChange = { l ->
                        light = l.coerceIn(0.08f, 0.92f)
                        updateActiveFromHsl(hue, sat, light)
                    },
                    valueRange = 0.08f..0.92f,
                    modifier = Modifier.testTag("custom_theme_light_slider")
                )
            }

            // Quick Swatch Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_COLOR_SWATCHES.forEach { hex ->
                    val swatchColor = parseColorHex(hex, palette.primarySolid)
                    val isCurrent = activeHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isCurrent) 2.4.dp else 1.dp,
                                color = if (isCurrent) palette.textPrimary else Color.White.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable {
                                if (editingStop == 0) primaryHex = hex else secondaryHex = hex
                            }
                    )
                }
            }
        }
    }
}
