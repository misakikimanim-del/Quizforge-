package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.ui.theme.ForgeTheme
import com.example.ui.util.ForgeHaptics

/**
 * Shared floating modal for personalizing the learner's display name from either
 * the Profile screen or the Settings screen.
 */
@Composable
fun EditUserNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }

    var draftName by remember(currentName) {
        mutableStateOf(currentName.take(AppSettings.MAX_USER_NAME_LENGTH))
    }
    var hasEdited by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val trimmed = draftName.trim()
    val isValid = trimmed.isNotBlank()
    val errorText = if (hasEdited && !isValid) "Please enter a name" else null
    val helperText = "${draftName.length} / ${AppSettings.MAX_USER_NAME_LENGTH} characters"
    val showResetChip = trimmed != AppSettings.DEFAULT_USER_NAME

    ForgeDialogShell(
        title = "Edit Display Name",
        subtitle = "Shown on your Profile header",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.Person,
        showCloseButton = true,
        confirmButton = {
            ForgeGradientButton(
                text = "Save",
                enabled = isValid,
                onClick = {
                    hasEdited = true
                    if (isValid) {
                        onSave(trimmed)
                    }
                },
                testTag = "save_user_name_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss,
                testTag = "cancel_user_name_button"
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ForgeFilledTextField(
                value = draftName,
                onValueChange = { next ->
                    draftName = next.take(AppSettings.MAX_USER_NAME_LENGTH)
                    hasEdited = true
                },
                label = "Display Name",
                placeholder = "Enter your name",
                leadingIcon = Icons.Default.Person,
                errorText = errorText,
                helperText = if (errorText == null) helperText else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        hasEdited = true
                        if (isValid) {
                            onSave(trimmed)
                        }
                    }
                ),
                focusRequester = focusRequester,
                inputTestTag = "edit_user_name_input",
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showResetChip,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(ForgeTheme.radii.pill),
                    color = palette.surfaceTinted,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                        .clickable {
                            ForgeHaptics.tick(view)
                            draftName = AppSettings.DEFAULT_USER_NAME
                            hasEdited = false
                        }
                        .testTag("reset_user_name_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset to \"${AppSettings.DEFAULT_USER_NAME}\"",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentText
                        )
                    }
                }
            }
        }
    }
}
