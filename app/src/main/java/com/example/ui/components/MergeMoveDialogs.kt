package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderEntity
import com.example.ui.theme.ForgeTheme

/**
 * Dialog for merging one folder into another folder.
 * Moves all decks from [sourceFolder] into the chosen destination folder and deletes [sourceFolder].
 */
@Composable
fun MergeFolderDialog(
    sourceFolder: FolderEntity,
    allFolders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onConfirmMerge: (targetFolder: FolderEntity) -> Unit
) {
    val palette = ForgeTheme.palette
    val destinationFolders = remember(sourceFolder, allFolders) {
        allFolders.filter { it.id != sourceFolder.id }
    }
    var selectedFolder by remember(destinationFolders) {
        mutableStateOf(destinationFolders.firstOrNull())
    }

    ForgeDialogShell(
        title = "Merge Folder",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.AutoMirrored.Filled.CallMerge,
        confirmButton = {
            ForgeGradientButton(
                text = "Merge Folder",
                enabled = selectedFolder != null,
                onClick = { selectedFolder?.let { onConfirmMerge(it) } },
                testTag = "confirm_merge_folder_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Move all decks from \"${sourceFolder.name}\" into another folder:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warningContainer,
                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "\"${sourceFolder.name}\" will be deleted after its decks are transferred.",
                        fontSize = 11.sp,
                        color = palette.textPrimary,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (destinationFolders.isEmpty()) {
                Text(
                    text = "No other folders available. Create another folder first to merge into.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Text(
                    text = "Destination Folder",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(destinationFolders, key = { it.id }) { folder ->
                        val isSelected = selectedFolder?.id == folder.id
                        val folderPalette = rememberUserColorPalette(folder.colorHex)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { selectedFolder = folder }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) folderPalette.containerColor else palette.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) folderPalette.borderColor else palette.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = folderPalette.capsuleColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = folderPalette.contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = folder.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog for merging one deck into another deck.
 * Transfers all questions/cards from [sourceDeck] into the chosen destination deck and deletes [sourceDeck].
 */
@Composable
fun MergeDeckDialog(
    sourceDeck: DeckEntity,
    allDecks: List<DeckEntity>,
    deckCardCounts: Map<Long, Int> = emptyMap(),
    onDismiss: () -> Unit,
    onConfirmMerge: (targetDeck: DeckEntity) -> Unit
) {
    val palette = ForgeTheme.palette
    val destinationDecks = remember(sourceDeck, allDecks) {
        allDecks.filter { it.id != sourceDeck.id }
    }
    var selectedDeck by remember(destinationDecks) {
        mutableStateOf(destinationDecks.firstOrNull())
    }

    ForgeDialogShell(
        title = "Merge Deck",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.AutoMirrored.Filled.CallMerge,
        confirmButton = {
            ForgeGradientButton(
                text = "Merge Deck",
                enabled = selectedDeck != null,
                onClick = { selectedDeck?.let { onConfirmMerge(it) } },
                testTag = "confirm_merge_deck_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Move all questions from \"${sourceDeck.name}\" into another deck:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warningContainer,
                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "\"${sourceDeck.name}\" will be deleted after its questions and folder/tag links are merged.",
                        fontSize = 11.sp,
                        color = palette.textPrimary,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (destinationDecks.isEmpty()) {
                Text(
                    text = "No other decks available to merge into.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Text(
                    text = "Destination Deck",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(destinationDecks, key = { it.id }) { deck ->
                        val isSelected = selectedDeck?.id == deck.id
                        val deckPalette = rememberUserColorPalette(deck.colorHex)
                        val count = deckCardCounts[deck.id]

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { selectedDeck = deck }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) deckPalette.containerColor else palette.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) deckPalette.borderColor else palette.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = deckPalette.capsuleColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(deckPalette.capsuleColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = deck.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (count != null) {
                                    Text(
                                        text = "$count cards",
                                        fontSize = 11.sp,
                                        color = palette.textSecondary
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

/**
 * Dialog for moving 1 or more selected questions/cards from [currentDeck] into another existing deck
 * OR creating a brand-new deck on the spot.
 */
@Composable
fun MoveCardsDialog(
    cardCount: Int,
    currentDeck: DeckEntity,
    allDecks: List<DeckEntity>,
    deckCardCounts: Map<Long, Int> = emptyMap(),
    onDismiss: () -> Unit,
    onMoveToExistingDeck: (targetDeck: DeckEntity) -> Unit,
    onMoveToNewDeck: (newDeckName: String, newDeckColorHex: String) -> Unit
) {
    val palette = ForgeTheme.palette
    val destinationDecks = remember(currentDeck, allDecks) {
        allDecks.filter { it.id != currentDeck.id }
    }

    var createNewMode by remember(destinationDecks) {
        mutableStateOf(destinationDecks.isEmpty())
    }
    var selectedDeck by remember(destinationDecks) {
        mutableStateOf(destinationDecks.firstOrNull())
    }
    var newDeckName by remember { mutableStateOf("") }
    var newDeckColorHex by remember { mutableStateOf(PRESET_DECK_COLORS.first()) }

    val canConfirm = if (createNewMode) {
        newDeckName.trim().isNotEmpty()
    } else {
        selectedDeck != null
    }

    ForgeDialogShell(
        title = if (cardCount == 1) "Move Question" else "Move $cardCount Questions",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.AutoMirrored.Filled.DriveFileMove,
        confirmButton = {
            ForgeGradientButton(
                text = if (createNewMode) "Create & Move" else "Move Here",
                enabled = canConfirm,
                onClick = {
                    if (createNewMode) {
                        val trimmed = newDeckName.trim()
                        if (trimmed.isNotEmpty()) {
                            onMoveToNewDeck(trimmed, newDeckColorHex)
                        }
                    } else {
                        selectedDeck?.let { onMoveToExistingDeck(it) }
                    }
                },
                testTag = "confirm_move_cards_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = destinationDecks.isNotEmpty()) { createNewMode = false },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!createNewMode) palette.primaryContainer else palette.surfaceTinted,
                    border = BorderStroke(1.dp, if (!createNewMode) palette.accentText else palette.outline)
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Existing Deck",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!createNewMode) palette.accentText else palette.textSecondary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { createNewMode = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (createNewMode) palette.primaryContainer else palette.surfaceTinted,
                    border = BorderStroke(1.dp, if (createNewMode) palette.accentText else palette.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (createNewMode) palette.accentText else palette.textSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "New Deck",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (createNewMode) palette.accentText else palette.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (createNewMode) {
                ForgeFilledTextField(
                    value = newDeckName,
                    onValueChange = { newDeckName = it },
                    label = "New Deck Name",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                ColorPickerRow(
                    selectedColorHex = newDeckColorHex,
                    onColorSelected = { newDeckColorHex = it }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(destinationDecks, key = { it.id }) { deck ->
                        val isSelected = selectedDeck?.id == deck.id
                        val deckPalette = rememberUserColorPalette(deck.colorHex)
                        val count = deckCardCounts[deck.id]

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { selectedDeck = deck }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) deckPalette.containerColor else palette.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) deckPalette.borderColor else palette.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = deckPalette.capsuleColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(deckPalette.capsuleColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = deck.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (count != null) {
                                    Text(
                                        text = "$count cards",
                                        fontSize = 11.sp,
                                        color = palette.textSecondary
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
