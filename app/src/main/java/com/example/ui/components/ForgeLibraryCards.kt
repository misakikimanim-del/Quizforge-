package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderEntity
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics

/**
 * File-explorer Folder card with a top folder tab notch, folder colour tint,
 * deck/card count, due % ring, up to 3 coloured dots previewing decks inside, Play button, and ⋯ menu.
 */
@Composable
fun LibraryFolderCard(
    folder: FolderEntity,
    deckCount: Int,
    totalCards: Int,
    duePercentage: Int?,
    deckPreviewColors: List<String>,
    onOpenFolder: () -> Unit,
    onStartFolderQuiz: () -> Unit,
    onAddDecks: () -> Unit = {},
    onEditFolder: () -> Unit = {},
    onManageTags: () -> Unit = {},
    onMergeFolder: () -> Unit = {},
    onDeleteFolder: () -> Unit = {},
    modifier: Modifier = Modifier,
    highlightedName: AnnotatedString? = null,
    showOverflowMenu: Boolean = true,
    effectiveColorHex: String = folder.colorHex,
    subfoldersCount: Int = 0,
    isEffectivelyPaused: Boolean = folder.isPaused,
    examDaysRemaining: Int? = null,
    canCreateSubfolder: Boolean = true,
    onNewSubfolder: (() -> Unit)? = null,
    onMoveFolder: (() -> Unit)? = null,
    onTogglePause: (() -> Unit)? = null,
    onSetExamDate: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(effectiveColorHex)
    val context = LocalContext.current
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("folder_card_${folder.id}")
            .forgePressFeedback(onClick = {
                ForgeHaptics.tap(view)
                onOpenFolder()
            })
    ) {
        // Folder Tab Notch at top-left
        Row(
            modifier = Modifier.padding(start = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(9.dp)
                    .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 11.dp))
                    .background(userPalette.capsuleColor.copy(alpha = if (palette.isDark) 0.55f else 0.42f))
                    .border(
                        width = 1.dp,
                        color = userPalette.borderColor,
                        shape = RoundedCornerShape(topStart = 9.dp, topEnd = 11.dp)
                    )
            )
            Spacer(modifier = Modifier.width(6.dp))
            // Subtle stacked sheet edge
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    .background(userPalette.containerColor)
                    .border(0.8.dp, userPalette.borderColor, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            )
        }

        // Main Folder Body
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = userPalette.containerColor,
            border = BorderStroke(1.dp, userPalette.borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Folder icon badge + up to 3 deck preview dots
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(userPalette.capsuleColor.copy(alpha = if (palette.isDark) 0.28f else 0.18f))
                            .border(1.dp, userPalette.borderColor, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = userPalette.contentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    if (deckPreviewColors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            deckPreviewColors.take(3).forEach { hex ->
                                val dotPalette = rememberUserColorPalette(hex)
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotPalette.capsuleColor)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = highlightedName ?: AnnotatedString(folder.name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val subfolderPart = if (subfoldersCount > 0) "$subfoldersCount sub • " else ""
                    Text(
                        text = "$subfolderPart$deckCount ${if (deckCount == 1) "deck" else "decks"} • ${formatNumber(totalCards)} cards",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = userPalette.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEffectivelyPaused || examDaysRemaining != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isEffectivelyPaused) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.warningContainer,
                                    border = BorderStroke(0.75.dp, palette.warning.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "Paused",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.warning,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (examDaysRemaining != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.primaryContainer,
                                    border = BorderStroke(0.75.dp, palette.primarySolid.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = if (examDaysRemaining <= 0) "Exam today" else "Exam in ${examDaysRemaining}d",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (duePercentage != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    if (duePercentage == 0) {
                        ForgeRingProgress(
                            progress = 1f,
                            size = 38.dp,
                            strokeWidth = 3.5.dp,
                            sweepColors = listOf(Color(0xFFF6C23E), Color(0xFFD99310))
                        ) {
                            ForgeGoldTrophyEmblem(
                                size = 20.dp,
                                contentDescription = "Folder caught up gold trophy"
                            )
                        }
                    } else {
                        ForgeRingProgress(
                            progress = (duePercentage / 100f).coerceIn(0f, 1f),
                            size = 38.dp,
                            strokeWidth = 4.dp,
                            sweepColors = listOf(userPalette.capsuleColor, userPalette.contentColor)
                        ) {
                            Text(
                                text = "$duePercentage%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = userPalette.contentColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Play combined folder quiz button (48dp touch box around 38dp visual circle)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            ForgeHaptics.tap(view)
                            onStartFolderQuiz()
                        }
                        .testTag("play_folder_${folder.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(userPalette.capsuleColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Folder Quiz",
                            tint = userPalette.onSolidColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (showOverflowMenu) {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("folder_menu_${folder.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Folder options",
                                tint = userPalette.contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open Folder") },
                                onClick = { showMenu = false; onOpenFolder() },
                                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            DropdownMenuItem(
                                text = { Text("Study Combined Quiz") },
                                onClick = { showMenu = false; onStartFolderQuiz() },
                                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            DropdownMenuItem(
                                text = { Text("Add Decks...") },
                                onClick = { showMenu = false; onAddDecks() },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            if (onNewSubfolder != null) {
                                DropdownMenuItem(
                                    text = { Text(if (canCreateSubfolder) "New Sub-folder" else "New Sub-folder (Max depth 4)") },
                                    enabled = canCreateSubfolder,
                                    onClick = { showMenu = false; onNewSubfolder() },
                                    leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = userPalette.contentColor) }
                                )
                            }
                            if (onMoveFolder != null) {
                                DropdownMenuItem(
                                    text = { Text("Move Folder...") },
                                    onClick = { showMenu = false; onMoveFolder() },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = userPalette.contentColor) }
                                )
                            }
                            if (onTogglePause != null) {
                                DropdownMenuItem(
                                    text = { Text(if (isEffectivelyPaused) "Resume / Pause Options..." else "Pause Folder...") },
                                    onClick = { showMenu = false; onTogglePause() },
                                    leadingIcon = { Icon(Icons.Default.PauseCircleOutline, contentDescription = null, tint = palette.warning) }
                                )
                            }
                            if (onSetExamDate != null) {
                                DropdownMenuItem(
                                    text = { Text("Exam Date...") },
                                    onClick = { showMenu = false; onSetExamDate() },
                                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = userPalette.contentColor) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Edit / Change Color") },
                                onClick = { showMenu = false; onEditFolder() },
                                leadingIcon = { Icon(Icons.Default.ColorLens, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            DropdownMenuItem(
                                text = { Text("Tags") },
                                onClick = { showMenu = false; onManageTags() },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            DropdownMenuItem(
                                text = { Text("Merge Folder...") },
                                onClick = { showMenu = false; onMergeFolder() },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = userPalette.contentColor) }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy Hex Color") },
                                onClick = {
                                    showMenu = false
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Folder Color", effectiveColorHex))
                                    Toast.makeText(context, "Copied $effectiveColorHex", Toast.LENGTH_SHORT).show()
                                },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete Folder", color = palette.wrong, fontWeight = FontWeight.Bold) },
                                onClick = { showMenu = false; onDeleteFolder() },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact header card shown at the top when viewing inside a Folder in Library.
 */
@Composable
fun InsideFolderHeaderCard(
    folder: FolderEntity,
    deckCount: Int,
    totalCards: Int,
    duePercentage: Int?,
    onStartCombinedQuiz: () -> Unit,
    onAddDecks: () -> Unit,
    onEditFolder: () -> Unit,
    onMergeFolder: () -> Unit,
    onManageTags: () -> Unit,
    onDeleteFolder: () -> Unit,
    modifier: Modifier = Modifier,
    onCustomizeQuiz: (() -> Unit)? = null,
    effectiveColorHex: String = folder.colorHex,
    subfoldersCount: Int = 0,
    isEffectivelyPaused: Boolean = folder.isPaused,
    examDaysRemaining: Int? = null,
    onMoveFolder: (() -> Unit)? = null,
    onTogglePause: (() -> Unit)? = null,
    onSetExamDate: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(effectiveColorHex)
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inside_folder_header_card"),
        shape = RoundedCornerShape(22.dp),
        color = userPalette.containerColor,
        border = BorderStroke(1.dp, userPalette.borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(userPalette.capsuleColor.copy(alpha = 0.22f))
                        .border(1.dp, userPalette.borderColor, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = userPalette.contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subLabel = if (subfoldersCount > 0) "$subfoldersCount sub • " else ""
                    Text(
                        text = "$subLabel$deckCount ${if (deckCount == 1) "deck" else "decks"} • ${formatNumber(totalCards)} cards",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = userPalette.contentColor
                    )
                    if (isEffectivelyPaused || examDaysRemaining != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isEffectivelyPaused) {
                                Surface(shape = RoundedCornerShape(999.dp), color = palette.warningContainer) {
                                    Text("Paused", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.warning, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                }
                            }
                            if (examDaysRemaining != null) {
                                Surface(shape = RoundedCornerShape(999.dp), color = palette.primaryContainer) {
                                    Text(if (examDaysRemaining <= 0) "Exam today" else "Exam in ${examDaysRemaining}d", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.accentText, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }

                if (duePercentage != null) {
                    if (duePercentage == 0) {
                        ForgeRingProgress(
                            progress = 1f,
                            size = 42.dp,
                            strokeWidth = 3.5.dp,
                            sweepColors = listOf(Color(0xFFF6C23E), Color(0xFFD99310))
                        ) {
                            ForgeGoldTrophyEmblem(
                                size = 22.dp,
                                contentDescription = "Folder caught up gold trophy"
                            )
                        }
                    } else {
                        ForgeRingProgress(
                            progress = (duePercentage / 100f).coerceIn(0f, 1f),
                            size = 42.dp,
                            strokeWidth = 4.dp,
                            sweepColors = listOf(userPalette.capsuleColor, userPalette.contentColor)
                        ) {
                            Text(
                                text = "$duePercentage%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = userPalette.contentColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("inside_folder_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Folder actions",
                            tint = userPalette.contentColor
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (onMoveFolder != null) {
                            DropdownMenuItem(
                                text = { Text("Move Folder...") },
                                onClick = { showMenu = false; onMoveFolder() },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = userPalette.contentColor) }
                            )
                        }
                        if (onTogglePause != null) {
                            DropdownMenuItem(
                                text = { Text(if (isEffectivelyPaused) "Resume / Pause Options..." else "Pause Folder...") },
                                onClick = { showMenu = false; onTogglePause() },
                                leadingIcon = { Icon(Icons.Default.PauseCircleOutline, contentDescription = null, tint = palette.warning) }
                            )
                        }
                        if (onSetExamDate != null) {
                            DropdownMenuItem(
                                text = { Text("Exam Date...") },
                                onClick = { showMenu = false; onSetExamDate() },
                                leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = userPalette.contentColor) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Edit Folder / Color") },
                            onClick = { showMenu = false; onEditFolder() },
                            leadingIcon = { Icon(Icons.Default.ColorLens, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Manage Tags") },
                            onClick = { showMenu = false; onManageTags() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Merge Folder...") },
                            onClick = { showMenu = false; onMergeFolder() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Hex Color") },
                            onClick = {
                                showMenu = false
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Folder Color", effectiveColorHex))
                                Toast.makeText(context, "Copied $effectiveColorHex", Toast.LENGTH_SHORT).show()
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete Folder", color = palette.wrong, fontWeight = FontWeight.Bold) },
                            onClick = { showMenu = false; onDeleteFolder() },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgeGradientButton(
                    text = if (onCustomizeQuiz != null) "Start Quiz" else "Start Combined Folder Quiz",
                    onClick = onStartCombinedQuiz,
                    enabled = deckCount > 0 && totalCards > 0,
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = palette.onGradient,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    testTag = "start_folder_quiz_button"
                )

                if (onCustomizeQuiz != null) {
                    ForgeIconButton(
                        icon = Icons.Default.Tune,
                        contentDescription = "Customize Folder Quiz",
                        enabled = deckCount > 0 && totalCards > 0,
                        onClick = onCustomizeQuiz,
                        testTag = "folder_customize_quiz_button"
                    )
                }

                ForgeSecondaryButton(
                    text = "Add Decks",
                    onClick = onAddDecks,
                    testTag = "folder_add_decks_button"
                )
            }
        }
    }
}

/**
 * File-explorer Deck card with a coloured edge capsule, card count, labelled due % badge ("80% due"),
 * optional "in <Folder>" badge(s) during search, Play button, and ⋯ menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryDeckCard(
    deck: DeckEntity,
    cardCount: Int,
    duePercentage: Int?,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    isInsideFolder: Boolean = false,
    parentFolderNames: List<String> = emptyList(),
    onOpenDeck: () -> Unit,
    onStartQuiz: () -> Unit,
    onToggleSelection: () -> Unit = {},
    onMoveToFolder: () -> Unit = {},
    onEditDeck: () -> Unit = {},
    onManageTags: () -> Unit = {},
    onMergeDeck: () -> Unit = {},
    onRemoveFromFolder: (() -> Unit)? = null,
    onDeleteDeck: () -> Unit = {},
    modifier: Modifier = Modifier,
    highlightedName: AnnotatedString? = null,
    showOverflowMenu: Boolean = true,
    isEffectivelyPaused: Boolean = deck.isPaused,
    onTogglePause: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(deck.colorHex)
    val context = LocalContext.current
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deck_card_${deck.id}")
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = {
                    ForgeHaptics.tap(view)
                    if (isSelectionMode) onToggleSelection() else onOpenDeck()
                },
                onLongClick = {
                    ForgeHaptics.tap(view)
                    onToggleSelection()
                }
            ),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) userPalette.containerColor else palette.surface,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) userPalette.borderColor else palette.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Coloured Edge Capsule
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(64.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 14.dp,
                            bottomStart = 14.dp,
                            topEnd = 8.dp,
                            bottomEnd = 8.dp
                        )
                    )
                    .background(userPalette.capsuleColor)
            )

            AnimatedVisibility(
                visible = isSelectionMode,
                enter = expandHorizontally() + fadeIn(),
                exit = shrinkHorizontally() + fadeOut()
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelection() },
                    colors = CheckboxDefaults.colors(checkedColor = userPalette.capsuleColor),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    text = highlightedName ?: AnnotatedString(deck.name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatNumber(cardCount)} cards",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    if (isEffectivelyPaused) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.warningContainer,
                            border = BorderStroke(0.75.dp, palette.warning.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Paused",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.warning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (duePercentage != null) {
                        if (duePercentage == 0) {
                            ForgeGoldTrophyBadge(
                                modifier = Modifier.testTag("library_deck_trophy_${deck.id}")
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = userPalette.containerColor,
                                border = BorderStroke(0.75.dp, userPalette.borderColor)
                            ) {
                                Text(
                                    text = "$duePercentage% due",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = userPalette.contentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (parentFolderNames.isNotEmpty()) {
                        val folderLabel = if (parentFolderNames.size == 1) {
                            "in ${parentFolderNames.first()}"
                        } else {
                            "in ${parentFolderNames.first()} +${parentFolderNames.size - 1}"
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceTinted,
                            border = BorderStroke(0.75.dp, palette.outline),
                            modifier = Modifier.testTag("deck_in_folder_badge_${deck.id}")
                        ) {
                            Text(
                                text = folderLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Play Button (48dp touch box around 38dp visual circle)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        ForgeHaptics.tap(view)
                        onStartQuiz()
                    }
                    .testTag("play_deck_${deck.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(userPalette.containerColor)
                        .border(1.dp, userPalette.borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Start Deck Quiz",
                        tint = userPalette.contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showOverflowMenu) {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("deck_menu_${deck.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Deck options",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Study Deck") },
                            onClick = { showMenu = false; onStartQuiz() },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("View Cards") },
                            onClick = { showMenu = false; onOpenDeck() },
                            leadingIcon = { Icon(Icons.Default.Style, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isSelected) "Deselect" else "Select") },
                            onClick = { showMenu = false; onToggleSelection() },
                            leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Move to folder...") },
                            onClick = { showMenu = false; onMoveToFolder() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("menu_move_deck_${deck.id}")
                        )
                        if (onTogglePause != null) {
                            DropdownMenuItem(
                                text = { Text(if (isEffectivelyPaused) "Resume / Pause Options..." else "Pause Deck...") },
                                onClick = { showMenu = false; onTogglePause() },
                                leadingIcon = { Icon(Icons.Default.PauseCircleOutline, contentDescription = null, tint = palette.warning) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Edit / Change Color") },
                            onClick = { showMenu = false; onEditDeck() },
                            leadingIcon = { Icon(Icons.Default.ColorLens, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Tags") },
                            onClick = { showMenu = false; onManageTags() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Merge Deck...") },
                            onClick = { showMenu = false; onMergeDeck() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = userPalette.contentColor) }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Hex Color") },
                            onClick = {
                                showMenu = false
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Deck Color", deck.colorHex))
                                Toast.makeText(context, "Copied ${deck.colorHex}", Toast.LENGTH_SHORT).show()
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
                        )
                        if (isInsideFolder && onRemoveFromFolder != null) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Remove from folder") },
                                onClick = { showMenu = false; onRemoveFromFolder() },
                                leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = palette.warning) },
                                modifier = Modifier.testTag("menu_remove_from_folder_${deck.id}")
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete Deck", color = palette.wrong, fontWeight = FontWeight.Bold) },
                            onClick = { showMenu = false; onDeleteDeck() },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong) },
                            modifier = Modifier.testTag("menu_delete_deck_${deck.id}")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom shape/gradient Empty Library Root illustration + "Import your first deck" + Upload Instructions link.
 */
@Composable
fun LibraryEmptyRootState(
    onImportCsv: () -> Unit,
    onOpenUploadInstructions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_empty_root_state"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Custom bundled empty-library illustration
            Box(
                modifier = Modifier
                    .size(width = 160.dp, height = 118.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceTinted)
                    .border(1.5.dp, palette.outline, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_library),
                    contentDescription = "Empty library illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Import your first deck",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Organise your decks into folders or study them right from your Library root.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            ForgeGradientButton(
                text = "Import CSV",
                onClick = onImportCsv,
                icon = {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = palette.onGradient,
                        modifier = Modifier.size(18.dp)
                    )
                },
                testTag = "empty_import_csv_button"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onOpenUploadInstructions() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("empty_upload_instructions_link"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "See Settings > Upload Instructions for CSV format",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentText
                )
            }
        }
    }
}

/**
 * Custom shape/gradient Empty Folder state with "This folder is empty" and "Add Decks" button.
 */
@Composable
fun LibraryEmptyFolderState(
    folderColorHex: String,
    onAddDecks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(folderColorHex)
    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_empty_folder_state"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 156.dp, height = 116.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(userPalette.containerColor)
                    .border(1.5.dp, userPalette.borderColor, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_folder),
                    contentDescription = "Empty study folder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "This folder is empty",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add existing decks to study them together in a combined folder quiz.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Add Decks",
                onClick = onAddDecks,
                testTag = "empty_folder_add_decks_button"
            )
        }
    }
}

/**
 * Multi-select floating action bar for batch Color, Tag, Move, Remove from folder, and Clear.
 */
@Composable
fun LibraryMultiSelectBar(
    selectedCount: Int,
    isInsideFolder: Boolean,
    onBatchColor: () -> Unit,
    onBatchTag: () -> Unit,
    onBatchMove: () -> Unit,
    onBatchRemoveFromFolder: (() -> Unit)?,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
    onBatchPause: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .forgeElevation(ForgeElevationLevel.LEVEL_3, RoundedCornerShape(20.dp), palette)
            .testTag("library_multi_select_bar"),
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceRaised,
        border = BorderStroke(1.dp, palette.hairlineBorderBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.accentText
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MultiSelectChip(label = "Color", icon = Icons.Default.ColorLens, onClick = onBatchColor, testTag = "multi_select_color_button")
                MultiSelectChip(label = "Tag", icon = Icons.AutoMirrored.Filled.Label, onClick = onBatchTag, testTag = "multi_select_tag_button")
                MultiSelectChip(label = "Move", icon = Icons.AutoMirrored.Filled.DriveFileMove, onClick = onBatchMove, testTag = "multi_select_move_button")
                if (onBatchPause != null) {
                    MultiSelectChip(label = "Pause", icon = Icons.Default.PauseCircleOutline, onClick = onBatchPause, testTag = "multi_select_pause_button")
                }
                if (isInsideFolder && onBatchRemoveFromFolder != null) {
                    MultiSelectChip(label = "Unlink", icon = Icons.Default.RemoveCircleOutline, onClick = onBatchRemoveFromFolder, testTag = "multi_select_remove_button")
                }
                IconButton(onClick = onClearSelection, modifier = Modifier.size(48.dp).testTag("multi_select_clear_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Clear selection", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MultiSelectChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.primaryContainer,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.accentText)
        }
    }
}

/**
 * Root Library Speed-Dial FAB: expands with staggered spring mini-actions for "Import CSV",
 * "New folder", and "New deck".
 */
@Composable
fun LibrarySpeedDialFab(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onImportCsv: () -> Unit,
    onNewFolder: () -> Unit,
    onNewDeck: () -> Unit,
    modifier: Modifier = Modifier,
    isInsideFolder: Boolean = false,
    canCreateSubfolder: Boolean = true,
    onAddExistingDecks: (() -> Unit)? = null
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "SpeedDialRotation"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = scaleIn(ForgeMotion.bouncySpring()) + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isInsideFolder && onAddExistingDecks != null) {
                    SpeedDialMiniAction(
                        label = "Add existing decks",
                        icon = Icons.Default.Add,
                        onClick = { onToggleExpanded(); onAddExistingDecks() },
                        testTag = "speed_dial_add_existing_decks"
                    )
                }
                SpeedDialMiniAction(
                    label = if (isInsideFolder) "New deck here" else "New deck",
                    icon = Icons.Default.Style,
                    onClick = { onToggleExpanded(); onNewDeck() },
                    testTag = "speed_dial_new_deck"
                )
                SpeedDialMiniAction(
                    label = when {
                        isInsideFolder && !canCreateSubfolder -> "Max depth 4 reached"
                        isInsideFolder -> "New sub-folder"
                        else -> "New folder"
                    },
                    icon = Icons.Default.CreateNewFolder,
                    enabled = !isInsideFolder || canCreateSubfolder,
                    onClick = {
                        if (!isInsideFolder || canCreateSubfolder) {
                            onToggleExpanded()
                            onNewFolder()
                        }
                    },
                    testTag = "speed_dial_new_folder"
                )
                SpeedDialMiniAction(
                    label = if (isInsideFolder) "Import CSV here" else "Import CSV",
                    icon = Icons.Default.UploadFile,
                    onClick = { onToggleExpanded(); onImportCsv() },
                    testTag = "speed_dial_import_csv"
                )
            }
        }

        ForgeGradientFab(
            onClick = onToggleExpanded,
            testTag = "library_speed_dial_fab",
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (expanded) "Close create menu" else "Create or import",
                    tint = palette.onGradient,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }
        )
    }
}

@Composable
private fun SpeedDialMiniAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (enabled) palette.surfaceRaised else palette.surfaceTinted,
        border = BorderStroke(1.dp, palette.hairlineBorderBrush),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .forgeElevation(ForgeElevationLevel.LEVEL_2, RoundedCornerShape(999.dp), palette)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) palette.accentText else palette.textTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) palette.textPrimary else palette.textTertiary
            )
        }
    }
}
