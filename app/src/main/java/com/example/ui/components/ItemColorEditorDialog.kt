package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.delay

/**
 * Polished Stage 6C Create / Edit dialog for Folders, Decks, and Batch Recolor.
 * Preserves all colour-picking maths and validation rules while unifying:
 * - Mini Library-accurate live preview card
 * - Filled name field with focus ring & clear button
 * - 12-colour curated palette grid (40dp circles) + Rainbow "Custom" swatch expanding HSV wheel
 * - Compact copy-hex pill morphing to "Copied" check for 1.5s
 * - Non-blocking readability luminance hint
 * - Identical theme gradient Save + quiet Cancel + dirty "Discard changes?" guard
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditItemDialog(
    title: String,
    isFolder: Boolean,
    initialName: String,
    initialColorHex: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String) -> Unit,
    subtitlePreview: String = if (isFolder) "0 decks • 0 cards" else "Ready for questions",
    showNameInput: Boolean = true
) {
    val palette = ForgeTheme.palette
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current

    var name by remember(initialName) { mutableStateOf(initialName) }
    var nameTouched by remember { mutableStateOf(false) }
    var colorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }
    var showCustomWheel by remember(initialColorHex) {
        mutableStateOf(CURATED_DECK_COLORS.none { it.equals(initialColorHex, ignoreCase = true) })
    }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    var copyTrigger by remember { mutableIntStateOf(0) }
    var justCopied by remember { mutableStateOf(false) }
    LaunchedEffect(copyTrigger) {
        if (copyTrigger > 0) {
            justCopied = true
            delay(1500L)
            justCopied = false
        }
    }

    val userPalette = rememberUserColorPalette(colorHex)
    val parsedColor = remember(colorHex) { parseHexColor(colorHex) }
    val colorLum = parsedColor.luminance()
    val readabilityHint: String? = when {
        colorLum > 0.72f -> "Light colours can be hard to read. The preview shows how it will look."
        colorLum < 0.06f -> "Very dark colours can look subtle on dark backgrounds. The preview shows how it will look."
        else -> null
    }

    val hasChanges = remember(name, colorHex, initialName, initialColorHex, showNameInput) {
        (showNameInput && name.trim() != initialName.trim()) ||
            !colorHex.equals(initialColorHex, ignoreCase = true)
    }

    val attemptDismiss = {
        if (hasChanges) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    val canSave = !showNameInput || name.trim().isNotBlank()
    val nameErrorText = if (showNameInput && nameTouched && name.trim().isBlank()) {
        if (isFolder) "Enter a folder name" else "Enter a deck name"
    } else null

    ForgeDialogShell(
        title = title,
        onDismissRequest = attemptDismiss,
        headerIconVector = when {
            !showNameInput -> Icons.Default.Palette
            isFolder -> Icons.Default.Folder
            else -> Icons.Default.Style
        },
        showCloseButton = true,
        confirmButton = {
            ForgeGradientButton(
                text = confirmText,
                enabled = canSave,
                onClick = { onConfirm(name.trim(), colorHex) },
                testTag = if (isFolder) "confirm_folder_dialog_button" else "confirm_deck_dialog_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = attemptDismiss,
                testTag = "cancel_item_dialog_button"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Preview Card matching Library FolderCard / DeckCard
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textTertiary
                )

                MiniItemLivePreviewCard(
                    isFolder = isFolder,
                    title = name.trim().ifBlank { if (isFolder) "Untitled Folder" else "Untitled Deck" },
                    subtitle = subtitlePreview,
                    colorHex = colorHex,
                    userPalette = userPalette,
                    modifier = Modifier.testTag("dialog_live_preview_card")
                )
            }

            if (showNameInput) {
                ForgeFilledTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameTouched = true
                    },
                    label = if (isFolder) "Folder Name" else "Deck Name",
                    placeholder = if (isFolder) "e.g. Pediatrics Renal" else "e.g. Cardiology Finals",
                    errorText = nameErrorText,
                    helperText = if (nameErrorText == null) "Shown in your Library and study headers" else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSave) onConfirm(name.trim(), colorHex)
                        }
                    ),
                    inputTestTag = if (isFolder) "folder_name_input" else "deck_name_input",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Curated 12-colour Palette + Custom Rainbow Swatch
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COLOUR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )

                    // Compact Hex Pill with dot + hex code + Copy -> "Copied" morph
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (justCopied) palette.correctContainer else palette.surfaceTinted,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (justCopied) palette.correct.copy(alpha = 0.45f) else palette.outline
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipLabel = if (isFolder) "Folder Color" else "Deck Color"
                                clipboard.setPrimaryClip(ClipData.newPlainText(clipLabel, colorHex.uppercase()))
                                ForgeHaptics.confirm(view)
                                copyTrigger++
                            }
                            .testTag("copy_hex_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parsedColor)
                                    .border(1.dp, palette.outline, CircleShape)
                            )
                            Text(
                                text = colorHex.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.textPrimary
                            )
                            AnimatedContent(
                                targetState = justCopied,
                                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                                label = "CopyHexState"
                            ) { copiedState ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (copiedState) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (copiedState) "Copied hex" else "Copy hex colour",
                                        tint = if (copiedState) palette.correct else palette.accentText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (copiedState) "Copied" else "Copy",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (copiedState) palette.correct else palette.accentText
                                    )
                                }
                            }
                        }
                    }
                }

                // 12 curated 40dp circles + Rainbow "Custom" swatch
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CURATED_DECK_COLORS.forEachIndexed { idx, presetHex ->
                        val isSelected = colorHex.equals(presetHex, ignoreCase = true)
                        val swatchPalette = rememberUserColorPalette(presetHex)
                        val checkScale = remember { Animatable(if (isSelected) 1f else 0f) }

                        LaunchedEffect(isSelected, reducedMotion) {
                            if (isSelected) {
                                if (reducedMotion) {
                                    checkScale.snapTo(1f)
                                } else {
                                    checkScale.snapTo(0.45f)
                                    checkScale.animateTo(1f, ForgeMotion.bouncySpring())
                                }
                            } else {
                                checkScale.snapTo(0f)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .forgePressFeedback(
                                    pressedScale = 0.90f,
                                    onClick = {
                                        ForgeHaptics.tick(view)
                                        colorHex = presetHex
                                    }
                                )
                                .semantics { contentDescription = "Colour preset ${idx + 1}: $presetHex" }
                                .testTag("color_swatch_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(presetHex))
                                    .border(
                                        width = if (isSelected) 2.8.dp else 1.dp,
                                        color = if (isSelected) palette.textPrimary else palette.outline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = swatchPalette.onBaseColor,
                                        modifier = Modifier
                                            .size(19.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale.value
                                                scaleY = checkScale.value
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // Custom rainbow-ring swatch
                    val isCustomSelected = showCustomWheel ||
                        CURATED_DECK_COLORS.none { it.equals(colorHex, ignoreCase = true) }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .forgePressFeedback(
                                pressedScale = 0.90f,
                                onClick = {
                                    ForgeHaptics.tick(view)
                                    showCustomWheel = !showCustomWheel
                                }
                            )
                            .semantics(mergeDescendants = true) {
                                contentDescription = if (showCustomWheel) "Hide custom colour wheel" else "Custom colour wheel"
                            }
                            .testTag("custom_color_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCustomSelected) parsedColor.copy(alpha = 0.18f) else palette.surfaceTinted
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(40.dp)) {
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFF1744),
                                            Color(0xFFFFC400),
                                            Color(0xFF00E676),
                                            Color(0xFF00B0FF),
                                            Color(0xFFD500F9),
                                            Color(0xFFFF1744)
                                        )
                                    ),
                                    style = Stroke(width = if (isCustomSelected) 3.5.dp.toPx() else 2.5.dp.toPx())
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ColorLens,
                                contentDescription = null,
                                tint = if (isCustomSelected) userPalette.contentColor else palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Expandable HSV Wheel + Saturation Slider (clean open center, thumb scales on drag)
            AnimatedVisibility(
                visible = showCustomWheel,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorWheelAndSaturationPicker(
                        selectedColorHex = colorHex,
                        onColorSelected = { colorHex = it },
                        showTitle = false,
                        showPresetRow = false,
                        showHexRow = false,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Non-blocking contrast/readability tip for extreme light or dark picks
            AnimatedVisibility(
                visible = readabilityHint != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                readabilityHint?.let { hint ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.warningContainer,
                        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("color_readability_hint")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = palette.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = hint,
                                style = ForgeTheme.extendedTypography.caption.copy(fontSize = 12.sp),
                                color = palette.warning
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        ForgeDiscardChangesDialog(
            onKeepEditing = { showDiscardConfirm = false },
            onDiscard = {
                showDiscardConfirm = false
                onDismiss()
            }
        )
    }
}

@Composable
private fun MiniItemLivePreviewCard(
    isFolder: Boolean,
    title: String,
    subtitle: String,
    colorHex: String,
    userPalette: com.example.ui.theme.UserColorPalette,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    if (isFolder) {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 14.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 9.dp))
                        .background(userPalette.capsuleColor.copy(alpha = if (palette.isDark) 0.55f else 0.42f))
                        .border(1.dp, userPalette.borderColor, RoundedCornerShape(topStart = 8.dp, topEnd = 9.dp))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        .background(userPalette.containerColor)
                        .border(0.8.dp, userPalette.borderColor, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = userPalette.containerColor,
                border = BorderStroke(1.dp, userPalette.borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(userPalette.capsuleColor.copy(alpha = 0.22f))
                            .border(1.dp, userPalette.borderColor, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = userPalette.contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = userPalette.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ForgeBadge(text = "Folder", colorHex = colorHex)
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, userPalette.borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(11.dp)
                        .height(60.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 18.dp,
                                bottomStart = 18.dp,
                                topEnd = 6.dp,
                                bottomEnd = 6.dp
                            )
                        )
                        .background(userPalette.capsuleColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = userPalette.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ForgeBadge(text = "Deck", colorHex = colorHex)
            }
        }
    }
}
