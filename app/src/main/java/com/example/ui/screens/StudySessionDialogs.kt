package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.models.CardWithOptions
import com.example.domain.study.StudySessionEngine
import com.example.ui.components.ForgeDialogShell
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeQuietTextButton
import com.example.ui.components.QuestionEditorDialog
import com.example.ui.theme.ForgeTheme
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun StudyEditCardDialog(
    cardWithOptions: CardWithOptions,
    engine: StudySessionEngine,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentCard = cardWithOptions.card

    QuestionEditorDialog(
        title = "Edit question",
        initialQuestion = currentCard.question,
        initialType = currentCard.type,
        initialExplanation = currentCard.explanation ?: "",
        initialOptions = cardWithOptions.options.map { it.text to it.isCorrect },
        onDismiss = onDismiss,
        onSave = { qText, qType, expText, validOptions ->
            coroutineScope.launch {
                val cardId = cardWithOptions.card.id
                val deckId = cardWithOptions.card.deckId
                viewModel.repository.saveCardWithOptions(
                    cardId = cardId,
                    deckId = deckId,
                    question = qText,
                    type = qType,
                    options = validOptions,
                    explanation = expText.takeIf { it.isNotBlank() }
                )
                val updated = viewModel.repository.getCardWithOptions(cardId)
                if (updated != null) {
                    engine.updateCurrentCardInSession(updated)
                }
                Toast.makeText(context, "Card updated", Toast.LENGTH_SHORT).show()
                onDismiss()
            }
        },
        saveButtonTestTag = "edit_card_save_button"
    )
}

@Composable
fun StudyDeleteCardDialog(
    cardId: Long,
    engine: StudySessionEngine,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val palette = ForgeTheme.palette
    val redBrush = remember(palette.wrong) {
        Brush.horizontalGradient(listOf(palette.wrong, Color(0xFFB91C1C)))
    }

    ForgeDialogShell(
        title = "Delete Card from Deck?",
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.wrongContainer)
                    .border(1.dp, palette.wrong.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = palette.wrong,
                    modifier = Modifier.size(23.dp)
                )
            }
        },
        confirmButton = {
            ForgeGradientButton(
                text = "Delete",
                onClick = {
                    coroutineScope.launch {
                        viewModel.repository.deleteCard(cardId)
                        onDismiss()
                        engine.removeCurrentCardFromSession()
                    }
                },
                brush = redBrush,
                testTag = "confirm_delete_card_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Text(
            text = "This will remove this card from the deck and active session immediately.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
    }
}

@Composable
fun StudyExitConfirmDialog(
    questionNumber: Int,
    totalQuestions: Int,
    sessionXp: Int,
    onKeepStudying: () -> Unit,
    onSaveAndExit: () -> Unit
) {
    val palette = ForgeTheme.palette

    ForgeDialogShell(
        title = "Pause Study Session?",
        onDismissRequest = onKeepStudying,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.primaryContainer)
                    .border(1.dp, palette.primarySolid.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PauseCircle,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(23.dp)
                )
            }
        },
        confirmButton = {
            ForgeGradientButton(
                text = "Keep Studying",
                onClick = onKeepStudying,
                testTag = "study_exit_keep_studying_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Save & Exit",
                onClick = onSaveAndExit,
                testTag = "study_exit_save_and_exit_button"
            )
        }
    ) {
        Text(
            text = "You're on Question $questionNumber of $totalQuestions (+$sessionXp XP). Your progress is auto-saved so you can resume anytime from Home.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
    }
}
