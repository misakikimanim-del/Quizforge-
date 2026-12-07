package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgePurple
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppGradient
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.deriveUserColorPalette
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics

@Composable
fun ForgeGradientFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    icon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add",
            tint = ForgeTheme.palette.onGradient,
            modifier = Modifier.size(28.dp)
        )
    },
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val effectiveBrush = brush ?: palette.accessibleLinearBrush

    Box(
        modifier = modifier
            .size(56.dp)
            .forgeElevation(ForgeElevationLevel.LEVEL_3, CircleShape, palette)
            .forgePressFeedback(
                pressedScale = 0.92f,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .clip(CircleShape)
            .background(effectiveBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                ),
                shape = CircleShape
            )
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

@Composable
fun ForgeDarkFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    },
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current

    Box(
        modifier = modifier
            .size(58.dp)
            .forgeElevation(ForgeElevationLevel.LEVEL_3, CircleShape, palette)
            .forgePressFeedback(
                pressedScale = 0.92f,
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .clip(CircleShape)
            .background(palette.accessibleLinearBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                ),
                shape = CircleShape
            )
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

/**
 * Color Wheel and Saturation Slider Picker
 * Allows students to pick any custom color using a full 360-degree color wheel and saturation slider.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorWheelAndSaturationPicker(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Pick Color",
    showTitle: Boolean = true,
    showPresetRow: Boolean = true,
    showHexRow: Boolean = true
) {
    val context = LocalContext.current
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    var isDraggingWheel by remember { mutableStateOf(false) }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDraggingWheel && !reducedMotion) 1.32f else 1f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "ColorWheelThumbScale"
    )

    var hue by remember(selectedColorHex) {
        val hsv = FloatArray(3)
        try {
            val colorInt = android.graphics.Color.parseColor(selectedColorHex)
            android.graphics.Color.colorToHSV(colorInt, hsv)
            mutableFloatStateOf(hsv[0])
        } catch (e: Exception) {
            mutableFloatStateOf(340f)
        }
    }
    var saturation by remember(selectedColorHex) {
        val hsv = FloatArray(3)
        try {
            val colorInt = android.graphics.Color.parseColor(selectedColorHex)
            android.graphics.Color.colorToHSV(colorInt, hsv)
            mutableFloatStateOf(hsv[1])
        } catch (e: Exception) {
            mutableFloatStateOf(0.85f)
        }
    }
    var value by remember(selectedColorHex) {
        val hsv = FloatArray(3)
        try {
            val colorInt = android.graphics.Color.parseColor(selectedColorHex)
            android.graphics.Color.colorToHSV(colorInt, hsv)
            mutableFloatStateOf(if (hsv[2] < 0.2f) 0.95f else hsv[2])
        } catch (e: Exception) {
            mutableFloatStateOf(0.95f)
        }
    }

    fun updateColor(newHue: Float, newSat: Float, newVal: Float) {
        hue = newHue
        saturation = newSat
        value = newVal
        val colorInt = android.graphics.Color.HSVToColor(floatArrayOf(newHue, newSat, newVal))
        val hex = String.format("#%06X", (0xFFFFFF and colorInt))
        onColorSelected(hex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showTitle) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(152.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val dx = offset.x - centerX
                            val dy = offset.y - centerY
                            var angle = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat()
                            if (angle < 0) angle += 360f
                            updateColor(angle, saturation, value)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isDraggingWheel = true },
                            onDragEnd = { isDraggingWheel = false },
                            onDragCancel = { isDraggingWheel = false },
                            onDrag = { change, _ ->
                                change.consume()
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val dx = change.position.x - centerX
                                val dy = change.position.y - centerY
                                var angle = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat()
                                if (angle < 0) angle += 360f
                                updateColor(angle, saturation, value)
                            }
                        )
                    }
            ) {
                val strokeWidth = 24.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f

                val sweepGradient = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFFF0000),
                        Color(0xFFFFFF00),
                        Color(0xFF00FF00),
                        Color(0xFF00FFFF),
                        Color(0xFF0000FF),
                        Color(0xFFFF00FF),
                        Color(0xFFFF0000)
                    )
                )

                drawCircle(
                    brush = sweepGradient,
                    radius = radius,
                    style = Stroke(width = strokeWidth)
                )

                val angleRad = Math.toRadians(hue.toDouble())
                val thumbX = center.x + radius * kotlin.math.cos(angleRad).toFloat()
                val thumbY = center.y + radius * kotlin.math.sin(angleRad).toFloat()
                val thumbCenter = Offset(thumbX, thumbY)

                val pureHueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                val outerRadius = 11.5.dp.toPx() * thumbScale
                val innerRadius = 8.dp.toPx() * thumbScale

                if (isDraggingWheel) {
                    drawCircle(
                        color = pureHueColor.copy(alpha = 0.25f),
                        radius = outerRadius + 5.dp.toPx(),
                        center = thumbCenter
                    )
                }

                drawCircle(
                    color = Color.White,
                    radius = outerRadius,
                    center = thumbCenter
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.32f),
                    radius = outerRadius,
                    center = thumbCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = pureHueColor,
                    radius = innerRadius,
                    center = thumbCenter
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Saturation",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(saturation * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        val desaturatedColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.05f, value)))
        val saturatedColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1.0f, value)))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.horizontalGradient(listOf(desaturatedColor, saturatedColor))
                    )
            )

            Slider(
                value = saturation,
                onValueChange = { newSat ->
                    updateColor(hue, newSat, value)
                },
                valueRange = 0.05f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = parseHexColor(selectedColorHex),
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showPresetRow) {
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PRESET_DECK_COLORS.take(6).forEach { hex ->
                    val swatchColor = parseHexColor(hex)
                    val swatchPalette = deriveUserColorPalette(swatchColor, palette.isDark, palette.surfaceRaised)
                    val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                val hsv = FloatArray(3)
                                val cInt = android.graphics.Color.parseColor(hex)
                                android.graphics.Color.colorToHSV(cInt, hsv)
                                updateColor(hsv[0], hsv[1], if (hsv[2] < 0.2f) 0.95f else hsv[2])
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) palette.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = swatchPalette.onBaseColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showHexRow) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val label = if (title.contains("Deck", ignoreCase = true)) "Deck Color" else if (title.contains("Folder", ignoreCase = true)) "Folder Color" else "Color Code"
                        clipboard.setPrimaryClip(ClipData.newPlainText(label, selectedColorHex))
                        Toast.makeText(context, "Copied $selectedColorHex", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(selectedColorHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedColorHex.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy Hex",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

val PRESET_DECK_COLORS = listOf(
    "#8B3DFF",
    "#E91E63",
    "#9C27B0",
    "#3F51B5",
    "#00BCD4",
    "#00C853",
    "#FF9800",
    "#FF5722"
)

val CURATED_DECK_COLORS = listOf(
    "#8B3DFF",
    "#E91E63",
    "#F43F5E",
    "#9C27B0",
    "#3F51B5",
    "#0EA5E9",
    "#00BCD4",
    "#14B8A6",
    "#00C853",
    "#EAB308",
    "#FF9800",
    "#FF5722"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerRow(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    showHexCode: Boolean = false
) {
    val context = LocalContext.current
    val palette = ForgeTheme.palette
    Column(modifier = modifier) {
        Text(
            text = "Deck & Folder Color",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PRESET_DECK_COLORS.forEach { hex ->
                val color = parseHexColor(hex)
                val swatchPalette = deriveUserColorPalette(color, palette.isDark, palette.surfaceRaised)
                val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onColorSelected(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) palette.textPrimary else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = swatchPalette.onBaseColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showHexCode) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(selectedColorHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedColorHex.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Color Code", selectedColorHex)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied $selectedColorHex to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Hex Code",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

fun parseHexColor(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        val full = if (clean.length == 6) "FF$clean" else clean
        Color(full.toLong(16))
    } catch (e: Exception) {
        ForgePurple
    }
}

@Composable
fun ForgeLogoBadge(modifier: Modifier = Modifier) {
    val gradientBrush = LocalAppGradient.current.linearBrush
    Box(
        modifier = modifier
            .size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(gradientBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Q",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            fontFamily = FontFamily.SansSerif
        )
    }
}
