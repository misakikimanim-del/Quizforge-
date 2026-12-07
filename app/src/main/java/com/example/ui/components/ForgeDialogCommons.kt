package com.example.ui.components

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.launch

/**
 * Enables optional Android 12+ (API 31+) window background blur behind a modal scrim.
 * Falls back cleanly to a plain translucent scrim on older Android versions or OEMs without blur.
 */
@Composable
internal fun ApplyDialogWindowBlur(blurRadiusPx: Int = 26) {
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val window = findDialogWindow(view)
                if (window != null) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val params = window.attributes
                    params.blurBehindRadius = blurRadiusPx
                    window.attributes = params
                }
            } catch (_: Throwable) {
                // Safe plain-scrim fallback if window blur isn't supported
            }
        }
    }
}

private fun findDialogWindow(view: View): android.view.Window? {
    var current: android.view.ViewParent? = view.parent
    while (current != null) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        current = current.parent
    }
    return null
}

/**
 * Stage 6C signature floating dialog card:
 * - Dimmed scrim + optional Android 12+ blur behind
 * - Large radius with layered shadow in light mode and soft theme glow in dark mode
 * - Hairline gradient border
 * - Header with theme-tinted icon badge (or custom icon composable) + optional close X button
 * - Spring scale/alpha entrance (reduced-motion safe)
 * - Scroll-capable bounded body + pinned footer buttons + IME padding
 */
@Composable
fun ForgeFloatingDialogFrame(
    title: String,
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    headerIconVector: ImageVector? = null,
    headerIconTint: Color? = null,
    headerIconBg: Color? = null,
    showCloseButton: Boolean = false,
    dismissButton: (@Composable () -> Unit)? = null,
    maxWidth: Dp = 560.dp,
    dismissOnTapOutside: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val cardShape = RoundedCornerShape(ForgeTheme.radii.extraLarge)

    val scaleAnim = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0.15f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            scaleAnim.snapTo(1f)
            alphaAnim.snapTo(1f)
        } else {
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(ForgeMotion.DurationFast, easing = ForgeMotion.EasingDecelerate)
                )
            }
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = ForgeMotion.bouncySpring()
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = dismissOnTapOutside
        )
    ) {
        ApplyDialogWindowBlur()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Edge-to-edge sibling dimmed scrim so outside taps dismiss without merging card descendants
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = (if (palette.isDark) 0.70f else 0.52f) * alphaAnim.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (dismissOnTapOutside) onDismissRequest()
                    }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxCardHeight = (maxHeight * 0.90f).coerceAtLeast(320.dp)

            val layeredShadowModifier = if (palette.isDark) {
                Modifier
                    .shadow(
                        elevation = 24.dp,
                        shape = cardShape,
                        ambientColor = palette.glowColor.copy(alpha = 0.48f),
                        spotColor = palette.glowColor.copy(alpha = 0.60f)
                    )
            } else {
                Modifier
                    .shadow(
                        elevation = 18.dp,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = palette.glowColor.copy(alpha = 0.24f)
                    )
            }

            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .heightIn(max = maxCardHeight)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .then(layeredShadowModifier)
                    .border(1.1.dp, palette.hairlineBorderBrush, cardShape)
                    .pointerInput(Unit) {
                        detectTapGestures { /* keep taps inside dialog card from dismissing */ }
                    },
                shape = cardShape,
                color = palette.surfaceRaised,
                contentColor = palette.textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    // Header with optional theme-tinted icon badge + title + optional close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            icon != null -> {
                                icon()
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            headerIconVector != null -> {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(headerIconBg ?: palette.primaryContainer)
                                        .border(
                                            width = 1.dp,
                                            color = (headerIconTint ?: palette.accentText).copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(13.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = headerIconVector,
                                        contentDescription = null,
                                        tint = headerIconTint ?: palette.accentText,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.accentText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (showCloseButton) {
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    ForgeHaptics.tap(view)
                                    onDismissRequest()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dialog_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close dialog",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bounded content slot: supports both Column(verticalScroll) and LazyColumn cleanly
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        content()
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Pinned footer buttons (secondary quiet text/tonal + primary theme gradient)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            }
            }
        }
    }
}

/**
 * Quiet secondary text action button for dialog footers (matches Stage 6C button rules).
 */
