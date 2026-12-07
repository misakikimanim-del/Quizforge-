package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalForgeWidthClass
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QuestionOptionDraft(
    val uid: Long,
    val text: String,
    val isCorrect: Boolean
)

private enum class QuestionAnswerType(val label: String) {
    SINGLE("Single"),
    MULTI("Multi")
}

/**
 * Compact Question / Card Editor modal with Cancel & Save immediately reachable in the top header bar.
 * - Eliminates oversized nested section wrappers and deep bottom action bars.
 * - Scrollable content adapts cleanly above the soft keyboard (`imePadding`).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuestionEditorDialog(
    title: String,
    initialQuestion: String,
    initialType: String = "single",
    initialExplanation: String = "",
    initialOptions: List<Pair<String, Boolean>>,
    onDismiss: () -> Unit,
    onSave: (question: String, type: String, explanation: String, options: List<Pair<String, Boolean>>) -> Unit,
    saveButtonTestTag: String = "save_deck_question_button"
) {
    val palette = ForgeTheme.palette
    val widthClass = LocalForgeWidthClass.current
    val isPhoneSheet = widthClass == ForgeWidthClass.COMPACT
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    val seededOptions = remember(initialOptions) {
        if (initialOptions.size >= 2) initialOptions
        else listOf("" to true, "" to false, "" to false, "" to false)
    }
    var nextOptionUid by remember(initialOptions) { mutableLongStateOf(seededOptions.size.toLong() + 1L) }
    var question by remember(initialQuestion) { mutableStateOf(initialQuestion) }
    var explanation by remember(initialExplanation) { mutableStateOf(initialExplanation) }
    var isMulti by remember(initialType) { mutableStateOf(initialType == "multi") }
    var optionsList by remember(initialOptions) {
        mutableStateOf(
            seededOptions.mapIndexed { index, pair ->
                QuestionOptionDraft(
                    uid = index.toLong() + 1L,
                    text = pair.first,
                    isCorrect = pair.second
                )
            }
        )
    }

    val maxOptions = remember(seededOptions) { maxOf(6, seededOptions.size) }
    val minOptions = 2

    var pendingFocusUid by remember { mutableStateOf<Long?>(null) }
    val focusRequesters = remember { mutableMapOf<Long, FocusRequester>() }
    val bringIntoViewRequesters = remember { mutableMapOf<Long, BringIntoViewRequester>() }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val normalizedInitialOptions = remember(seededOptions) {
        seededOptions.map { it.first.trim() to it.second }
    }
    val hasChanges = remember(
        question,
        explanation,
        isMulti,
        optionsList,
        initialQuestion,
        initialExplanation,
        initialType,
        normalizedInitialOptions
    ) {
        question.trim() != initialQuestion.trim() ||
            explanation.trim() != initialExplanation.trim() ||
            isMulti != (initialType == "multi") ||
            optionsList.map { it.text.trim() to it.isCorrect } != normalizedInitialOptions
    }

    val validOptions = optionsList.filter { it.text.trim().isNotBlank() }
    val correctCount = validOptions.count { it.isCorrect }

    val questionError = if (question.trim().isBlank()) "Enter a question prompt" else null
    val optionsError = when {
        validOptions.size < 2 -> "Add at least 2 non-blank options"
        isMulti && correctCount < 1 -> "Mark at least 1 correct answer"
        !isMulti && correctCount != 1 -> "Mark exactly 1 correct answer"
        else -> null
    }
    val canSave = questionError == null && optionsError == null
    val primaryBlocker = questionError ?: optionsError

    val attemptDismiss = {
        if (hasChanges) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    val performSave = {
        if (canSave) {
            ForgeHaptics.confirm(view)
            onSave(
                question.trim(),
                if (isMulti) "multi" else "single",
                explanation.trim(),
                validOptions.map { it.text.trim() to it.isCorrect }
            )
        }
    }

    val dialogScaleAnim = remember { Animatable(if (reducedMotion) 1f else 0.94f) }
    val dialogAlphaAnim = remember { Animatable(if (reducedMotion) 1f else 0.2f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            dialogScaleAnim.snapTo(1f)
            dialogAlphaAnim.snapTo(1f)
        } else {
            launch { dialogAlphaAnim.animateTo(1f, tween(ForgeMotion.DurationFast)) }
            launch { dialogScaleAnim.animateTo(1f, ForgeMotion.snappySpring()) }
        }
    }

    Dialog(
        onDismissRequest = attemptDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = true
        )
    ) {
        ApplyDialogWindowBlur()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = (if (palette.isDark) 0.70f else 0.48f) * dialogAlphaAnim.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { attemptDismiss() }
            )

            val cardShape = RoundedCornerShape(24.dp)
            val maxCardHeight = (maxHeight * if (isPhoneSheet) 0.86f else 0.88f).coerceAtLeast(300.dp)
            val shadowMod = if (palette.isDark) {
                Modifier.shadow(
                    elevation = 20.dp,
                    shape = cardShape,
                    ambientColor = palette.glowColor.copy(alpha = 0.40f),
                    spotColor = palette.glowColor.copy(alpha = 0.52f)
                )
            } else {
                Modifier.shadow(
                    elevation = 16.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = palette.glowColor.copy(alpha = 0.20f)
                )
            }

            Surface(
                modifier = Modifier
                    .padding(horizontal = if (isPhoneSheet) 12.dp else 24.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = maxCardHeight)
                    .graphicsLayer {
                        scaleX = dialogScaleAnim.value
                        scaleY = dialogScaleAnim.value
                        alpha = dialogAlphaAnim.value
                    }
                    .then(shadowMod)
                    .border(1.dp, palette.hairlineBorderBrush, cardShape)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag(if (isPhoneSheet) "question_editor_phone_sheet" else "question_editor_tablet_dialog"),
                shape = cardShape,
                color = palette.surfaceRaised
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact Header Bar with Cancel (left) + Title (center) + Save (right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = attemptDismiss,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("question_editor_cancel_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary
                            )
                        }

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        )

                        Button(
                            onClick = performSave,
                            enabled = canSave,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primarySolid,
                                contentColor = palette.onGradient,
                                disabledContainerColor = palette.surfaceTinted,
                                disabledContentColor = palette.textTertiary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag(saveButtonTestTag)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = palette.outlineSubtle)

                    // Slim blocker strip right beneath top bar when Save is disabled
                    AnimatedVisibility(
                        visible = !canSave && primaryBlocker != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        primaryBlocker?.let { reason ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.wrongContainer.copy(alpha = 0.72f))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("question_save_disabled_reason")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = palette.wrong,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = reason,
                                    style = ForgeTheme.extendedTypography.caption.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    ),
                                    color = palette.wrong,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Compact Scrollable Editor Form
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .background(palette.background.copy(alpha = 0.35f))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForgeFilledTextField(
                            value = question,
                            onValueChange = { question = it },
                            label = "Question Prompt",
                            placeholder = "Write the study prompt...",
                            errorText = questionError,
                            singleLine = false,
                            minLines = 2,
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            inputTestTag = "question_prompt_input",
                            modifier = Modifier.fillMaxWidth()
                        )

                        ForgeFilledTextField(
                            value = explanation,
                            onValueChange = { explanation = it },
                            label = "Explanation (Optional)",
                            placeholder = "Key reasoning shown after answering",
                            leadingIcon = Icons.Default.Lightbulb,
                            singleLine = false,
                            minLines = 1,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            inputTestTag = "question_explanation_input",
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Compact Answer Type + Option Count Row
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ANSWER OPTIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textTertiary
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.primaryContainer,
                                    border = BorderStroke(1.dp, palette.accentText.copy(alpha = 0.25f)),
                                    modifier = Modifier.testTag("options_count_pill")
                                ) {
                                    Text(
                                        text = "${optionsList.size} / $maxOptions",
                                        style = ForgeTheme.extendedTypography.caption.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.accentText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            val types = remember { listOf(QuestionAnswerType.SINGLE, QuestionAnswerType.MULTI) }
                            ForgeSegmentedControl(
                                items = types,
                                selectedIndex = if (isMulti) 1 else 0,
                                onItemSelected = { idx ->
                                    val nextMulti = idx == 1
                                    if (!nextMulti && isMulti) {
                                        val firstCheckedUid = optionsList.firstOrNull { it.isCorrect }?.uid
                                            ?: optionsList.firstOrNull()?.uid
                                        optionsList = optionsList.map { opt ->
                                            opt.copy(isCorrect = opt.uid == firstCheckedUid)
                                        }
                                    }
                                    isMulti = nextMulti
                                },
                                itemLabel = { it.label },
                                itemIcon = { item ->
                                    if (item == QuestionAnswerType.SINGLE) Icons.Default.RadioButtonChecked
                                    else Icons.Default.CheckBox
                                },
                                itemTestTag = { idx ->
                                    if (idx == 0) "answer_type_single" else "answer_type_multi"
                                }
                            )

                            Text(
                                text = if (isMulti) "Students must find every correct answer" else "Students pick one answer",
                                style = ForgeTheme.extendedTypography.caption.copy(fontSize = 11.5.sp),
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .testTag("answer_type_helper_text")
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween()
                                    else ForgeMotion.snappySpring()
                                ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            optionsList.forEachIndexed { index, option ->
                                val letter = ('A' + index).toString()
                                val optFocusRequester = remember(option.uid) {
                                    FocusRequester().also { focusRequesters[option.uid] = it }
                                }
                                val optBringRequester = remember(option.uid) {
                                    BringIntoViewRequester().also { bringIntoViewRequesters[option.uid] = it }
                                }

                                LaunchedEffect(pendingFocusUid) {
                                    if (pendingFocusUid == option.uid) {
                                        delay(90L)
                                        try {
                                            optBringRequester.bringIntoView()
                                            optFocusRequester.requestFocus()
                                        } catch (_: Throwable) {
                                        }
                                        pendingFocusUid = null
                                    }
                                }

                                OptionEditorRowCard(
                                    index = index,
                                    letter = letter,
                                    text = option.text,
                                    isCorrect = option.isCorrect,
                                    canDelete = optionsList.size > minOptions,
                                    imeAction = if (index == optionsList.lastIndex) ImeAction.Done else ImeAction.Next,
                                    focusRequester = optFocusRequester,
                                    bringIntoViewRequester = optBringRequester,
                                    onToggleCorrect = {
                                        ForgeHaptics.tick(view)
                                        optionsList = optionsList.map { candidate ->
                                            if (!isMulti) {
                                                candidate.copy(isCorrect = candidate.uid == option.uid)
                                            } else if (candidate.uid == option.uid) {
                                                candidate.copy(isCorrect = !candidate.isCorrect)
                                            } else {
                                                candidate
                                            }
                                        }
                                    },
                                    onTextChange = { newText ->
                                        optionsList = optionsList.map { candidate ->
                                            if (candidate.uid == option.uid) candidate.copy(text = newText) else candidate
                                        }
                                    },
                                    onImeNext = {
                                        val nextUid = optionsList.getOrNull(index + 1)?.uid
                                        val target = nextUid?.let { focusRequesters[it] }
                                        if (target != null) {
                                            try {
                                                target.requestFocus()
                                            } catch (_: Throwable) {
                                                focusManager.moveFocus(FocusDirection.Down)
                                            }
                                        } else {
                                            focusManager.moveFocus(FocusDirection.Down)
                                        }
                                    },
                                    onImeDone = { focusManager.clearFocus() },
                                    onRemove = {
                                        if (optionsList.size > minOptions) {
                                            ForgeHaptics.tick(view)
                                            focusRequesters.remove(option.uid)
                                            bringIntoViewRequesters.remove(option.uid)
                                            val remaining = optionsList.filterNot { it.uid == option.uid }
                                            optionsList = if (!isMulti && remaining.none { it.isCorrect } && remaining.isNotEmpty()) {
                                                remaining.mapIndexed { rIdx, item -> item.copy(isCorrect = rIdx == 0) }
                                            } else {
                                                remaining
                                            }
                                        }
                                    }
                                )
                            }

                            val canAddMore = optionsList.size < maxOptions
                            AddOptionDashedRow(
                                enabled = canAddMore,
                                maxOptions = maxOptions,
                                onClick = {
                                    if (canAddMore) {
                                        ForgeHaptics.tick(view)
                                        val newUid = nextOptionUid++
                                        optionsList = optionsList + QuestionOptionDraft(
                                            uid = newUid,
                                            text = "",
                                            isCorrect = false
                                        )
                                        pendingFocusUid = newUid
                                    }
                                }
                            )

                            AnimatedVisibility(
                                visible = optionsError != null,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                optionsError?.let { err ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.wrongContainer)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("options_validation_error")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = palette.wrong,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = err,
                                            style = ForgeTheme.extendedTypography.caption.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            ),
                                            color = palette.wrong
                                        )
                                    }
                                }
                            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OptionEditorRowCard(
    index: Int,
    letter: String,
    text: String,
    isCorrect: Boolean,
    canDelete: Boolean,
    imeAction: ImeAction,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
    onToggleCorrect: () -> Unit,
    onTextChange: (String) -> Unit,
    onImeNext: () -> Unit,
    onImeDone: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val checkScale = remember { Animatable(if (isCorrect) 1f else 0.7f) }

    LaunchedEffect(isCorrect, reducedMotion) {
        if (isCorrect) {
            if (reducedMotion) {
                checkScale.snapTo(1f)
            } else {
                checkScale.snapTo(0.65f)
                checkScale.animateTo(1f, ForgeMotion.bouncySpring())
            }
        }
    }

    val deleteInteractionSource = remember { MutableInteractionSource() }
    val isDeletePressed by deleteInteractionSource.collectIsPressedAsState()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCorrect) palette.correctContainer.copy(alpha = if (palette.isDark) 0.48f else 0.55f) else palette.surface,
        border = BorderStroke(
            width = if (isCorrect) 1.4.dp else 1.dp,
            color = if (isCorrect) palette.correct.copy(alpha = 0.55f) else palette.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Checkbox, onClick = onToggleCorrect)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (isCorrect) {
                            "Option $letter marked correct. Tap to toggle"
                        } else {
                            "Mark option $letter as correct"
                        }
                    }
                    .testTag("option_correct_toggle_$index")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer {
                            val s = if (isCorrect) checkScale.value else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(if (isCorrect) palette.correct else palette.surfaceTinted)
                        .border(
                            width = if (isCorrect) 0.dp else 1.5.dp,
                            color = if (isCorrect) Color.Transparent else palette.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCorrect) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = palette.onCorrect,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            ForgeFilledTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = "Option $letter",
                singleLine = false,
                minLines = 1,
                maxLines = 3,
                showClearButton = text.isNotEmpty(),
                focusRequester = focusRequester,
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onNext = { onImeNext() },
                    onDone = { onImeDone() }
                ),
                inputTestTag = "option_text_input_$index",
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onRemove,
                enabled = canDelete,
                interactionSource = deleteInteractionSource,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("remove_option_button_$index")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (canDelete) "Remove option $letter" else "Minimum 2 options required",
                    tint = when {
                        !canDelete -> palette.textTertiary.copy(alpha = 0.35f)
                        isDeletePressed -> palette.wrong
                        else -> palette.textTertiary
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AddOptionDashedRow(
    enabled: Boolean,
    maxOptions: Int,
    onClick: () -> Unit
) {
    val palette = ForgeTheme.palette
    val strokeColor = if (enabled) palette.accentText.copy(alpha = 0.55f) else palette.outline
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .forgePressFeedback(
                enabled = enabled,
                pressedScale = 0.97f,
                onClick = onClick
            )
            .clip(shape)
            .background(
                if (enabled) palette.primaryContainer.copy(alpha = if (palette.isDark) 0.35f else 0.45f)
                else palette.surfaceTinted.copy(alpha = 0.45f)
            )
            .testTag("add_option_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radiusPx = 12.dp.toPx()
            drawRoundRect(
                color = strokeColor,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = if (enabled) palette.accentText else palette.textTertiary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (enabled) "Add option" else "Maximum $maxOptions options",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) palette.accentText else palette.textTertiary
            )
        }
    }
}
