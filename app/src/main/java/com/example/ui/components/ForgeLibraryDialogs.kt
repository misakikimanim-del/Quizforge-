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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.TagEntity
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.HierarchyFolder
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.launch

/**
 * Dialog for linking existing decks into a folder.
 */
@Composable
fun AddDecksToFolderDialog(
    folderName: String,
    availableDecks: List<DeckEntity>,
    deckCardCounts: Map<Long, Int>,
    onDismiss: () -> Unit,
    onAddSelectedDecks: (List<DeckEntity>) -> Unit
) {
    val palette = ForgeTheme.palette
    val selectedDecks = remember { mutableStateListOf<DeckEntity>() }

    ForgeDialogShell(
        title = "Add Decks to \"$folderName\"",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.CreateNewFolder,
        confirmButton = {
            ForgeGradientButton(
                text = if (selectedDecks.isEmpty()) "Add Selected" else "Add (${selectedDecks.size})",
                enabled = selectedDecks.isNotEmpty(),
                onClick = { onAddSelectedDecks(selectedDecks.toList()) },
                testTag = "confirm_add_decks_to_folder"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        if (availableDecks.isEmpty()) {
            Text(
                text = "All of your decks are already inside this folder.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableDecks, key = { it.id }) { deck ->
                    val isSelected = selectedDecks.contains(deck)
                    val deckPalette = rememberUserColorPalette(deck.colorHex)
                    val count = deckCardCounts[deck.id] ?: 0
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (isSelected) selectedDecks.remove(deck) else selectedDecks.add(deck)
                            }
                            .testTag("add_deck_option_${deck.id}"),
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
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!selectedDecks.contains(deck)) selectedDecks.add(deck)
                                    } else {
                                        selectedDecks.remove(deck)
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = deckPalette.capsuleColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(8.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(deckPalette.capsuleColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = deck.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$count cards",
                                    style = MaterialTheme.typography.bodySmall,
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

/**
 * Folder Picker Bottom Sheet for moving one or more decks into an existing or new folder.
 */
@Composable
fun MoveDecksToFolderSheet(
    deckCount: Int,
    folders: List<FolderEntity>,
    excludeFolderId: Long? = null,
    onDismiss: () -> Unit,
    onSelectFolder: (FolderEntity) -> Unit,
    onCreateNewFolderAndMove: () -> Unit
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val targetFolders = remember(folders, excludeFolderId) {
        if (excludeFolderId == null) folders else folders.filter { it.id != excludeFolderId }
    }

    ForgeBottomSheetShell(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (deckCount == 1) "Move Deck to Folder" else "Move $deckCount Decks to Folder",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Text(
                text = if (excludeFolderId != null) {
                    "Unlinks from the current folder and links to your chosen destination."
                } else {
                    "Places the selected ${if (deckCount == 1) "deck" else "decks"} inside a folder."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .forgePressFeedback(onClick = {
                        ForgeHaptics.tap(view)
                        onCreateNewFolderAndMove()
                    })
                    .testTag("move_sheet_new_folder_button"),
                shape = RoundedCornerShape(16.dp),
                color = palette.primaryContainer,
                border = BorderStroke(1.dp, palette.accentText.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "New folder...",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentText
                    )
                }
            }

            if (targetFolders.isEmpty()) {
                Text(
                    text = "No other folders yet — tap \"New folder...\" above to create one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(targetFolders, key = { it.id }) { folder ->
                        val folderPalette = rememberUserColorPalette(folder.colorHex)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgePressFeedback(onClick = {
                                    ForgeHaptics.tap(view)
                                    onSelectFolder(folder)
                                })
                                .testTag("move_target_folder_${folder.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = folderPalette.containerColor,
                            border = BorderStroke(1.dp, folderPalette.borderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = folderPalette.contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
 * Destructive confirmation dialog with a red gradient button that names the item
 * and states the exact consequence.
 */
@Composable
fun ForgeDestructiveConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = ForgeTheme.palette
    val redBrush = remember(palette.wrong) {
        Brush.horizontalGradient(listOf(palette.wrong, Color(0xFFB91C1C)))
    }

    ForgeDialogShell(
        title = title,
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
                text = confirmText,
                onClick = onConfirm,
                brush = redBrush,
                testTag = "confirm_destructive_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss
            )
        }
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
    }
}

/**
 * Manage Tags dialog using ForgeDialogShell, ForgeFilledTextField, and AA-contrast tag chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageItemTagsDialog(
    itemName: String,
    itemType: String,
    accentColor: Color,
    allTags: List<TagEntity>,
    loadCurrentTags: suspend () -> List<TagEntity>,
    onAddTag: suspend (String) -> Unit,
    onRemoveTag: suspend (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    val userPalette = remember(accentColor, palette.isDark, palette.surface) {
        com.example.ui.theme.deriveUserColorPalette(accentColor, palette.isDark, palette.surface)
    }
    val coroutineScope = rememberCoroutineScope()
    var currentTags by remember { mutableStateOf<List<TagEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var newTagInput by remember { mutableStateOf("") }

    val refreshTags: () -> Unit = {
        coroutineScope.launch {
            isLoading = true
            currentTags = loadCurrentTags()
            isLoading = false
        }
    }

    LaunchedEffect(itemName) { refreshTags() }

    val unassignedTags = remember(allTags, currentTags) {
        val assignedIds = currentTags.map { it.id }.toSet()
        allTags.filter { it.id !in assignedIds }
    }

    ForgeDialogShell(
        title = "Manage Tags • $itemName",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.AutoMirrored.Filled.Label,
        confirmButton = {
            ForgeGradientButton(text = "Done", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Assigned Tags",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = userPalette.contentColor)
                }
            } else if (currentTags.isEmpty()) {
                Text(
                    text = "No tags assigned to this $itemType yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    fontStyle = FontStyle.Italic
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    currentTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = userPalette.containerColor,
                            border = BorderStroke(1.dp, userPalette.borderColor)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                            ) {
                                Text(
                                    text = "#${tag.name}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = userPalette.contentColor
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            onRemoveTag(tag.id)
                                            refreshTags()
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove tag",
                                        tint = userPalette.contentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ForgeFilledTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    placeholder = "Tag name...",
                    singleLine = true,
                    inputTestTag = "tag_input_field",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ForgeGradientButton(
                    text = "Add",
                    enabled = newTagInput.trim().isNotBlank(),
                    onClick = {
                        val name = newTagInput.trim()
                        if (name.isNotBlank()) {
                            coroutineScope.launch {
                                onAddTag(name)
                                newTagInput = ""
                                refreshTags()
                            }
                        }
                    },
                    testTag = "add_tag_button"
                )
            }

            if (unassignedTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Suggested Existing Tags",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    unassignedTags.take(8).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceTinted,
                            border = BorderStroke(1.dp, palette.outline),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        onAddTag(tag.name)
                                        refreshTags()
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accentText)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tag.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared Question Editor entry point for adding or editing a card inside DeckDetailScreen.
 */
@Composable
fun EditDeckCardDialog(
    title: String,
    initialQuestion: String,
    initialType: String = "single",
    initialExplanation: String = "",
    initialOptions: List<Pair<String, Boolean>>,
    onDismiss: () -> Unit,
    onSave: (question: String, type: String, explanation: String, options: List<Pair<String, Boolean>>) -> Unit
) {
    QuestionEditorDialog(
        title = title,
        initialQuestion = initialQuestion,
        initialType = initialType,
        initialExplanation = initialExplanation,
        initialOptions = initialOptions,
        onDismiss = onDismiss,
        onSave = onSave,
        saveButtonTestTag = "save_deck_question_button"
    )
}

/**
 * Reusable hierarchy folder picker up to depth 4.
 * Works for both card Folders and StationFolders via HierarchyFolder.
 */
@Composable
fun HierarchyFolderPickerDialog(
    title: String,
    subtitle: String? = null,
    folders: List<HierarchyFolder>,
    currentParentId: Long? = null,
    movingFolderId: Long? = null,
    allowRootSelection: Boolean = true,
    rootLabel: String = "Root (No Parent Folder)",
    folderTagPrefix: String = "hierarchy_picker_folder_",
    rootTag: String = "hierarchy_picker_root",
    onDismiss: () -> Unit,
    onSelectFolderId: (Long?) -> Unit
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val foldersById = remember(folders) { FolderHierarchyHelper.byId(folders) }
    val childrenMap = remember(foldersById) { FolderHierarchyHelper.childrenMap(foldersById) }

    val flattenedEntries = remember(foldersById, childrenMap, movingFolderId) {
        val list = mutableListOf<Triple<HierarchyFolder, Int, Boolean>>()
        fun walk(parentId: Long?, depth: Int, visited: MutableSet<Long>) {
            val kids = childrenMap[parentId].orEmpty().sortedBy { it.name.lowercase() }
            kids.forEach { folder ->
                if (!visited.add(folder.id)) return@forEach
                val canPick = if (movingFolderId != null) {
                    FolderHierarchyHelper.canMoveFolder(movingFolderId, folder.id, foldersById)
                } else {
                    true
                }
                list.add(Triple(folder, depth, canPick))
                walk(folder.id, depth + 1, visited)
            }
        }
        walk(null, 0, mutableSetOf())
        list
    }

    ForgeDialogShell(
        title = title,
        subtitle = subtitle,
        onDismissRequest = onDismiss,
        confirmButton = {},
        headerIconVector = Icons.Default.Folder,
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (allowRootSelection) {
                item(key = "root_destination") {
                    val isCurrent = currentParentId == null
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                ForgeHaptics.tap(view)
                                onSelectFolderId(null)
                            }
                            .testTag(rootTag),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) palette.primaryContainer else palette.surface,
                        border = BorderStroke(1.dp, if (isCurrent) palette.primarySolid else palette.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = palette.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = rootLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            if (flattenedEntries.isEmpty() && !allowRootSelection) {
                item(key = "no_folders") {
                    Text(
                        text = "No folders created yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                items(flattenedEntries, key = { it.first.id }) { (folder, depth, enabled) ->
                    val effectiveHex = FolderHierarchyHelper.resolveEffectiveColorHex(folder, foldersById)
                    val fPalette = rememberUserColorPalette(effectiveHex)
                    val isCurrent = currentParentId == folder.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (depth * 14).dp)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (enabled) {
                                    Modifier.clickable {
                                        ForgeHaptics.tap(view)
                                        onSelectFolderId(folder.id)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("${folderTagPrefix}${folder.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            !enabled -> palette.surfaceTinted.copy(alpha = 0.45f)
                            isCurrent -> fPalette.containerColor
                            else -> palette.surface
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) fPalette.borderColor else palette.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (enabled) fPalette.capsuleColor else palette.textTertiary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enabled) palette.textPrimary else palette.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!enabled) {
                                    Text(
                                        text = "Exceeds 4-level limit or inside selection",
                                        style = ForgeTheme.extendedTypography.caption,
                                        color = palette.textTertiary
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
 * Pause / Auto-resume schedule picker for Folders, Decks, StationFolders, and Stations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PauseItemDialog(
    itemName: String,
    itemType: String,
    isCurrentlyPaused: Boolean,
    currentResumeEpochDay: Long?,
    onDismiss: () -> Unit,
    onApplyPause: (paused: Boolean, resumeOnEpochDay: Long?) -> Unit
) {
    val palette = ForgeTheme.palette
    val todayEpochDay = remember { System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY }
    var selectedDaysOffset by remember(isCurrentlyPaused, currentResumeEpochDay) {
        mutableStateOf(
            if (isCurrentlyPaused && currentResumeEpochDay != null) {
                (currentResumeEpochDay - todayEpochDay).coerceAtLeast(1L).toInt()
            } else {
                null
            }
        )
    }

    ForgeDialogShell(
        title = if (isCurrentlyPaused) "Pause Options • $itemName" else "Pause $itemType",
        subtitle = "Paused items stay visible and searchable, but are left out of Today's Due Queue, Random, Weakest, Forecast, and Home totals.",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.PauseCircleOutline,
        headerIconTint = palette.warning,
        headerIconBg = palette.warningContainer,
        confirmButton = {
            ForgeGradientButton(
                text = if (isCurrentlyPaused) "Update Pause" else "Pause $itemType",
                onClick = {
                    val resumeDay = selectedDaysOffset?.let { todayEpochDay + it.toLong() }
                    onApplyPause(true, resumeDay)
                },
                testTag = "confirm_pause_item_button"
            )
        },
        dismissButton = {
            if (isCurrentlyPaused) {
                ForgeSecondaryButton(
                    text = "Resume Now",
                    icon = Icons.Default.PlayCircleOutline,
                    onClick = { onApplyPause(false, null) },
                    testTag = "resume_item_now_button"
                )
            } else {
                ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "AUTO-RESUME SCHEDULE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textTertiary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ForgeFilterChip(
                    text = "Until I resume",
                    selected = selectedDaysOffset == null,
                    onClick = { selectedDaysOffset = null },
                    testTag = "pause_indefinite_chip"
                )
                listOf(1 to "Tomorrow", 3 to "3 days", 7 to "7 days", 14 to "14 days", 30 to "30 days").forEach { (days, label) ->
                    ForgeFilterChip(
                        text = label,
                        selected = selectedDaysOffset == days,
                        onClick = { selectedDaysOffset = days },
                        testTag = "pause_days_${days}_chip"
                    )
                }
            }
        }
    }
}

/**
 * Exam date selector on a folder (prioritises overdue/weak items at 2x weight within 14 days).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderExamDateDialog(
    folderName: String,
    currentExamEpochDay: Long?,
    onDismiss: () -> Unit,
    onSaveExamEpochDay: (Long?) -> Unit
) {
    val palette = ForgeTheme.palette
    val todayEpochDay = remember { System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY }
    var daysUntilExamText by remember(currentExamEpochDay) {
        val initial = currentExamEpochDay?.let { (it - todayEpochDay).coerceAtLeast(1L).toString() } ?: "14"
        mutableStateOf(initial)
    }

    val parsedDays = daysUntilExamText.trim().toLongOrNull()?.takeIf { it in 1L..3650L }

    ForgeDialogShell(
        title = "Exam Date • $folderName",
        subtitle = "Folders with an exam within 14 days receive a 2x priority boost in Today's Due Queue.",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.CalendarToday,
        confirmButton = {
            ForgeGradientButton(
                text = "Save Exam Date",
                enabled = parsedDays != null,
                onClick = {
                    parsedDays?.let { onSaveExamEpochDay(todayEpochDay + it) }
                },
                testTag = "confirm_exam_date_button"
            )
        },
        dismissButton = {
            if (currentExamEpochDay != null) {
                ForgeQuietTextButton(
                    text = "Clear Date",
                    onClick = { onSaveExamEpochDay(null) },
                    testTag = "clear_exam_date_button"
                )
            } else {
                ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3, 7, 14, 30, 60).forEach { preset ->
                    ForgeFilterChip(
                        text = "${preset}d",
                        selected = parsedDays == preset.toLong(),
                        onClick = { daysUntilExamText = preset.toString() }
                    )
                }
            }
            ForgeFilledTextField(
                value = daysUntilExamText,
                onValueChange = { txt -> daysUntilExamText = txt.filter { it.isDigit() }.take(4) },
                label = "Days until exam",
                placeholder = "e.g. 14",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                inputTestTag = "exam_days_input"
            )
        }
    }
}

/**
 * Dialog for creating or editing a folder with parent-color inheritance toggle (when inside a parent).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HierarchyFolderDialog(
    title: String,
    initialName: String,
    initialColorHex: String,
    hasParent: Boolean,
    parentColorHex: String?,
    initialInheritParentColor: Boolean,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String, inheritParentColor: Boolean) -> Unit
) {
    val palette = ForgeTheme.palette
    var name by remember(initialName) { mutableStateOf(initialName) }
    var inheritParent by remember(initialInheritParentColor, hasParent) {
        mutableStateOf(hasParent && initialInheritParentColor)
    }
    var customColorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }

    val effectiveHex = if (inheritParent && !parentColorHex.isNullOrBlank()) parentColorHex else customColorHex

    ForgeDialogShell(
        title = title,
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.CreateNewFolder,
        confirmButton = {
            ForgeGradientButton(
                text = confirmText,
                enabled = name.trim().isNotBlank(),
                onClick = { onConfirm(name.trim(), customColorHex, inheritParent) },
                testTag = "confirm_hierarchy_folder_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ForgeFilledTextField(
                value = name,
                onValueChange = { name = it },
                label = "Folder Name",
                placeholder = "e.g. Cardiology",
                inputTestTag = "hierarchy_folder_name_input"
            )

            if (hasParent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inherit parent folder colour",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Turn off to give this sub-folder its own accent colour",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ForgeSwitch(
                        checked = inheritParent,
                        onCheckedChange = { inheritParent = it },
                        modifier = Modifier.testTag("inherit_parent_color_switch")
                    )
                }
            }

            if (!inheritParent) {
                Text(
                    text = "FOLDER COLOUR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textTertiary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CURATED_DECK_COLORS.forEach { hex ->
                        val isPicked = hex.equals(effectiveHex, ignoreCase = true)
                        val color = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isPicked) 3.dp else 1.dp,
                                    color = if (isPicked) palette.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { customColorHex = hex }
                        )
                    }
                }
            }
        }
    }
}