@Composable
fun ForgeQuietTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val shape = RoundedCornerShape(ForgeTheme.radii.pill)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .clickable(enabled = enabled) {
                ForgeHaptics.tap(view)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) palette.textSecondary else palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Stage 6C Filled TextField:
 * - Rounded filled container (no heavy outline boxes)
 * - Floating label
 * - Theme-gradient focus ring when focused (red ring when isError)
 * - Clear button (48dp touch target) when non-empty & enabled
 * - Helper / error line beneath
 * - Minimum 56dp height + BringIntoViewRequester so keyboard never obscures the active input
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForgeFilledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helperText: String? = null,
    errorText: String? = null,
    isError: Boolean = errorText != null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    enabled: Boolean = true,
    showClearButton: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    inputTestTag: String = ""
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val shape = RoundedCornerShape(16.dp)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    var isFocused by remember { mutableStateOf(false) }

    val borderBrush: Brush = when {
        isError -> Brush.linearGradient(listOf(palette.wrong, palette.wrong))
        isFocused -> palette.primaryBrush
        else -> Brush.linearGradient(listOf(palette.outlineSubtle, palette.outlineSubtle))
    }
    val borderWidth = if (isFocused || isError) 1.75.dp else 1.dp

    val containerBg = if (isError) {
        palette.wrongContainer.copy(alpha = if (palette.isDark) 0.45f else 0.35f)
    } else if (isFocused) {
        palette.surfaceRaised
    } else {
        palette.surfaceTinted.copy(alpha = if (palette.isDark) 0.85f else 0.72f)
    }

    val effectiveFocusModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }

    Column(modifier = modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else maxLines,
            isError = isError,
            textStyle = textStyle.copy(color = palette.textPrimary),
            label = if (!label.isNullOrBlank()) {
                {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else null,
            placeholder = if (!placeholder.isNullOrBlank()) {
                {
                    Text(
                        text = placeholder,
                        color = palette.textTertiary
                    )
                }
            } else null,
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = when {
                            isError -> palette.wrong
                            isFocused -> palette.accentText
                            else -> palette.textSecondary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else null,
            trailingIcon = if (showClearButton && enabled && value.isNotEmpty()) {
                {
                    IconButton(
                        onClick = {
                            ForgeHaptics.tick(view)
                            onValueChange("")
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear text",
                            tint = palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = containerBg,
                unfocusedContainerColor = containerBg,
                disabledContainerColor = palette.surfaceTinted.copy(alpha = 0.4f),
                errorContainerColor = containerBg,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                disabledTextColor = palette.textTertiary,
                cursorColor = palette.accentText,
                errorCursorColor = palette.wrong,
                focusedLabelColor = if (isError) palette.wrong else palette.accentText,
                unfocusedLabelColor = if (isError) palette.wrong else palette.textSecondary,
                errorLabelColor = palette.wrong,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(shape)
                .border(width = borderWidth, brush = borderBrush, shape = shape)
                .bringIntoViewRequester(bringIntoViewRequester)
                .then(effectiveFocusModifier)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        coroutineScope.launch {
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                }
                .then(if (inputTestTag.isNotBlank()) Modifier.testTag(inputTestTag) else Modifier)
        )

        val messageToShow = errorText ?: helperText
        if (!messageToShow.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            AnimatedContent(
                targetState = isError to messageToShow,
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(120)) },
                label = "FieldSupportingText"
            ) { (err, msg) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (err) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = palette.wrong,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = msg,
                        style = ForgeTheme.extendedTypography.caption.copy(fontSize = 12.sp),
                        color = if (err) palette.wrong else palette.textSecondary
                    )
                }
            }
        }
    }
}

/**
 * Shared confirmation modal when closing or canceling a dirty editor dialog.
 */
@Composable
fun ForgeDiscardChangesDialog(
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit
) {
    val palette = ForgeTheme.palette
    val amberBrush = remember(palette.warning) {
        Brush.horizontalGradient(listOf(palette.warning, palette.streakFlame))
    }

    ForgeFloatingDialogFrame(
        title = "Discard changes?",
        onDismissRequest = onKeepEditing,
        headerIconVector = Icons.Default.WarningAmber,
        headerIconTint = palette.warning,
        headerIconBg = palette.warningContainer,
        confirmButton = {
            ForgeGradientButton(
                text = "Discard",
                onClick = onDiscard,
                brush = amberBrush,
                testTag = "discard_changes_confirm_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Keep Editing",
                onClick = onKeepEditing,
                testTag = "discard_changes_cancel_button"
            )
        }
    ) {
        Text(
            text = "You have unsaved edits in this dialog. If you leave now, those changes will be lost.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
    }
}
